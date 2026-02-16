package com.speechtutor.app.domain.repository

import com.speechtutor.app.domain.model.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks speech practice progress within a session.
 * Maintains history of attempts and enables comparison.
 */
@Singleton
class ProgressTracker @Inject constructor() {

    private var currentSession: SessionState = SessionState()

    fun getCurrentSession(): SessionState = currentSession

    fun addAttempt(attempt: SpeechAttempt) {
        currentSession = currentSession.copy(
            attempts = currentSession.attempts + attempt
        )
    }

    fun startNewSession() {
        currentSession = SessionState()
    }

    fun setCurrentTopic(topic: String) {
        currentSession = currentSession.copy(currentTopic = topic)
    }

    fun setRecordingState(isRecording: Boolean, durationMs: Long = 0) {
        currentSession = currentSession.copy(
            isRecording = isRecording,
            recordingDurationMs = durationMs
        )
    }

    fun setAnalyzingState(isAnalyzing: Boolean) {
        currentSession = currentSession.copy(isAnalyzing = isAnalyzing)
    }

    fun getProgressSummary(): ProgressSummary {
        val attempts = currentSession.attempts
        if (attempts.isEmpty()) {
            return ProgressSummary(
                totalAttempts = 0,
                startScore = 0,
                currentScore = 0,
                improvement = 0
            )
        }

        val startScore = attempts.first().feedback.overallScore
        val currentScore = attempts.last().feedback.overallScore

        return ProgressSummary(
            totalAttempts = attempts.size,
            startScore = startScore,
            currentScore = currentScore,
            improvement = currentScore - startScore
        )
    }

    fun getPreviousIssues(): List<FeedbackItem> {
        return currentSession.latestAttempt?.feedback?.improvements ?: emptyList()
    }

    fun getImprovementComparison(): String? {
        val attempts = currentSession.attempts
        if (attempts.size < 2) return null

        val previous = attempts[attempts.size - 2]
        val current = attempts.last()
        
        val scoreDiff = current.feedback.overallScore - previous.feedback.overallScore
        
        return buildString {
            when {
                scoreDiff > 0 -> append("Great progress! Your score improved by $scoreDiff points. ")
                scoreDiff < 0 -> append("Your score dropped by ${-scoreDiff} points. Don't worry, keep practicing! ")
                else -> append("Your score remained the same. ")
            }

            // Compare specific metrics
            val paceDiff = current.feedback.paceAnalysis.wordsPerMinute - 
                          previous.feedback.paceAnalysis.wordsPerMinute
            if (paceDiff != 0) {
                append("Pace ${if (paceDiff > 0) "increased" else "decreased"} by ${kotlin.math.abs(paceDiff)} WPM. ")
            }

            val fillerDiff = current.feedback.fillerWordAnalysis.totalCount - 
                            previous.feedback.fillerWordAnalysis.totalCount
            if (fillerDiff < 0) {
                append("You reduced filler words by ${-fillerDiff}! ")
            } else if (fillerDiff > 0) {
                append("Filler words increased by $fillerDiff. ")
            }
        }
    }
}

/**
 * Summary of practice session progress.
 */
data class ProgressSummary(
    val totalAttempts: Int,
    val startScore: Int,
    val currentScore: Int,
    val improvement: Int
)
