
package fr.smsalert.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object HistoryStore {

    private const val PREFS_NAME = "SMS_ALERT"
    private const val HISTORY_KEY = "alert_history"
    private const val MAX_ENTRIES = 100

    private val lock = Any()

    data class AlertEntry(
        val id: String,
        val timestamp: Long,
        val sender: String,
        val authorizedSlot: Int,
        val status: String
    )

    fun addReceived(
        context: Context,
        sender: String,
        authorizedSlot: Int
    ): String {
        synchronized(lock) {
            val id = UUID.randomUUID().toString()
            val entries = readArray(context)

            val entry = JSONObject().apply {
                put("id", id)
                put("timestamp", System.currentTimeMillis())
                put("sender", sender)
                put("authorizedSlot", authorizedSlot)
                put("status", "SMS reçu")
            }

            val updated = JSONArray()
            updated.put(entry)

            for (i in 0 until minOf(entries.length(), MAX_ENTRIES - 1)) {
                updated.put(entries.getJSONObject(i))
            }

            saveArray(context, updated)
            return id
        }
    }

    fun updateStatus(
        context: Context,
        id: String,
        status: String
    ) {
        if (id.isBlank()) return

        synchronized(lock) {
            val entries = readArray(context)
            val updated = JSONArray()

            for (i in 0 until entries.length()) {
                val entry = entries.getJSONObject(i)

                if (entry.optString("id") == id) {
                    entry.put("status", status)
                }

                updated.put(entry)
            }

            saveArray(context, updated)
        }
    }

    fun getEntries(context: Context): List<AlertEntry> {
        synchronized(lock) {
            val entries = readArray(context)
            val result = mutableListOf<AlertEntry>()

            for (i in 0 until entries.length()) {
                val item = entries.optJSONObject(i) ?: continue

                result.add(
                    AlertEntry(
                        id = item.optString("id"),
                        timestamp = item.optLong("timestamp"),
                        sender = item.optString("sender"),
                        authorizedSlot = item.optInt("authorizedSlot"),
                        status = item.optString("status", "SMS reçu")
                    )
                )
            }

            return result
        }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            ).edit()
                .remove(HISTORY_KEY)
                .commit()
        }
    }

    private fun readArray(context: Context): JSONArray {
        val json = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).getString(HISTORY_KEY, null)

        return try {
            if (json.isNullOrBlank()) JSONArray() else JSONArray(json)
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun saveArray(context: Context, array: JSONArray) {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(HISTORY_KEY, array.toString())
            .commit()
    }
}
