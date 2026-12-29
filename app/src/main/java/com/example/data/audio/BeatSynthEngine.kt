package com.example.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.Beat
import com.example.data.model.BeatSynthPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class PlaybackState(
    val beatId: String? = null,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentSecond: Int = 0,
    val durationSecond: Int = 0,
)

/**
 * Procedural 4-bar studio instrumental synthesizer.
 * Plays unique musical patterns (808 sub bass, kick, snare/clap, swinging hi-hats,
 * and minor-key chords) matching each beat's BPM, root key, and genre preset.
 * Also exports real playable 16-bit PCM .wav files for free downloads and licensed beats.
 */
class BeatSynthEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    @Volatile
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private var currentPcm: ShortArray = ShortArray(0)
    private var currentBeat: Beat? = null
    private var currentSampleOffset: Int = 0
    private val pcmCache = mutableMapOf<String, ShortArray>()

    fun togglePlayPause(beat: Beat) {
        val state = _playbackState.value
        if (state.beatId == beat.id && state.isPlaying) {
            pause()
        } else if (state.beatId == beat.id && !state.isPlaying) {
            resume()
        } else {
            playBeat(beat, 0f)
        }
    }

    fun playBeat(beat: Beat, startProgress: Float = 0f) {
        stopInternal()
        currentBeat = beat
        val pcm = pcmCache.getOrPut(beat.id) { synthesizeLoop(beat, bars = 4) }
        currentPcm = pcm
        val safeProgress = startProgress.coerceIn(0f, 0.99f)
        currentSampleOffset = (pcm.size * safeProgress).toInt().coerceIn(0, (pcm.size - 1).coerceAtLeast(0))

        _playbackState.value = PlaybackState(
            beatId = beat.id,
            isPlaying = true,
            progress = safeProgress,
            currentSecond = (beat.durationSeconds * safeProgress).toInt(),
            durationSecond = beat.durationSeconds,
        )
        startStreamingLoop(beat)
    }

    fun pause() {
        playbackJob?.cancel()
        playbackJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        _playbackState.value = _playbackState.value.copy(isPlaying = false)
    }

    fun resume() {
        val beat = currentBeat ?: return
        if (currentPcm.isEmpty()) {
            playBeat(beat, _playbackState.value.progress)
            return
        }
        _playbackState.value = _playbackState.value.copy(isPlaying = true)
        startStreamingLoop(beat)
    }

    fun seekTo(progress: Float) {
        val beat = currentBeat ?: return
        if (currentPcm.isEmpty()) return
        val clamped = progress.coerceIn(0f, 0.99f)
        currentSampleOffset = (currentPcm.size * clamped).toInt().coerceIn(0, currentPcm.size - 1)
        _playbackState.value = _playbackState.value.copy(
            progress = clamped,
            currentSecond = (beat.durationSeconds * clamped).toInt(),
        )
    }

    fun release() {
        stopInternal()
        pcmCache.clear()
    }

    private fun stopInternal() {
        playbackJob?.cancel()
        playbackJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        _playbackState.value = _playbackState.value.copy(isPlaying = false)
    }

    private fun startStreamingLoop(beat: Beat) {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            }

            audioTrack = track
            try {
                track?.play()
            } catch (_: Exception) {
            }

            val chunkSamples = 1024
            val buffer = ShortArray(chunkSamples)
            val totalLoopSamples = currentPcm.size
            if (totalLoopSamples <= 0) return@launch

            val virtualDurationSamples = (beat.durationSeconds * sampleRate).coerceAtLeast(totalLoopSamples)
            var virtualOffset = (_playbackState.value.progress * virtualDurationSamples).toLong()

            while (isActive) {
                for (i in 0 until chunkSamples) {
                    val idx = (currentSampleOffset + i) % totalLoopSamples
                    buffer[i] = currentPcm[idx]
                }
                currentSampleOffset = (currentSampleOffset + chunkSamples) % totalLoopSamples
                virtualOffset = (virtualOffset + chunkSamples) % virtualDurationSamples

                if (track != null) {
                    try {
                        track.write(buffer, 0, chunkSamples)
                    } catch (_: Exception) {
                        delay(45)
                    }
                } else {
                    // Fallback clock progression for headless/JVM environments
                    delay((chunkSamples * 1000L) / sampleRate)
                }

                val newProgress = virtualOffset.toFloat() / virtualDurationSamples.toFloat()
                _playbackState.value = PlaybackState(
                    beatId = beat.id,
                    isPlaying = true,
                    progress = newProgress,
                    currentSecond = (beat.durationSeconds * newProgress).toInt(),
                    durationSecond = beat.durationSeconds,
                )
            }
        }
    }

    /**
     * Generates and writes a valid 16-bit mono RIFF/WAVE file containing an 8-bar master cut.
     */
    suspend fun exportBeatToWav(beat: Beat, outputFile: File): File = withContext(Dispatchers.IO) {
        outputFile.parentFile?.mkdirs()
        val pcm = synthesizeLoop(beat, bars = 8)
        writeWavFile(outputFile, pcm, sampleRate)
        outputFile
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun synthesizeLoop(beat: Beat, bars: Int): ShortArray {
        val stepSeconds = 60.0 / beat.bpm / 4.0 // 16th note
        val totalSteps = bars * 16
        val totalSamples = (totalSteps * stepSeconds * sampleRate).toInt().coerceAtLeast(sampleRate)
        val mix = FloatArray(totalSamples)
        val rng = Random(beat.id.hashCode())

        val kickSteps: Set<Int>
        val snareSteps: Set<Int>
        val hatStepPattern: (Int) -> Float
        val bassNotes: IntArray
        val chordRoots: IntArray
        val swingAmount: Double

        when (beat.synthPreset) {
            BeatSynthPreset.TRAP_DARK -> {
                kickSteps = setOf(0, 7, 10, 14)
                snareSteps = setOf(4, 12)
                hatStepPattern = { s -> if (s in listOf(6, 7, 15)) 0.34f else if (s % 2 == 0) 0.25f else 0.14f }
                bassNotes = intArrayOf(0, 0, -2, -4)
                chordRoots = intArrayOf(0, 0, -2, -4)
                swingAmount = 0.0
            }
            BeatSynthPreset.DRILL_SLIDE -> {
                kickSteps = setOf(0, 6, 11)
                snareSteps = setOf(4, 13)
                hatStepPattern = { s -> if (s in listOf(0, 3, 6, 8, 10, 12, 15)) 0.28f else 0.08f }
                bassNotes = intArrayOf(0, 0, 3, -2)
                chordRoots = intArrayOf(0, 3, -2, -1)
                swingAmount = 0.02
            }
            BeatSynthPreset.AFRO_GROOVE -> {
                kickSteps = setOf(0, 4, 8, 12)
                snareSteps = setOf(3, 6, 11, 14)
                hatStepPattern = { s -> if (s % 2 == 1) 0.22f else 0.12f }
                bassNotes = intArrayOf(0, 5, 3, 7)
                chordRoots = intArrayOf(0, 5, 3, 7)
                swingAmount = 0.08
            }
            BeatSynthPreset.RNB_VELVET -> {
                kickSteps = setOf(0, 6, 10)
                snareSteps = setOf(4, 12)
                hatStepPattern = { s -> if (s % 2 == 0) 0.18f else 0.07f }
                bassNotes = intArrayOf(0, -4, -2, -5)
                chordRoots = intArrayOf(0, -4, -2, -5)
                swingAmount = 0.06
            }
            BeatSynthPreset.LOFI_VINYL -> {
                kickSteps = setOf(0, 7, 10)
                snareSteps = setOf(4, 12)
                hatStepPattern = { s -> if (s % 2 == 0) 0.16f else 0.09f }
                bassNotes = intArrayOf(0, 5, -2, 3)
                chordRoots = intArrayOf(0, 5, -2, 3)
                swingAmount = 0.14
            }
            BeatSynthPreset.BOOMBAP_RAW -> {
                kickSteps = setOf(0, 3, 8, 10)
                snareSteps = setOf(4, 12)
                hatStepPattern = { s -> if (s % 2 == 0) 0.24f else 0.13f }
                bassNotes = intArrayOf(0, 0, -5, -2)
                chordRoots = intArrayOf(0, 0, -5, -2)
                swingAmount = 0.11
            }
        }

        for (bar in 0 until bars) {
            val chordOffset = chordRoots[bar % chordRoots.size]
            val chordStartSample = (bar * 16 * stepSeconds * sampleRate).toInt()
            val chordDur = (16 * stepSeconds * sampleRate).toInt()
            addMinorChordPad(mix, chordStartSample, chordDur, beat.rootMidi + 12 + chordOffset, beat.synthPreset)

            val bassOffset = bassNotes[bar % bassNotes.size]
            val bassFreq = midiToFreq(beat.rootMidi - 12 + bassOffset)

            for (step in 0 until 16) {
                val swingShift = if (step % 2 == 1) stepSeconds * swingAmount else 0.0
                val startSample = (((bar * 16 + step) * stepSeconds + swingShift) * sampleRate).toInt()
                if (startSample >= totalSamples) continue

                if (step in kickSteps) {
                    val isDrill = beat.synthPreset == BeatSynthPreset.DRILL_SLIDE
                    addKickAnd808(
                        mix,
                        startSample,
                        bassFreq,
                        slideUp = isDrill && step == 11,
                        punch = if (beat.synthPreset == BeatSynthPreset.LOFI_VINYL) 0.55f else 0.78f,
                    )
                }

                if (step in snareSteps) {
                    addSnare(
                        mix,
                        startSample,
                        rng,
                        isRim = beat.synthPreset == BeatSynthPreset.AFRO_GROOVE,
                        gain = if (beat.synthPreset == BeatSynthPreset.RNB_VELVET) 0.34f else 0.45f,
                    )
                }

                val hatGain = hatStepPattern(step)
                if (hatGain > 0f) {
                    addHiHat(mix, startSample, rng, hatGain)
                }

                // Subtle melodic pluck accent
                if (step == 0 || step == 6 || (beat.synthPreset == BeatSynthPreset.AFRO_GROOVE && step == 12)) {
                    val interval = when (step) {
                        0 -> 0
                        6 -> 7
                        else -> 3
                    }
                    addPluck(mix, startSample, midiToFreq(beat.rootMidi + 24 + chordOffset + interval), 0.14f)
                }
            }
        }

        // Soft analog limiter + convert to 16-bit PCM
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val limited = tanh(mix[i].toDouble() * 1.15).toFloat()
            out[i] = (limited * 29000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun addKickAnd808(mix: FloatArray, start: Int, bassFreq: Double, slideUp: Boolean, punch: Float) {
        val len = (sampleRate * 0.42).toInt()
        var phase = 0.0
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val pitchEnv = 115.0 * exp(-t * 32.0)
            val glide = if (slideUp && t > 0.08) bassFreq * 1.5 else bassFreq
            val freq = glide + pitchEnv
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 5.2)
            mix[idx] += (sin(phase) * env * punch).toFloat()
        }
    }

    private fun addSnare(mix: FloatArray, start: Int, rng: Random, isRim: Boolean, gain: Float) {
        val len = (sampleRate * if (isRim) 0.08 else 0.15).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = exp(-t * if (isRim) 42.0 else 20.0)
            val tone = sin(2.0 * PI * (if (isRim) 480.0 else 190.0) * t) * exp(-t * 35.0)
            val noise = (rng.nextFloat() * 2f - 1f)
            mix[idx] += ((noise * 0.65f + tone.toFloat() * 0.55f) * env.toFloat() * gain)
        }
    }

    private fun addHiHat(mix: FloatArray, start: Int, rng: Random, gain: Float) {
        val len = (sampleRate * 0.045).toInt()
        var prev = 0f
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 68.0).toFloat()
            val n = rng.nextFloat() * 2f - 1f
            val hp = n - prev * 0.85f
            prev = n
            mix[idx] += hp * env * gain
        }
    }

    private fun addMinorChordPad(mix: FloatArray, start: Int, dur: Int, rootMidi: Int, preset: BeatSynthPreset) {
        val f1 = midiToFreq(rootMidi)
        val f2 = midiToFreq(rootMidi + 3) // minor third
        val f3 = midiToFreq(rootMidi + 7) // fifth
        val f4 = midiToFreq(rootMidi + 10) // minor 7th
        val gain = if (preset == BeatSynthPreset.RNB_VELVET || preset == BeatSynthPreset.LOFI_VINYL) 0.085f else 0.055f

        for (i in 0 until dur) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val norm = i.toDouble() / dur
            val attack = (t / 0.08).coerceIn(0.0, 1.0)
            val release = ((1.0 - norm) / 0.25).coerceIn(0.0, 1.0)
            val env = attack * release
            val vibrato = if (preset == BeatSynthPreset.LOFI_VINYL) 1.0 + 0.004 * sin(2.0 * PI * 3.5 * t) else 1.0
            val sig = (
                sin(2.0 * PI * f1 * vibrato * t) +
                    sin(2.0 * PI * f2 * vibrato * t) +
                    sin(2.0 * PI * f3 * vibrato * t) * 0.75 +
                    sin(2.0 * PI * f4 * vibrato * t) * 0.6
                ) * 0.25
            mix[idx] += (sig * env * gain).toFloat()
        }
    }

    private fun addPluck(mix: FloatArray, start: Int, freq: Double, gain: Float) {
        val len = (sampleRate * 0.28).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 11.0)
            val sig = sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 2.0 * t)
            mix[idx] += (sig * env * gain).toFloat()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val byteRate = sampleRate * 2
        val dataSize = pcm.size * 2
        val totalSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(totalSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            pcm.forEach { pcmBytes.putShort(it) }
            fos.write(pcmBytes.array())
        }
    }
}
