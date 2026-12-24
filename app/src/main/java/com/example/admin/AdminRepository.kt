package com.example.admin

import android.content.Context
import com.example.R
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.location.LocationHelper
import com.example.model.AppPublicSettings
import com.example.model.BroadcastPriority
import com.example.model.ChatBan
import com.example.model.ChatConstants
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatReport
import com.example.model.ChatReportStatus
import com.example.model.ChatThread
import com.example.model.ChatThreadType
import com.example.model.CommunityPost
import com.example.model.DispatchReport
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.NeighborhoodZone
import com.example.model.OfficialContact
import com.example.model.PublicDustbin
import com.example.model.ReportIssueType
import com.example.model.ReportStatus
import com.example.model.RewardRedemption
import com.example.model.RewardRedemptionStatus
import com.example.model.ScrapBagSize
import com.example.model.ScrapVerificationRequest
import com.example.model.ScrapVerificationStatus
import com.example.model.WardBroadcast
import com.example.model.WardSchedule
import com.example.model.WasteStream
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

const val HEAD_ADMIN_EMAIL = "vengadeshwaran7@gmail.com"

fun isHeadAdminUser(user: FirebaseUser?): Boolean {
    return user != null &&
        user.isEmailVerified &&
        user.email?.equals(HEAD_ADMIN_EMAIL, ignoreCase = true) == true
}

fun formatSupervisorWhatsAppMessage(report: DispatchReport): String {
    val issue = ReportIssueType.fromRaw(report.issueType)
    val coords = LocationHelper.extractCoordinates(report.location)
    val mapsUrl = if (coords != null) {
        String.format(Locale.US, "https://maps.google.com/?q=%.5f,%.5f", coords.first, coords.second)
    } else {
        "https://maps.google.com/?q=${URLEncoder.encode(report.location.trim(), "UTF-8")}"
    }
    val status = ReportStatus.fromRaw(report.status).normalized()
    return buildString {
        appendLine("NammaKuppai Sanitation Alert")
        appendLine("Category: ${issue.titleEn}")
        appendLine("Location: ${report.location}")
        appendLine("Status: ${status.id}")
        if (report.description.isNotBlank()) {
            appendLine("Details: ${report.description.trim()}")
        }
        append("Google Maps: $mapsUrl")
    }
}

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedSupervisorUid(): String {
        val currentUser = auth.currentUser
        val uid = currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Supervisor must sign in with Google first.")
        check(isHeadAdminUser(currentUser)) {
            "Only the authorized Sanitary Supervisor account can access dashboard operations."
        }
        return uid
    }

    fun observeAllDispatchReports(uid: String): Flow<List<DispatchReport>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("dispatchReports")
        emitAll(
            col.orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(DispatchReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeWardBroadcasts(uid: String): Flow<List<WardBroadcast>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("wardBroadcasts")
        emitAll(
            col.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(WardBroadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeCommunityPostsForModeration(uid: String): Flow<List<CommunityPost>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("communityPosts")
        emitAll(
            col.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeAllWasteLogs(uid: String): Flow<List<com.example.model.WasteLog>> = flow {
        requireAuthorizedSupervisorUid()
        emitAll(
            db.collectionGroup("wasteLogs")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(com.example.model.WasteLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, "wasteLogs", uid) }
        )
    }

    fun observeAllStandings(uid: String): Flow<List<com.example.model.CivicStanding>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("leaderboard")
        emitAll(
            col.orderBy("ecoPoints", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(com.example.model.CivicStanding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeAllUserZones(uid: String): Flow<Map<String, String>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("users")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val zone = doc.getString("neighborhoodZone")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        doc.id to zone
                    }.toMap()
                }
                .catch { emit(emptyMap()) }
        )
    }

    suspend fun updateReportDispatch(
        report: DispatchReport,
        newStatus: ReportStatus,
        resolutionNote: String,
        staffName: String
    ): Result<Unit> {
        var docPath = "dispatchReports/${report.id}"
        return try {
            val uid = requireAuthorizedSupervisorUid()
            val dispatchRef = db.collection("dispatchReports").document(report.id)
            docPath = dispatchRef.path
            val citizenRef = db.collection("users")
                .document(report.userId)
                .collection("reports")
                .document(report.id)

            val citizenExists = report.userId.isNotBlank() && citizenRef.get().await().exists()
            val cleanStaff = staffName.trim().ifBlank { "Sanitary Supervisor" }.take(80)
            val cleanNote = resolutionNote.trim().take(300)

            val batch = db.batch()
            batch.update(
                dispatchRef,
                mapOf(
                    "status" to newStatus.id,
                    "assignedToId" to uid,
                    "assignedToName" to cleanStaff,
                    "resolutionNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (citizenExists) {
                batch.update(
                    citizenRef,
                    mapOf(
                        "status" to newStatus.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishBroadcast(
        authorName: String,
        zone: NeighborhoodZone,
        title: String,
        message: String,
        priority: BroadcastPriority
    ): Result<WardBroadcast> {
        var docPath = "wardBroadcasts"
        return try {
            val uid = requireAuthorizedSupervisorUid()
            val ref = db.collection("wardBroadcasts").document()
            docPath = ref.path
            val cleanAuthor = authorName.trim().ifBlank { "Sanitary Supervisor" }.take(80)
            val cleanTitle = title.trim().take(80)
            val cleanMessage = message.trim().take(300)
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "authorRole" to "SUPERVISOR",
                "neighborhoodZone" to zone.id,
                "title" to cleanTitle,
                "message" to cleanMessage,
                "priority" to priority.id,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                WardBroadcast(
                    id = ref.id,
                    authorId = uid,
                    authorName = cleanAuthor,
                    authorRole = "SUPERVISOR",
                    neighborhoodZone = zone.id,
                    title = cleanTitle,
                    message = cleanMessage,
                    priority = priority.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBroadcast(alertId: String): Result<Unit> {
        val docPath = "wardBroadcasts/$alertId"
        return try {
            requireAuthorizedSupervisorUid()
            db.collection("wardBroadcasts").document(alertId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val docPath = "communityPosts/$postId"
        return try {
            requireAuthorizedSupervisorUid()
            require(postId.isNotBlank()) { "Post ID must not be blank." }
            val postRef = db.collection("communityPosts").document(postId)
            val commentsSnap = postRef.collection("comments").get().await()
            val commentRefs = commentsSnap.documents.map { it.reference }
            val chunks = commentRefs.chunked(450)
            if (chunks.isEmpty()) {
                postRef.delete().await()
            } else {
                chunks.forEachIndexed { index, refs ->
                    db.batch().apply {
                        refs.forEach { delete(it) }
                        if (index == chunks.lastIndex) {
                            delete(postRef)
                        }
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

    fun observeAllPublicDustbins(uid: String): Flow<List<PublicDustbin>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("publicDustbins")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(PublicDustbin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedWith(
                        compareByDescending<PublicDustbin> {
                            DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING
                        }.thenByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    suspend fun addOfficialDustbin(
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String
    ): Result<Unit> {
        var docPath = "publicDustbins"
        return try {
            val uid = requireAuthorizedSupervisorUid()
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                "Invalid GPS coordinates."
            }
            val ref = db.collection("publicDustbins").document()
            docPath = ref.path
            val cleanPhoto = if (photoData.length <= 195_000) photoData else ""
            val payload = hashMapOf<String, Any>(
                "createdBy" to uid,
                "binType" to binType.id,
                "latitude" to latitude,
                "longitude" to longitude,
                "note" to note.trim().take(160),
                "areaLabel" to areaLabel.trim().take(120),
                "photoData" to cleanPhoto,
                "overflowPhotoData" to "",
                "status" to DustbinStatus.NORMAL.id,
                "isOfficial" to true,
                "reportedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markDustbinResolved(binId: String): Result<Unit> {
        val docPath = "publicDustbins/$binId"
        return try {
            requireAuthorizedSupervisorUid()
            require(binId.isNotBlank()) { "Dustbin ID must not be blank." }
            db.collection("publicDustbins").document(binId).update(
                mapOf(
                    "status" to DustbinStatus.NORMAL.id,
                    "overflowPhotoData" to "",
                    "reportedBy" to "",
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

    suspend fun deletePublicDustbin(binId: String): Result<Unit> {
        val docPath = "publicDustbins/$binId"
        return try {
            requireAuthorizedSupervisorUid()
            require(binId.isNotBlank()) { "Dustbin ID must not be blank." }
            db.collection("publicDustbins").document(binId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllChatThreads(uid: String): Flow<List<ChatThread>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("chatThreads")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedWith(
                        compareByDescending<ChatThread> {
                            it.id == ChatConstants.COMMUNITY_THREAD_ID
                        }.thenByDescending { it.reportedCount > 0L }
                            .thenByDescending { it.unreadByAdmin > 0L }
                            .thenByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeChatMessages(uid: String, threadId: String): Flow<List<ChatMessage>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("chatThreads").document(threadId).collection("messages")
        emitAll(
            col.orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(150)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeChatReports(uid: String): Flow<List<ChatReport>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("chatReports")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ChatReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedWith(
                        compareByDescending<ChatReport> {
                            ChatReportStatus.fromRaw(it.status) == ChatReportStatus.OPEN
                        }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    fun observeChatBans(uid: String): Flow<List<ChatBan>> = flow {
        requireAuthorizedSupervisorUid()
        val col = db.collection("chatBans")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ChatBan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, col.path, uid) }
        )
    }

    suspend fun sendAdminChatMessage(
        threadId: String,
        threadType: ChatThreadType,
        senderName: String,
        messageType: ChatMessageType,
        text: String,
        photoData: String = "",
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0,
        replyToPreview: String = ""
    ): Result<Unit> {
        var docPath = "chatThreads/$threadId/messages"
        return try {
            val uid = requireAuthorizedSupervisorUid()
            val cleanSender = senderName.trim().ifBlank { "Supervisor" }.take(80)
            val cleanText = text.trim().take(500)
            val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
            val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
            val boundedVoiceSec = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(1, 35).toLong() else 0L
            val cleanReply = replyToPreview.trim().take(120)

            require(
                (messageType == ChatMessageType.TEXT && cleanText.isNotBlank()) ||
                    (messageType == ChatMessageType.IMAGE && cleanPhoto.isNotBlank()) ||
                    (messageType == ChatMessageType.VOICE && cleanVoice.isNotBlank())
            ) { "Message content cannot be empty." }

            val preview = when (messageType) {
                ChatMessageType.IMAGE -> if (cleanText.isNotBlank()) "Photo: $cleanText" else "Photo message"
                ChatMessageType.VOICE -> "Voice note (${boundedVoiceSec}s)"
                ChatMessageType.TEXT -> cleanText
            }.take(160)

            val threadRef = db.collection("chatThreads").document(threadId)
            val msgRef = threadRef.collection("messages").document()
            docPath = msgRef.path

            val msgPayload = buildMap<String, Any> {
                put("threadId", threadId)
                put("senderId", uid)
                put("senderName", cleanSender)
                put("senderIsAdmin", true)
                put("messageType", messageType.id)
                put("text", cleanText)
                if (cleanPhoto.isNotEmpty()) put("photoData", cleanPhoto)
                if (cleanVoice.isNotEmpty()) {
                    put("voiceNoteData", cleanVoice)
                    put("voiceNoteDurationSec", boundedVoiceSec)
                }
                if (cleanReply.isNotEmpty()) put("replyToPreview", cleanReply)
                put("reported", false)
                put("reportReason", "")
                put("reportedBy", "")
                put("createdAt", FieldValue.serverTimestamp())
            }

            val existingThread = threadRef.get().await()
            db.batch().apply {
                if (!existingThread.exists()) {
                    set(
                        threadRef,
                        mapOf(
                            "threadType" to threadType.id,
                            "ownerId" to if (threadType == ChatThreadType.COMMUNITY) ChatConstants.COMMUNITY_THREAD_ID else threadId.removePrefix("direct_"),
                            "ownerName" to if (threadType == ChatThreadType.COMMUNITY) "Community Chat" else "Citizen",
                            "lastMessagePreview" to preview,
                            "lastSenderId" to uid,
                            "lastSenderName" to cleanSender,
                            "lastSenderIsAdmin" to true,
                            "locked" to false,
                            "unreadByAdmin" to 0L,
                            "unreadByOwner" to 1L,
                            "reportedCount" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    update(
                        threadRef,
                        mapOf(
                            "lastMessagePreview" to preview,
                            "lastSenderId" to uid,
                            "lastSenderName" to cleanSender,
                            "lastSenderIsAdmin" to true,
                            "unreadByAdmin" to 0L,
                            "unreadByOwner" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                set(msgRef, msgPayload)
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAdminThreadRead(threadId: String): Result<Unit> {
        val docPath = "chatThreads/$threadId"
        return try {
            requireAuthorizedSupervisorUid()
            val ref = db.collection("chatThreads").document(threadId)
            val snap = ref.get().await()
            if (snap.exists() && (snap.getLong("unreadByAdmin") ?: 0L) > 0L) {
                ref.update(
                    mapOf(
                        "unreadByAdmin" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setThreadLocked(threadId: String, locked: Boolean): Result<Unit> {
        val docPath = "chatThreads/$threadId"
        return try {
            val uid = requireAuthorizedSupervisorUid()
            val ref = db.collection("chatThreads").document(threadId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "threadType" to if (threadId == ChatConstants.COMMUNITY_THREAD_ID) ChatThreadType.COMMUNITY.id else ChatThreadType.DIRECT.id,
                        "ownerId" to if (threadId == ChatConstants.COMMUNITY_THREAD_ID) ChatConstants.COMMUNITY_THREAD_ID else threadId.removePrefix("direct_"),
                        "ownerName" to if (threadId == ChatConstants.COMMUNITY_THREAD_ID) "Community Chat" else "Citizen",
                        "lastMessagePreview" to "",
                        "lastSenderId" to uid,
                        "lastSenderName" to "Supervisor",
                        "lastSenderIsAdmin" to true,
                        "locked" to locked,
                        "unreadByAdmin" to 0L,
                        "unreadByOwner" to 0L,
                        "reportedCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "locked" to locked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAnyChatMessage(threadId: String, messageId: String): Result<Unit> {
        val docPath = "chatThreads/$threadId/messages/$messageId"
        return try {
            requireAuthorizedSupervisorUid()
            db.collection("chatThreads").document(threadId)
                .collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatThread(threadId: String): Result<Unit> {
        val docPath = "chatThreads/$threadId"
        return try {
            requireAuthorizedSupervisorUid()
            val threadRef = db.collection("chatThreads").document(threadId)
            val msgsSnap = threadRef.collection("messages").get().await()
            val msgRefs = msgsSnap.documents.map { it.reference }
            val chunks = msgRefs.chunked(450)
            if (chunks.isEmpty()) {
                threadRef.delete().await()
            } else {
                chunks.forEachIndexed { index, refs ->
                    db.batch().apply {
                        refs.forEach { delete(it) }
                        if (index == chunks.lastIndex) delete(threadRef)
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

    suspend fun resolveChatReport(
        report: ChatReport,
        removeMessage: Boolean
    ): Result<Unit> {
        val docPath = "chatReports/${report.id}"
        return try {
            requireAuthorizedSupervisorUid()
            val reportRef = db.collection("chatReports").document(report.id)
            val msgRef = db.collection("chatThreads").document(report.threadId)
                .collection("messages").document(report.messageId)
            val msgSnap = msgRef.get().await()
            val threadRef = db.collection("chatThreads").document(report.threadId)
            val threadSnap = threadRef.get().await()

            db.batch().apply {
                update(
                    reportRef,
                    mapOf(
                        "status" to if (removeMessage) ChatReportStatus.REMOVED.id else ChatReportStatus.DISMISSED.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (msgSnap.exists()) {
                    if (removeMessage) {
                        delete(msgRef)
                    } else {
                        update(
                            msgRef,
                            mapOf(
                                "reported" to false,
                                "reportReason" to "",
                                "reportedBy" to ""
                            )
                        )
                    }
                }
                if (threadSnap.exists()) {
                    val cur = threadSnap.getLong("reportedCount") ?: 0L
                    update(
                        threadRef,
                        mapOf(
                            "reportedCount" to (cur - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setUserChatBanned(
        targetUserId: String,
        displayName: String,
        reason: String,
        banned: Boolean
    ): Result<Unit> {
        val docPath = "chatBans/$targetUserId"
        return try {
            val adminUid = requireAuthorizedSupervisorUid()
            val ref = db.collection("chatBans").document(targetUserId)
            if (banned) {
                ref.set(
                    mapOf(
                        "userId" to targetUserId,
                        "displayName" to displayName.trim().ifBlank { "Resident" }.take(80),
                        "reason" to reason.trim().ifBlank { "Muted by supervisor" }.take(200),
                        "bannedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeWardSchedule(zone: NeighborhoodZone): Flow<WardSchedule?> = flow {
        val uid = requireAuthorizedSupervisorUid()
        val docRef = db.collection("wardSchedules").document(zone.id)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(WardSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.GET, docRef.path, uid)
                }
        )
    }

    suspend fun saveWardSchedule(
        zone: NeighborhoodZone,
        pickupWindow: String,
        dailyWasteMap: Map<String, String>,
        note: String
    ): Result<Unit> {
        val docPath = "wardSchedules/${zone.id}"
        return try {
            val adminUid = requireAuthorizedSupervisorUid()
            val cleanWindow = pickupWindow.trim().take(60)
            require(cleanWindow.length >= 3) { "Pickup window must be at least 3 characters." }
            val cleanNote = note.trim().take(160)
            db.collection("wardSchedules").document(zone.id).set(
                mapOf(
                    "zoneId" to zone.id,
                    "pickupWindow" to cleanWindow,
                    "dailyWasteMap" to dailyWasteMap.entries.take(7).associate { it.key to it.value },
                    "note" to cleanNote,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllRedemptions(uid: String): Flow<List<RewardRedemption>> = flow {
        val adminUid = requireAuthorizedSupervisorUid()
        check(adminUid == uid) { "Supervisor UID mismatch." }
        val colRef = db.collection("rewardRedemptions")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RewardRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, adminUid)
                }
        )
    }

    suspend fun updateRedemptionStatus(
        redemptionId: String,
        status: RewardRedemptionStatus,
        adminNote: String
    ): Result<Unit> {
        val docPath = "rewardRedemptions/$redemptionId"
        return try {
            requireAuthorizedSupervisorUid()
            db.collection("rewardRedemptions").document(redemptionId).update(
                mapOf(
                    "status" to status.id,
                    "adminNote" to adminNote.trim().take(200),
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

    fun observeAppPublicSettings(uid: String): Flow<AppPublicSettings> = flow {
        val adminUid = requireAuthorizedSupervisorUid()
        check(adminUid == uid) { "Supervisor UID mismatch." }
        val docRef = db.collection("appSettings").document("public")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppPublicSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppPublicSettings()
                    } else {
                        AppPublicSettings()
                    }
                }
                .catch { error -> handleFlowException(error, OperationType.GET, docRef.path, adminUid) }
        )
    }

    suspend fun saveAppPublicSettings(
        donationUpiId: String,
        donationPayeeName: String,
        privacyContactEmail: String,
        orgName: String
    ): Result<Unit> {
        val docPath = "appSettings/public"
        return try {
            val adminUid = requireAuthorizedSupervisorUid()
            val cleanUpi = donationUpiId.trim().take(100)
            if (cleanUpi.isNotBlank()) {
                require(cleanUpi.contains("@") && cleanUpi.length >= 5) {
                    "Please enter a valid UPI ID or leave blank."
                }
            }
            db.collection("appSettings").document("public").set(
                mapOf(
                    "donationUpiId" to cleanUpi,
                    "donationPayeeName" to donationPayeeName.trim().take(80).ifBlank { "NammaKuppai Green Initiatives" },
                    "privacyContactEmail" to privacyContactEmail.trim().take(120),
                    "orgName" to orgName.trim().take(100).ifBlank { "NammaKuppai Civic Community" },
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCommunityOfficials(uid: String): Flow<List<OfficialContact>> = flow {
        val adminUid = requireAuthorizedSupervisorUid()
        check(adminUid == uid) { "Supervisor UID mismatch." }
        val colRef = db.collection("officialContacts")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(300)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OfficialContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, colRef.path, adminUid) }
        )
    }

    suspend fun setOfficialVerified(contactId: String, verified: Boolean): Result<Unit> {
        val docPath = "officialContacts/$contactId"
        return try {
            requireAuthorizedSupervisorUid()
            db.collection("officialContacts").document(contactId).update(
                mapOf(
                    "verified" to verified,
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

    suspend fun deleteOfficialContact(contactId: String): Result<Unit> {
        val docPath = "officialContacts/$contactId"
        return try {
            requireAuthorizedSupervisorUid()
            db.collection("officialContacts").document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllScrapVerifications(uid: String): Flow<List<ScrapVerificationRequest>> = flow {
        val adminUid = requireAuthorizedSupervisorUid()
        check(adminUid == uid) { "Supervisor UID mismatch." }
        val colRef = db.collection("scrapVerifications")
        emitAll(
            colRef.limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScrapVerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ScrapVerificationRequest> {
                                ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.PENDING
                            }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, colRef.path, adminUid) }
        )
    }

    suspend fun reviewScrapVerification(
        request: ScrapVerificationRequest,
        approved: Boolean,
        adminNote: String
    ): Result<Unit> {
        val docPath = "scrapVerifications/${request.id}"
        return try {
            requireAuthorizedSupervisorUid()
            require(request.id.isNotBlank()) { "Verification ID must not be blank." }
            val newStatus = if (approved) ScrapVerificationStatus.VERIFIED else ScrapVerificationStatus.REJECTED
            val points = if (approved) 15L else 0L
            val cleanNote = adminNote.trim().take(200)
            val reqRef = db.collection("scrapVerifications").document(request.id)
            val wasAlreadyVerified =
                ScrapVerificationStatus.fromRaw(request.status) == ScrapVerificationStatus.VERIFIED

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to newStatus.id,
                    "pointsAwarded" to points,
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approved && !wasAlreadyVerified && request.userId.isNotBlank()) {
                val weightKg = when (ScrapBagSize.fromRaw(request.bagSize)) {
                    ScrapBagSize.SMALL -> 3.0
                    ScrapBagSize.MEDIUM -> 10.0
                    ScrapBagSize.LARGE -> 20.0
                }
                val logRef = db.collection("users")
                    .document(request.userId)
                    .collection("wasteLogs")
                    .document("scrap_verified_${request.id}")
                val label = "Verified Scrap: ${request.itemsSummary}".trim().take(80).let {
                    if (it.length < 2) "Verified Scrap" else it
                }
                batch.set(
                    logRef,
                    mapOf(
                        "userId" to request.userId,
                        "stream" to WasteStream.SCRAP.id,
                        "itemLabel" to label,
                        "weightKg" to weightKg,
                        "ecoPoints" to 15L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun handleFlowException(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
