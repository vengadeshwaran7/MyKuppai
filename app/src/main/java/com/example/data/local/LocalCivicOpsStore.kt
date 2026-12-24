package com.example.data.local

import android.content.Context
import com.example.data.CollectorAttendanceRepository
import com.example.data.DustbinLocalCache
import com.example.model.AppPublicSettings
import com.example.model.AttendanceStatus
import com.example.model.BigBusiness
import com.example.model.BroadcastPriority
import com.example.model.BusinessSector
import com.example.model.ChatBan
import com.example.model.ChatConstants
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatReport
import com.example.model.ChatReportStatus
import com.example.model.ChatThread
import com.example.model.ChatThreadType
import com.example.model.CivicStanding
import com.example.model.CollectorAttendanceRecord
import com.example.model.CollectorRole
import com.example.model.CollectorShift
import com.example.model.CommunityComment
import com.example.model.CommunityPost
import com.example.model.CommunityTag
import com.example.model.ComplianceStatus
import com.example.model.CreditListingStatus
import com.example.model.CreditListingType
import com.example.model.DispatchReport
import com.example.model.DustbinRequest
import com.example.model.DustbinRequestStatus
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.GarbageCollector
import com.example.model.GovernanceTier
import com.example.model.GreenCreditListing
import com.example.model.GreenCreditTrade
import com.example.model.NationalDirective
import com.example.model.NeighborhoodZone
import com.example.model.OfficialContact
import com.example.model.OfficialLevel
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
import com.example.model.VanLocation
import com.example.model.WardBroadcast
import com.example.model.WardSchedule
import com.example.model.WasteLog
import com.example.model.WasteReport
import com.example.model.WasteStream
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

const val LOCAL_CITIZEN_USER_ID = "local_citizen"

data class LocalOpsSnapshot(
    val profile: UserProfile = UserProfile(
        userId = LOCAL_CITIZEN_USER_ID,
        displayName = "NammaKuppai Citizen",
        neighborhoodZone = NeighborhoodZone.CHENNAI_CENTRAL.id,
        streetAddress = "Ward 102 • Anna Nagar East, Chennai",
        remindersEnabled = true,
        cleanStreakDays = 3L,
        lastStreakDate = ""
    ),
    val reports: List<WasteReport> = emptyList(),
    val dispatchReports: List<DispatchReport> = emptyList(),
    val wasteLogs: List<WasteLog> = emptyList(),
    val leaderboard: List<CivicStanding> = emptyList(),
    val publicDustbins: List<PublicDustbin> = emptyList(),
    val dustbinRequests: List<DustbinRequest> = emptyList(),
    val dustbinUserRatings: Map<String, Int> = emptyMap(),
    val reportFeedbackMap: Map<String, Boolean> = emptyMap(),
    val wardBroadcasts: List<WardBroadcast> = emptyList(),
    val wardSchedules: Map<String, WardSchedule> = emptyMap(),
    val scrapRequests: List<ScrapPickupRequest> = emptyList(),
    val scrapVerifications: List<ScrapVerificationRequest> = emptyList(),
    val communityPosts: List<CommunityPost> = emptyList(),
    val communityComments: Map<String, List<CommunityComment>> = emptyMap(),
    val chatThreads: List<ChatThread> = emptyList(),
    val chatMessages: Map<String, List<ChatMessage>> = emptyMap(),
    val chatReports: List<ChatReport> = emptyList(),
    val chatBans: List<ChatBan> = emptyList(),
    val reuseItems: List<ReuseItem> = emptyList(),
    val redemptions: List<RewardRedemption> = emptyList(),
    val officialContacts: List<OfficialContact> = emptyList(),
    val appPublicSettings: AppPublicSettings = AppPublicSettings(),
    val collectors: List<GarbageCollector> = emptyList(),
    val attendanceByDate: Map<String, List<CollectorAttendanceRecord>> = emptyMap(),
    val bigBusinesses: List<BigBusiness> = emptyList(),
    val gcListings: List<GreenCreditListing> = emptyList(),
    val gcTrades: List<GreenCreditTrade> = emptyList(),
    val nationalDirectives: List<NationalDirective> = emptyList(),
    val activeVans: List<VanLocation> = emptyList()
)

/**
 * Local-first reactive civic operations engine used whenever Google Sign-In is skipped or unavailable.
 * Keeps Citizen, Worker, and the full 9-tab Admin dashboard synchronized across restarts with realistic seed data.
 */
object LocalCivicOpsStore {
    private const val PREFS_NAME = "nammakuppai_civic_ops_v1"
    private const val KEY_SNAPSHOT = "ops_snapshot_json"

    private val lock = Any()
    @Volatile
    private var initialized = false
    private val _state = MutableStateFlow(LocalOpsSnapshot())
    val state: StateFlow<LocalOpsSnapshot> = _state.asStateFlow()

    fun ensureLoaded(context: Context): LocalOpsSnapshot {
        if (initialized) return _state.value
        synchronized(lock) {
            if (initialized) return _state.value
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_SNAPSHOT, null)
            val loaded = if (raw.isNullOrBlank()) {
                createSeededSnapshot(appCtx)
            } else {
                decodeSnapshot(raw, appCtx)
            }
            val withLeaderboard = loaded.copy(leaderboard = buildLeaderboard(loaded))
            _state.value = withLeaderboard
            if (raw.isNullOrBlank()) {
                prefs.edit().putString(KEY_SNAPSHOT, encodeSnapshot(withLeaderboard)).apply()
            }
            DustbinLocalCache.saveAll(appCtx, withLeaderboard.publicDustbins)
            initialized = true
            return withLeaderboard
        }
    }

    internal fun resetForTesting(context: Context) {
        synchronized(lock) {
            initialized = false
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().apply()
            ensureLoaded(context)
        }
    }

    private fun updateAndPersist(
        context: Context,
        transform: (LocalOpsSnapshot) -> LocalOpsSnapshot
    ): LocalOpsSnapshot {
        synchronized(lock) {
            val current = ensureLoaded(context)
            val nextRaw = transform(current)
            val next = nextRaw.copy(leaderboard = buildLeaderboard(nextRaw))
            _state.value = next
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_SNAPSHOT, encodeSnapshot(next)).apply()
            return next
        }
    }

    private fun ts(millis: Long = System.currentTimeMillis()): Timestamp = Timestamp(Date(millis))
    private fun tsSec(millis: Long?): Long = millis ?: System.currentTimeMillis()
    private fun genId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    // -------------------- CITIZEN OPERATIONS --------------------

    fun saveUserProfile(
        context: Context,
        displayName: String,
        zone: NeighborhoodZone,
        streetAddress: String,
        remindersEnabled: Boolean
    ): Result<Unit> = runCatching {
        val cleanName = displayName.trim().ifBlank { "NammaKuppai Citizen" }.take(80)
        val cleanAddress = streetAddress.trim().take(160)
        val now = ts()
        updateAndPersist(context) { snap ->
            snap.copy(
                profile = snap.profile.copy(
                    userId = LOCAL_CITIZEN_USER_ID,
                    displayName = cleanName,
                    neighborhoodZone = zone.id,
                    streetAddress = cleanAddress,
                    remindersEnabled = remindersEnabled,
                    createdAt = snap.profile.createdAt ?: now,
                    updatedAt = now
                )
            )
        }
    }

    fun createReport(
        context: Context,
        issueType: ReportIssueType,
        location: String,
        description: String,
        severity: ReportSeverity,
        anonymous: Boolean,
        beforePhotoUri: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        reporterName: String,
        neighborhoodZone: NeighborhoodZone
    ): Result<Unit> = runCatching {
        val cleanLoc = location.trim()
        val cleanDesc = description.trim()
        require(cleanLoc.length in 3..160) { "Location must be between 3 and 160 characters." }
        require(cleanDesc.length in 2..400) { "Description must be between 2 and 400 characters." }
        val now = ts()
        val docId = genId("rep")
        val cleanPhotoUri = beforePhotoUri.trim().take(400)
        val cleanPhotoData = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
        val cleanVoiceData = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
        val boundedVoiceSec = if (cleanVoiceData.isNotEmpty()) voiceNoteDurationSec.coerceIn(1, 35).toLong() else 0L
        val label = if (anonymous) "Anonymous Resident" else reporterName.trim().ifBlank { "NammaKuppai Resident" }.take(80)

        val wasteReport = WasteReport(
            id = docId,
            userId = LOCAL_CITIZEN_USER_ID,
            issueType = issueType.id,
            location = cleanLoc,
            description = cleanDesc,
            severity = severity.id,
            status = ReportStatus.REPORTED.id,
            anonymous = anonymous,
            beforePhotoUri = cleanPhotoUri,
            photoData = cleanPhotoData,
            voiceNoteData = cleanVoiceData,
            voiceNoteDurationSec = boundedVoiceSec,
            createdAt = now,
            updatedAt = now
        )
        val dispatchReport = DispatchReport(
            id = docId,
            userId = LOCAL_CITIZEN_USER_ID,
            reporterLabel = label,
            neighborhoodZone = neighborhoodZone.id,
            issueType = issueType.id,
            location = cleanLoc,
            description = cleanDesc,
            severity = severity.id,
            status = ReportStatus.REPORTED.id,
            anonymous = anonymous,
            beforePhotoUri = cleanPhotoUri,
            photoData = cleanPhotoData,
            voiceNoteData = cleanVoiceData,
            voiceNoteDurationSec = boundedVoiceSec,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(
                reports = listOf(wasteReport) + snap.reports,
                dispatchReports = listOf(dispatchReport) + snap.dispatchReports
            )
        }
        LocalSuperAppStore.addCitizenTaskReport(
            context = context,
            title = issueType.titleEn,
            location = cleanLoc,
            ward = snapWardLabel(neighborhoodZone),
            description = cleanDesc,
            sourceType = if (issueType == ReportIssueType.OVERFLOWING_BIN) "OVERFLOW_BIN" else "DUMPING_REPORT"
        )
    }

    fun deleteReport(context: Context, reportId: String): Result<Unit> = runCatching {
        require(reportId.isNotBlank()) { "Report ID must not be blank." }
        updateAndPersist(context) { snap ->
            snap.copy(
                reports = snap.reports.filterNot { it.id == reportId },
                dispatchReports = snap.dispatchReports.filterNot { it.id == reportId }
            )
        }
    }

    fun logWasteDiversion(
        context: Context,
        stream: WasteStream,
        itemLabel: String,
        weightKg: Double,
        ecoPoints: Long,
        forcedId: String? = null
    ): Result<Unit> = runCatching {
        val cleanLabel = itemLabel.trim()
        require(cleanLabel.length in 2..80) { "Item label must be between 2 and 80 characters." }
        val log = WasteLog(
            id = forcedId?.takeIf { it.isNotBlank() } ?: genId("log"),
            userId = LOCAL_CITIZEN_USER_ID,
            stream = stream.id,
            itemLabel = cleanLabel,
            weightKg = weightKg.coerceIn(0.1, 200.0),
            ecoPoints = ecoPoints.coerceIn(1L, 1000L),
            createdAt = ts()
        )
        updateAndPersist(context) { snap ->
            val withoutDup = if (forcedId != null) snap.wasteLogs.filterNot { it.id == forcedId } else snap.wasteLogs
            snap.copy(wasteLogs = listOf(log) + withoutDup)
        }
    }

    fun addPublicDustbin(
        context: Context,
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String = "",
        isOfficial: Boolean = false
    ): Result<PublicDustbin> = runCatching {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Invalid GPS coordinates." }
        val now = ts()
        val bin = PublicDustbin(
            id = genId("bin"),
            createdBy = LOCAL_CITIZEN_USER_ID,
            binType = binType.id,
            latitude = latitude,
            longitude = longitude,
            note = note.trim().take(160),
            areaLabel = areaLabel.trim().take(120),
            photoData = photoData.takeIf { it.isNotBlank() && it.length <= 195_000 }.orEmpty(),
            status = DustbinStatus.NORMAL.id,
            isOfficial = isOfficial,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            val nextBins = listOf(bin) + snap.publicDustbins
            DustbinLocalCache.saveAll(context, nextBins)
            snap.copy(publicDustbins = nextBins)
        }
        bin
    }

    fun reportDustbinOverflow(
        context: Context,
        dustbinDocId: String,
        binName: String,
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        landmark: String,
        overflowPhotoData: String,
        reporterName: String,
        neighborhoodZone: NeighborhoodZone
    ): Result<Unit> = runCatching {
        val now = ts()
        val cleanLandmark = landmark.trim().ifBlank { binName }.take(160).let {
            if (it.length < 3) "Ward Bin" else it
        }
        val cleanPhoto = overflowPhotoData.takeIf { it.isNotBlank() && it.length <= 195_000 }.orEmpty()
        val repId = genId("ovf")
        val desc = "Overflowing ${binType.labelEn} reported at $cleanLandmark"
        val report = WasteReport(
            id = repId,
            userId = LOCAL_CITIZEN_USER_ID,
            issueType = ReportIssueType.OVERFLOWING_BIN.id,
            location = cleanLandmark,
            description = desc,
            severity = ReportSeverity.HIGH.id,
            status = ReportStatus.REPORTED.id,
            anonymous = false,
            photoData = cleanPhoto,
            createdAt = now,
            updatedAt = now
        )
        val dispatch = DispatchReport(
            id = repId,
            userId = LOCAL_CITIZEN_USER_ID,
            reporterLabel = reporterName.trim().ifBlank { "NammaKuppai Resident" }.take(80),
            neighborhoodZone = neighborhoodZone.id,
            issueType = ReportIssueType.OVERFLOWING_BIN.id,
            location = cleanLandmark,
            description = desc,
            severity = ReportSeverity.HIGH.id,
            status = ReportStatus.REPORTED.id,
            photoData = cleanPhoto,
            latitude = latitude,
            longitude = longitude,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            val updatedBins = if (dustbinDocId.isNotBlank()) {
                snap.publicDustbins.map { b ->
                    if (b.id == dustbinDocId) {
                        b.copy(
                            status = DustbinStatus.OVERFLOWING.id,
                            overflowPhotoData = cleanPhoto.ifBlank { b.overflowPhotoData },
                            reportedBy = LOCAL_CITIZEN_USER_ID,
                            updatedAt = now
                        )
                    } else b
                }
            } else snap.publicDustbins
            DustbinLocalCache.saveAll(context, updatedBins)
            snap.copy(
                publicDustbins = updatedBins,
                reports = listOf(report) + snap.reports,
                dispatchReports = listOf(dispatch) + snap.dispatchReports
            )
        }
        LocalSuperAppStore.addCitizenTaskReport(
            context = context,
            title = "Overflowing Bin: $binName",
            location = cleanLandmark,
            ward = snapWardLabel(neighborhoodZone),
            description = desc,
            sourceType = "OVERFLOW_BIN"
        )
    }

    fun rateDustbin(context: Context, binId: String, stars: Int): Result<Unit> = runCatching {
        val clamped = stars.coerceIn(1, 5)
        updateAndPersist(context) { snap ->
            val prev = snap.dustbinUserRatings[binId]
            val updatedBins = snap.publicDustbins.map { bin ->
                if (bin.id != binId) bin
                else {
                    val newSum = if (prev != null) {
                        (bin.ratingSum - prev + clamped).coerceAtLeast(clamped.toLong())
                    } else {
                        bin.ratingSum + clamped
                    }
                    val newCount = if (prev != null) {
                        bin.ratingCount.coerceAtLeast(1L)
                    } else {
                        bin.ratingCount + 1L
                    }
                    bin.copy(ratingSum = newSum, ratingCount = newCount, updatedAt = ts())
                }
            }
            DustbinLocalCache.saveAll(context, updatedBins)
            snap.copy(
                publicDustbins = updatedBins,
                dustbinUserRatings = snap.dustbinUserRatings + (binId to clamped)
            )
        }
    }

    fun submitDustbinRequest(
        context: Context,
        userName: String,
        zone: NeighborhoodZone,
        streetOrWard: String,
        binType: DustbinType,
        reason: String,
        latitude: Double,
        longitude: Double,
        photoData: String
    ): Result<String> = runCatching {
        val id = genId("dreq")
        val now = ts()
        val req = DustbinRequest(
            id = id,
            userId = LOCAL_CITIZEN_USER_ID,
            userName = userName.trim().ifBlank { "Citizen" }.take(80),
            neighborhoodZone = zone.id,
            streetOrWard = streetOrWard.trim().take(160),
            binType = binType.id,
            reason = reason.trim().take(300),
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0),
            photoData = photoData.take(195_000),
            status = DustbinRequestStatus.PENDING.id,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(dustbinRequests = listOf(req) + snap.dustbinRequests)
        }
        id
    }

    fun submitReportFeedback(
        context: Context,
        reportId: String,
        reopenRequested: Boolean
    ): Result<Unit> = runCatching {
        val safeId = reportId.take(60).replace(Regex("[^a-zA-Z0-9_-]"), "_")
        updateAndPersist(context) { snap ->
            val nextReports = if (reopenRequested) {
                snap.reports.map {
                    if (it.id == reportId) it.copy(status = ReportStatus.REPORTED.id, updatedAt = ts()) else it
                }
            } else snap.reports
            val nextDispatch = if (reopenRequested) {
                snap.dispatchReports.map {
                    if (it.id == reportId) it.copy(status = ReportStatus.REPORTED.id, updatedAt = ts()) else it
                }
            } else snap.dispatchReports
            snap.copy(
                reports = nextReports,
                dispatchReports = nextDispatch,
                reportFeedbackMap = snap.reportFeedbackMap + (safeId to reopenRequested)
            )
        }
    }

    fun submitCompostProof(
        context: Context,
        photoData: String
    ): Result<String> = runCatching {
        require(photoData.length >= 100) { "Camera proof photo is required" }
        val dateKey = CollectorAttendanceRepository.todayDateKey()
        val id = "${LOCAL_CITIZEN_USER_ID}_$dateKey"
        logWasteDiversion(
            context = context,
            stream = WasteStream.COMPOST,
            itemLabel = "Verified Home Composting",
            weightKg = 1.0,
            ecoPoints = 15L,
            forcedId = "compost_$dateKey"
        )
        id
    }

    fun claimWikiQuizPoints(
        context: Context,
        topicId: String,
        topicTitle: String
    ): Result<Boolean> = runCatching {
        val safeTopic = topicId.take(40).replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val logId = "wiki_quiz_$safeTopic"
        val current = ensureLoaded(context)
        if (current.wasteLogs.any { it.id == logId }) {
            return@runCatching false
        }
        val cleanLabel = "Wiki: ${topicTitle.trim()}".take(78)
        logWasteDiversion(
            context = context,
            stream = WasteStream.EXPLORER,
            itemLabel = cleanLabel,
            weightKg = 0.5,
            ecoPoints = 10L,
            forcedId = logId
        ).getOrThrow()
        true
    }

    fun submitScrapPickupAndVerification(
        context: Context,
        userName: String,
        itemsSummary: String,
        bagSize: ScrapBagSize,
        address: String,
        dealer: ScrapDealer,
        photoData: String
    ): Result<Unit> = runCatching {
        val cleanItems = itemsSummary.trim().take(200)
        val cleanAddr = address.trim().take(160)
        val cleanPhoto = photoData.trim()
        require(cleanItems.length >= 2) { "Select at least one scrap item." }
        require(cleanAddr.length >= 3) { "Enter a valid street address." }
        require(cleanPhoto.length in 100..200_000) { "Please attach a clear photo of your scrap bundle." }
        val now = ts()
        val verif = ScrapVerificationRequest(
            id = genId("scv"),
            userId = LOCAL_CITIZEN_USER_ID,
            userName = userName.trim().ifBlank { "NammaKuppai Citizen" }.take(80),
            itemsSummary = cleanItems,
            bagSize = bagSize.id,
            address = cleanAddr,
            dealerName = dealer.name.trim().ifBlank { "Local Scrap Dealer" }.take(100),
            photoData = cleanPhoto,
            status = ScrapVerificationStatus.PENDING.id,
            createdAt = now,
            updatedAt = now
        )
        val req = ScrapPickupRequest(
            id = genId("scr"),
            userId = LOCAL_CITIZEN_USER_ID,
            itemsSummary = cleanItems,
            bagSize = bagSize.id,
            address = cleanAddr,
            dealerId = dealer.id.take(80),
            dealerName = dealer.name.trim().ifBlank { "Local Scrap Dealer" }.take(100),
            dealerPhone = dealer.phone.trim().take(24),
            status = "REQUESTED",
            createdAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(
                scrapVerifications = listOf(verif) + snap.scrapVerifications,
                scrapRequests = listOf(req) + snap.scrapRequests
            )
        }
    }

    fun createCommunityPost(
        context: Context,
        authorName: String,
        authorRole: String,
        authorPhotoUrl: String,
        wardOrStreet: String,
        tag: CommunityTag,
        caption: String,
        photoData: String,
        beforePhotoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int
    ): Result<Unit> = runCatching {
        val cleanCap = caption.trim().take(320)
        val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
        val cleanBefore = beforePhotoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
        val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
        require(cleanCap.length >= 2 || cleanPhoto.isNotEmpty() || cleanVoice.isNotEmpty()) {
            "Add a caption, photo, or voice note."
        }
        val now = ts()
        val post = CommunityPost(
            id = genId("post"),
            authorId = LOCAL_CITIZEN_USER_ID,
            authorName = authorName.trim().ifBlank { "NammaKuppai Citizen" }.take(80),
            authorRole = authorRole.trim().ifBlank { "Citizen" }.take(40),
            authorPhotoUrl = authorPhotoUrl.take(300),
            wardOrStreet = wardOrStreet.trim().ifBlank { "My Ward" }.take(120),
            tag = tag.id,
            caption = cleanCap,
            photoData = cleanPhoto,
            beforePhotoData = cleanBefore,
            voiceNoteData = cleanVoice,
            voiceNoteDurationSec = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(1, 35).toLong() else 0L,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(communityPosts = listOf(post) + snap.communityPosts)
        }
    }

    fun toggleAppreciatePost(context: Context, postId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                communityPosts = snap.communityPosts.map { p ->
                    if (p.id != postId) p
                    else {
                        val has = LOCAL_CITIZEN_USER_ID in p.likedBy
                        val nextLiked = if (has) p.likedBy - LOCAL_CITIZEN_USER_ID else p.likedBy + LOCAL_CITIZEN_USER_ID
                        val nextCount = if (has) (p.likesCount - 1L).coerceAtLeast(0L) else p.likesCount + 1L
                        p.copy(likedBy = nextLiked, likesCount = nextCount, updatedAt = ts())
                    }
                }
            )
        }
    }

    fun incrementCommunityShare(context: Context, postId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                communityPosts = snap.communityPosts.map { p ->
                    if (p.id == postId) p.copy(sharesCount = p.sharesCount + 1L, updatedAt = ts()) else p
                }
            )
        }
    }

    fun reportCommunityPost(context: Context, postId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                communityPosts = snap.communityPosts.map { p ->
                    if (p.id == postId) p.copy(reported = true, reportedBy = LOCAL_CITIZEN_USER_ID, updatedAt = ts()) else p
                }
            )
        }
    }

    fun addCommunityComment(
        context: Context,
        postId: String,
        authorName: String,
        text: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int
    ): Result<Unit> = runCatching {
        val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
        val cleanText = text.trim().ifBlank { if (cleanVoice.isNotEmpty()) "Voice reply" else "" }.take(280)
        require(cleanText.isNotEmpty()) { "Comment must not be blank." }
        val cmt = CommunityComment(
            id = genId("cmt"),
            postId = postId,
            authorId = LOCAL_CITIZEN_USER_ID,
            authorName = authorName.trim().ifBlank { "NammaKuppai Citizen" }.take(80),
            text = cleanText,
            voiceNoteData = cleanVoice,
            voiceNoteDurationSec = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(0, 35).toLong() else 0L,
            createdAt = ts()
        )
        updateAndPersist(context) { snap ->
            val existing = snap.communityComments[postId].orEmpty()
            snap.copy(
                communityComments = snap.communityComments + (postId to (existing + cmt)),
                communityPosts = snap.communityPosts.map { p ->
                    if (p.id == postId) p.copy(commentsCount = p.commentsCount + 1L, updatedAt = ts()) else p
                }
            )
        }
    }

    fun deleteCommunityPost(context: Context, postId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                communityPosts = snap.communityPosts.filterNot { it.id == postId },
                communityComments = snap.communityComments - postId
            )
        }
    }

    fun sendCitizenChatMessage(
        context: Context,
        threadId: String,
        threadType: ChatThreadType,
        senderName: String,
        messageType: ChatMessageType,
        text: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        replyToPreview: String
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(500)
        val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
        val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
        val boundedVoiceSec = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(1, 35).toLong() else 0L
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
        val cleanSender = senderName.trim().ifBlank { "NammaKuppai Resident" }.take(80)
        val now = ts()
        val msg = ChatMessage(
            id = genId("msg"),
            threadId = threadId,
            senderId = LOCAL_CITIZEN_USER_ID,
            senderName = cleanSender,
            senderIsAdmin = false,
            messageType = messageType.id,
            text = cleanText,
            photoData = cleanPhoto,
            voiceNoteData = cleanVoice,
            voiceNoteDurationSec = boundedVoiceSec,
            replyToPreview = replyToPreview.trim().take(120),
            createdAt = now
        )
        updateAndPersist(context) { snap ->
            val existingMsgs = snap.chatMessages[threadId].orEmpty()
            val updatedThread = snap.chatThreads.firstOrNull { it.id == threadId }?.copy(
                lastMessagePreview = preview,
                lastSenderId = LOCAL_CITIZEN_USER_ID,
                lastSenderName = cleanSender,
                lastSenderIsAdmin = false,
                unreadByAdmin = (snap.chatThreads.first { it.id == threadId }.unreadByAdmin) + 1L,
                updatedAt = now
            ) ?: ChatThread(
                id = threadId,
                threadType = threadType.id,
                ownerId = if (threadType == ChatThreadType.COMMUNITY) ChatConstants.COMMUNITY_THREAD_ID else LOCAL_CITIZEN_USER_ID,
                ownerName = if (threadType == ChatThreadType.COMMUNITY) "Community Chat" else cleanSender,
                lastMessagePreview = preview,
                lastSenderId = LOCAL_CITIZEN_USER_ID,
                lastSenderName = cleanSender,
                lastSenderIsAdmin = false,
                unreadByAdmin = 1L,
                createdAt = now,
                updatedAt = now
            )
            val nextThreads = listOf(updatedThread) + snap.chatThreads.filterNot { it.id == threadId }
            snap.copy(
                chatThreads = nextThreads,
                chatMessages = snap.chatMessages + (threadId to (existingMsgs + msg))
            )
        }
    }

    fun markSupportThreadRead(context: Context, threadId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                chatThreads = snap.chatThreads.map { t ->
                    if (t.id == threadId && t.unreadByOwner > 0L) t.copy(unreadByOwner = 0L, updatedAt = ts()) else t
                }
            )
        }
    }

    fun reportChatMessage(
        context: Context,
        threadId: String,
        message: ChatMessage,
        reporterName: String,
        reason: String
    ): Result<Unit> = runCatching {
        val cleanReason = reason.trim().ifBlank { "Inappropriate content" }.take(200)
        val preview = when (ChatMessageType.fromRaw(message.messageType)) {
            ChatMessageType.IMAGE -> if (message.text.isNotBlank()) "Photo: ${message.text}" else "Photo message"
            ChatMessageType.VOICE -> "Voice note (${message.voiceNoteDurationSec}s)"
            ChatMessageType.TEXT -> message.text
        }.take(200)
        val now = ts()
        val report = ChatReport(
            id = genId("crep"),
            threadId = threadId,
            messageId = message.id,
            reporterId = LOCAL_CITIZEN_USER_ID,
            reporterName = reporterName.trim().ifBlank { "NammaKuppai Resident" }.take(80),
            senderId = message.senderId,
            senderName = message.senderName.ifBlank { "Resident" }.take(80),
            messagePreview = preview,
            reason = cleanReason,
            status = ChatReportStatus.OPEN.id,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            val msgs = snap.chatMessages[threadId].orEmpty().map { m ->
                if (m.id == message.id) m.copy(reported = true, reportReason = cleanReason, reportedBy = LOCAL_CITIZEN_USER_ID) else m
            }
            val threads = snap.chatThreads.map { t ->
                if (t.id == threadId) t.copy(reportedCount = t.reportedCount + 1L, updatedAt = now) else t
            }
            snap.copy(
                chatReports = listOf(report) + snap.chatReports,
                chatMessages = snap.chatMessages + (threadId to msgs),
                chatThreads = threads
            )
        }
    }

    fun deleteChatMessage(context: Context, threadId: String, messageId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            val nextMsgs = snap.chatMessages[threadId].orEmpty().filterNot { it.id == messageId }
            snap.copy(chatMessages = snap.chatMessages + (threadId to nextMsgs))
        }
    }

    fun createReuseItem(
        context: Context,
        ownerName: String,
        wardOrStreet: String,
        zone: NeighborhoodZone,
        category: ReuseCategory,
        title: String,
        photoData: String,
        contactPhone: String
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
        val now = ts()
        val item = ReuseItem(
            id = genId("reuse"),
            ownerId = LOCAL_CITIZEN_USER_ID,
            ownerName = ownerName.trim().ifBlank { "NammaKuppai Citizen" }.take(80),
            wardOrStreet = wardOrStreet.trim().take(160),
            neighborhoodZone = zone.id,
            category = category.id,
            title = cleanTitle,
            photoData = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty(),
            contactPhone = contactPhone.trim().take(24),
            status = ReuseStatus.AVAILABLE.id,
            createdAt = now,
            updatedAt = now
        )
        val ecoLog = WasteLog(
            id = genId("rlog"),
            userId = LOCAL_CITIZEN_USER_ID,
            stream = WasteStream.COMMUNITY.id,
            itemLabel = "Reuse: $cleanTitle".take(80),
            weightKg = 1.0,
            ecoPoints = 15L,
            createdAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(
                reuseItems = listOf(item) + snap.reuseItems,
                wasteLogs = listOf(ecoLog) + snap.wasteLogs
            )
        }
    }

    fun updateReuseItemStatus(context: Context, itemId: String, status: ReuseStatus): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                reuseItems = snap.reuseItems.map { item ->
                    if (item.id == itemId) item.copy(status = status.id, updatedAt = ts()) else item
                }
            )
        }
    }

    fun deleteReuseItem(context: Context, itemId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(reuseItems = snap.reuseItems.filterNot { it.id == itemId })
        }
    }

    fun submitRewardRedemption(
        context: Context,
        userName: String,
        wardOrStreet: String,
        zone: NeighborhoodZone,
        rewardType: RewardItemType,
        rewardTitle: String,
        upiId: String
    ): Result<Unit> = runCatching {
        val cleanTitle = rewardTitle.trim().take(100)
        val cleanUpi = upiId.trim().take(100)
        if (rewardType.requiresUpi) {
            require(cleanUpi.contains("@") && cleanUpi.length >= 5) {
                "Please enter a valid UPI ID (e.g., name@upi)."
            }
        }
        require(cleanTitle.length >= 2) { "Reward title must not be empty." }
        val now = ts()
        val item = RewardRedemption(
            id = genId("red"),
            userId = LOCAL_CITIZEN_USER_ID,
            userName = userName.trim().ifBlank { "NammaKuppai Citizen" }.take(80),
            wardOrStreet = wardOrStreet.trim().take(160),
            neighborhoodZone = zone.id,
            rewardType = rewardType.id,
            rewardTitle = cleanTitle,
            pointsCost = rewardType.pointsCost,
            upiId = cleanUpi,
            status = RewardRedemptionStatus.PENDING.id,
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(redemptions = listOf(item) + snap.redemptions)
        }
    }

    fun addOfficialContact(
        context: Context,
        district: String,
        level: OfficialLevel,
        designation: String,
        officerName: String,
        localBodyName: String,
        phone: String,
        email: String,
        officeAddress: String,
        submittedByName: String
    ): Result<Unit> = runCatching {
        val cleanDistrict = district.trim().take(60)
        val cleanDesignation = designation.trim().take(100)
        val cleanPhone = phone.trim().take(40)
        require(cleanDistrict.length >= 2) { "District is required." }
        require(cleanDesignation.length >= 2) { "Designation is required." }
        require(cleanPhone.length >= 3) { "Phone number is required." }
        val now = ts()
        val item = OfficialContact(
            id = genId("off"),
            district = cleanDistrict,
            level = level.id,
            designation = cleanDesignation,
            officerName = officerName.trim().take(100),
            localBodyName = localBodyName.trim().take(120),
            phone = cleanPhone,
            email = email.trim().take(120),
            officeAddress = officeAddress.trim().take(200),
            verified = false,
            isBuiltIn = false,
            submittedBy = LOCAL_CITIZEN_USER_ID,
            submittedByName = submittedByName.trim().ifBlank { "Citizen" }.take(80),
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(officialContacts = listOf(item) + snap.officialContacts)
        }
    }

    fun deleteOfficialContact(context: Context, contactId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(officialContacts = snap.officialContacts.filterNot { it.id == contactId })
        }
    }

    fun recordTabExplored(
        context: Context,
        tabId: String,
        allTabsCount: Int,
        fallbackAddress: String
    ): Result<Int> = runCatching {
        val current = ensureLoaded(context)
        if (tabId in current.profile.exploredTabs) {
            return@runCatching 0
        }
        val updatedTabs = (current.profile.exploredTabs + tabId).distinct().take(10)
        val bonus = if (updatedTabs.size >= allTabsCount) 25L else 0L
        val earned = 10L + bonus
        val now = ts()
        val log = WasteLog(
            id = genId("exp"),
            userId = LOCAL_CITIZEN_USER_ID,
            stream = WasteStream.EXPLORER.id,
            itemLabel = if (bonus > 0L) "Explored All $allTabsCount App Sections" else "Explored Section: $tabId",
            weightKg = 1.0,
            ecoPoints = earned,
            createdAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(
                profile = snap.profile.copy(
                    streetAddress = snap.profile.streetAddress.ifBlank { fallbackAddress.trim().take(160) },
                    exploredTabs = updatedTabs,
                    updatedAt = now
                ),
                wasteLogs = listOf(log) + snap.wasteLogs
            )
        }
        earned.toInt()
    }

    fun checkInCleanStreak(
        context: Context,
        todayIso: String,
        fallbackAddress: String
    ): Result<Long> = runCatching {
        val current = ensureLoaded(context)
        if (current.profile.lastStreakDate == todayIso) {
            return@runCatching 0L
        }
        val nextStreak = (current.profile.cleanStreakDays + 1L).coerceAtMost(3650L)
        val now = ts()
        val log = WasteLog(
            id = genId("stk"),
            userId = LOCAL_CITIZEN_USER_ID,
            stream = WasteStream.COMPOST.id,
            itemLabel = "Clean Segregation Day #$nextStreak",
            weightKg = 1.5,
            ecoPoints = 10L,
            createdAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(
                profile = snap.profile.copy(
                    streetAddress = snap.profile.streetAddress.ifBlank { fallbackAddress.trim().take(160) },
                    cleanStreakDays = nextStreak,
                    lastStreakDate = todayIso,
                    updatedAt = now
                ),
                wasteLogs = listOf(log) + snap.wasteLogs
            )
        }
        nextStreak
    }

    // -------------------- GREEN CREDITS & BIG BUSINESSES --------------------

    fun createGreenCreditListing(
        context: Context,
        listingType: CreditListingType,
        creatorId: String,
        creatorName: String,
        isBusiness: Boolean,
        businessId: String,
        businessName: String,
        zone: NeighborhoodZone,
        creditsAmount: Int,
        pricePerCreditInr: Double,
        note: String
    ): Result<String> = runCatching {
        require(creditsAmount in 1..100_000) { "Credits must be between 1 and 100,000." }
        require(pricePerCreditInr in 0.0..10_000.0) { "Price per credit must be between ₹0 and ₹10,000." }
        val now = ts()
        val id = genId("gcl")
        val listing = GreenCreditListing(
            id = id,
            listingType = listingType.id,
            sellerId = creatorId,
            sellerName = creatorName.trim().ifBlank { "Citizen" }.take(80),
            sellerIsBusiness = isBusiness,
            businessId = businessId.trim().take(128),
            businessName = businessName.trim().take(120),
            zoneId = zone.id,
            creditsAmount = creditsAmount,
            pricePerCreditInr = pricePerCreditInr,
            totalPriceInr = creditsAmount * pricePerCreditInr,
            status = CreditListingStatus.OPEN.id,
            note = note.trim().take(240),
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            snap.copy(gcListings = listOf(listing) + snap.gcListings)
        }
        id
    }

    fun cancelGreenCreditListing(context: Context, listingId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                gcListings = snap.gcListings.map {
                    if (it.id == listingId) it.copy(status = CreditListingStatus.CANCELLED.id, updatedAt = ts()) else it
                }
            )
        }
    }

    fun acceptGreenCreditListing(
        context: Context,
        listing: GreenCreditListing,
        actorId: String,
        actorName: String,
        asAdminForBusiness: BigBusiness? = null
    ): Result<String> = runCatching {
        require(listing.id.isNotBlank())
        val now = ts()
        val tradeId = genId("gct")
        val isSellOffer = CreditListingType.fromRaw(listing.listingType) == CreditListingType.SELL
        val isCorporate = asAdminForBusiness != null || listing.sellerIsBusiness || listing.businessId.isNotBlank()
        val sellerId = if (isSellOffer) listing.sellerId else actorId
        val sellerName = if (isSellOffer) listing.sellerName else actorName.trim().ifBlank { "Citizen" }.take(80)
        val buyerId = if (isSellOffer) actorId else listing.sellerId
        val buyerName = if (isSellOffer) {
            asAdminForBusiness?.name?.ifBlank { actorName } ?: actorName.trim().ifBlank { "Citizen" }.take(80)
        } else {
            listing.businessName.ifBlank { listing.sellerName }
        }
        val bizId = asAdminForBusiness?.id ?: listing.businessId
        val bizName = asAdminForBusiness?.name ?: listing.businessName
        val tradeStatus = if (asAdminForBusiness != null || !isCorporate) "COMPLETED" else "PENDING_SETTLEMENT"

        updateAndPersist(context) { snap ->
            val current = snap.gcListings.firstOrNull { it.id == listing.id }
                ?: throw IllegalStateException("Listing not found.")
            if (current.status != CreditListingStatus.OPEN.id) {
                throw IllegalStateException("This listing is no longer open.")
            }
            val nextListings = snap.gcListings.map {
                if (it.id == listing.id) {
                    it.copy(
                        status = CreditListingStatus.FILLED.id,
                        buyerId = actorId,
                        buyerName = actorName.trim().ifBlank { "Citizen" }.take(80),
                        buyerBusinessId = asAdminForBusiness?.id ?: "",
                        buyerBusinessName = asAdminForBusiness?.name ?: "",
                        updatedAt = now
                    )
                } else it
            }
            val trade = GreenCreditTrade(
                id = tradeId,
                listingId = listing.id,
                sellerId = sellerId,
                sellerName = sellerName,
                buyerId = buyerId,
                buyerName = buyerName,
                businessId = bizId,
                businessName = bizName,
                zoneId = listing.zoneId,
                creditsAmount = listing.creditsAmount,
                pricePerCreditInr = listing.pricePerCreditInr,
                totalPriceInr = listing.totalPriceInr,
                tradeKind = if (isCorporate) "CORPORATE_OFFSET" else "P2P",
                status = tradeStatus,
                createdAt = now,
                updatedAt = now
            )
            val nextBusinesses = if (asAdminForBusiness != null && asAdminForBusiness.id.isNotBlank()) {
                snap.bigBusinesses.map { b ->
                    if (b.id == asAdminForBusiness.id) {
                        b.copy(greenCreditsHeld = b.greenCreditsHeld + listing.creditsAmount, updatedAt = now)
                    } else b
                }
            } else snap.bigBusinesses
            snap.copy(
                gcListings = nextListings,
                gcTrades = listOf(trade) + snap.gcTrades,
                bigBusinesses = nextBusinesses
            )
        }
        tradeId
    }

    fun saveBigBusiness(
        context: Context,
        existingId: String?,
        name: String,
        sector: BusinessSector,
        registrationCode: String,
        contactPerson: String,
        phone: String,
        email: String,
        zone: NeighborhoodZone,
        address: String,
        dailyWasteKg: Double,
        floorAreaSqm: Double,
        complianceStatus: ComplianceStatus,
        creditsTarget: Int,
        notes: String,
        active: Boolean
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(120)
        require(cleanName.length >= 2) { "Business name must be at least 2 characters." }
        val docId = existingId?.takeIf { it.isNotBlank() } ?: genId("biz")
        val now = ts()
        updateAndPersist(context) { snap ->
            val existing = snap.bigBusinesses.firstOrNull { it.id == docId }
            val item = BigBusiness(
                id = docId,
                name = cleanName,
                sector = sector.id,
                registrationCode = registrationCode.trim().take(64),
                contactPerson = contactPerson.trim().take(80),
                phone = phone.trim().take(24),
                email = email.trim().take(120),
                zoneId = zone.id,
                address = address.trim().take(200),
                dailyWasteKg = dailyWasteKg.coerceIn(0.0, 1_000_000.0),
                floorAreaSqm = floorAreaSqm.coerceIn(0.0, 10_000_000.0),
                complianceStatus = complianceStatus.id,
                greenCreditsHeld = existing?.greenCreditsHeld ?: 0,
                creditsTarget = creditsTarget.coerceIn(0, 1_000_000),
                notes = notes.trim().take(400),
                active = active,
                createdBy = existing?.createdBy ?: "local_supervisor",
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            snap.copy(bigBusinesses = listOf(item) + snap.bigBusinesses.filterNot { it.id == docId })
        }
        docId
    }

    fun deleteBigBusiness(context: Context, businessId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(bigBusinesses = snap.bigBusinesses.filterNot { it.id == businessId })
        }
    }

    fun settlePendingCorporateTrade(context: Context, trade: GreenCreditTrade): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            val existing = snap.gcTrades.firstOrNull { it.id == trade.id }
            if (existing == null || existing.status == "COMPLETED" || existing.status == "RETIRED") {
                snap
            } else {
                val now = ts()
                snap.copy(
                    gcTrades = snap.gcTrades.map {
                        if (it.id == trade.id) it.copy(status = "COMPLETED", updatedAt = now) else it
                    },
                    bigBusinesses = if (trade.businessId.isNotBlank()) {
                        snap.bigBusinesses.map { b ->
                            if (b.id == trade.businessId) {
                                b.copy(greenCreditsHeld = b.greenCreditsHeld + trade.creditsAmount, updatedAt = now)
                            } else b
                        }
                    } else snap.bigBusinesses
                )
            }
        }
    }

    fun retireTrade(context: Context, tradeId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                gcTrades = snap.gcTrades.map {
                    if (it.id == tradeId) it.copy(status = "RETIRED", updatedAt = ts()) else it
                }
            )
        }
    }

    // -------------------- ADMIN OPERATIONS --------------------

    fun updateReportDispatch(
        context: Context,
        report: DispatchReport,
        status: ReportStatus,
        resolutionNote: String,
        staffName: String = "Sanitary Supervisor"
    ): Result<Unit> = runCatching {
        val now = ts()
        val normalized = status.normalized()
        val cleanStaff = staffName.trim().ifBlank { "Sanitary Supervisor" }.take(80)
        updateAndPersist(context) { snap ->
            snap.copy(
                dispatchReports = snap.dispatchReports.map {
                    if (it.id == report.id) {
                        it.copy(
                            status = normalized.id,
                            resolutionNote = resolutionNote.trim().take(200),
                            assignedToId = "local_supervisor",
                            assignedToName = cleanStaff,
                            updatedAt = now
                        )
                    } else it
                },
                reports = snap.reports.map {
                    if (it.id == report.id) it.copy(status = normalized.id, updatedAt = now) else it
                }
            )
        }
    }

    fun markDustbinResolved(context: Context, binId: String): Result<Unit> = runCatching {
        val now = ts()
        updateAndPersist(context) { snap ->
            val updatedBins = snap.publicDustbins.map { b ->
                if (b.id == binId) {
                    b.copy(status = DustbinStatus.NORMAL.id, overflowPhotoData = "", updatedAt = now)
                } else b
            }
            DustbinLocalCache.saveAll(context, updatedBins)
            snap.copy(publicDustbins = updatedBins)
        }
    }

    fun deletePublicDustbin(context: Context, binId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            val updatedBins = snap.publicDustbins.filterNot { it.id == binId }
            DustbinLocalCache.saveAll(context, updatedBins)
            snap.copy(publicDustbins = updatedBins)
        }
    }

    fun sendAdminChatMessage(
        context: Context,
        threadId: String,
        threadType: ChatThreadType,
        senderName: String,
        messageType: ChatMessageType,
        text: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        replyToPreview: String
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(500)
        val cleanPhoto = photoData.takeIf { it.isNotBlank() && it.length <= 200_000 }.orEmpty()
        val cleanVoice = voiceNoteData.takeIf { it.isNotBlank() && it.length <= 250_000 }.orEmpty()
        val boundedVoiceSec = if (cleanVoice.isNotEmpty()) voiceNoteDurationSec.coerceIn(1, 35).toLong() else 0L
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
        val cleanSender = senderName.trim().ifBlank { "Sanitary Supervisor" }.take(80)
        val now = ts()
        val msg = ChatMessage(
            id = genId("amsg"),
            threadId = threadId,
            senderId = "local_supervisor",
            senderName = cleanSender,
            senderIsAdmin = true,
            messageType = messageType.id,
            text = cleanText,
            photoData = cleanPhoto,
            voiceNoteData = cleanVoice,
            voiceNoteDurationSec = boundedVoiceSec,
            replyToPreview = replyToPreview.trim().take(120),
            createdAt = now
        )
        updateAndPersist(context) { snap ->
            val existingMsgs = snap.chatMessages[threadId].orEmpty()
            val cur = snap.chatThreads.firstOrNull { it.id == threadId }
            val updatedThread = (cur ?: ChatThread(
                id = threadId,
                threadType = threadType.id,
                ownerId = if (threadType == ChatThreadType.COMMUNITY) ChatConstants.COMMUNITY_THREAD_ID else threadId.removePrefix("direct_"),
                ownerName = if (threadType == ChatThreadType.COMMUNITY) "Community Chat" else "Citizen",
                createdAt = now
            )).copy(
                lastMessagePreview = preview,
                lastSenderId = "local_supervisor",
                lastSenderName = cleanSender,
                lastSenderIsAdmin = true,
                unreadByAdmin = 0L,
                unreadByOwner = if (threadType == ChatThreadType.DIRECT) ((cur?.unreadByOwner ?: 0L) + 1L) else 0L,
                updatedAt = now
            )
            snap.copy(
                chatThreads = listOf(updatedThread) + snap.chatThreads.filterNot { it.id == threadId },
                chatMessages = snap.chatMessages + (threadId to (existingMsgs + msg))
            )
        }
    }

    fun markAdminThreadRead(context: Context, threadId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                chatThreads = snap.chatThreads.map { t ->
                    if (t.id == threadId && t.unreadByAdmin > 0L) t.copy(unreadByAdmin = 0L, updatedAt = ts()) else t
                }
            )
        }
    }

    fun setThreadLocked(context: Context, threadId: String, locked: Boolean): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                chatThreads = snap.chatThreads.map { t ->
                    if (t.id == threadId) t.copy(locked = locked, updatedAt = ts()) else t
                }
            )
        }
    }

    fun deleteChatThread(context: Context, threadId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                chatThreads = snap.chatThreads.filterNot { it.id == threadId },
                chatMessages = snap.chatMessages - threadId
            )
        }
    }

    fun resolveChatReport(context: Context, report: ChatReport, removeMessage: Boolean): Result<Unit> = runCatching {
        val now = ts()
        updateAndPersist(context) { snap ->
            val nextReports = snap.chatReports.map {
                if (it.id == report.id) {
                    it.copy(
                        status = if (removeMessage) ChatReportStatus.REMOVED.id else ChatReportStatus.DISMISSED.id,
                        updatedAt = now
                    )
                } else it
            }
            val curMsgs = snap.chatMessages[report.threadId].orEmpty()
            val nextMsgs = if (removeMessage) {
                curMsgs.filterNot { it.id == report.messageId }
            } else {
                curMsgs.map { m ->
                    if (m.id == report.messageId) m.copy(reported = false, reportReason = "", reportedBy = "") else m
                }
            }
            val nextThreads = snap.chatThreads.map { t ->
                if (t.id == report.threadId) {
                    t.copy(reportedCount = (t.reportedCount - 1L).coerceAtLeast(0L), updatedAt = now)
                } else t
            }
            snap.copy(
                chatReports = nextReports,
                chatMessages = snap.chatMessages + (report.threadId to nextMsgs),
                chatThreads = nextThreads
            )
        }
    }

    fun setUserChatBanned(
        context: Context,
        targetUserId: String,
        displayName: String,
        reason: String,
        banned: Boolean
    ): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            val nextBans = if (banned) {
                val ban = ChatBan(
                    id = targetUserId,
                    userId = targetUserId,
                    displayName = displayName.trim().ifBlank { "Resident" }.take(80),
                    reason = reason.trim().ifBlank { "Muted by supervisor" }.take(200),
                    bannedBy = "local_supervisor",
                    createdAt = ts()
                )
                listOf(ban) + snap.chatBans.filterNot { it.userId == targetUserId }
            } else {
                snap.chatBans.filterNot { it.userId == targetUserId }
            }
            snap.copy(chatBans = nextBans)
        }
    }

    fun publishBroadcast(
        context: Context,
        zone: NeighborhoodZone,
        title: String,
        message: String,
        priority: BroadcastPriority
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(80)
        val cleanMessage = message.trim().take(300)
        require(cleanTitle.length >= 2) { "Alert title must be at least 2 characters." }
        require(cleanMessage.length >= 3) { "Alert message must be at least 3 characters." }
        val alert = WardBroadcast(
            id = genId("brd"),
            authorId = "local_supervisor",
            authorName = "Sanitary Supervisor",
            authorRole = com.example.model.AdminRole.LOCAL_REP.id,
            neighborhoodZone = zone.id,
            title = cleanTitle,
            message = cleanMessage,
            priority = priority.id,
            createdAt = ts()
        )
        updateAndPersist(context) { snap ->
            snap.copy(wardBroadcasts = listOf(alert) + snap.wardBroadcasts)
        }
    }

    fun deleteBroadcast(context: Context, broadcastId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(wardBroadcasts = snap.wardBroadcasts.filterNot { it.id == broadcastId })
        }
    }

    fun saveWardSchedule(
        context: Context,
        zone: NeighborhoodZone,
        pickupWindow: String,
        dailyWasteMap: Map<String, String>,
        note: String
    ): Result<Unit> = runCatching {
        val cleanWindow = pickupWindow.trim().take(60)
        require(cleanWindow.length >= 3) { "Pickup window must be at least 3 characters." }
        val sched = WardSchedule(
            id = zone.id,
            zoneId = zone.id,
            pickupWindow = cleanWindow,
            dailyWasteMap = dailyWasteMap.entries.take(7).associate { it.key to it.value },
            note = note.trim().take(160),
            updatedBy = "local_supervisor",
            updatedAt = ts()
        )
        updateAndPersist(context) { snap ->
            snap.copy(wardSchedules = snap.wardSchedules + (zone.id to sched))
        }
    }

    fun updateRedemptionStatus(
        context: Context,
        redemptionId: String,
        status: RewardRedemptionStatus,
        adminNote: String
    ): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                redemptions = snap.redemptions.map {
                    if (it.id == redemptionId) {
                        it.copy(status = status.id, adminNote = adminNote.trim().take(200), updatedAt = ts())
                    } else it
                }
            )
        }
    }

    fun reviewScrapVerification(
        context: Context,
        request: ScrapVerificationRequest,
        approved: Boolean,
        adminNote: String
    ): Result<Unit> = runCatching {
        require(request.id.isNotBlank()) { "Verification ID must not be blank." }
        val newStatus = if (approved) ScrapVerificationStatus.VERIFIED else ScrapVerificationStatus.REJECTED
        val points = if (approved) 15L else 0L
        val wasAlreadyVerified = ScrapVerificationStatus.fromRaw(request.status) == ScrapVerificationStatus.VERIFIED
        val now = ts()
        updateAndPersist(context) { snap ->
            val nextVerifs = snap.scrapVerifications.map {
                if (it.id == request.id) {
                    it.copy(
                        status = newStatus.id,
                        pointsAwarded = points,
                        adminNote = adminNote.trim().take(200),
                        updatedAt = now
                    )
                } else it
            }
            val nextLogs = if (approved && !wasAlreadyVerified && request.userId == LOCAL_CITIZEN_USER_ID) {
                val weightKg = when (ScrapBagSize.fromRaw(request.bagSize)) {
                    ScrapBagSize.SMALL -> 3.0
                    ScrapBagSize.MEDIUM -> 10.0
                    ScrapBagSize.LARGE -> 20.0
                }
                val label = "Verified Scrap: ${request.itemsSummary}".trim().take(80).ifBlank { "Verified Scrap" }
                listOf(
                    WasteLog(
                        id = "scrap_verified_${request.id}",
                        userId = LOCAL_CITIZEN_USER_ID,
                        stream = WasteStream.SCRAP.id,
                        itemLabel = label,
                        weightKg = weightKg,
                        ecoPoints = 15L,
                        createdAt = now
                    )
                ) + snap.wasteLogs.filterNot { it.id == "scrap_verified_${request.id}" }
            } else snap.wasteLogs
            snap.copy(scrapVerifications = nextVerifs, wasteLogs = nextLogs)
        }
    }

    fun saveAppPublicSettings(
        context: Context,
        donationUpiId: String,
        donationPayeeName: String,
        privacyContactEmail: String,
        orgName: String
    ): Result<Unit> = runCatching {
        val cleanUpi = donationUpiId.trim().take(100)
        if (cleanUpi.isNotBlank()) {
            require(cleanUpi.contains("@") && cleanUpi.length >= 5) {
                "Please enter a valid UPI ID or leave blank."
            }
        }
        updateAndPersist(context) { snap ->
            snap.copy(
                appPublicSettings = AppPublicSettings(
                    id = "public",
                    donationUpiId = cleanUpi,
                    donationPayeeName = donationPayeeName.trim().take(80).ifBlank { "NammaKuppai Green Initiatives" },
                    privacyContactEmail = privacyContactEmail.trim().take(120),
                    orgName = orgName.trim().take(100).ifBlank { "NammaKuppai Civic Community" },
                    updatedBy = "local_supervisor",
                    updatedAt = ts()
                )
            )
        }
    }

    fun setOfficialVerified(context: Context, contactId: String, verified: Boolean): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                officialContacts = snap.officialContacts.map {
                    if (it.id == contactId) it.copy(verified = verified, updatedAt = ts()) else it
                }
            )
        }
    }

    fun updateDustbinRequestStatus(
        context: Context,
        requestId: String,
        status: DustbinRequestStatus,
        adminNote: String
    ): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(
                dustbinRequests = snap.dustbinRequests.map {
                    if (it.id == requestId) it.copy(status = status.id, adminNote = adminNote.trim().take(200), updatedAt = ts()) else it
                }
            )
        }
    }

    fun broadcastVanLocation(
        context: Context,
        driverName: String,
        vehicleLabel: String,
        zoneId: String,
        latitude: Double,
        longitude: Double,
        active: Boolean,
        isDemoRoute: Boolean,
        ppeVerified: Boolean
    ): Result<Unit> = runCatching {
        val van = VanLocation(
            id = "van_local_supervisor",
            driverId = "local_supervisor",
            driverName = driverName.trim().ifBlank { "SafaiMitra Driver" }.take(80),
            vehicleLabel = vehicleLabel.trim().ifBlank { "Kuppai Vandi #14" }.take(60),
            zoneId = zoneId,
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0),
            active = active,
            isDemoRoute = isDemoRoute,
            ppeVerified = ppeVerified,
            updatedAt = ts()
        )
        updateAndPersist(context) { snap ->
            snap.copy(activeVans = listOf(van) + snap.activeVans.filterNot { it.id == van.id })
        }
    }

    fun publishNationalDirective(
        context: Context,
        authorName: String,
        authorTier: GovernanceTier,
        directiveType: String,
        targetState: String,
        targetZoneId: String,
        title: String,
        message: String
    ): Result<Unit> = runCatching {
        val item = NationalDirective(
            id = genId("dir"),
            authorId = "local_supervisor",
            authorName = authorName.trim().ifBlank { authorTier.shortTitleEn }.take(80),
            authorTier = authorTier.id,
            directiveType = if (directiveType == "APPRECIATION") "APPRECIATION" else "DIRECTIVE",
            targetState = targetState.trim().ifBlank { "ALL" }.take(60),
            targetZoneId = targetZoneId.trim().ifBlank { "ALL" }.take(60),
            title = title.trim().take(100),
            message = message.trim().take(400),
            createdAt = ts()
        )
        updateAndPersist(context) { snap ->
            snap.copy(nationalDirectives = listOf(item) + snap.nationalDirectives)
        }
    }

    fun saveCollector(
        context: Context,
        existingId: String? = null,
        name: String,
        employeeCode: String,
        phone: String,
        zone: NeighborhoodZone,
        ward: String,
        role: CollectorRole,
        shift: CollectorShift,
        active: Boolean
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(80)
        val cleanCode = employeeCode.trim().uppercase(Locale.US).take(32)
        require(cleanName.length >= 2) { "Name must be at least 2 characters" }
        require(cleanCode.length >= 2) { "Employee code required" }
        val docId = existingId?.takeIf { it.isNotBlank() } ?: genId("col")
        val now = ts()
        updateAndPersist(context) { snap ->
            val existing = snap.collectors.firstOrNull { it.id == docId }
            val item = GarbageCollector(
                id = docId,
                name = cleanName,
                employeeCode = cleanCode,
                phone = phone.trim().take(24),
                assignedZone = zone.id,
                assignedWard = ward.trim().take(120),
                role = role.id,
                shift = shift.id,
                active = active,
                createdBy = existing?.createdBy ?: "local_supervisor",
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            snap.copy(
                collectors = (listOf(item) + snap.collectors.filterNot { it.id == docId })
                    .sortedWith(compareByDescending<GarbageCollector> { it.active }.thenBy { it.name.lowercase(Locale.US) })
            )
        }
        docId
    }

    fun deleteCollector(context: Context, collectorId: String): Result<Unit> = runCatching {
        updateAndPersist(context) { snap ->
            snap.copy(collectors = snap.collectors.filterNot { it.id == collectorId })
        }
    }

    fun markAttendance(
        context: Context,
        collector: GarbageCollector,
        dateKey: String,
        status: AttendanceStatus,
        note: String,
        markedByName: String
    ): Result<Unit> = runCatching {
        val nowTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val checkIn = if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) nowTime else ""
        val now = ts()
        val record = CollectorAttendanceRecord(
            id = "${dateKey}_${collector.id}",
            collectorId = collector.id,
            collectorName = collector.name.take(80),
            employeeCode = collector.employeeCode.take(32),
            zoneId = collector.assignedZone,
            dateKey = dateKey,
            status = status.id,
            checkInTime = checkIn,
            note = note.trim().take(200),
            markedBy = "local_supervisor",
            markedByName = markedByName.trim().ifBlank { "Supervisor" }.take(80),
            createdAt = now,
            updatedAt = now
        )
        updateAndPersist(context) { snap ->
            val currentList = snap.attendanceByDate[dateKey].orEmpty()
            val updated = listOf(record) + currentList.filterNot { it.collectorId == collector.id }
            snap.copy(attendanceByDate = snap.attendanceByDate + (dateKey to updated))
        }
    }

    // -------------------- LEADERBOARD & SEED --------------------

    private fun snapWardLabel(zone: NeighborhoodZone): String = when (zone) {
        NeighborhoodZone.CHENNAI_CENTRAL -> "Ward 102 • Anna Nagar East"
        else -> zone.id.replace("_", " ")
    }

    private fun buildLeaderboard(snap: LocalOpsSnapshot): List<CivicStanding> {
        val pts = snap.wasteLogs.sumOf { it.ecoPoints }
        val mine = CivicStanding(
            id = LOCAL_CITIZEN_USER_ID,
            userId = LOCAL_CITIZEN_USER_ID,
            displayName = snap.profile.displayName.ifBlank { "NammaKuppai Citizen" },
            streetName = snap.profile.streetAddress.ifBlank { "Anna Nagar East, Chennai" },
            ecoPoints = pts,
            cleanStreakDays = snap.profile.cleanStreakDays,
            pickupsCompleted = snap.scrapRequests.size.toLong(),
            reportsCount = snap.reports.size.toLong(),
            cleanedSpotsCount = snap.reports.count {
                ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED
            }.toLong(),
            updatedAt = ts()
        )
        val peers = listOf(
            CivicStanding("peer_anitha", "peer_anitha", "Anitha K", "2nd Ave, Anna Nagar", 340L, 14L, 5L, 4L, 3L),
            CivicStanding("peer_ramesh", "peer_ramesh", "Ramesh V", "Panagal Park, T. Nagar", 275L, 9L, 4L, 3L, 3L),
            CivicStanding("peer_kavya", "peer_kavya", "Kavya S", "Indira Nagar, Adyar", 190L, 6L, 2L, 3L, 2L)
        )
        return (listOf(mine) + peers).sortedByDescending { it.ecoPoints }
    }

    private fun createSeededSnapshot(context: Context): LocalOpsSnapshot {
        val nowMs = System.currentTimeMillis()
        val hourMs = 3_600_000L
        val todayKey = CollectorAttendanceRepository.todayDateKey()

        val cachedBins = DustbinLocalCache.loadAll(context)
        val dustbins = if (cachedBins.isNotEmpty()) cachedBins else listOf(
            PublicDustbin(
                id = "bin_anna_12",
                createdBy = "local_supervisor",
                binType = DustbinType.WET.id,
                latitude = 13.0858,
                longitude = 80.2134,
                note = "Twin green & blue smart bin near bus shelter",
                areaLabel = "2nd Avenue Bus Shelter, Anna Nagar",
                status = DustbinStatus.OVERFLOWING.id,
                isOfficial = true,
                ratingSum = 18L,
                ratingCount = 4L,
                createdAt = ts(nowMs - 10 * hourMs),
                updatedAt = ts(nowMs - hourMs)
            ),
            PublicDustbin(
                id = "bin_bluestar_15",
                createdBy = "local_supervisor",
                binType = DustbinType.DRY.id,
                latitude = 13.0851,
                longitude = 80.2172,
                note = "Dry plastic & paper drop bin",
                areaLabel = "Blue Star Junction",
                status = DustbinStatus.NORMAL.id,
                isOfficial = true,
                ratingSum = 24L,
                ratingCount = 5L,
                createdAt = ts(nowMs - 18 * hourMs),
                updatedAt = ts(nowMs - 3 * hourMs)
            ),
            PublicDustbin(
                id = "bin_tnagar_04",
                createdBy = "local_supervisor",
                binType = DustbinType.MIXED.id,
                latitude = 13.0418,
                longitude = 80.2341,
                note = "Panagal Park south gate municipal bin",
                areaLabel = "Panagal Park South, T. Nagar",
                status = DustbinStatus.NORMAL.id,
                isOfficial = true,
                ratingSum = 14L,
                ratingCount = 3L,
                createdAt = ts(nowMs - 24 * hourMs),
                updatedAt = ts(nowMs - 5 * hourMs)
            )
        )

        val collectors = listOf(
            GarbageCollector("wk_101", "Murugan S", "NK-101", "+91 98401 22310", NeighborhoodZone.CHENNAI_CENTRAL.id, "Ward 102 • Anna Nagar East", CollectorRole.DRIVER.id, CollectorShift.MORNING.id, true, "local_supervisor", ts(nowMs - 30 * hourMs), ts(nowMs - hourMs)),
            GarbageCollector("wk_102", "Selvi R", "NK-102", "+91 98402 55891", NeighborhoodZone.CHENNAI_CENTRAL.id, "Ward 117 • T. Nagar", CollectorRole.SWEEPER.id, CollectorShift.MORNING.id, true, "local_supervisor", ts(nowMs - 30 * hourMs), ts(nowMs - hourMs)),
            GarbageCollector("wk_103", "Karthik M", "NK-103", "+91 98405 77104", NeighborhoodZone.CHENNAI_CENTRAL.id, "Ward 174 • Adyar", CollectorRole.DRIVER.id, CollectorShift.AFTERNOON.id, true, "local_supervisor", ts(nowMs - 30 * hourMs), ts(nowMs - hourMs)),
            GarbageCollector("wk_104", "Lakshmi P", "NK-104", "+91 98409 11223", NeighborhoodZone.CHENNAI_CENTRAL.id, "Ward 102 • Anna Nagar West", CollectorRole.LOADER.id, CollectorShift.MORNING.id, true, "local_supervisor", ts(nowMs - 30 * hourMs), ts(nowMs - hourMs))
        )

        val attendance = listOf(
            CollectorAttendanceRecord("${todayKey}_wk_101", "wk_101", "Murugan S", "NK-101", NeighborhoodZone.CHENNAI_CENTRAL.id, todayKey, AttendanceStatus.PRESENT.id, "06:25", "On E-Cart #14 route", "local_supervisor", "Sanitary Supervisor", ts(), ts()),
            CollectorAttendanceRecord("${todayKey}_wk_102", "wk_102", "Selvi R", "NK-102", NeighborhoodZone.CHENNAI_CENTRAL.id, todayKey, AttendanceStatus.PRESENT.id, "06:40", "Panagal Park beat", "local_supervisor", "Sanitary Supervisor", ts(), ts()),
            CollectorAttendanceRecord("${todayKey}_wk_104", "wk_104", "Lakshmi P", "NK-104", NeighborhoodZone.CHENNAI_CENTRAL.id, todayKey, AttendanceStatus.LATE.id, "07:12", "Joined loader crew", "local_supervisor", "Sanitary Supervisor", ts(), ts())
        )

        val businesses = listOf(
            BigBusiness("biz_tidel", "TIDEL Bio-Park Chennai", BusinessSector.IT_PARK.id, "BWG-TN-1042", "Aravind N", "+91 44 2254 0500", "esg@tidelpark.example.in", NeighborhoodZone.CHENNAI_CENTRAL.id, "Taramani 100ft Rd, Chennai", 420.0, 125000.0, ComplianceStatus.COMPLIANT.id, 140, 200, "Segregating 100% food & e-waste on-site.", true, "local_supervisor", ts(nowMs - 48 * hourMs), ts(nowMs - 2 * hourMs)),
            BigBusiness("biz_apollo", "Apollo Green Wing Hospital", BusinessSector.HOSPITAL.id, "BWG-TN-2091", "Dr. Meenakshi", "+91 44 2829 3333", "facilities@apollogreen.example.in", NeighborhoodZone.CHENNAI_CENTRAL.id, "Greams Road, Thousand Lights", 280.0, 48000.0, ComplianceStatus.UNDER_REVIEW.id, 65, 150, "Looking to offset dry packaging via citizen green credits.", true, "local_supervisor", ts(nowMs - 36 * hourMs), ts(nowMs - 3 * hourMs)),
            BigBusiness("biz_express", "Express Avenue Zero-Waste Mall", BusinessSector.MALL_RETAIL.id, "BWG-TN-3118", "Prakash J", "+91 44 2846 4646", "sustainability@expressmall.example.in", NeighborhoodZone.CHENNAI_CENTRAL.id, "Royapettah, Chennai", 610.0, 90000.0, ComplianceStatus.ACTION_REQUIRED.id, 30, 180, "Needs 150 Green Credits to meet quarterly EPR target.", true, "local_supervisor", ts(nowMs - 24 * hourMs), ts(nowMs - 4 * hourMs))
        )

        val gcListings = listOf(
            GreenCreditListing("gcl_1", CreditListingType.BUY.id, "local_supervisor", "Sanitary Supervisor", true, "biz_express", "Express Avenue Zero-Waste Mall", NeighborhoodZone.CHENNAI_CENTRAL.id, 10, 18.0, 180.0, CreditListingStatus.OPEN.id, note = "Corporate EPR buy order — instant wallet credit settlement", createdAt = ts(nowMs - 2 * hourMs), updatedAt = ts(nowMs - 2 * hourMs)),
            GreenCreditListing("gcl_2", CreditListingType.SELL.id, "peer_anitha", "Anitha K", false, "", "", NeighborhoodZone.CHENNAI_CENTRAL.id, 5, 15.0, 75.0, CreditListingStatus.OPEN.id, note = "Verified home composting & clean milk-pouch credits", createdAt = ts(nowMs - 4 * hourMs), updatedAt = ts(nowMs - 4 * hourMs))
        )

        val gcTrades = listOf(
            GreenCreditTrade("gct_1", "gcl_seed_0", LOCAL_CITIZEN_USER_ID, "NammaKuppai Citizen", "local_supervisor", "TIDEL Bio-Park Chennai", "biz_tidel", "TIDEL Bio-Park Chennai", NeighborhoodZone.CHENNAI_CENTRAL.id, 4, 20.0, 80.0, "CORPORATE_OFFSET", "COMPLETED", ts(nowMs - 20 * hourMs), ts(nowMs - 19 * hourMs))
        )

        val reports = listOf(
            WasteReport("rep_seed_1", LOCAL_CITIZEN_USER_ID, ReportIssueType.OPEN_DUMPING.id, "Chintamani Market West Gate", "Mixed plastic bags and vegetable waste dumped near corner drain.", ReportSeverity.HIGH.id, ReportStatus.IN_PROGRESS.id, createdAt = ts(nowMs - 4 * hourMs), updatedAt = ts(nowMs - hourMs)),
            WasteReport("rep_seed_2", LOCAL_CITIZEN_USER_ID, ReportIssueType.OVERFLOWING_BIN.id, "2nd Avenue Bus Shelter", "Dry & wet bin full to brim near morning bus stop.", ReportSeverity.HIGH.id, ReportStatus.REPORTED.id, createdAt = ts(nowMs - 2 * hourMs), updatedAt = ts(nowMs - 2 * hourMs))
        )
        val dispatchReports = listOf(
            DispatchReport("rep_seed_1", LOCAL_CITIZEN_USER_ID, "NammaKuppai Citizen", NeighborhoodZone.CHENNAI_CENTRAL.id, ReportIssueType.OPEN_DUMPING.id, "Chintamani Market West Gate", "Mixed plastic bags and vegetable waste dumped near corner drain.", ReportSeverity.HIGH.id, ReportStatus.IN_PROGRESS.id, assignedToId = "wk_101", assignedToName = "Murugan S", resolutionNote = "Kuppai Vandi E-Cart #14 en route", latitude = 13.0846, longitude = 80.2191, createdAt = ts(nowMs - 4 * hourMs), updatedAt = ts(nowMs - hourMs)),
            DispatchReport("rep_seed_2", LOCAL_CITIZEN_USER_ID, "NammaKuppai Citizen", NeighborhoodZone.CHENNAI_CENTRAL.id, ReportIssueType.OVERFLOWING_BIN.id, "2nd Avenue Bus Shelter", "Dry & wet bin full to brim near morning bus stop.", ReportSeverity.HIGH.id, ReportStatus.REPORTED.id, latitude = 13.0858, longitude = 80.2134, createdAt = ts(nowMs - 2 * hourMs), updatedAt = ts(nowMs - 2 * hourMs))
        )

        val wasteLogs = listOf(
            WasteLog("log_seed_1", LOCAL_CITIZEN_USER_ID, WasteStream.RECYCLING.id, "Rinsed Milk Pouches & PET", 1.5, 60L, ts(nowMs - 14 * hourMs)),
            WasteLog("log_seed_2", LOCAL_CITIZEN_USER_ID, WasteStream.COMPOST.id, "Kitchen Wet Waste Bin", 2.5, 60L, ts(nowMs - 6 * hourMs))
        )

        val broadcasts = listOf(
            WardBroadcast("brd_seed_1", "local_supervisor", "Sanitary Supervisor", com.example.model.AdminRole.LOCAL_REP.id, NeighborhoodZone.CHENNAI_CENTRAL.id, "Morning Kuppai Vandi Route Active", "Keep Green (wet) & Blue (dry) bins ready by 6:30 AM on 2nd Avenue.", BroadcastPriority.INFO.id, ts(nowMs - 3 * hourMs))
        )

        val communityPosts = listOf(
            CommunityPost("post_seed_1", "peer_anitha", "Anitha K", "Citizen", "", "Ward 102 • Anna Nagar East", CommunityTag.CLEANUP_DRIVE.id, "Cleared 18 kg of dry plastic along Shenoy Nagar park with our block volunteers!", likesCount = 7L, commentsCount = 1L, createdAt = ts(nowMs - 8 * hourMs), updatedAt = ts(nowMs - 8 * hourMs)),
            CommunityPost("post_seed_2", "local_supervisor", "Sanitary Supervisor", "Supervisor", "", "Chennai Central Zone", CommunityTag.RECYCLING_TIP.id, "Rinse & dry milk pouches before dropping in the Blue Bin so they go straight to recycling.", likesCount = 12L, createdAt = ts(nowMs - 22 * hourMs), updatedAt = ts(nowMs - 22 * hourMs))
        )
        val comments = mapOf(
            "post_seed_1" to listOf(
                CommunityComment("cmt_seed_1", "post_seed_1", "peer_ramesh", "Ramesh V", "Great teamwork Anna Nagar!", createdAt = ts(nowMs - 7 * hourMs))
            )
        )

        val communityThread = ChatThread(
            id = ChatConstants.COMMUNITY_THREAD_ID,
            threadType = ChatThreadType.COMMUNITY.id,
            ownerId = ChatConstants.COMMUNITY_THREAD_ID,
            ownerName = "Community Chat",
            lastMessagePreview = "Welcome to NammaKuppai Ward Chat!",
            lastSenderId = "local_supervisor",
            lastSenderName = "Sanitary Supervisor",
            lastSenderIsAdmin = true,
            createdAt = ts(nowMs - 12 * hourMs),
            updatedAt = ts(nowMs - 2 * hourMs)
        )
        val supportThreadId = ChatConstants.directThreadId(LOCAL_CITIZEN_USER_ID)
        val supportThread = ChatThread(
            id = supportThreadId,
            threadType = ChatThreadType.DIRECT.id,
            ownerId = LOCAL_CITIZEN_USER_ID,
            ownerName = "NammaKuppai Citizen",
            lastMessagePreview = "Supervisor desk online — write here for ward support.",
            lastSenderId = "local_supervisor",
            lastSenderName = "Sanitary Supervisor",
            lastSenderIsAdmin = true,
            createdAt = ts(nowMs - 12 * hourMs),
            updatedAt = ts(nowMs - 5 * hourMs)
        )
        val chatMessages = mapOf(
            ChatConstants.COMMUNITY_THREAD_ID to listOf(
                ChatMessage("cmsg_1", ChatConstants.COMMUNITY_THREAD_ID, "local_supervisor", "Sanitary Supervisor", true, ChatMessageType.TEXT.id, "Welcome to NammaKuppai Ward Chat! Share cleanup drives & schedule updates here.", createdAt = ts(nowMs - 2 * hourMs))
            ),
            supportThreadId to listOf(
                ChatMessage("smsg_1", supportThreadId, "local_supervisor", "Sanitary Supervisor", true, ChatMessageType.TEXT.id, "Supervisor desk online — write here for ward support.", createdAt = ts(nowMs - 5 * hourMs))
            )
        )

        val dustbinRequests = listOf(
            DustbinRequest("dreq_seed_1", LOCAL_CITIZEN_USER_ID, "NammaKuppai Citizen", NeighborhoodZone.CHENNAI_CENTRAL.id, "3rd Main Road Corner, Ward 102", DustbinType.DRY.id, "High footfall near bakery; dry waste bin needed.", 13.0870, 80.2110, status = DustbinRequestStatus.PENDING.id, createdAt = ts(nowMs - 5 * hourMs), updatedAt = ts(nowMs - 5 * hourMs))
        )

        val reuseItems = listOf(
            ReuseItem("reuse_seed_1", "peer_kavya", "Kavya S", "Adyar • LB Road", NeighborhoodZone.CHENNAI_CENTRAL.id, ReuseCategory.BOOKS.id, "NCERT & TN State Board Class 10 Books", contactPhone = "+91 98400 11220", status = ReuseStatus.AVAILABLE.id, createdAt = ts(nowMs - 15 * hourMs), updatedAt = ts(nowMs - 15 * hourMs))
        )

        val redemptions = listOf(
            RewardRedemption("red_seed_1", LOCAL_CITIZEN_USER_ID, "NammaKuppai Citizen", "Ward 102 • Anna Nagar East", NeighborhoodZone.CHENNAI_CENTRAL.id, RewardItemType.SAPLING_BAG.id, "Native Neem & Tulsi Sapling Pack", 150L, status = RewardRedemptionStatus.PENDING.id, createdAt = ts(nowMs - 10 * hourMs), updatedAt = ts(nowMs - 10 * hourMs))
        )

        val directives = listOf(
            NationalDirective("dir_seed_1", "local_supervisor", "PMO Swachh War Room", GovernanceTier.PRIME_MINISTER.id, "DIRECTIVE", "Tamil Nadu", "ALL", "100% Door-to-Door 3-Way Segregation Drive", "Prioritize wet waste home composting & BWG compliance across all urban local bodies.", ts(nowMs - 16 * hourMs))
        )

        val vans = listOf(
            VanLocation("van_wk101", "wk_101", "Murugan S", "Kuppai Vandi E-Cart #14", NeighborhoodZone.CHENNAI_CENTRAL.id, 13.0850, 80.2160, active = true, isDemoRoute = false, ppeVerified = true, updatedAt = ts(nowMs - 600_000L))
        )

        return LocalOpsSnapshot(
            reports = reports,
            dispatchReports = dispatchReports,
            wasteLogs = wasteLogs,
            publicDustbins = dustbins,
            dustbinRequests = dustbinRequests,
            wardBroadcasts = broadcasts,
            wardSchedules = mapOf(NeighborhoodZone.CHENNAI_CENTRAL.id to WardSchedule.defaultForZone(NeighborhoodZone.CHENNAI_CENTRAL)),
            communityPosts = communityPosts,
            communityComments = comments,
            chatThreads = listOf(communityThread, supportThread),
            chatMessages = chatMessages,
            reuseItems = reuseItems,
            redemptions = redemptions,
            collectors = collectors,
            attendanceByDate = mapOf(todayKey to attendance),
            bigBusinesses = businesses,
            gcListings = gcListings,
            gcTrades = gcTrades,
            nationalDirectives = directives,
            activeVans = vans
        )
    }

    // -------------------- JSON SERIALIZATION --------------------

    private fun JSONObject.optTs(key: String): Timestamp? {
        val m = optLong(key, -1L)
        return if (m > 0L) Timestamp(Date(m)) else null
    }

    private fun Timestamp?.toMillisOrZero(): Long = this?.toDate()?.time ?: 0L

    private fun encodeSnapshot(s: LocalOpsSnapshot): String {
        val root = JSONObject()
        root.put("profile", JSONObject().apply {
            put("userId", s.profile.userId)
            put("displayName", s.profile.displayName)
            put("neighborhoodZone", s.profile.neighborhoodZone)
            put("streetAddress", s.profile.streetAddress)
            put("remindersEnabled", s.profile.remindersEnabled)
            put("cleanStreakDays", s.profile.cleanStreakDays)
            put("lastStreakDate", s.profile.lastStreakDate)
            put("exploredTabs", JSONArray(s.profile.exploredTabs))
            put("createdAt", s.profile.createdAt.toMillisOrZero())
            put("updatedAt", s.profile.updatedAt.toMillisOrZero())
        })
        root.put("reports", JSONArray().apply {
            s.reports.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("userId", r.userId); put("issueType", r.issueType)
                    put("location", r.location); put("description", r.description)
                    put("severity", r.severity); put("status", r.status)
                    put("anonymous", r.anonymous); put("beforePhotoUri", r.beforePhotoUri)
                    put("photoData", r.photoData); put("afterPhotoUri", r.afterPhotoUri)
                    put("afterPhotoData", r.afterPhotoData); put("voiceNoteData", r.voiceNoteData)
                    put("voiceNoteDurationSec", r.voiceNoteDurationSec)
                    put("createdAt", r.createdAt.toMillisOrZero()); put("updatedAt", r.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("dispatchReports", JSONArray().apply {
            s.dispatchReports.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("userId", r.userId); put("reporterLabel", r.reporterLabel)
                    put("neighborhoodZone", r.neighborhoodZone); put("issueType", r.issueType)
                    put("location", r.location); put("description", r.description)
                    put("severity", r.severity); put("status", r.status); put("anonymous", r.anonymous)
                    put("beforePhotoUri", r.beforePhotoUri); put("photoData", r.photoData)
                    put("assignedToId", r.assignedToId); put("assignedToName", r.assignedToName)
                    put("resolutionNote", r.resolutionNote); put("latitude", r.latitude); put("longitude", r.longitude)
                    put("createdAt", r.createdAt.toMillisOrZero()); put("updatedAt", r.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("wasteLogs", JSONArray().apply {
            s.wasteLogs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("userId", l.userId); put("stream", l.stream)
                    put("itemLabel", l.itemLabel); put("weightKg", l.weightKg)
                    put("ecoPoints", l.ecoPoints); put("createdAt", l.createdAt.toMillisOrZero())
                })
            }
        })
        root.put("publicDustbins", JSONArray().apply {
            s.publicDustbins.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id); put("createdBy", b.createdBy); put("binType", b.binType)
                    put("latitude", b.latitude); put("longitude", b.longitude); put("note", b.note)
                    put("areaLabel", b.areaLabel); put("photoData", b.photoData)
                    put("overflowPhotoData", b.overflowPhotoData); put("status", b.status)
                    put("isOfficial", b.isOfficial); put("reportedBy", b.reportedBy)
                    put("ratingSum", b.ratingSum); put("ratingCount", b.ratingCount)
                    put("createdAt", b.createdAt.toMillisOrZero()); put("updatedAt", b.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("dustbinRequests", JSONArray().apply {
            s.dustbinRequests.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("userId", d.userId); put("userName", d.userName)
                    put("neighborhoodZone", d.neighborhoodZone); put("streetOrWard", d.streetOrWard)
                    put("binType", d.binType); put("reason", d.reason)
                    put("latitude", d.latitude); put("longitude", d.longitude); put("photoData", d.photoData)
                    put("status", d.status); put("adminNote", d.adminNote)
                    put("createdAt", d.createdAt.toMillisOrZero()); put("updatedAt", d.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("dustbinUserRatings", JSONObject().apply {
            s.dustbinUserRatings.forEach { (k, v) -> put(k, v) }
        })
        root.put("reportFeedbackMap", JSONObject().apply {
            s.reportFeedbackMap.forEach { (k, v) -> put(k, v) }
        })
        root.put("wardBroadcasts", JSONArray().apply {
            s.wardBroadcasts.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id); put("authorId", b.authorId); put("authorName", b.authorName)
                    put("authorRole", b.authorRole); put("neighborhoodZone", b.neighborhoodZone)
                    put("title", b.title); put("message", b.message); put("priority", b.priority)
                    put("createdAt", b.createdAt.toMillisOrZero())
                })
            }
        })
        root.put("wardSchedules", JSONObject().apply {
            s.wardSchedules.forEach { (k, w) ->
                put(k, JSONObject().apply {
                    put("id", w.id); put("zoneId", w.zoneId); put("pickupWindow", w.pickupWindow)
                    put("dailyWasteMap", JSONObject(w.dailyWasteMap)); put("note", w.note)
                    put("updatedBy", w.updatedBy); put("updatedAt", w.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("scrapRequests", JSONArray().apply {
            s.scrapRequests.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("userId", r.userId); put("itemsSummary", r.itemsSummary)
                    put("bagSize", r.bagSize); put("address", r.address)
                    put("dealerId", r.dealerId); put("dealerName", r.dealerName)
                    put("dealerPhone", r.dealerPhone); put("status", r.status)
                    put("createdAt", r.createdAt.toMillisOrZero())
                })
            }
        })
        root.put("scrapVerifications", JSONArray().apply {
            s.scrapVerifications.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("userId", r.userId); put("userName", r.userName)
                    put("itemsSummary", r.itemsSummary); put("bagSize", r.bagSize)
                    put("address", r.address); put("dealerName", r.dealerName)
                    put("photoData", r.photoData); put("status", r.status)
                    put("pointsAwarded", r.pointsAwarded); put("adminNote", r.adminNote)
                    put("createdAt", r.createdAt.toMillisOrZero()); put("updatedAt", r.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("communityPosts", JSONArray().apply {
            s.communityPosts.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("authorId", p.authorId); put("authorName", p.authorName)
                    put("authorRole", p.authorRole); put("authorPhotoUrl", p.authorPhotoUrl)
                    put("wardOrStreet", p.wardOrStreet); put("tag", p.tag); put("caption", p.caption)
                    put("photoData", p.photoData); put("beforePhotoData", p.beforePhotoData)
                    put("voiceNoteData", p.voiceNoteData); put("voiceNoteDurationSec", p.voiceNoteDurationSec)
                    put("likesCount", p.likesCount); put("likedBy", JSONArray(p.likedBy))
                    put("commentsCount", p.commentsCount); put("sharesCount", p.sharesCount)
                    put("reported", p.reported); put("reportedBy", p.reportedBy)
                    put("createdAt", p.createdAt.toMillisOrZero()); put("updatedAt", p.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("communityComments", JSONObject().apply {
            s.communityComments.forEach { (pid, list) ->
                put(pid, JSONArray().apply {
                    list.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id); put("postId", c.postId); put("authorId", c.authorId)
                            put("authorName", c.authorName); put("text", c.text)
                            put("voiceNoteData", c.voiceNoteData); put("voiceNoteDurationSec", c.voiceNoteDurationSec)
                            put("createdAt", c.createdAt.toMillisOrZero())
                        })
                    }
                })
            }
        })
        root.put("chatThreads", JSONArray().apply {
            s.chatThreads.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("threadType", t.threadType); put("ownerId", t.ownerId)
                    put("ownerName", t.ownerName); put("lastMessagePreview", t.lastMessagePreview)
                    put("lastSenderId", t.lastSenderId); put("lastSenderName", t.lastSenderName)
                    put("lastSenderIsAdmin", t.lastSenderIsAdmin); put("locked", t.locked)
                    put("unreadByAdmin", t.unreadByAdmin); put("unreadByOwner", t.unreadByOwner)
                    put("reportedCount", t.reportedCount)
                    put("createdAt", t.createdAt.toMillisOrZero()); put("updatedAt", t.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("chatMessages", JSONObject().apply {
            s.chatMessages.forEach { (tid, list) ->
                put(tid, JSONArray().apply {
                    list.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id); put("threadId", m.threadId); put("senderId", m.senderId)
                            put("senderName", m.senderName); put("senderIsAdmin", m.senderIsAdmin)
                            put("messageType", m.messageType); put("text", m.text)
                            put("photoData", m.photoData); put("voiceNoteData", m.voiceNoteData)
                            put("voiceNoteDurationSec", m.voiceNoteDurationSec); put("replyToPreview", m.replyToPreview)
                            put("reported", m.reported); put("reportReason", m.reportReason)
                            put("reportedBy", m.reportedBy); put("createdAt", m.createdAt.toMillisOrZero())
                        })
                    }
                })
            }
        })
        root.put("chatReports", JSONArray().apply {
            s.chatReports.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("threadId", r.threadId); put("messageId", r.messageId)
                    put("reporterId", r.reporterId); put("reporterName", r.reporterName)
                    put("senderId", r.senderId); put("senderName", r.senderName)
                    put("messagePreview", r.messagePreview); put("reason", r.reason); put("status", r.status)
                    put("createdAt", r.createdAt.toMillisOrZero()); put("updatedAt", r.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("chatBans", JSONArray().apply {
            s.chatBans.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id); put("userId", b.userId); put("displayName", b.displayName)
                    put("reason", b.reason); put("bannedBy", b.bannedBy); put("createdAt", b.createdAt.toMillisOrZero())
                })
            }
        })
        root.put("reuseItems", JSONArray().apply {
            s.reuseItems.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("ownerId", r.ownerId); put("ownerName", r.ownerName)
                    put("wardOrStreet", r.wardOrStreet); put("neighborhoodZone", r.neighborhoodZone)
                    put("category", r.category); put("title", r.title); put("photoData", r.photoData)
                    put("contactPhone", r.contactPhone); put("status", r.status)
                    put("createdAt", r.createdAt.toMillisOrZero()); put("updatedAt", r.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("redemptions", JSONArray().apply {
            s.redemptions.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("userId", r.userId); put("userName", r.userName)
                    put("wardOrStreet", r.wardOrStreet); put("neighborhoodZone", r.neighborhoodZone)
                    put("rewardType", r.rewardType); put("rewardTitle", r.rewardTitle)
                    put("pointsCost", r.pointsCost); put("upiId", r.upiId)
                    put("status", r.status); put("adminNote", r.adminNote)
                    put("createdAt", r.createdAt.toMillisOrZero()); put("updatedAt", r.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("officialContacts", JSONArray().apply {
            s.officialContacts.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id); put("district", o.district); put("level", o.level)
                    put("designation", o.designation); put("officerName", o.officerName)
                    put("localBodyName", o.localBodyName); put("phone", o.phone); put("email", o.email)
                    put("officeAddress", o.officeAddress); put("portalUrl", o.portalUrl)
                    put("verified", o.verified); put("isBuiltIn", o.isBuiltIn)
                    put("submittedBy", o.submittedBy); put("submittedByName", o.submittedByName)
                    put("createdAt", o.createdAt.toMillisOrZero()); put("updatedAt", o.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("appPublicSettings", JSONObject().apply {
            put("id", s.appPublicSettings.id)
            put("donationUpiId", s.appPublicSettings.donationUpiId)
            put("donationPayeeName", s.appPublicSettings.donationPayeeName)
            put("privacyContactEmail", s.appPublicSettings.privacyContactEmail)
            put("orgName", s.appPublicSettings.orgName)
            put("updatedBy", s.appPublicSettings.updatedBy)
            put("updatedAt", s.appPublicSettings.updatedAt.toMillisOrZero())
        })
        root.put("collectors", JSONArray().apply {
            s.collectors.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("employeeCode", c.employeeCode)
                    put("phone", c.phone); put("assignedZone", c.assignedZone); put("assignedWard", c.assignedWard)
                    put("role", c.role); put("shift", c.shift); put("active", c.active)
                    put("createdBy", c.createdBy); put("createdAt", c.createdAt.toMillisOrZero())
                    put("updatedAt", c.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("attendanceByDate", JSONObject().apply {
            s.attendanceByDate.forEach { (dateKey, list) ->
                put(dateKey, JSONArray().apply {
                    list.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id); put("collectorId", a.collectorId); put("collectorName", a.collectorName)
                            put("employeeCode", a.employeeCode); put("zoneId", a.zoneId); put("dateKey", a.dateKey)
                            put("status", a.status); put("checkInTime", a.checkInTime); put("note", a.note)
                            put("markedBy", a.markedBy); put("markedByName", a.markedByName)
                            put("createdAt", a.createdAt.toMillisOrZero()); put("updatedAt", a.updatedAt.toMillisOrZero())
                        })
                    }
                })
            }
        })
        root.put("bigBusinesses", JSONArray().apply {
            s.bigBusinesses.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id); put("name", b.name); put("sector", b.sector)
                    put("registrationCode", b.registrationCode); put("contactPerson", b.contactPerson)
                    put("phone", b.phone); put("email", b.email); put("zoneId", b.zoneId)
                    put("address", b.address); put("dailyWasteKg", b.dailyWasteKg); put("floorAreaSqm", b.floorAreaSqm)
                    put("complianceStatus", b.complianceStatus); put("greenCreditsHeld", b.greenCreditsHeld)
                    put("creditsTarget", b.creditsTarget); put("notes", b.notes); put("active", b.active)
                    put("createdBy", b.createdBy); put("createdAt", b.createdAt.toMillisOrZero())
                    put("updatedAt", b.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("gcListings", JSONArray().apply {
            s.gcListings.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("listingType", l.listingType); put("sellerId", l.sellerId)
                    put("sellerName", l.sellerName); put("sellerIsBusiness", l.sellerIsBusiness)
                    put("businessId", l.businessId); put("businessName", l.businessName)
                    put("zoneId", l.zoneId); put("creditsAmount", l.creditsAmount)
                    put("pricePerCreditInr", l.pricePerCreditInr); put("totalPriceInr", l.totalPriceInr)
                    put("status", l.status); put("buyerId", l.buyerId); put("buyerName", l.buyerName)
                    put("buyerBusinessId", l.buyerBusinessId); put("buyerBusinessName", l.buyerBusinessName)
                    put("note", l.note); put("createdAt", l.createdAt.toMillisOrZero())
                    put("updatedAt", l.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("gcTrades", JSONArray().apply {
            s.gcTrades.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("listingId", t.listingId); put("sellerId", t.sellerId)
                    put("sellerName", t.sellerName); put("buyerId", t.buyerId); put("buyerName", t.buyerName)
                    put("businessId", t.businessId); put("businessName", t.businessName)
                    put("zoneId", t.zoneId); put("creditsAmount", t.creditsAmount)
                    put("pricePerCreditInr", t.pricePerCreditInr); put("totalPriceInr", t.totalPriceInr)
                    put("tradeKind", t.tradeKind); put("status", t.status)
                    put("createdAt", t.createdAt.toMillisOrZero()); put("updatedAt", t.updatedAt.toMillisOrZero())
                })
            }
        })
        root.put("nationalDirectives", JSONArray().apply {
            s.nationalDirectives.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("authorId", d.authorId); put("authorName", d.authorName)
                    put("authorTier", d.authorTier); put("directiveType", d.directiveType)
                    put("targetState", d.targetState); put("targetZoneId", d.targetZoneId)
                    put("title", d.title); put("message", d.message); put("createdAt", d.createdAt.toMillisOrZero())
                })
            }
        })
        root.put("activeVans", JSONArray().apply {
            s.activeVans.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id); put("driverId", v.driverId); put("driverName", v.driverName)
                    put("vehicleLabel", v.vehicleLabel); put("zoneId", v.zoneId)
                    put("latitude", v.latitude); put("longitude", v.longitude)
                    put("active", v.active); put("isDemoRoute", v.isDemoRoute)
                    put("ppeVerified", v.ppeVerified); put("updatedAt", v.updatedAt.toMillisOrZero())
                })
            }
        })
        return root.toString()
    }

    private fun decodeSnapshot(raw: String, context: Context): LocalOpsSnapshot = runCatching {
        val seed = createSeededSnapshot(context)
        val root = JSONObject(raw)

        val po = root.optJSONObject("profile")
        val profile = if (po != null) {
            val expArr = po.optJSONArray("exploredTabs") ?: JSONArray()
            UserProfile(
                userId = po.optString("userId", LOCAL_CITIZEN_USER_ID),
                displayName = po.optString("displayName", "NammaKuppai Citizen"),
                neighborhoodZone = po.optString("neighborhoodZone", NeighborhoodZone.CHENNAI_CENTRAL.id),
                streetAddress = po.optString("streetAddress", seed.profile.streetAddress),
                remindersEnabled = po.optBoolean("remindersEnabled", true),
                cleanStreakDays = po.optLong("cleanStreakDays", 0L),
                lastStreakDate = po.optString("lastStreakDate", ""),
                exploredTabs = List(expArr.length()) { expArr.optString(it) },
                createdAt = po.optTs("createdAt"),
                updatedAt = po.optTs("updatedAt")
            )
        } else seed.profile

        val reports = root.optJSONArray("reports")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                WasteReport(
                    id = o.optString("id"), userId = o.optString("userId"),
                    issueType = o.optString("issueType"), location = o.optString("location"),
                    description = o.optString("description"), severity = o.optString("severity"),
                    status = o.optString("status"), anonymous = o.optBoolean("anonymous", false),
                    beforePhotoUri = o.optString("beforePhotoUri"), afterPhotoUri = o.optString("afterPhotoUri"),
                    photoData = o.optString("photoData"), afterPhotoData = o.optString("afterPhotoData"),
                    voiceNoteData = o.optString("voiceNoteData"),
                    voiceNoteDurationSec = o.optLong("voiceNoteDurationSec", 0L),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.reports

        val dispatchReports = root.optJSONArray("dispatchReports")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DispatchReport(
                    id = o.optString("id"), userId = o.optString("userId"),
                    reporterLabel = o.optString("reporterLabel"),
                    neighborhoodZone = o.optString("neighborhoodZone"),
                    issueType = o.optString("issueType"), location = o.optString("location"),
                    description = o.optString("description"), severity = o.optString("severity"),
                    status = o.optString("status"), anonymous = o.optBoolean("anonymous", false),
                    beforePhotoUri = o.optString("beforePhotoUri"), photoData = o.optString("photoData"),
                    assignedToId = o.optString("assignedToId"), assignedToName = o.optString("assignedToName"),
                    resolutionNote = o.optString("resolutionNote"),
                    latitude = o.optDouble("latitude", 0.0), longitude = o.optDouble("longitude", 0.0),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.dispatchReports

        val wasteLogs = root.optJSONArray("wasteLogs")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                WasteLog(
                    id = o.optString("id"), userId = o.optString("userId"),
                    stream = o.optString("stream"), itemLabel = o.optString("itemLabel"),
                    weightKg = o.optDouble("weightKg", 1.0), ecoPoints = o.optLong("ecoPoints", 10L),
                    createdAt = o.optTs("createdAt")
                )
            }
        } ?: seed.wasteLogs

        val publicDustbins = root.optJSONArray("publicDustbins")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PublicDustbin(
                    id = o.optString("id"), createdBy = o.optString("createdBy"),
                    binType = o.optString("binType"), latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0), note = o.optString("note"),
                    areaLabel = o.optString("areaLabel"), photoData = o.optString("photoData"),
                    overflowPhotoData = o.optString("overflowPhotoData"), status = o.optString("status"),
                    isOfficial = o.optBoolean("isOfficial", false), reportedBy = o.optString("reportedBy"),
                    ratingSum = o.optLong("ratingSum", 0L), ratingCount = o.optLong("ratingCount", 0L),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.publicDustbins

        val dustbinRequests = root.optJSONArray("dustbinRequests")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DustbinRequest(
                    id = o.optString("id"), userId = o.optString("userId"), userName = o.optString("userName"),
                    neighborhoodZone = o.optString("neighborhoodZone"), streetOrWard = o.optString("streetOrWard"),
                    binType = o.optString("binType"), reason = o.optString("reason"),
                    latitude = o.optDouble("latitude", 0.0), longitude = o.optDouble("longitude", 0.0),
                    photoData = o.optString("photoData"), status = o.optString("status"),
                    adminNote = o.optString("adminNote"), createdAt = o.optTs("createdAt"),
                    updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.dustbinRequests

        val ratingsMap = buildMap<String, Int> {
            val ro = root.optJSONObject("dustbinUserRatings") ?: return@buildMap
            ro.keys().forEach { k -> put(k, ro.optInt(k, 5)) }
        }
        val fbMap = buildMap<String, Boolean> {
            val fo = root.optJSONObject("reportFeedbackMap") ?: return@buildMap
            fo.keys().forEach { k -> put(k, fo.optBoolean(k, false)) }
        }

        val broadcasts = root.optJSONArray("wardBroadcasts")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                WardBroadcast(
                    id = o.optString("id"), authorId = o.optString("authorId"),
                    authorName = o.optString("authorName"), authorRole = o.optString("authorRole"),
                    neighborhoodZone = o.optString("neighborhoodZone"), title = o.optString("title"),
                    message = o.optString("message"), priority = o.optString("priority"),
                    createdAt = o.optTs("createdAt")
                )
            }
        } ?: seed.wardBroadcasts

        val schedules = buildMap<String, WardSchedule> {
            val so = root.optJSONObject("wardSchedules")
            if (so == null) {
                putAll(seed.wardSchedules)
            } else {
                so.keys().forEach { k ->
                    val o = so.getJSONObject(k)
                    val dmapObj = o.optJSONObject("dailyWasteMap")
                    val dmap = buildMap<String, String> {
                        dmapObj?.keys()?.forEach { dk -> put(dk, dmapObj.optString(dk)) }
                    }
                    put(
                        k,
                        WardSchedule(
                            id = o.optString("id", k),
                            zoneId = o.optString("zoneId", k),
                            pickupWindow = o.optString("pickupWindow"),
                            dailyWasteMap = dmap,
                            note = o.optString("note"),
                            updatedBy = o.optString("updatedBy"),
                            updatedAt = o.optTs("updatedAt")
                        )
                    )
                }
            }
        }

        val scrapReqs = root.optJSONArray("scrapRequests")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ScrapPickupRequest(
                    id = o.optString("id"), userId = o.optString("userId"),
                    itemsSummary = o.optString("itemsSummary"), bagSize = o.optString("bagSize"),
                    address = o.optString("address"), dealerId = o.optString("dealerId"),
                    dealerName = o.optString("dealerName"), dealerPhone = o.optString("dealerPhone"),
                    status = o.optString("status"), createdAt = o.optTs("createdAt")
                )
            }
        } ?: seed.scrapRequests

        val scrapVerifs = root.optJSONArray("scrapVerifications")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ScrapVerificationRequest(
                    id = o.optString("id"), userId = o.optString("userId"),
                    userName = o.optString("userName"), itemsSummary = o.optString("itemsSummary"),
                    bagSize = o.optString("bagSize"), address = o.optString("address"),
                    dealerName = o.optString("dealerName"), photoData = o.optString("photoData"),
                    status = o.optString("status"), pointsAwarded = o.optLong("pointsAwarded", 0L),
                    adminNote = o.optString("adminNote"), createdAt = o.optTs("createdAt"),
                    updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.scrapVerifications

        val posts = root.optJSONArray("communityPosts")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val likedArr = o.optJSONArray("likedBy") ?: JSONArray()
                CommunityPost(
                    id = o.optString("id"), authorId = o.optString("authorId"),
                    authorName = o.optString("authorName"), authorRole = o.optString("authorRole", "Citizen"),
                    authorPhotoUrl = o.optString("authorPhotoUrl"), wardOrStreet = o.optString("wardOrStreet"),
                    tag = o.optString("tag"), caption = o.optString("caption"),
                    photoData = o.optString("photoData"), beforePhotoData = o.optString("beforePhotoData"),
                    voiceNoteData = o.optString("voiceNoteData"),
                    voiceNoteDurationSec = o.optLong("voiceNoteDurationSec", 0L),
                    likesCount = o.optLong("likesCount", 0L),
                    likedBy = List(likedArr.length()) { likedArr.optString(it) },
                    commentsCount = o.optLong("commentsCount", 0L), sharesCount = o.optLong("sharesCount", 0L),
                    reported = o.optBoolean("reported", false), reportedBy = o.optString("reportedBy"),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.communityPosts

        val commentsMap = buildMap<String, List<CommunityComment>> {
            val co = root.optJSONObject("communityComments")
            if (co == null) putAll(seed.communityComments)
            else co.keys().forEach { pid ->
                val arr = co.optJSONArray(pid) ?: JSONArray()
                put(pid, List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    CommunityComment(
                        id = o.optString("id"), postId = o.optString("postId"),
                        authorId = o.optString("authorId"), authorName = o.optString("authorName"),
                        text = o.optString("text"), voiceNoteData = o.optString("voiceNoteData"),
                        voiceNoteDurationSec = o.optLong("voiceNoteDurationSec", 0L),
                        createdAt = o.optTs("createdAt")
                    )
                })
            }
        }

        val chatThreads = root.optJSONArray("chatThreads")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatThread(
                    id = o.optString("id"), threadType = o.optString("threadType"),
                    ownerId = o.optString("ownerId"), ownerName = o.optString("ownerName"),
                    lastMessagePreview = o.optString("lastMessagePreview"),
                    lastSenderId = o.optString("lastSenderId"), lastSenderName = o.optString("lastSenderName"),
                    lastSenderIsAdmin = o.optBoolean("lastSenderIsAdmin", false),
                    locked = o.optBoolean("locked", false), unreadByAdmin = o.optLong("unreadByAdmin", 0L),
                    unreadByOwner = o.optLong("unreadByOwner", 0L), reportedCount = o.optLong("reportedCount", 0L),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.chatThreads

        val chatMsgs = buildMap<String, List<ChatMessage>> {
            val mo = root.optJSONObject("chatMessages")
            if (mo == null) putAll(seed.chatMessages)
            else mo.keys().forEach { tid ->
                val arr = mo.optJSONArray(tid) ?: JSONArray()
                put(tid, List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    ChatMessage(
                        id = o.optString("id"), threadId = o.optString("threadId"),
                        senderId = o.optString("senderId"), senderName = o.optString("senderName"),
                        senderIsAdmin = o.optBoolean("senderIsAdmin", false),
                        messageType = o.optString("messageType", ChatMessageType.TEXT.id),
                        text = o.optString("text"), photoData = o.optString("photoData"),
                        voiceNoteData = o.optString("voiceNoteData"),
                        voiceNoteDurationSec = o.optLong("voiceNoteDurationSec", 0L),
                        replyToPreview = o.optString("replyToPreview"),
                        reported = o.optBoolean("reported", false),
                        reportReason = o.optString("reportReason"), reportedBy = o.optString("reportedBy"),
                        createdAt = o.optTs("createdAt")
                    )
                })
            }
        }

        val chatReports = root.optJSONArray("chatReports")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatReport(
                    id = o.optString("id"), threadId = o.optString("threadId"),
                    messageId = o.optString("messageId"), reporterId = o.optString("reporterId"),
                    reporterName = o.optString("reporterName"), senderId = o.optString("senderId"),
                    senderName = o.optString("senderName"), messagePreview = o.optString("messagePreview"),
                    reason = o.optString("reason"), status = o.optString("status"),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: emptyList()

        val chatBans = root.optJSONArray("chatBans")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatBan(
                    id = o.optString("id"), userId = o.optString("userId"),
                    displayName = o.optString("displayName"), reason = o.optString("reason"),
                    bannedBy = o.optString("bannedBy"), createdAt = o.optTs("createdAt")
                )
            }
        } ?: emptyList()

        val reuseItems = root.optJSONArray("reuseItems")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ReuseItem(
                    id = o.optString("id"), ownerId = o.optString("ownerId"),
                    ownerName = o.optString("ownerName"), wardOrStreet = o.optString("wardOrStreet"),
                    neighborhoodZone = o.optString("neighborhoodZone"), category = o.optString("category"),
                    title = o.optString("title"), photoData = o.optString("photoData"),
                    contactPhone = o.optString("contactPhone"), status = o.optString("status"),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.reuseItems

        val redemptions = root.optJSONArray("redemptions")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                RewardRedemption(
                    id = o.optString("id"), userId = o.optString("userId"),
                    userName = o.optString("userName"), wardOrStreet = o.optString("wardOrStreet"),
                    neighborhoodZone = o.optString("neighborhoodZone"), rewardType = o.optString("rewardType"),
                    rewardTitle = o.optString("rewardTitle"), pointsCost = o.optLong("pointsCost", 0L),
                    upiId = o.optString("upiId"), status = o.optString("status"),
                    adminNote = o.optString("adminNote"), createdAt = o.optTs("createdAt"),
                    updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.redemptions

        val officials = root.optJSONArray("officialContacts")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                OfficialContact(
                    id = o.optString("id"), district = o.optString("district"),
                    level = o.optString("level"), designation = o.optString("designation"),
                    officerName = o.optString("officerName"), localBodyName = o.optString("localBodyName"),
                    phone = o.optString("phone"), email = o.optString("email"),
                    officeAddress = o.optString("officeAddress"), portalUrl = o.optString("portalUrl"),
                    verified = o.optBoolean("verified", false), isBuiltIn = o.optBoolean("isBuiltIn", false),
                    submittedBy = o.optString("submittedBy"), submittedByName = o.optString("submittedByName"),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: emptyList()

        val settings = root.optJSONObject("appPublicSettings")?.let { o ->
            AppPublicSettings(
                id = o.optString("id", "public"),
                donationUpiId = o.optString("donationUpiId", "vengu77@ybl"),
                donationPayeeName = o.optString("donationPayeeName", "NammaKuppai Green Initiatives"),
                privacyContactEmail = o.optString("privacyContactEmail", ""),
                orgName = o.optString("orgName", "NammaKuppai Civic Community"),
                updatedBy = o.optString("updatedBy", ""),
                updatedAt = o.optTs("updatedAt")
            )
        } ?: AppPublicSettings()

        val collectors = root.optJSONArray("collectors")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GarbageCollector(
                    id = o.optString("id"), name = o.optString("name"),
                    employeeCode = o.optString("employeeCode"), phone = o.optString("phone"),
                    assignedZone = o.optString("assignedZone"), assignedWard = o.optString("assignedWard"),
                    role = o.optString("role"), shift = o.optString("shift"),
                    active = o.optBoolean("active", true), createdBy = o.optString("createdBy"),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.collectors

        val attMap = buildMap<String, List<CollectorAttendanceRecord>> {
            val ao = root.optJSONObject("attendanceByDate")
            if (ao == null) putAll(seed.attendanceByDate)
            else ao.keys().forEach { dateKey ->
                val arr = ao.optJSONArray(dateKey) ?: JSONArray()
                put(dateKey, List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    CollectorAttendanceRecord(
                        id = o.optString("id"), collectorId = o.optString("collectorId"),
                        collectorName = o.optString("collectorName"), employeeCode = o.optString("employeeCode"),
                        zoneId = o.optString("zoneId"), dateKey = o.optString("dateKey"),
                        status = o.optString("status"), checkInTime = o.optString("checkInTime"),
                        note = o.optString("note"), markedBy = o.optString("markedBy"),
                        markedByName = o.optString("markedByName"),
                        createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                    )
                })
            }
        }

        val businesses = root.optJSONArray("bigBusinesses")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                BigBusiness(
                    id = o.optString("id"), name = o.optString("name"), sector = o.optString("sector"),
                    registrationCode = o.optString("registrationCode"), contactPerson = o.optString("contactPerson"),
                    phone = o.optString("phone"), email = o.optString("email"), zoneId = o.optString("zoneId"),
                    address = o.optString("address"), dailyWasteKg = o.optDouble("dailyWasteKg", 0.0),
                    floorAreaSqm = o.optDouble("floorAreaSqm", 0.0), complianceStatus = o.optString("complianceStatus"),
                    greenCreditsHeld = o.optInt("greenCreditsHeld", 0), creditsTarget = o.optInt("creditsTarget", 0),
                    notes = o.optString("notes"), active = o.optBoolean("active", true),
                    createdBy = o.optString("createdBy"), createdAt = o.optTs("createdAt"),
                    updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.bigBusinesses

        val gcListings = root.optJSONArray("gcListings")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GreenCreditListing(
                    id = o.optString("id"), listingType = o.optString("listingType"),
                    sellerId = o.optString("sellerId"), sellerName = o.optString("sellerName"),
                    sellerIsBusiness = o.optBoolean("sellerIsBusiness", false),
                    businessId = o.optString("businessId"), businessName = o.optString("businessName"),
                    zoneId = o.optString("zoneId"), creditsAmount = o.optInt("creditsAmount", 0),
                    pricePerCreditInr = o.optDouble("pricePerCreditInr", 0.0),
                    totalPriceInr = o.optDouble("totalPriceInr", 0.0), status = o.optString("status"),
                    buyerId = o.optString("buyerId"), buyerName = o.optString("buyerName"),
                    buyerBusinessId = o.optString("buyerBusinessId"), buyerBusinessName = o.optString("buyerBusinessName"),
                    note = o.optString("note"), createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.gcListings

        val gcTrades = root.optJSONArray("gcTrades")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GreenCreditTrade(
                    id = o.optString("id"), listingId = o.optString("listingId"),
                    sellerId = o.optString("sellerId"), sellerName = o.optString("sellerName"),
                    buyerId = o.optString("buyerId"), buyerName = o.optString("buyerName"),
                    businessId = o.optString("businessId"), businessName = o.optString("businessName"),
                    zoneId = o.optString("zoneId"), creditsAmount = o.optInt("creditsAmount", 0),
                    pricePerCreditInr = o.optDouble("pricePerCreditInr", 0.0),
                    totalPriceInr = o.optDouble("totalPriceInr", 0.0),
                    tradeKind = o.optString("tradeKind", "P2P"), status = o.optString("status", "COMPLETED"),
                    createdAt = o.optTs("createdAt"), updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.gcTrades

        val directives = root.optJSONArray("nationalDirectives")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                NationalDirective(
                    id = o.optString("id"), authorId = o.optString("authorId"),
                    authorName = o.optString("authorName"), authorTier = o.optString("authorTier"),
                    directiveType = o.optString("directiveType"), targetState = o.optString("targetState"),
                    targetZoneId = o.optString("targetZoneId"), title = o.optString("title"),
                    message = o.optString("message"), createdAt = o.optTs("createdAt")
                )
            }
        } ?: seed.nationalDirectives

        val vans = root.optJSONArray("activeVans")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                VanLocation(
                    id = o.optString("id"), driverId = o.optString("driverId"),
                    driverName = o.optString("driverName"), vehicleLabel = o.optString("vehicleLabel"),
                    zoneId = o.optString("zoneId"), latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0), active = o.optBoolean("active", false),
                    isDemoRoute = o.optBoolean("isDemoRoute", false), ppeVerified = o.optBoolean("ppeVerified", false),
                    updatedAt = o.optTs("updatedAt")
                )
            }
        } ?: seed.activeVans

        LocalOpsSnapshot(
            profile = profile,
            reports = reports,
            dispatchReports = dispatchReports,
            wasteLogs = wasteLogs,
            publicDustbins = publicDustbins,
            dustbinRequests = dustbinRequests,
            dustbinUserRatings = ratingsMap,
            reportFeedbackMap = fbMap,
            wardBroadcasts = broadcasts,
            wardSchedules = schedules,
            scrapRequests = scrapReqs,
            scrapVerifications = scrapVerifs,
            communityPosts = posts,
            communityComments = commentsMap,
            chatThreads = chatThreads,
            chatMessages = chatMsgs,
            chatReports = chatReports,
            chatBans = chatBans,
            reuseItems = reuseItems,
            redemptions = redemptions,
            officialContacts = officials,
            appPublicSettings = settings,
            collectors = collectors,
            attendanceByDate = attMap,
            bigBusinesses = businesses,
            gcListings = gcListings,
            gcTrades = gcTrades,
            nationalDirectives = directives,
            activeVans = vans
        )
    }.getOrElse { createSeededSnapshot(context) }
}
