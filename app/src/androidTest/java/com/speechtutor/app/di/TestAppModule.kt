package com.speechtutor.app.di

import com.speechtutor.app.data.ai.ISpeechAnalyzer
import com.speechtutor.app.data.audio.AudioRecordingState
import com.speechtutor.app.data.audio.IAudioRecorder
import com.speechtutor.app.domain.model.*
import com.speechtutor.app.domain.repository.ProgressTracker
import com.speechtutor.app.domain.usecase.CalculatePaceUseCase
import com.speechtutor.app.domain.usecase.CountFillerWordsUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import javax.inject.Singleton

/**
 * Test module that provides fake implementations for E2E testing.
 * Replaces real implementations with controllable fakes.
 */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [AppModule::class]
)
object TestAppModule {

    // Shared state for controlling tests - accessible from test classes
    val testAudioRecorder = FakeAudioRecorder()
    val testSpeechAnalyzer = FakeSpeechAnalyzer()
    private var progressTracker: ProgressTracker? = null

    @Provides
    @Singleton
    fun provideAudioRecorder(): IAudioRecorder = testAudioRecorder

    @Provides
    @Singleton
    fun provideSpeechAnalyzer(): ISpeechAnalyzer = testSpeechAnalyzer

    @Provides
    @Singleton
    fun provideProgressTracker(): ProgressTracker {
        if (progressTracker == null) {
            progressTracker = ProgressTracker()
        }
        return progressTracker!!
    }
    
    fun resetProgressTracker() {
        progressTracker?.startNewSession()
    }

    @Provides
    @Singleton
    fun provideCalculatePaceUseCase(): CalculatePaceUseCase = CalculatePaceUseCase()

    @Provides
    @Singleton
    fun provideCountFillerWordsUseCase(): CountFillerWordsUseCase = CountFillerWordsUseCase()
}

/**
 * Fake AudioRecorder for testing that simulates recording behavior.
 * Can be controlled from tests to simulate various scenarios.
 * 
 * Implements IAudioRecorder interface directly (no context dependency).
 */
class FakeAudioRecorder : IAudioRecorder {
    
    private val _recordingState = MutableStateFlow<AudioRecordingState>(AudioRecordingState.Idle)
    override val recordingState: StateFlow<AudioRecordingState> = _recordingState.asStateFlow()

    private var _hasPermission = true
    private var _shouldFail = false
    private var _isRecording = false
    
    fun setHasPermission(value: Boolean) {
        _hasPermission = value
    }
    
    fun setShouldFail(value: Boolean) {
        _shouldFail = value
    }
    
    fun simulateRecordingState(state: AudioRecordingState) {
        _recordingState.value = state
    }
    
    fun simulateRecordingProgress(elapsedMs: Long, amplitude: Float = 0.5f) {
        _recordingState.value = AudioRecordingState.Recording(
            elapsedMs = elapsedMs,
            amplitude = amplitude,
            audioData = ByteArray((elapsedMs * 32).toInt().coerceAtLeast(1))
        )
    }
    
    fun resetTestState() {
        _hasPermission = true
        _shouldFail = false
        _isRecording = false
        _recordingState.value = AudioRecordingState.Idle
    }

    override fun hasPermission(): Boolean = _hasPermission

    override suspend fun startRecording(): Flow<AudioRecordingState> = flow {
        if (!_hasPermission) {
            emit(AudioRecordingState.Error("Microphone permission not granted"))
            return@flow
        }
        
        if (_shouldFail) {
            emit(AudioRecordingState.Error("Recording failed"))
            return@flow
        }

        _isRecording = true
        var elapsedMs = 0L
        val maxDurationMs = 120_000L
        
        while (_isRecording && elapsedMs < maxDurationMs) {
            val amplitude = (0.3f + (Math.random() * 0.4f)).toFloat()
            val state = AudioRecordingState.Recording(
                elapsedMs = elapsedMs,
                amplitude = amplitude,
                audioData = ByteArray((elapsedMs * 32).toInt().coerceAtLeast(1))
            )
            _recordingState.value = state
            emit(state)
            
            delay(100)
            elapsedMs += 100
        }
        
        val completed = AudioRecordingState.Completed(
            audioData = ByteArray(5000),
            durationMs = elapsedMs
        )
        _recordingState.value = completed
        emit(completed)
    }

    override fun stopRecording() {
        _isRecording = false
    }

    override fun reset() {
        _isRecording = false
        _recordingState.value = AudioRecordingState.Idle
    }
}

/**
 * Fake SpeechAnalyzer for testing that returns deterministic results.
 * 
 * Implements ISpeechAnalyzer interface directly (no context dependency).
 */
class FakeSpeechAnalyzer : ISpeechAnalyzer {
    
    private val _modelState = MutableStateFlow<ModelState>(ModelState.Ready)
    override val modelState: StateFlow<ModelState> = _modelState.asStateFlow()
    
    private val _analysisState = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    override val analysisState: StateFlow<AnalysisState> = _analysisState.asStateFlow()

    private var _simulatedDelayMs = 100L
    private var _shouldFail = false
    private var _customFeedback: SpeechFeedback? = null
    
    fun setModelState(state: ModelState) {
        _modelState.value = state
    }
    
    fun setAnalysisState(state: AnalysisState) {
        _analysisState.value = state
    }
    
    fun setShouldFail(value: Boolean) {
        _shouldFail = value
    }
    
    fun setSimulatedDelay(delayMs: Long) {
        _simulatedDelayMs = delayMs
    }
    
    fun setCustomFeedback(feedback: SpeechFeedback) {
        _customFeedback = feedback
    }
    
    fun resetTestState() {
        _modelState.value = ModelState.Ready
        _analysisState.value = AnalysisState.Idle
        _shouldFail = false
        _customFeedback = null
    }

    override suspend fun initialize() {
        // No-op for testing
    }

    override suspend fun loadModels() {
        _modelState.value = ModelState.Ready
    }

    override fun isReady(): Boolean = _modelState.value == ModelState.Ready

    override suspend fun analyzeSpeech(
        audioData: ByteArray,
        durationSeconds: Int,
        previousIssues: List<FeedbackItem>?,
        attemptNumber: Int
    ): Result<SpeechAttempt> {
        if (_shouldFail) {
            _analysisState.value = AnalysisState.Error("Analysis failed")
            return Result.failure(Exception("Analysis failed"))
        }

        _analysisState.value = AnalysisState.Transcribing
        delay(_simulatedDelayMs)
        
        val transcription = "Test transcription with some um and uh filler words. This is a good speech about technology."
        _analysisState.value = AnalysisState.TranscriptionComplete(transcription)
        delay(_simulatedDelayMs)
        
        _analysisState.value = AnalysisState.GeneratingFeedback
        delay(_simulatedDelayMs)

        val feedback = _customFeedback ?: createTestFeedback(attemptNumber, previousIssues != null)
        
        val attempt = SpeechAttempt(
            transcription = transcription,
            durationSeconds = durationSeconds,
            feedback = feedback,
            attemptNumber = attemptNumber
        )
        
        _analysisState.value = AnalysisState.FeedbackComplete(attempt)
        return Result.success(attempt)
    }

    override fun reset() {
        _analysisState.value = AnalysisState.Idle
    }

    companion object {
        fun createTestFeedback(attemptNumber: Int, hasComparison: Boolean): SpeechFeedback {
            val baseScore = 6
            val score = if (attemptNumber > 1) baseScore + 1 else baseScore
            
            return SpeechFeedback(
                overallScore = score,
                summary = "Good effort! Your speech showed clear communication skills with room for improvement.",
                strengths = listOf(
                    "Clear articulation throughout",
                    "Good use of examples",
                    "Engaging opening hook"
                ),
                improvements = listOf(
                    FeedbackItem(
                        category = FeedbackCategory.FILLER_WORDS,
                        issue = "Used filler words 'um' and 'uh' frequently",
                        suggestion = "Practice pausing silently instead of using filler words",
                        priority = Priority.HIGH
                    ),
                    FeedbackItem(
                        category = FeedbackCategory.PACE,
                        issue = "Speaking pace was slightly fast in the middle section",
                        suggestion = "Take deeper breaths and pause between key points",
                        priority = Priority.MEDIUM
                    ),
                    FeedbackItem(
                        category = FeedbackCategory.CLOSING,
                        issue = "Closing could be stronger",
                        suggestion = "End with a memorable call-to-action or summary",
                        priority = Priority.LOW
                    )
                ),
                paceAnalysis = PaceAnalysis(
                    wordsPerMinute = 145,
                    rating = PaceRating.OPTIMAL,
                    feedback = "Your pace is well-suited for your audience."
                ),
                fillerWordAnalysis = FillerWordAnalysis(
                    totalCount = 5,
                    fillerWords = mapOf("um" to 3, "uh" to 2),
                    fillersPerMinute = 2.5f,
                    rating = FillerRating.GOOD,
                    feedback = "Good control of filler words. Keep practicing!"
                ),
                structureAnalysis = StructureAnalysis(
                    hasStrongOpening = true,
                    hasClearStructure = true,
                    hasStrongClosing = false,
                    feedback = "Your speech has a clear introduction and body. Consider ending with a memorable call-to-action."
                ),
                comparisonToPrevious = if (hasComparison) {
                    "Great improvement! You reduced filler words and maintained better pace control compared to your previous attempt."
                } else null
            )
        }
        
        fun createHighScoreFeedback(): SpeechFeedback {
            return SpeechFeedback(
                overallScore = 9,
                summary = "Outstanding speech! You demonstrated excellent public speaking skills.",
                strengths = listOf(
                    "Excellent vocal variety",
                    "Perfect pace throughout",
                    "Compelling storytelling"
                ),
                improvements = emptyList(),
                paceAnalysis = PaceAnalysis(
                    wordsPerMinute = 135,
                    rating = PaceRating.OPTIMAL,
                    feedback = "Perfect pace for maximum audience engagement."
                ),
                fillerWordAnalysis = FillerWordAnalysis(
                    totalCount = 0,
                    fillerWords = emptyMap(),
                    fillersPerMinute = 0f,
                    rating = FillerRating.EXCELLENT,
                    feedback = "No filler words detected! Excellent!"
                ),
                structureAnalysis = StructureAnalysis(
                    hasStrongOpening = true,
                    hasClearStructure = true,
                    hasStrongClosing = true,
                    feedback = "Perfect structure with compelling opening and memorable closing."
                ),
                comparisonToPrevious = null
            )
        }
        
        fun createLowScoreFeedback(): SpeechFeedback {
            return SpeechFeedback(
                overallScore = 3,
                summary = "Keep practicing! There are several areas to focus on.",
                strengths = listOf("Good topic selection"),
                improvements = listOf(
                    FeedbackItem(
                        category = FeedbackCategory.PACE,
                        issue = "Speaking too fast",
                        suggestion = "Slow down significantly",
                        priority = Priority.HIGH
                    ),
                    FeedbackItem(
                        category = FeedbackCategory.FILLER_WORDS,
                        issue = "Too many filler words",
                        suggestion = "Practice with pauses",
                        priority = Priority.HIGH
                    )
                ),
                paceAnalysis = PaceAnalysis(
                    wordsPerMinute = 200,
                    rating = PaceRating.TOO_FAST,
                    feedback = "Slow down to let your audience absorb your message."
                ),
                fillerWordAnalysis = FillerWordAnalysis(
                    totalCount = 15,
                    fillerWords = mapOf("um" to 8, "uh" to 5, "like" to 2),
                    fillersPerMinute = 7.5f,
                    rating = FillerRating.NEEDS_WORK,
                    feedback = "Focus on reducing filler words through practice."
                ),
                structureAnalysis = StructureAnalysis(
                    hasStrongOpening = false,
                    hasClearStructure = false,
                    hasStrongClosing = false,
                    feedback = "Work on organizing your speech with a clear introduction, body, and conclusion."
                ),
                comparisonToPrevious = null
            )
        }
        
        fun createMediumScoreFeedback(): SpeechFeedback {
            return SpeechFeedback(
                overallScore = 5,
                summary = "Fair speech with potential for improvement.",
                strengths = listOf("Good topic", "Decent volume"),
                improvements = listOf(
                    FeedbackItem(
                        category = FeedbackCategory.PACE,
                        issue = "Pace too slow",
                        suggestion = "Speed up slightly",
                        priority = Priority.MEDIUM
                    )
                ),
                paceAnalysis = PaceAnalysis(
                    wordsPerMinute = 110,
                    rating = PaceRating.SLOW,
                    feedback = "Consider increasing your pace slightly."
                ),
                fillerWordAnalysis = FillerWordAnalysis(
                    totalCount = 8,
                    fillerWords = mapOf("um" to 5, "like" to 3),
                    fillersPerMinute = 4f,
                    rating = FillerRating.FAIR,
                    feedback = "Work on reducing filler words."
                ),
                structureAnalysis = StructureAnalysis(
                    hasStrongOpening = true,
                    hasClearStructure = false,
                    hasStrongClosing = false,
                    feedback = "Good opening but structure needs work."
                ),
                comparisonToPrevious = null
            )
        }
    }
}
