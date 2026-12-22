package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.CallSignalingRepository
import com.example.model.CallStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles incoming-call notification action buttons (such as Decline) directly in the background
 * without forcing an Activity to open.
 */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val roomId = intent.getStringExtra(CallNotificationHelper.EXTRA_CALL_ROOM_ID).orEmpty()
        val action = intent.getStringExtra(CallNotificationHelper.EXTRA_CALL_ACTION).orEmpty()
        if (roomId.isBlank()) return

        if (action == CallNotificationHelper.ACTION_DECLINE) {
            CallNotificationHelper.cancelIncomingCallNotification(context)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = CallSignalingRepository(context.applicationContext)
                    repo.updateCallStatus(roomId, CallStatus.REJECTED)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
