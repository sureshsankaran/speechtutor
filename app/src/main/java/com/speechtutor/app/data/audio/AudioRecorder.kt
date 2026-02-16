package com.speechtutor.app.data.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Configuration for audio recording optimized for Whisper STT.
 */
data class RecordingConfig(
    val sampleRate: Int = 16000, // Whisper requires 16kHz
    val channelConfig: Int = AudioFormat.CHANNEL_IN_MONO,
    val audioFormat: Int = AudioFormat.ENCODING_PCM_16BIT,
    val maxDurationMs: Long = 120_000L // 2 minutes
) {
    val bufferSize: Int
        get() = maxOf(
            AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat),
            sampleRate * 2 // At least 1 second buffer
        )
}

/**
 * State emitted during recording.
 */
sealed class AudioRecordingState {
    data object Idle : AudioRecordingState()
    data class Recording(
        val elapsedMs: Long,
        val amplitude: Float,
        val audioData: ByteArray
    ) : AudioRecordingState() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Recording) return false
            return elapsedMs == other.elapsedMs && amplitude == other.amplitude
        }
        override fun hashCode(): Int = elapsedMs.hashCode()
    }
    data class Completed(val audioData: ByteArray, val durationMs: Long) : AudioRecordingState() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Completed) return false
            return durationMs == other.durationMs && audioData.contentEquals(other.audioData)
        }
        override fun hashCode(): Int = durationMs.hashCode()
    }
    data class Error(val message: String) : AudioRecordingState()
}

/**
 * Handles audio recording for speech input.
 * Records PCM audio at 16kHz mono for Whisper compatibility.
 */
@Singleton
class AudioRecorder @Inject constructor(
    @ApplicationContext private val context: Context
) : IAudioRecorder {
    private val config = RecordingConfig()
    private var audioRecord: AudioRecord? = null
    @Volatile
    private var shouldStop = false
    private var outputStream: ByteArrayOutputStream? = null
    private var recordingStartTime: Long = 0
    
    private val _recordingState = MutableStateFlow<AudioRecordingState>(AudioRecordingState.Idle)
    override val recordingState: StateFlow<AudioRecordingState> = _recordingState.asStateFlow()

    override fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    override suspend fun startRecording(): Flow<AudioRecordingState> = flow {
        if (!hasPermission()) {
            emit(AudioRecordingState.Error("Microphone permission not granted"))
            return@flow
        }

        try {
            shouldStop = false
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                config.sampleRate,
                config.channelConfig,
                config.audioFormat,
                config.bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                emit(AudioRecordingState.Error("Failed to initialize audio recorder"))
                return@flow
            }

            outputStream = ByteArrayOutputStream()
            val buffer = ByteArray(config.bufferSize)
            recordingStartTime = System.currentTimeMillis()

            audioRecord?.startRecording()
            _recordingState.value = AudioRecordingState.Recording(0, 0f, ByteArray(0))

            while (!shouldStop && currentCoroutineContext().isActive) {
                val elapsedMs = System.currentTimeMillis() - recordingStartTime
                
                // Auto-stop at max duration
                if (elapsedMs >= config.maxDurationMs) {
                    break
                }

                val bytesRead = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (bytesRead > 0) {
                    outputStream?.write(buffer, 0, bytesRead)
                    val amplitude = calculateAmplitude(buffer, bytesRead)
                    
                    val state = AudioRecordingState.Recording(
                        elapsedMs = elapsedMs,
                        amplitude = amplitude,
                        audioData = outputStream?.toByteArray() ?: ByteArray(0)
                    )
                    _recordingState.value = state
                    emit(state)
                }

                delay(50) // Update ~20 times per second
            }

            // Emit completed state
            val finalData = outputStream?.toByteArray() ?: ByteArray(0)
            val finalDuration = System.currentTimeMillis() - recordingStartTime
            val completed = AudioRecordingState.Completed(finalData, finalDuration)
            _recordingState.value = completed
            emit(completed)

        } catch (e: CancellationException) {
            // Handle cancellation - still emit completed with whatever we have
            val finalData = outputStream?.toByteArray() ?: ByteArray(0)
            val finalDuration = System.currentTimeMillis() - recordingStartTime
            if (finalData.isNotEmpty()) {
                val completed = AudioRecordingState.Completed(finalData, finalDuration)
                _recordingState.value = completed
                emit(completed)
            }
            throw e
        } catch (e: Exception) {
            val error = AudioRecordingState.Error("Recording failed: ${e.message}")
            _recordingState.value = error
            emit(error)
        } finally {
            stopRecordingInternal()
        }
    }.flowOn(Dispatchers.IO)

    override fun stopRecording() {
        shouldStop = true
    }

    private fun stopRecordingInternal() {
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            // Ignore cleanup errors
        }
        audioRecord = null
        outputStream = null
    }

    private fun calculateAmplitude(buffer: ByteArray, bytesRead: Int): Float {
        var sum = 0L
        val samples = bytesRead / 2
        for (i in 0 until samples) {
            val low = buffer[i * 2].toInt() and 0xFF
            val high = buffer[i * 2 + 1].toInt()
            val sample = (high shl 8) or low
            sum += sample * sample
        }
        val rms = kotlin.math.sqrt(sum.toDouble() / samples)
        return (rms / 32768f).toFloat().coerceIn(0f, 1f)
    }

    override fun reset() {
        _recordingState.value = AudioRecordingState.Idle
    }
}

/**
 * Audio processing utilities.
 */
object AudioUtils {
    
    fun convertBytesToPcmFloat(bytes: ByteArray): FloatArray {
        val shorts = bytes.size / 2
        val floats = FloatArray(shorts)
        for (i in 0 until shorts) {
            val low = bytes[i * 2].toInt() and 0xFF
            val high = bytes[i * 2 + 1].toInt()
            val sample = (high shl 8) or low
            floats[i] = sample / 32768f
        }
        return floats
    }

    fun calculateRmsLevel(audio: FloatArray): Float {
        if (audio.isEmpty()) return 0f
        val sumOfSquares = audio.map { it * it }.sum()
        return kotlin.math.sqrt(sumOfSquares / audio.size)
    }

    fun isSilent(audio: FloatArray, threshold: Float = 0.01f): Boolean {
        return calculateRmsLevel(audio) < threshold
    }

    fun detectSilenceRatio(audioBytes: ByteArray, threshold: Float = 0.01f): Float {
        val audio = convertBytesToPcmFloat(audioBytes)
        val chunkSize = 1600 // 100ms at 16kHz
        var silentChunks = 0
        var totalChunks = 0

        for (i in audio.indices step chunkSize) {
            val end = minOf(i + chunkSize, audio.size)
            val chunk = audio.sliceArray(i until end)
            if (isSilent(chunk, threshold)) {
                silentChunks++
            }
            totalChunks++
        }

        return if (totalChunks > 0) silentChunks.toFloat() / totalChunks else 1f
    }
}
