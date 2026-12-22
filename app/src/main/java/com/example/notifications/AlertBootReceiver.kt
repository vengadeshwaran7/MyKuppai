package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Restarts [AlertMonitorService] after device reboot or app update when a user is signed in.
 */
class AlertBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val signedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
            if (signedIn) {
                AlertMonitorService.start(context.applicationContext)
            }
        }
    }
}
