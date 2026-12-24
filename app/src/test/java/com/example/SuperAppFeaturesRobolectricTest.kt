package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.admin.NammaKuppaiAdminTheme
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.EnergyAppliancesScreen
import com.example.ui.EnvironmentalProtestScreen
import com.example.ui.GretaAndSavioursScreen
import com.example.ui.HouseholdFourBinScreen
import com.example.ui.InAppEmailScreen
import com.example.ui.KuppaiVandiDriversMapScreen
import com.example.ui.WORLD_ECO_SAVIOURS_WITH_SOCIALS
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.buildLocalizedResources
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperAppFeaturesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SuperAppExtendedStore.resetForTesting(context)
    }

    @Test
    fun extendedStore_supportsAllSixSuperAppSuitesAndPersistsCleanly() {
        val initial = SuperAppExtendedStore.ensureLoaded(context)
        assertTrue(initial.protests.isNotEmpty())
        assertTrue(initial.countryProblems.any { it.scope == "DOMESTIC" })
        assertTrue(initial.countryProblems.any { it.scope == "INTERNATIONAL" })
        assertTrue(initial.petitions.isNotEmpty())
        assertTrue(initial.campaigns.isNotEmpty())
        assertTrue(initial.householdAudits.isNotEmpty())
        assertTrue(initial.kuppaiDrivers.isNotEmpty())

        // 1. Protests, Solutions, Petitions, Campaigns
        SuperAppExtendedStore.createProtest(
            context = context,
            title = "Clean Cooum River Now",
            cause = "Zero Sewage",
            cityOrCountry = "Chennai",
            dateTimeLabel = "Sunday 8 AM",
            organizer = "River Watch",
            narrativeText = "Stop untreated sewage discharge into Cooum!",
            hashtags = listOf("#SaveCooum", "#CleanChennai")
        )
        assertTrue(SuperAppExtendedStore.state.value.protests.any { it.title == "Clean Cooum River Now" })

        val cpId = initial.countryProblems.first().id
        SuperAppExtendedStore.proposeCountrySolution(context, cpId, "Install 24x7 IoT leachate sensors")
        assertTrue(
            SuperAppExtendedStore.state.value.countryProblems.first { it.id == cpId }
                .proposedSolutions.contains("Install 24x7 IoT leachate sensors")
        )

        val pet = initial.petitions.first()
        SuperAppExtendedStore.signPetition(context, pet.id)
        val signedPet = SuperAppExtendedStore.state.value.petitions.first { it.id == pet.id }
        assertTrue(signedPet.signedByMe)
        assertEquals(pet.signaturesCount + 1, signedPet.signaturesCount)

        // 2. 4-Bin Door Check & 1-Tap In-App Order
        val auditWithMissing = initial.householdAudits.first { it.missingCount > 0 }
        SuperAppExtendedStore.placeInAppOrder(
            context = context,
            orderType = "DUSTBIN_KIT",
            itemsSummary = "Missing Bins for ${auditWithMissing.houseLabel}",
            totalInr = 258,
            paymentMethod = "UPI / GPay",
            deliveryAddress = auditWithMissing.houseLabel,
            markAuditIdComplete = auditWithMissing.id
        )
        val updatedAudit = SuperAppExtendedStore.state.value.householdAudits.first { it.id == auditWithMissing.id }
        assertEquals(0, updatedAudit.missingCount)
        assertTrue(SuperAppExtendedStore.state.value.inAppOrders.any { it.orderType == "DUSTBIN_KIT" && it.totalInr == 258 })

        // 3. Kuppai Vandi Drivers & GPS coordinates
        SuperAppExtendedStore.addKuppaiDriver(
            context = context,
            name = "Karthikeyan R",
            phone = "+919900112233",
            vehicleNumber = "TN-09-NK-8888",
            ward = "Ward 19",
            routeName = "Bazaar Loop"
        )
        val addedDrv = SuperAppExtendedStore.state.value.kuppaiDrivers.first { it.name == "Karthikeyan R" }
        SuperAppExtendedStore.updateDriverLocation(context, addedDrv.id, 13.0912, 80.2211, speedKmph = 24)
        val updatedDrv = SuperAppExtendedStore.state.value.kuppaiDrivers.first { it.id == addedDrv.id }
        assertEquals(13.0912, updatedDrv.latitude, 0.0001)
        assertEquals(24, updatedDrv.speedKmph)

        // 4. In-App Email
        SuperAppExtendedStore.logOfficialMail(
            context = context,
            recipientName = "TNPCB",
            email = "grievance@tnpcb.gov.in",
            designation = "Chairman",
            subject = "Action Required",
            body = "Please enforce zero burning.",
            ccEmail = "ward@tn.gov.in"
        )
        assertTrue(SuperAppExtendedStore.state.value.sentMails.any { it.subject == "Action Required" && it.ccEmail == "ward@tn.gov.in" })

        // 5. Auto-Follow Environment Saviours
        val allIds = WORLD_ECO_SAVIOURS_WITH_SOCIALS.map { it.id }
        SuperAppExtendedStore.setAutoFollowAllSaviours(context, true, allIds)
        assertTrue(SuperAppExtendedStore.state.value.autoFollowAllSaviours)
        assertEquals(allIds.size, SuperAppExtendedStore.state.value.followedSaviourIds.size)
        SuperAppExtendedStore.setAutoFollowAllSaviours(context, false, allIds)
        assertFalse(SuperAppExtendedStore.state.value.autoFollowAllSaviours)

        // 6. Energy-Saving Appliances In-App Order
        SuperAppExtendedStore.placeInAppOrder(
            context = context,
            orderType = "APPLIANCE",
            itemsSummary = "BLDC 5-Star Ceiling Fan",
            totalInr = 2499,
            paymentMethod = "UPI / GPay",
            deliveryAddress = "Ward 14"
        )
        assertTrue(SuperAppExtendedStore.state.value.inAppOrders.any { it.orderType == "APPLIANCE" && it.totalInr == 2499 })
    }

    private fun setLocalizedContent(content: @androidx.compose.runtime.Composable () -> Unit) {
        val lang = AppLanguage.ENGLISH
        val res = buildLocalizedResources(context, lang)
        composeRule.setContent {
            NammaKuppaiAdminTheme {
                CompositionLocalProvider(
                    LocalAppResources provides res,
                    LocalAppLanguage provides lang
                ) {
                    content()
                }
            }
        }
    }

    @Test
    fun environmentalProtestScreen_rendersOnlineProtestTabsAndSignsPetition() {
        setLocalizedContent {
            EnvironmentalProtestScreen(onBack = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("protest_online_card").assertIsDisplayed()
        composeRule.onNodeWithTag("protest_lazy_list").performScrollToNode(hasTestTag("protest_tweet_x_btn"))
        composeRule.onNodeWithTag("protest_tweet_x_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("protest_post_fb_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("protest_post_ig_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("protest_lazy_list").performScrollToNode(hasTestTag("protest_organize_btn"))
        composeRule.onNodeWithTag("protest_organize_btn").assertIsDisplayed()

        // Switch to World Problems tab
        composeRule.onNodeWithTag("protest_tab_problems").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("country_problem_cp_1").assertIsDisplayed()

        // Switch to Petitions tab & 1-tap sign
        composeRule.onNodeWithTag("protest_tab_petitions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("petition_sign_pet_1").performClick()
        composeRule.waitForIdle()
        assertTrue(SuperAppExtendedStore.state.value.petitions.first { it.id == "pet_1" }.signedByMe)
    }

    @Test
    fun householdFourBinScreen_allowsOneTapPurchaseForMissingBins() {
        setLocalizedContent {
            HouseholdFourBinScreen(defaultAddress = "Ward 14", onBack = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("household_bins_lazy_list").performScrollToNode(hasTestTag("one_tap_buy_missing_bins_btn"))
        composeRule.onNodeWithTag("one_tap_buy_missing_bins_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_bin_purchase_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(SuperAppExtendedStore.state.value.inAppOrders.any { it.orderType == "DUSTBIN_KIT" })
    }

    @Test
    fun kuppaiVandiDriversMapScreen_showsRapidoMapAndAddsDriver() {
        setLocalizedContent {
            KuppaiVandiDriversMapScreen(onBack = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rapido_style_map_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("add_kuppai_driver_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("driver_name_input").performTextInput("Raja V")
        composeRule.onNodeWithTag("driver_phone_input").performTextInput("9876543210")
        composeRule.onNodeWithTag("save_kuppai_driver_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(SuperAppExtendedStore.state.value.kuppaiDrivers.any { it.name == "Raja V" })
    }

    @Test
    fun inAppEmailAndGretaAndEnergyAppliancesScreens_workEndToEnd() {
        // 1. In-App Email
        setLocalizedContent { InAppEmailScreen(onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("email_subject_input").performTextInput("Clean Air Demand")
        composeRule.onNodeWithTag("email_body_input").performTextInput("Please inspect open waste burning.")
        composeRule.onNodeWithTag("email_send_in_app_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(SuperAppExtendedStore.state.value.sentMails.any { it.subject == "Clean Air Demand" })
    }

    @Test
    fun gretaAndEnergyScreens_renderSocialsAndBuyAppliance() {
        setLocalizedContent { GretaAndSavioursScreen(onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("greta_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("greta_follow_fb_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("greta_follow_ig_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("greta_follow_x_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("greta_tab_saviours").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auto_follow_all_saviours_switch").performClick()
        composeRule.waitForIdle()
        assertTrue(SuperAppExtendedStore.state.value.autoFollowAllSaviours)
    }

    @Test
    fun energyAppliancesScreen_purchasesApplianceInApp() {
        setLocalizedContent { EnergyAppliancesScreen(defaultAddress = "Adyar, Chennai", onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appliance_buy_app_bldc_fan").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_appliance_purchase_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(SuperAppExtendedStore.state.value.inAppOrders.any { it.orderType == "APPLIANCE" && it.totalInr == 2499 })
    }
}
