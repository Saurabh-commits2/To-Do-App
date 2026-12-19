package com.example.todoapp.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Foreground service that continuously rings and vibrates for at least 1 minute (up to 2 minutes)
 * until the user cancels, snoozes, or completes the task.
 */
class AlarmRingingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAlarmAndService()
            return START_NOT_STICKY
        }

        val todoId = intent?.getLongExtra(TodoAlarmReceiver.EXTRA_TODO_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE) ?: "Task Alarm"
        val category = intent?.getStringExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY) ?: "TaskFlow"

        val notification = NotificationHelper.buildRingingNotification(
            context = this,
            todoId = todoId,
            title = title,
            categoryLabel = category
        )
        startForeground(NotificationHelper.RINGING_NOTIFICATION_ID, notification)

        AlarmStateHolder.setRinging(
            ActiveAlarm(
                todoId = todoId,
                title = title,
                categoryLabel = category
            )
        )

        startContinuousAudio()
        startContinuousVibration()

        // Guarantees at least 1+ minute of continuous ringing (120 seconds) unless stopped earlier by the user.
        mainHandler.removeCallbacks(autoStopRunnable)
        mainHandler.postDelayed(autoStopRunnable, MAX_RING_DURATION_MILLIS)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopAlarmOutputs()
        AlarmStateHolder.clear()
        mainHandler.removeCallbacks(autoStopRunnable)
        super.onDestroy()
    }

    private fun stopAlarmAndService() {
        stopAlarmOutputs()
        AlarmStateHolder.clear()
        mainHandler.removeCallbacks(autoStopRunnable)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startContinuousAudio() {
        stopMediaPlayer()

        val candidates = listOfNotNull(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )

        for (uri in candidates) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                return
            } catch (_: Exception) {
                // Try next fallback alarm URI.
            }
        }
    }

    private fun startContinuousVibration() {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        vibrator = vib
        val pattern = longArrayOf(0L, 650L, 400L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun stopAlarmOutputs() {
        stopMediaPlayer()
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
            // Ignore hardware vibrator cleanup errors.
        }
        vibrator = null
    }

    private fun stopMediaPlayer() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
            // Ignore MediaPlayer release errors.
        }
        mediaPlayer = null
    }

    companion object {
        const val ACTION_STOP = "com.example.todoapp.action.STOP_ALARM_SERVICE"
        private const val MAX_RING_DURATION_MILLIS = 120_000L

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmRingingService::class.java))
            AlarmStateHolder.clear()
        }
    }
}
