package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.admin.AdminActivity
import com.example.admin.isHeadAdminUser
import com.example.ai.NammaKuppaiAiSheet
import com.example.ai.configureAppCheck
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import com.example.auth.GoogleSignInButton
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.GreenBinRepository
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.model.NeighborhoodZone
import com.example.model.UserProfile
import com.example.model.WasteStream
import com.example.notifications.ComplaintNotificationHelper
import com.example.ui.BrandIntroScreen
import com.example.ui.CitizenChatScreen
import com.example.ui.CivicHubScreen
import com.example.ui.CleanlinessReportScreen
import com.example.ui.CommunityFeedScreen
import com.example.ui.DustbinsScreen
import com.example.ui.GreenBinViewModel
import com.example.ui.KuppaiVandiScreen
import com.example.ui.LoginScreen
import com.example.ui.LongPressHelpHost
import androidx.compose.material3.Surface
import com.example.model.ReportIssueType
import com.example.ui.AboutAppScreen
import com.example.ui.CarbonFootprintScreen
import com.example.ui.CivicQuickIssueSheet
import com.example.ui.ConsultantsAndSavioursScreen
import com.example.ui.DonateScreen
import com.example.ui.EcoActionPollutionScreen
import com.example.ui.EmergencyContactsDialog
import com.example.ui.GreenFinanceAndCertsScreen
import com.example.ui.InAppBrowserScreen
import com.example.ui.LocalInAppBrowser
import com.example.ui.MadeInTamilNaduBanner
import com.example.ui.NewsBlogsIdeasProjectsScreen
import com.example.ui.OfficialsDirectoryScreen
import com.example.ui.PrivacyPolicyScreen
import com.example.ui.RecyclersDirectoryScreen
import com.example.ui.RewardsWalletScreen
import com.example.ui.WardAlertsSheet
import com.example.ui.WasteStreamsHubScreen
import com.example.ui.ReportsScreen
import com.example.ui.ReuseCornerScreen
import com.example.ui.RulesGuideScreen
import com.example.ui.SellScrapScreen
import com.example.ui.SigningOutScreen
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.WelcomeSetupScreen
import com.example.ui.ZoneProfileSheet
import com.example.ui.i18n.LanguagePickerSheet
import com.example.ui.i18n.LanguageStore
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.buildLocalizedResources
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import com.example.ui.theme.GreenBinTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
    val helpRes: Int
) {
    DUSTBINS(
        labelRes = R.string.tab_dustbins,
        selectedIcon = Icons.Rounded.Delete,
        unselectedIcon = Icons.Outlined.Delete,
        tag = "tab_dustbins",
        helpRes = R.string.help_lp_tab_dustbins
    ),
    REPORT(
        labelRes = R.string.tab_report,
        selectedIcon = Icons.Rounded.ReportProblem,
        unselectedIcon = Icons.Outlined.ReportProblem,
        tag = "tab_report",
        helpRes = R.string.help_lp_tab_report
    ),
    COMMUNITY(
        labelRes = R.string.tab_community,
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        tag = "tab_community",
        helpRes = R.string.help_lp_tab_community
    ),
    SELL_SCRAP(
        labelRes = R.string.tab_scrap,
        selectedIcon = Icons.Rounded.Sell,
        unselectedIcon = Icons.Outlined.Sell,
        tag = "tab_scrap",
        helpRes = R.string.help_lp_tab_scrap
    ),
    GUIDE(
        labelRes = R.string.tab_guide,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        tag = "tab_guide",
        helpRes = R.string.help_lp_tab_guide
    )
}

class MainActivity : ComponentActivity() {
    private var launchOpenChat by mutableStateOf(false)
    private var launchCallRoomId by mutableStateOf<String?>(null)
    private var launchCallAction by mutableStateOf<String?>(null)

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        configureAppCheck(this, intent)
        consumeChatIntent(intent)
        enableEdgeToEdge()
        setContent {
            GreenBinTheme {
                AppNavigation(
                    launchOpenChat = launchOpenChat,
                    launchCallRoomId = launchCallRoomId,
                    launchCallAction = launchCallAction,
                    onConsumeLaunchChat = { launchOpenChat = false },
                    onConsumeLaunchCall = {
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
        consumeChatIntent(intent)
    }

    private fun consumeChatIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(ComplaintNotificationHelper.EXTRA_OPEN_CHAT, false)) {
            launchOpenChat = true
            intent.removeExtra(ComplaintNotificationHelper.EXTRA_OPEN_CHAT)
            intent.removeExtra(ComplaintNotificationHelper.EXTRA_CHAT_THREAD_ID)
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
fun AppNavigation(
    launchOpenChat: Boolean = false,
    launchCallRoomId: String? = null,
    launchCallAction: String? = null,
    onConsumeLaunchChat: () -> Unit = {},
    onConsumeLaunchCall: () -> Unit = {}
) {
    val context = LocalContext.current

    var currentLanguage by remember { mutableStateOf(LanguageStore.load(context)) }
    val localizedResources = remember(currentLanguage) {
        buildLocalizedResources(context, currentLanguage)
    }
    var onboardingComplete by remember { mutableStateOf(LanguageStore.isOnboardingComplete(context)) }
    var localAddress by remember { mutableStateOf(LanguageStore.loadDefaultAddress(context)) }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    var showBrandSplash by rememberSaveable { mutableStateOf(true) }
    var isSigningOut by remember { mutableStateOf(false) }
    var inAppBrowserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val superSnap by com.example.data.local.LocalSuperAppStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        com.example.data.local.LocalSuperAppStore.ensureLoaded(context)
        com.example.data.local.SuperAppExtendedStore.ensureLoaded(context)
    }

    CompositionLocalProvider(
        LocalAppResources provides localizedResources,
        LocalAppLanguage provides currentLanguage,
        LocalInAppBrowser provides { url, title -> inAppBrowserTarget = url to title }
    ) {
        LongPressHelpHost {
            Crossfade(
                targetState = showBrandSplash,
                animationSpec = tween(durationMillis = 450),
                label = "brand_splash_crossfade"
            ) { showingSplash ->
                if (showingSplash) {
                    BrandIntroScreen(
                        onFinished = { showBrandSplash = false }
                    )
                } else {
                    val activeRole = superSnap.selectedRole
                    when {
                        isSigningOut -> {
                            SigningOutScreen(isAdmin = false)
                        }

                        !onboardingComplete -> {
                            WelcomeSetupScreen(
                                initialAddress = localAddress,
                                onSelectLanguage = { newLang ->
                                    currentLanguage = newLang
                                    LanguageStore.save(context, newLang)
                                },
                                onCompleteSetup = { address ->
                                    localAddress = address
                                    LanguageStore.saveDefaultAddress(context, address)
                                    LanguageStore.setOnboardingComplete(context, true)
                                    onboardingComplete = true
                                }
                            )
                        }

                        activeRole == com.example.data.local.AppRole.WORKER -> {
                            com.example.ui.WorkerDashboardScreen(
                                workerId = superSnap.activeWorkerId,
                                currentLanguage = currentLanguage,
                                onOpenLanguagePicker = { showLanguagePicker = true },
                                onSwitchRole = {
                                    com.example.data.local.LocalSuperAppStore.setRole(context, null)
                                }
                            )
                        }

                        currentUser == null && activeRole == null -> {
                            LoginScreen(
                                currentLanguage = currentLanguage,
                                onOpenLanguagePicker = { showLanguagePicker = true },
                                onReplayBranding = { showBrandSplash = true },
                                onSelectCitizen = {
                                    com.example.data.local.LocalSuperAppStore.setRole(context, com.example.data.local.AppRole.CITIZEN)
                                },
                                onSelectWorker = { workerId ->
                                    com.example.data.local.LocalSuperAppStore.setActiveWorker(context, workerId)
                                    com.example.data.local.LocalSuperAppStore.setRole(context, com.example.data.local.AppRole.WORKER)
                                },
                                onSelectAdmin = {
                                    com.example.data.local.LocalSuperAppStore.setRole(context, com.example.data.local.AppRole.ADMIN)
                                    context.startActivity(
                                        Intent(context, AdminActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                },
                                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                            )
                        }

                        else -> {
                            val signedInUser = currentUser
                            val effectiveUserId = signedInUser?.uid ?: "local_citizen"
                            val isSupervisor = signedInUser?.let { isHeadAdminUser(it) } ?: false
                            key(effectiveUserId) {
                                NammaKuppaiScaffold(
                                    userId = effectiveUserId,
                                    userEmail = signedInUser?.email,
                                    isSupervisor = isSupervisor,
                                    localAddress = localAddress,
                                    onUpdateLocalAddress = { address ->
                                        localAddress = address
                                        LanguageStore.saveDefaultAddress(context, address)
                                    },
                                    onOpenLanguagePicker = { showLanguagePicker = true },
                                    onSignOutStarted = { isSigningOut = true },
                                    onSignOutFinished = { isSigningOut = false },
                                    launchOpenChat = launchOpenChat,
                                    launchCallRoomId = launchCallRoomId,
                                    launchCallAction = launchCallAction,
                                    onConsumeLaunchChat = onConsumeLaunchChat,
                                    onConsumeLaunchCall = onConsumeLaunchCall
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

            inAppBrowserTarget?.let { (url, title) ->
                InAppBrowserScreen(
                    initialUrl = url,
                    title = title,
                    onClose = { inAppBrowserTarget = null }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NammaKuppaiScaffold(
    userId: String,
    userEmail: String?,
    isSupervisor: Boolean,
    localAddress: String,
    onUpdateLocalAddress: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onSignOutStarted: () -> Unit,
    onSignOutFinished: () -> Unit,
    launchOpenChat: Boolean = false,
    launchCallRoomId: String? = null,
    launchCallAction: String? = null,
    onConsumeLaunchChat: () -> Unit = {},
    onConsumeLaunchCall: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GreenBinViewModel = viewModel(
        key = "GreenBinVM_$userId",
        factory = viewModelFactory {
            initializer {
                GreenBinViewModel(
                    userId = userId,
                    repository = GreenBinRepository(context.applicationContext),
                    appContext = context.applicationContext
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val wasteLogsState by viewModel.wasteLogsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val dispatchReportsState by viewModel.dispatchReportsState.collectAsStateWithLifecycle()
    val wardBroadcastsState by viewModel.wardBroadcastsState.collectAsStateWithLifecycle()
    val scrapRequestsState by viewModel.scrapRequestsState.collectAsStateWithLifecycle()
    val scrapVerificationsState by viewModel.scrapVerificationsState.collectAsStateWithLifecycle()
    val communityPostsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val communityThread by viewModel.communityThreadState.collectAsStateWithLifecycle()
    val communityMessagesState by viewModel.communityMessagesState.collectAsStateWithLifecycle()
    val supportThread by viewModel.supportThreadState.collectAsStateWithLifecycle()
    val supportMessagesState by viewModel.supportMessagesState.collectAsStateWithLifecycle()
    val myChatBan by viewModel.myChatBanState.collectAsStateWithLifecycle()
    val wardSchedule by viewModel.wardScheduleState.collectAsStateWithLifecycle()
    val reuseItemsState by viewModel.reuseItemsState.collectAsStateWithLifecycle()
    val myRedemptionsState by viewModel.myRedemptionsState.collectAsStateWithLifecycle()
    val officialContactsState by viewModel.officialContactsState.collectAsStateWithLifecycle()
    val appPublicSettings by viewModel.appPublicSettingsState.collectAsStateWithLifecycle()
    val publicDustbinsState by viewModel.publicDustbinsState.collectAsStateWithLifecycle()
    val nearbyPlacesState by viewModel.nearbyPlacesState.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val feedback by viewModel.actionFeedback.collectAsStateWithLifecycle()

    var showOnboardingTour by remember {
        mutableStateOf(com.example.ui.OnboardingTourStore.shouldShow(context))
    }
    var reportFeedbackMap by remember(userId) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    val cachedDustbins = remember { com.example.data.OfflineDustbinCache.loadDustbins(context) }
    val liveDustbins = (publicDustbinsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(liveDustbins) {
        if (liveDustbins.isNotEmpty()) {
            com.example.data.OfflineDustbinCache.saveDustbins(context, liveDustbins)
        }
    }
    val effectiveDustbinsState = remember(publicDustbinsState, cachedDustbins) {
        if (publicDustbinsState is UiState.Success) {
            publicDustbinsState
        } else if (cachedDustbins.isNotEmpty()) {
            UiState.Success(cachedDustbins)
        } else {
            publicDustbinsState
        }
    }

    val appRes = LocalAppResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback, appRes) {
        feedback?.let { item ->
            val msg = when {
                item.messageRes != null && item.formatArg != null -> appRes.getString(item.messageRes, item.formatArg)
                item.messageRes != null -> appRes.getString(item.messageRes)
                else -> item.rawError.orEmpty()
            }
            if (msg.isNotBlank()) {
                snackbarHostState.showSnackbar(msg)
            }
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(profileState) {
        if (profileState is UiState.Success && (profileState as UiState.Success<UserProfile?>).data == null) {
            if (localAddress.isNotBlank()) {
                viewModel.saveZoneSettings(
                    displayName = Firebase.auth.currentUser?.displayName ?: "NammaKuppai Resident",
                    zone = NeighborhoodZone.CHENNAI_CENTRAL,
                    streetAddress = localAddress,
                    remindersEnabled = true
                )
            }
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.DUSTBINS) }
    var showLeaderboard by rememberSaveable { mutableStateOf(false) }
    var showChat by rememberSaveable { mutableStateOf(false) }
    var chatInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var activeSidebarScreen by rememberSaveable { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showAiSheet by rememberSaveable { mutableStateOf(false) }
    var showZoneSheet by rememberSaveable { mutableStateOf(false) }
    var quickIssueTarget by remember { mutableStateOf<ReportIssueType?>(null) }
    var showEmergencyDialog by rememberSaveable { mutableStateOf(false) }
    var showWardAlertsSheet by rememberSaveable { mutableStateOf(false) }
    var localCompostClaimed by rememberSaveable(userId) { mutableStateOf(false) }
    val supportUnreadCount = (supportThread?.unreadByOwner ?: 0L).toInt()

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
    var previousIncomingRoomId by remember { mutableStateOf<String?>(null) }
    var allCollectors by remember { mutableStateOf<List<com.example.model.GarbageCollector>>(emptyList()) }
    var todayAttendance by remember { mutableStateOf<List<com.example.model.CollectorAttendanceRecord>>(emptyList()) }
    val requestCallPermissions = com.example.ui.rememberCallPermissionLauncher(
        onReady = { type ->
            val room = incomingCallRoom
            if (room != null && callUiState.phase == com.example.calls.CallPhase.IDLE) {
                incomingCallRoom = null
                com.example.notifications.CallNotificationHelper.cancelIncomingCallNotification(context)
                callManager.acceptIncomingCall(room)
            } else {
                val callerName = Firebase.auth.currentUser?.displayName
                    ?.takeIf { it.isNotBlank() } ?: "NammaKuppai Citizen"
                callManager.startOutgoingCall(
                    callerName = callerName,
                    calleeId = com.example.model.CallConstants.ADMIN_SUPPORT_CALLEE_ID,
                    calleeName = "Supervisor Support",
                    callType = type,
                    callerApp = "CITIZEN"
                )
            }
        },
        onDenied = {
            scope.launch {
                snackbarHostState.showSnackbar(appRes.getString(R.string.call_permission_denied))
            }
        }
    )

    // System notification + ringtone for incoming citizen call from Admin
    LaunchedEffect(incomingCallRoom?.id, callUiState.phase) {
        val ring = incomingCallRoom
        if (ring != null && callUiState.phase == com.example.calls.CallPhase.IDLE) {
            previousIncomingRoomId = ring.id
            com.example.notifications.CallNotificationHelper.showIncomingCallNotification(
                context = context,
                room = ring,
                forAdmin = false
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

    // Handle Answer / Decline tapped from a citizen incoming call notification
    LaunchedEffect(launchCallRoomId, launchCallAction) {
        val roomId = launchCallRoomId ?: return@LaunchedEffect
        val action = launchCallAction
        onConsumeLaunchCall()
        when (action) {
            com.example.notifications.CallNotificationHelper.ACTION_DECLINE -> {
                callManager.rejectIncomingCall(roomId)
                incomingCallRoom = null
            }
            com.example.notifications.CallNotificationHelper.ACTION_ACCEPT -> {
                val room = callSignalingRepo.getCallRoom(roomId)
                if (room != null) {
                    com.example.notifications.CallNotificationHelper.cancelIncomingCallNotification(context)
                    incomingCallRoom = room
                    requestCallPermissions(com.example.model.CallType.fromRaw(room.callType))
                }
            }
            else -> {
                val room = callSignalingRepo.getCallRoom(roomId)
                if (room != null) incomingCallRoom = room
            }
        }
    }

    // When signed in as Admin email on the Citizen side, also raise the Admin incoming call notification
    // so tapping Answer switches straight into AdminActivity even if AdminActivity is in background.
    LaunchedEffect(userId, isSupervisor) {
        if (isSupervisor) {
            callSignalingRepo.observeIncomingCalls(userId, isAdmin = true).collect { adminRing ->
                if (adminRing != null) {
                    com.example.notifications.CallNotificationHelper.showIncomingCallNotification(
                        context = context,
                        room = adminRing,
                        forAdmin = true
                    )
                }
            }
        }
    }

    val offlineQueue = remember(context) { com.example.data.OfflineSyncQueue(context.applicationContext) }
    DisposableEffect(offlineQueue) {
        offlineQueue.startMonitoring()
        onDispose { offlineQueue.stopMonitoring() }
    }
    val isOnline by offlineQueue.isOnline.collectAsStateWithLifecycle()
    val pendingOfflineItems by offlineQueue.pendingItems.collectAsStateWithLifecycle()

    val activeVansState = remember { mutableStateOf<List<com.example.model.VanLocation>>(emptyList()) }
    var activeVans by activeVansState
    var myDustbinRequests by remember { mutableStateOf<List<com.example.model.DustbinRequest>>(emptyList()) }
    val greenCreditRepo = remember(context) { com.example.data.GreenCreditAndBusinessRepository(context.applicationContext) }
    var gcListings by remember { mutableStateOf<List<com.example.model.GreenCreditListing>>(emptyList()) }
    var myGcTrades by remember { mutableStateOf<List<com.example.model.GreenCreditTrade>>(emptyList()) }
    var gcBusinesses by remember { mutableStateOf<List<com.example.model.BigBusiness>>(emptyList()) }
    val localOpsState by com.example.data.local.LocalCivicOpsStore.state.collectAsStateWithLifecycle()
    val isCloudSignedIn = com.google.firebase.Firebase.auth.currentUser != null
    LaunchedEffect(Unit) {
        com.example.data.local.LocalCivicOpsStore.ensureLoaded(context)
    }
    LaunchedEffect(userId, isCloudSignedIn, localOpsState) {
        if (!isCloudSignedIn) {
            val today = com.example.data.CollectorAttendanceRepository.todayDateKey()
            activeVans = localOpsState.activeVans
            myDustbinRequests = localOpsState.dustbinRequests
            reportFeedbackMap = localOpsState.reportFeedbackMap
            allCollectors = localOpsState.collectors
            todayAttendance = localOpsState.attendanceByDate[today].orEmpty()
            gcListings = localOpsState.gcListings
            myGcTrades = localOpsState.gcTrades.filter { it.sellerId == userId || it.buyerId == userId }
            gcBusinesses = localOpsState.bigBusinesses
            return@LaunchedEffect
        }
        val today = com.example.data.CollectorAttendanceRepository.todayDateKey()
        launch { upgradesRepo.observeActiveVans().collect { activeVans = it } }
        launch { upgradesRepo.observeDustbinRequests(forUserId = userId).collect { myDustbinRequests = it } }
        launch { upgradesRepo.observeReportFeedbackForUser(userId).collect { reportFeedbackMap = it } }
        launch { callSignalingRepo.observeIncomingCalls(userId, isAdmin = false).collect { incomingCallRoom = it } }
        launch { collectorRepo.observeCollectors().collect { allCollectors = it } }
        launch { collectorRepo.observeAttendanceForDate(today).collect { todayAttendance = it } }
        launch { greenCreditRepo.observeCreditListings().collect { gcListings = it } }
        launch { greenCreditRepo.observeTradesForUser(userId).collect { myGcTrades = it } }
        launch { greenCreditRepo.observeBigBusinesses().collect { gcBusinesses = it } }
    }

    // Auto-flush offline queue when connectivity returns while signed in
    LaunchedEffect(isOnline, pendingOfflineItems.size, isCloudSignedIn) {
        if (!isOnline || pendingOfflineItems.isEmpty() || !isCloudSignedIn) return@LaunchedEffect
        val itemsToSync = pendingOfflineItems.toList()
        itemsToSync.forEach { item ->
            when (item.type) {
                com.example.model.OfflineQueueType.DUSTBIN_REQUEST -> {
                    val res = upgradesRepo.submitDustbinRequest(
                        userId = userId,
                        userName = (profileState as? UiState.Success)?.data?.displayName.orEmpty().ifBlank { "Citizen" },
                        zone = NeighborhoodZone.fromRaw(item.neighborhoodZone),
                        streetOrWard = item.location,
                        binType = com.example.model.DustbinType.fromRaw(item.binType),
                        reason = item.description,
                        latitude = item.latitude,
                        longitude = item.longitude,
                        photoData = item.photoData
                    )
                    if (res.isSuccess) offlineQueue.remove(item.id)
                }
                else -> {
                    viewModel.createReport(
                        issueType = ReportIssueType.fromRaw(item.issueType),
                        location = item.location,
                        description = item.description,
                        severity = com.example.model.ReportSeverity.fromRaw(item.severity),
                        anonymous = item.anonymous,
                        beforePhotoUri = "",
                        photoData = item.photoData,
                        voiceNoteData = "",
                        voiceNoteDurationSec = 0,
                        onSuccess = { offlineQueue.remove(item.id) }
                    )
                }
            }
        }
    }

    // In-app top chat notification banner when a new message arrives while NOT on chat
    var lastSeenSupportUnread by rememberSaveable(userId) { mutableIntStateOf(0) }
    var inAppChatBannerPreview by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(supportUnreadCount, showChat) {
        if (showChat) {
            inAppChatBannerPreview = null
            lastSeenSupportUnread = supportUnreadCount
        } else if (supportUnreadCount > lastSeenSupportUnread && supportUnreadCount > 0) {
            inAppChatBannerPreview = supportThread?.lastMessagePreview?.ifBlank { appRes.getString(R.string.chat_new_message_banner) }
            lastSeenSupportUnread = supportUnreadCount
        } else {
            lastSeenSupportUnread = supportUnreadCount
        }
    }

    var askedNotificationPermission by rememberSaveable(userId) { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            com.example.notifications.AlertMonitorService.start(context)
        }
    }

    LaunchedEffect(Unit) {
        ComplaintNotificationHelper.ensureChannels(context)
        com.example.notifications.CallNotificationHelper.ensureChannel(context)
        if (ComplaintNotificationHelper.hasNotificationPermission(context)) {
            com.example.notifications.AlertMonitorService.start(context)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationPermission) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(launchOpenChat) {
        if (launchOpenChat) {
            showLeaderboard = false
            activeSidebarScreen = null
            chatInitialTab = 0
            showChat = true
            onConsumeLaunchChat()
        }
    }

    var isDetectingGps by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val activeZone = NeighborhoodZone.fromRaw(profile?.neighborhoodZone)
    val defaultAddress = profile?.streetAddress?.takeIf { it.isNotBlank() } ?: localAddress
    val currentLanguage = LocalAppLanguage.current

    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val wasteLogs = (wasteLogsState as? UiState.Success)?.data.orEmpty()
    val completedWikiQuizIds = remember(wasteLogs) {
        wasteLogs
            .filter { it.id.startsWith("wiki_quiz_") }
            .map { it.id.removePrefix("wiki_quiz_") }
            .toSet()
    }
    val claimedCompostToday = remember(wasteLogs, todayIso, localCompostClaimed) {
        localCompostClaimed || wasteLogs.any {
            WasteStream.fromRaw(it.stream) == WasteStream.COMPOST &&
                it.createdAt?.toDate()?.let { d ->
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d) == todayIso
                } == true
        }
    }

    LaunchedEffect(defaultAddress) {
        viewModel.updateFallbackAddress(defaultAddress)
    }
    LaunchedEffect(selectedTab, userId) {
        viewModel.markTabExplored(
            tabId = selectedTab.name,
            allTabsCount = AppTab.entries.size,
            fallbackAddress = defaultAddress
        )
    }

    fun refreshGpsLocation() {
        isDetectingGps = true
        scope.launch {
            when (val result = LocationHelper.fetchCurrentAddress(context, currentLanguage.code)) {
                is GpsFetchResult.Success -> {
                    onUpdateLocalAddress(result.formattedAddress)
                    viewModel.saveZoneSettings(
                        displayName = profile?.displayName?.ifBlank { "NammaKuppai Resident" } ?: "NammaKuppai Resident",
                        zone = activeZone,
                        streetAddress = result.formattedAddress,
                        remindersEnabled = profile?.remindersEnabled ?: true
                    )
                    val coordsDetail = result.accuracyLabel?.let { "$it • ${result.coordsText}" } ?: result.coordsText
                    snackbarHostState.showSnackbar(
                        appRes.getString(
                            R.string.gps_status_detected_coords,
                            result.streetAddress,
                            coordsDetail
                        )
                    )
                }
                GpsFetchResult.Unavailable -> {
                    snackbarHostState.showSnackbar(appRes.getString(R.string.gps_status_unavailable))
                }
                GpsFetchResult.PermissionMissing -> {
                    snackbarHostState.showSnackbar(appRes.getString(R.string.gps_status_denied))
                }
            }
            isDetectingGps = false
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            refreshGpsLocation()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(appRes.getString(R.string.gps_status_denied))
            }
        }
    }

    BackHandler(enabled = selectedTab != AppTab.DUSTBINS && !showLeaderboard && !showChat && activeSidebarScreen == null) {
        selectedTab = AppTab.DUSTBINS
    }

    val totalEcoPts = remember(wasteLogs) { wasteLogs.sumOf { it.ecoPoints } }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showChat && activeSidebarScreen == null,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.sidebar_eco_points, totalEcoPts),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = "${lStr(R.string.drawer_cloud_synced)} • $userEmail",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSupervisor) {
                                FilledTonalButton(
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        context.startActivity(
                                            Intent(context, AdminActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    },
                                    contentPadding = SmallButtonDefaults.ContentPadding,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("drawer_open_admin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lStr(R.string.action_open_admin_app), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            GoogleSignInButton(
                                onAuthSuccess = {
                                    scope.launch { drawerState.close() }
                                },
                                onAuthError = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    Text(
                        text = lStr(R.string.sidebar_section_community),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.rewards_hub_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "REWARDS_WALLET",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "REWARDS_WALLET"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_rewards))
                            .testTag("sidebar_rewards_wallet")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.gc_drawer_label),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "GREEN_CREDITS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "GREEN_CREDITS"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Eco, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_green_credits")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.kuppai_vandi_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "KUPPAI_VANDI",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "KUPPAI_VANDI"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_vandi))
                            .testTag("sidebar_kuppai_vandi")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.reuse_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "REUSE_CORNER",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "REUSE_CORNER"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_reuse))
                            .testTag("sidebar_reuse_corner")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.cleanliness_card_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "CLEANLINESS_CARD",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "CLEANLINESS_CARD"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Assessment, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_cleanliness))
                            .testTag("sidebar_cleanliness_card")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.wiki_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "SWACHH_WIKI",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "SWACHH_WIKI"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(androidx.compose.material.icons.Icons.Rounded.MenuBook, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_swachh_wiki")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.recyclers_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "RECYCLERS_NEARBY",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "RECYCLERS_NEARBY"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Recycling, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_recyclers_nearby")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.recycling_wiki_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "RECYCLING_WIKI",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "RECYCLING_WIKI"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.MenuBook, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_recycling_wiki")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.schemes_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "GOVT_SCHEMES",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "GOVT_SCHEMES"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_govt_schemes")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.scand_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "SCANDINAVIAN_HUB",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "SCANDINAVIAN_HUB"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Public, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_scand_hub")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = lStr(R.string.sidebar_section_superapp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.recyclers_directory_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "RECYCLERS_DIRECTORY",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "RECYCLERS_DIRECTORY"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Recycling, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_recyclers_directory")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.green_finance_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "GREEN_FINANCE",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "GREEN_FINANCE"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_green_finance")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.eco_pollution_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "ECO_POLLUTION_UN",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "ECO_POLLUTION_UN"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Eco, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_eco_pollution_un")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.waste_streams_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "WASTE_STREAMS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "WASTE_STREAMS"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_waste_streams")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.carbon_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "CARBON_FOOTPRINT",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "CARBON_FOOTPRINT"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Assessment, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_carbon_footprint")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.media_ideas_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "NEWS_IDEAS_PROJECTS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "NEWS_IDEAS_PROJECTS"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_news_ideas_projects")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.consultants_saviours_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "CONSULTANTS_SAVIOURS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "CONSULTANTS_SAVIOURS"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_consultants_saviours")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.protest_hub_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "PROTEST_HUB",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "PROTEST_HUB"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_protest_hub")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.household_bins_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "HOUSEHOLD_BINS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "HOUSEHOLD_BINS"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_household_bins")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.drivers_gps_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "KUPPAI_VANDI_TRACKER",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "KUPPAI_VANDI_TRACKER"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.GpsFixed, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_kuppai_vandi_tracker")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.in_app_email_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "IN_APP_EMAIL",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "IN_APP_EMAIL"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_in_app_email")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.greta_hub_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "GRETA_CLIMATE_HUB",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "GRETA_CLIMATE_HUB"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_greta_hub")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.energy_appliances_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "ENERGY_APPLIANCES",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "ENERGY_APPLIANCES"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_energy_appliances")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.action_switch_role),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            com.example.data.local.LocalSuperAppStore.setRole(context, null)
                        },
                        icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_switch_role")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.seasonal_screen_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "SEASONAL_CHALLENGES",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "SEASONAL_CHALLENGES"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(androidx.compose.material.icons.Icons.Rounded.WaterDrop, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_seasonal_challenges")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.tour_replay_menu_item),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = false,
                        onClick = {
                            showOnboardingTour = true
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(androidx.compose.material.icons.Icons.Rounded.AutoAwesome, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("sidebar_app_tour")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = lStr(R.string.civic_services_heading),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DrawerCivicTile(
                                icon = Icons.Rounded.Lightbulb,
                                label = lStr(R.string.civic_svc_streetlight),
                                helpText = lStr(R.string.help_lp_civic_streetlight),
                                testTag = "civic_tile_streetlight",
                                onClick = {
                                    quickIssueTarget = ReportIssueType.STREETLIGHT_ISSUE
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DrawerCivicTile(
                                icon = Icons.Rounded.WaterDrop,
                                label = lStr(R.string.civic_svc_water_leak),
                                helpText = lStr(R.string.help_lp_civic_water_leak),
                                testTag = "civic_tile_water_leak",
                                onClick = {
                                    quickIssueTarget = ReportIssueType.WATER_LEAK
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DrawerCivicTile(
                                icon = Icons.Rounded.PhoneInTalk,
                                label = lStr(R.string.civic_svc_emergency),
                                helpText = lStr(R.string.help_lp_civic_emergency),
                                testTag = "civic_tile_emergency",
                                onClick = {
                                    showEmergencyDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DrawerCivicTile(
                                icon = Icons.Rounded.Campaign,
                                label = lStr(R.string.civic_svc_ward_alerts),
                                helpText = lStr(R.string.help_lp_civic_ward_alerts),
                                testTag = "civic_tile_ward_alerts",
                                onClick = {
                                    showWardAlertsSheet = true
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    NavigationDrawerItem(
                        label = { Text(lStr(R.string.chat_screen_title), maxLines = 1) },
                        selected = showChat,
                        onClick = {
                            activeSidebarScreen = null
                            showLeaderboard = false
                            chatInitialTab = 0
                            showChat = true
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Chat, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.chat_screen_title))
                    )

                    NavigationDrawerItem(
                        label = { Text(lStr(R.string.home_leaderboard_chip), maxLines = 1) },
                        selected = showLeaderboard,
                        onClick = {
                            activeSidebarScreen = null
                            showChat = false
                            showLeaderboard = true
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_leaderboard))
                    )

                    val activeCollectorsCount = allCollectors.count { it.active }
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = if (activeCollectorsCount > 0) {
                                    "${lStr(R.string.collectors_citizen_title)} ($activeCollectorsCount)"
                                } else {
                                    lStr(R.string.collectors_citizen_title)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "COLLECTORS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "COLLECTORS"
                            scope.launch { drawerState.close() }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_collectors_item")
                    )

                    NavigationDrawerItem(
                        label = { Text(lStr(R.string.action_zone_settings), maxLines = 1) },
                        selected = false,
                        onClick = {
                            showZoneSheet = true
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_profile))
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.officials_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "OFFICIALS",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "OFFICIALS"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_officials))
                            .testTag("sidebar_officials")
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = lStr(R.string.donate_title),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = activeSidebarScreen == "DONATE",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "DONATE"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.VolunteerActivism, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_donate))
                            .testTag("sidebar_donate")
                    )

                    NavigationDrawerItem(
                        label = { Text(lStr(R.string.about_title), maxLines = 1) },
                        selected = activeSidebarScreen == "ABOUT",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "ABOUT"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_about))
                            .testTag("sidebar_about")
                    )

                    NavigationDrawerItem(
                        label = { Text(lStr(R.string.privacy_title), maxLines = 1) },
                        selected = activeSidebarScreen == "PRIVACY",
                        onClick = {
                            showChat = false
                            showLeaderboard = false
                            activeSidebarScreen = "PRIVACY"
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Rounded.Policy, contentDescription = null) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .longPressHelp(lStr(R.string.help_lp_sidebar_privacy))
                            .testTag("sidebar_privacy")
                    )

                    MadeInTamilNaduBanner(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = selectedTab == tab && !showLeaderboard
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                showLeaderboard = false
                                selectedTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = lStr(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = lStr(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .longPressHelp(lStr(tab.helpRes))
                                .testTag(tab.tag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (!showChat && activeSidebarScreen == null) {
                        TopAppBar(
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .longPressHelp(lStr(R.string.help_lp_sidebar_menu))
                                        .testTag("top_sidebar_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = lStr(R.string.sidebar_open_cd)
                                    )
                                }
                            },
                            title = {
                                Text(
                                    text = if (showLeaderboard) {
                                        lStr(R.string.home_leaderboard_chip)
                                    } else {
                                        when (selectedTab) {
                                            AppTab.DUSTBINS -> lStr(R.string.dustbins_screen_title)
                                            AppTab.REPORT -> lStr(R.string.report_dumping_heading)
                                            AppTab.COMMUNITY -> lStr(R.string.community_title)
                                            AppTab.SELL_SCRAP -> lStr(R.string.scrap_screen_title)
                                            AppTab.GUIDE -> lStr(R.string.nav_guide)
                                        }
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        lineHeight = 20.sp
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            actions = {
                                FilledTonalButton(
                                    onClick = onOpenLanguagePicker,
                                    contentPadding = SmallButtonDefaults.CompactPadding,
                                    modifier = Modifier
                                        .longPressHelp(lStr(R.string.help_lp_language))
                                        .padding(end = 2.dp)
                                        .testTag("top_language_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = lStr(R.string.choose_language),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(currentLanguage.badge, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = {
                                        showLeaderboard = false
                                        chatInitialTab = 0
                                        showChat = true
                                    },
                                    modifier = Modifier
                                        .longPressHelp(lStr(R.string.chat_screen_title))
                                        .testTag("top_chat_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (supportUnreadCount > 0) {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = androidx.compose.ui.graphics.Color.White
                                                ) {
                                                    Text("$supportUnreadCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Chat,
                                            contentDescription = lStr(R.string.chat_screen_title),
                                            modifier = Modifier.size(21.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        showChat = false
                                        showLeaderboard = !showLeaderboard
                                    },
                                    modifier = Modifier
                                        .longPressHelp(lStr(R.string.help_lp_leaderboard))
                                        .testTag("top_leaderboard_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = lStr(R.string.home_leaderboard_chip),
                                        modifier = Modifier.size(21.dp),
                                        tint = if (showLeaderboard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { showAiSheet = true },
                                    modifier = Modifier
                                        .longPressHelp(lStr(R.string.help_lp_ask_ai))
                                        .testTag("fab_ask_ai")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = lStr(R.string.ai_fab_label),
                                        modifier = Modifier.size(22.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && !showChat && activeSidebarScreen == null) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                val selected = selectedTab == tab && !showLeaderboard
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        showLeaderboard = false
                                        showChat = false
                                        selectedTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = lStr(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = lStr(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                letterSpacing = (-0.2).sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .longPressHelp(lStr(tab.helpRes))
                                        .testTag(tab.tag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = { }
            ) { innerPadding ->
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    // Dismissible Offline Queue Banner
                    if (!isOnline || pendingOfflineItems.isNotEmpty()) {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (!isOnline) {
                                        lStr(R.string.offline_queue_banner_offline, pendingOfflineItems.size)
                                    } else {
                                        lStr(R.string.offline_queue_banner_syncing, pendingOfflineItems.size)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Dismissible In-App Top Chat Notification Banner
                    inAppChatBannerPreview?.let { previewText ->
                        androidx.compose.material3.Surface(
                            onClick = {
                                inAppChatBannerPreview = null
                                showLeaderboard = false
                                activeSidebarScreen = null
                                chatInitialTab = 1
                                showChat = true
                            },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("citizen_in_app_chat_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lStr(R.string.chat_new_message_banner),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = lStr(R.string.action_cancel),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clickable { inAppChatBannerPreview = null }
                                        .padding(6.dp)
                                )
                            }
                        }
                    }

                    incomingCallRoom?.takeIf { callUiState.phase == com.example.calls.CallPhase.IDLE }?.let { ringRoom ->
                        com.example.ui.IncomingCallBanner(
                            room = ringRoom,
                            onAccept = {
                                requestCallPermissions(com.example.model.CallType.fromRaw(ringRoom.callType))
                            },
                            onDecline = {
                                callManager.rejectIncomingCall(ringRoom.id)
                                incomingCallRoom = null
                            }
                        )
                    }

                    val contentModifier = Modifier.weight(1f).fillMaxWidth()
                if (activeSidebarScreen == "COLLECTORS") {
                    com.example.ui.CollectorsOverviewScreen(
                        collectors = allCollectors,
                        todayAttendance = todayAttendance,
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "OFFICIALS") {
                    OfficialsDirectoryScreen(
                        currentUserId = userId,
                        isAdmin = isSupervisor,
                        submittedByName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                        communityOfficialsState = officialContactsState,
                        onAddOfficial = { district, level, designation, name, localBody, phone, email, address, onDone ->
                            viewModel.addOfficialContact(
                                district = district,
                                level = level,
                                designation = designation,
                                officerName = name,
                                localBodyName = localBody,
                                phone = phone,
                                email = email,
                                officeAddress = address,
                                submittedByName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                                onSuccess = onDone
                            )
                        },
                        onDeleteOfficial = { id -> viewModel.deleteOfficialContact(id) },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "DONATE") {
                    DonateScreen(
                        settings = appPublicSettings,
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "ABOUT") {
                    AboutAppScreen(
                        settings = appPublicSettings,
                        onOpenPrivacy = { activeSidebarScreen = "PRIVACY" },
                        onOpenDonate = { activeSidebarScreen = "DONATE" },
                        onOpenOfficials = { activeSidebarScreen = "OFFICIALS" },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "PRIVACY") {
                    PrivacyPolicyScreen(
                        settings = appPublicSettings,
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "SEASONAL_CHALLENGES") {
                    val dispList = (dispatchReportsState as? UiState.Success)?.data.orEmpty()
                    val binList = (effectiveDustbinsState as? UiState.Success)?.data.orEmpty()
                    com.example.ui.SeasonalChallengesScreen(
                        wardLabel = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        reports = dispList,
                        dustbins = binList,
                        totalEcoPoints = totalEcoPts,
                        onReportMonsoonRisk = {
                            activeSidebarScreen = null
                            selectedTab = AppTab.REPORT
                        },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "SWACHH_WIKI") {
                    com.example.ui.SwachhWikiScreen(
                        completedQuizIds = completedWikiQuizIds,
                        onAwardQuizPoints = { topicId, topicTitle, onDone ->
                            scope.launch {
                                val res = if (Firebase.auth.currentUser == null) {
                                    com.example.data.local.LocalCivicOpsStore.claimWikiQuizPoints(
                                        context = context,
                                        topicId = topicId,
                                        topicTitle = topicTitle
                                    )
                                } else {
                                    upgradesRepo.claimWikiQuizPoints(
                                        userId = userId,
                                        topicId = topicId,
                                        topicTitle = topicTitle
                                    )
                                }
                                val awarded = res.getOrDefault(false)
                                onDone(awarded)
                                if (awarded) {
                                    snackbarHostState.showSnackbar(appRes.getString(R.string.wiki_quiz_passed_awarded))
                                }
                            }
                        },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "RECYCLERS_NEARBY") {
                    com.example.ui.RecyclersNearbyScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "RECYCLING_WIKI") {
                    com.example.ui.RecyclingWikiScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "GOVT_SCHEMES") {
                    com.example.ui.SchemesHubScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "SCANDINAVIAN_HUB") {
                    com.example.ui.ScandinavianHubScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "RECYCLERS_DIRECTORY") {
                    RecyclersDirectoryScreen(
                        onOpenMap = { activeSidebarScreen = "RECYCLERS_NEARBY" },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "GREEN_FINANCE") {
                    GreenFinanceAndCertsScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "ECO_POLLUTION_UN") {
                    EcoActionPollutionScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "WASTE_STREAMS") {
                    WasteStreamsHubScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "CARBON_FOOTPRINT") {
                    CarbonFootprintScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "NEWS_IDEAS_PROJECTS") {
                    NewsBlogsIdeasProjectsScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "CONSULTANTS_SAVIOURS") {
                    ConsultantsAndSavioursScreen(
                        onBack = { activeSidebarScreen = null },
                        onOpenGretaHub = { activeSidebarScreen = "GRETA_CLIMATE_HUB" },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "PROTEST_HUB") {
                    com.example.ui.EnvironmentalProtestScreen(
                        onBack = { activeSidebarScreen = null },
                        onOpenInAppEmail = { activeSidebarScreen = "IN_APP_EMAIL" },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "HOUSEHOLD_BINS") {
                    com.example.ui.HouseholdFourBinScreen(
                        defaultAddress = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "KUPPAI_VANDI_TRACKER") {
                    com.example.ui.KuppaiVandiDriversMapScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "IN_APP_EMAIL") {
                    com.example.ui.InAppEmailScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "GRETA_CLIMATE_HUB") {
                    com.example.ui.GretaAndSavioursScreen(
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "ENERGY_APPLIANCES") {
                    com.example.ui.EnergyAppliancesScreen(
                        defaultAddress = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "GREEN_CREDITS") {
                    val citizenDisplayName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen"
                    com.example.ui.GreenCreditsScreen(
                        userId = userId,
                        userName = citizenDisplayName,
                        zone = activeZone,
                        totalEcoPoints = totalEcoPts.toInt(),
                        listings = gcListings,
                        myTrades = myGcTrades,
                        allBusinesses = gcBusinesses,
                        onCreateSellListing = { amount, priceInr, note ->
                            scope.launch {
                                val res = if (Firebase.auth.currentUser == null) {
                                    com.example.data.local.LocalCivicOpsStore.createGreenCreditListing(
                                        context = context,
                                        listingType = com.example.model.CreditListingType.SELL,
                                        creatorId = userId,
                                        creatorName = citizenDisplayName,
                                        isBusiness = false,
                                        businessId = "",
                                        businessName = "",
                                        zone = activeZone,
                                        creditsAmount = amount,
                                        pricePerCreditInr = priceInr,
                                        note = note
                                    )
                                } else {
                                    greenCreditRepo.createListing(
                                        listingType = com.example.model.CreditListingType.SELL,
                                        creatorName = citizenDisplayName,
                                        isBusiness = false,
                                        businessId = "",
                                        businessName = "",
                                        zone = activeZone,
                                        creditsAmount = amount,
                                        pricePerCreditInr = priceInr,
                                        note = note
                                    )
                                }
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) appRes.getString(R.string.gc_toast_listing_created)
                                    else (res.exceptionOrNull()?.message ?: "Failed")
                                )
                            }
                        },
                        onAcceptListing = { listing ->
                            scope.launch {
                                val res = if (Firebase.auth.currentUser == null) {
                                    com.example.data.local.LocalCivicOpsStore.acceptGreenCreditListing(
                                        context = context,
                                        listing = listing,
                                        actorId = userId,
                                        actorName = citizenDisplayName,
                                        asAdminForBusiness = null
                                    )
                                } else {
                                    greenCreditRepo.acceptListing(
                                        listing = listing,
                                        actorName = citizenDisplayName,
                                        asAdminForBusiness = null
                                    )
                                }
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) appRes.getString(R.string.gc_toast_trade_done)
                                    else (res.exceptionOrNull()?.message ?: "Trade failed")
                                )
                            }
                        },
                        onCancelListing = { listingId ->
                            scope.launch {
                                val res = if (Firebase.auth.currentUser == null) {
                                    com.example.data.local.LocalCivicOpsStore.cancelGreenCreditListing(context, listingId)
                                } else {
                                    greenCreditRepo.cancelListing(listingId)
                                }
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) appRes.getString(R.string.gc_toast_cancelled)
                                    else (res.exceptionOrNull()?.message ?: "Cancel failed")
                                )
                            }
                        },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "REWARDS_WALLET") {
                    RewardsWalletScreen(
                        citizenName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                        wardOrStreet = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        zone = activeZone,
                        totalEarnedPoints = totalEcoPts,
                        redemptionsState = myRedemptionsState,
                        onRedeem = { rewardType, rewardTitle, availableBalance, upiId, onDone ->
                            viewModel.submitRewardRedemption(
                                userName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                                wardOrStreet = defaultAddress.ifBlank { appRes.getString(activeZone.labelRes) },
                                zone = activeZone,
                                rewardType = rewardType,
                                rewardTitle = rewardTitle,
                                availableBalance = availableBalance,
                                upiId = upiId,
                                onSuccess = onDone
                            )
                        },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "KUPPAI_VANDI") {
                    KuppaiVandiScreen(
                        zone = activeZone,
                        streetAddress = defaultAddress,
                        customSchedule = wardSchedule,
                        reportsState = reportsState,
                        onSendMissedPickup = { dateIso, onDone ->
                            viewModel.submitMissedPickupAlert(
                                streetAddress = defaultAddress.ifBlank { appRes.getString(activeZone.labelRes) },
                                reporterName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                                zone = activeZone,
                                dateLabel = dateIso,
                                onComplete = onDone
                            )
                        },
                        onOpenDriversMap = { activeSidebarScreen = "KUPPAI_VANDI_TRACKER" },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "REUSE_CORNER") {
                    ReuseCornerScreen(
                        currentUserId = userId,
                        isAdmin = isSupervisor,
                        ownerName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                        wardOrStreet = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        zone = activeZone,
                        itemsState = reuseItemsState,
                        onCreateItem = { cat, title, photo, phone, onSuccess ->
                            viewModel.createReuseItem(
                                ownerName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                                wardOrStreet = defaultAddress.ifBlank { appRes.getString(activeZone.labelRes) },
                                zone = activeZone,
                                category = cat,
                                title = title,
                                photoData = photo,
                                contactPhone = phone,
                                onSuccess = onSuccess
                            )
                        },
                        onUpdateStatus = { itemId, status ->
                            viewModel.markReuseItemStatus(itemId, status)
                        },
                        onDeleteItem = { itemId ->
                            viewModel.deleteReuseItem(itemId)
                        },
                        onOpenChat = {
                            activeSidebarScreen = null
                            chatInitialTab = 0
                            showChat = true
                        },
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (activeSidebarScreen == "CLEANLINESS_CARD") {
                    CleanlinessReportScreen(
                        wardLabel = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        reportsState = reportsState,
                        onBack = { activeSidebarScreen = null },
                        modifier = contentModifier
                    )
                } else if (showChat) {
                    CitizenChatScreen(
                        currentUserId = userId,
                        currentUserName = profile?.displayName?.ifBlank { Firebase.auth.currentUser?.displayName.orEmpty() }
                            ?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                        currentUserWard = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                        currentZoneId = activeZone.id,
                        initialTab = chatInitialTab,
                        communityThread = communityThread,
                        communityMessagesState = communityMessagesState,
                        supportThread = supportThread,
                        supportMessagesState = supportMessagesState,
                        myBan = myChatBan,
                        onBack = { showChat = false },
                        onMarkSupportRead = { viewModel.markSupportRead() },
                        onSendMessage = { threadId, threadType, msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone ->
                            viewModel.sendChatMessage(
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
                        },
                        onReportMessage = { threadId, msg, reason, onDone ->
                            viewModel.reportChatMessage(threadId, msg, reason, onDone)
                        },
                        onDeleteMessage = { threadId, msgId ->
                            viewModel.deleteChatMessage(threadId, msgId)
                        },
                        onStartVoiceCall = {
                            if (Firebase.auth.currentUser == null) {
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
                                            onAuthError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                            scope = scope
                                        )
                                    }
                                }
                            } else {
                                incomingCallRoom = null
                                requestCallPermissions(com.example.model.CallType.VOICE)
                            }
                        },
                        onStartVideoCall = {
                            if (Firebase.auth.currentUser == null) {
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
                                            onAuthError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                            scope = scope
                                        )
                                    }
                                }
                            } else {
                                incomingCallRoom = null
                                requestCallPermissions(com.example.model.CallType.VIDEO)
                            }
                        },
                        modifier = contentModifier
                    )
                } else if (showLeaderboard) {
                    CivicHubScreen(
                        currentUserId = userId,
                        profile = profile,
                        defaultAddress = defaultAddress,
                        scrapRequestsCount = (scrapRequestsState as? UiState.Success)?.data?.size ?: 0,
                        reportsState = reportsState,
                        wasteLogsState = wasteLogsState,
                        leaderboardState = leaderboardState,
                        onCheckInStreak = { viewModel.checkInCleanStreak(defaultAddress) },
                        onOpenReportTab = {
                            showLeaderboard = false
                            selectedTab = AppTab.REPORT
                        },
                        onOpenGreenCertificate = {
                            showLeaderboard = false
                            activeSidebarScreen = "REWARDS_WALLET"
                        },
                        onBack = { showLeaderboard = false },
                        modifier = contentModifier
                    )
                } else {
                    when (selectedTab) {
                        AppTab.DUSTBINS -> DustbinsScreen(
                            defaultAddress = defaultAddress,
                            nearbyPlacesState = nearbyPlacesState,
                            publicDustbinsState = effectiveDustbinsState,
                            onRefreshNearbyPlaces = { lat, lng, force ->
                                viewModel.loadNearbyPlaces(lat, lng, force)
                            },
                            onUpdateLocalAddress = { newAddr ->
                                onUpdateLocalAddress(newAddr)
                                viewModel.saveZoneSettings(
                                    displayName = profile?.displayName?.ifBlank { "NammaKuppai Resident" } ?: "NammaKuppai Resident",
                                    zone = activeZone,
                                    streetAddress = newAddr,
                                    remindersEnabled = profile?.remindersEnabled ?: true
                                )
                            },
                            onAddMissingDustbin = { binType, lat, lng, note, areaLabel, photoData, onDone ->
                                viewModel.addMissingDustbin(
                                    binType = binType,
                                    latitude = lat,
                                    longitude = lng,
                                    note = note,
                                    areaLabel = areaLabel,
                                    photoData = photoData,
                                    onSuccess = onDone
                                )
                            },
                            onReportOverflow = { place, overflowPhotoData, onDone ->
                                viewModel.reportDustbinOverflow(
                                    dustbinDocId = place.dustbinDocId,
                                    binName = place.name,
                                    binType = place.binType ?: com.example.model.DustbinType.MIXED,
                                    latitude = place.latitude,
                                    longitude = place.longitude,
                                    landmark = place.subtitle,
                                    overflowPhotoData = overflowPhotoData,
                                    onSuccess = onDone
                                )
                            },
                            activeVans = activeVans,
                            myDustbinRequests = myDustbinRequests,
                            onRateDustbin = { binId, stars ->
                                scope.launch {
                                    if (Firebase.auth.currentUser == null) {
                                        com.example.data.local.LocalCivicOpsStore.rateDustbin(context, binId, stars)
                                    } else {
                                        upgradesRepo.rateDustbin(
                                            binId = binId,
                                            userId = userId,
                                            userName = profile?.displayName?.ifBlank { "Citizen" } ?: "Citizen",
                                            stars = stars
                                        )
                                    }
                                }
                            },
                            onSubmitDustbinRequest = { street, binType, reason, lat, lon, photo, done ->
                                if (Firebase.auth.currentUser == null) {
                                    scope.launch {
                                        val res = com.example.data.local.LocalCivicOpsStore.submitDustbinRequest(
                                            context = context,
                                            userName = profile?.displayName?.ifBlank { "Citizen" } ?: "Citizen",
                                            zone = activeZone,
                                            streetOrWard = street,
                                            binType = binType,
                                            reason = reason,
                                            latitude = lat,
                                            longitude = lon,
                                            photoData = photo
                                        )
                                        if (res.isSuccess) {
                                            snackbarHostState.showSnackbar(appRes.getString(R.string.dustbin_request_saved_toast))
                                        }
                                        done()
                                    }
                                } else if (!offlineQueue.checkCurrentlyOnline()) {
                                    offlineQueue.enqueue(
                                        com.example.model.OfflineQueueItem(
                                            id = "dq_${System.currentTimeMillis()}",
                                            type = com.example.model.OfflineQueueType.DUSTBIN_REQUEST,
                                            location = street,
                                            description = reason,
                                            binType = binType.id,
                                            latitude = lat,
                                            longitude = lon,
                                            photoData = photo,
                                            neighborhoodZone = activeZone.id
                                        )
                                    )
                                    scope.launch { snackbarHostState.showSnackbar(appRes.getString(R.string.offline_saved_toast)) }
                                    done()
                                } else {
                                    scope.launch {
                                        val res = upgradesRepo.submitDustbinRequest(
                                            userId = userId,
                                            userName = profile?.displayName?.ifBlank { "Citizen" } ?: "Citizen",
                                            zone = activeZone,
                                            streetOrWard = street,
                                            binType = binType,
                                            reason = reason,
                                            latitude = lat,
                                            longitude = lon,
                                            photoData = photo
                                        )
                                        if (res.isSuccess) {
                                            snackbarHostState.showSnackbar(appRes.getString(R.string.dustbin_request_saved_toast))
                                        }
                                        done()
                                    }
                                }
                            },
                            onMissedPickupAlert = { lat, lon, area ->
                                val stamp = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
                                viewModel.createReport(
                                    issueType = ReportIssueType.MISSED_PICKUP,
                                    location = "$area (${String.format(Locale.US, "%.4f, %.4f", lat, lon)})",
                                    description = "Missed garbage van pickup reported at $stamp",
                                    severity = com.example.model.ReportSeverity.HIGH,
                                    anonymous = false,
                                    beforePhotoUri = "",
                                    photoData = "",
                                    voiceNoteData = "",
                                    voiceNoteDurationSec = 0,
                                    onSuccess = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(appRes.getString(R.string.missed_pickup_logged_toast))
                                        }
                                    }
                                )
                            },
                            onQuickReportDump = { selectedTab = AppTab.REPORT },
                            onQuickOpenWalkie = {
                                showLeaderboard = false
                                chatInitialTab = 2
                                showChat = true
                            },
                            modifier = contentModifier
                        )

                        AppTab.REPORT -> ReportsScreen(
                            defaultLocation = defaultAddress,
                            reportsState = reportsState,
                            dispatchReportsState = dispatchReportsState,
                            onSubmitReport = { issueType, location, description, severity, anonymous, beforePhotoUri, photoData, voiceNoteData, voiceNoteDurationSec, onComplete ->
                                viewModel.createReport(
                                    issueType = issueType,
                                    location = location,
                                    description = description,
                                    severity = severity,
                                    anonymous = anonymous,
                                    beforePhotoUri = beforePhotoUri,
                                    photoData = photoData,
                                    voiceNoteData = voiceNoteData,
                                    voiceNoteDurationSec = voiceNoteDurationSec,
                                    onSuccess = onComplete
                                )
                            },
                            onDeleteReport = { reportId -> viewModel.deleteReport(reportId) },
                            feedbackMap = reportFeedbackMap,
                            onSubmitReportFeedback = { reportId, satisfied, rating, reopenRequested ->
                                scope.launch {
                                    val res = if (Firebase.auth.currentUser == null) {
                                        com.example.data.local.LocalCivicOpsStore.submitReportFeedback(
                                            context = context,
                                            reportId = reportId,
                                            reopenRequested = reopenRequested
                                        )
                                    } else {
                                        upgradesRepo.submitReportFeedback(
                                            reportId = reportId,
                                            userId = userId,
                                            satisfied = satisfied,
                                            rating = rating,
                                            reopenRequested = reopenRequested,
                                            note = if (reopenRequested) "Citizen requested reopen" else "Verified clean"
                                        )
                                    }
                                    if (res.isSuccess) {
                                        snackbarHostState.showSnackbar(
                                            appRes.getString(
                                                if (reopenRequested) R.string.report_reopen_logged
                                                else R.string.report_verified_thanks
                                            )
                                        )
                                    }
                                }
                            },
                            modifier = contentModifier
                        )

                        AppTab.COMMUNITY -> CommunityFeedScreen(
                            currentUserId = userId,
                            isSupervisor = isSupervisor,
                            postsState = communityPostsState,
                            activeComments = activeComments,
                            leaderboardState = leaderboardState,
                            userDisplayName = profile?.displayName?.ifBlank { Firebase.auth.currentUser?.displayName.orEmpty() }
                                ?: Firebase.auth.currentUser?.displayName.orEmpty(),
                            userPhotoUrl = Firebase.auth.currentUser?.photoUrl?.toString().orEmpty(),
                            userWard = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
                            onOpenMessages = {
                                showLeaderboard = false
                                chatInitialTab = 2
                                showChat = true
                            },
                            onSelectPostForComments = { postId -> viewModel.selectPostForComments(postId) },
                            onCreatePost = { tag, caption, photoData, beforePhotoData, voiceData, voiceDur, customWard, role, photoUrl, onDone ->
                                viewModel.createCommunityPost(
                                    tag = tag,
                                    caption = caption,
                                    photoData = photoData,
                                    beforePhotoData = beforePhotoData,
                                    voiceNoteData = voiceData,
                                    voiceNoteDurationSec = voiceDur,
                                    customWardOrStreet = customWard,
                                    authorRole = role,
                                    authorPhotoUrl = photoUrl,
                                    onSuccess = onDone
                                )
                            },
                            onToggleAppreciate = { postId -> viewModel.toggleAppreciatePost(postId) },
                            onSharePost = { postId -> viewModel.shareCommunityPost(postId) },
                            onReportPost = { postId -> viewModel.reportCommunityPost(postId) },
                            onAddComment = { postId, text, voiceData, voiceDur, onDone ->
                                viewModel.addCommunityComment(
                                    postId = postId,
                                    text = text,
                                    voiceNoteData = voiceData,
                                    voiceNoteDurationSec = voiceDur,
                                    onSuccess = onDone
                                )
                            },
                            onDeletePost = { postId -> viewModel.deleteCommunityPost(postId) },
                            onOpenLeaderboard = { showLeaderboard = true },
                            modifier = contentModifier
                        )

                        AppTab.SELL_SCRAP -> SellScrapScreen(
                            defaultAddress = defaultAddress,
                            scrapRequestsState = scrapRequestsState,
                            scrapVerificationsState = scrapVerificationsState,
                            nearbyPlacesState = nearbyPlacesState,
                            onRefreshNearbyPlaces = { lat, lng, force ->
                                viewModel.loadNearbyPlaces(lat, lng, force)
                            },
                            onUpdateLocalAddress = { newAddr ->
                                onUpdateLocalAddress(newAddr)
                                viewModel.saveZoneSettings(
                                    displayName = profile?.displayName?.ifBlank { "NammaKuppai Resident" } ?: "NammaKuppai Resident",
                                    zone = activeZone,
                                    streetAddress = newAddr,
                                    remindersEnabled = profile?.remindersEnabled ?: true
                                )
                            },
                            onRequestPickup = { itemsSummary, bagSize, address, dealer, photoData, onComplete, onError ->
                                viewModel.createScrapPickupRequest(
                                    itemsSummary = itemsSummary,
                                    bagSize = bagSize,
                                    address = address,
                                    dealer = dealer,
                                    photoData = photoData,
                                    userName = profile?.displayName.orEmpty(),
                                    onSuccess = onComplete,
                                    onError = onError
                                )
                            },
                            modifier = contentModifier
                        )

                        AppTab.GUIDE -> RulesGuideScreen(
                            claimedCompostToday = claimedCompostToday,
                            onOpenSwachhWiki = { activeSidebarScreen = "SWACHH_WIKI" },
                            onClaimComposting = { photoData, note, onDone ->
                                if (!claimedCompostToday) {
                                    scope.launch {
                                        val res = if (Firebase.auth.currentUser == null) {
                                            com.example.data.local.LocalCivicOpsStore.submitCompostProof(
                                                context = context,
                                                photoData = photoData
                                            )
                                        } else {
                                            upgradesRepo.submitCompostProof(
                                                userId = userId,
                                                userName = profile?.displayName?.ifBlank { "Citizen" } ?: "Citizen",
                                                zone = activeZone,
                                                note = note,
                                                photoData = photoData
                                            )
                                        }
                                        if (res.isSuccess) {
                                            localCompostClaimed = true
                                            snackbarHostState.showSnackbar(appRes.getString(R.string.compost_verified_awarded_toast))
                                        } else {
                                            snackbarHostState.showSnackbar(appRes.getString(R.string.compost_photo_required_msg))
                                        }
                                        onDone()
                                    }
                                } else {
                                    onDone()
                                }
                            },
                            modifier = contentModifier
                        )
                    }
                }
                }
            }
        }
    }
    }

    if (showAiSheet) {
        NammaKuppaiAiSheet(
            onDismiss = { showAiSheet = false }
        )
    }

    if (showZoneSheet) {
        ZoneProfileSheet(
            profile = profile,
            fallbackAddress = defaultAddress,
            userEmail = userEmail,
            isSupervisor = isSupervisor,
            onDismiss = { showZoneSheet = false },
            onAuthSuccess = {
                scope.launch { snackbarHostState.showSnackbar(appRes.getString(R.string.drawer_cloud_synced)) }
            },
            onSave = { name, zone, address, reminders ->
                onUpdateLocalAddress(address)
                viewModel.saveZoneSettings(name, zone, address, reminders) {
                    showZoneSheet = false
                }
            },
            onSignOut = {
                showZoneSheet = false
                com.example.notifications.AlertMonitorService.stop(context)
                onSignOutStarted()
                scope.launch {
                    delay(800)
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = onSignOutFinished
                    )
                }
            }
        )
    }

    quickIssueTarget?.let { issueType ->
        CivicQuickIssueSheet(
            issueType = issueType,
            defaultLocation = defaultAddress.ifBlank { lStr(activeZone.labelRes) },
            onDismiss = { quickIssueTarget = null },
            onSubmit = { loc, note ->
                viewModel.submitCivicQuickIssue(
                    issueType = issueType,
                    location = loc,
                    note = note,
                    reporterName = profile?.displayName?.ifBlank { "NammaKuppai Citizen" } ?: "NammaKuppai Citizen",
                    zone = activeZone,
                    onSuccess = { quickIssueTarget = null }
                )
            }
        )
    }

    if (showEmergencyDialog) {
        EmergencyContactsDialog(onDismiss = { showEmergencyDialog = false })
    }

    if (showWardAlertsSheet) {
        WardAlertsSheet(
            broadcastsState = wardBroadcastsState,
            onDismiss = { showWardAlertsSheet = false }
        )
    }

    if (showOnboardingTour) {
        com.example.ui.OnboardingTourDialog(
            onFinish = {
                com.example.ui.OnboardingTourStore.markCompleted(context)
                showOnboardingTour = false
            }
        )
    }

    com.example.ui.ActiveCallDialog(
        state = callUiState,
        callManager = callManager,
        onEndCall = { callManager.endCall() }
    )
}

@Composable
private fun DrawerCivicTile(
    icon: ImageVector,
    label: String,
    helpText: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 68.dp)
            .longPressHelp(helpText)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp
                ),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
