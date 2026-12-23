
package fr.smsalert.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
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

    private val sirenNames = arrayOf(
        "Pompiers",
        "Police",
        "Industrielle",
        "Alerte",
        "Électronique"
    )

    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var previewRunning = false

    private var previewTrack: AudioTrack? = null
    private var previewThread: Thread? = null

    private val stopPreviewRunnable = Runnable {
        stopPreview()
    }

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
            findViewById(R.id.spinnerSiren1),
            findViewById(R.id.spinnerSiren2),
            findViewById(R.id.spinnerSiren3),
            findViewById(R.id.spinnerSiren4)
        )

        configureSirenSpinners()
        loadSettings()
        configureListeners()
        configurePreviewButtons()

        findViewById<Button>(R.id.btnSaveSettings)
            .setOnClickListener {
                saveSettings()
            }

        findViewById<Button>(R.id.btnBackSettings)
            .setOnClickListener {
                stopPreview()
                finish()
            }

        findViewById<Button>(R.id.btnFullscreenPermission)
            .setOnClickListener {
                openFullscreenSettings()
            }
    }

    private fun configureSirenSpinners() {

        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            sirenNames
        ) {

            private fun createStyledTextView(): TextView {
                return TextView(this@SettingsActivity).apply {
                    setTextColor(Color.rgb(20, 36, 59))
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(16, 8, 16, 8)
                    setBackgroundColor(Color.WHITE)
                }
            }

            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {

                val textView = createStyledTextView()
                textView.text = getItem(position)
                textView.minHeight = 55
                return textView
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {

                val textView = createStyledTextView()
                textView.text = getItem(position)
                textView.minHeight = 52
                return textView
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

        sirenSpinners.forEachIndexed { index, spinner ->
            val selectedSiren = preferences.getInt(
                "siren_${index + 1}",
                0
            )

            spinner.setSelection(
                selectedSiren.coerceIn(0, sirenNames.lastIndex)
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

    private fun configurePreviewButtons() {

        val buttonIds = listOf(
            R.id.btnPreviewSiren1,
            R.id.btnPreviewSiren2,
            R.id.btnPreviewSiren3,
            R.id.btnPreviewSiren4
        )

        buttonIds.forEachIndexed { index, buttonId ->
            findViewById<Button>(buttonId).setOnClickListener {
                val sirenType =
                    sirenSpinners[index].selectedItemPosition

                startPreview(sirenType)
            }
        }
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

    private fun startPreview(sirenType: Int) {

        stopPreview()

        val sampleRate = 44100

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val minimumBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minimumBuffer <= 0) {
            Toast.makeText(
                this,
                "Impossible de démarrer la prévisualisation",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minimumBuffer, 4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            previewTrack = track

            val volume = seekVolume.progress / 100f
            track.setVolume(volume)

            previewRunning = true
            track.play()

            previewThread = Thread {
                val buffer = ShortArray(1024)
                var phase = 0.0
                var position = 0L

                while (previewRunning && position < sampleRate * 5L) {

                    for (i in buffer.indices) {
                        val time = position.toDouble() / sampleRate

                        val frequency = previewFrequency(
                            sirenType,
                            time
                        )

                        val amplitude = previewAmplitude(
                            sirenType,
                            time
                        )

                        phase += 2.0 * PI * frequency / sampleRate

                        buffer[i] = (
                                sin(phase) * amplitude
                                ).toInt().toShort()

                        position++
                    }

                    if (!previewRunning) break

                    try {
                        track.write(
                            buffer,
                            0,
                            buffer.size,
                            AudioTrack.WRITE_BLOCKING
                        )
                    } catch (_: Exception) {
                        break
                    }
                }

                handler.post {
                    stopPreview()
                }
            }.apply {
                name = "SMSAlertPreview"
                start()
            }

            handler.removeCallbacks(stopPreviewRunnable)
            handler.postDelayed(stopPreviewRunnable, 5200L)

        } catch (_: Exception) {
            stopPreview()

            Toast.makeText(
                this,
                "Erreur pendant la lecture de la sirène",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun previewFrequency(
        type: Int,
        time: Double
    ): Double {

        return when (type) {

            0 -> {
                val cycle = (time % 2.4) / 2.4
                val variation = if (cycle < 0.5) {
                    cycle * 2.0
                } else {
                    2.0 - cycle * 2.0
                }

                650.0 + 400.0 * variation
            }

            1 -> {
                if ((time % 0.6) < 0.3) 700.0 else 1100.0
            }

            2 -> 950.0

            3 -> {
                val cycle = (time % 3.0) / 3.0
                val variation = if (cycle < 0.5) {
                    cycle * 2.0
                } else {
                    2.0 - cycle * 2.0
                }

                450.0 + 850.0 * variation
            }

            else -> {
                when {
                    (time % 1.2) < 0.25 -> 800.0
                    (time % 1.2) < 0.50 -> 1200.0
                    (time % 1.2) < 0.75 -> 950.0
                    else -> 700.0
                }
            }
        }
    }

    private fun previewAmplitude(
        type: Int,
        time: Double
    ): Double {

        return when (type) {
            0 -> 16000.0
            1 -> 16000.0
            2 -> if ((time % 1.0) < 0.55) 18000.0 else 0.0
            3 -> 16000.0
            else -> if ((time % 1.2) < 0.8) 16000.0 else 0.0
        }
    }

    private fun stopPreview() {

        handler.removeCallbacks(stopPreviewRunnable)
        previewRunning = false

        val track = previewTrack
        previewTrack = null

        if (track != null) {
            try {
                track.pause()
                track.flush()
                track.stop()
            } catch (_: Exception) {
            }

            try {
                track.release()
            } catch (_: Exception) {
            }
        }

        previewThread = null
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

        val editor = preferences.edit()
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

        sirenSpinners.forEachIndexed { index, spinner ->
            editor.putInt(
                "siren_${index + 1}",
                spinner.selectedItemPosition
            )
        }

        editor.apply()

        stopPreview()

        Toast.makeText(
            this,
            "Paramètres enregistrés",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    override fun onDestroy() {
        stopPreview()
        super.onDestroy()
    }
}
