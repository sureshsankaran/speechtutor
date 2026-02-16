package com.speechtutor.app.data.ai

import android.content.Context
import android.util.Log
import com.whispercpp.whisper.WhisperContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "WhisperTranscriber"

/**
 * Handles speech-to-text transcription using whisper.cpp (offline).
 * Uses the tiny.en model (~75MB) for on-device recognition with excellent accuracy.
 */
@Singleton
class WhisperTranscriber @Inject constructor(
    private val context: Context
) {
    private var whisperContext: WhisperContext? = null
    private var isInitialized = false

    companion object {
        // Sample rate must match recording config (16kHz) - Whisper expects this
        const val SAMPLE_RATE = 16000f
        
        // Model path in assets
        const val MODEL_PATH = "models/ggml-tiny.en.bin"
    }

    /**
     * Initialize Whisper with the English model.
     * Model is loaded from assets.
     */
    suspend fun initialize(): Result<Unit> = withContext(Dispatchers.IO) {
        if (isInitialized && whisperContext != null) {
            return@withContext Result.success(Unit)
        }

        try {
            Log.d(TAG, "Initializing Whisper model from $MODEL_PATH...")
            
            val startTime = System.currentTimeMillis()
            whisperContext = WhisperContext.createContextFromAsset(
                context.assets,
                MODEL_PATH
            )
            val loadTime = System.currentTimeMillis() - startTime
            
            isInitialized = true
            Log.d(TAG, "Whisper initialized successfully in ${loadTime}ms")
            Log.d(TAG, "System info: ${WhisperContext.getSystemInfo()}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Whisper: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Transcribe PCM audio data to text.
     * @param audioData Raw PCM 16-bit mono audio at 16kHz
     * @return Transcribed text
     */
    suspend fun transcribe(audioData: ByteArray): Result<String> = withContext(Dispatchers.IO) {
        val ctx = whisperContext
        if (!isInitialized || ctx == null) {
            return@withContext Result.failure(IllegalStateException("Whisper not initialized. Call initialize() first."))
        }

        try {
            Log.d(TAG, "Starting transcription of ${audioData.size} bytes...")
            
            // Convert PCM 16-bit to float array normalized to [-1.0, 1.0]
            val floatData = convertPcmToFloat(audioData)
            Log.d(TAG, "Converted to ${floatData.size} float samples (${floatData.size / SAMPLE_RATE}s of audio)")
            
            val startTime = System.currentTimeMillis()
            
            // Transcribe without timestamps for cleaner output
            val text = ctx.transcribeData(floatData, printTimestamp = false)
            
            val transcribeTime = System.currentTimeMillis() - startTime
            Log.d(TAG, "Transcription complete in ${transcribeTime}ms: ${text.take(100)}...")
            
            // Clean up the text (remove leading/trailing whitespace)
            Result.success(text.trim())
        } catch (e: Exception) {
            Log.e(TAG, "Transcription failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Convert PCM 16-bit audio to float array.
     * Whisper expects float samples in range [-1.0, 1.0]
     */
    private fun convertPcmToFloat(pcmData: ByteArray): FloatArray {
        // PCM 16-bit = 2 bytes per sample, little-endian
        val numSamples = pcmData.size / 2
        val floatArray = FloatArray(numSamples)
        
        val buffer = ByteBuffer.wrap(pcmData).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until numSamples) {
            val sample = buffer.getShort().toInt()
            // Normalize to [-1.0, 1.0]
            floatArray[i] = sample / 32768.0f
        }
        
        return floatArray
    }

    /**
     * Check if Whisper is ready for transcription.
     */
    fun isReady(): Boolean = isInitialized && whisperContext != null

    /**
     * Release resources.
     */
    suspend fun release() = withContext(Dispatchers.IO) {
        try {
            whisperContext?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing Whisper context: ${e.message}")
        }
        whisperContext = null
        isInitialized = false
    }
}
