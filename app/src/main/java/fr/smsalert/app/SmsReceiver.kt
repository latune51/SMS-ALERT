

package fr.smsalert.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsMessage
import android.util.Log
import androidx.core.content.ContextCompat

class SmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SMS_ALERT"
        const val EXTRA_HISTORY_ID = "history_id"
    }

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") {
            return
        }

        try {
            val messages = android.provider.Telephony.Sms.Intents
                .getMessagesFromIntent(intent)

            if (messages.isNullOrEmpty()) return

            val sender = messages.firstOrNull()
                ?.originatingAddress ?: return

            val preferences = context.getSharedPreferences(
                "SMS_ALERT",
                Context.MODE_PRIVATE
            )

            val receivedNumber = normalizeNumber(sender)

            Log.d(TAG, "SMS reçu de : $sender")

            if (receivedNumber.isBlank()) return

            var authorizedSlot = 0

            for (index in 1..4) {
                val savedNumber = preferences.getString(
                    "number_$index",
                    ""
                ) ?: ""

                if (savedNumber.isNotBlank() &&
                    normalizeNumber(savedNumber) == receivedNumber
                ) {
                    authorizedSlot = index
                    break
                }
            }

            if (authorizedSlot == 0) {
                Log.d(TAG, "Numéro non autorisé")
                return
            }

            Log.d(TAG, "NUMERO AUTORISE : $authorizedSlot")

            // Enregistrement de la réception du SMS
            val historyId = HistoryStore.addReceived(
                context,
                sender,
                authorizedSlot
            )

            val serviceIntent = Intent(
                context,
                AlarmService::class.java
            ).apply {
                action = AlarmService.ACTION_START
                putExtra(EXTRA_HISTORY_ID, historyId)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(
                    context,
                    serviceIntent
                )
            } else {
                context.startService(serviceIntent)
            }

        } catch (e: Exception) {
            Log.e(TAG, "Erreur réception SMS", e)
        }
    }

    private fun normalizeNumber(number: String): String {

        var digits = number.filter { it.isDigit() }

        if (digits.startsWith("00")) {
            digits = digits.drop(2)
        }

        // Conversion des numéros français en format commun
        if (digits.startsWith("33") && digits.length == 11) {
            digits = digits.drop(2)
        } else if (digits.startsWith("0") && digits.length == 10) {
            digits = digits.drop(1)
        }

        return digits
    }
}

