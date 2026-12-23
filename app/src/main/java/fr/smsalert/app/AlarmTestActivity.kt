
package fr.smsalert.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AlarmTestActivity : AppCompatActivity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alarm_test)

        status = findViewById(R.id.txtAlarmTestStatus)

        findViewById<Button>(R.id.btnStartAlarm)
            .setOnClickListener {
                sendAlarmCommand(AlarmService.ACTION_START)
                status.text = "SIRÈNE EN COURS"
            }

        findViewById<Button>(R.id.btnSilenceAlarm)
            .setOnClickListener {
                sendAlarmCommand(AlarmService.ACTION_SILENCE)
                status.text = "SILENCE TEMPORAIRE"
            }

        findViewById<Button>(R.id.btnStopAlarm)
            .setOnClickListener {
                sendAlarmCommand(AlarmService.ACTION_STOP)
                status.text = "ALARME ACQUITTÉE"
            }

        findViewById<Button>(R.id.btnBackAlarmTest)
            .setOnClickListener {
                finish()
            }
    }

    private fun sendAlarmCommand(action: String) {
        try {
            val intent = Intent(this, AlarmService::class.java)
            intent.action = action

            if (action == AlarmService.ACTION_START) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Erreur : ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
