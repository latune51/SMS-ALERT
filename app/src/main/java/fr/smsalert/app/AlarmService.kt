



package fr.smsalert.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.content.pm.ServiceInfo
import android.util.Log
import kotlin.math.PI
import kotlin.math.sin

class AlarmService : Service() {

    companion object {
        const val ACTION_START = "fr.smsalert.app.START"
        const val ACTION_STOP = "fr.smsalert.app.STOP"
        const val ACTION_SILENCE = "fr.smsalert.app.SILENCE"

        private const val CHANNEL_ID = "sms_alert_alarm"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "SMS_ALERT"
    }

    private val handler = Handler(Looper.getMainLooper())
    private var audioTrack: AudioTrack? = null
    private var audioThread: Thread? = null

    @Volatile
    private var audioRunning = false

    private val preferences by lazy {
        getSharedPreferences("SMS_ALERT", MODE_PRIVATE)
    }

    private var alarmActive = false
    private var activeHistoryId: String? = null

    // Sirène choisie pour le numéro qui a envoyé le SMS
    private var activeSirenType = 0

    private val endSoundRunnable = Runnable {
        stopSound()

        if (alarmActive) {
            if (preferences.getBoolean("repeat", true)) {

                activeHistoryId?.let {
                    HistoryStore.updateStatus(
                        this,
                        it,
                        "En attente de répétition"
                    )
                }

                val minutes = preferences.getInt("interval", 2)

                handler.postDelayed(
                    nextCycleRunnable,
                    minutes * 60_000L
                )
            } else {
                stopAlarm("Terminée")
            }
        }
    }

    private val nextCycleRunnable = Runnable {
        if (alarmActive) {
            activeHistoryId?.let {
                HistoryStore.updateStatus(
                    this,
                    it,
                    "Sirène déclenchée"
                )
            }
            startSoundCycle()
        }
    }

    private val resumeRunnable = Runnable {
        if (alarmActive) {
            activeHistoryId?.let {
                HistoryStore.updateStatus(
                    this,
                    it,
                    "Sirène reprise"
                )
            }
            startSoundCycle()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_START -> {
                val receivedHistoryId =
                    intent.getStringExtra(SmsReceiver.EXTRA_HISTORY_ID)

                val authorizedSlot = intent.getIntExtra(
                    SmsReceiver.EXTRA_AUTHORIZED_SLOT,
                    1
                ).coerceIn(1, 4)

                // Lecture de la sirène enregistrée pour ce numéro
                activeSirenType = preferences.getInt(
                    "siren_$authorizedSlot",
                    0
                ).coerceIn(0, 4)

                Log.d(
                    TAG,
                    "Numéro $authorizedSlot : sirène sélectionnée $activeSirenType"
                )

                if (!receivedHistoryId.isNullOrBlank()) {
                    activeHistoryId = receivedHistoryId
                }

                startForegroundAlarm(
                    showFullScreen = !receivedHistoryId.isNullOrBlank()
                )

                alarmActive = true

                activeHistoryId?.let {
                    HistoryStore.updateStatus(
                        this,
                        it,
                        "Sirène déclenchée"
                    )
                }

                handler.removeCallbacks(endSoundRunnable)
                handler.removeCallbacks(nextCycleRunnable)
                handler.removeCallbacks(resumeRunnable)

                startSoundCycle()
            }

            ACTION_SILENCE -> {
                if (alarmActive) silenceTemporarily()
            }

            ACTION_STOP -> {
                stopAlarm("Arrêtée / acquittée")
            }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundAlarm(showFullScreen: Boolean) {

        val activityIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val activityPendingIntent = PendingIntent.getActivity(
            this,
            1002,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP
        }

        val stopPendingIntent = PendingIntent.getService(
            this,
            1003,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val silenceIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_SILENCE
        }

        val silencePendingIntent = PendingIntent.getService(
            this,
            1004,
            silenceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("SMS ALERT")
            .setContentText("Alarme en cours")
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(activityPendingIntent)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "STOP",
                    stopPendingIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    null,
                    "SILENCE",
                    silencePendingIntent
                ).build()
            )

        if (showFullScreen) {
            notificationBuilder.setFullScreenIntent(
                activityPendingIntent,
                true
            )
        }

        val notification = notificationBuilder.build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startSoundCycle() {
        if (!alarmActive) return

        handler.removeCallbacks(endSoundRunnable)
        handler.removeCallbacks(nextCycleRunnable)
        handler.removeCallbacks(resumeRunnable)

        startSound()

        val seconds = preferences.getInt("duration", 30)

        handler.postDelayed(
            endSoundRunnable,
            seconds * 1000L
        )
    }

    private fun startSound() {
        stopSound()

        val sampleRate = 44100

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(
                AudioAttributes.CONTENT_TYPE_SONIFICATION
            )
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

        if (minimumBuffer <= 0) return

        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(minimumBuffer, 4096))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track

        val volume = preferences.getInt("volume", 100) / 100f
        track.setVolume(volume)

        audioRunning = true
        track.play()

        val sirenType = activeSirenType

        audioThread = Thread {
            val buffer = ShortArray(1024)
            var phase = 0.0
            var position = 0L

            while (audioRunning) {
                for (i in buffer.indices) {
                    val time = position.toDouble() / sampleRate

                    val frequency = getSirenFrequency(
                        sirenType,
                        time
                    )

                    val amplitude = getSirenAmplitude(
                        sirenType,
                        time
                    )

                    phase += 2.0 * PI * frequency / sampleRate

                    buffer[i] = (
                            sin(phase) * 22000.0 * amplitude
                            ).toInt().toShort()

                    position++
                }

                if (!audioRunning) break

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
        }.apply {
            name = "SMSAlertAudio"
            start()
        }
    }

    // 0 - Pompiers
    // 1 - Police
    // 2 - Industrielle
    // 3 - Alerte
    // 4 - Électronique
    private fun getSirenFrequency(
        type: Int,
        time: Double
    ): Double {

        return when (type) {

            0 -> {
                val cycle = (time % 2.4) / 2.4
                850.0 + 200.0 * sin(2.0 * PI * cycle)
            }

            1 -> {
                if ((time / 0.3).toInt() % 2 == 0) {
                    700.0
                } else {
                    1100.0
                }
            }

            2 -> 950.0

            3 -> {
                val cycle = (time % 3.0) / 3.0
                875.0 + 425.0 * sin(2.0 * PI * cycle)
            }

            4 -> {
                when ((time / 0.25).toInt() % 4) {
                    0 -> 800.0
                    1 -> 1200.0
                    2 -> 950.0
                    else -> 700.0
                }
            }

            else -> 950.0
        }
    }

    private fun getSirenAmplitude(
        type: Int,
        time: Double
    ): Double {

        return when (type) {

            2 -> {
                if (time % 1.0 < 0.55) 1.0 else 0.0
            }

            4 -> {
                if (time % 1.2 < 0.8) 1.0 else 0.0
            }

            else -> 1.0
        }
    }

    private fun stopSound() {
        audioRunning = false

        val track = audioTrack
        audioTrack = null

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

        audioThread = null
    }

    private fun silenceTemporarily() {
        if (!preferences.getBoolean("temporary_silence", true)) {
            return
        }

        handler.removeCallbacks(endSoundRunnable)
        handler.removeCallbacks(nextCycleRunnable)
        handler.removeCallbacks(resumeRunnable)

        stopSound()

        activeHistoryId?.let {
            HistoryStore.updateStatus(
                this,
                it,
                "Silence temporaire"
            )
        }

        val minutes =
            preferences.getInt("silence_duration", 2)

        handler.postDelayed(
            resumeRunnable,
            minutes * 60_000L
        )
    }

    private fun stopAlarm(finalStatus: String) {
        alarmActive = false

        handler.removeCallbacks(endSoundRunnable)
        handler.removeCallbacks(nextCycleRunnable)
        handler.removeCallbacks(resumeRunnable)

        stopSound()

        activeHistoryId?.let {
            HistoryStore.updateStatus(
                this,
                it,
                finalStatus
            )
        }

        activeHistoryId = null

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alarme SMS",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        alarmActive = false
        handler.removeCallbacksAndMessages(null)
        stopSound()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
