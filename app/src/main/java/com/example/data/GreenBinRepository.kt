package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppPublicSettings
import com.example.model.ChatBan
import com.example.model.ChatConstants
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatReportStatus
import com.example.model.OfficialContact
import com.example.model.OfficialLevel
import com.example.model.ChatThread
import com.example.model.ChatThreadType
import com.example.model.CivicStanding
import com.example.model.CommunityComment
import com.example.location.LocationHelper
import com.example.model.CommunityPost
import com.example.model.CommunityTag
import com.example.model.DispatchReport
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.NeighborhoodZone
import com.example.model.PublicDustbin
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.ReuseCategory
import com.example.model.ReuseItem
import com.example.model.ReuseStatus
import com.example.model.RewardItemType
import com.example.model.RewardRedemption
import com.example.model.RewardRedemptionStatus
import com.example.model.ScrapBagSize
import com.example.model.ScrapDealer
import com.example.model.ScrapPickupRequest
import com.example.model.ScrapVerificationRequest
import com.example.model.ScrapVerificationStatus
import com.example.model.UserProfile
import com.example.model.WardBroadcast
import com.example.model.WardSchedule
import com.example.model.WasteLog
import com.example.model.WasteReport
import com.example.model.WasteStream
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GreenBinRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.GET, docRef.path, uid)
                }
        )
    }

    suspend fun saveUserProfile(
        displayName: String,
        zone: NeighborhoodZone,
        streetAddress: String,
        remindersEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "NammaKuppai Resident" }.take(80)
            val cleanAddress = streetAddress.trim().take(160)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "neighborhoodZone" to zone.id,
                    "streetAddress" to cleanAddress,
                    "remindersEnabled" to remindersEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "neighborhoodZone" to zone.id,
                        "streetAddress" to cleanAddress,
                        "remindersEnabled" to remindersEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeReports(userId: String): Flow<List<WasteReport>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("users").document(uid).collection("reports")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WasteReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun createReport(
        issueType: ReportIssueType,
        location: String,
        description: String,
        severity: ReportSeverity,
        anonymous: Boolean,
        beforePhotoUri: String,
        photoData: String = "",
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0,
        reporterName: String = "NammaKuppai Resident",
        neighborhoodZone: NeighborhoodZone = NeighborhoodZone.CHENNAI_CENTRAL
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports"
        return try {
            val uid = requireUserId()
            val cleanLocation = location.trim()
            val cleanDesc = description.trim()
            val cleanPhotoUri = beforePhotoUri.trim().take(400)
            val cleanPhotoData = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
            val cleanVoiceData = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
            val boundedVoiceSec = if (cleanVoiceData.isNotEmpty()) voiceNoteDurationSec.coerceIn(1, 35).toLong() else 0L
            require(cleanLocation.length in 3..160) { "Location must be between 3 and 160 characters." }
            require(cleanDesc.length in 2..400) { "Description must be between 2 and 400 characters." }

            val docId = db.collection("dispatchReports").document().id
            val userDocRef = db.collection("users").document(uid).collection("reports").document(docId)
            val dispatchDocRef = db.collection("dispatchReports").document(docId)
            docPath = userDocRef.path

            val reporterLabel = if (anonymous) {
                "Anonymous Resident"
            } else {
                reporterName.trim().ifBlank {
                    auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Resident"
                }.take(80)
            }

            val userPayload = buildMap<String, Any> {
                put("userId", uid)
                put("issueType", issueType.id)
                put("location", cleanLocation)
                put("description", cleanDesc)
                put("severity", severity.id)
                put("status", ReportStatus.REPORTED.id)
                put("anonymous", anonymous)
                if (cleanPhotoUri.isNotEmpty()) put("beforePhotoUri", cleanPhotoUri)
                if (cleanPhotoData.isNotEmpty()) put("photoData", cleanPhotoData)
                if (cleanVoiceData.isNotEmpty()) {
                    put("voiceNoteData", cleanVoiceData)
                    put("voiceNoteDurationSec", boundedVoiceSec)
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val dispatchPayload = buildMap<String, Any> {
                put("userId", uid)
                put("reporterLabel", reporterLabel)
                put("neighborhoodZone", neighborhoodZone.id)
                put("issueType", issueType.id)
                put("location", cleanLocation)
                put("description", cleanDesc)
                put("severity", severity.id)
                put("status", ReportStatus.REPORTED.id)
                put("anonymous", anonymous)
                if (cleanPhotoUri.isNotEmpty()) put("beforePhotoUri", cleanPhotoUri)
                if (cleanPhotoData.isNotEmpty()) put("photoData", cleanPhotoData)
                if (cleanVoiceData.isNotEmpty()) {
                    put("voiceNoteData", cleanVoiceData)
                    put("voiceNoteDurationSec", boundedVoiceSec)
                }
                put("assignedToId", "")
                put("assignedToName", "")
                put("resolutionNote", "")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.batch().apply {
                set(userDocRef, userPayload)
                set(dispatchDocRef, dispatchPayload)
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "Report ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("reports").document(reportId)
            val dispatchRef = db.collection("dispatchReports").document(reportId)
            docPath = docRef.path
            val hasDispatch = dispatchRef.get().await().exists()
            db.batch().apply {
                delete(docRef)
                if (hasDispatch) delete(dispatchRef)
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeDispatchReportsForCitizen(userId: String): Flow<List<DispatchReport>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("dispatchReports")
        emitAll(
            colRef.whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DispatchReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    fun observeScrapRequests(userId: String): Flow<List<ScrapPickupRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("users").document(uid).collection("scrapRequests")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScrapPickupRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun createScrapPickupRequest(
        itemsSummary: String,
        bagSize: ScrapBagSize,
        address: String,
        dealer: ScrapDealer
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scrapRequests"
        return try {
            val uid = requireUserId()
            val cleanItems = itemsSummary.trim().take(200)
            val cleanAddress = address.trim().take(160)
            require(cleanItems.length >= 2) { "Select at least one scrap item." }
            require(cleanAddress.length >= 3) { "Enter a valid street address." }

            val docRef = db.collection("users").document(uid).collection("scrapRequests").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "itemsSummary" to cleanItems,
                "bagSize" to bagSize.id,
                "address" to cleanAddress,
                "dealerId" to dealer.id.take(80),
                "dealerName" to dealer.name.trim().ifBlank { "Local Scrap Dealer" }.take(100),
                "dealerPhone" to dealer.phone.trim().take(24),
                "status" to "REQUESTED",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyScrapVerifications(userId: String): Flow<List<ScrapVerificationRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("scrapVerifications")
        emitAll(
            colRef.whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScrapVerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun submitScrapVerification(
        userName: String,
        itemsSummary: String,
        bagSize: ScrapBagSize,
        address: String,
        dealerName: String,
        photoData: String
    ): Result<Unit> {
        var docPath = "scrapVerifications"
        return try {
            val uid = requireUserId()
            val cleanName = userName.trim().ifBlank {
                auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Citizen"
            }.take(80)
            val cleanItems = itemsSummary.trim().take(200)
            val cleanAddress = address.trim().take(160)
            val cleanDealer = dealerName.trim().ifBlank { "Local Scrap Dealer" }.take(100)
            val cleanPhoto = photoData.trim()
            require(cleanItems.length >= 2) { "Select at least one scrap item." }
            require(cleanAddress.length >= 3) { "Enter a valid street address." }
            require(cleanPhoto.length in 100..200_000) { "Please attach a clear photo of your scrap bundle." }

            val docRef = db.collection("scrapVerifications").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to cleanName,
                    "itemsSummary" to cleanItems,
                    "bagSize" to bagSize.id,
                    "address" to cleanAddress,
                    "dealerName" to cleanDealer,
                    "photoData" to cleanPhoto,
                    "status" to ScrapVerificationStatus.PENDING.id,
                    "pointsAwarded" to 0L,
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observePublicDustbins(): Flow<List<PublicDustbin>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("publicDustbins")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicDustbin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun addPublicDustbin(
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String = "",
        isOfficial: Boolean = false
    ): Result<PublicDustbin> {
        var docPath = "publicDustbins"
        return try {
            val uid = requireUserId()
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Invalid GPS coordinates." }
            val docRef = db.collection("publicDustbins").document()
            docPath = docRef.path
            val cleanNote = note.trim().take(160)
            val cleanArea = areaLabel.trim().take(120)
            val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 195_000 }.orEmpty()
            val payload = buildMap<String, Any> {
                put("createdBy", uid)
                put("binType", binType.id)
                put("latitude", latitude)
                put("longitude", longitude)
                put("note", cleanNote)
                put("areaLabel", cleanArea)
                if (cleanPhoto.isNotEmpty()) put("photoData", cleanPhoto)
                put("status", DustbinStatus.NORMAL.id)
                put("isOfficial", isOfficial)
                put("reportedBy", "")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(
                PublicDustbin(
                    id = docRef.id,
                    createdBy = uid,
                    binType = binType.id,
                    latitude = latitude,
                    longitude = longitude,
                    note = cleanNote,
                    areaLabel = cleanArea,
                    photoData = cleanPhoto,
                    status = DustbinStatus.NORMAL.id,
                    isOfficial = isOfficial
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reportDustbinOverflow(
        dustbinDocId: String,
        binName: String,
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        landmark: String,
        overflowPhotoData: String,
        reporterName: String,
        neighborhoodZone: NeighborhoodZone
    ): Result<Unit> {
        var docPath = "publicDustbins/$dustbinDocId"
        return try {
            val uid = requireUserId()
            val cleanPhoto = overflowPhotoData.takeIf { it.isNotBlank() && it.length <= 195_000 }.orEmpty()
            val cleanLocation = LocationHelper.formatAddressWithCoords(
                streetAddress = landmark.ifBlank { binName },
                latitude = latitude,
                longitude = longitude
            )
            val cleanDesc = "Overflowing ${binType.labelEn}: $binName".take(400)
            val cleanReporter = reporterName.trim().ifBlank { "NammaKuppai Resident" }.take(80)

            val reportRef = db.collection("users").document(uid).collection("reports").document()
            val dispatchRef = db.collection("dispatchReports").document(reportRef.id)

            val batch = db.batch()
            if (dustbinDocId.isNotBlank()) {
                val binRef = db.collection("publicDustbins").document(dustbinDocId)
                docPath = binRef.path
                val binUpdate = buildMap<String, Any> {
                    put("status", DustbinStatus.OVERFLOWING.id)
                    put("reportedBy", uid)
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (cleanPhoto.isNotEmpty()) put("overflowPhotoData", cleanPhoto)
                }
                batch.update(binRef, binUpdate)
            }

            val reportPayload = buildMap<String, Any> {
                put("userId", uid)
                put("issueType", ReportIssueType.OVERFLOWING_BIN.id)
                put("location", cleanLocation)
                put("description", cleanDesc)
                put("severity", ReportSeverity.HIGH.id)
                put("status", ReportStatus.REPORTED.id)
                put("anonymous", false)
                if (cleanPhoto.isNotEmpty()) put("photoData", cleanPhoto)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val dispatchPayload = buildMap<String, Any> {
                put("userId", uid)
                put("reporterLabel", cleanReporter)
                put("neighborhoodZone", neighborhoodZone.id)
                put("issueType", ReportIssueType.OVERFLOWING_BIN.id)
                put("location", cleanLocation)
                put("description", cleanDesc)
                put("severity", ReportSeverity.HIGH.id)
                put("status", ReportStatus.REPORTED.id)
                put("anonymous", false)
                if (cleanPhoto.isNotEmpty()) put("photoData", cleanPhoto)
                put("assignedToId", "")
                put("assignedToName", "")
                put("resolutionNote", "")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(reportRef, reportPayload)
            batch.set(dispatchRef, dispatchPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("communityPosts")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<CommunityComment>> = flow {
        val uid = requireUserId()
        require(postId.isNotBlank()) { "Post ID must not be blank." }
        val colRef = db.collection("communityPosts").document(postId).collection("comments")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CommunityComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun createCommunityPost(
        authorName: String,
        authorRole: String = "Citizen",
        authorPhotoUrl: String = "",
        wardOrStreet: String,
        tag: CommunityTag,
        caption: String,
        photoData: String,
        beforePhotoData: String = "",
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0
    ): Result<Unit> {
        var docPath = "communityPosts"
        return try {
            val uid = requireUserId()
            val cleanName = authorName.trim().ifBlank {
                auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Citizen"
            }.take(80)
            val cleanRole = when (authorRole) {
                "Admin", "Volunteer", "Citizen" -> authorRole
                else -> "Citizen"
            }
            val cleanPhotoUrl = authorPhotoUrl.ifBlank {
                auth.currentUser?.photoUrl?.toString().orEmpty()
            }.take(512)
            val cleanWard = wardOrStreet.trim().take(160)
            val cleanCaption = caption.trim().ifBlank {
                if (voiceNoteData.isNotBlank()) "Voice update • ${tag.labelEn}" else tag.labelEn
            }.take(500)
            val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
            val cleanBeforePhoto = beforePhotoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
            val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
            val cleanVoiceDur = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(0, 35) else 0
            require(cleanCaption.length >= 2) { "Caption must be at least 2 characters." }

            val docRef = db.collection("communityPosts").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("authorId", uid)
                put("authorName", cleanName)
                put("authorRole", cleanRole)
                if (cleanPhotoUrl.isNotEmpty()) put("authorPhotoUrl", cleanPhotoUrl)
                put("wardOrStreet", cleanWard)
                put("tag", tag.id)
                put("caption", cleanCaption)
                if (cleanPhoto.isNotEmpty()) put("photoData", cleanPhoto)
                if (cleanBeforePhoto.isNotEmpty()) put("beforePhotoData", cleanBeforePhoto)
                if (cleanVoice.isNotEmpty()) {
                    put("voiceNoteData", cleanVoice)
                    put("voiceNoteDurationSec", cleanVoiceDur)
                }
                put("likesCount", 0L)
                put("likedBy", emptyList<String>())
                put("commentsCount", 0L)
                put("sharesCount", 0L)
                put("reported", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAppreciatePost(postId: String): Result<Unit> {
        val docPath = "communityPosts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank." }
            val postRef = db.collection("communityPosts").document(postId)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                val existingLikedBy = (snapshot.get("likedBy") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val updatedLikedBy = if (uid in existingLikedBy) {
                    existingLikedBy.filter { it != uid }
                } else {
                    (existingLikedBy + uid).distinct()
                }
                transaction.update(
                    postRef,
                    mapOf(
                        "likedBy" to updatedLikedBy,
                        "likesCount" to updatedLikedBy.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementCommunityShare(postId: String): Result<Unit> {
        val docPath = "communityPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank." }
            val postRef = db.collection("communityPosts").document(postId)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(postRef)
                val current = snapshot.getLong("sharesCount") ?: 0L
                transaction.update(
                    postRef,
                    mapOf(
                        "sharesCount" to current + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reportCommunityPost(postId: String): Result<Unit> {
        val docPath = "communityPosts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank." }
            db.collection("communityPosts").document(postId).update(
                mapOf(
                    "reported" to true,
                    "reportedBy" to uid,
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

    suspend fun addCommunityComment(
        postId: String,
        authorName: String,
        text: String,
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0
    ): Result<Unit> {
        val docPath = "communityPosts/$postId/comments"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank." }
            val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
            val cleanVoiceDur = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(0, 35) else 0
            val cleanText = text.trim().ifBlank {
                if (cleanVoice.isNotEmpty()) "Voice reply" else ""
            }.take(280)
            val cleanName = authorName.trim().ifBlank {
                auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Citizen"
            }.take(80)
            require(cleanText.isNotEmpty()) { "Comment must not be blank." }

            val postRef = db.collection("communityPosts").document(postId)
            val commentRef = postRef.collection("comments").document()
            val payload = buildMap<String, Any> {
                put("postId", postId)
                put("authorId", uid)
                put("authorName", cleanName)
                put("text", cleanText)
                if (cleanVoice.isNotEmpty()) {
                    put("voiceNoteData", cleanVoice)
                    put("voiceNoteDurationSec", cleanVoiceDur)
                }
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.batch().apply {
                set(commentRef, payload)
                update(
                    postRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val docPath = "communityPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank." }
            db.collection("communityPosts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordTabExplored(
        tabId: String,
        allTabsCount: Int,
        fallbackAddress: String
    ): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val existingTabs = if (existing.exists()) {
                (existing.get("exploredTabs") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            } else {
                emptyList()
            }
            if (tabId in existingTabs) {
                return Result.success(0)
            }
            val updatedTabs = (existingTabs + tabId).distinct().take(10)
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Resident"),
                        "neighborhoodZone" to NeighborhoodZone.CHENNAI_CENTRAL.id,
                        "streetAddress" to fallbackAddress.trim().take(160),
                        "remindersEnabled" to true,
                        "cleanStreakDays" to 0L,
                        "lastStreakDate" to "",
                        "exploredTabs" to updatedTabs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "exploredTabs" to updatedTabs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val bonus = if (updatedTabs.size >= allTabsCount) 25L else 0L
            val earned = 10L + bonus
            logWasteDiversion(
                stream = WasteStream.EXPLORER,
                itemLabel = if (bonus > 0L) "Explored All $allTabsCount App Sections" else "Explored Section: $tabId",
                weightKg = 1.0,
                ecoPoints = earned
            )
            Result.success(earned.toInt())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkInCleanStreak(todayIso: String, yesterdayIso: String, fallbackAddress: String): Result<Long> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val currentStreak = (existing.get("cleanStreakDays") as? Number)?.toLong() ?: 0L
            val lastDate = existing.getString("lastStreakDate").orEmpty()
            if (lastDate == todayIso) {
                return Result.success(0L)
            }
            val nextStreak = if (lastDate == yesterdayIso) (currentStreak + 1L).coerceAtMost(3650L) else (currentStreak + 1L).coerceAtMost(3650L)
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Resident"),
                        "neighborhoodZone" to NeighborhoodZone.CHENNAI_CENTRAL.id,
                        "streetAddress" to fallbackAddress.trim().take(160),
                        "remindersEnabled" to true,
                        "cleanStreakDays" to nextStreak,
                        "lastStreakDate" to todayIso,
                        "exploredTabs" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "cleanStreakDays" to nextStreak,
                        "lastStreakDate" to todayIso,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logWasteDiversion(
                stream = WasteStream.COMPOST,
                itemLabel = "Clean Segregation Day #$nextStreak",
                weightKg = 1.5,
                ecoPoints = 10L
            )
            Result.success(nextStreak)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeWasteLogs(userId: String): Flow<List<WasteLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("users").document(uid).collection("wasteLogs")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WasteLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun logWasteDiversion(
        stream: WasteStream,
        itemLabel: String,
        weightKg: Double,
        ecoPoints: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wasteLogs"
        return try {
            val uid = requireUserId()
            val cleanLabel = itemLabel.trim()
            require(cleanLabel.length in 2..80) { "Item label must be between 2 and 80 characters." }
            val boundedWeight = weightKg.coerceIn(0.1, 200.0)
            val boundedPoints = ecoPoints.coerceIn(1L, 1000L)

            val docRef = db.collection("users").document(uid).collection("wasteLogs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "stream" to stream.id,
                "itemLabel" to cleanLabel,
                "weightKg" to boundedWeight,
                "ecoPoints" to boundedPoints,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(userId: String): Flow<List<CivicStanding>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("leaderboard")
        emitAll(
            colRef.orderBy("ecoPoints", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CivicStanding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun upsertCivicStanding(standing: CivicStanding): Result<Unit> {
        var docPath = "leaderboard/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = standing.displayName.trim().ifBlank { "NammaKuppai Resident" }.take(80)
            val cleanStreet = standing.streetName.trim().take(160)
            val docRef = db.collection("leaderboard").document(uid)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "streetName" to cleanStreet,
                "ecoPoints" to standing.ecoPoints.coerceIn(0L, 500_000L),
                "cleanStreakDays" to standing.cleanStreakDays.coerceIn(0L, 3650L),
                "pickupsCompleted" to standing.pickupsCompleted.coerceIn(0L, 10_000L),
                "reportsCount" to standing.reportsCount.coerceIn(0L, 10_000L),
                "cleanedSpotsCount" to standing.cleanedSpotsCount.coerceIn(0L, 10_000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeChatThread(threadId: String): Flow<ChatThread?> = flow {
        val uid = requireUserId()
        val ref = db.collection("chatThreads").document(threadId)
        emitAll(
            ref.snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = snap.id)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.GET, ref.path, uid)
                }
        )
    }

    fun observeChatMessages(threadId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("chatThreads").document(threadId).collection("messages")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(120)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    fun observeMyChatBan(userId: String): Flow<ChatBan?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val ref = db.collection("chatBans").document(uid)
        emitAll(
            ref.snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ChatBan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = snap.id)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.GET, ref.path, uid)
                }
        )
    }

    suspend fun sendChatMessage(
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
            val uid = requireUserId()
            val cleanSender = senderName.trim().ifBlank {
                auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Resident"
            }.take(80)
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
                put("senderIsAdmin", false)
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
                    val ownerId = if (threadType == ChatThreadType.COMMUNITY) {
                        ChatConstants.COMMUNITY_THREAD_ID
                    } else {
                        uid
                    }
                    val ownerName = if (threadType == ChatThreadType.COMMUNITY) {
                        "Community Chat"
                    } else {
                        cleanSender
                    }
                    set(
                        threadRef,
                        mapOf(
                            "threadType" to threadType.id,
                            "ownerId" to ownerId,
                            "ownerName" to ownerName,
                            "lastMessagePreview" to preview,
                            "lastSenderId" to uid,
                            "lastSenderName" to cleanSender,
                            "lastSenderIsAdmin" to false,
                            "locked" to false,
                            "unreadByAdmin" to 1L,
                            "unreadByOwner" to 0L,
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
                            "lastSenderIsAdmin" to false,
                            "unreadByAdmin" to FieldValue.increment(1L),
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

    suspend fun markSupportThreadRead(threadId: String): Result<Unit> {
        val docPath = "chatThreads/$threadId"
        return try {
            requireUserId()
            val ref = db.collection("chatThreads").document(threadId)
            val snap = ref.get().await()
            if (snap.exists() && (snap.getLong("unreadByOwner") ?: 0L) > 0L) {
                ref.update(
                    mapOf(
                        "unreadByOwner" to 0L,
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

    suspend fun reportChatMessage(
        threadId: String,
        message: ChatMessage,
        reporterName: String,
        reason: String
    ): Result<Unit> {
        var docPath = "chatReports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().ifBlank { "Inappropriate content" }.take(200)
            val cleanReporter = reporterName.trim().ifBlank { "NammaKuppai Resident" }.take(80)
            val preview = when (ChatMessageType.fromRaw(message.messageType)) {
                ChatMessageType.IMAGE -> if (message.text.isNotBlank()) "Photo: ${message.text}" else "Photo message"
                ChatMessageType.VOICE -> "Voice note (${message.voiceNoteDurationSec}s)"
                ChatMessageType.TEXT -> message.text
            }.take(200)

            val reportRef = db.collection("chatReports").document()
            val msgRef = db.collection("chatThreads").document(threadId)
                .collection("messages").document(message.id)
            val threadRef = db.collection("chatThreads").document(threadId)
            docPath = reportRef.path

            val reportPayload = mapOf(
                "threadId" to threadId,
                "messageId" to message.id,
                "reporterId" to uid,
                "reporterName" to cleanReporter,
                "senderId" to message.senderId,
                "senderName" to message.senderName.ifBlank { "Resident" }.take(80),
                "messagePreview" to preview,
                "reason" to cleanReason,
                "status" to ChatReportStatus.OPEN.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.batch().apply {
                set(reportRef, reportPayload)
                update(
                    msgRef,
                    mapOf(
                        "reported" to true,
                        "reportReason" to cleanReason,
                        "reportedBy" to uid
                    )
                )
                update(
                    threadRef,
                    mapOf(
                        "reportedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(threadId: String, messageId: String): Result<Unit> {
        val docPath = "chatThreads/$threadId/messages/$messageId"
        return try {
            requireUserId()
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

    fun observeWardBroadcasts(userId: String): Flow<List<WardBroadcast>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("wardBroadcasts")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WardBroadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    fun observeWardSchedule(zoneId: String): Flow<WardSchedule?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("wardSchedules").document(zoneId)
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

    fun observeReuseItems(): Flow<List<ReuseItem>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("reuseItems")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReuseItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun createReuseItem(
        ownerName: String,
        wardOrStreet: String,
        zone: NeighborhoodZone,
        category: ReuseCategory,
        title: String,
        photoData: String,
        contactPhone: String
    ): Result<Unit> {
        var docPath = "reuseItems"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            val cleanName = ownerName.trim().ifBlank {
                auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Resident"
            }.take(80)
            val cleanWard = wardOrStreet.trim().take(160)
            val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
            val cleanPhone = contactPhone.trim().take(24)

            val itemRef = db.collection("reuseItems").document()
            val logRef = db.collection("users").document(uid).collection("wasteLogs").document()
            docPath = itemRef.path

            val itemPayload = buildMap<String, Any> {
                put("ownerId", uid)
                put("ownerName", cleanName)
                put("wardOrStreet", cleanWard)
                put("neighborhoodZone", zone.id)
                put("category", category.id)
                put("title", cleanTitle)
                if (cleanPhoto.isNotEmpty()) put("photoData", cleanPhoto)
                put("contactPhone", cleanPhone)
                put("status", ReuseStatus.AVAILABLE.id)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val ecoLogPayload = mapOf(
                "userId" to uid,
                "stream" to WasteStream.COMMUNITY.id,
                "itemLabel" to "Reuse: $cleanTitle".take(80),
                "weightKg" to 1.0,
                "ecoPoints" to 15L,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.batch().apply {
                set(itemRef, itemPayload)
                set(logRef, ecoLogPayload)
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReuseItemStatus(itemId: String, status: ReuseStatus): Result<Unit> {
        val docPath = "reuseItems/$itemId"
        return try {
            requireUserId()
            db.collection("reuseItems").document(itemId).update(
                mapOf(
                    "status" to status.id,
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

    suspend fun deleteReuseItem(itemId: String): Result<Unit> {
        val docPath = "reuseItems/$itemId"
        return try {
            requireUserId()
            db.collection("reuseItems").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyRedemptions(userId: String): Flow<List<RewardRedemption>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("rewardRedemptions")
        emitAll(
            colRef.whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RewardRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowException(error, OperationType.LIST, colRef.path, uid)
                }
        )
    }

    suspend fun submitRewardRedemption(
        userName: String,
        wardOrStreet: String,
        zone: NeighborhoodZone,
        rewardType: RewardItemType,
        rewardTitle: String,
        upiId: String
    ): Result<Unit> {
        var docPath = "rewardRedemptions"
        return try {
            val uid = requireUserId()
            val cleanName = userName.trim().ifBlank {
                auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Citizen"
            }.take(80)
            val cleanWard = wardOrStreet.trim().take(160)
            val cleanTitle = rewardTitle.trim().take(100)
            val cleanUpi = upiId.trim().take(100)
            if (rewardType.requiresUpi) {
                require(cleanUpi.contains("@") && cleanUpi.length >= 5) {
                    "Please enter a valid UPI ID (e.g., name@upi)."
                }
            }
            require(cleanTitle.length >= 2) { "Reward title must not be empty." }

            val docRef = db.collection("rewardRedemptions").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to cleanName,
                    "wardOrStreet" to cleanWard,
                    "neighborhoodZone" to zone.id,
                    "rewardType" to rewardType.id,
                    "rewardTitle" to cleanTitle,
                    "pointsCost" to rewardType.pointsCost,
                    "upiId" to cleanUpi,
                    "status" to RewardRedemptionStatus.PENDING.id,
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeOfficialContacts(): Flow<List<OfficialContact>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("officialContacts")
        emitAll(
            colRef.limit(300)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OfficialContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<OfficialContact> { OfficialLevel.fromRaw(it.level).rank }
                                .thenBy { it.district }
                                .thenByDescending { it.verified }
                        )
                }
                .catch { error -> handleFlowException(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    suspend fun addOfficialContact(
        district: String,
        level: OfficialLevel,
        designation: String,
        officerName: String,
        localBodyName: String,
        phone: String,
        email: String,
        officeAddress: String,
        submittedByName: String
    ): Result<Unit> {
        var docPath = "officialContacts"
        return try {
            val uid = requireUserId()
            val cleanDistrict = district.trim().take(60)
            val cleanDesignation = designation.trim().take(100)
            val cleanPhone = phone.trim().take(40)
            require(cleanDistrict.length >= 2) { "District is required." }
            require(cleanDesignation.length >= 2) { "Designation is required." }
            require(cleanPhone.length >= 3) { "Phone number is required." }

            val docRef = db.collection("officialContacts").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "district" to cleanDistrict,
                    "level" to level.id,
                    "designation" to cleanDesignation,
                    "officerName" to officerName.trim().take(100),
                    "localBodyName" to localBodyName.trim().take(120),
                    "phone" to cleanPhone,
                    "email" to email.trim().take(120),
                    "officeAddress" to officeAddress.trim().take(200),
                    "verified" to false,
                    "submittedBy" to uid,
                    "submittedByName" to submittedByName.trim().ifBlank { "Citizen" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOfficialContact(contactId: String): Result<Unit> {
        val docPath = "officialContacts/$contactId"
        return try {
            requireUserId()
            db.collection("officialContacts").document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAppPublicSettings(): Flow<AppPublicSettings> = flow {
        val uid = requireUserId()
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
                .catch { error ->
                    if (error is CancellationException) throw error
                    handleFlowException(error, OperationType.GET, docRef.path, uid)
                }
        )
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
