package com.example.data

import android.content.Context
import com.example.R
import com.example.model.WalkieChannel
import com.example.model.WalkieConstants
import com.example.model.WalkieListenerPresence
import com.example.model.WalkiePresenceStatus
import com.example.model.WalkieTransmission
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WalkieRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to use Walkie-Talkie.")

    fun observeChannels(): Flow<List<WalkieChannel>> = flow {
        val uid = requireUid()
        val col = db.collection("walkieChannels")
        emitAll(
            col.limit(WalkieConstants.MAX_CHANNELS_QUERY)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(WalkieChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedWith(
                        compareByDescending<WalkieChannel> { it.isEmergency }
                            .thenByDescending { it.hasActiveSpeaker() }
                            .thenByDescending { it.isOfficial }
                            .thenByDescending {
                                it.lastTransmissionAt?.toDate()?.time
                                    ?: it.updatedAt?.toDate()?.time
                                    ?: it.createdAt?.toDate()?.time
                                    ?: 0L
                            }
                    )
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeTransmissions(channelId: String): Flow<List<WalkieTransmission>> = flow {
        val uid = requireUid()
        val col = db.collection("walkieChannels").document(channelId).collection("transmissions")
        emitAll(
            col.orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(WalkieConstants.MAX_TRANSMISSIONS_QUERY)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(WalkieTransmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observePresence(channelId: String): Flow<List<WalkieListenerPresence>> = flow {
        val uid = requireUid()
        val col = db.collection("walkieChannels").document(channelId).collection("presence")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(WalkieListenerPresence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedWith(
                        compareByDescending<WalkieListenerPresence> {
                            WalkiePresenceStatus.fromRaw(it.status) == WalkiePresenceStatus.TALKING
                        }.thenByDescending { it.isAdmin }
                            .thenBy { it.displayName.lowercase() }
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun updatePresence(
        channelId: String,
        displayName: String,
        isAdmin: Boolean,
        wardOrStreet: String,
        status: WalkiePresenceStatus
    ): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("walkieChannels").document(channelId).collection("presence").document(uid)
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Resident" }.take(80),
                    "isAdmin" to isAdmin,
                    "wardOrStreet" to wardOrStreet.trim().take(120),
                    "status" to status.id,
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removePresence(channelId: String) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        runCatching {
            db.collection("walkieChannels").document(channelId)
                .collection("presence").document(uid)
                .delete().await()
        }
    }

    suspend fun createChannel(
        name: String,
        description: String,
        zoneId: String,
        channelCode: String,
        isOfficial: Boolean,
        isEmergency: Boolean,
        creatorName: String
    ): Result<WalkieChannel> {
        var docPath = "walkieChannels"
        return try {
            val uid = requireUid()
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "Channel name must be at least 2 characters." }
            val cleanDesc = description.trim().take(200)
            val cleanZone = zoneId.trim().ifBlank { "ALL" }
            val cleanCode = channelCode.trim().uppercase().take(16)
            val cleanCreator = creatorName.trim().ifBlank { "Resident" }.take(80)

            val ref = db.collection("walkieChannels").document()
            docPath = ref.path
            val payload = mapOf(
                "name" to cleanName,
                "description" to cleanDesc,
                "zoneId" to cleanZone,
                "channelCode" to cleanCode,
                "isOfficial" to isOfficial,
                "isEmergency" to isEmergency,
                "locked" to false,
                "createdBy" to uid,
                "createdByName" to cleanCreator,
                "activeSpeakerId" to "",
                "activeSpeakerName" to "",
                "activeSpeakerIsAdmin" to false,
                "activeSpeakerSince" to null,
                "activeSpeakerExpiresAt" to null,
                "lastTransmissionPreview" to "",
                "lastTransmissionBy" to "",
                "lastTransmissionUrgent" to false,
                "lastTransmissionAt" to null,
                "transmissionCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                WalkieChannel(
                    id = ref.id,
                    name = cleanName,
                    description = cleanDesc,
                    zoneId = cleanZone,
                    channelCode = cleanCode,
                    isOfficial = isOfficial,
                    isEmergency = isEmergency,
                    createdBy = uid,
                    createdByName = cleanCreator
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomic half-duplex Push-to-Talk floor acquisition with auto-expiring lease.
     * Prevents two citizens from stepping on each other on the same channel.
     */
    suspend fun acquireFloor(
        channelId: String,
        speakerName: String,
        isAdmin: Boolean
    ): Result<Unit> {
        val docPath = "walkieChannels/$channelId"
        return try {
            val uid = requireUid()
            val cleanSpeaker = speakerName.trim().ifBlank { "Resident" }.take(80)
            val channelRef = db.collection("walkieChannels").document(channelId)
            val nowMs = System.currentTimeMillis()
            val expiresTs = Timestamp(Date(nowMs + WalkieConstants.FLOOR_LEASE_SECONDS * 1000L))

            db.runTransaction { txn ->
                val snap = txn.get(channelRef)
                if (!snap.exists()) throw IllegalStateException("Channel not found.")
                val locked = snap.getBoolean("locked") == true
                if (locked && !isAdmin) {
                    throw IllegalStateException("Channel is locked by admin.")
                }
                val currentSpeakerId = snap.getString("activeSpeakerId").orEmpty()
                val currentSpeakerName = snap.getString("activeSpeakerName").orEmpty()
                val expiresMs = snap.getTimestamp("activeSpeakerExpiresAt")?.toDate()?.time ?: 0L
                val occupiedByOther = currentSpeakerId.isNotBlank() &&
                    currentSpeakerId != uid &&
                    expiresMs > nowMs
                if (occupiedByOther && !isAdmin) {
                    throw IllegalStateException("Channel busy: ${currentSpeakerName.ifBlank { "Another user" }} is talking.")
                }
                txn.update(
                    channelRef,
                    mapOf(
                        "activeSpeakerId" to uid,
                        "activeSpeakerName" to cleanSpeaker,
                        "activeSpeakerIsAdmin" to isAdmin,
                        "activeSpeakerSince" to FieldValue.serverTimestamp(),
                        "activeSpeakerExpiresAt" to expiresTs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun releaseFloor(channelId: String, forceAdmin: Boolean = false): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return Result.failure(IllegalStateException("Not signed in"))
        val channelRef = db.collection("walkieChannels").document(channelId)
        return try {
            db.runTransaction { txn ->
                val snap = txn.get(channelRef)
                if (!snap.exists()) return@runTransaction
                val currentSpeakerId = snap.getString("activeSpeakerId").orEmpty()
                if (forceAdmin || currentSpeakerId == uid || currentSpeakerId.isBlank()) {
                    txn.update(
                        channelRef,
                        mapOf(
                            "activeSpeakerId" to "",
                            "activeSpeakerName" to "",
                            "activeSpeakerIsAdmin" to false,
                            "activeSpeakerSince" to null,
                            "activeSpeakerExpiresAt" to null,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendTransmission(
        channelId: String,
        senderName: String,
        senderIsAdmin: Boolean,
        senderWard: String,
        voiceNoteData: String,
        durationSec: Int,
        waveformPeaks: List<Long>,
        caption: String,
        isUrgent: Boolean,
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        replyToId: String = "",
        replyToSpeaker: String = ""
    ): Result<WalkieTransmission> {
        var docPath = "walkieChannels/$channelId/transmissions"
        return try {
            val uid = requireUid()
            val cleanVoice = voiceNoteData.trim()
            require(cleanVoice.length in 100..250_000) { "Voice recording is empty or too large." }
            val boundedDur = durationSec.coerceIn(1, 35).toLong()
            val cleanName = senderName.trim().ifBlank { "Resident" }.take(80)
            val cleanWard = senderWard.trim().take(120)
            val cleanCaption = caption.trim().take(200)
            val cleanLocationLabel = locationLabel.trim().take(160)
            val safeLat = if (latitude in -90.0..90.0) latitude else 0.0
            val safeLng = if (longitude in -180.0..180.0) longitude else 0.0
            val cleanPeaks = waveformPeaks.take(WalkieConstants.MAX_WAVEFORM_SAMPLES).map { it.coerceIn(4L, 100L) }

            val channelRef = db.collection("walkieChannels").document(channelId)
            val txRef = channelRef.collection("transmissions").document()
            docPath = txRef.path

            val preview = buildString {
                if (isUrgent) append("[URGENT] ")
                append("Voice ${boundedDur}s")
                if (cleanCaption.isNotBlank()) append(": $cleanCaption")
            }.take(160)

            val payload = mapOf(
                "channelId" to channelId,
                "senderId" to uid,
                "senderName" to cleanName,
                "senderIsAdmin" to senderIsAdmin,
                "senderWard" to cleanWard,
                "voiceNoteData" to cleanVoice,
                "voiceNoteDurationSec" to boundedDur,
                "caption" to cleanCaption,
                "isUrgent" to isUrgent,
                "latitude" to safeLat,
                "longitude" to safeLng,
                "locationLabel" to cleanLocationLabel,
                "waveformPeaks" to cleanPeaks,
                "replyToId" to replyToId.trim().take(128),
                "replyToSpeaker" to replyToSpeaker.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.batch().apply {
                set(txRef, payload)
                update(
                    channelRef,
                    mapOf(
                        "activeSpeakerId" to "",
                        "activeSpeakerName" to "",
                        "activeSpeakerIsAdmin" to false,
                        "activeSpeakerSince" to null,
                        "activeSpeakerExpiresAt" to null,
                        "lastTransmissionPreview" to preview,
                        "lastTransmissionBy" to cleanName,
                        "lastTransmissionUrgent" to isUrgent,
                        "lastTransmissionAt" to FieldValue.serverTimestamp(),
                        "transmissionCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()

            Result.success(
                WalkieTransmission(
                    id = txRef.id,
                    channelId = channelId,
                    senderId = uid,
                    senderName = cleanName,
                    senderIsAdmin = senderIsAdmin,
                    senderWard = cleanWard,
                    voiceNoteData = cleanVoice,
                    voiceNoteDurationSec = boundedDur,
                    caption = cleanCaption,
                    isUrgent = isUrgent,
                    latitude = safeLat,
                    longitude = safeLng,
                    locationLabel = cleanLocationLabel,
                    waveformPeaks = cleanPeaks,
                    replyToId = replyToId,
                    replyToSpeaker = replyToSpeaker
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun broadcastToAllChannels(
        channels: List<WalkieChannel>,
        senderName: String,
        senderWard: String,
        voiceNoteData: String,
        durationSec: Int,
        waveformPeaks: List<Long>,
        caption: String,
        isUrgent: Boolean
    ): Result<Int> {
        var sentCount = 0
        var lastError: Throwable? = null
        channels.forEach { channel ->
            sendTransmission(
                channelId = channel.id,
                senderName = senderName,
                senderIsAdmin = true,
                senderWard = senderWard,
                voiceNoteData = voiceNoteData,
                durationSec = durationSec,
                waveformPeaks = waveformPeaks,
                caption = caption,
                isUrgent = isUrgent,
                latitude = 0.0,
                longitude = 0.0,
                locationLabel = ""
            ).onSuccess { sentCount += 1 }
                .onFailure { lastError = it }
        }
        return if (sentCount > 0 || channels.isEmpty()) {
            Result.success(sentCount)
        } else {
            Result.failure(lastError ?: IllegalStateException("Broadcast failed."))
        }
    }

    suspend fun setChannelLocked(channelId: String, locked: Boolean): Result<Unit> {
        val docPath = "walkieChannels/$channelId"
        return try {
            requireUid()
            db.collection("walkieChannels").document(channelId).update(
                mapOf(
                    "locked" to locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChannel(channelId: String): Result<Unit> {
        val docPath = "walkieChannels/$channelId"
        return try {
            requireUid()
            val ref = db.collection("walkieChannels").document(channelId)
            val txs = ref.collection("transmissions").get().await().documents.map { it.reference }
            val presence = ref.collection("presence").get().await().documents.map { it.reference }
            val allSub = (txs + presence).chunked(400)
            if (allSub.isEmpty()) {
                ref.delete().await()
            } else {
                allSub.forEachIndexed { idx, chunk ->
                    db.batch().apply {
                        chunk.forEach { delete(it) }
                        if (idx == allSub.lastIndex) delete(ref)
                    }.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransmission(channelId: String, txId: String): Result<Unit> {
        val docPath = "walkieChannels/$channelId/transmissions/$txId"
        return try {
            requireUid()
            db.collection("walkieChannels").document(channelId)
                .collection("transmissions").document(txId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val toLog = fsError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operationType, path)
        }
        throw error
    }
}
