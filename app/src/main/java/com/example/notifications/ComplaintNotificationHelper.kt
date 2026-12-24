package com.example.notifications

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
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.admin.AdminActivity
import com.example.model.BroadcastPriority
import com.example.model.ComplaintThread
import com.example.model.WardBroadcast

object ComplaintNotificationHelper {
    private const val TAG = "NammaKuppaiNotif"
    private const val PREFS_ALERTS = "nammakuppai_notified_alerts"
    private const val KEY_WARD_ALERT_IDS = "ward_alert_ids"
    private val VIBRATION_PATTERN = longArrayOf(0L, 280L, 140L, 280L)

    const val EXTRA_OPEN_COMPLAINT_CHAT = "extra_open_complaint_chat"
    const val EXTRA_OPEN_ADMIN_COMPLAINTS = "extra_open_admin_complaints"
    const val EXTRA_COMPLAINT_ID = "extra_complaint_id"
    const val EXTRA_OPEN_CHAT = "extra_open_chat"
    const val EXTRA_OPEN_ADMIN_CHATS = "extra_open_admin_chats"
    const val EXTRA_CHAT_THREAD_ID = "extra_chat_thread_id"

    const val CHANNEL_CITIZEN_MESSAGES = "nammakuppai_citizen_messages_v2"
    const val CHANNEL_ADMIN_COMPLAINTS = "nammakuppai_admin_complaints_v2"
    const val CHANNEL_WARD_ALERTS = "nammakuppai_ward_alerts_v2"
    const val CHANNEL_CHAT_MESSAGES = "nammakuppai_chat_messages_v3"

    private fun notificationSoundUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    private fun notificationAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    fun playMessageChime(context: Context) {
        runCatching {
            val uri = notificationSoundUri()
            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
            ringtone?.play()
        }
    }

    fun wasWardAlertNotified(context: Context, alertId: String): Boolean {
        if (alertId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE)
        val stored = prefs.getStringSet(KEY_WARD_ALERT_IDS, emptySet()).orEmpty()
        return alertId in stored
    }

    fun markWardAlertIdsNotified(context: Context, alertIds: Collection<String>) {
        val clean = alertIds.filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE)
        val merged = LinkedHashSet(prefs.getStringSet(KEY_WARD_ALERT_IDS, emptySet()).orEmpty())
        merged.addAll(clean)
        val capped = if (merged.size > 100) merged.toList().takeLast(100).toSet() else merged
        prefs.edit().putStringSet(KEY_WARD_ALERT_IDS, capped).apply()
    }

    @Synchronized
    fun markChatKeySeen(context: Context, scopeKey: String, threadId: String, messageKey: String) {
        if (threadId.isBlank() || messageKey.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE)
        prefs.edit().putString("chat_seen_${scopeKey}_$threadId", messageKey).apply()
    }

    /**
     * Records [messageKey] as seen for ([scopeKey], [threadId]) and returns `true` only if it
     * differs from the previously recorded key.
     */
    @Synchronized
    fun markAndCheckChatNotified(
        context: Context,
        scopeKey: String,
        threadId: String,
        messageKey: String
    ): Boolean {
        if (threadId.isBlank() || messageKey.isBlank()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE)
        val prefKey = "chat_seen_${scopeKey}_$threadId"
        val prev = prefs.getString(prefKey, null)
        if (prev == messageKey) return false
        prefs.edit().putString(prefKey, messageKey).apply()
        return prev != null
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val soundUri = notificationSoundUri()
        val audioAttrs = notificationAudioAttributes()

        val citizenChannel = NotificationChannel(
            CHANNEL_CITIZEN_MESSAGES,
            context.getString(R.string.notif_channel_citizen_messages_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_citizen_messages_desc)
            setSound(soundUri, audioAttrs)
            enableLights(true)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val adminChannel = NotificationChannel(
            CHANNEL_ADMIN_COMPLAINTS,
            context.getString(R.string.notif_channel_admin_complaints_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_admin_complaints_desc)
            setSound(soundUri, audioAttrs)
            enableLights(true)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val wardChannel = NotificationChannel(
            CHANNEL_WARD_ALERTS,
            context.getString(R.string.notif_channel_ward_alerts_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_ward_alerts_desc)
            setSound(soundUri, audioAttrs)
            enableLights(true)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val chatChannel = NotificationChannel(
            CHANNEL_CHAT_MESSAGES,
            context.getString(R.string.notif_channel_chat_messages_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_chat_messages_desc)
            setSound(soundUri, audioAttrs)
            enableLights(true)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }

        manager.createNotificationChannel(citizenChannel)
        manager.createNotificationChannel(adminChannel)
        manager.createNotificationChannel(wardChannel)
        manager.createNotificationChannel(chatChannel)
    }

    @SuppressLint("MissingPermission")
    fun notifyCitizenChatMessage(
        context: Context,
        threadId: String,
        senderName: String,
        previewText: String,
        isCommunity: Boolean
    ) {
        playMessageChime(context)
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val cleanSender = senderName.trim().ifBlank {
            if (isCommunity) context.getString(R.string.chat_tab_community)
            else context.getString(R.string.chat_admin_badge)
        }
        val title = if (isCommunity) {
            context.getString(R.string.notif_chat_community_title, cleanSender)
        } else {
            context.getString(R.string.notif_chat_direct_title, cleanSender)
        }
        val body = previewText.trim().ifBlank { context.getString(R.string.chat_voice_label) }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CHAT, true)
            putExtra(EXTRA_CHAT_THREAD_ID, threadId)
        }
        val reqCode = ("citizen_chat_$threadId").hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT_MESSAGES)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(notificationSoundUri())
            .setVibrate(VIBRATION_PATTERN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(reqCode, notification)
        }.onFailure { err ->
            Log.w(TAG, "Citizen chat notification failed", err)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyAdminChatMessage(
        context: Context,
        threadId: String,
        senderName: String,
        previewText: String
    ) {
        playMessageChime(context)
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val cleanSender = senderName.trim().ifBlank {
            context.getString(R.string.admin_chat_citizen_label)
        }
        val title = context.getString(R.string.notif_admin_chat_title, cleanSender)
        val body = previewText.trim().ifBlank { context.getString(R.string.chat_voice_label) }

        val intent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ADMIN_CHATS, true)
            if (threadId.isNotBlank()) {
                putExtra(EXTRA_CHAT_THREAD_ID, threadId)
            }
        }
        val reqCode = ("admin_chat_$threadId").hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT_MESSAGES)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(notificationSoundUri())
            .setVibrate(VIBRATION_PATTERN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(reqCode, notification)
        }.onFailure { err ->
            Log.w(TAG, "Admin chat notification failed", err)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyCitizenMessage(context: Context, thread: ComplaintThread) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val sender = thread.lastSenderName.trim().ifBlank {
            context.getString(R.string.complaint_target_rep)
        }
        val title = context.getString(R.string.notif_citizen_reply_title, sender)
        val preview = thread.lastMessagePreview.trim().ifBlank { thread.subject }
        val body = if (thread.subject.isNotBlank()) {
            "${thread.subject}: $preview"
        } else {
            preview
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_COMPLAINT_CHAT, true)
            putExtra(EXTRA_COMPLAINT_ID, thread.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("citizen_msg_${thread.id}").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CITIZEN_MESSAGES)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(notificationSoundUri())
            .setVibrate(VIBRATION_PATTERN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                ("citizen_msg_${thread.id}").hashCode(),
                notification
            )
        }.onFailure { err ->
            Log.w(TAG, "Citizen complaint notification failed", err)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyAdminComplaintMessage(context: Context, thread: ComplaintThread) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val sender = thread.lastSenderName.trim().ifBlank {
            thread.citizenName.trim().ifBlank { context.getString(R.string.complaint_citizen_role_label) }
        }
        val title = context.getString(R.string.notif_admin_complaint_title, sender)
        val preview = thread.lastMessagePreview.trim().ifBlank { thread.subject }
        val body = if (thread.subject.isNotBlank()) {
            "${thread.subject}: $preview"
        } else {
            preview
        }

        val intent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ADMIN_COMPLAINTS, true)
            if (thread.id.isNotBlank()) {
                putExtra(EXTRA_COMPLAINT_ID, thread.id)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("admin_msg_${thread.id}").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ADMIN_COMPLAINTS)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(notificationSoundUri())
            .setVibrate(VIBRATION_PATTERN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                ("admin_msg_${thread.id}").hashCode(),
                notification
            )
        }.onFailure { err ->
            Log.w(TAG, "Admin complaint notification failed", err)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyCitizenWardBroadcast(context: Context, broadcast: WardBroadcast) {
        if (broadcast.id.isNotBlank() && wasWardAlertNotified(context, broadcast.id)) return
        if (broadcast.id.isNotBlank()) {
            markWardAlertIdsNotified(context, listOf(broadcast.id))
        }
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isUrgent = BroadcastPriority.fromRaw(broadcast.priority) == BroadcastPriority.URGENT
        val rawTitle = broadcast.title.trim().ifBlank {
            context.getString(R.string.admin_broadcast_title)
        }
        val title = if (isUrgent) {
            context.getString(R.string.notif_ward_urgent_title_fmt, rawTitle)
        } else {
            rawTitle
        }
        val body = broadcast.message.trim()
        val notifKey = broadcast.id.ifBlank { "${rawTitle}_$body" }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("ward_alert_$notifKey").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WARD_ALERTS)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(notificationSoundUri())
            .setVibrate(VIBRATION_PATTERN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isUrgent) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                ("ward_alert_$notifKey").hashCode(),
                notification
            )
        }.onFailure { err ->
            Log.w(TAG, "Ward broadcast notification failed", err)
        }
    }
}
