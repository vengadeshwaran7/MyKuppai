package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.R
import com.example.ui.i18n.LocalAppResources

object UpiPaymentHelper {
    private const val GPAY_PACKAGE = "com.google.android.apps.nbu.paisa.user"

    /**
     * Launches Google Pay directly if installed, falling back to any installed UPI app.
     * Returns true if an activity was launched successfully.
     */
    fun launchUpiPayment(
        context: Context,
        upiId: String,
        payeeName: String,
        amountRupees: Int,
        note: String,
        noAppMessage: String
    ): Boolean {
        val cleanUpi = upiId.trim()
        if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
            return false
        }
        val uriBuilder = Uri.parse("upi://pay").buildUpon()
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", payeeName.trim().ifBlank { "NammaKuppai" })
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", note.trim().take(60).ifBlank { "NammaKuppai" })
        if (amountRupees > 0) {
            uriBuilder.appendQueryParameter("am", "$amountRupees.00")
        }
        val upiUri = uriBuilder.build()

        // Try Google Pay directly first
        val gpayIntent = Intent(Intent.ACTION_VIEW, upiUri).apply {
            setPackage(GPAY_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(gpayIntent)
            return true
        } catch (_: Exception) {
            // Fall through to generic UPI app chooser
        }

        val fallbackIntent = Intent(Intent.ACTION_VIEW, upiUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(Intent.createChooser(fallbackIntent, note.ifBlank { "Pay via UPI" }))
            true
        } catch (_: Exception) {
            Toast.makeText(context, noAppMessage, Toast.LENGTH_LONG).show()
            false
        }
    }
}
