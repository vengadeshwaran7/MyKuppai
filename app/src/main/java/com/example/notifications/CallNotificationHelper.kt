package com.example.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.admin.AdminActivity
import com.example.model.CallRoom
import com.example.model.CallType

object CallNotificationHelper {
    const val CHANNEL_INCOMING_CALLS = "nammakuppai_incoming_calls_v1"
    const val NOTIFICATION_ID = 9402

    const val EXTRA_CALL_ROOM_ID = "extra_call_room_id"
    const val EXTRA_CALL_ACTION = "extra_call_action"
    const val ACTION_OPEN = "open"
    const val ACTION_ACCEPT = "accept"
    const val ACTION_DECLINE = "decline"

    private val CALL_VIBRATION = longArrayOf(0L, 600L, 400L, 600L, 400L)
    private const val RING_TIMEOUT_MS = 45_000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private var ringTimeoutRunnable: Runnable? = null

    @Volatile
    private var activeRingtone: Ringtone? = null

    @Volatile
    private var activeNotifiedRoomId: String? = null

    fun isNotifyingRoom(roomId: String): Boolean = roomId.isNotBlank() && activeNotifiedRoomId == roomId

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            CHANNEL_INCOMING_CALLS,
            "Incoming Voice & Video Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for incoming NammaKuppai voice and video calls"
            setSound(ringtoneUri, audioAttrs)
            enableLights(true)
            enableVibration(true)
            vibrationPattern = CALL_VIBRATION
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showIncomingCallNotification(
        context: Context,
        room: CallRoom,
        forAdmin: Boolean
    ) {
        if (room.id.isBlank()) return
        if (activeNotifiedRoomId == room.id) return
        activeNotifiedRoomId = room.id

        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        startRingtoneAndVibrate(appCtx)

        val targetClass = if (forAdmin) AdminActivity::class.java else MainActivity::class.java
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val reqBase = if (forAdmin) 9410 else 9420

        val openIntent = Intent(appCtx, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_CALL_ROOM_ID, room.id)
            putExtra(EXTRA_CALL_ACTION, ACTION_OPEN)
        }
        val openPending = PendingIntent.getActivity(appCtx, reqBase, openIntent, flags)

        val acceptIntent = Intent(appCtx, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_CALL_ROOM_ID, room.id)
            putExtra(EXTRA_CALL_ACTION, ACTION_ACCEPT)
        }
        val acceptPending = PendingIntent.getActivity(appCtx, reqBase + 1, acceptIntent, flags)

        val declineIntent = Intent(appCtx, CallActionReceiver::class.java).apply {
            putExtra(EXTRA_CALL_ROOM_ID, room.id)
            putExtra(EXTRA_CALL_ACTION, ACTION_DECLINE)
        }
        val declinePending = PendingIntent.getBroadcast(appCtx, reqBase + 2, declineIntent, flags)

        val isVideo = CallType.fromRaw(room.callType) == CallType.VIDEO
        val callerLabel = room.callerName.ifBlank { appCtx.getString(R.string.call_unknown_caller) }
        val bodyText = appCtx.getString(
            if (isVideo) R.string.call_incoming_video else R.string.call_incoming_voice
        )

        if (!ComplaintNotificationHelper.hasNotificationPermission(appCtx)) return

        val builder = NotificationCompat.Builder(appCtx, CHANNEL_INCOMING_CALLS)
            .setSmallIcon(if (isVideo) android.R.drawable.presence_video_online else android.R.drawable.sym_call_incoming)
            .setContentTitle(callerLabel)
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(RING_TIMEOUT_MS)
            .setVibrate(CALL_VIBRATION)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                appCtx.getString(R.string.call_decline),
                declinePending
            )
            .addAction(
                android.R.drawable.sym_call_incoming,
                appCtx.getString(R.string.call_answer),
                acceptPending
            )

        val notifManager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canFullScreen = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            notifManager?.canUseFullScreenIntent() == true
        if (canFullScreen) {
            builder.setFullScreenIntent(openPending, true)
        }

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, builder.build())
        }
    }

    fun cancelIncomingCallNotification(context: Context) {
        activeNotifiedRoomId = null
        ringTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        ringTimeoutRunnable = null
        stopRingtoneAndVibrate(context.applicationContext)
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    private fun startRingtoneAndVibrate(context: Context) {
        ringTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        val timeout = Runnable { cancelIncomingCallNotification(context) }
        ringTimeoutRunnable = timeout
        mainHandler.postDelayed(timeout, RING_TIMEOUT_MS)

        runCatching {
            activeRingtone?.stop()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val rt = RingtoneManager.getRingtone(context, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                rt?.isLooping = true
            }
            rt?.play()
            activeRingtone = rt
        }
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(CALL_VIBRATION, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(CALL_VIBRATION, 0)
            }
        }
    }

    private fun stopRingtoneAndVibrate(context: Context) {
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.cancel()
        }
    }
}
