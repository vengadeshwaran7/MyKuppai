package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.admin.NammaKuppaiAdminTheme
import com.example.admin.SupervisorDashboardScaffold
import com.example.data.CollectorAttendanceRepository
import com.example.data.GreenBinRepository
import com.example.data.local.LOCAL_CITIZEN_USER_ID
import com.example.data.local.LocalCivicOpsStore
import com.example.data.local.LocalSuperAppStore
import com.example.model.AttendanceStatus
import com.example.model.CreditListingType
import com.example.model.NeighborhoodZone
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.ScrapBagSize
import com.example.model.ScrapDealer
import com.example.model.ScrapVerificationStatus
import com.example.ui.GreenBinViewModel
import com.example.ui.LoginScreen
import com.example.ui.LongPressHelpHost
import com.example.ui.UiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.buildLocalizedResources
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalOpsAndAdminRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("test-nammakuppai")
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setApiKey("AIzaSyTestKeyForRobolectric123456789")
                    .build()
            )
        }
        LocalCivicOpsStore.resetForTesting(context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun localCivicOpsStore_seedsDataAndSupportsEndToEndCitizenAndAdminFlows() {
        val initial = LocalCivicOpsStore.ensureLoaded(context)
        assertTrue(initial.collectors.isNotEmpty())
        assertTrue(initial.bigBusinesses.isNotEmpty())
        assertTrue(initial.gcListings.isNotEmpty())
        assertTrue(initial.dispatchReports.isNotEmpty())
        assertTrue(initial.publicDustbins.isNotEmpty())

        // Citizen creates a report -> syncs to dispatchReports & worker tasks
        val reportRes = LocalCivicOpsStore.createReport(
            context = context,
            issueType = ReportIssueType.OVERFLOWING_BIN,
            location = "12th Main Road, Anna Nagar",
            description = "Bin overflowing after morning market",
            severity = ReportSeverity.HIGH,
            anonymous = false,
            beforePhotoUri = "",
            photoData = "",
            voiceNoteData = "",
            voiceNoteDurationSec = 0,
            reporterName = "Karthik",
            neighborhoodZone = NeighborhoodZone.CHENNAI_CENTRAL
        )
        assertTrue(reportRes.isSuccess)
        val afterReport = LocalCivicOpsStore.state.value
        assertTrue(afterReport.reports.any { it.location == "12th Main Road, Anna Nagar" })
        assertTrue(afterReport.dispatchReports.any { it.location == "12th Main Road, Anna Nagar" })
        val superState = LocalSuperAppStore.ensureLoaded(context)
        assertTrue(superState.tasks.any { it.location == "12th Main Road, Anna Nagar" })

        // Citizen submits scrap pickup + photo -> Admin approves -> +15 eco points
        val fakePhoto = "data:image/jpeg;base64," + "A".repeat(120)
        val scrapRes = LocalCivicOpsStore.submitScrapPickupAndVerification(
            context = context,
            userName = "Karthik",
            itemsSummary = "Cardboard & Copper",
            bagSize = ScrapBagSize.MEDIUM,
            address = "12th Main Road",
            dealer = ScrapDealer(
                id = "dlr_1",
                name = "Sri Murugan Scrap",
                areaLabel = "Anna Nagar East",
                phone = "9876543210",
                whatsappDigits = "919876543210",
                acceptsLabel = "Cardboard, Metal",
                distanceMeters = 450.0
            ),
            photoData = fakePhoto
        )
        assertTrue(scrapRes.isSuccess)
        val pendingVerif = LocalCivicOpsStore.state.value.scrapVerifications.first {
            it.itemsSummary == "Cardboard & Copper"
        }
        val ptsBefore = LocalCivicOpsStore.state.value.wasteLogs.sumOf { it.ecoPoints }
        val reviewRes = LocalCivicOpsStore.reviewScrapVerification(
            context = context,
            request = pendingVerif,
            approved = true,
            adminNote = "Verified bundle weight"
        )
        assertTrue(reviewRes.isSuccess)
        val afterReview = LocalCivicOpsStore.state.value
        val updatedVerif = afterReview.scrapVerifications.first { it.id == pendingVerif.id }
        assertEquals(ScrapVerificationStatus.VERIFIED.id, updatedVerif.status)
        assertEquals(ptsBefore + 15L, afterReview.wasteLogs.sumOf { it.ecoPoints })

        // Green Credit listing & Admin corporate trade settlement
        val sellRes = LocalCivicOpsStore.createGreenCreditListing(
            context = context,
            listingType = CreditListingType.SELL,
            creatorId = LOCAL_CITIZEN_USER_ID,
            creatorName = "Karthik",
            isBusiness = false,
            businessId = "",
            businessName = "",
            zone = NeighborhoodZone.CHENNAI_CENTRAL,
            creditsAmount = 10,
            pricePerCreditInr = 25.0,
            note = "Clean segregation bonus credits"
        )
        assertTrue(sellRes.isSuccess)
        val listingId = sellRes.getOrThrow()
        val listing = LocalCivicOpsStore.state.value.gcListings.first { it.id == listingId }
        val targetBiz = LocalCivicOpsStore.state.value.bigBusinesses.first()
        val tradeRes = LocalCivicOpsStore.acceptGreenCreditListing(
            context = context,
            listing = listing,
            actorId = "local_supervisor",
            actorName = "Sanitary Supervisor",
            asAdminForBusiness = targetBiz
        )
        assertTrue(tradeRes.isSuccess)
        assertTrue(LocalCivicOpsStore.state.value.gcTrades.any { it.listingId == listingId })

        // Collector attendance mark
        val collector = LocalCivicOpsStore.state.value.collectors.first()
        val today = CollectorAttendanceRepository.todayDateKey()
        val attRes = LocalCivicOpsStore.markAttendance(
            context = context,
            collector = collector,
            dateKey = today,
            status = AttendanceStatus.PRESENT,
            note = "Morning shift on time",
            markedByName = "Supervisor"
        )
        assertTrue(attRes.isSuccess)
        val att = LocalCivicOpsStore.state.value.attendanceByDate[today].orEmpty()
        assertEquals(AttendanceStatus.PRESENT.id, att.first { it.collectorId == collector.id }.status)

        // Dispatch report staff assignment
        val targetReport = LocalCivicOpsStore.state.value.dispatchReports.first()
        val assignRes = LocalCivicOpsStore.updateReportDispatch(
            context = context,
            report = targetReport,
            status = ReportStatus.IN_PROGRESS,
            resolutionNote = "Dispatched crew",
            staffName = collector.name
        )
        assertTrue(assignRes.isSuccess)
        val assignedReport = LocalCivicOpsStore.state.value.dispatchReports.first { it.id == targetReport.id }
        assertEquals(collector.name, assignedReport.assignedToName)
        assertEquals(ReportStatus.IN_PROGRESS.id, assignedReport.status)
    }

    @Test
    fun greenBinViewModel_localCitizen_emitsSuccessInsteadOfHangingLoading() = runTest {
        val vm = GreenBinViewModel(
            userId = LOCAL_CITIZEN_USER_ID,
            repository = GreenBinRepository(context),
            appContext = context
        )

        val profSuccess = vm.profileState.filterIsInstance<UiState.Success<*>>().first()
        val repSuccess = vm.reportsState.filterIsInstance<UiState.Success<List<*>>>().first()
        val logsSuccess = vm.wasteLogsState.filterIsInstance<UiState.Success<List<*>>>().first()
        val postsSuccess = vm.communityPostsState.filterIsInstance<UiState.Success<List<*>>>().first()
        val leaderSuccess = vm.leaderboardState.filterIsInstance<UiState.Success<List<*>>>().first()
        val redempSuccess = vm.myRedemptionsState.filterIsInstance<UiState.Success<List<*>>>().first()

        assertTrue(profSuccess.data != null)
        assertTrue(repSuccess.data.isNotEmpty())
        assertTrue(logsSuccess.data.isNotEmpty())
        assertTrue(postsSuccess.data.isNotEmpty())
        assertTrue(leaderSuccess.data.isNotEmpty())
        assertTrue(redempSuccess.data.isNotEmpty())

        val initialCount = repSuccess.data.size
        var callbackCalled = false
        vm.createReport(
            issueType = ReportIssueType.GARBAGE_BURNING,
            location = "15th Cross Street, Adyar",
            description = "Dry leaves burning near corner",
            severity = ReportSeverity.HIGH,
            anonymous = false,
            beforePhotoUri = "",
            photoData = "",
            voiceNoteData = "",
            voiceNoteDurationSec = 0,
            onSuccess = { callbackCalled = true }
        )

        assertTrue(callbackCalled)
        val updatedReports = vm.reportsState.filterIsInstance<UiState.Success<List<*>>>()
            .first { it.data.size == initialCount + 1 }
        assertEquals(initialCount + 1, updatedReports.data.size)
    }

    @Test
    fun loginScreen_showsProminentGoogleSignInAndRoleCards() {
        val lang = AppLanguage.ENGLISH
        val res = buildLocalizedResources(context, lang)

        composeRule.setContent {
            NammaKuppaiAdminTheme {
                CompositionLocalProvider(
                    LocalAppResources provides res,
                    LocalAppLanguage provides lang
                ) {
                    LongPressHelpHost {
                        LoginScreen(
                            currentLanguage = lang,
                            onOpenLanguagePicker = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_google_card").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("role_card_citizen").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("role_card_worker").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("role_card_admin").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun supervisorDashboardScaffold_signedOut_showsHubAll10TabsAndSignIn() {
        val lang = AppLanguage.ENGLISH
        val res = buildLocalizedResources(context, lang)

        composeRule.setContent {
            NammaKuppaiAdminTheme {
                CompositionLocalProvider(
                    LocalAppResources provides res,
                    LocalAppLanguage provides lang
                ) {
                    LongPressHelpHost {
                        SupervisorDashboardScaffold(
                            user = null,
                            languageBadge = lang.badge,
                            launchHighlightReportId = null,
                            onConsumeLaunchTarget = {},
                            onOpenLanguagePicker = {},
                            onReplayBranding = {},
                            onSwitchRole = {},
                            onSignOut = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_topbar_title").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_topbar_signin_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_fab_send_alert").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_overview").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_hub_google_sign_in_button").assertIsDisplayed()

        // Hub tile quick navigation to Big Businesses & Green Credits
        composeRule.onNodeWithTag("admin_hub_screen").performScrollToNode(hasTestTag("admin_hub_tile_businesses"))
        composeRule.onNodeWithTag("admin_hub_tile_businesses").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Scrollable tab bar still allows jumping across all restored features
        composeRule.onNodeWithTag("admin_tab_collectors").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("admin_tab_workers").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("admin_tab_reports").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("admin_tab_dustbins").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_chats").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_rewards").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_state_kpi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_command").performScrollTo().assertIsDisplayed()
    }
}
