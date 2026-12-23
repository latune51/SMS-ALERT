


package fr.smsalert.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private val preferences by lazy {
        getSharedPreferences("SMS_ALERT", MODE_PRIVATE)
    }

    private lateinit var seekDuration: SeekBar
    private lateinit var seekInterval: SeekBar
    private lateinit var seekVolume: SeekBar
    private lateinit var seekSilence: SeekBar

    private lateinit var txtDuration: TextView
    private lateinit var txtInterval: TextView
    private lateinit var txtVolume: TextView
    private lateinit var txtSilence: TextView

    private lateinit var switchRepeat: Switch
    private lateinit var switchSilence: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        seekDuration = findViewById(R.id.seekDuration)
        seekInterval = findViewById(R.id.seekInterval)
        seekVolume = findViewById(R.id.seekVolume)
        seekSilence = findViewById(R.id.seekSilence)

        txtDuration = findViewById(R.id.txtDuration)
        txtInterval = findViewById(R.id.txtInterval)
        txtVolume = findViewById(R.id.txtVolume)
        txtSilence = findViewById(R.id.txtSilence)

        switchRepeat = findViewById(R.id.switchRepeat)
        switchSilence = findViewById(R.id.switchSilence)

        loadSettings()
        configureListeners()

        findViewById<Button>(R.id.btnSaveSettings)
            .setOnClickListener {
                saveSettings()
            }

        findViewById<Button>(R.id.btnBackSettings)
            .setOnClickListener {
                finish()
            }

        findViewById<Button>(R.id.btnFullscreenPermission)
            .setOnClickListener {
                openFullscreenSettings()
            }
    }

    private fun loadSettings() {

        seekDuration.progress =
            preferences.getInt("duration", 30) - 10

        seekInterval.progress =
            preferences.getInt("interval", 2) - 1

        seekVolume.progress =
            preferences.getInt("volume", 100)

        seekSilence.progress =
            preferences.getInt("silence_duration", 2) - 1

        switchRepeat.isChecked =
            preferences.getBoolean("repeat", true)

        switchSilence.isChecked =
            preferences.getBoolean("temporary_silence", true)

        updateLabels()
    }

    private fun configureListeners() {

        val listener = object : SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(
                seekBar: SeekBar?,
                progress: Int,
                fromUser: Boolean
            ) {
                updateLabels()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }

        seekDuration.setOnSeekBarChangeListener(listener)
        seekInterval.setOnSeekBarChangeListener(listener)
        seekVolume.setOnSeekBarChangeListener(listener)
        seekSilence.setOnSeekBarChangeListener(listener)
    }

    private fun updateLabels() {

        txtDuration.text =
            "${seekDuration.progress + 10} secondes"

        txtInterval.text =
            "${seekInterval.progress + 1} minute(s)"

        txtVolume.text =
            "${seekVolume.progress} %"

        txtSilence.text =
            "${seekSilence.progress + 1} minute(s)"
    }

    private fun openFullscreenSettings() {

        try {
            if (Build.VERSION.SDK_INT >= 34) {

                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT
                ).apply {
                    data = Uri.parse("package:$packageName")
                }

                startActivity(intent)

            } else {

                openApplicationSettings()
            }

        } catch (_: ActivityNotFoundException) {

            openApplicationSettings()
        }
    }

    private fun openApplicationSettings() {

        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            ).apply {
                data = Uri.parse("package:$packageName")
            }

            startActivity(intent)

        } catch (_: Exception) {

            Toast.makeText(
                this,
                "Impossible d'ouvrir les paramètres Android",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun saveSettings() {

        preferences.edit()
            .putInt("duration", seekDuration.progress + 10)
            .putInt("interval", seekInterval.progress + 1)
            .putInt("volume", seekVolume.progress)
            .putInt(
                "silence_duration",
                seekSilence.progress + 1
            )
            .putBoolean("repeat", switchRepeat.isChecked)
            .putBoolean(
                "temporary_silence",
                switchSilence.isChecked
            )
            .apply()

        Toast.makeText(
            this,
            "Paramètres enregistrés",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }
}
