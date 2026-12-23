
package fr.smsalert.app

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.PI
import kotlin.math.sin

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

    private lateinit var sirenSpinners: List<Spinner>

    private var previewTrack: AudioTrack? = null
    private val previewHandler = Handler(Looper.getMainLooper())

    private val sirenNames = arrayOf(
        "Pompiers",
        "Police",
        "Industrielle",
        "Alerte",
        "Électronique"
    )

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

        sirenSpinners = listOf(
            findViewById(R.id.sirenSpinner1),
            findViewById(R.id.sirenSpinner2),
            findViewById(R.id.sirenSpinner3),
            findViewById(R.id.sirenSpinner4)
        )

        configureSirenSpinners()
        loadSettings()
        configureListeners()

        findViewById<Button>(R.id.btnListen1).setOnClickListener {
            previewSiren(1)
        }

        findViewById<Button>(R.id.btnListen2).setOnClickListener {
            previewSiren(2)
        }

        findViewById<Button>(R.id.btnListen3).setOnClickListener {
            previewSiren(3)
        }

        findViewById<Button>(R.id.btnListen4).setOnClickListener {
            previewSiren(4)
        }

        findViewById<Button>(R.id.btnSaveSettings).setOnClickListener {
            saveSettings()
        }

        findViewById<Button>(R.id.btnBackSettings).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btnFullscreenPermission).setOnClickListener {
            openFullscreenSettings()
        }
    }

    private fun configureSirenSpinners() {

        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            sirenNames
        ) {

            private fun makeTextView(
                position: Int,
                parent: ViewGroup,
                dropdown: Boolean
            ): TextView {

                return TextView(this@SettingsActivity).apply {
                    text = sirenNames[position]
                    setTextColor(Color.rgb(20, 36, 59))
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER_VERTICAL

                    val horizontalPadding =
                        (16 * resources.displayMetrics.density).toInt()

                    val verticalPadding =
                        (12 * resources.displayMetrics.density).toInt()

                    setPadding(
                        horizontalPadding,
                        verticalPadding,
                        horizontalPadding,
                        verticalPadding
                    )

                    if (dropdown) {
                        setBackgroundColor(Color.WHITE)
                        minHeight =
                            (52 * resources.displayMetrics.density).toInt()
                    } else {
                        setBackgroundColor(Color.TRANSPARENT)
                        minHeight =
                            (48 * resources.displayMetrics.density).toInt()
                    }

                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
            }

            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                return makeTextView(position, parent, false)
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                return makeTextView(position, parent, true)
            }
        }

        sirenSpinners.forEach { spinner ->
            spinner.adapter = adapter
            spinner.setPopupBackgroundDrawable(
                ColorDrawable(Color.WHITE)
            )
        }
    }

    private fun loadSettings() {

        seekDuration.progress =
            (preferences.getInt("duration", 30) - 10).coerceIn(0, 290)

        seekInterval.progress =
            (preferences.getInt("interval", 2) - 1).coerceIn(0, 29)

        seekVolume.progress =
            preferences.getInt("volume", 100).coerceIn(0, 100)

        seekSilence.progress =
            (preferences.getInt("silence_duration", 2) - 1).coerceIn(0, 29)

        switchRepeat.isChecked =
            preferences.getBoolean("repeat", true)

        switchSilence.isChecked =
            preferences.getBoolean("temporary_silence", true)

        sirenSpinners.forEachIndexed { index, spinner ->
            spinner.setSelection(
                preferences.getInt("siren_${index + 1}", 0).coerceIn(0, 4)
            )
        }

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
        txtDuration.text = "${seekDuration.progress + 10} secondes"
        txtInterval.text = "${seekInterval.progress + 1} minute(s)"
        txtVolume.text = "${seekVolume.progress} %"
        txtSilence.text = "${seekSilence.progress + 1} minute(s)"
    }

    private fun saveSettings() {

        val editor = preferences.edit()
            .putInt("duration", seekDuration.progress + 10)
            .putInt("interval", seekInterval.progress + 1)
            .putInt("volume", seekVolume.progress)
            .putInt("silence_duration", seekSilence.progress + 1)
            .putBoolean("repeat", switchRepeat.isChecked)
            .putBoolean("temporary_silence", switchSilence.isChecked)

        sirenSpinners.forEachIndexed { index, spinner ->
            editor.putInt(
                "siren_${index + 1}",
                spinner.selectedItemPosition
            )
        }

        editor.apply()

        Toast.makeText(
            this,
            "Paramètres enregistrés",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun previewSiren(slot: Int) {

        stopPreview()

        val type = sirenSpinners[slot - 1].selectedItemPosition
        val sampleRate = 44100
        val durationSeconds = 5
        val samples = ShortArray(sampleRate * durationSeconds)

        var phase = 0.0

        for (i in samples.indices) {
            val time = i.toDouble() / sampleRate
            val frequency = sirenFrequency(type, time)
            val amplitude = sirenAmplitude(type, time)

            phase += 2.0 * PI * frequency / sampleRate

            samples[i] = (
                    sin(phase) * 22000.0 * amplitude
                    ).toInt().toShort()
        }

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            previewTrack = track
            track.setVolume(seekVolume.progress / 100f)
            track.write(samples, 0, samples.size)
            track.play()

            previewHandler.postDelayed({
                stopPreview()
            }, durationSeconds * 1000L)

        } catch (_: Exception) {
            stopPreview()
            Toast.makeText(
                this,
                "Impossible de lire la préécoute",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun sirenFrequency(type: Int, time: Double): Double {
        return when (type) {
            0 -> 850.0 + 200.0 * sin(2.0 * PI * (time % 2.4) / 2.4)
            1 -> if ((time / 0.3).toInt() % 2 == 0) 700.0 else 1100.0
            2 -> 950.0
            3 -> 875.0 + 425.0 * sin(2.0 * PI * (time % 3.0) / 3.0)
            4 -> when ((time / 0.25).toInt() % 4) {
                0 -> 800.0
                1 -> 1200.0
                2 -> 950.0
                else -> 700.0
            }
            else -> 950.0
        }
    }

    private fun sirenAmplitude(type: Int, time: Double): Double {
        return when (type) {
            2 -> if (time % 1.0 < 0.55) 1.0 else 0.0
            4 -> if (time % 1.2 < 0.8) 1.0 else 0.0
            else -> 1.0
        }
    }

    private fun stopPreview() {
        previewHandler.removeCallbacksAndMessages(null)

        previewTrack?.let { track ->
            try {
                track.stop()
            } catch (_: Exception) {
            }

            try {
                track.release()
            } catch (_: Exception) {
            }
        }

        previewTrack = null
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
        } catch (_: Exception) {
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

    override fun onDestroy() {
        stopPreview()
        super.onDestroy()
    }
}
