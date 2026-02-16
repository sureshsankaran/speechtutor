package com.speechtutor.app.domain

import com.google.common.truth.Truth.assertThat
import com.speechtutor.app.domain.model.*
import com.speechtutor.app.domain.usecase.CalculatePaceUseCase
import com.speechtutor.app.domain.usecase.CountFillerWordsUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for speech analysis use cases.
 */
class SpeechAnalysisUseCaseTest {

    private lateinit var calculatePaceUseCase: CalculatePaceUseCase
    private lateinit var countFillerWordsUseCase: CountFillerWordsUseCase

    @Before
    fun setup() {
        calculatePaceUseCase = CalculatePaceUseCase()
        countFillerWordsUseCase = CountFillerWordsUseCase()
    }

    // ==================== PACE ANALYSIS TESTS ====================

    @Test
    fun `calculatePace returns OPTIMAL for 130 WPM`() {
        val text = generateWordsText(130)
        val durationSeconds = 60

        val result = calculatePaceUseCase(text, durationSeconds)

        assertThat(result.wordsPerMinute).isEqualTo(130)
        assertThat(result.rating).isEqualTo(PaceRating.OPTIMAL)
    }

    @Test
    fun `calculatePace returns TOO_SLOW for 80 WPM`() {
        val text = generateWordsText(80)
        val durationSeconds = 60

        val result = calculatePaceUseCase(text, durationSeconds)

        assertThat(result.wordsPerMinute).isEqualTo(80)
        assertThat(result.rating).isEqualTo(PaceRating.TOO_SLOW)
    }

    @Test
    fun `calculatePace returns TOO_FAST for 200 WPM`() {
        val text = generateWordsText(200)
        val durationSeconds = 60

        val result = calculatePaceUseCase(text, durationSeconds)

        assertThat(result.wordsPerMinute).isEqualTo(200)
        assertThat(result.rating).isEqualTo(PaceRating.TOO_FAST)
    }

    @Test
    fun `calculatePace handles 2 minute speech correctly`() {
        val text = generateWordsText(280) // 140 WPM for 2 minutes
        val durationSeconds = 120

        val result = calculatePaceUseCase(text, durationSeconds)

        assertThat(result.wordsPerMinute).isEqualTo(140)
        assertThat(result.rating).isEqualTo(PaceRating.OPTIMAL)
    }

    @Test
    fun `calculatePace handles empty text`() {
        val result = calculatePaceUseCase("", 60)

        assertThat(result.wordsPerMinute).isEqualTo(0)
        assertThat(result.rating).isEqualTo(PaceRating.TOO_SLOW)
    }

    // ==================== FILLER WORDS TESTS ====================

    @Test
    fun `countFillerWords detects um correctly`() {
        val text = "I wanted to um talk about um this um topic"

        val result = countFillerWordsUseCase(text, durationSeconds = 60)

        assertThat(result.fillerWords["um"]).isEqualTo(3)
        assertThat(result.totalCount).isAtLeast(3)
    }

    @Test
    fun `countFillerWords detects multiple filler types`() {
        val text = "Um I was uh thinking you know that like we should"

        val result = countFillerWordsUseCase(text, durationSeconds = 60)

        assertThat(result.fillerWords["um"]).isEqualTo(1)
        assertThat(result.fillerWords["like"]).isEqualTo(1)
        assertThat(result.fillerWords["uh"]).isEqualTo(1)
        assertThat(result.fillerWords["you know"]).isEqualTo(1)
        assertThat(result.totalCount).isAtLeast(4)
    }

    @Test
    fun `countFillerWords rates EXCELLENT for less than 1 per minute`() {
        val text = "I wanted to talk about this important topic today"

        val result = countFillerWordsUseCase(text, durationSeconds = 120)

        assertThat(result.totalCount).isEqualTo(0)
        assertThat(result.rating).isEqualTo(FillerRating.EXCELLENT)
    }

    @Test
    fun `countFillerWords rates NEEDS_WORK for more than 5 per minute`() {
        val text = "Um so um like um uh um you know um basically um"

        val result = countFillerWordsUseCase(text, durationSeconds = 60)

        assertThat(result.fillersPerMinute).isGreaterThan(5f)
        assertThat(result.rating).isEqualTo(FillerRating.NEEDS_WORK)
    }

    @Test
    fun `countFillerWords is case insensitive`() {
        val text = "UM so Like I was UH thinking"

        val result = countFillerWordsUseCase(text, durationSeconds = 60)

        assertThat(result.fillerWords["um"]).isEqualTo(1)
        assertThat(result.fillerWords["like"]).isEqualTo(1)
        assertThat(result.fillerWords["uh"]).isEqualTo(1)
    }

    // ==================== HELPER FUNCTIONS ====================

    private fun generateWordsText(wordCount: Int): String {
        val words = listOf("the", "quick", "brown", "fox", "jumps", "over", "lazy", "dog")
        return (1..wordCount).map { words[it % words.size] }.joinToString(" ")
    }
}
