package com.example.admin

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.DispatchReport
import com.example.model.NeighborhoodZone
import com.example.model.ReportIssueType
import com.google.firebase.Firebase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val EXTRA_OPEN_REPORTS = "extra_open_reports"
const val EXTRA_HIGHLIGHT_REPORT_ID = "extra_highlight_report_id"
const val FCM_TOPIC_HIGH_PRIORITY = "high_priority_issues"

data class HighPriorityAlertBanner(
    val id: String,
    val reportId: String,
    val title: String,
    val body: String,
    val location: String,
    val sourceFcm: Boolean,
    val timestampMs: Long
)

object AdminHighPriorityAlertCoordinator {
    private const val TAG = "NammaKuppaiFCM"
    private val VIBRATION_PATTERN = longArrayOf(0L, 280L, 140L, 280L)

    private val _activeBanner = MutableStateFlow<HighPriorityAlertBanner?>(null)
    val activeBanner: StateFlow<HighPriorityAlertBanner?> = _activeBanner.asStateFlow()

    private val _fcmToken = MutableStateFlow("")
    val fcmToken: StateFlow<String> = _fcmToken.asStateFlow()

    private val _topicSubscribed = MutableStateFlow(false)
    val topicSubscribed: StateFlow<Boolean> = _topicSubscribed.asStateFlow()

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = context.getString(R.string.fcm_high_priority_channel_id)
            val channelName = context.getString(R.string.fcm_high_priority_channel_name)
            val channelDesc = context.getString(R.string.fcm_high_priority_channel_desc)
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = channelDesc
                setSound(soundUri, audioAttrs)
                enableLights(true)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun syncFcmSubscriptions(context: Context, zone: NeighborhoodZone) {
        ensureNotificationChannel(context)
        try {
            val messaging = Firebase.messaging
            messaging.token
                .addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        _fcmToken.value = token
                    }
                }
                .addOnFailureListener { err ->
                    Log.w(TAG, "Unable to fetch FCM token", err)
                }

            messaging.subscribeToTopic(FCM_TOPIC_HIGH_PRIORITY)
                .addOnSuccessListener {
                    _topicSubscribed.value = true
                }
                .addOnFailureListener { err ->
                    Log.w(TAG, "Unable to subscribe to high-priority FCM topic", err)
                }

            val zoneTopic = "zone_${zone.id.lowercase()}"
            messaging.subscribeToTopic(zoneTopic)
                .addOnFailureListener { err ->
                    Log.w(TAG, "Unable to subscribe to zone topic $zoneTopic", err)
                }
        } catch (t: Throwable) {
            Log.w(TAG, "FCM initialization unavailable in current environment", t)
        }
    }

    fun updateToken(token: String) {
        if (token.isNotBlank()) {
            _fcmToken.value = token
        }
    }

    fun bannerFromReport(report: DispatchReport, sourceFcm: Boolean = false): HighPriorityAlertBanner {
        val issue = ReportIssueType.fromRaw(report.issueType)
        val desc = report.description.trim().ifBlank { issue.titleEn }
        return HighPriorityAlertBanner(
            id = "report_${report.id}",
            reportId = report.id,
            title = issue.titleEn,
            body = "${report.reporterLabel}: $desc",
            location = report.location,
            sourceFcm = sourceFcm,
            timestampMs = report.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    @SuppressLint("MissingPermission")
    fun postHighPriorityIssueAlert(
        context: Context,
        banner: HighPriorityAlertBanner,
        postSystemTrayNotification: Boolean
    ) {
        _activeBanner.value = banner
        if (!postSystemTrayNotification || !hasNotificationPermission(context)) {
            return
        }

        ensureNotificationChannel(context)
        val channelId = context.getString(R.string.fcm_high_priority_channel_id)
        val launchIntent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REPORTS, true)
            if (banner.reportId.isNotBlank()) {
                putExtra(EXTRA_HIGHLIGHT_REPORT_ID, banner.reportId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            banner.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentTitle = context.getString(R.string.fcm_banner_title_fmt, banner.title)
        val contentBody = if (banner.location.isNotBlank()) {
            "${banner.location} — ${banner.body}"
        } else {
            banner.body
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(contentTitle)
            .setContentText(contentBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentBody))
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(VIBRATION_PATTERN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(banner.id.hashCode(), notification)
        }.onFailure { err ->
            Log.w(TAG, "System notification dispatch failed", err)
        }
    }

    fun dismissBanner() {
        _activeBanner.value = null
    }

    fun restoreBannerFromReport(report: DispatchReport) {
        _activeBanner.value = bannerFromReport(report, sourceFcm = false)
    }
}

class NammaKuppaiMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        AdminHighPriorityAlertCoordinator.updateToken(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val complaintId = data["complaintId"].orEmpty()
        val msgType = data["type"].orEmpty().uppercase()
        if (msgType == "CALL" || msgType == "INCOMING_CALL") {
            val roomId = data["roomId"].orEmpty()
            if (roomId.isNotBlank()) {
                val room = com.example.model.CallRoom(
                    id = roomId,
                    callerId = data["callerId"].orEmpty(),
                    callerName = data["callerName"] ?: data["senderName"].orEmpty(),
                    calleeId = data["calleeId"].orEmpty(),
                    callType = data["callType"] ?: com.example.model.CallType.VIDEO.id,
                    status = com.example.model.CallStatus.RINGING.id,
                    callerApp = data["callerApp"].orEmpty()
                )
                val forAdmin = data["forAdmin"]?.equals("true", ignoreCase = true) == true ||
                    data["callerApp"]?.equals("ADMIN", ignoreCase = true) != true
                com.example.notifications.CallNotificationHelper.showIncomingCallNotification(
                    context = applicationContext,
                    room = room,
                    forAdmin = forAdmin
                )
            }
            return
        }
        if (msgType == "CHAT") {
            val threadId = data["threadId"].orEmpty()
            val senderName = data["senderName"].orEmpty()
            val preview = data["body"] ?: remoteMessage.notification?.body.orEmpty()
            com.example.notifications.ComplaintNotificationHelper.notifyAdminChatMessage(
                context = applicationContext,
                threadId = threadId,
                senderName = senderName,
                previewText = preview
            )
            return
        }
        if (msgType == "COMPLAINT" || complaintId.isNotBlank()) {
            val thread = com.example.model.ComplaintThread(
                id = complaintId,
                citizenName = data["senderName"] ?: data["citizenName"].orEmpty(),
                subject = data["subject"] ?: remoteMessage.notification?.title.orEmpty(),
                lastSenderName = data["senderName"].orEmpty(),
                lastMessagePreview = data["body"] ?: remoteMessage.notification?.body.orEmpty()
            )
            com.example.notifications.ComplaintNotificationHelper.notifyAdminComplaintMessage(
                context = applicationContext,
                thread = thread
            )
            return
        }

        val priority = (data["priority"] ?: data["severity"] ?: "HIGH").uppercase()
        if (priority != "HIGH" && priority != "URGENT" && remoteMessage.notification == null) {
            return
        }

        val reportId = data["reportId"].orEmpty()
        val issueTitle = data["title"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title?.takeIf { it.isNotBlank() }
            ?: data["issueType"]?.let { raw ->
                val t = ReportIssueType.fromRaw(raw)
                t.titleEn
            }
            ?: getString(R.string.fcm_high_priority_channel_name)

        val location = data["location"]?.takeIf { it.isNotBlank() }
            ?: data["zone"].orEmpty()

        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body?.takeIf { it.isNotBlank() }
            ?: getString(R.string.fcm_high_priority_channel_desc)

        val banner = HighPriorityAlertBanner(
            id = remoteMessage.messageId ?: "fcm_${System.currentTimeMillis()}",
            reportId = reportId,
            title = issueTitle,
            body = body,
            location = location,
            sourceFcm = true,
            timestampMs = remoteMessage.sentTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        )

        AdminHighPriorityAlertCoordinator.postHighPriorityIssueAlert(
            context = applicationContext,
            banner = banner,
            postSystemTrayNotification = true
        )
    }
}
