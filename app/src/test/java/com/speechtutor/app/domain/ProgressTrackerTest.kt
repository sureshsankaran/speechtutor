package com.speechtutor.app.domain

import com.google.common.truth.Truth.assertThat
import com.speechtutor.app.domain.model.*
import com.speechtutor.app.domain.repository.ProgressSummary
import com.speechtutor.app.domain.repository.ProgressTracker
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for ProgressTracker - session history and progress comparison.
 */
class ProgressTrackerTest {

    private lateinit var progressTracker: ProgressTracker

    @Before
    fun setup() {
        progressTracker = ProgressTracker()
    }

    @Test
    fun `new session starts with empty attempts`() {
        val session = progressTracker.getCurrentSession()

        assertThat(session.attempts).isEmpty()
        assertThat(session.attemptCount).isEqualTo(0)
    }

    @Test
    fun `addAttempt increments attempt count`() {
        val attempt = createMockAttempt(attemptNumber = 1, score = 5)

        progressTracker.addAttempt(attempt)
        val session = progressTracker.getCurrentSession()

        assertThat(session.attemptCount).isEqualTo(1)
        assertThat(session.latestAttempt).isEqualTo(attempt)
    }

    @Test
    fun `multiple attempts are tracked in order`() {
        val attempt1 = createMockAttempt(attemptNumber = 1, score = 4)
        val attempt2 = createMockAttempt(attemptNumber = 2, score = 6)
        val attempt3 = createMockAttempt(attemptNumber = 3, score = 7)

        progressTracker.addAttempt(attempt1)
        progressTracker.addAttempt(attempt2)
        progressTracker.addAttempt(attempt3)

        val session = progressTracker.getCurrentSession()

        assertThat(session.attemptCount).isEqualTo(3)
        assertThat(session.attempts[0]).isEqualTo(attempt1)
        assertThat(session.attempts[2]).isEqualTo(attempt3)
    }

    @Test
    fun `hasImproved returns true when score increases`() {
        val attempt1 = createMockAttempt(attemptNumber = 1, score = 4)
        val attempt2 = createMockAttempt(attemptNumber = 2, score = 6)

        progressTracker.addAttempt(attempt1)
        progressTracker.addAttempt(attempt2)

        val session = progressTracker.getCurrentSession()

        assertThat(session.hasImproved).isTrue()
    }

    @Test
    fun `hasImproved returns false when score decreases`() {
        val attempt1 = createMockAttempt(attemptNumber = 1, score = 7)
        val attempt2 = createMockAttempt(attemptNumber = 2, score = 5)

        progressTracker.addAttempt(attempt1)
        progressTracker.addAttempt(attempt2)

        val session = progressTracker.getCurrentSession()

        assertThat(session.hasImproved).isFalse()
    }

    @Test
    fun `hasImproved returns false for single attempt`() {
        val attempt = createMockAttempt(attemptNumber = 1, score = 5)

        progressTracker.addAttempt(attempt)

        val session = progressTracker.getCurrentSession()

        assertThat(session.hasImproved).isFalse()
    }

    @Test
    fun `startNewSession clears previous attempts`() {
        val attempt = createMockAttempt(attemptNumber = 1, score = 5)
        progressTracker.addAttempt(attempt)

        progressTracker.startNewSession()

        val session = progressTracker.getCurrentSession()
        assertThat(session.attempts).isEmpty()
    }

    @Test
    fun `getProgressSummary shows improvement across attempts`() {
        val attempt1 = createMockAttempt(attemptNumber = 1, score = 4)
        val attempt2 = createMockAttempt(attemptNumber = 2, score = 6)
        val attempt3 = createMockAttempt(attemptNumber = 3, score = 8)

        progressTracker.addAttempt(attempt1)
        progressTracker.addAttempt(attempt2)
        progressTracker.addAttempt(attempt3)

        val summary = progressTracker.getProgressSummary()

        assertThat(summary.totalAttempts).isEqualTo(3)
        assertThat(summary.startScore).isEqualTo(4)
        assertThat(summary.currentScore).isEqualTo(8)
        assertThat(summary.improvement).isEqualTo(4)
    }

    @Test
    fun `getPreviousIssues returns issues from last attempt`() {
        val attempt = createMockAttempt(
            attemptNumber = 1, 
            score = 5,
            improvements = listOf(
                FeedbackItem(
                    category = FeedbackCategory.PACE,
                    issue = "Speaking too fast",
                    suggestion = "Slow down",
                    priority = Priority.HIGH
                ),
                FeedbackItem(
                    category = FeedbackCategory.FILLER_WORDS,
                    issue = "Too many fillers",
                    suggestion = "Practice pausing",
                    priority = Priority.MEDIUM
                )
            )
        )

        progressTracker.addAttempt(attempt)

        val previousIssues = progressTracker.getPreviousIssues()

        assertThat(previousIssues).hasSize(2)
        assertThat(previousIssues[0].category).isEqualTo(FeedbackCategory.PACE)
    }

    @Test
    fun `setCurrentTopic maintains topic across retries`() {
        progressTracker.setCurrentTopic("My journey in tech")

        assertThat(progressTracker.getCurrentSession().currentTopic)
            .isEqualTo("My journey in tech")

        // After retry, topic should remain
        val attempt = createMockAttempt(attemptNumber = 1, score = 5)
        progressTracker.addAttempt(attempt)

        assertThat(progressTracker.getCurrentSession().currentTopic)
            .isEqualTo("My journey in tech")
    }

    // ==================== HELPER FUNCTIONS ====================

    private fun createMockAttempt(
        attemptNumber: Int,
        score: Int,
        improvements: List<FeedbackItem> = emptyList()
    ): SpeechAttempt {
        return SpeechAttempt(
            transcription = "Test transcription",
            durationSeconds = 60,
            attemptNumber = attemptNumber,
            feedback = SpeechFeedback(
                overallScore = score,
                summary = "Test summary",
                strengths = listOf("Good eye contact"),
                improvements = improvements,
                paceAnalysis = PaceAnalysis(
                    wordsPerMinute = 130,
                    rating = PaceRating.OPTIMAL,
                    feedback = "Good pace"
                ),
                fillerWordAnalysis = FillerWordAnalysis(
                    totalCount = 3,
                    fillerWords = mapOf("um" to 2, "uh" to 1),
                    fillersPerMinute = 3f,
                    rating = FillerRating.GOOD,
                    feedback = "Acceptable"
                ),
                structureAnalysis = StructureAnalysis(
                    hasStrongOpening = true,
                    hasStrongClosing = false,
                    hasClearStructure = true,
                    feedback = "Good structure"
                )
            )
        )
    }
}
