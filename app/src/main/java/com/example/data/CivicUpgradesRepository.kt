package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CompostProof
import com.example.model.DustbinRating
import com.example.model.DustbinRequest
import com.example.model.DustbinRequestStatus
import com.example.model.DustbinType
import com.example.model.GovernanceTier
import com.example.model.NationalDirective
import com.example.model.NeighborhoodZone
import com.example.model.VanLocation
import com.example.model.WasteStream
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CivicUpgradesRepository(context: Context) {
    private val db: FirebaseFirestore =
        Firebase.firestore(database = context.getString(R.string.firestore_database_id))

    private val dustbinRequestsCol get() = db.collection("dustbinRequests")
    private val dustbinsCol get() = db.collection("publicDustbins")
    private val vansCol get() = db.collection("vanLocations")
    private val compostProofsCol get() = db.collection("compostProofs")
    private val directivesCol get() = db.collection("nationalDirectives")

    fun observeDustbinRequests(forUserId: String? = null): Flow<List<DustbinRequest>> = callbackFlow {
        val query = if (!forUserId.isNullOrBlank()) {
            dustbinRequestsCol.whereEqualTo("userId", forUserId)
        } else {
            dustbinRequestsCol.orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
        }
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty()
                .mapNotNull { doc -> doc.toObject(DustbinRequest::class.java)?.copy(id = doc.id) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun submitDustbinRequest(
        userId: String,
        userName: String,
        zone: NeighborhoodZone,
        streetOrWard: String,
        binType: DustbinType,
        reason: String,
        latitude: Double,
        longitude: Double,
        photoData: String
    ): Result<String> = runCatching {
        val docRef = dustbinRequestsCol.document()
        val payload = hashMapOf<String, Any>(
            "userId" to userId,
            "userName" to userName.trim().ifBlank { "Citizen" }.take(80),
            "neighborhoodZone" to zone.id,
            "streetOrWard" to streetOrWard.trim().take(160),
            "binType" to binType.id,
            "reason" to reason.trim().take(300),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "photoData" to photoData.take(195_000),
            "status" to DustbinRequestStatus.PENDING.id,
            "adminNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        docRef.id
    }

    suspend fun updateDustbinRequestStatus(
        requestId: String,
        status: DustbinRequestStatus,
        adminNote: String
    ): Result<Unit> = runCatching {
        dustbinRequestsCol.document(requestId).update(
            mapOf(
                "status" to status.id,
                "adminNote" to adminNote.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun rateDustbin(
        binId: String,
        userId: String,
        userName: String,
        stars: Int,
        note: String = ""
    ): Result<Unit> = runCatching {
        val clampedStars = stars.coerceIn(1, 5).toLong()
        val binRef = dustbinsCol.document(binId)
        val ratingRef = binRef.collection("ratings").document(userId)

        db.runTransaction { tx ->
            val binSnap = tx.get(binRef)
            val prevRatingSnap = tx.get(ratingRef)
            val prevStars = prevRatingSnap.getLong("stars") ?: 0L
            val curSum = binSnap.getLong("ratingSum") ?: 0L
            val curCount = binSnap.getLong("ratingCount") ?: 0L

            val newSum = if (prevRatingSnap.exists()) {
                (curSum - prevStars + clampedStars).coerceAtLeast(clampedStars)
            } else {
                curSum + clampedStars
            }
            val newCount = if (prevRatingSnap.exists()) {
                curCount.coerceAtLeast(1L)
            } else {
                curCount + 1L
            }

            tx.set(
                ratingRef,
                mapOf(
                    "binId" to binId,
                    "userId" to userId,
                    "userName" to userName.trim().ifBlank { "Citizen" }.take(80),
                    "stars" to clampedStars,
                    "note" to note.trim().take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            tx.update(
                binRef,
                mapOf(
                    "ratingSum" to newSum,
                    "ratingCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    fun observeActiveVans(): Flow<List<VanLocation>> = callbackFlow {
        val reg = vansCol.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty()
                .mapNotNull { doc -> doc.toObject(VanLocation::class.java)?.copy(id = doc.id) }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun broadcastVanLocation(
        driverId: String,
        driverName: String,
        vehicleLabel: String,
        zoneId: String,
        latitude: Double,
        longitude: Double,
        active: Boolean,
        isDemoRoute: Boolean,
        ppeVerified: Boolean
    ): Result<Unit> = runCatching {
        val docId = "van_${driverId.take(40).replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
        val payload = hashMapOf<String, Any>(
            "driverId" to driverId,
            "driverName" to driverName.trim().ifBlank { "SafaiMitra Driver" }.take(80),
            "vehicleLabel" to vehicleLabel.trim().ifBlank { "Ward Van 01" }.take(60),
            "zoneId" to zoneId,
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "active" to active,
            "isDemoRoute" to isDemoRoute,
            "ppeVerified" to ppeVerified,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        vansCol.document(docId).set(payload, SetOptions.merge()).await()
    }

    suspend fun submitCompostProof(
        userId: String,
        userName: String,
        zone: NeighborhoodZone,
        note: String,
        photoData: String
    ): Result<String> = runCatching {
        require(photoData.length >= 100) { "Camera proof photo is required" }
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val docId = "${userId.take(36)}_$dateKey"
        val docRef = compostProofsCol.document(docId)
        val payload = hashMapOf<String, Any>(
            "userId" to userId,
            "userName" to userName.trim().ifBlank { "Citizen" }.take(80),
            "neighborhoodZone" to zone.id,
            "note" to note.trim().take(200),
            "photoData" to photoData.take(195_000),
            "dateKey" to dateKey,
            "pointsAwarded" to 15L,
            "createdAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()

        // Award +15 Eco-Points waste log atomically via user subcollection
        db.collection("users").document(userId)
            .collection("wasteLogs")
            .document("compost_$dateKey")
            .set(
                hashMapOf(
                    "userId" to userId,
                    "stream" to WasteStream.COMPOST.id,
                    "itemLabel" to "Verified Home Composting",
                    "weightKg" to 1.0,
                    "ecoPoints" to 15L,
                    "createdAt" to Timestamp.now()
                )
            ).await()

        docId
    }

    fun observeCompostProofsForUser(userId: String): Flow<List<CompostProof>> = callbackFlow {
        val reg = compostProofsCol
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.toObject(CompostProof::class.java)?.copy(id = doc.id) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun claimWikiQuizPoints(
        userId: String,
        topicId: String,
        topicTitle: String
    ): Result<Boolean> = runCatching {
        val safeTopic = topicId.take(40).replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val docRef = db.collection("users").document(userId)
            .collection("wasteLogs")
            .document("wiki_quiz_$safeTopic")
        if (docRef.get().await().exists()) {
            return@runCatching false
        }
        val cleanLabel = "Wiki: ${topicTitle.trim()}".take(78)
        docRef.set(
            hashMapOf(
                "userId" to userId,
                "stream" to WasteStream.EXPLORER.id,
                "itemLabel" to cleanLabel,
                "weightKg" to 0.5,
                "ecoPoints" to 10L,
                "createdAt" to Timestamp.now()
            )
        ).await()
        true
    }

    fun observeNationalDirectives(): Flow<List<NationalDirective>> = callbackFlow {
        val reg = directivesCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.toObject(NationalDirective::class.java)?.copy(id = doc.id) }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun publishNationalDirective(
        authorId: String,
        authorName: String,
        authorTier: GovernanceTier,
        directiveType: String,
        targetState: String,
        targetZoneId: String,
        title: String,
        message: String
    ): Result<Unit> = runCatching {
        directivesCol.document().set(
            hashMapOf(
                "authorId" to authorId,
                "authorName" to authorName.trim().ifBlank { authorTier.shortTitleEn }.take(80),
                "authorTier" to authorTier.id,
                "directiveType" to if (directiveType == "APPRECIATION") "APPRECIATION" else "DIRECTIVE",
                "targetState" to targetState.trim().ifBlank { "ALL" }.take(60),
                "targetZoneId" to targetZoneId.trim().ifBlank { "ALL" }.take(60),
                "title" to title.trim().take(100),
                "message" to message.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun submitReportFeedback(
        reportId: String,
        userId: String,
        satisfied: Boolean,
        rating: Int,
        reopenRequested: Boolean,
        note: String
    ): Result<Unit> = runCatching {
        val safeId = reportId.take(60).replace(Regex("[^a-zA-Z0-9_-]"), "_")
        db.collection("reportFeedback")
            .document(safeId)
            .set(
                hashMapOf(
                    "reportId" to reportId,
                    "userId" to userId,
                    "satisfied" to satisfied,
                    "rating" to rating.coerceIn(1, 5),
                    "reopenRequested" to reopenRequested,
                    "note" to note.trim().take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
    }

    fun observeReportFeedbackForUser(userId: String): Flow<Map<String, Boolean>> = callbackFlow {
        val reg = db.collection("reportFeedback")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = snap?.documents.orEmpty().associate { doc ->
                    doc.id to (doc.getBoolean("reopenRequested") == true)
                }
                trySend(map)
            }
        awaitClose { reg.remove() }
    }
}
