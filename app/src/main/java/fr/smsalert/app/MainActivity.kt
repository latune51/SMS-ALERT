


package fr.smsalert.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val preferences by lazy {
        getSharedPreferences("SMS_ALERT", MODE_PRIVATE)
    }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->

            val smsGranted =
                results[Manifest.permission.RECEIVE_SMS] == true ||
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.RECEIVE_SMS
                        ) == PackageManager.PERMISSION_GRANTED

            if (smsGranted) {
                Toast.makeText(
                    this,
                    "Réception SMS autorisée",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Autorisation SMS indispensable",
                    Toast.LENGTH_LONG
                ).show()
            }

            updateStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnNumbers)
            .setOnClickListener {
                startActivity(
                    Intent(this, PhoneNumbersActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnSettings)
            .setOnClickListener {
                startActivity(
                    Intent(this, SettingsActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnTestAlarm)
            .setOnClickListener {
                startActivity(
                    Intent(this, AlarmTestActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnHistory)
            .setOnClickListener {
                startActivity(
                    Intent(this, HistoryActivity::class.java)
                )
            }

        requestSmsPermissions()
    }

    private fun requestSmsPermissions() {

        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS
        )

        if (Build.VERSION.SDK_INT >= 33) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(
                this,
                it
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun updateStatus() {

        val smsGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED

        findViewById<TextView>(R.id.txtStatus).text =
            if (smsGranted) {
                "SURVEILLANCE SMS AUTORISÉE"
            } else {
                "AUTORISATION SMS REQUISE"
            }
    }

    override fun onResume() {
        super.onResume()

        val count = (1..4).count {
            !preferences.getString(
                "number_$it", ""
            ).isNullOrBlank()
        }

        findViewById<TextView>(R.id.txtNumbers).text =
            "NUMÉROS CONFIGURÉS : $count / 4"

        val duration = preferences.getInt("duration", 30)

        findViewById<TextView>(R.id.txtDuration).text =
            "DURÉE INITIALE : $duration SECONDES"

        updateStatus()
    }
}
