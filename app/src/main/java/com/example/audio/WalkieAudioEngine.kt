package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.WalkieSettings

object WalkieSettingsStore {
    private const val PREFS_NAME = "nammakuppai_walkie_settings"
    private const val KEY_AUTO_PLAY = "auto_play_queue"
    private const val KEY_SPEAKERPHONE = "speakerphone_enabled"
    private const val KEY_ROGER_BEEP = "roger_beep_enabled"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_LATCH_MODE = "latch_mode_enabled"
    private const val KEY_PLAYBACK_SPEED = "playback_speed"
    private const val KEY_ATTACH_GPS = "attach_gps_location"
    private const val KEY_URGENT_SOUND = "urgent_alert_sound"

    fun load(context: Context): WalkieSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawSpeed = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        val validSpeed = if (rawSpeed in listOf(1.0f, 1.25f, 1.5f, 2.0f)) rawSpeed else 1.0f
        return WalkieSettings(
            autoPlayQueue = prefs.getBoolean(KEY_AUTO_PLAY, true),
            speakerphoneEnabled = prefs.getBoolean(KEY_SPEAKERPHONE, true),
            rogerBeepEnabled = prefs.getBoolean(KEY_ROGER_BEEP, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            latchModeEnabled = prefs.getBoolean(KEY_LATCH_MODE, false),
            playbackSpeed = validSpeed,
            attachGpsLocation = prefs.getBoolean(KEY_ATTACH_GPS, false),
            urgentAlertSound = prefs.getBoolean(KEY_URGENT_SOUND, true)
        )
    }

    fun save(context: Context, settings: WalkieSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_PLAY, settings.autoPlayQueue)
            .putBoolean(KEY_SPEAKERPHONE, settings.speakerphoneEnabled)
            .putBoolean(KEY_ROGER_BEEP, settings.rogerBeepEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_LATCH_MODE, settings.latchModeEnabled)
            .putFloat(KEY_PLAYBACK_SPEED, settings.playbackSpeed)
            .putBoolean(KEY_ATTACH_GPS, settings.attachGpsLocation)
            .putBoolean(KEY_URGENT_SOUND, settings.urgentAlertSound)
            .apply()
    }
}

object WalkieSoundBank {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun playTxStart(context: Context, enabled: Boolean = true, haptics: Boolean = true) {
        if (haptics) vibratePulse(context, durationMs = 35L, amplitude = 160)
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_BEEP, durationMs = 85, volume = 72)
    }

    fun playRogerBeep(context: Context, enabled: Boolean = true, haptics: Boolean = true) {
        if (haptics) vibratePulse(context, durationMs = 28L, amplitude = 120)
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_ACK, durationMs = 95, volume = 68)
        mainHandler.postDelayed({
            playTone(ToneGenerator.TONE_PROP_BEEP2, durationMs = 70, volume = 58)
        }, 115L)
    }

    fun playUrgentAlert(context: Context, enabled: Boolean = true, haptics: Boolean = true) {
        if (haptics) vibratePattern(context, longArrayOf(0L, 120L, 80L, 120L))
        if (!enabled) return
        playTone(ToneGenerator.TONE_SUP_ERROR, durationMs = 140, volume = 85)
        mainHandler.postDelayed({
            playTone(ToneGenerator.TONE_SUP_PIP, durationMs = 120, volume = 80)
        }, 180L)
    }

    fun playChannelClick(context: Context, enabled: Boolean = true, haptics: Boolean = true) {
        if (haptics) vibratePulse(context, durationMs = 18L, amplitude = 90)
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_BEEP, durationMs = 40, volume = 42)
    }

    private fun playTone(toneType: Int, durationMs: Int, volume: Int) {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
            tg.startTone(toneType, durationMs)
            mainHandler.postDelayed({
                runCatching { tg.release() }
            }, durationMs + 140L)
        }
    }

    private fun vibratePulse(context: Context, durationMs: Long, amplitude: Int) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    private fun vibratePattern(context: Context, pattern: LongArray) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}

class WalkieAudioRouter(context: Context) {
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    fun applyRouting(speakerphone: Boolean) {
        runCatching {
            val am = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (speakerphone) {
                    val speaker = am.availableCommunicationDevices.firstOrNull {
                        it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                    if (speaker != null) am.setCommunicationDevice(speaker)
                } else {
                    val earpiece = am.availableCommunicationDevices.firstOrNull {
                        it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    }
                    if (earpiece != null) am.setCommunicationDevice(earpiece)
                    else am.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = speakerphone
            }
        }
    }

    fun requestTransientFocus(): Boolean {
        val am = audioManager ?: return true
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(true)
    }

    fun abandonFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    fun clearRouting() {
        runCatching {
            val am = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                am.mode = AudioManager.MODE_NORMAL
            }
        }
        abandonFocus()
    }
}
