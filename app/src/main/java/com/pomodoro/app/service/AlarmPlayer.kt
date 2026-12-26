package com.pomodoro.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import androidx.annotation.RawRes
import com.pomodoro.app.R
import com.pomodoro.app.model.AlarmSound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AlarmPlayer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    private var stopRunnable: Runnable? = null

    private val _playingSound = MutableStateFlow<AlarmSound?>(null)
    val playingSound: StateFlow<AlarmSound?> = _playingSound.asStateFlow()

    fun play(context: Context, sound: AlarmSound) {
        stop()
        val appContext = context.applicationContext

        val rawResId = sound.toRawResId()
        if (rawResId != null) {
            playRawResource(appContext, sound, rawResId)
        } else {
            playSystemAlarm(appContext, sound)
        }
    }

    fun togglePreview(context: Context, sound: AlarmSound) {
        if (_playingSound.value == sound) {
            stop()
        } else {
            play(context, sound)
        }
    }

    fun stop() {
        stopRunnable?.let { mainHandler.removeCallbacks(it) }
        stopRunnable = null

        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null

        runCatching {
            activeRingtone?.stop()
        }
        activeRingtone = null
        _playingSound.value = null
    }

    private fun playRawResource(context: Context, sound: AlarmSound, @RawRes rawResId: Int) {
        try {
            val afd = context.resources.openRawResourceFd(rawResId) ?: return
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    stop()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingSound.value = sound
        } catch (_: Exception) {
            stop()
        }
    }

    private fun playSystemAlarm(context: Context, sound: AlarmSound) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone.play()
            activeRingtone = ringtone
            _playingSound.value = sound

            val autoStop = Runnable { stop() }
            stopRunnable = autoStop
            mainHandler.postDelayed(autoStop, 6_000L)
        } catch (_: Exception) {
            stop()
        }
    }

    @RawRes
    private fun AlarmSound.toRawResId(): Int? = when (this) {
        AlarmSound.BELL_CLASSIC -> R.raw.alarm_bell_classic
        AlarmSound.MORNING_CHIME -> R.raw.alarm_morning_chime
        AlarmSound.DIGITAL -> R.raw.alarm_digital
        AlarmSound.ZEN_GONG -> R.raw.alarm_zen_gong
        AlarmSound.FOCUS_MELODY -> R.raw.alarm_focus_melody
        AlarmSound.SYSTEM_ALARM -> null
    }
}
