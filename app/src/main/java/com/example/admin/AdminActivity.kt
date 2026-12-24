package com.example.admin

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.configureAppCheck
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.local.AppRole
import com.example.data.local.LOCAL_CITIZEN_USER_ID
import com.example.data.local.LocalCivicOpsStore
import com.example.data.local.LocalSuperAppStore
import com.example.model.AppPublicSettings
import com.example.model.ChatBan
import com.example.model.ChatMessage
import com.example.model.ChatReport
import com.example.model.ChatReportStatus
import com.example.model.ChatThread
import com.example.model.CivicStanding
import com.example.model.CommunityPost
import com.example.model.DispatchReport
import com.example.model.DustbinStatus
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
import com.example.model.WasteLog
import com.example.ui.LongPressHelpHost
import com.example.ui.SigningOutScreen
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.i18n.LanguagePickerSheet
import com.example.ui.i18n.LanguageStore
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.buildLocalizedResources
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class AdminActivity : ComponentActivity() {
    private var launchHighlightReportId by mutableStateOf<String?>(null)
    private var launchChatThreadId by mutableStateOf<String?>(null)
    private var launchOpenChats by mutableStateOf(false)
    private var launchCallRoomId by mutableStateOf<String?>(null)
    private var launchCallAction by mutableStateOf<String?>(null)

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        consumeIntent(intent)
        setContent {
            NammaKuppaiAdminTheme {
                SupervisorRootNavigation(
                    launchHighlightReportId = launchHighlightReportId,
                    launchOpenChats = launchOpenChats,
                    launchChatThreadId = launchChatThreadId,
                    launchCallRoomId = launchCallRoomId,
                    launchCallAction = launchCallAction,
                    onConsumeLaunchTarget = {
                        launchHighlightReportId = null
                        launchOpenChats = false
                        launchChatThreadId = null
                        launchCallRoomId = null
                        launchCallAction = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_OPEN_REPORTS, false)) {
            launchHighlightReportId = intent.getStringExtra(EXTRA_HIGHLIGHT_REPORT_ID)
            intent.removeExtra(EXTRA_OPEN_REPORTS)
            intent.removeExtra(EXTRA_HIGHLIGHT_REPORT_ID)
        }
        if (intent.getBooleanExtra(com.example.notifications.ComplaintNotificationHelper.EXTRA_OPEN_ADMIN_CHATS, false)) {
            launchOpenChats = true
            launchChatThreadId = intent.getStringExtra(com.example.notifications.ComplaintNotificationHelper.EXTRA_CHAT_THREAD_ID)
            intent.removeExtra(com.example.notifications.ComplaintNotificationHelper.EXTRA_OPEN_ADMIN_CHATS)
            intent.removeExtra(com.example.notifications.ComplaintNotificationHelper.EXTRA_CHAT_THREAD_ID)
        }
        val callRoomId = intent.getStringExtra(com.example.notifications.CallNotificationHelper.EXTRA_CALL_ROOM_ID)
        if (!callRoomId.isNullOrBlank()) {
            applyCallWakeFlags()
            launchCallRoomId = callRoomId
            launchCallAction = intent.getStringExtra(com.example.notifications.CallNotificationHelper.EXTRA_CALL_ACTION)
            intent.removeExtra(com.example.notifications.CallNotificationHelper.EXTRA_CALL_ROOM_ID)
            intent.removeExtra(com.example.notifications.CallNotificationHelper.EXTRA_CALL_ACTION)
        }
    }

    private fun applyCallWakeFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}

@Composable
private fun SupervisorRootNavigation(
    launchHighlightReportId: String?,
    launchOpenChats: Boolean = false,
    launchChatThreadId: String? = null,
    launchCallRoomId: String? = null,
    launchCallAction: String? = null,
    onConsumeLaunchTarget: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentLanguage by remember { mutableStateOf(LanguageStore.load(context)) }
    val localizedResources = remember(currentLanguage) {
        buildLocalizedResources(context, currentLanguage)
    }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }
    var showBrandSplash by rememberSaveable { mutableStateOf(true) }
    var isSigningOut by rememberSaveable { mutableStateOf(false) }

    val triggerSignOut: () -> Unit = {
        if (!isSigningOut) {
            isSigningOut = true
            com.example.notifications.AlertMonitorService.stop(context)
            scope.launch {
                delay(700)
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = { isSigningOut = false }
                )
            }
        }
    }

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(
        LocalAppResources provides localizedResources,
        LocalAppLanguage provides currentLanguage
    ) {
        LongPressHelpHost {
            Crossfade(
                targetState = showBrandSplash,
                animationSpec = tween(durationMillis = 360),
                label = "admin_brand_splash_crossfade"
            ) { showingSplash ->
                if (showingSplash) {
                    AdminBrandIntroScreen(
                        onFinished = { showBrandSplash = false }
                    )
                } else if (isSigningOut) {
                    SigningOutScreen(isAdmin = true)
                } else {
                    val signedInUser = currentUser
                    val navigateToRoleSwitcher: () -> Unit = {
                        LocalSuperAppStore.setRole(context, null)
                        context.startActivity(
                            Intent(context, com.example.MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        )
                    }
                    when {
                        signedInUser == null -> {
                            SupervisorDashboardScaffold(
                                user = null,
                                languageBadge = currentLanguage.badge,
                                launchHighlightReportId = launchHighlightReportId,
                                launchOpenChats = launchOpenChats,
                                launchChatThreadId = launchChatThreadId,
                                launchCallRoomId = launchCallRoomId,
                                launchCallAction = launchCallAction,
                                onConsumeLaunchTarget = onConsumeLaunchTarget,
                                onOpenLanguagePicker = { showLanguagePicker = true },
                                onReplayBranding = { showBrandSplash = true },
                                onSwitchRole = navigateToRoleSwitcher,
                                onSignOut = triggerSignOut
                            )
                        }
                        !isHeadAdminUser(signedInUser) -> {
                            SupervisorAccessDeniedScreen(
                                email = signedInUser.email.orEmpty(),
                                onSwitchCitizen = {
                                    LocalSuperAppStore.setRole(context, AppRole.CITIZEN)
                                    context.startActivity(
                                        Intent(context, com.example.MainActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    )
                                },
                                onSwitchRole = navigateToRoleSwitcher,
                                onSignInAnotherAccount = {
                                    scope.launch {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = {
                                                onGoogleSignInClicked(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = {},
                                                    onAuthError = {},
                                                    scope = scope
                                                )
                                            }
                                        )
                                    }
                                },
                                onContinueLocalMode = triggerSignOut,
                                onSignOut = triggerSignOut
                            )
                        }
                        else -> {
                            key(signedInUser.uid) {
                                SupervisorDashboardScaffold(
                                    user = signedInUser,
                                    languageBadge = currentLanguage.badge,
                                    launchHighlightReportId = launchHighlightReportId,
                                    launchOpenChats = launchOpenChats,
                                    launchChatThreadId = launchChatThreadId,
                                    launchCallRoomId = launchCallRoomId,
                                    launchCallAction = launchCallAction,
                                    onConsumeLaunchTarget = onConsumeLaunchTarget,
                                    onOpenLanguagePicker = { showLanguagePicker = true },
                                    onReplayBranding = { showBrandSplash = true },
                                    onSwitchRole = navigateToRoleSwitcher,
                                    onSignOut = triggerSignOut
                                )
                            }
                        }
                    }
                }
            }

            if (showLanguagePicker) {
                LanguagePickerSheet(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = { newLang ->
                        currentLanguage = newLang
                        LanguageStore.save(context, newLang)
                    },
                    onDismiss = { showLanguagePicker = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SupervisorDashboardScaffold(
    user: FirebaseUser?,
    languageBadge: String,
    launchHighlightReportId: String?,
    launchOpenChats: Boolean = false,
    launchChatThreadId: String? = null,
    launchCallRoomId: String? = null,
    launchCallAction: String? = null,
    onConsumeLaunchTarget: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onReplayBranding: () -> Unit,
    onSwitchRole: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        LocalCivicOpsStore.ensureLoaded(context)
        LocalSuperAppStore.ensureLoaded(context)
    }
    val localOps by LocalCivicOpsStore.state.collectAsStateWithLifecycle()
    val localSuperApp by LocalSuperAppStore.state.collectAsStateWithLifecycle()

    val opsViewModel: AdminOpsViewModel? = if (user != null) {
        viewModel(
            key = "SupervisorOpsVM_${user.uid}",
            factory = viewModelFactory {
                initializer {
                    AdminOpsViewModel(
                        user = user,
                        repository = AdminRepository(context.applicationContext),
                        appContext = context.applicationContext
                    )
                }
            }
        )
    } else null

    val emptyDispatchFlow = remember { MutableStateFlow<UiState<List<DispatchReport>>>(UiState.Success(emptyList())) }
    val emptySortFlow = remember { MutableStateFlow(SupervisorSortMode.DATE) }
    val emptyHighFlow = remember { MutableStateFlow<List<DispatchReport>>(emptyList()) }
    val emptyBroadcastFlow = remember { MutableStateFlow<UiState<List<WardBroadcast>>>(UiState.Success(emptyList())) }
    val emptyPostFlow = remember { MutableStateFlow<UiState<List<CommunityPost>>>(UiState.Success(emptyList())) }
    val emptyDustbinFlow = remember { MutableStateFlow<UiState<List<PublicDustbin>>>(UiState.Success(emptyList())) }
    val zeroFlow = remember { MutableStateFlow(0) }
    val emptyThreadsFlow = remember { MutableStateFlow<UiState<List<ChatThread>>>(UiState.Success(emptyList())) }
    val emptyChatReportsFlow = remember { MutableStateFlow<UiState<List<ChatReport>>>(UiState.Success(emptyList())) }
    val emptyBansFlow = remember { MutableStateFlow<UiState<List<ChatBan>>>(UiState.Success(emptyList())) }
    val nullStringFlow = remember { MutableStateFlow<String?>(null) }
    val emptyMsgsFlow = remember { MutableStateFlow<UiState<List<ChatMessage>>>(UiState.Success(emptyList())) }
    val emptyRedemptionsFlow = remember { MutableStateFlow<UiState<List<RewardRedemption>>>(UiState.Success(emptyList())) }
    val nullFeedbackFlow = remember { MutableStateFlow<AdminFeedback?>(null) }
    val nullSchedFlow = remember { MutableStateFlow<com.example.model.WardSchedule?>(null) }
    val emptySettingsFlow = remember { MutableStateFlow(AppPublicSettings()) }
    val emptyOfficialsFlow = remember { MutableStateFlow<UiState<List<OfficialContact>>>(UiState.Success(emptyList())) }
    val emptyScrapFlow = remember { MutableStateFlow<UiState<List<ScrapVerificationRequest>>>(UiState.Success(emptyList())) }
    val emptyLogsFlow = remember { MutableStateFlow<UiState<List<WasteLog>>>(UiState.Success(emptyList())) }
    val emptyStandingsFlow = remember { MutableStateFlow<UiState<List<CivicStanding>>>(UiState.Success(emptyList())) }
    val emptyZoneMapFlow = remember { MutableStateFlow<Map<String, String>>(emptyMap()) }

    val cloudReportsState by (opsViewModel?.reportsState ?: emptyDispatchFlow).collectAsStateWithLifecycle()
    val cloudSortMode by (opsViewModel?.sortMode ?: emptySortFlow).collectAsStateWithLifecycle()
    val cloudHighPriorityOpenReports by (opsViewModel?.highPriorityOpenReports ?: emptyHighFlow).collectAsStateWithLifecycle()
    val cloudBroadcastsState by (opsViewModel?.broadcastsState ?: emptyBroadcastFlow).collectAsStateWithLifecycle()
    val cloudCommunityPostsState by (opsViewModel?.communityPostsState ?: emptyPostFlow).collectAsStateWithLifecycle()
    val cloudDustbinsState by (opsViewModel?.dustbinsState ?: emptyDustbinFlow).collectAsStateWithLifecycle()
    val cloudOverflowingDustbinsCount by (opsViewModel?.overflowingDustbinsCount ?: zeroFlow).collectAsStateWithLifecycle()
    val cloudChatThreadsState by (opsViewModel?.chatThreadsState ?: emptyThreadsFlow).collectAsStateWithLifecycle()
    val cloudChatReportsState by (opsViewModel?.chatReportsState ?: emptyChatReportsFlow).collectAsStateWithLifecycle()
    val cloudChatBansState by (opsViewModel?.chatBansState ?: emptyBansFlow).collectAsStateWithLifecycle()
    val cloudChatAttentionCount by (opsViewModel?.chatAttentionCount ?: zeroFlow).collectAsStateWithLifecycle()
    val cloudSelectedChatThreadId by (opsViewModel?.selectedChatThreadId ?: nullStringFlow).collectAsStateWithLifecycle()
    val cloudSelectedChatMessagesState by (opsViewModel?.selectedChatMessagesState ?: emptyMsgsFlow).collectAsStateWithLifecycle()
    val cloudRedemptionsState by (opsViewModel?.redemptionsState ?: emptyRedemptionsFlow).collectAsStateWithLifecycle()
    val cloudPendingRedemptionsCount by (opsViewModel?.pendingRedemptionsCount ?: zeroFlow).collectAsStateWithLifecycle()
    val feedback by (opsViewModel?.feedback ?: nullFeedbackFlow).collectAsStateWithLifecycle()
    val cloudWardSchedule by (opsViewModel?.wardScheduleState ?: nullSchedFlow).collectAsStateWithLifecycle()
    val cloudAppPublicSettings by (opsViewModel?.appPublicSettingsState ?: emptySettingsFlow).collectAsStateWithLifecycle()
    val cloudCommunityOfficialsState by (opsViewModel?.communityOfficialsState ?: emptyOfficialsFlow).collectAsStateWithLifecycle()
    val cloudScrapVerificationsState by (opsViewModel?.scrapVerificationsState ?: emptyScrapFlow).collectAsStateWithLifecycle()
    val cloudPendingScrapVerifCount by (opsViewModel?.pendingScrapVerifCount ?: zeroFlow).collectAsStateWithLifecycle()
    val cloudWasteLogsState by (opsViewModel?.wasteLogsState ?: emptyLogsFlow).collectAsStateWithLifecycle()
    val cloudStandingsState by (opsViewModel?.standingsState ?: emptyStandingsFlow).collectAsStateWithLifecycle()
    val cloudUserZones by (opsViewModel?.userZonesState ?: emptyZoneMapFlow).collectAsStateWithLifecycle()

    var localSortMode by rememberSaveable { mutableStateOf(SupervisorSortMode.DATE) }
    var localSelectedChatThreadId by rememberSaveable { mutableStateOf<String?>(null) }

    val defaultZone = NeighborhoodZone.CHENNAI_CENTRAL
    val reportsState: UiState<List<DispatchReport>> =
        if (opsViewModel != null) cloudReportsState else UiState.Success(localOps.dispatchReports)
    val sortMode = if (opsViewModel != null) cloudSortMode else localSortMode
    val highPriorityOpenReports = if (opsViewModel != null) {
        cloudHighPriorityOpenReports
    } else {
        localOps.dispatchReports.filter {
            ReportSeverity.fromRaw(it.severity) == ReportSeverity.HIGH &&
                ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED
        }
    }
    val broadcastsState: UiState<List<WardBroadcast>> =
        if (opsViewModel != null) cloudBroadcastsState else UiState.Success(localOps.wardBroadcasts)
    val communityPostsState: UiState<List<CommunityPost>> =
        if (opsViewModel != null) cloudCommunityPostsState else UiState.Success(localOps.communityPosts)
    val dustbinsState: UiState<List<PublicDustbin>> =
        if (opsViewModel != null) cloudDustbinsState else UiState.Success(localOps.publicDustbins)
    val overflowingDustbinsCount = if (opsViewModel != null) {
        cloudOverflowingDustbinsCount
    } else {
        localOps.publicDustbins.count { DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING }
    }
    val chatThreadsState: UiState<List<ChatThread>> =
        if (opsViewModel != null) cloudChatThreadsState else UiState.Success(localOps.chatThreads)
    val chatReportsState: UiState<List<ChatReport>> =
        if (opsViewModel != null) cloudChatReportsState else UiState.Success(localOps.chatReports)
    val chatBansState: UiState<List<ChatBan>> =
        if (opsViewModel != null) cloudChatBansState else UiState.Success(localOps.chatBans)
    val chatAttentionCount = if (opsViewModel != null) {
        cloudChatAttentionCount
    } else {
        localOps.chatThreads.sumOf { if (it.unreadByAdmin > 0L) 1 else 0 } +
            localOps.chatReports.count { ChatReportStatus.fromRaw(it.status) == ChatReportStatus.OPEN }
    }
    val selectedChatThreadId = if (opsViewModel != null) cloudSelectedChatThreadId else localSelectedChatThreadId
    val selectedChatMessagesState: UiState<List<ChatMessage>> = if (opsViewModel != null) {
        cloudSelectedChatMessagesState
    } else {
        UiState.Success(localSelectedChatThreadId?.let { localOps.chatMessages[it] }.orEmpty())
    }
    val redemptionsState: UiState<List<RewardRedemption>> =
        if (opsViewModel != null) cloudRedemptionsState else UiState.Success(localOps.redemptions)
    val pendingRedemptionsCount = if (opsViewModel != null) {
        cloudPendingRedemptionsCount
    } else {
        localOps.redemptions.count { RewardRedemptionStatus.fromRaw(it.status) == RewardRedemptionStatus.PENDING }
    }
    val wardSchedule = if (opsViewModel != null) cloudWardSchedule else localOps.wardSchedules[defaultZone.id]
    val appPublicSettings = if (opsViewModel != null) cloudAppPublicSettings else localOps.appPublicSettings
    val communityOfficialsState: UiState<List<OfficialContact>> =
        if (opsViewModel != null) cloudCommunityOfficialsState else UiState.Success(localOps.officialContacts)
    val scrapVerificationsState: UiState<List<ScrapVerificationRequest>> =
        if (opsViewModel != null) cloudScrapVerificationsState else UiState.Success(localOps.scrapVerifications)
    val pendingScrapVerifCount = if (opsViewModel != null) {
        cloudPendingScrapVerifCount
    } else {
        localOps.scrapVerifications.count { ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.PENDING }
    }
    val wasteLogsState: UiState<List<WasteLog>> =
        if (opsViewModel != null) cloudWasteLogsState else UiState.Success(localOps.wasteLogs)
    val standingsState: UiState<List<CivicStanding>> =
        if (opsViewModel != null) cloudStandingsState else UiState.Success(localOps.leaderboard)
    val userZones = if (opsViewModel != null) {
        cloudUserZones
    } else {
        mapOf(LOCAL_CITIZEN_USER_ID to localOps.profile.neighborhoodZone)
    }

    var activeTab by rememberSaveable { mutableStateOf(AdminTab.OVERVIEW) }

    val activeFcmBanner by AdminHighPriorityAlertCoordinator.activeBanner.collectAsStateWithLifecycle()
    val fcmToken by AdminHighPriorityAlertCoordinator.fcmToken.collectAsStateWithLifecycle()
    val topicSubscribed by AdminHighPriorityAlertCoordinator.topicSubscribed.collectAsStateWithLifecycle()

    val appRes = LocalAppResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val showSnackRes: (Int) -> Unit = { resId ->
        scope.launch { snackbarHostState.showSnackbar(appRes.getString(resId)) }
    }
    val showSnackRaw: (String) -> Unit = { msg ->
        if (msg.isNotBlank()) scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(feedback, appRes) {
        feedback?.let {
            val msg = it.messageRes?.let { res -> appRes.getString(res) } ?: it.rawError.orEmpty()
            if (msg.isNotBlank()) snackbarHostState.showSnackbar(msg)
            opsViewModel?.clearFeedback()
        }
    }

    var highlightedReportId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(launchHighlightReportId, launchOpenChats, launchChatThreadId) {
        if (!launchHighlightReportId.isNullOrBlank()) {
            activeTab = AdminTab.REPORTS
            highlightedReportId = launchHighlightReportId
            onConsumeLaunchTarget()
        } else if (launchOpenChats) {
            activeTab = AdminTab.CHATS
            if (!launchChatThreadId.isNullOrBlank()) {
                if (opsViewModel != null) {
                    opsViewModel.selectChatThread(launchChatThreadId)
                } else {
                    localSelectedChatThreadId = launchChatThreadId
                    LocalCivicOpsStore.markAdminThreadRead(context, launchChatThreadId)
                }
            }
            onConsumeLaunchTarget()
        }
    }

    var showAlertSheet by rememberSaveable { mutableStateOf(false) }
    var showCommunityModSheet by rememberSaveable { mutableStateOf(false) }
    var showScheduleSheet by rememberSaveable { mutableStateOf(false) }
    var showAppSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showOfficialsModSheet by rememberSaveable { mutableStateOf(false) }
    var showScrapVerifSheet by rememberSaveable { mutableStateOf(false) }
    var showFcmSheet by rememberSaveable { mutableStateOf(false) }

    val upgradesRepo = remember(context) { com.example.data.CivicUpgradesRepository(context.applicationContext) }
    val callSignalingRepo = remember(context) { com.example.data.CallSignalingRepository(context.applicationContext) }
    val callManager = remember(context, callSignalingRepo) {
        com.example.calls.WebRtcCallManager(context.applicationContext, callSignalingRepo)
    }
    DisposableEffect(callManager) {
        onDispose { callManager.release() }
    }
    val callUiState by callManager.state.collectAsStateWithLifecycle()
    val collectorRepo = remember(context) { com.example.data.CollectorAttendanceRepository(context.applicationContext) }
    var incomingCallRoom by remember { mutableStateOf<com.example.model.CallRoom?>(null) }
    var pendingAcceptRoom by remember { mutableStateOf<com.example.model.CallRoom?>(null) }
    var pendingOutgoingCall by remember { mutableStateOf<Triple<String, String, com.example.model.CallType>?>(null) }
    var cloudCollectors by remember { mutableStateOf<List<com.example.model.GarbageCollector>>(emptyList()) }
    var selectedAttendanceDate by rememberSaveable {
        mutableStateOf(com.example.data.CollectorAttendanceRepository.todayDateKey())
    }
    var cloudAttendanceRecords by remember { mutableStateOf<List<com.example.model.CollectorAttendanceRecord>>(emptyList()) }
    val requestCallPermissions = com.example.ui.rememberCallPermissionLauncher(
        onReady = { type ->
            val pending = pendingOutgoingCall
            val acceptRoom = pendingAcceptRoom ?: incomingCallRoom
            if (pending != null) {
                pendingOutgoingCall = null
                pendingAcceptRoom = null
                callManager.startOutgoingCall(
                    callerName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Sanitary Supervisor",
                    calleeId = pending.first,
                    calleeName = pending.second,
                    callType = type,
                    callerApp = "ADMIN"
                )
            } else if (acceptRoom != null) {
                pendingAcceptRoom = null
                incomingCallRoom = null
                callManager.acceptIncomingCall(acceptRoom)
            }
        },
        onDenied = {
            pendingOutgoingCall = null
            pendingAcceptRoom = null
            scope.launch {
                snackbarHostState.showSnackbar(appRes.getString(R.string.call_permission_denied))
            }
        }
    )

    // System notification + ringtone when an incoming call arrives
    var previousIncomingRoomId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(incomingCallRoom?.id, callUiState.phase) {
        val ring = incomingCallRoom
        if (ring != null && callUiState.phase == com.example.calls.CallPhase.IDLE) {
            previousIncomingRoomId = ring.id
            com.example.notifications.CallNotificationHelper.showIncomingCallNotification(
                context = context,
                room = ring,
                forAdmin = true
            )
        } else if (callUiState.phase != com.example.calls.CallPhase.IDLE) {
            previousIncomingRoomId = null
            com.example.notifications.CallNotificationHelper.cancelIncomingCallNotification(context)
        } else {
            val prev = previousIncomingRoomId
            previousIncomingRoomId = null
            if (prev != null && com.example.notifications.CallNotificationHelper.isNotifyingRoom(prev)) {
                com.example.notifications.CallNotificationHelper.cancelIncomingCallNotification(context)
            }
        }
    }

    // Handle Answer / Decline tapped from the incoming call notification
    LaunchedEffect(launchCallRoomId, launchCallAction, user?.uid) {
        val roomId = launchCallRoomId ?: return@LaunchedEffect
        val action = launchCallAction
        onConsumeLaunchTarget()
        if (user == null) return@LaunchedEffect
        when (action) {
            com.example.notifications.CallNotificationHelper.ACTION_DECLINE -> {
                callManager.rejectIncomingCall(roomId)
                incomingCallRoom = null
            }
            com.example.notifications.CallNotificationHelper.ACTION_ACCEPT -> {
                val room = callSignalingRepo.getCallRoom(roomId)
                if (room != null) {
                    com.example.notifications.CallNotificationHelper.cancelIncomingCallNotification(context)
                    pendingOutgoingCall = null
                    pendingAcceptRoom = room
                    requestCallPermissions(com.example.model.CallType.fromRaw(room.callType))
                }
            }
            else -> {
                val room = callSignalingRepo.getCallRoom(roomId)
                if (room != null) incomingCallRoom = room
            }
        }
    }

    var cloudDustbinRequests by remember { mutableStateOf<List<com.example.model.DustbinRequest>>(emptyList()) }
    var cloudNationalDirectives by remember { mutableStateOf<List<com.example.model.NationalDirective>>(emptyList()) }
    val greenCreditRepo = remember(context) { com.example.data.GreenCreditAndBusinessRepository(context.applicationContext) }
    var cloudBigBusinesses by remember { mutableStateOf<List<com.example.model.BigBusiness>>(emptyList()) }
    var cloudGcListings by remember { mutableStateOf<List<com.example.model.GreenCreditListing>>(emptyList()) }
    var cloudGcAllTrades by remember { mutableStateOf<List<com.example.model.GreenCreditTrade>>(emptyList()) }

    LaunchedEffect(user?.uid) {
        if (user == null) return@LaunchedEffect
        launch { upgradesRepo.observeDustbinRequests(forUserId = null).collect { cloudDustbinRequests = it } }
        launch { upgradesRepo.observeNationalDirectives().collect { cloudNationalDirectives = it } }
        launch { callSignalingRepo.observeIncomingCalls(user.uid, isAdmin = true).collect { incomingCallRoom = it } }
        launch { collectorRepo.observeCollectors().collect { cloudCollectors = it } }
        launch { greenCreditRepo.observeBigBusinesses().collect { cloudBigBusinesses = it } }
        launch { greenCreditRepo.observeCreditListings().collect { cloudGcListings = it } }
        launch { greenCreditRepo.observeAllTrades().collect { cloudGcAllTrades = it } }
    }
    LaunchedEffect(user?.uid, selectedAttendanceDate) {
        if (user == null) return@LaunchedEffect
        collectorRepo.observeAttendanceForDate(selectedAttendanceDate).collect { cloudAttendanceRecords = it }
    }

    val allCollectors = if (user != null) cloudCollectors else localOps.collectors
    val attendanceRecords = if (user != null) {
        cloudAttendanceRecords
    } else {
        localOps.attendanceByDate[selectedAttendanceDate].orEmpty()
    }
    val dustbinRequests = if (user != null) cloudDustbinRequests else localOps.dustbinRequests
    val nationalDirectives = if (user != null) cloudNationalDirectives else localOps.nationalDirectives
    val bigBusinesses = if (user != null) cloudBigBusinesses else localOps.bigBusinesses
    val gcListings = if (user != null) cloudGcListings else localOps.gcListings
    val gcAllTrades = if (user != null) cloudGcAllTrades else localOps.gcTrades

    val allReportsList = (reportsState as? UiState.Success)?.data.orEmpty()
    val allDustbinsList = (dustbinsState as? UiState.Success)?.data.orEmpty()
    val allStandingsList = (standingsState as? UiState.Success)?.data.orEmpty()
    val predictedHotspots = remember(allReportsList) {
        com.example.ai.SwachhAiEngine.predictHotspots(allReportsList)
    }

    // Dismissible in-app top chat notification banner for Admin
    val bannerScopeKey = user?.uid ?: "local_supervisor"
    var lastSeenAdminUnread by rememberSaveable(bannerScopeKey) { mutableIntStateOf(0) }
    var showAdminChatBanner by remember { mutableStateOf(false) }
    LaunchedEffect(chatAttentionCount, activeTab) {
        if (activeTab == AdminTab.CHATS) {
            showAdminChatBanner = false
            lastSeenAdminUnread = chatAttentionCount
        } else if (chatAttentionCount > lastSeenAdminUnread && chatAttentionCount > 0) {
            showAdminChatBanner = true
            lastSeenAdminUnread = chatAttentionCount
        } else {
            lastSeenAdminUnread = chatAttentionCount
        }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(AdminHighPriorityAlertCoordinator.hasNotificationPermission(context))
    }
    var askedNotificationPermission by rememberSaveable(bannerScopeKey) { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || AdminHighPriorityAlertCoordinator.hasNotificationPermission(context)
        if (hasNotificationPermission && user != null) {
            com.example.notifications.AlertMonitorService.start(context)
        }
    }

    LaunchedEffect(defaultZone, user?.uid) {
        com.example.notifications.CallNotificationHelper.ensureChannel(context)
        if (user == null) return@LaunchedEffect
        AdminHighPriorityAlertCoordinator.syncFcmSubscriptions(context, defaultZone)
        if (hasNotificationPermission) {
            com.example.notifications.AlertMonitorService.start(context)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationPermission) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(reportsState, highPriorityOpenReports, opsViewModel) {
        opsViewModel?.checkAndDispatchHighPriorityAlert(context, highPriorityOpenReports)
    }

    val activeWorkersCount = remember(localSuperApp.workers) {
        localSuperApp.workers.count { it.onDuty }
    }
    val staffCandidates = remember(allCollectors, localSuperApp.workers) {
        (allCollectors.map { it.name.trim() } + localSuperApp.workers.map { it.name.trim() })
            .filter { it.isNotBlank() }
            .distinct()
    }
    val effectiveAdminUid = user?.uid ?: "local_supervisor"
    val effectiveAdminName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Sanitary Supervisor"

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTab != AdminTab.CHATS) {
                SmallFloatingActionButton(
                    onClick = { showAlertSheet = true },
                    containerColor = AdminNavyPrimary,
                    contentColor = Color.White,
                    modifier = Modifier
                        .longPressHelp(lStr(R.string.toast_action_admin_send_alert))
                        .testTag("admin_fab_send_alert")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = lStr(R.string.admin_action_alert_ward),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        topBar = {
            var showOverflowMenu by remember { mutableStateOf(false) }
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onReplayBranding,
                        modifier = Modifier.testTag("admin_top_replay_brand_button")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_admin_splash_logo_1797569116765),
                            contentDescription = lStr(R.string.action_replay_branding),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.dp, AdminEmeraldOps, CircleShape)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = lStr(R.string.supervisor_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("admin_topbar_title")
                        )
                        Text(
                            text = if (user != null) {
                                lStr(R.string.supervisor_subtitle, opsViewModel?.userEmail ?: user.email.orEmpty())
                            } else {
                                lStr(R.string.admin_local_mode_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (user == null) {
                        FilledTonalButton(
                            onClick = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {},
                                    onAuthError = { msg -> showSnackRaw(msg) },
                                    scope = scope
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_topbar_signin_button")
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.call_signin_action),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = { showCommunityModSheet = true },
                        modifier = Modifier.testTag("supervisor_moderate_community_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = lStr(R.string.supervisor_moderate_btn),
                            tint = AdminNavyPrimary
                        )
                    }
                    IconButton(
                        onClick = { showFcmSheet = true },
                        modifier = Modifier
                            .longPressHelp(lStr(R.string.toast_action_admin_fcm_sheet))
                            .testTag("admin_fcm_alerts_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (highPriorityOpenReports.isNotEmpty()) {
                                    Badge(containerColor = AdminCrimsonUrgent, contentColor = Color.White) {
                                        Text("${highPriorityOpenReports.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = lStr(R.string.fcm_top_bell_cd),
                                tint = if (highPriorityOpenReports.isNotEmpty() || activeFcmBanner != null) {
                                    AdminCrimsonUrgent
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("admin_more_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = lStr(R.string.menu_more_options)
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (pendingScrapVerifCount > 0) {
                                            lStr(R.string.admin_scrap_menu_item_count, pendingScrapVerifCount)
                                        } else {
                                            lStr(R.string.admin_scrap_menu_item)
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = AdminEmeraldOps
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showScrapVerifSheet = true
                                },
                                modifier = Modifier.testTag("admin_verify_scrap_button")
                            )
                            DropdownMenuItem(
                                text = { Text(lStr(R.string.admin_schedule_menu_item)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = AdminEmeraldOps
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showScheduleSheet = true
                                },
                                modifier = Modifier.testTag("admin_edit_schedule_button")
                            )
                            DropdownMenuItem(
                                text = { Text(lStr(R.string.admin_officials_menu_item)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = AdminNavyPrimary)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showOfficialsModSheet = true
                                },
                                modifier = Modifier.testTag("admin_officials_button")
                            )
                            DropdownMenuItem(
                                text = { Text(lStr(R.string.admin_settings_menu_item)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = AdminNavyPrimary)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showAppSettingsSheet = true
                                },
                                modifier = Modifier.testTag("admin_app_settings_button")
                            )
                            DropdownMenuItem(
                                text = { Text("${lStr(R.string.choose_language)} ($languageBadge)") },
                                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenLanguagePicker()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(lStr(R.string.action_switch_citizen_app)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Recycling,
                                        contentDescription = null,
                                        tint = AdminEmeraldOps
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    LocalSuperAppStore.setRole(context, AppRole.CITIZEN)
                                    context.startActivity(
                                        Intent(context, com.example.MainActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    )
                                },
                                modifier = Modifier.testTag("admin_switch_to_citizen_button")
                            )
                            DropdownMenuItem(
                                text = { Text(lStr(R.string.action_switch_role)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        tint = AdminNavyPrimary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onSwitchRole()
                                },
                                modifier = Modifier.testTag("admin_switch_role_button")
                            )
                            HorizontalDivider()
                            if (user == null) {
                                DropdownMenuItem(
                                    text = { Text(lStr(R.string.admin_sign_in_cloud_sync)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = AdminNavyPrimary)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = { },
                                            onAuthError = { msg -> showSnackRaw(msg) },
                                            scope = scope
                                        )
                                    },
                                    modifier = Modifier.testTag("admin_sign_in_cloud_button")
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(lStr(R.string.action_sign_out)) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onSignOut()
                                    },
                                    modifier = Modifier.testTag("admin_sign_out_button")
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AdminHighPriorityFcmBanner(
                alert = activeFcmBanner,
                onInspectIssue = { reportId ->
                    activeTab = AdminTab.REPORTS
                    highlightedReportId = reportId.takeIf { it.isNotBlank() }
                    if (opsViewModel != null) {
                        opsViewModel.dismissActiveHighPriorityBanner()
                    } else {
                        AdminHighPriorityAlertCoordinator.dismissBanner()
                    }
                },
                onDismiss = {
                    if (opsViewModel != null) {
                        opsViewModel.dismissActiveHighPriorityBanner()
                    } else {
                        AdminHighPriorityAlertCoordinator.dismissBanner()
                    }
                }
            )

            if (showAdminChatBanner) {
                androidx.compose.material3.Surface(
                    onClick = {
                        showAdminChatBanner = false
                        activeTab = AdminTab.CHATS
                    },
                    color = AdminNavyPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AdminNavyPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_in_app_chat_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = AdminNavyPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = lStr(R.string.admin_new_chat_banner, chatAttentionCount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = lStr(R.string.action_cancel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { showAdminChatBanner = false }
                                .padding(6.dp)
                        )
                    }
                }
            }

            incomingCallRoom?.takeIf { callUiState.phase == com.example.calls.CallPhase.IDLE }?.let { ringRoom ->
                com.example.ui.IncomingCallBanner(
                    room = ringRoom,
                    onAccept = {
                        pendingOutgoingCall = null
                        pendingAcceptRoom = ringRoom
                        com.example.notifications.CallNotificationHelper.cancelIncomingCallNotification(context)
                        requestCallPermissions(com.example.model.CallType.fromRaw(ringRoom.callType))
                    },
                    onDecline = {
                        callManager.rejectIncomingCall(ringRoom.id)
                        incomingCallRoom = null
                    }
                )
            }

            val selectedTabIndex = AdminTab.entries.indexOf(activeTab).coerceAtLeast(0)
            androidx.compose.material3.PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                edgePadding = 8.dp,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = AdminNavyPrimary
            ) {
                val activeColCount = allCollectors.count { it.active }
                AdminTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    val badgeCount = when (tab) {
                        AdminTab.DUSTBINS -> overflowingDustbinsCount
                        AdminTab.CHATS -> chatAttentionCount
                        AdminTab.REWARDS -> pendingRedemptionsCount
                        AdminTab.COLLECTORS -> activeColCount
                        AdminTab.BUSINESSES -> bigBusinesses.size
                        AdminTab.WORKERS -> activeWorkersCount
                        else -> 0
                    }
                    val badgeColor = when (tab) {
                        AdminTab.COLLECTORS, AdminTab.WORKERS -> AdminEmeraldOps
                        AdminTab.BUSINESSES -> AdminNavyPrimary
                        else -> AdminCrimsonUrgent
                    }
                    Tab(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = lStr(tab.labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (badgeCount > 0) {
                                    Badge(
                                        containerColor = badgeColor,
                                        contentColor = Color.White
                                    ) {
                                        Text("$badgeCount")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }

            when (activeTab) {
                AdminTab.OVERVIEW -> AdminOverviewHubScreen(
                    user = user,
                    onAuthError = { msg -> showSnackRaw(msg) },
                    reports = allReportsList,
                    highPriorityOpenCount = highPriorityOpenReports.size,
                    dustbins = allDustbinsList,
                    collectors = allCollectors,
                    attendanceRecords = attendanceRecords,
                    workers = localSuperApp.workers,
                    workerTasks = localSuperApp.tasks,
                    chatAttentionCount = chatAttentionCount,
                    pendingRedemptionsCount = pendingRedemptionsCount,
                    pendingScrapCount = pendingScrapVerifCount,
                    dustbinRequests = dustbinRequests,
                    bigBusinesses = bigBusinesses,
                    onSelectTab = { activeTab = it },
                    onOpenAlertSheet = { showAlertSheet = true },
                    onOpenFcmSheet = { showFcmSheet = true },
                    onOpenCommunityModSheet = { showCommunityModSheet = true },
                    onOpenScrapSheet = { showScrapVerifSheet = true },
                    onOpenScheduleSheet = { showScheduleSheet = true },
                    onOpenOfficialsSheet = { showOfficialsModSheet = true },
                    onOpenSettingsSheet = { showAppSettingsSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.REPORTS -> AdminReportsScreen(
                    reportsState = reportsState,
                    sortMode = sortMode,
                    onSortModeChange = { mode ->
                        if (opsViewModel != null) opsViewModel.setSortMode(mode) else localSortMode = mode
                    },
                    highlightedReportId = highlightedReportId,
                    onClearHighlight = { highlightedReportId = null },
                    staffCandidates = staffCandidates,
                    onAssignStaff = { report, staffName ->
                        val nextStatus = if (ReportStatus.fromRaw(report.status).normalized() == ReportStatus.REPORTED) {
                            ReportStatus.IN_PROGRESS
                        } else {
                            ReportStatus.fromRaw(report.status).normalized()
                        }
                        if (opsViewModel != null) {
                            opsViewModel.updateReportDispatch(
                                report = report,
                                status = nextStatus,
                                note = report.resolutionNote,
                                assignedStaffName = staffName
                            )
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.updateReportDispatch(
                                    context = context,
                                    report = report,
                                    status = nextStatus,
                                    resolutionNote = report.resolutionNote,
                                    staffName = staffName
                                ).onSuccess {
                                    showSnackRaw(appRes.getString(R.string.admin_assigned_to_fmt, staffName))
                                }.onFailure { err ->
                                    showSnackRaw(err.localizedMessage ?: "Failed to assign report")
                                }
                            }
                        }
                    },
                    onUpdateReport = { report, status, note ->
                        if (opsViewModel != null) {
                            opsViewModel.updateReportDispatch(report, status, note)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.updateReportDispatch(context, report, status, note)
                                    .onSuccess { showSnackRes(R.string.admin_msg_report_updated) }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update report") }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.DUSTBINS -> AdminDustbinsScreen(
                    dustbinsState = dustbinsState,
                    onAddOfficialDustbin = { binType, lat, lng, note, areaLabel, photoData, onDone ->
                        if (opsViewModel != null) {
                            opsViewModel.addOfficialDustbin(
                                binType = binType,
                                latitude = lat,
                                longitude = lng,
                                note = note,
                                areaLabel = areaLabel,
                                photoData = photoData,
                                onSuccess = onDone
                            )
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.addPublicDustbin(
                                    context = context,
                                    binType = binType,
                                    latitude = lat,
                                    longitude = lng,
                                    note = note,
                                    areaLabel = areaLabel,
                                    photoData = photoData,
                                    isOfficial = true
                                ).onSuccess {
                                    showSnackRes(R.string.admin_msg_dustbin_added)
                                    onDone()
                                }.onFailure { err ->
                                    showSnackRaw(err.localizedMessage ?: "Failed to add dustbin")
                                }
                            }
                        }
                    },
                    onMarkResolved = { binId ->
                        if (opsViewModel != null) {
                            opsViewModel.markDustbinResolved(binId)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.markDustbinResolved(context, binId)
                                    .onSuccess { showSnackRes(R.string.admin_msg_dustbin_resolved) }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update dustbin") }
                            }
                        }
                    },
                    onDeleteDustbin = { binId ->
                        if (opsViewModel != null) {
                            opsViewModel.deletePublicDustbin(binId)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.deletePublicDustbin(context, binId)
                                    .onSuccess { showSnackRes(R.string.admin_msg_dustbin_deleted) }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to delete dustbin") }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.CHATS -> AdminChatScreen(
                    adminUserId = effectiveAdminUid,
                    adminDisplayName = effectiveAdminName,
                    adminZoneId = "ALL",
                    threadsState = chatThreadsState,
                    reportsState = chatReportsState,
                    bansState = chatBansState,
                    selectedThreadId = selectedChatThreadId,
                    selectedMessagesState = selectedChatMessagesState,
                    onSelectThread = { threadId ->
                        if (opsViewModel != null) {
                            opsViewModel.selectChatThread(threadId)
                        } else {
                            localSelectedChatThreadId = threadId
                            if (!threadId.isNullOrBlank()) {
                                scope.launch { LocalCivicOpsStore.markAdminThreadRead(context, threadId) }
                            }
                        }
                    },
                    onSendAdminMessage = { threadId, threadType, msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone ->
                        if (opsViewModel != null) {
                            opsViewModel.sendAdminChatMessage(
                                threadId = threadId,
                                threadType = threadType,
                                messageType = msgType,
                                text = text,
                                photoData = photoData,
                                voiceNoteData = voiceData,
                                voiceNoteDurationSec = voiceDur,
                                replyToPreview = replyPreview,
                                onSuccess = onDone
                            )
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.sendAdminChatMessage(
                                    context = context,
                                    threadId = threadId,
                                    threadType = threadType,
                                    senderName = effectiveAdminName,
                                    messageType = msgType,
                                    text = text,
                                    photoData = photoData,
                                    voiceNoteData = voiceData,
                                    voiceNoteDurationSec = voiceDur,
                                    replyToPreview = replyPreview
                                ).onSuccess { onDone() }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to send message") }
                            }
                        }
                    },
                    onToggleThreadLock = { threadId, locked ->
                        if (opsViewModel != null) {
                            opsViewModel.setThreadLocked(threadId, locked)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.setThreadLocked(context, threadId, locked)
                                    .onSuccess {
                                        showSnackRes(
                                            if (locked) R.string.admin_chat_msg_locked else R.string.admin_chat_msg_unlocked
                                        )
                                    }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update thread") }
                            }
                        }
                    },
                    onDeleteMessage = { threadId, msgId ->
                        if (opsViewModel != null) {
                            opsViewModel.deleteAnyChatMessage(threadId, msgId)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.deleteChatMessage(context, threadId, msgId)
                                    .onSuccess { showSnackRes(R.string.chat_msg_deleted) }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to delete message") }
                            }
                        }
                    },
                    onDeleteThread = { threadId ->
                        if (opsViewModel != null) {
                            opsViewModel.deleteChatThread(threadId)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.deleteChatThread(context, threadId)
                                    .onSuccess {
                                        if (localSelectedChatThreadId == threadId) localSelectedChatThreadId = null
                                        showSnackRes(R.string.admin_chat_thread_deleted)
                                    }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to delete thread") }
                            }
                        }
                    },
                    onResolveReport = { report, removeMessage ->
                        if (opsViewModel != null) {
                            opsViewModel.resolveChatReport(report, removeMessage)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.resolveChatReport(context, report, removeMessage)
                                    .onSuccess {
                                        showSnackRes(
                                            if (removeMessage) R.string.admin_chat_report_removed
                                            else R.string.admin_chat_report_dismissed
                                        )
                                    }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update report") }
                            }
                        }
                    },
                    onSetUserBanned = { targetUid, name, reason, banned ->
                        if (opsViewModel != null) {
                            opsViewModel.setUserChatBanned(targetUid, name, reason, banned)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.setUserChatBanned(context, targetUid, name, reason, banned)
                                    .onSuccess {
                                        showSnackRes(
                                            if (banned) R.string.admin_chat_user_muted else R.string.admin_chat_user_unmuted
                                        )
                                    }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update mute status") }
                            }
                        }
                    },
                    onStartCall = { calleeId, calleeName, callType ->
                        if (user == null) {
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = appRes.getString(R.string.call_requires_google_signin),
                                    actionLabel = appRes.getString(R.string.call_signin_action),
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {},
                                        onAuthError = { msg -> showSnackRaw(msg) },
                                        scope = scope
                                    )
                                }
                            }
                        } else {
                            pendingOutgoingCall = Triple(calleeId, calleeName, callType)
                            requestCallPermissions(callType)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.REWARDS -> AdminRewardsScreen(
                    redemptionsState = redemptionsState,
                    onUpdateStatus = { redemptionId, status, note ->
                        if (opsViewModel != null) {
                            opsViewModel.updateRedemptionStatus(redemptionId, status, note)
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.updateRedemptionStatus(context, redemptionId, status, note)
                                    .onSuccess { showSnackRes(R.string.admin_reward_updated) }
                                    .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update reward request") }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.STATE_KPI -> AdminStateDashboardScreen(
                    wasteLogsState = wasteLogsState,
                    reportsState = reportsState,
                    scrapVerificationsState = scrapVerificationsState,
                    dustbinsState = dustbinsState,
                    standingsState = standingsState,
                    userZones = userZones,
                    dustbinRequestsCount = dustbinRequests.size,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.COMMAND -> SwachhCommandCenterScreen(
                    reports = allReportsList,
                    dustbins = allDustbinsList,
                    standings = allStandingsList,
                    dustbinRequests = dustbinRequests,
                    directives = nationalDirectives,
                    hotspots = predictedHotspots,
                    currentZone = defaultZone,
                    onUpdateDustbinRequestStatus = { reqId, status, note ->
                        scope.launch {
                            if (user != null) {
                                upgradesRepo.updateDustbinRequestStatus(reqId, status, note)
                            } else {
                                LocalCivicOpsStore.updateDustbinRequestStatus(context, reqId, status, note)
                            }
                        }
                    },
                    onBroadcastVanLocation = { lat, lon, active, isDemo, ppe, label ->
                        scope.launch {
                            if (user != null) {
                                upgradesRepo.broadcastVanLocation(
                                    driverId = user.uid,
                                    driverName = user.displayName?.ifBlank { "SafaiMitra Driver" } ?: "SafaiMitra Driver",
                                    vehicleLabel = label,
                                    zoneId = defaultZone.id,
                                    latitude = lat,
                                    longitude = lon,
                                    active = active,
                                    isDemoRoute = isDemo,
                                    ppeVerified = ppe
                                )
                            } else {
                                LocalCivicOpsStore.broadcastVanLocation(
                                    context = context,
                                    driverName = "SafaiMitra Driver",
                                    vehicleLabel = label,
                                    zoneId = defaultZone.id,
                                    latitude = lat,
                                    longitude = lon,
                                    active = active,
                                    isDemoRoute = isDemo,
                                    ppeVerified = ppe
                                )
                            }
                        }
                    },
                    onPublishDirective = { tier, type, stateName, title, message ->
                        scope.launch {
                            if (user != null) {
                                upgradesRepo.publishNationalDirective(
                                    authorId = user.uid,
                                    authorName = user.displayName?.ifBlank { tier.shortTitleEn } ?: tier.shortTitleEn,
                                    authorTier = tier,
                                    directiveType = type,
                                    targetState = stateName,
                                    targetZoneId = "ALL",
                                    title = title,
                                    message = message
                                )
                            } else {
                                LocalCivicOpsStore.publishNationalDirective(
                                    context = context,
                                    authorName = tier.shortTitleEn,
                                    authorTier = tier,
                                    directiveType = type,
                                    targetState = stateName,
                                    targetZoneId = "ALL",
                                    title = title,
                                    message = message
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.COLLECTORS -> CollectorsAttendanceScreen(
                    collectors = allCollectors,
                    attendanceRecords = attendanceRecords,
                    selectedDateKey = selectedAttendanceDate,
                    onDateKeyChange = { selectedAttendanceDate = it },
                    onSaveCollector = { existingId, name, code, phone, zone, ward, role, shift, active ->
                        scope.launch {
                            val res = if (user != null) {
                                collectorRepo.saveCollector(existingId, name, code, phone, zone, ward, role, shift, active)
                            } else {
                                LocalCivicOpsStore.saveCollector(context, existingId, name, code, phone, zone, ward, role, shift, active)
                            }
                            if (res.isSuccess) {
                                showSnackRes(R.string.collectors_saved_toast)
                            } else {
                                showSnackRaw(res.exceptionOrNull()?.message ?: "Save failed")
                            }
                        }
                    },
                    onDeleteCollector = { id ->
                        scope.launch {
                            if (user != null) collectorRepo.deleteCollector(id)
                            else LocalCivicOpsStore.deleteCollector(context, id)
                        }
                    },
                    onMarkAttendance = { collector, status, note ->
                        scope.launch {
                            val res = if (user != null) {
                                collectorRepo.markAttendance(
                                    collector = collector,
                                    dateKey = selectedAttendanceDate,
                                    status = status,
                                    note = note,
                                    markedByName = effectiveAdminName
                                )
                            } else {
                                LocalCivicOpsStore.markAttendance(
                                    context = context,
                                    collector = collector,
                                    dateKey = selectedAttendanceDate,
                                    status = status,
                                    note = note,
                                    markedByName = effectiveAdminName
                                )
                            }
                            if (res.isSuccess) {
                                showSnackRes(R.string.attendance_saved_toast)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.BUSINESSES -> BigBusinessesScreen(
                    businesses = bigBusinesses,
                    listings = gcListings,
                    trades = gcAllTrades,
                    onSaveBusiness = { existingId, name, sector, code, contact, phone, email, zone, addr, waste, area, status, target, notes, active ->
                        scope.launch {
                            val res = if (user != null) {
                                greenCreditRepo.saveBigBusiness(
                                    existingId, name, sector, code, contact, phone, email, zone, addr, waste, area, status, target, notes, active
                                )
                            } else {
                                LocalCivicOpsStore.saveBigBusiness(
                                    context, existingId, name, sector, code, contact, phone, email, zone, addr, waste, area, status, target, notes, active
                                )
                            }
                            showSnackRaw(
                                if (res.isSuccess) appRes.getString(R.string.biz_saved_toast)
                                else (res.exceptionOrNull()?.message ?: "Save failed")
                            )
                        }
                    },
                    onDeleteBusiness = { id ->
                        scope.launch {
                            if (user != null) greenCreditRepo.deleteBigBusiness(id)
                            else LocalCivicOpsStore.deleteBigBusiness(context, id)
                        }
                    },
                    onPostCorporateBuyOrder = { biz, amount, price, note ->
                        scope.launch {
                            val res = if (user != null) {
                                greenCreditRepo.createListing(
                                    listingType = com.example.model.CreditListingType.BUY,
                                    creatorName = effectiveAdminName,
                                    isBusiness = true,
                                    businessId = biz.id,
                                    businessName = biz.name,
                                    zone = NeighborhoodZone.fromRaw(biz.zoneId),
                                    creditsAmount = amount,
                                    pricePerCreditInr = price,
                                    note = note
                                )
                            } else {
                                LocalCivicOpsStore.createGreenCreditListing(
                                    context = context,
                                    listingType = com.example.model.CreditListingType.BUY,
                                    creatorId = effectiveAdminUid,
                                    creatorName = effectiveAdminName,
                                    isBusiness = true,
                                    businessId = biz.id,
                                    businessName = biz.name,
                                    zone = NeighborhoodZone.fromRaw(biz.zoneId),
                                    creditsAmount = amount,
                                    pricePerCreditInr = price,
                                    note = note
                                )
                            }
                            showSnackRaw(
                                if (res.isSuccess) appRes.getString(R.string.gc_toast_listing_created)
                                else (res.exceptionOrNull()?.message ?: "Post failed")
                            )
                        }
                    },
                    onBuyListingForBusiness = { offer, biz ->
                        scope.launch {
                            val res = if (user != null) {
                                greenCreditRepo.acceptListing(
                                    listing = offer,
                                    actorName = effectiveAdminName,
                                    asAdminForBusiness = biz
                                )
                            } else {
                                LocalCivicOpsStore.acceptGreenCreditListing(
                                    context = context,
                                    listing = offer,
                                    actorId = effectiveAdminUid,
                                    actorName = effectiveAdminName,
                                    asAdminForBusiness = biz
                                )
                            }
                            showSnackRaw(
                                if (res.isSuccess) appRes.getString(R.string.gc_toast_trade_done)
                                else (res.exceptionOrNull()?.message ?: "Purchase failed")
                            )
                        }
                    },
                    onCancelListing = { listingId ->
                        scope.launch {
                            if (user != null) greenCreditRepo.cancelListing(listingId)
                            else LocalCivicOpsStore.cancelGreenCreditListing(context, listingId)
                        }
                    },
                    onSettleTrade = { trade ->
                        scope.launch {
                            val res = if (user != null) {
                                greenCreditRepo.settlePendingCorporateTrade(trade)
                            } else {
                                LocalCivicOpsStore.settlePendingCorporateTrade(context, trade)
                            }
                            showSnackRaw(
                                if (res.isSuccess) appRes.getString(R.string.biz_settled_toast)
                                else (res.exceptionOrNull()?.message ?: "Settlement failed")
                            )
                        }
                    },
                    onRetireTrade = { tradeId ->
                        scope.launch {
                            if (user != null) greenCreditRepo.retireTrade(tradeId)
                            else LocalCivicOpsStore.retireTrade(context, tradeId)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                AdminTab.WORKERS -> ManageWorkersAdminScreen(
                    onSnackbar = showSnackRaw,
                    collectors = allCollectors,
                    liveReports = allReportsList,
                    onAssignReportToWorker = { report, staffName ->
                        val nextStatus = if (ReportStatus.fromRaw(report.status).normalized() == ReportStatus.REPORTED) {
                            ReportStatus.IN_PROGRESS
                        } else {
                            ReportStatus.fromRaw(report.status).normalized()
                        }
                        if (opsViewModel != null) {
                            opsViewModel.updateReportDispatch(
                                report = report,
                                status = nextStatus,
                                note = report.resolutionNote,
                                assignedStaffName = staffName
                            )
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.updateReportDispatch(
                                    context = context,
                                    report = report,
                                    status = nextStatus,
                                    resolutionNote = report.resolutionNote,
                                    staffName = staffName
                                ).onSuccess {
                                    showSnackRaw(appRes.getString(R.string.admin_assigned_to_fmt, staffName))
                                }.onFailure { err ->
                                    showSnackRaw(err.localizedMessage ?: "Failed to assign report")
                                }
                            }
                        }
                    },
                    onMarkReportCleared = { report, staffName ->
                        val note = report.resolutionNote.ifBlank { "Cleared by supervisor on behalf of $staffName" }
                        if (opsViewModel != null) {
                            opsViewModel.updateReportDispatch(
                                report = report,
                                status = ReportStatus.CLEANED,
                                note = note,
                                assignedStaffName = staffName
                            )
                        } else {
                            scope.launch {
                                LocalCivicOpsStore.updateReportDispatch(
                                    context = context,
                                    report = report,
                                    status = ReportStatus.CLEANED,
                                    resolutionNote = note,
                                    staffName = staffName
                                ).onSuccess {
                                    showSnackRes(R.string.admin_msg_report_updated)
                                }.onFailure { err ->
                                    showSnackRaw(err.localizedMessage ?: "Failed to update report")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }

    com.example.ui.ActiveCallDialog(
        state = callUiState,
        callManager = callManager,
        onEndCall = { callManager.endCall() }
    )

    if (showAlertSheet) {
        AdminAlertSheet(
            defaultZone = defaultZone,
            broadcastsState = broadcastsState,
            onPublishBroadcast = { zone, title, msg, prio, done ->
                if (opsViewModel != null) {
                    opsViewModel.publishBroadcast(zone, title, msg, prio, done)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.publishBroadcast(context, zone, title, msg, prio)
                            .onSuccess {
                                showSnackRes(R.string.admin_broadcast_sent)
                                done()
                            }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to send alert") }
                    }
                }
            },
            onDeleteBroadcast = { id ->
                if (opsViewModel != null) {
                    opsViewModel.deleteBroadcast(id)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.deleteBroadcast(context, id)
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to delete alert") }
                    }
                }
            },
            onDismiss = { showAlertSheet = false }
        )
    }

    if (showCommunityModSheet) {
        AdminCommunityModerationSheet(
            postsState = communityPostsState,
            onDeletePost = { id ->
                if (opsViewModel != null) {
                    opsViewModel.deleteCommunityPost(id)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.deleteCommunityPost(context, id)
                            .onSuccess { showSnackRes(R.string.msg_community_deleted) }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to remove post") }
                    }
                }
            },
            onDismiss = { showCommunityModSheet = false }
        )
    }

    if (showScheduleSheet) {
        AdminWardScheduleSheet(
            zone = defaultZone,
            currentSchedule = wardSchedule,
            onSaveSchedule = { zone, window, map, note, done ->
                if (opsViewModel != null) {
                    opsViewModel.saveWardSchedule(zone, window, map, note, done)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.saveWardSchedule(context, zone, window, map, note)
                            .onSuccess {
                                showSnackRes(R.string.admin_schedule_saved)
                                done()
                            }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to save schedule") }
                    }
                }
            },
            onDismiss = { showScheduleSheet = false }
        )
    }

    if (showAppSettingsSheet) {
        AdminAppSettingsSheet(
            currentSettings = appPublicSettings,
            onSave = { upi, payee, email, org, done ->
                if (opsViewModel != null) {
                    opsViewModel.saveAppPublicSettings(upi, payee, email, org, done)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.saveAppPublicSettings(context, upi, payee, email, org)
                            .onSuccess {
                                showSnackRes(R.string.admin_settings_saved)
                                done()
                            }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to save settings") }
                    }
                }
            },
            onDismiss = { showAppSettingsSheet = false }
        )
    }

    if (showOfficialsModSheet) {
        AdminOfficialsModerationSheet(
            officialsState = communityOfficialsState,
            onToggleVerify = { id, verified ->
                if (opsViewModel != null) {
                    opsViewModel.setOfficialVerified(id, verified)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.setOfficialVerified(context, id, verified)
                            .onSuccess { showSnackRes(R.string.admin_official_updated) }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to update official") }
                    }
                }
            },
            onDelete = { id ->
                if (opsViewModel != null) {
                    opsViewModel.deleteOfficialContact(id)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.deleteOfficialContact(context, id)
                            .onSuccess { showSnackRes(R.string.admin_official_deleted) }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to delete official") }
                    }
                }
            },
            onDismiss = { showOfficialsModSheet = false }
        )
    }

    if (showScrapVerifSheet) {
        AdminScrapVerificationSheet(
            verificationsState = scrapVerificationsState,
            onReview = { request, approved, note ->
                if (opsViewModel != null) {
                    opsViewModel.reviewScrapVerification(request, approved, note)
                } else {
                    scope.launch {
                        LocalCivicOpsStore.reviewScrapVerification(context, request, approved, note)
                            .onSuccess {
                                showSnackRes(
                                    if (approved) R.string.admin_scrap_verified_msg else R.string.admin_scrap_rejected_msg
                                )
                            }
                            .onFailure { err -> showSnackRaw(err.localizedMessage ?: "Failed to review scrap verification") }
                    }
                }
            },
            onDismiss = { showScrapVerifSheet = false }
        )
    }

    if (showFcmSheet) {
        AdminFcmStatusSheet(
            highPriorityReports = highPriorityOpenReports,
            fcmToken = fcmToken,
            topicSubscribed = topicSubscribed,
            hasNotificationPermission = hasNotificationPermission,
            onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onInspectReport = { report ->
                activeTab = AdminTab.REPORTS
                highlightedReportId = report.id
                AdminHighPriorityAlertCoordinator.restoreBannerFromReport(report)
            },
            onTokenCopied = {
                showSnackRes(R.string.fcm_token_copied)
            },
            onDismiss = { showFcmSheet = false }
        )
    }
}
