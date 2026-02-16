package com.speechtutor.app.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Represents a single speech recording session with its analysis results.
 */
@Serializable
data class SpeechAttempt(
    val id: String = UUID.randomUUID().toString(),
    val transcription: String,
    val durationSeconds: Int,
    val feedback: SpeechFeedback,
    val timestamp: Long = System.currentTimeMillis(),
    val attemptNumber: Int
)

/**
 * Detailed feedback on speech quality based on Toastmaster criteria.
 */
@Serializable
data class SpeechFeedback(
    val overallScore: Int, // 1-10
    val summary: String,
    val strengths: List<String>,
    val improvements: List<FeedbackItem>,
    val paceAnalysis: PaceAnalysis,
    val fillerWordAnalysis: FillerWordAnalysis,
    val structureAnalysis: StructureAnalysis,
    val comparisonToPrevious: String? = null // Only for retry attempts
)

@Serializable
data class FeedbackItem(
    val category: FeedbackCategory,
    val issue: String,
    val suggestion: String,
    val priority: Priority
)

@Serializable
enum class FeedbackCategory {
    PACE,
    CLARITY,
    FILLER_WORDS,
    STRUCTURE,
    OPENING,
    CLOSING,
    VOCAL_VARIETY,
    CONFIDENCE,
    CONTENT
}

@Serializable
enum class Priority {
    HIGH,
    MEDIUM,
    LOW
}

@Serializable
data class PaceAnalysis(
    val wordsPerMinute: Int,
    val rating: PaceRating,
    val feedback: String
)

@Serializable
enum class PaceRating {
    TOO_SLOW,    // < 100 WPM
    SLOW,        // 100-120 WPM
    OPTIMAL,     // 120-150 WPM
    FAST,        // 150-180 WPM
    TOO_FAST     // > 180 WPM
}

@Serializable
data class FillerWordAnalysis(
    val totalCount: Int,
    val fillerWords: Map<String, Int>, // e.g., {"um": 5, "uh": 3, "like": 8}
    val fillersPerMinute: Float,
    val rating: FillerRating,
    val feedback: String
)

@Serializable
enum class FillerRating {
    EXCELLENT,   // < 1 per minute
    GOOD,        // 1-3 per minute
    FAIR,        // 3-5 per minute
    NEEDS_WORK   // > 5 per minute
}

@Serializable
data class StructureAnalysis(
    val hasStrongOpening: Boolean,
    val hasStrongClosing: Boolean,
    val hasClearStructure: Boolean,
    val feedback: String
)

/**
 * Represents the current state of the speech practice session.
 */
data class SessionState(
    val sessionId: String = UUID.randomUUID().toString(),
    val currentTopic: String? = null,
    val attempts: List<SpeechAttempt> = emptyList(),
    val isRecording: Boolean = false,
    val recordingDurationMs: Long = 0,
    val isAnalyzing: Boolean = false
) {
    val attemptCount: Int get() = attempts.size
    val latestAttempt: SpeechAttempt? get() = attempts.lastOrNull()
    val hasImproved: Boolean get() {
        if (attempts.size < 2) return false
        val latest = attempts.last().feedback.overallScore
        val previous = attempts[attempts.size - 2].feedback.overallScore
        return latest > previous
    }
}

/**
 * Recording state for UI updates.
 */
sealed class RecordingState {
    data object Idle : RecordingState()
    data class Recording(val elapsedMs: Long, val maxDurationMs: Long = 120_000L) : RecordingState()
    data object Processing : RecordingState()
    data class Error(val message: String) : RecordingState()
}

/**
 * Analysis state for UI updates.
 */
sealed class AnalysisState {
    data object Idle : AnalysisState()
    data object Transcribing : AnalysisState()
    data class TranscriptionComplete(val text: String) : AnalysisState()
    data object GeneratingFeedback : AnalysisState()
    data class FeedbackComplete(val attempt: SpeechAttempt) : AnalysisState()
    data class Error(val message: String) : AnalysisState()
}

/**
 * Model download/loading state.
 */
sealed class ModelState {
    data object NotLoaded : ModelState()
    data class Downloading(val progress: Float, val modelName: String) : ModelState()
    data class Loading(val modelName: String) : ModelState()
    data object Ready : ModelState()
    data class Error(val message: String) : ModelState()
}
