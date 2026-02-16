package com.speechtutor.app.data

import com.google.common.truth.Truth.assertThat
import com.speechtutor.app.data.audio.RecordingConfig
import org.junit.Test

/**
 * Unit tests for AudioRecorder functionality.
 * Note: Full recording tests require Android instrumentation tests.
 */
class AudioRecorderTest {

    @Test
    fun `default recording config has 16kHz sample rate for Whisper`() {
        val config = RecordingConfig()

        assertThat(config.sampleRate).isEqualTo(16000) // Required for Whisper
    }

    @Test
    fun `max duration is 2 minutes`() {
        val config = RecordingConfig()

        assertThat(config.maxDurationMs).isEqualTo(120_000L)
    }

    @Test
    fun `sample rate is 16kHz for Whisper compatibility`() {
        val config = RecordingConfig()

        assertThat(config.sampleRate).isEqualTo(16000)
    }
}

/**
 * Tests for audio processing utilities.
 */
class AudioProcessingTest {

    @Test
    fun `convertBytesToPcmFloat normalizes audio correctly`() {
        // 16-bit PCM bytes: [0x00, 0x40] = 16384 (half of max 32768)
        val bytes = byteArrayOf(0x00, 0x40)
        
        val floats = convertBytesToPcmFloat(bytes)
        
        assertThat(floats).hasLength(1)
        assertThat(floats[0]).isWithin(0.01f).of(0.5f) // Should be ~0.5 normalized
    }

    @Test
    fun `convertBytesToPcmFloat handles silence`() {
        val bytes = byteArrayOf(0x00, 0x00, 0x00, 0x00)
        
        val floats = convertBytesToPcmFloat(bytes)
        
        assertThat(floats).hasLength(2)
        assertThat(floats[0]).isEqualTo(0f)
        assertThat(floats[1]).isEqualTo(0f)
    }

    @Test
    fun `calculateRmsLevel returns 0 for silence`() {
        val silentAudio = floatArrayOf(0f, 0f, 0f, 0f)
        
        val rms = calculateRmsLevel(silentAudio)
        
        assertThat(rms).isEqualTo(0f)
    }

    @Test
    fun `calculateRmsLevel returns positive value for audio`() {
        val audio = floatArrayOf(0.5f, -0.5f, 0.5f, -0.5f)
        
        val rms = calculateRmsLevel(audio)
        
        assertThat(rms).isGreaterThan(0f)
    }

    @Test
    fun `isSilent returns true for low RMS`() {
        val silentAudio = floatArrayOf(0.001f, -0.001f, 0.001f, -0.001f)
        
        val result = isSilent(silentAudio, threshold = 0.01f)
        
        assertThat(result).isTrue()
    }

    @Test
    fun `isSilent returns false for normal speech`() {
        val speechAudio = floatArrayOf(0.3f, -0.2f, 0.4f, -0.3f)
        
        val result = isSilent(speechAudio, threshold = 0.01f)
        
        assertThat(result).isFalse()
    }

    // Helper functions that will be implemented
    private fun convertBytesToPcmFloat(bytes: ByteArray): FloatArray {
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

    private fun calculateRmsLevel(audio: FloatArray): Float {
        if (audio.isEmpty()) return 0f
        val sumOfSquares = audio.map { it * it }.sum()
        return kotlin.math.sqrt(sumOfSquares / audio.size)
    }

    private fun isSilent(audio: FloatArray, threshold: Float): Boolean {
        return calculateRmsLevel(audio) < threshold
    }
}
