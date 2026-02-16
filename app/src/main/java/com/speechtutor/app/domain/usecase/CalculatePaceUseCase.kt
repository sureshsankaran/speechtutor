package com.speechtutor.app.domain.usecase

import com.speechtutor.app.domain.model.PaceAnalysis
import com.speechtutor.app.domain.model.PaceRating
import javax.inject.Inject

/**
 * Use case for calculating speaking pace from transcription.
 * 
 * Toastmaster optimal range: 120-150 words per minute
 */
class CalculatePaceUseCase @Inject constructor() {

    operator fun invoke(text: String, durationSeconds: Int): PaceAnalysis {
        if (durationSeconds <= 0) {
            return PaceAnalysis(
                wordsPerMinute = 0,
                rating = PaceRating.TOO_SLOW,
                feedback = "Recording duration too short to analyze pace."
            )
        }

        val wordCount = countWords(text)
        val wpm = (wordCount * 60) / durationSeconds
        val rating = classifyPace(wpm)
        val feedback = generatePaceFeedback(wpm, rating)

        return PaceAnalysis(
            wordsPerMinute = wpm,
            rating = rating,
            feedback = feedback
        )
    }

    private fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim().split(Regex("\\s+")).size
    }

    private fun classifyPace(wpm: Int): PaceRating {
        return when {
            wpm < 100 -> PaceRating.TOO_SLOW
            wpm < 120 -> PaceRating.SLOW
            wpm <= 150 -> PaceRating.OPTIMAL
            wpm <= 180 -> PaceRating.FAST
            else -> PaceRating.TOO_FAST
        }
    }

    private fun generatePaceFeedback(wpm: Int, rating: PaceRating): String {
        return when (rating) {
            PaceRating.TOO_SLOW -> "At $wpm words per minute, you're speaking quite slowly. " +
                    "Try to increase your energy and speak more naturally at 120-150 WPM."
            PaceRating.SLOW -> "Your pace of $wpm WPM is slightly slow. " +
                    "Consider picking up the tempo slightly to maintain audience engagement."
            PaceRating.OPTIMAL -> "Excellent pace at $wpm words per minute! " +
                    "This is the ideal range for clear, engaging communication."
            PaceRating.FAST -> "At $wpm WPM, you're speaking a bit fast. " +
                    "Try to slow down to give your audience time to absorb your message."
            PaceRating.TOO_FAST -> "You're speaking very fast at $wpm WPM. " +
                    "Slow down significantly and add strategic pauses for impact."
        }
    }
}
