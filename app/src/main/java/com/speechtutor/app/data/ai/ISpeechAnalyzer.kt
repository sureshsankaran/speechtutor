package com.speechtutor.app.data.ai

import com.speechtutor.app.domain.model.*
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface for speech analysis functionality.
 * Allows for easy testing with fake implementations.
 */
interface ISpeechAnalyzer {
    /**
     * Observable state of the AI models.
     */
    val modelState: StateFlow<ModelState>

    /**
     * Observable state of the analysis process.
     */
    val analysisState: StateFlow<AnalysisState>

    /**
     * Initialize the SDK and register backends.
     */
    suspend fun initialize()

    /**
     * Download and load required models.
     */
    suspend fun loadModels()

    /**
     * Check if models are ready for analysis.
     */
    fun isReady(): Boolean

    /**
     * Analyze a speech recording and generate feedback.
     *
     * @param audioData Raw PCM audio data
     * @param durationSeconds Duration of the recording in seconds
     * @param previousIssues Issues from previous attempts for comparison
     * @param attemptNumber The attempt number in the current session
     * @return Result containing the SpeechAttempt with feedback
     */
    suspend fun analyzeSpeech(
        audioData: ByteArray,
        durationSeconds: Int,
        previousIssues: List<FeedbackItem>?,
        attemptNumber: Int
    ): Result<SpeechAttempt>

    /**
     * Reset the analysis state to Idle.
     */
    fun reset()
}
