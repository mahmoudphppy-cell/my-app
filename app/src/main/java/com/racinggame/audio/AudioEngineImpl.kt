package com.racinggame.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import com.racinggame.engine.AudioEngine
import com.racinggame.R

/**
 * تنفيذ محرك الصوت - الموسيقى والمؤثرات الصوتية
 */
class AudioEngineImpl(private val context: Context) : AudioEngine {

    private lateinit var soundPool: SoundPool
    private lateinit var mediaPlayer: MediaPlayer
    private val soundIds = mutableMapOf<SoundEffect, Int>()
    private var musicVolume = 0.7f
    private var soundVolume = 0.8f
    private var currentMusicTrack: MusicTrack? = null
    private var isMusicPaused = false

    init {
        setupAudioAttributes()
        loadSounds()
    }

    private fun setupAudioAttributes() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(audioAttributes)
            .build()

        mediaPlayer = MediaPlayer()
        mediaPlayer.setAudioAttributes(audioAttributes)
        mediaPlayer.setLooping(true)
    }

    private fun loadSounds() {
        soundIds[SoundEffect.ENGINE_START] = soundPool.load(context, R.raw.engine_start, 1)
        soundIds[SoundEffect.ENGINE_REV] = soundPool.load(context, R.raw.engine_rev, 1)
        soundIds[SoundEffect.TIRE_SCREECH] = soundPool.load(context, R.raw.tire_screech, 1)
        soundIds[SoundEffect.COLLISION] = soundPool.load(context, R.raw.collision, 1)
        soundIds[SoundEffect.NITRO] = soundPool.load(context, R.raw.nitro, 1)
        soundIds[SoundEffect.VICTORY] = soundPool.load(context, R.raw.victory, 1)
        soundIds[SoundEffect.COUNTDOWN_BEEP] = soundPool.load(context, R.raw.countdown_beep, 1)
    }

    override fun playMusic(track: MusicTrack) {
        if (currentMusicTrack == track && mediaPlayer.isPlaying) return

        val resId = when (track) {
            MusicTrack.MENU_THEME -> R.raw.menu_theme
            MusicTrack.RACE_THEME -> R.raw.race_theme
            MusicTrack.VICTORY_THEME -> R.raw.victory_theme
        }

        mediaPlayer.reset()
        try {
            mediaPlayer = MediaPlayer.create(context, resId)
            mediaPlayer.setLooping(true)
            mediaPlayer.setVolume(musicVolume, musicVolume)
            mediaPlayer.start()
            currentMusicTrack = track
            isMusicPaused = false
        } catch (e: Exception) {
            // Fallback - create silent player
            mediaPlayer = MediaPlayer()
        }
    }

    override fun playSound(effect: SoundEffect) {
        val soundId = soundIds[effect] ?: return
        soundPool.play(soundId, soundVolume, soundVolume, 1, 0, 1f)
    }

    override fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        mediaPlayer.setVolume(musicVolume, musicVolume)
    }

    override fun setSoundVolume(volume: Float) {
        soundVolume = volume.coerceIn(0f, 1f)
    }

    override fun pause() {
        if (mediaPlayer.isPlaying) {
            mediaPlayer.pause()
            isMusicPaused = true
        }
        soundPool.autoPause()
    }

    override fun resume() {
        if (isMusicPaused) {
            mediaPlayer.start()
            isMusicPaused = false
        }
        soundPool.autoResume()
    }

    override fun release() {
        mediaPlayer.stop()
        mediaPlayer.release()
        soundPool.release()
        soundIds.clear()
    }
}