
package fr.smsalert.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class AlarmActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)

        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        setContentView(R.layout.activity_alarm)

        findViewById<Button>(R.id.btnAlarmStop).setOnClickListener {
            val serviceIntent = Intent(this, AlarmService::class.java).apply {
                action = AlarmService.ACTION_STOP
            }

            startService(serviceIntent)
            finish()
        }

        findViewById<Button>(R.id.btnAlarmSilence).setOnClickListener {
            val serviceIntent = Intent(this, AlarmService::class.java).apply {
                action = AlarmService.ACTION_SILENCE
            }

            startService(serviceIntent)
            finish()
        }
    }
}
