package com.example.audio

import android.app.Application
import android.content.Context
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.data.SettingsManager
import kotlinx.coroutines.SupervisorJob
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.model.MapTheme
import com.example.model.ScreenState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Singleton
class GameAudioManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsManager: SettingsManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    var onAudioRefreshNeeded: (() -> Unit)? = null

    var isMusicEnabled by mutableStateOf(settingsManager.getBoolean("music_enabled", true))
        private set

    var isSfxEnabled by mutableStateOf(settingsManager.getBoolean("sfx_enabled", true))
        private set

    private var mediaPlayer: MediaPlayer? = null
    private var currentPlayingTrack: String? = null
    private var bgmJob: Job? = null
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var speechPlayer: MediaPlayer? = null
    private var lastHitSoundTime = 0L

    fun updateMusicEnabled(enabled: Boolean) {
        isMusicEnabled = enabled
        settingsManager.saveBoolean("music_enabled", enabled)
        if (enabled) {
            val track = currentPlayingTrack
            currentPlayingTrack = null
            if (track != null) {
                playBgm(track)
            } else {
                onAudioRefreshNeeded?.invoke()
            }
        } else {
            stopMediaPlayerOnly()
            stopSynthEngine()
        }
    }

    fun updateSfxEnabled(enabled: Boolean) {
        isSfxEnabled = enabled
        settingsManager.saveBoolean("sfx_enabled", enabled)
    }

    fun playSpeech(assetName: String) {
        if (!isSfxEnabled) return
        stopSpeech()
        scope.launch(Dispatchers.IO) {
            try {
                val assetFd = context.assets.openFd(assetName)
                if (assetFd.length > 0) {
                    val mp = MediaPlayer().apply {
                        setDataSource(assetFd.fileDescriptor, assetFd.startOffset, assetFd.length)
                        prepare()
                        start()
                    }
                    withContext(Dispatchers.Main) {
                        speechPlayer = mp
                    }
                }
            } catch (e: Exception) {
                // Speech file missing or error
            }
        }
    }

    fun stopSpeech() {
        try {
            speechPlayer?.stop()
            speechPlayer?.release()
        } catch (e: Exception) {}
        speechPlayer = null
    }

    fun playSynthSfxThrottled(type: String, throttleMs: Long = 60L) {
        val now = System.currentTimeMillis()
        if (now - lastHitSoundTime > throttleMs) {
            lastHitSoundTime = now
            playSynthSfx(type)
        }
    }

    fun playSynthSfx(type: String) {
        if (!isSfxEnabled) return
        scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val durationMs = when (type) {
                "arrow" -> 120
                "fire" -> 220
                "holy" -> 200
                "zap" -> 160
                "hit_arrow" -> 70
                "hit_fire" -> 260
                "hit_holy" -> 200
                "hit_zap" -> 140
                "hit_default" -> 80
                "meteor" -> 450
                "player_hit" -> 180
                "player_dodge" -> 140
                "levelup" -> 450
                else -> 100
            }
            val samplesCount = (sampleRate * (durationMs / 1000f)).toInt()
            val buffer = ByteArray(samplesCount)
            val random = java.util.Random()
            
            for (i in 0 until samplesCount) {
                val t = i.toDouble() / sampleRate
                val progress = i.toFloat() / samplesCount
                val envelope = 1.0f - progress
                
                val sampleVal: Int = when (type) {
                    "arrow" -> {
                        (random.nextInt(60) - 30)
                    }
                    "fire" -> {
                        val freq = 150f + (1.0f - progress) * 250f
                        val wave = if (sin(2.0 * Math.PI * freq * t) > 0.0) 30 else -30
                        val noise = random.nextInt(40) - 20
                        (wave * 0.5f + noise * 0.5f).toInt()
                    }
                    "holy" -> {
                        val wave1 = sin(2.0 * Math.PI * 523.25 * t) * 20
                        val wave2 = sin(2.0 * Math.PI * 659.25 * t) * 15
                        (wave1 + wave2).toInt()
                    }
                    "zap" -> {
                        val freq = 1800f - progress * 1300f
                        if (sin(2.0 * Math.PI * freq * t) > 0.0) 30 else -30
                    }
                    "hit_arrow" -> {
                        val noise = random.nextInt(70) - 35
                        val freq = 1100f - progress * 700f
                        val wave = if (sin(2.0 * Math.PI * freq * t) > 0.0) 25 else -25
                        (wave * 0.3f + noise * 0.7f).toInt()
                    }
                    "hit_fire" -> {
                        val noise = random.nextInt(80) - 40
                        val freq = 90f + (1f - progress) * 130f
                        val wave = if (sin(2.0 * Math.PI * freq * t) > 0.0) 35 else -35
                        (wave * 0.4f + noise * 0.6f).toInt()
                    }
                    "hit_holy" -> {
                        val freq = 987.77f // B5
                        val vibrato = 1f + sin(t * 60.0).toFloat() * 0.15f
                        (sin(2.0 * Math.PI * (freq * vibrato) * t) * 35).toInt()
                    }
                    "hit_zap" -> {
                        val freq = 1400f * (1f - progress * 0.4f)
                        val wave = if (sin(2.0 * Math.PI * freq * t) > 0.0) 30 else -30
                        val noise = if (random.nextFloat() < 0.25f) 35 else -35
                        (wave * 0.6f + noise * 0.4f).toInt()
                    }
                    "hit_default" -> {
                        (random.nextInt(60) - 30)
                    }
                    "meteor" -> {
                        val noise = random.nextInt(100) - 50
                        val freq = 55f + (1f - progress) * 75f
                        val wave = if (sin(2.0 * Math.PI * freq * t) > 0.0) 45 else -45
                        (wave * 0.3f + noise * 0.7f).toInt()
                    }
                    "player_hit" -> {
                        val freq = 98f // G2
                        if (sin(2.0 * Math.PI * freq * t) > 0.0) 40 else -40
                    }
                    "player_dodge" -> {
                        val freq = 300f + progress * 500f
                        (sin(2.0 * Math.PI * freq * t) * 25).toInt()
                    }
                    "levelup" -> {
                        val freq = when {
                            progress < 0.25f -> 523.25f
                            progress < 0.5f -> 659.25f
                            progress < 0.75f -> 783.99f
                            else -> 1046.50f
                        }
                        (sin(2.0 * Math.PI * freq * t) * 35).toInt()
                    }
                    else -> 0
                }
                buffer[i] = ((sampleVal * envelope) + 128).toInt().toByte()
            }
            try {
                val track = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_8BIT,
                    samplesCount,
                    AudioTrack.MODE_STATIC
                )
                track.write(buffer, 0, buffer.size)
                track.play()
                delay(durationMs.toLong() + 30)
                track.stop()
                track.release()
            } catch (e: Exception) {
                // Fallback / ignore when AudioTrack limit is hit
            }
        }
    }

    fun stopSynthEngine() {
        synthJob?.cancel()
        synthJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {}
        audioTrack = null
    }

    fun stopMediaPlayerOnly() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {}
        mediaPlayer = null
    }

    fun stopAllAudio() {
        bgmJob?.cancel()
        bgmJob = null
        stopMediaPlayerOnly()
        stopSynthEngine()
        currentPlayingTrack = null
    }

    fun playBgm(assetName: String) {
        if (currentPlayingTrack == assetName) return
        currentPlayingTrack = assetName

        bgmJob?.cancel()
        stopMediaPlayerOnly()

        if (!isMusicEnabled) return

        bgmJob = scope.launch(Dispatchers.IO) {
            try {
                val assetFd = context.assets.openFd(assetName)
                if (assetFd.length > 0) {
                    val mp = MediaPlayer().apply {
                        setDataSource(assetFd.fileDescriptor, assetFd.startOffset, assetFd.length)
                        isLooping = true
                        prepare()
                        start()
                    }
                    withContext(Dispatchers.Main) {
                        if (currentPlayingTrack == assetName) {
                            mediaPlayer = mp
                            stopSynthEngine()
                        } else {
                            mp.stop()
                            mp.release()
                        }
                    }
                } else {
                    assetFd.close()
                    withContext(Dispatchers.Main) {
                        if (currentPlayingTrack == assetName) {
                            startSynthEngineFor(assetName)
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (currentPlayingTrack == assetName) {
                        startSynthEngineFor(assetName)
                    }
                }
            }
        }
    }

    private fun startSynthEngineFor(trackName: String) {
        stopSynthEngine()

        val isTown = trackName.contains("town") || trackName.contains("menu")
        val isBoss = trackName.contains("boss")

        val melody = if (isTown) {
            listOf(261.63f, 329.63f, 392.00f, 440.00f, 392.00f, 329.63f, 349.23f, 293.66f)
        } else if (isBoss) {
            listOf(146.83f, 155.56f, 207.65f, 196.00f, 146.83f, 155.56f, 130.81f, 138.59f)
        } else {
            listOf(220.00f, 261.63f, 329.63f, 293.66f, 220.00f, 261.63f, 293.66f, 311.13f)
        }

        synthJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 16000
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_8BIT
            ).coerceAtLeast(4000)

            val track = try {
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_8BIT,
                    bufferSize,
                    AudioTrack.MODE_STREAM
                )
            } catch (e: Exception) {
                return@launch
            }
            audioTrack = track
            try {
                track.play()
            } catch (e: java.lang.Exception) {
                return@launch
            }

            var noteIndex = 0
            val noteLengthMs = if (isTown) 320 else if (isBoss) 240 else 200
            val samplesPerNote = (sampleRate * (noteLengthMs / 1000f)).toInt()
            val buffer = ByteArray(samplesPerNote)

            try {
                while (isActive) {
                    val freq = melody[noteIndex % melody.size]
                    for (i in 0 until samplesPerNote) {
                        val t = i.toDouble() / sampleRate
                        val rawVal = if (Math.sin(2.0 * Math.PI * freq * t) > 0.0) 35 else -35
                        val envelope = 1.0f - (i.toFloat() / samplesPerNote)
                        buffer[i] = (rawVal * envelope + 128).toInt().toByte()
                    }
                    track.write(buffer, 0, buffer.size)
                    noteIndex++
                    delay(noteLengthMs.toLong())
                }
            } catch (e: Exception) {
                // exit
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (e: Exception) {}
            }
        }
    }

    fun triggerAudioRefresh(
        screenState: ScreenState,
        currentMapTheme: MapTheme,
        runStageLevel: Int,
        hasBoss: Boolean
    ) {
        scope.launch {
            when (screenState) {
                ScreenState.MainMenu -> {
                    playBgm("town1_bgm.mp3")
                }
                ScreenState.Town -> {
                    playBgm("town2_bgm.mp3")
                }
                ScreenState.ActiveGame -> {
                    if (hasBoss) {
                        if (runStageLevel <= 15) {
                            playBgm("bgm_boss_1.mp3")
                        } else {
                            playBgm("bgm_boss_2.mp3")
                        }
                    } else {
                        when (currentMapTheme) {
                            MapTheme.ICE_TUNDRA, MapTheme.SUNKEN_LAGOON, MapTheme.CLOUD_SPIRE -> {
                                if (runStageLevel % 2 == 1) playBgm("bgm_theme_ice1.mp3") else playBgm("bgm_theme_ice2.mp3")
                            }
                            MapTheme.CASTLE_RUINS, MapTheme.ANCIENT_RUINS, MapTheme.DARK_OBBLI, MapTheme.MEK_LAB -> {
                                if (runStageLevel % 2 == 1) playBgm("bgm_theme_castle1.mp3") else playBgm("bgm_theme_castle2.mp3")
                            }
                            MapTheme.ABYSS_VOID, MapTheme.COSMIC_CORRIDOR, MapTheme.SHADOW_FEN, MapTheme.ACID_SWAMP -> {
                                if (runStageLevel % 2 == 1) playBgm("bgm_theme_abyss1.mp3") else playBgm("bgm_theme_abyss2.mp3")
                            }
                            else -> {
                                if (runStageLevel % 2 == 1) playBgm("bgm_battle1.mp3") else playBgm("bgm_battle2.mp3")
                            }
                        }
                    }
                }
                else -> {
                    playBgm("town1_bgm.mp3")
                }
            }
        }
    }
}
