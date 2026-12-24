package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.admin.AdminHighPriorityAlertCoordinator
import com.example.admin.NammaKuppaiMessagingService
import com.example.model.DispatchReport
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.google.firebase.messaging.RemoteMessage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminFcmBannerRobolectricTest {

    @After
    fun tearDown() {
        AdminHighPriorityAlertCoordinator.dismissBanner()
    }

    @Test
    fun `ensureNotificationChannel registers high priority channel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdminHighPriorityAlertCoordinator.ensureNotificationChannel(context)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = context.getString(R.string.fcm_high_priority_channel_id)
        val channel = nm.getNotificationChannel(channelId)

        assertNotNull("Expected high priority notification channel", channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel?.importance)
    }

    @Test
    fun `postHighPriorityIssueAlert and dismissBanner update active banner state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val report = DispatchReport(
            id = "rep_high_1",
            reporterLabel = "Anand",
            issueType = ReportIssueType.GARBAGE_BURNING.id,
            location = "14th Cross Street, Anna Nagar",
            description = "Smoke near school gate",
            severity = ReportSeverity.HIGH.id,
            status = ReportStatus.REPORTED.id
        )

        val banner = AdminHighPriorityAlertCoordinator.bannerFromReport(report)
        AdminHighPriorityAlertCoordinator.postHighPriorityIssueAlert(
            context = context,
            banner = banner,
            postSystemTrayNotification = false
        )

        val active = AdminHighPriorityAlertCoordinator.activeBanner.value
        assertNotNull(active)
        assertEquals("rep_high_1", active?.reportId)
        assertEquals("14th Cross Street, Anna Nagar", active?.location)
        assertTrue(active?.title?.contains("Garbage Burning") == true)

        AdminHighPriorityAlertCoordinator.dismissBanner()
        assertNull(AdminHighPriorityAlertCoordinator.activeBanner.value)
    }

    @Test
    fun `fcm service triggers high priority banner on incoming remote message`() {
        val service = Robolectric.setupService(NammaKuppaiMessagingService::class.java)
        val message = RemoteMessage.Builder("123456@fcm.googleapis.com")
            .addData("priority", "HIGH")
            .addData("reportId", "rep_fcm_99")
            .addData("issueType", ReportIssueType.DRAIN_BLOCKAGE.id)
            .addData("location", "Market Main Road")
            .addData("body", "Overflow blocking main storm drain")
            .build()

        service.onMessageReceived(message)

        val active = AdminHighPriorityAlertCoordinator.activeBanner.value
        assertNotNull(active)
        assertTrue(active?.sourceFcm == true)
        assertEquals("rep_fcm_99", active?.reportId)
        assertEquals("Market Main Road", active?.location)
        assertTrue(active?.title?.contains("Drain Blockage") == true)
    }

    @Test
    fun `complaintNotificationHelper creates high importance channels for citizen and admin messages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.notifications.ComplaintNotificationHelper.ensureChannels(context)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val citizenChannel = nm.getNotificationChannel(com.example.notifications.ComplaintNotificationHelper.CHANNEL_CITIZEN_MESSAGES)
        val adminChannel = nm.getNotificationChannel(com.example.notifications.ComplaintNotificationHelper.CHANNEL_ADMIN_COMPLAINTS)
        val wardChannel = nm.getNotificationChannel(com.example.notifications.ComplaintNotificationHelper.CHANNEL_WARD_ALERTS)

        assertNotNull(citizenChannel)
        assertNotNull(adminChannel)
        assertNotNull(wardChannel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, citizenChannel?.importance)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, adminChannel?.importance)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, wardChannel?.importance)
    }
}
