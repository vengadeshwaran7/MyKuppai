package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.admin.AdminActivity
import com.example.admin.isHeadAdminUser
import com.example.data.CallSignalingRepository
import com.example.model.ChatConstants
import com.example.model.ChatThread
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps real-time Firestore listeners alive for incoming voice/video calls
 * and chat messages even when the Citizen and Admin apps are closed or swiped away.
 */
class AlertMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var authListener: FirebaseAuth.AuthStateListener? = null

    private var activeUserId: String? = null
    private var activeIsAdmin: Boolean = false

    private var adminCallJob: Job? = null
    private var citizenCallJob: Job? = null
    private val firestoreRegs = mutableListOf<ListenerRegistration>()

    private var lastAdminRingingId: String? = null
    private var lastCitizenRingingId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureMonitorChannel(this)
        CallNotificationHelper.ensureChannel(this)
        ComplaintNotificationHelper.ensureChannels(this)
        attachAuthListener()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            detachAllDataListeners()
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!promoteToForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }

        reconcileListenersWithAuthUser()
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        super.onTimeout(startId, fgsType)
        Log.w(TAG, "Foreground service timeout reached for type=$fgsType")
        stopSelf(startId)
    }

    override fun onDestroy() {
        detachAuthListener()
        detachAllDataListeners()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(): Boolean {
        return try {
            val notification = buildMonitorNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to enter foreground mode for AlertMonitorService", t)
            false
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun attachAuthListener() {
        val auth = runCatching { Firebase.auth }.getOrNull() ?: return
        val listener = FirebaseAuth.AuthStateListener {
            reconcileListenersWithAuthUser()
        }
        authListener = listener
        auth.addAuthStateListener(listener)
    }

    private fun detachAuthListener() {
        val listener = authListener ?: return
        authListener = null
        runCatching { Firebase.auth.removeAuthStateListener(listener) }
    }

    private fun reconcileListenersWithAuthUser() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            activeUserId = null
            activeIsAdmin = false
            detachAllDataListeners()
            stopForegroundCompat()
            stopSelf()
            return
        }
        val isAdmin = isHeadAdminUser(user)
        if (activeUserId == user.uid && activeIsAdmin == isAdmin && firestoreRegs.isNotEmpty()) {
            return
        }
        detachAllDataListeners()
        activeUserId = user.uid
        activeIsAdmin = isAdmin
        startCallListeners(user.uid, isAdmin)
        startChatListeners(user.uid, isAdmin)
    }

    private fun startCallListeners(userId: String, isAdmin: Boolean) {
        val repo = runCatching { CallSignalingRepository(applicationContext) }.getOrNull() ?: return

        if (isAdmin) {
            adminCallJob = serviceScope.launch {
                repo.observeIncomingCalls(userId, isAdmin = true)
                    .catch { err -> Log.w(TAG, "Admin incoming call listener error", err) }
                    .collect { room ->
                        if (room != null) {
                            lastAdminRingingId = room.id
                            CallNotificationHelper.showIncomingCallNotification(
                                context = applicationContext,
                                room = room,
                                forAdmin = true
                            )
                        } else {
                            val prev = lastAdminRingingId
                            lastAdminRingingId = null
                            if (prev != null && CallNotificationHelper.isNotifyingRoom(prev)) {
                                CallNotificationHelper.cancelIncomingCallNotification(applicationContext)
                            }
                        }
                    }
            }
        }

        citizenCallJob = serviceScope.launch {
            repo.observeIncomingCalls(userId, isAdmin = false)
                .catch { err -> Log.w(TAG, "Citizen incoming call listener error", err) }
                .collect { room ->
                    if (room != null) {
                        lastCitizenRingingId = room.id
                        CallNotificationHelper.showIncomingCallNotification(
                            context = applicationContext,
                            room = room,
                            forAdmin = false
                        )
                    } else {
                        val prev = lastCitizenRingingId
                        lastCitizenRingingId = null
                        if (prev != null && CallNotificationHelper.isNotifyingRoom(prev)) {
                            CallNotificationHelper.cancelIncomingCallNotification(applicationContext)
                        }
                    }
                }
        }
    }

    private fun startChatListeners(userId: String, isAdmin: Boolean) {
        val db = runCatching {
            FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        }.getOrNull() ?: return

        if (isAdmin) {
            var initialized = false
            val reg = db.collection("chatThreads").addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val threads = snap.documents.mapNotNull { doc ->
                    doc.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }
                if (!initialized) {
                    initialized = true
                    threads.forEach { t ->
                        val msgKey = threadMsgKey(t)
                        ComplaintNotificationHelper.markChatKeySeen(
                            context = applicationContext,
                            scopeKey = "admin",
                            threadId = t.id,
                            messageKey = msgKey
                        )
                    }
                    return@addSnapshotListener
                }
                threads.forEach { t ->
                    val msgKey = threadMsgKey(t)
                    val shouldNotify = ComplaintNotificationHelper.markAndCheckChatNotified(
                        context = applicationContext,
                        scopeKey = "admin",
                        threadId = t.id,
                        messageKey = msgKey
                    )
                    if (shouldNotify &&
                        t.lastSenderId.isNotBlank() &&
                        t.lastSenderId != userId &&
                        !t.lastSenderIsAdmin &&
                        t.lastMessagePreview.isNotBlank()
                    ) {
                        ComplaintNotificationHelper.notifyAdminChatMessage(
                            context = applicationContext,
                            threadId = t.id,
                            senderName = t.lastSenderName.ifBlank { t.ownerName },
                            previewText = t.lastMessagePreview
                        )
                    }
                }
            }
            firestoreRegs.add(reg)
        }

        // Citizen community & direct support thread listeners
        val citizenThreads = listOf(
            ChatConstants.COMMUNITY_THREAD_ID to true,
            ChatConstants.directThreadId(userId) to false
        )
        citizenThreads.forEach { (threadId, isCommunity) ->
            var initialized = false
            val reg = db.collection("chatThreads").document(threadId).addSnapshotListener { doc, error ->
                if (error != null || doc == null || !doc.exists()) return@addSnapshotListener
                val thread = doc.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.copy(id = doc.id) ?: return@addSnapshotListener
                val msgKey = threadMsgKey(thread)
                if (!initialized) {
                    initialized = true
                    ComplaintNotificationHelper.markChatKeySeen(
                        context = applicationContext,
                        scopeKey = "citizen_$userId",
                        threadId = threadId,
                        messageKey = msgKey
                    )
                    return@addSnapshotListener
                }
                val shouldNotify = ComplaintNotificationHelper.markAndCheckChatNotified(
                    context = applicationContext,
                    scopeKey = "citizen_$userId",
                    threadId = threadId,
                    messageKey = msgKey
                )
                if (shouldNotify &&
                    thread.lastSenderId.isNotBlank() &&
                    thread.lastSenderId != userId &&
                    thread.lastMessagePreview.isNotBlank()
                ) {
                    ComplaintNotificationHelper.notifyCitizenChatMessage(
                        context = applicationContext,
                        threadId = threadId,
                        senderName = thread.lastSenderName,
                        previewText = thread.lastMessagePreview,
                        isCommunity = isCommunity
                    )
                }
            }
            firestoreRegs.add(reg)
        }
    }

    private fun threadMsgKey(t: ChatThread): String =
        "${t.updatedAt?.seconds}_${t.lastSenderId}_${t.lastMessagePreview}"

    private fun detachAllDataListeners() {
        adminCallJob?.cancel()
        adminCallJob = null
        citizenCallJob?.cancel()
        citizenCallJob = null
        firestoreRegs.forEach { runCatching { it.remove() } }
        firestoreRegs.clear()
        lastAdminRingingId = null
        lastCitizenRingingId = null
    }

    private fun buildMonitorNotification(): Notification {
        val targetClass = if (runCatching { isHeadAdminUser(Firebase.auth.currentUser) }.getOrDefault(false)) {
            AdminActivity::class.java
        } else {
            MainActivity::class.java
        }
        val openIntent = Intent(this, targetClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            9501,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_fcm_alert)
            .setContentTitle(getString(R.string.notif_monitor_title))
            .setContentText(getString(R.string.notif_monitor_body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val TAG = "AlertMonitorService"
        const val CHANNEL_MONITOR = "nammakuppai_alert_listener_v1"
        const val NOTIFICATION_ID = 9500
        private const val ACTION_STOP = "com.example.notifications.ACTION_STOP_MONITOR"

        fun ensureMonitorChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_MONITOR,
                context.getString(R.string.notif_monitor_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_monitor_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }

        fun start(context: Context) {
            val appCtx = context.applicationContext
            if (runCatching { Firebase.auth.currentUser == null }.getOrDefault(true)) return
            ensureMonitorChannel(appCtx)
            val intent = Intent(appCtx, AlertMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure { err ->
                Log.w(TAG, "Unable to start AlertMonitorService", err)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, AlertMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                appCtx.stopService(intent)
            }
        }
    }
}
