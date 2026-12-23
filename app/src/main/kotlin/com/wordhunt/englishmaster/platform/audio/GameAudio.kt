package com.wordhunt.englishmaster.platform.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.wordhunt.englishmaster.R
import com.wordhunt.englishmaster.data.local.PlayerSettings

enum class Sfx(val res: Int) {
    TAP(R.raw.sfx_tap), FOUND(R.raw.sfx_found), MISS(R.raw.sfx_miss), HINT(R.raw.sfx_hint), COMPLETE(R.raw.sfx_complete)
}

/** Sound effects, music and vibration, each with its own switch in settings. */
interface GameAudio {
    fun apply(settings: PlayerSettings)
    fun play(sfx: Sfx)
    fun setForeground(foreground: Boolean)
}

class DeviceAudio(private val context: Context) : GameAudio {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build()
    private val sounds = Sfx.entries.associateWith { pool.load(context, it.res, 1) }
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    private var music: MediaPlayer? = null
    private var settings = PlayerSettings()
    private var foreground = false

    override fun apply(settings: PlayerSettings) {
        this.settings = settings
        updateMusic()
    }

    override fun setForeground(foreground: Boolean) {
        this.foreground = foreground
        updateMusic()
    }

    override fun play(sfx: Sfx) {
        if (settings.sound) pool.play(sounds.getValue(sfx), 1f, 1f, 1, 0, 1f)
        if (settings.haptics) {
            when (sfx) {
                Sfx.FOUND -> vibrate(25)
                Sfx.COMPLETE -> vibrate(60)
                else -> Unit
            }
        }
    }

    private fun updateMusic() {
        if (settings.music && foreground) {
            val player = music ?: MediaPlayer.create(context, R.raw.music_calm)?.apply {
                isLooping = true
                setVolume(0.35f, 0.35f)
                music = this
            }
            player?.start()
        } else {
            // Released, not paused, so nothing holds the audio hardware while the game is away.
            music?.release()
            music = null
        }
    }

    private fun vibrate(millis: Long) {
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        if (Build.VERSION.SDK_INT >= 26) device.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
        else @Suppress("DEPRECATION") device.vibrate(millis)
    }
}
