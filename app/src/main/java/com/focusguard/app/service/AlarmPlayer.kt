package com.focusguard.app.service

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Plays a gentle limit alarm respecting silent & Do Not Disturb settings (FR-28)
 * and automatically stops after 15 seconds or on any user response (FR-29).
 */
class AlarmPlayer(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var activeRingtone: Ringtone? = null
    private val autoStopRunnable = Runnable { stop() }

    companion object {
        private const val AUTO_STOP_MILLIS = 15_000L
    }

    fun playLimitAlert(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        stop()

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val interruptionFilter = notificationManager?.currentInterruptionFilter
            ?: NotificationManager.INTERRUPTION_FILTER_ALL

        val dndAllowsSound = interruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
        val dndAllowsVibration =
            interruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL ||
                interruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY

        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        if (soundEnabled && dndAllowsSound && ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val ringtone = RingtoneManager.getRingtone(context, uri)
                ringtone?.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                ringtone?.play()
                activeRingtone = ringtone
            }
        }

        if (vibrationEnabled && dndAllowsVibration && ringerMode != AudioManager.RINGER_MODE_SILENT) {
            vibrateGently()
        }

        // Guaranteed auto-stop after 15 seconds (FR-29).
        handler.postDelayed(autoStopRunnable, AUTO_STOP_MILLIS)
    }

    fun stop() {
        handler.removeCallbacks(autoStopRunnable)
        runCatching {
            activeRingtone?.stop()
        }
        activeRingtone = null
        runCatching {
            getVibrator()?.cancel()
        }
    }

    private fun vibrateGently() {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0L, 280L, 180L, 280L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
