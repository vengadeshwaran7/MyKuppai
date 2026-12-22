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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.NeighborhoodZone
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
            MyKuppaiAdminTheme {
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
                    when {
                        signedInUser == null -> {
                            SupervisorAuthScreen(
                                languageBadge = currentLanguage.badge,
                                onOpenLanguagePicker = { showLanguagePicker = true },
                                onReplayBranding = { showBrandSplash = true },
                                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                            )
                        }
                        !isHeadAdminUser(signedInUser) -> {
                            SupervisorAccessDeniedScreen(
                                email = signedInUser.email.orEmpty(),
                                onSwitchCitizen = {
                                    context.startActivity(
                                        Intent(context, com.example.MainActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupervisorAuthScreen(
    languageBadge: String,
    onOpenLanguagePicker: () -> Unit,
    onReplayBranding: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(
                        onClick = onOpenLanguagePicker,
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_language))
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = languageBadge,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(AdminNavyPrimary, AdminEmeraldOps)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_admin_splash_logo_1797569116765),
                        contentDescription = lStr(R.string.admin_brand_logo_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                TextButton(
                    onClick = onReplayBranding,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("admin_replay_brand_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(SmallButtonDefaults.IconSize),
                        tint = AdminEmeraldOps
                    )
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_replay_branding),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = lStr(R.string.supervisor_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = lStr(R.string.admin_auth_headline),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = lStr(R.string.admin_auth_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SupervisorFeatureRow(Icons.Rounded.ReportProblem, lStr(R.string.admin_pill_report_triage))
                        SupervisorFeatureRow(Icons.Rounded.Campaign, lStr(R.string.admin_pill_ward_broadcast))
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminNavyPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.toast_action_google_signin))
                            .testTag("admin_google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                            Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                            Text(
                                text = lStr(R.string.action_continue_google),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(context, com.example.MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.toast_action_open_citizen))
                            .testTag("admin_switch_citizen_button")
                    ) {
                        Icon(Icons.Rounded.Recycling, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.action_switch_citizen_app),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupervisorFeatureRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = AdminEmeraldOps, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupervisorDashboardScaffold(
    user: FirebaseUser,
    languageBadge: String,
    launchHighlightReportId: String?,
    launchOpenChats: Boolean = false,
    launchChatThreadId: String? = null,
    launchCallRoomId: String? = null,
    launchCallAction: String? = null,
    onConsumeLaunchTarget: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onReplayBranding: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val opsViewModel: AdminOpsViewModel = viewModel(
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

    val reportsState by opsViewModel.reportsState.collectAsStateWithLifecycle()
    val sortMode by opsViewModel.sortMode.collectAsStateWithLifecycle()
    val highPriorityOpenReports by opsViewModel.highPriorityOpenReports.collectAsStateWithLifecycle()
    val broadcastsState by opsViewModel.broadcastsState.collectAsStateWithLifecycle()
    val communityPostsState by opsViewModel.communityPostsState.collectAsStateWithLifecycle()
    val dustbinsState by opsViewModel.dustbinsState.collectAsStateWithLifecycle()
    val overflowingDustbinsCount by opsViewModel.overflowingDustbinsCount.collectAsStateWithLifecycle()
    val chatThreadsState by opsViewModel.chatThreadsState.collectAsStateWithLifecycle()
    val chatReportsState by opsViewModel.chatReportsState.collectAsStateWithLifecycle()
    val chatBansState by opsViewModel.chatBansState.collectAsStateWithLifecycle()
    val chatAttentionCount by opsViewModel.chatAttentionCount.collectAsStateWithLifecycle()
    val selectedChatThreadId by opsViewModel.selectedChatThreadId.collectAsStateWithLifecycle()
    val selectedChatMessagesState by opsViewModel.selectedChatMessagesState.collectAsStateWithLifecycle()
    val redemptionsState by opsViewModel.redemptionsState.collectAsStateWithLifecycle()
    val pendingRedemptionsCount by opsViewModel.pendingRedemptionsCount.collectAsStateWithLifecycle()
    val feedback by opsViewModel.feedback.collectAsStateWithLifecycle()
    var activeTabIndex by rememberSaveable { mutableIntStateOf(0) }

    val activeFcmBanner by AdminHighPriorityAlertCoordinator.activeBanner.collectAsStateWithLifecycle()
    val fcmToken by AdminHighPriorityAlertCoordinator.fcmToken.collectAsStateWithLifecycle()
    val topicSubscribed by AdminHighPriorityAlertCoordinator.topicSubscribed.collectAsStateWithLifecycle()

    val appRes = LocalAppResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback, appRes) {
        feedback?.let {
            val msg = it.messageRes?.let { res -> appRes.getString(res) } ?: it.rawError.orEmpty()
            if (msg.isNotBlank()) snackbarHostState.showSnackbar(msg)
            opsViewModel.clearFeedback()
        }
    }

    var highlightedReportId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(launchHighlightReportId, launchOpenChats, launchChatThreadId) {
        if (!launchHighlightReportId.isNullOrBlank()) {
            activeTabIndex = 0
            highlightedReportId = launchHighlightReportId
            onConsumeLaunchTarget()
        } else if (launchOpenChats) {
            activeTabIndex = 2
            if (!launchChatThreadId.isNullOrBlank()) {
                opsViewModel.selectChatThread(launchChatThreadId)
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
    val wardSchedule by opsViewModel.wardScheduleState.collectAsStateWithLifecycle()
    val appPublicSettings by opsViewModel.appPublicSettingsState.collectAsStateWithLifecycle()
    val communityOfficialsState by opsViewModel.communityOfficialsState.collectAsStateWithLifecycle()
    val scrapVerificationsState by opsViewModel.scrapVerificationsState.collectAsStateWithLifecycle()
    val pendingScrapVerifCount by opsViewModel.pendingScrapVerifCount.collectAsStateWithLifecycle()
    val wasteLogsState by opsViewModel.wasteLogsState.collectAsStateWithLifecycle()
    val standingsState by opsViewModel.standingsState.collectAsStateWithLifecycle()
    val userZones by opsViewModel.userZonesState.collectAsStateWithLifecycle()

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
    var allCollectors by remember { mutableStateOf<List<com.example.model.GarbageCollector>>(emptyList()) }
    var selectedAttendanceDate by rememberSaveable {
        mutableStateOf(com.example.data.CollectorAttendanceRepository.todayDateKey())
    }
    var attendanceRecords by remember { mutableStateOf<List<com.example.model.CollectorAttendanceRecord>>(emptyList()) }
    val requestCallPermissions = com.example.ui.rememberCallPermissionLauncher(
        onReady = { type ->
            val pending = pendingOutgoingCall
            val acceptRoom = pendingAcceptRoom ?: incomingCallRoom
            if (pending != null) {
                pendingOutgoingCall = null
                pendingAcceptRoom = null
                callManager.startOutgoingCall(
                    callerName = user.displayName?.takeIf { it.isNotBlank() } ?: "Sanitary Supervisor",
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
    LaunchedEffect(launchCallRoomId, launchCallAction) {
        val roomId = launchCallRoomId ?: return@LaunchedEffect
        val action = launchCallAction
        onConsumeLaunchTarget()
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

    var dustbinRequests by remember { mutableStateOf<List<com.example.model.DustbinRequest>>(emptyList()) }
    var nationalDirectives by remember { mutableStateOf<List<com.example.model.NationalDirective>>(emptyList()) }
    LaunchedEffect(user.uid) {
        launch { upgradesRepo.observeDustbinRequests(forUserId = null).collect { dustbinRequests = it } }
        launch { upgradesRepo.observeNationalDirectives().collect { nationalDirectives = it } }
        launch { callSignalingRepo.observeIncomingCalls(user.uid, isAdmin = true).collect { incomingCallRoom = it } }
        launch { collectorRepo.observeCollectors().collect { allCollectors = it } }
    }
    LaunchedEffect(user.uid, selectedAttendanceDate) {
        collectorRepo.observeAttendanceForDate(selectedAttendanceDate).collect { attendanceRecords = it }
    }
    val allReportsList = (reportsState as? UiState.Success)?.data.orEmpty()
    val allDustbinsList = (dustbinsState as? UiState.Success)?.data.orEmpty()
    val allStandingsList = (standingsState as? UiState.Success)?.data.orEmpty()
    val predictedHotspots = remember(allReportsList) {
        com.example.ai.SwachhAiEngine.predictHotspots(allReportsList)
    }

    // Dismissible in-app top chat notification banner for Admin
    var lastSeenAdminUnread by rememberSaveable(user.uid) { mutableIntStateOf(0) }
    var showAdminChatBanner by remember { mutableStateOf(false) }
    LaunchedEffect(chatAttentionCount, activeTabIndex) {
        if (activeTabIndex == 2) {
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
    var askedNotificationPermission by rememberSaveable(user.uid) { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || AdminHighPriorityAlertCoordinator.hasNotificationPermission(context)
        if (hasNotificationPermission) {
            com.example.notifications.AlertMonitorService.start(context)
        }
    }

    val defaultZone = NeighborhoodZone.CHENNAI_CENTRAL
    LaunchedEffect(defaultZone) {
        AdminHighPriorityAlertCoordinator.syncFcmSubscriptions(context, defaultZone)
        com.example.notifications.CallNotificationHelper.ensureChannel(context)
        if (hasNotificationPermission) {
            com.example.notifications.AlertMonitorService.start(context)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationPermission) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(reportsState, highPriorityOpenReports) {
        opsViewModel.checkAndDispatchHighPriorityAlert(context, highPriorityOpenReports)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTabIndex != 2) {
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
                            text = lStr(R.string.supervisor_subtitle, opsViewModel.userEmail),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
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
                                    context.startActivity(
                                        Intent(context, com.example.MainActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                },
                                modifier = Modifier.testTag("admin_switch_to_citizen_button")
                            )
                            HorizontalDivider()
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
                    highlightedReportId = reportId.takeIf { it.isNotBlank() }
                    opsViewModel.dismissActiveHighPriorityBanner()
                },
                onDismiss = { opsViewModel.dismissActiveHighPriorityBanner() }
            )

            if (showAdminChatBanner) {
                androidx.compose.material3.Surface(
                    onClick = {
                        showAdminChatBanner = false
                        activeTabIndex = 2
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

            androidx.compose.material3.PrimaryScrollableTabRow(
                selectedTabIndex = activeTabIndex,
                edgePadding = 8.dp,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = AdminNavyPrimary
            ) {
                Tab(
                    selected = activeTabIndex == 0,
                    onClick = { activeTabIndex = 0 },
                    text = {
                        Text(
                            text = lStr(R.string.admin_tab_reports),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (activeTabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_reports")
                )
                Tab(
                    selected = activeTabIndex == 1,
                    onClick = { activeTabIndex = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = lStr(R.string.admin_tab_dustbins),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeTabIndex == 1) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (overflowingDustbinsCount > 0) {
                                Badge(
                                    containerColor = AdminCrimsonUrgent,
                                    contentColor = Color.White
                                ) {
                                    Text("$overflowingDustbinsCount")
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("admin_tab_dustbins")
                )
                Tab(
                    selected = activeTabIndex == 2,
                    onClick = { activeTabIndex = 2 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = lStr(R.string.admin_tab_chats),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeTabIndex == 2) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (chatAttentionCount > 0) {
                                Badge(
                                    containerColor = AdminCrimsonUrgent,
                                    contentColor = Color.White
                                ) {
                                    Text("$chatAttentionCount")
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("admin_tab_chats")
                )
                Tab(
                    selected = activeTabIndex == 3,
                    onClick = { activeTabIndex = 3 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = lStr(R.string.admin_tab_rewards),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeTabIndex == 3) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (pendingRedemptionsCount > 0) {
                                Badge(
                                    containerColor = AdminCrimsonUrgent,
                                    contentColor = Color.White
                                ) {
                                    Text("$pendingRedemptionsCount")
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("admin_tab_rewards")
                )
                Tab(
                    selected = activeTabIndex == 4,
                    onClick = { activeTabIndex = 4 },
                    text = {
                        Text(
                            text = lStr(R.string.admin_tab_state_kpi),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (activeTabIndex == 4) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_state_kpi")
                )
                Tab(
                    selected = activeTabIndex == 5,
                    onClick = { activeTabIndex = 5 },
                    text = {
                        Text(
                            text = lStr(R.string.admin_tab_command),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (activeTabIndex == 5) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_command")
                )
                Tab(
                    selected = activeTabIndex == 6,
                    onClick = { activeTabIndex = 6 },
                    text = {
                        val activeColCount = allCollectors.count { it.active }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = lStr(R.string.admin_tab_collectors),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeTabIndex == 6) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeColCount > 0) {
                                Badge(
                                    containerColor = AdminEmeraldOps,
                                    contentColor = Color.White
                                ) {
                                    Text("$activeColCount")
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("admin_tab_collectors")
                )
            }

            when (activeTabIndex) {
                0 -> AdminReportsScreen(
                    reportsState = reportsState,
                    sortMode = sortMode,
                    onSortModeChange = { opsViewModel.setSortMode(it) },
                    highlightedReportId = highlightedReportId,
                    onClearHighlight = { highlightedReportId = null },
                    onUpdateReport = { report, status, note ->
                        opsViewModel.updateReportDispatch(report, status, note)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                1 -> AdminDustbinsScreen(
                    dustbinsState = dustbinsState,
                    onAddOfficialDustbin = { binType, lat, lng, note, areaLabel, photoData, onDone ->
                        opsViewModel.addOfficialDustbin(
                            binType = binType,
                            latitude = lat,
                            longitude = lng,
                            note = note,
                            areaLabel = areaLabel,
                            photoData = photoData,
                            onSuccess = onDone
                        )
                    },
                    onMarkResolved = { binId -> opsViewModel.markDustbinResolved(binId) },
                    onDeleteDustbin = { binId -> opsViewModel.deletePublicDustbin(binId) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                2 -> AdminChatScreen(
                    adminUserId = user.uid,
                    adminDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Sanitary Supervisor",
                    adminZoneId = "ALL",
                    threadsState = chatThreadsState,
                    reportsState = chatReportsState,
                    bansState = chatBansState,
                    selectedThreadId = selectedChatThreadId,
                    selectedMessagesState = selectedChatMessagesState,
                    onSelectThread = { opsViewModel.selectChatThread(it) },
                    onSendAdminMessage = { threadId, threadType, msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone ->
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
                    },
                    onToggleThreadLock = { threadId, locked -> opsViewModel.setThreadLocked(threadId, locked) },
                    onDeleteMessage = { threadId, msgId -> opsViewModel.deleteAnyChatMessage(threadId, msgId) },
                    onDeleteThread = { threadId -> opsViewModel.deleteChatThread(threadId) },
                    onResolveReport = { report, removeMessage -> opsViewModel.resolveChatReport(report, removeMessage) },
                    onSetUserBanned = { targetUid, name, reason, banned -> opsViewModel.setUserChatBanned(targetUid, name, reason, banned) },
                    onStartCall = { calleeId, calleeName, callType ->
                        pendingOutgoingCall = Triple(calleeId, calleeName, callType)
                        requestCallPermissions(callType)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                3 -> AdminRewardsScreen(
                    redemptionsState = redemptionsState,
                    onUpdateStatus = { redemptionId, status, note ->
                        opsViewModel.updateRedemptionStatus(redemptionId, status, note)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                4 -> AdminStateDashboardScreen(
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
                5 -> SwachhCommandCenterScreen(
                    reports = allReportsList,
                    dustbins = allDustbinsList,
                    standings = allStandingsList,
                    dustbinRequests = dustbinRequests,
                    directives = nationalDirectives,
                    hotspots = predictedHotspots,
                    currentZone = defaultZone,
                    onUpdateDustbinRequestStatus = { reqId, status, note ->
                        scope.launch {
                            upgradesRepo.updateDustbinRequestStatus(reqId, status, note)
                        }
                    },
                    onBroadcastVanLocation = { lat, lon, active, isDemo, ppe, label ->
                        scope.launch {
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
                        }
                    },
                    onPublishDirective = { tier, type, stateName, title, message ->
                        scope.launch {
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
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                else -> CollectorsAttendanceScreen(
                    collectors = allCollectors,
                    attendanceRecords = attendanceRecords,
                    selectedDateKey = selectedAttendanceDate,
                    onDateKeyChange = { selectedAttendanceDate = it },
                    onSaveCollector = { existingId, name, code, phone, zone, ward, role, shift, active ->
                        scope.launch {
                            val res = collectorRepo.saveCollector(existingId, name, code, phone, zone, ward, role, shift, active)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar(appRes.getString(R.string.collectors_saved_toast))
                            } else {
                                snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "Save failed")
                            }
                        }
                    },
                    onDeleteCollector = { id ->
                        scope.launch { collectorRepo.deleteCollector(id) }
                    },
                    onMarkAttendance = { collector, status, note ->
                        scope.launch {
                            val res = collectorRepo.markAttendance(
                                collector = collector,
                                dateKey = selectedAttendanceDate,
                                status = status,
                                note = note,
                                markedByName = user.displayName?.takeIf { it.isNotBlank() } ?: "Supervisor"
                            )
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar(appRes.getString(R.string.attendance_saved_toast))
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
                opsViewModel.publishBroadcast(zone, title, msg, prio, done)
            },
            onDeleteBroadcast = { opsViewModel.deleteBroadcast(it) },
            onDismiss = { showAlertSheet = false }
        )
    }

    if (showCommunityModSheet) {
        AdminCommunityModerationSheet(
            postsState = communityPostsState,
            onDeletePost = { opsViewModel.deleteCommunityPost(it) },
            onDismiss = { showCommunityModSheet = false }
        )
    }

    if (showScheduleSheet) {
        AdminWardScheduleSheet(
            zone = defaultZone,
            currentSchedule = wardSchedule,
            onSaveSchedule = { zone, window, map, note, done ->
                opsViewModel.saveWardSchedule(zone, window, map, note, done)
            },
            onDismiss = { showScheduleSheet = false }
        )
    }

    if (showAppSettingsSheet) {
        AdminAppSettingsSheet(
            currentSettings = appPublicSettings,
            onSave = { upi, payee, email, org, done ->
                opsViewModel.saveAppPublicSettings(upi, payee, email, org, done)
            },
            onDismiss = { showAppSettingsSheet = false }
        )
    }

    if (showOfficialsModSheet) {
        AdminOfficialsModerationSheet(
            officialsState = communityOfficialsState,
            onToggleVerify = { id, verified -> opsViewModel.setOfficialVerified(id, verified) },
            onDelete = { id -> opsViewModel.deleteOfficialContact(id) },
            onDismiss = { showOfficialsModSheet = false }
        )
    }

    if (showScrapVerifSheet) {
        AdminScrapVerificationSheet(
            verificationsState = scrapVerificationsState,
            onReview = { request, approved, note ->
                opsViewModel.reviewScrapVerification(request, approved, note)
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
                highlightedReportId = report.id
                AdminHighPriorityAlertCoordinator.restoreBannerFromReport(report)
            },
            onTokenCopied = {
                scope.launch {
                    snackbarHostState.showSnackbar(appRes.getString(R.string.fcm_token_copied))
                }
            },
            onDismiss = { showFcmSheet = false }
        )
    }
}
