package com.pomodoro.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pomodoro.app.MainActivity
import com.pomodoro.app.R
import com.pomodoro.app.logic.PomodoroLogic
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.PomodoroSettings

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ONGOING_ID = "pomodoro_timer_ongoing"
        const val CHANNEL_ALARM_ID = "pomodoro_timer_alarm"
        const val NOTIFICATION_ONGOING_ID = 1001
        const val NOTIFICATION_COMPLETE_ID = 1002
    }

    fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING_ID,
            "Timer Berjalan",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Menampilkan hitung mundur timer Pomodoro yang sedang berjalan"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_ID,
            "Sesi Selesai",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi saat sesi fokus atau istirahat selesai"
            setSound(null, null) // Sound and vibration are controlled per-setting
            enableVibration(false)
        }

        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(alarmChannel)
    }

    fun buildOngoingNotification(
        mode: PomodoroMode,
        remainingMillis: Long,
        isRunning: Boolean,
        activeTaskTitle: String?
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (isRunning) {
            PomodoroTimerService.ACTION_PAUSE
        } else {
            PomodoroTimerService.ACTION_START
        }
        val toggleLabel = if (isRunning) "Jeda" else "Lanjut"

        val togglePendingIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, PomodoroTimerService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resetPendingIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, PomodoroTimerService::class.java).apply {
                action = PomodoroTimerService.ACTION_RESET
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedTime = PomodoroLogic.formatMillis(remainingMillis)
        val statusSuffix = if (isRunning) "" else " (Dijeda)"
        val title = "${mode.label} • $formattedTime$statusSuffix"
        val contentText = if (!activeTaskTitle.isNullOrBlank() && mode == PomodoroMode.FOCUS) {
            "Tugas: $activeTaskTitle"
        } else {
            when (mode) {
                PomodoroMode.FOCUS -> "Tetap fokus menyelesaikan sesi ini"
                PomodoroMode.SHORT_BREAK -> "Istirahat sejenak, segarkan pikiran"
                PomodoroMode.LONG_BREAK -> "Nikmati istirahat panjang Anda"
            }
        }

        return NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(0, toggleLabel, togglePendingIntent)
            .addAction(0, "Reset", resetPendingIntent)
            .build()
    }

    fun notifySessionComplete(
        finishedMode: PomodoroMode,
        nextMode: PomodoroMode,
        activeTaskTitle: String?,
        settings: PomodoroSettings
    ) {
        if (settings.soundEnabled) {
            playCompletionSound()
        }
        if (settings.vibrationEnabled) {
            triggerCompletionVibration()
        }
        if (!settings.notificationsEnabled || !hasNotificationPermission()) {
            return
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (finishedMode) {
            PomodoroMode.FOCUS -> "Sesi Fokus Selesai!"
            PomodoroMode.SHORT_BREAK -> "Istirahat Pendek Selesai!"
            PomodoroMode.LONG_BREAK -> "Istirahat Panjang Selesai!"
        }

        val body = when (finishedMode) {
            PomodoroMode.FOCUS -> {
                val taskNote = if (!activeTaskTitle.isNullOrBlank()) " ($activeTaskTitle)" else ""
                "Kerja bagus$taskNote. Waktunya ${nextMode.label.lowercase()}."
            }

            else -> "Siap kembali fokus untuk sesi berikutnya!"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_COMPLETE_ID, notification)
    }

    private fun playCompletionSound() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone.play()
        } catch (_: Exception) {
            // Ignore audio playback errors on devices without ringtones
        }
    }

    private fun triggerCompletionVibration() {
        try {
            val pattern = longArrayOf(0, 300, 180, 300, 180, 450)
            val effect = VibrationEffect.createWaveform(pattern, -1)
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(effect)
        } catch (_: Exception) {
            // Ignore vibration errors on devices without vibrator hardware
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
