
package fr.smsalert.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private lateinit var historyContainer: LinearLayout
    private lateinit var txtEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        historyContainer = findViewById(R.id.historyContainer)
        txtEmpty = findViewById(R.id.txtHistoryEmpty)

        findViewById<Button>(R.id.btnClearHistory).setOnClickListener {
            confirmClearHistory()
        }

        findViewById<Button>(R.id.btnBackHistory).setOnClickListener {
            finish()
        }

        displayHistory()
    }

    override fun onResume() {
        super.onResume()
        displayHistory()
    }

    private fun displayHistory() {
        historyContainer.removeAllViews()

        val entries = HistoryStore.getEntries(this)

        txtEmpty.visibility =
            if (entries.isEmpty()) View.VISIBLE else View.GONE

        for (entry in entries) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                setBackgroundColor(0xFFFFFFFF.toInt())
            }

            val date = SimpleDateFormat(
                "dd/MM/yyyy à HH:mm:ss",
                Locale.FRANCE
            ).format(Date(entry.timestamp))

            val title = TextView(this).apply {
                text = "ALERTE DU $date"
                textSize = 16f
                setTextColor(0xFF14243B.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val sender = TextView(this).apply {
                text = "Expéditeur : ${entry.sender}"
                textSize = 15f
                setTextColor(0xFF26364A.toInt())
                setPadding(0, dp(8), 0, 0)
            }

            val slot = TextView(this).apply {
                text = "Numéro autorisé : ${entry.authorizedSlot}"
                textSize = 14f
                setTextColor(0xFF52657A.toInt())
                setPadding(0, dp(4), 0, 0)
            }

            val status = TextView(this).apply {
                text = "État : ${entry.status}"
                textSize = 14f
                setTextColor(0xFF1565C0.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, dp(6), 0, 0)
            }

            card.addView(title)
            card.addView(sender)
            card.addView(slot)
            card.addView(status)

            historyContainer.addView(
                card,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            )
        }
    }

    private fun confirmClearHistory() {
        AlertDialog.Builder(this)
            .setTitle("Effacer l'historique")
            .setMessage("Voulez-vous vraiment supprimer les 100 dernières alertes enregistrées ?")
            .setNegativeButton("ANNULER", null)
            .setPositiveButton("EFFACER") { _, _ ->
                HistoryStore.clear(this)
                displayHistory()
            }
            .show()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
