package com.example.ui

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.DustbinLocalCache
import com.example.data.GreenBinRepository
import com.example.location.OverpassPlacesResult
import com.example.location.OverpassPlacesService
import com.example.model.AppPublicSettings
import com.example.model.ChatBan
import com.example.model.ChatConstants
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatThread
import com.example.model.ChatThreadType
import com.example.model.CivicStanding
import com.example.model.CommunityComment
import com.example.model.CommunityPost
import com.example.model.CommunityTag
import com.example.model.DispatchReport
import com.example.model.DustbinStatus
import com.example.model.DustbinType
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
import com.example.notifications.ComplaintNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActionFeedback(
    @StringRes val messageRes: Int? = null,
    val formatArg: Long? = null,
    val rawError: String? = null
)

class GreenBinViewModel(
    private val userId: String,
    private val repository: GreenBinRepository,
    private val appContext: Context? = null
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(userId)
            .toUiState("Failed to load neighborhood profile")

    val reportsState: StateFlow<UiState<List<WasteReport>>> =
        repository.observeReports(userId)
            .toUiState("Failed to load neighborhood reports")

    val wasteLogsState: StateFlow<UiState<List<WasteLog>>> =
        repository.observeWasteLogs(userId)
            .toUiState("Failed to load eco points")

    val leaderboardState: StateFlow<UiState<List<CivicStanding>>> =
        repository.observeLeaderboard(userId)
            .toUiState("Failed to load community leaderboard")

    val dispatchReportsState: StateFlow<UiState<List<DispatchReport>>> =
        repository.observeDispatchReportsForCitizen(userId)
            .toUiState("Failed to load live report updates")

    val wardBroadcastsState: StateFlow<UiState<List<WardBroadcast>>> =
        repository.observeWardBroadcasts(userId)
            .toUiState("Failed to load municipal alerts", SharingStarted.Eagerly)

    val scrapRequestsState: StateFlow<UiState<List<ScrapPickupRequest>>> =
        repository.observeScrapRequests(userId)
            .toUiState("Failed to load scrap pickup requests")

    val scrapVerificationsState: StateFlow<UiState<List<ScrapVerificationRequest>>> =
        repository.observeMyScrapVerifications(userId)
            .toUiState("Failed to load scrap verifications")

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts()
            .toUiState("Failed to load community feed")

    val communityThreadState: StateFlow<ChatThread?> =
        repository.observeChatThread(ChatConstants.COMMUNITY_THREAD_ID)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val communityMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeChatMessages(ChatConstants.COMMUNITY_THREAD_ID)
            .toUiState("Failed to load community chat")

    val supportThreadId: String = ChatConstants.directThreadId(userId)

    val supportThreadState: StateFlow<ChatThread?> =
        repository.observeChatThread(supportThreadId)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val supportMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeChatMessages(supportThreadId)
            .toUiState("Failed to load support chat")

    val myChatBanState: StateFlow<ChatBan?> =
        repository.observeMyChatBan(userId)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val wardScheduleState: StateFlow<WardSchedule?> =
        profileState
            .map { state ->
                val zoneRaw = (state as? UiState.Success)?.data?.neighborhoodZone
                NeighborhoodZone.fromRaw(zoneRaw).id
            }
            .flatMapLatest { zoneId ->
                repository.observeWardSchedule(zoneId)
            }
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val reuseItemsState: StateFlow<UiState<List<ReuseItem>>> =
        repository.observeReuseItems()
            .toUiState("Failed to load reuse corner items")

    val myRedemptionsState: StateFlow<UiState<List<RewardRedemption>>> =
        repository.observeMyRedemptions(userId)
            .toUiState("Failed to load reward requests")

    val officialContactsState: StateFlow<UiState<List<OfficialContact>>> =
        repository.observeOfficialContacts()
            .toUiState("Failed to load official contacts")

    val appPublicSettingsState: StateFlow<AppPublicSettings> =
        repository.observeAppPublicSettings()
            .catch { emit(AppPublicSettings()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppPublicSettings())

    val publicDustbinsState: StateFlow<UiState<List<PublicDustbin>>> =
        repository.observePublicDustbins()
            .map<List<PublicDustbin>, UiState<List<PublicDustbin>>> { bins ->
                appContext?.let { DustbinLocalCache.saveAll(it, bins) }
                UiState.Success(bins)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val cached = appContext?.let { DustbinLocalCache.loadAll(it) }.orEmpty()
                emit(UiState.Success(cached))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(
                    appContext?.let { DustbinLocalCache.loadAll(it) }.orEmpty()
                )
            )

    private val _nearbyPlacesState = MutableStateFlow<UiState<OverpassPlacesResult>>(
        UiState.Success(OverpassPlacesResult(emptyList(), emptyList()))
    )
    val nearbyPlacesState: StateFlow<UiState<OverpassPlacesResult>> = _nearbyPlacesState.asStateFlow()
    private var lastQueriedCoordsKey: String? = null

    private val _selectedPostId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCommentsState: StateFlow<List<CommunityComment>> =
        _selectedPostId
            .flatMapLatest { postId ->
                if (postId.isNullOrBlank()) flowOf(emptyList())
                else repository.observePostComments(postId).catch { emit(emptyList()) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val fallbackAddressFlow = MutableStateFlow("")
    private var lastSyncedStanding: CivicStanding? = null

    init {
        if (appContext != null) {
            viewModelScope.launch {
                var initialized = false
                wardBroadcastsState.collect { state ->
                    if (state is UiState.Success) {
                        val alerts = state.data
                        if (!initialized) {
                            initialized = true
                            val nowSeconds = System.currentTimeMillis() / 1000L
                            val unseenAlerts = alerts.filter {
                                it.id.isNotBlank() && !ComplaintNotificationHelper.wasWardAlertNotified(appContext, it.id)
                            }
                            val recentUnseen = unseenAlerts.firstOrNull { alert ->
                                val createdSec = alert.createdAt?.seconds ?: return@firstOrNull false
                                (nowSeconds - createdSec) <= 180L
                            }
                            ComplaintNotificationHelper.markWardAlertIdsNotified(
                                appContext,
                                unseenAlerts.filter { it.id != recentUnseen?.id }.map { it.id }
                            )
                            if (recentUnseen != null) {
                                ComplaintNotificationHelper.notifyCitizenWardBroadcast(appContext, recentUnseen)
                            }
                        } else {
                            val newAlerts = alerts.filter {
                                it.id.isNotBlank() && !ComplaintNotificationHelper.wasWardAlertNotified(appContext, it.id)
                            }
                            if (newAlerts.isNotEmpty()) {
                                val latest = newAlerts.first()
                                ComplaintNotificationHelper.markWardAlertIdsNotified(
                                    appContext,
                                    newAlerts.drop(1).map { it.id }
                                )
                                ComplaintNotificationHelper.notifyCitizenWardBroadcast(appContext, latest)
                            }
                        }
                    }
                }
            }

            viewModelScope.launch {
                var communityInitialized = false
                communityThreadState.collect { thread ->
                    if (thread == null) return@collect
                    val key = "${thread.updatedAt?.seconds}_${thread.lastSenderId}_${thread.lastMessagePreview}"
                    if (!communityInitialized) {
                        communityInitialized = true
                        ComplaintNotificationHelper.markChatKeySeen(
                            context = appContext,
                            scopeKey = "citizen_$userId",
                            threadId = ChatConstants.COMMUNITY_THREAD_ID,
                            messageKey = key
                        )
                        return@collect
                    }
                    val isNew = ComplaintNotificationHelper.markAndCheckChatNotified(
                        context = appContext,
                        scopeKey = "citizen_$userId",
                        threadId = ChatConstants.COMMUNITY_THREAD_ID,
                        messageKey = key
                    )
                    if (isNew &&
                        thread.lastSenderId.isNotBlank() &&
                        thread.lastSenderId != userId &&
                        thread.lastMessagePreview.isNotBlank()
                    ) {
                        ComplaintNotificationHelper.notifyCitizenChatMessage(
                            context = appContext,
                            threadId = ChatConstants.COMMUNITY_THREAD_ID,
                            senderName = thread.lastSenderName,
                            previewText = thread.lastMessagePreview,
                            isCommunity = true
                        )
                    }
                }
            }

            viewModelScope.launch {
                var supportInitialized = false
                supportThreadState.collect { thread ->
                    if (thread == null) return@collect
                    val key = "${thread.updatedAt?.seconds}_${thread.lastSenderId}_${thread.lastMessagePreview}"
                    if (!supportInitialized) {
                        supportInitialized = true
                        ComplaintNotificationHelper.markChatKeySeen(
                            context = appContext,
                            scopeKey = "citizen_$userId",
                            threadId = supportThreadId,
                            messageKey = key
                        )
                        return@collect
                    }
                    val isNew = ComplaintNotificationHelper.markAndCheckChatNotified(
                        context = appContext,
                        scopeKey = "citizen_$userId",
                        threadId = supportThreadId,
                        messageKey = key
                    )
                    if (isNew &&
                        thread.lastSenderId.isNotBlank() &&
                        thread.lastSenderId != userId &&
                        thread.lastMessagePreview.isNotBlank()
                    ) {
                        ComplaintNotificationHelper.notifyCitizenChatMessage(
                            context = appContext,
                            threadId = supportThreadId,
                            senderName = thread.lastSenderName,
                            previewText = thread.lastMessagePreview,
                            isCommunity = false
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(
                profileState,
                reportsState,
                wasteLogsState,
                scrapRequestsState,
                fallbackAddressFlow
            ) { profUi, repUi, logUi, scrapUi, fallbackAddr ->
                if (profUi is UiState.Success &&
                    repUi is UiState.Success &&
                    logUi is UiState.Success &&
                    scrapUi is UiState.Success
                ) {
                    val prof = profUi.data
                    val reports = repUi.data
                    val logs = logUi.data
                    val scrapRequests = scrapUi.data
                    val displayName = prof?.displayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: "MyKuppai Citizen"
                    val street = prof?.streetAddress?.trim()?.takeIf { it.isNotBlank() }
                        ?: fallbackAddr.trim()
                    CivicStanding(
                        userId = userId,
                        displayName = displayName,
                        streetName = street,
                        ecoPoints = logs.sumOf { it.ecoPoints },
                        cleanStreakDays = prof?.cleanStreakDays ?: 0L,
                        pickupsCompleted = scrapRequests.size.toLong(),
                        reportsCount = reports.size.toLong(),
                        cleanedSpotsCount = reports.count {
                            ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED
                        }.toLong()
                    )
                } else {
                    null
                }
            }.collectLatest { standing ->
                if (standing != null && standing != lastSyncedStanding) {
                    lastSyncedStanding = standing
                    repository.upsertCivicStanding(standing)
                }
            }
        }
    }

    fun updateFallbackAddress(address: String) {
        fallbackAddressFlow.value = address
    }

    private val _actionFeedback = MutableStateFlow<ActionFeedback?>(null)
    val actionFeedback: StateFlow<ActionFeedback?> = _actionFeedback.asStateFlow()

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    fun saveZoneSettings(
        displayName: String,
        zone: NeighborhoodZone,
        streetAddress: String,
        remindersEnabled: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.saveUserProfile(displayName, zone, streetAddress, remindersEnabled)
            result.fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.msg_zone_updated)
                    onComplete()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not save settings"
                    )
                }
            )
        }
    }

    fun createReport(
        issueType: ReportIssueType,
        location: String,
        description: String,
        severity: ReportSeverity,
        anonymous: Boolean,
        beforePhotoUri: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val prof = (profileState.value as? UiState.Success)?.data
            val result = repository.createReport(
                issueType = issueType,
                location = location,
                description = description,
                severity = severity,
                anonymous = anonymous,
                beforePhotoUri = beforePhotoUri,
                photoData = photoData,
                voiceNoteData = voiceNoteData,
                voiceNoteDurationSec = voiceNoteDurationSec,
                reporterName = prof?.displayName?.takeIf { it.isNotBlank() } ?: "MyKuppai Resident",
                neighborhoodZone = NeighborhoodZone.fromRaw(prof?.neighborhoodZone)
            )
            result.fold(
                onSuccess = {
                    viewModelScope.launch {
                        repository.logWasteDiversion(
                            stream = WasteStream.CIVIC_REPORT,
                            itemLabel = "Dumping Report: ${issueType.titleEn}".take(80),
                            weightKg = 1.0,
                            ecoPoints = 20L
                        )
                    }
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_report_submitted_pts,
                        formatArg = 20L
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Failed to submit report"
                    )
                }
            )
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            val result = repository.deleteReport(reportId)
            result.fold(
                onSuccess = { _actionFeedback.value = ActionFeedback(messageRes = R.string.msg_report_deleted) },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not delete report"
                    )
                }
            )
        }
    }

    fun createScrapPickupRequest(
        itemsSummary: String,
        bagSize: ScrapBagSize,
        address: String,
        dealer: ScrapDealer,
        photoData: String,
        userName: String = "",
        onSuccess: () -> Unit,
        onError: () -> Unit = {}
    ) {
        if (photoData.isBlank() || photoData.length < 100) {
            _actionFeedback.value = ActionFeedback(messageRes = R.string.scrap_photo_required_error)
            onError()
            return
        }
        val existingVerifs = (scrapVerificationsState.value as? UiState.Success)?.data.orEmpty()
        val hasPending = existingVerifs.any {
            ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.PENDING
        }
        if (hasPending) {
            _actionFeedback.value = ActionFeedback(messageRes = R.string.scrap_limit_pending_error)
            onError()
            return
        }
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayKey = dateFmt.format(Date())
        val todayCount = existingVerifs.count { req ->
            val ts = req.createdAt?.toDate() ?: return@count false
            dateFmt.format(ts) == todayKey
        }
        if (todayCount >= 2) {
            _actionFeedback.value = ActionFeedback(messageRes = R.string.scrap_limit_daily_error)
            onError()
            return
        }
        viewModelScope.launch {
            val resolvedName = userName.trim().ifBlank {
                (profileState.value as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
                    ?: "MyKuppai Citizen"
            }
            val verifResult = repository.submitScrapVerification(
                userName = resolvedName,
                itemsSummary = itemsSummary,
                bagSize = bagSize,
                address = address,
                dealerName = dealer.name,
                photoData = photoData
            )
            verifResult.fold(
                onSuccess = {
                    // Record pickup request locally in history as well (0 instant Eco-Points awarded).
                    repository.createScrapPickupRequest(
                        itemsSummary = itemsSummary,
                        bagSize = bagSize,
                        address = address,
                        dealer = dealer
                    )
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_scrap_pending_verification
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not submit scrap verification"
                    )
                    onError()
                }
            )
        }
    }

    fun loadNearbyPlaces(latitude: Double, longitude: Double, forceRefresh: Boolean = false) {
        val key = String.format(Locale.US, "%.3f,%.3f", latitude, longitude)
        if (!forceRefresh && lastQueriedCoordsKey == key && _nearbyPlacesState.value is UiState.Success) {
            val existing = (_nearbyPlacesState.value as UiState.Success).data
            if (!existing.hadNetworkError) return
        }
        lastQueriedCoordsKey = key
        viewModelScope.launch {
            _nearbyPlacesState.value = UiState.Loading
            val res = OverpassPlacesService.fetchNearbyPlaces(latitude, longitude, forceRefresh)
            _nearbyPlacesState.value = UiState.Success(res)
        }
    }

    fun addMissingDustbin(
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addPublicDustbin(
                binType = binType,
                latitude = latitude,
                longitude = longitude,
                note = note,
                areaLabel = areaLabel,
                photoData = photoData
            )
            result.fold(
                onSuccess = { savedBin ->
                    appContext?.let { DustbinLocalCache.upsertOne(it, savedBin) }
                    viewModelScope.launch {
                        repository.logWasteDiversion(
                            stream = WasteStream.CIVIC_REPORT,
                            itemLabel = "Pinned Dustbin: ${binType.labelEn}".take(80),
                            weightKg = 1.0,
                            ecoPoints = 10L
                        )
                    }
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_dustbin_added_pts,
                        formatArg = 10L
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not save dustbin pin"
                    )
                }
            )
        }
    }

    fun reportDustbinOverflow(
        dustbinDocId: String,
        binName: String,
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        landmark: String,
        overflowPhotoData: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val prof = (profileState.value as? UiState.Success)?.data
            val reporterName = prof?.displayName?.takeIf { it.isNotBlank() } ?: "MyKuppai Resident"
            val zone = NeighborhoodZone.fromRaw(prof?.neighborhoodZone)
            val result = repository.reportDustbinOverflow(
                dustbinDocId = dustbinDocId,
                binName = binName,
                binType = binType,
                latitude = latitude,
                longitude = longitude,
                landmark = landmark,
                overflowPhotoData = overflowPhotoData,
                reporterName = reporterName,
                neighborhoodZone = zone
            )
            result.fold(
                onSuccess = {
                    if (dustbinDocId.isNotBlank()) {
                        appContext?.let {
                            DustbinLocalCache.updateStatus(
                                it,
                                dustbinDocId,
                                DustbinStatus.OVERFLOWING,
                                overflowPhotoData
                            )
                        }
                    }
                    viewModelScope.launch {
                        repository.logWasteDiversion(
                            stream = WasteStream.CIVIC_REPORT,
                            itemLabel = "Overflowing Bin: $binName".take(80),
                            weightKg = 1.0,
                            ecoPoints = 10L
                        )
                    }
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_dustbin_overflow_reported,
                        formatArg = 10L
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not report overflowing bin"
                    )
                }
            )
        }
    }

    fun claimHomeCompostingBonus() {
        viewModelScope.launch {
            val result = repository.logWasteDiversion(
                stream = WasteStream.COMPOST,
                itemLabel = "Home Composting Started",
                weightKg = 2.5,
                ecoPoints = 15L
            )
            result.fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_compost_claimed_pts,
                        formatArg = 15L
                    )
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not claim composting bonus"
                    )
                }
            )
        }
    }

    fun createCommunityPost(
        tag: CommunityTag,
        caption: String,
        photoData: String,
        beforePhotoData: String = "",
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0,
        customWardOrStreet: String = "",
        authorRole: String = "Citizen",
        authorPhotoUrl: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val prof = (profileState.value as? UiState.Success)?.data
            val authorName = prof?.displayName?.takeIf { it.isNotBlank() } ?: "MyKuppai Citizen"
            val wardOrStreet = customWardOrStreet.trim().ifBlank {
                prof?.streetAddress?.takeIf { it.isNotBlank() }
                    ?: fallbackAddressFlow.value.ifBlank { "My Ward" }
            }
            val result = repository.createCommunityPost(
                authorName = authorName,
                authorRole = authorRole,
                authorPhotoUrl = authorPhotoUrl,
                wardOrStreet = wardOrStreet,
                tag = tag,
                caption = caption,
                photoData = photoData,
                beforePhotoData = beforePhotoData,
                voiceNoteData = voiceNoteData,
                voiceNoteDurationSec = voiceNoteDurationSec
            )
            result.fold(
                onSuccess = {
                    viewModelScope.launch {
                        repository.logWasteDiversion(
                            stream = WasteStream.COMMUNITY,
                            itemLabel = "Community Post (${tag.labelEn})".take(80),
                            weightKg = 1.0,
                            ecoPoints = 10L
                        )
                    }
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_community_posted_pts,
                        formatArg = 10L
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not publish post"
                    )
                }
            )
        }
    }

    fun toggleAppreciatePost(postId: String) {
        viewModelScope.launch {
            repository.toggleAppreciatePost(postId).onFailure { e ->
                _actionFeedback.value = ActionFeedback(
                    rawError = e.localizedMessage ?: "Could not update appreciation"
                )
            }
        }
    }

    fun shareCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.incrementCommunityShare(postId)
        }
    }

    fun reportCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.reportCommunityPost(postId).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.community_post_reported)
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not report post"
                    )
                }
            )
        }
    }

    fun selectPostForComments(postId: String?) {
        _selectedPostId.value = postId
    }

    fun addCommunityComment(
        postId: String,
        text: String,
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val prof = (profileState.value as? UiState.Success)?.data
            val authorName = prof?.displayName?.takeIf { it.isNotBlank() } ?: "MyKuppai Citizen"
            val result = repository.addCommunityComment(
                postId = postId,
                authorName = authorName,
                text = text,
                voiceNoteData = voiceNoteData,
                voiceNoteDurationSec = voiceNoteDurationSec
            )
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not post comment"
                    )
                }
            )
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            val result = repository.deleteCommunityPost(postId)
            result.fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.msg_community_deleted)
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not remove post"
                    )
                }
            )
        }
    }

    fun sendChatMessage(
        threadId: String,
        threadType: ChatThreadType,
        messageType: ChatMessageType,
        text: String,
        photoData: String = "",
        voiceNoteData: String = "",
        voiceNoteDurationSec: Int = 0,
        replyToPreview: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val prof = (profileState.value as? UiState.Success)?.data
            val senderName = prof?.displayName?.takeIf { it.isNotBlank() } ?: "MyKuppai Resident"
            repository.sendChatMessage(
                threadId = threadId,
                threadType = threadType,
                senderName = senderName,
                messageType = messageType,
                text = text,
                photoData = photoData,
                voiceNoteData = voiceNoteData,
                voiceNoteDurationSec = voiceNoteDurationSec,
                replyToPreview = replyToPreview
            ).fold(
                onSuccess = { onSuccess() },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not send message"
                    )
                }
            )
        }
    }

    fun markSupportRead() {
        viewModelScope.launch {
            repository.markSupportThreadRead(supportThreadId)
        }
    }

    fun reportChatMessage(
        threadId: String,
        message: ChatMessage,
        reason: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val prof = (profileState.value as? UiState.Success)?.data
            val reporterName = prof?.displayName?.takeIf { it.isNotBlank() } ?: "MyKuppai Resident"
            repository.reportChatMessage(
                threadId = threadId,
                message = message,
                reporterName = reporterName,
                reason = reason
            ).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.chat_msg_reported)
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not report message"
                    )
                }
            )
        }
    }

    fun deleteChatMessage(threadId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteChatMessage(threadId, messageId).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.chat_msg_deleted)
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not delete message"
                    )
                }
            )
        }
    }

    fun submitMissedPickupAlert(
        streetAddress: String,
        reporterName: String,
        zone: NeighborhoodZone,
        dateLabel: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanLoc = streetAddress.trim().ifBlank { "My Ward" }.take(160).let {
                if (it.length < 3) "Ward Area" else it
            }
            val desc = "Kuppai Vandi missed pickup reported for $cleanLoc on $dateLabel".take(400)
            val result = repository.createReport(
                issueType = ReportIssueType.MISSED_PICKUP,
                location = cleanLoc,
                description = desc,
                severity = ReportSeverity.MEDIUM,
                anonymous = false,
                beforePhotoUri = "",
                reporterName = reporterName,
                neighborhoodZone = zone
            )
            result.fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.kuppai_vandi_alert_sent)
                    onComplete(true)
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not send missed pickup alert"
                    )
                    onComplete(false)
                }
            )
        }
    }

    fun createReuseItem(
        ownerName: String,
        wardOrStreet: String,
        zone: NeighborhoodZone,
        category: ReuseCategory,
        title: String,
        photoData: String,
        contactPhone: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createReuseItem(
                ownerName = ownerName,
                wardOrStreet = wardOrStreet,
                zone = zone,
                category = category,
                title = title,
                photoData = photoData,
                contactPhone = contactPhone
            ).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_reuse_posted_pts,
                        formatArg = 15L
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not post reuse item"
                    )
                }
            )
        }
    }

    fun markReuseItemStatus(itemId: String, status: ReuseStatus) {
        viewModelScope.launch {
            repository.updateReuseItemStatus(itemId, status).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(
                        messageRes = if (status == ReuseStatus.GIVEN_AWAY) {
                            R.string.msg_reuse_marked_given
                        } else {
                            R.string.msg_reuse_marked_available
                        }
                    )
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not update item status"
                    )
                }
            )
        }
    }

    fun deleteReuseItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteReuseItem(itemId).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.msg_reuse_deleted)
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not delete item"
                    )
                }
            )
        }
    }

    fun submitRewardRedemption(
        userName: String,
        wardOrStreet: String,
        zone: NeighborhoodZone,
        rewardType: RewardItemType,
        rewardTitle: String,
        availableBalance: Long,
        upiId: String,
        onSuccess: () -> Unit = {}
    ) {
        if (availableBalance < rewardType.pointsCost) {
            _actionFeedback.value = ActionFeedback(messageRes = R.string.reward_not_enough_pts)
            return
        }
        viewModelScope.launch {
            repository.submitRewardRedemption(
                userName = userName,
                wardOrStreet = wardOrStreet,
                zone = zone,
                rewardType = rewardType,
                rewardTitle = rewardTitle,
                upiId = upiId
            ).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.reward_request_sent)
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not submit redemption request"
                    )
                }
            )
        }
    }

    fun submitCivicQuickIssue(
        issueType: ReportIssueType,
        location: String,
        note: String,
        reporterName: String,
        zone: NeighborhoodZone,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanLoc = location.trim().ifBlank { "My Ward" }.take(160).let {
                if (it.length < 3) "Ward Area" else it
            }
            val cleanDesc = note.trim().ifBlank { "${issueType.titleEn} reported at $cleanLoc" }.take(400)
            repository.createReport(
                issueType = issueType,
                location = cleanLoc,
                description = cleanDesc,
                severity = ReportSeverity.MEDIUM,
                anonymous = false,
                beforePhotoUri = "",
                reporterName = reporterName,
                neighborhoodZone = zone
            ).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.civic_quick_issue_sent)
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not send issue alert"
                    )
                }
            )
        }
    }

    fun addOfficialContact(
        district: String,
        level: OfficialLevel,
        designation: String,
        officerName: String,
        localBodyName: String,
        phone: String,
        email: String,
        officeAddress: String,
        submittedByName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addOfficialContact(
                district = district,
                level = level,
                designation = designation,
                officerName = officerName,
                localBodyName = localBodyName,
                phone = phone,
                email = email,
                officeAddress = officeAddress,
                submittedByName = submittedByName
            ).fold(
                onSuccess = {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.official_added_msg)
                    onSuccess()
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not add official contact"
                    )
                }
            )
        }
    }

    fun deleteOfficialContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteOfficialContact(contactId)
                .onSuccess {
                    _actionFeedback.value = ActionFeedback(messageRes = R.string.official_deleted_msg)
                }
                .onFailure { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Could not delete official contact"
                    )
                }
        }
    }

    fun markTabExplored(tabId: String, allTabsCount: Int, fallbackAddress: String) {
        viewModelScope.launch {
            val result = repository.recordTabExplored(tabId, allTabsCount, fallbackAddress)
            result.onSuccess { earned ->
                if (earned > 0) {
                    _actionFeedback.value = ActionFeedback(
                        messageRes = R.string.msg_explored_section_pts,
                        formatArg = earned.toLong()
                    )
                }
            }
        }
    }

    fun checkInCleanStreak(fallbackAddress: String) {
        viewModelScope.launch {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val todayIso = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayIso = fmt.format(cal.time)
            val result = repository.checkInCleanStreak(todayIso, yesterdayIso, fallbackAddress)
            result.fold(
                onSuccess = { newStreak ->
                    if (newStreak > 0L) {
                        _actionFeedback.value = ActionFeedback(
                            messageRes = R.string.msg_streak_checked_in,
                            formatArg = newStreak
                        )
                    } else {
                        _actionFeedback.value = ActionFeedback(messageRes = R.string.msg_streak_already_done)
                    }
                },
                onFailure = { e ->
                    _actionFeedback.value = ActionFeedback(
                        rawError = e.localizedMessage ?: "Failed to log streak"
                    )
                }
            )
        }
    }

    private fun <T> Flow<T>.toUiState(
        fallbackError: String,
        started: SharingStarted = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS)
    ): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = started,
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "GreenBinVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
