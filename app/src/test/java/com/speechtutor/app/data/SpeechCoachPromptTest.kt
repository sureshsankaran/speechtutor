package com.speechtutor.app.data

import com.google.common.truth.Truth.assertThat
import com.speechtutor.app.data.ai.SpeechCoachPrompt
import com.speechtutor.app.domain.model.*
import org.junit.Test

/**
 * Tests for the Toastmaster-level speech coaching prompt generation.
 */
class SpeechCoachPromptTest {

    @Test
    fun `system prompt includes Toastmaster expertise`() {
        val systemPrompt = SpeechCoachPrompt.getSystemPrompt()

        assertThat(systemPrompt).contains("Toastmaster")
        assertThat(systemPrompt).contains("public speaking")
        assertThat(systemPrompt).contains("coach")
    }

    @Test
    fun `feedback prompt includes transcription`() {
        val transcription = "Hello everyone, today I want to talk about innovation."
        val prompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = transcription,
            durationSeconds = 60,
            previousIssues = null
        )

        assertThat(prompt).contains(transcription)
    }

    @Test
    fun `feedback prompt includes duration context`() {
        val prompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = "Test speech",
            durationSeconds = 90,
            previousIssues = null
        )

        assertThat(prompt).contains("90")
        assertThat(prompt).contains("seconds")
    }

    @Test
    fun `feedback prompt includes previous issues for retry`() {
        val previousIssues = listOf(
            FeedbackItem(
                category = FeedbackCategory.PACE,
                issue = "Speaking too fast",
                suggestion = "Slow down",
                priority = Priority.HIGH
            )
        )

        val prompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = "Test speech",
            durationSeconds = 60,
            previousIssues = previousIssues
        )

        assertThat(prompt).contains("previous")
        assertThat(prompt).contains("Speaking too fast")
    }

    @Test
    fun `feedback prompt asks for structured response`() {
        val prompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = "Test speech",
            durationSeconds = 60,
            previousIssues = null
        )

        // Should request JSON or structured format
        assertThat(prompt).containsMatch("JSON|structured|format")
    }

    @Test
    fun `feedback prompt covers key Toastmaster criteria`() {
        val prompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = "Test speech",
            durationSeconds = 60,
            previousIssues = null
        )

        // Key Toastmaster evaluation criteria
        assertThat(prompt).containsMatch("(?i)pace|speed|tempo")
        assertThat(prompt).containsMatch("(?i)filler|um|uh")
        assertThat(prompt).containsMatch("(?i)structure|organization")
        assertThat(prompt).containsMatch("(?i)opening|introduction")
        assertThat(prompt).containsMatch("(?i)closing|conclusion")
    }

    @Test
    fun `comparison prompt references previous attempt`() {
        val previousAttempt = createMockAttempt(score = 5)
        val currentTranscription = "My improved speech"

        val prompt = SpeechCoachPrompt.createComparisonPrompt(
            currentTranscription = currentTranscription,
            previousAttempt = previousAttempt,
            durationSeconds = 60
        )

        assertThat(prompt).containsMatch("(?i)previous|compare|improvement")
    }

    @Test
    fun `prompt encourages actionable feedback`() {
        val prompt = SpeechCoachPrompt.createFeedbackPrompt(
            transcription = "Test speech",
            durationSeconds = 60,
            previousIssues = null
        )

        assertThat(prompt).containsMatch("(?i)actionable|specific|concrete|practical")
    }

    // Helper
    private fun createMockAttempt(score: Int): SpeechAttempt {
        return SpeechAttempt(
            transcription = "Previous speech text",
            durationSeconds = 60,
            attemptNumber = 1,
            feedback = SpeechFeedback(
                overallScore = score,
                summary = "Previous summary",
                strengths = listOf("Good volume"),
                improvements = emptyList(),
                paceAnalysis = PaceAnalysis(130, PaceRating.OPTIMAL, "Good"),
                fillerWordAnalysis = FillerWordAnalysis(2, mapOf("um" to 2), 2f, FillerRating.GOOD, "Good"),
                structureAnalysis = StructureAnalysis(true, true, true, "Good")
            )
        )
    }
}
