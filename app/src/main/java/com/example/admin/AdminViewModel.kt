package com.example.admin

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.model.AppPublicSettings
import com.example.model.BroadcastPriority
import com.example.model.ChatBan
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
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.RewardRedemption
import com.example.model.RewardRedemptionStatus
import com.example.model.ScrapVerificationRequest
import com.example.model.ScrapVerificationStatus
import com.example.model.WardBroadcast
import com.example.model.WardSchedule
import com.example.notifications.ComplaintNotificationHelper
import com.example.ui.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminFeedback(
    @StringRes val messageRes: Int? = null,
    val rawError: String? = null
)

enum class SupervisorSortMode {
    DATE, WARD
}

class AdminOpsViewModel(
    private val user: FirebaseUser,
    private val repository: AdminRepository,
    private val appContext: Context? = null
) : ViewModel() {

    val userId: String = user.uid
    val isHeadAdmin: Boolean = isHeadAdminUser(user)
    val userEmail: String = user.email.orEmpty()
    val supervisorDisplayName: String =
        user.displayName?.trim()?.takeIf { it.isNotBlank() } ?: "Sanitary Supervisor"

    val reportsState: StateFlow<UiState<List<DispatchReport>>> =
        repository.observeAllDispatchReports(userId)
            .toUiState("Failed to load citizen reports", SharingStarted.Eagerly)

    private val _selectedScheduleZone = MutableStateFlow(NeighborhoodZone.CHENNAI_CENTRAL)
    val selectedScheduleZone: StateFlow<NeighborhoodZone> = _selectedScheduleZone.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val wardScheduleState: StateFlow<WardSchedule?> =
        _selectedScheduleZone.flatMapLatest { zone ->
            repository.observeWardSchedule(zone)
        }.catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectScheduleZone(zone: NeighborhoodZone) {
        _selectedScheduleZone.value = zone
    }

    fun saveWardSchedule(
        zone: NeighborhoodZone,
        pickupWindow: String,
        dailyWasteMap: Map<String, String>,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveWardSchedule(zone, pickupWindow, dailyWasteMap, note)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_schedule_saved)
                    onSuccess()
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to save schedule")
                }
        }
    }

    val highPriorityOpenReports: StateFlow<List<DispatchReport>> =
        reportsState
            .map { state ->
                val list = (state as? UiState.Success)?.data.orEmpty()
                list.filter {
                    ReportSeverity.fromRaw(it.severity) == ReportSeverity.HIGH &&
                        ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    val broadcastsState: StateFlow<UiState<List<WardBroadcast>>> =
        repository.observeWardBroadcasts(userId)
            .toUiState("Failed to load ward alerts")

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPostsForModeration(userId)
            .toUiState("Failed to load community posts")

    val dustbinsState: StateFlow<UiState<List<PublicDustbin>>> =
        repository.observeAllPublicDustbins(userId)
            .toUiState("Failed to load dustbins", SharingStarted.Eagerly)

    val wasteLogsState: StateFlow<UiState<List<com.example.model.WasteLog>>> =
        repository.observeAllWasteLogs(userId)
            .toUiState("Failed to load waste collection logs", SharingStarted.Eagerly)

    val standingsState: StateFlow<UiState<List<com.example.model.CivicStanding>>> =
        repository.observeAllStandings(userId)
            .toUiState("Failed to load citizen standings", SharingStarted.Eagerly)

    val userZonesState: StateFlow<Map<String, String>> =
        repository.observeAllUserZones(userId)
            .catch { emit(emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val overflowingDustbinsCount: StateFlow<Int> =
        dustbinsState
            .map { state ->
                val list = (state as? UiState.Success)?.data.orEmpty()
                list.count { DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = 0
            )

    val chatThreadsState: StateFlow<UiState<List<ChatThread>>> =
        repository.observeAllChatThreads(userId)
            .toUiState("Failed to load chats", SharingStarted.Eagerly)

    val chatReportsState: StateFlow<UiState<List<ChatReport>>> =
        repository.observeChatReports(userId)
            .toUiState("Failed to load chat reports", SharingStarted.Eagerly)

    val chatBansState: StateFlow<UiState<List<ChatBan>>> =
        repository.observeChatBans(userId)
            .toUiState("Failed to load muted users")

    val chatAttentionCount: StateFlow<Int> =
        kotlinx.coroutines.flow.combine(chatThreadsState, chatReportsState) { threadsUi, reportsUi ->
            val unread = (threadsUi as? UiState.Success)?.data.orEmpty().sumOf { if (it.unreadByAdmin > 0L) 1 else 0 }
            val openReports = (reportsUi as? UiState.Success)?.data.orEmpty().count {
                ChatReportStatus.fromRaw(it.status) == ChatReportStatus.OPEN
            }
            unread + openReports
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val redemptionsState: StateFlow<UiState<List<RewardRedemption>>> =
        repository.observeAllRedemptions(userId)
            .toUiState("Failed to load reward requests", SharingStarted.Eagerly)

    val pendingRedemptionsCount: StateFlow<Int> =
        redemptionsState
            .map { state ->
                val list = (state as? UiState.Success)?.data.orEmpty()
                list.count { RewardRedemptionStatus.fromRaw(it.status) == RewardRedemptionStatus.PENDING }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun updateRedemptionStatus(redemptionId: String, status: RewardRedemptionStatus, adminNote: String) {
        viewModelScope.launch {
            repository.updateRedemptionStatus(redemptionId, status, adminNote)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_reward_updated)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update reward request")
                }
        }
    }

    val appPublicSettingsState: StateFlow<AppPublicSettings> =
        repository.observeAppPublicSettings(userId)
            .catch { emit(AppPublicSettings()) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppPublicSettings())

    fun saveAppPublicSettings(
        donationUpiId: String,
        donationPayeeName: String,
        privacyContactEmail: String,
        orgName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveAppPublicSettings(donationUpiId, donationPayeeName, privacyContactEmail, orgName)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_settings_saved)
                    onSuccess()
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to save settings")
                }
        }
    }

    val communityOfficialsState: StateFlow<UiState<List<OfficialContact>>> =
        repository.observeCommunityOfficials(userId)
            .toUiState("Failed to load community officials")

    fun setOfficialVerified(contactId: String, verified: Boolean) {
        viewModelScope.launch {
            repository.setOfficialVerified(contactId, verified)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_official_updated)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update official")
                }
        }
    }

    fun deleteOfficialContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteOfficialContact(contactId)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_official_deleted)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to delete official")
                }
        }
    }

    val scrapVerificationsState: StateFlow<UiState<List<ScrapVerificationRequest>>> =
        repository.observeAllScrapVerifications(userId)
            .toUiState("Failed to load scrap verifications", SharingStarted.Eagerly)

    val pendingScrapVerifCount: StateFlow<Int> =
        scrapVerificationsState
            .map { state ->
                val list = (state as? UiState.Success)?.data.orEmpty()
                list.count { ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.PENDING }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun reviewScrapVerification(
        request: ScrapVerificationRequest,
        approved: Boolean,
        adminNote: String
    ) {
        viewModelScope.launch {
            repository.reviewScrapVerification(request, approved, adminNote)
                .onSuccess {
                    _feedback.value = AdminFeedback(
                        messageRes = if (approved) {
                            R.string.admin_scrap_verified_msg
                        } else {
                            R.string.admin_scrap_rejected_msg
                        }
                    )
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(
                        rawError = err.localizedMessage ?: "Failed to review scrap verification"
                    )
                }
        }
    }

    private val _selectedChatThreadId = MutableStateFlow<String?>(null)
    val selectedChatThreadId: StateFlow<String?> = _selectedChatThreadId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedChatMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatThreadId
            .flatMapLatest { threadId ->
                if (threadId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
                else repository.observeChatMessages(userId, threadId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load messages")) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Success(emptyList()))

    private val _sortMode = MutableStateFlow(SupervisorSortMode.DATE)
    val sortMode: StateFlow<SupervisorSortMode> = _sortMode.asStateFlow()

    private val notifiedHighReportIds = mutableSetOf<String>()
    private val dismissedHighReportIds = mutableSetOf<String>()
    private var firstHighSnapshotProcessed = false

    private val _feedback = MutableStateFlow<AdminFeedback?>(null)
    val feedback: StateFlow<AdminFeedback?> = _feedback.asStateFlow()

    init {
        if (appContext != null) {
            viewModelScope.launch {
                var initialized = false
                chatThreadsState.collect { state ->
                    if (state !is UiState.Success) return@collect
                    val threads = state.data
                    if (!initialized) {
                        initialized = true
                        threads.forEach { t ->
                            val key = "${t.updatedAt?.seconds}_${t.lastSenderId}_${t.lastMessagePreview}"
                            ComplaintNotificationHelper.markChatKeySeen(appContext, "admin", t.id, key)
                        }
                        return@collect
                    }
                    threads.forEach { t ->
                        val key = "${t.updatedAt?.seconds}_${t.lastSenderId}_${t.lastMessagePreview}"
                        val isNew = ComplaintNotificationHelper.markAndCheckChatNotified(
                            context = appContext,
                            scopeKey = "admin",
                            threadId = t.id,
                            messageKey = key
                        )
                        if (isNew &&
                            t.lastSenderId.isNotBlank() &&
                            t.lastSenderId != userId &&
                            !t.lastSenderIsAdmin &&
                            t.lastMessagePreview.isNotBlank() &&
                            _selectedChatThreadId.value != t.id
                        ) {
                            ComplaintNotificationHelper.notifyAdminChatMessage(
                                context = appContext,
                                threadId = t.id,
                                senderName = t.lastSenderName.ifBlank { t.ownerName },
                                previewText = t.lastMessagePreview
                            )
                        }
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun setSortMode(mode: SupervisorSortMode) {
        _sortMode.value = mode
    }

    fun checkAndDispatchHighPriorityAlert(context: Context, openHighReports: List<DispatchReport>) {
        if (reportsState.value !is UiState.Success) return

        val currentBanner = AdminHighPriorityAlertCoordinator.activeBanner.value
        if (currentBanner != null && currentBanner.reportId.isNotBlank() && !currentBanner.sourceFcm) {
            val stillOpen = openHighReports.any { it.id == currentBanner.reportId }
            if (!stillOpen) {
                AdminHighPriorityAlertCoordinator.dismissBanner()
            }
        }

        if (!firstHighSnapshotProcessed) {
            firstHighSnapshotProcessed = true
            notifiedHighReportIds.addAll(openHighReports.map { it.id })
            val topOpen = openHighReports.firstOrNull { it.id !in dismissedHighReportIds }
            if (topOpen != null && AdminHighPriorityAlertCoordinator.activeBanner.value == null) {
                AdminHighPriorityAlertCoordinator.postHighPriorityIssueAlert(
                    context = context.applicationContext,
                    banner = AdminHighPriorityAlertCoordinator.bannerFromReport(topOpen, sourceFcm = false),
                    postSystemTrayNotification = false
                )
            }
            return
        }

        val newlyReported = openHighReports.filter { it.id !in notifiedHighReportIds }
        if (newlyReported.isNotEmpty()) {
            notifiedHighReportIds.addAll(newlyReported.map { it.id })
            val urgent = newlyReported.first()
            dismissedHighReportIds.remove(urgent.id)
            AdminHighPriorityAlertCoordinator.postHighPriorityIssueAlert(
                context = context.applicationContext,
                banner = AdminHighPriorityAlertCoordinator.bannerFromReport(urgent, sourceFcm = false),
                postSystemTrayNotification = true
            )
        }
    }

    fun dismissActiveHighPriorityBanner() {
        val current = AdminHighPriorityAlertCoordinator.activeBanner.value
        if (current != null && current.reportId.isNotBlank()) {
            dismissedHighReportIds.add(current.reportId)
        }
        AdminHighPriorityAlertCoordinator.dismissBanner()
    }

    fun updateReportDispatch(
        report: DispatchReport,
        status: ReportStatus,
        note: String,
        assignedStaffName: String? = null
    ) {
        viewModelScope.launch {
            val resolvedStaff = assignedStaffName?.trim()?.takeIf { it.isNotBlank() } ?: supervisorDisplayName
            repository.updateReportDispatch(
                report = report,
                newStatus = status,
                resolutionNote = note,
                staffName = resolvedStaff
            ).onSuccess {
                _feedback.value = AdminFeedback(messageRes = R.string.admin_msg_report_updated)
            }.onFailure { err ->
                _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update report")
            }
        }
    }

    fun publishBroadcast(
        zone: NeighborhoodZone,
        title: String,
        message: String,
        priority: BroadcastPriority,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.publishBroadcast(
                authorName = supervisorDisplayName,
                zone = zone,
                title = title,
                message = message,
                priority = priority
            ).onSuccess { createdBroadcast ->
                appContext?.let { ctx ->
                    ComplaintNotificationHelper.notifyCitizenWardBroadcast(ctx, createdBroadcast)
                }
                _feedback.value = AdminFeedback(messageRes = R.string.admin_broadcast_sent)
                onSuccess()
            }.onFailure { err ->
                _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to send alert")
            }
        }
    }

    fun deleteBroadcast(alertId: String) {
        viewModelScope.launch {
            repository.deleteBroadcast(alertId)
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to delete alert")
                }
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.msg_community_deleted)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to remove post")
                }
        }
    }

    fun addOfficialDustbin(
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addOfficialDustbin(
                binType = binType,
                latitude = latitude,
                longitude = longitude,
                note = note,
                areaLabel = areaLabel,
                photoData = photoData
            ).onSuccess {
                _feedback.value = AdminFeedback(messageRes = R.string.admin_msg_dustbin_added)
                onSuccess()
            }.onFailure { err ->
                _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to add dustbin")
            }
        }
    }

    fun markDustbinResolved(binId: String) {
        viewModelScope.launch {
            repository.markDustbinResolved(binId)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_msg_dustbin_resolved)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update dustbin")
                }
        }
    }

    fun deletePublicDustbin(binId: String) {
        viewModelScope.launch {
            repository.deletePublicDustbin(binId)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_msg_dustbin_deleted)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to delete dustbin")
                }
        }
    }

    fun selectChatThread(threadId: String?) {
        _selectedChatThreadId.value = threadId
        if (!threadId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.markAdminThreadRead(threadId)
            }
        }
    }

    fun sendAdminChatMessage(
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
            repository.sendAdminChatMessage(
                threadId = threadId,
                threadType = threadType,
                senderName = supervisorDisplayName,
                messageType = messageType,
                text = text,
                photoData = photoData,
                voiceNoteData = voiceNoteData,
                voiceNoteDurationSec = voiceNoteDurationSec,
                replyToPreview = replyToPreview
            ).onSuccess {
                onSuccess()
            }.onFailure { err ->
                _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to send message")
            }
        }
    }

    fun setThreadLocked(threadId: String, locked: Boolean) {
        viewModelScope.launch {
            repository.setThreadLocked(threadId, locked)
                .onSuccess {
                    _feedback.value = AdminFeedback(
                        messageRes = if (locked) R.string.admin_chat_msg_locked else R.string.admin_chat_msg_unlocked
                    )
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update thread")
                }
        }
    }

    fun deleteAnyChatMessage(threadId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteAnyChatMessage(threadId, messageId)
                .onSuccess {
                    _feedback.value = AdminFeedback(messageRes = R.string.chat_msg_deleted)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to delete message")
                }
        }
    }

    fun deleteChatThread(threadId: String) {
        viewModelScope.launch {
            repository.deleteChatThread(threadId)
                .onSuccess {
                    if (_selectedChatThreadId.value == threadId) _selectedChatThreadId.value = null
                    _feedback.value = AdminFeedback(messageRes = R.string.admin_chat_thread_deleted)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to delete thread")
                }
        }
    }

    fun resolveChatReport(report: ChatReport, removeMessage: Boolean) {
        viewModelScope.launch {
            repository.resolveChatReport(report, removeMessage)
                .onSuccess {
                    _feedback.value = AdminFeedback(
                        messageRes = if (removeMessage) R.string.admin_chat_report_removed else R.string.admin_chat_report_dismissed
                    )
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update report")
                }
        }
    }

    fun setUserChatBanned(targetUserId: String, displayName: String, reason: String, banned: Boolean) {
        viewModelScope.launch {
            repository.setUserChatBanned(targetUserId, displayName, reason, banned)
                .onSuccess {
                    _feedback.value = AdminFeedback(
                        messageRes = if (banned) R.string.admin_chat_user_muted else R.string.admin_chat_user_unmuted
                    )
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(rawError = err.localizedMessage ?: "Failed to update mute status")
                }
        }
    }

    private fun <T> Flow<T>.toUiState(
        fallbackError: String,
        started: SharingStarted = SharingStarted.WhileSubscribed(5_000)
    ): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = started,
                initialValue = UiState.Loading
            )
}
