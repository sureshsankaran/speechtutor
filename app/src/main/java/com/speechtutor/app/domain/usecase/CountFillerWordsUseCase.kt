package com.speechtutor.app.domain.usecase

import com.speechtutor.app.domain.model.FillerRating
import com.speechtutor.app.domain.model.FillerWordAnalysis
import javax.inject.Inject

/**
 * Use case for detecting and counting filler words in transcription.
 * 
 * Performs STRICT evaluation of filler words including:
 * - Classic fillers: um, uh, er, ah
 * - Discourse markers used as fillers: like, you know, basically, actually
 * - Sentence starters that are fillers: and, so, well, okay, right
 * - Hedge words: kind of, sort of, I mean, I guess
 */
class CountFillerWordsUseCase @Inject constructor() {

    // Classic filler sounds - always count these
    private val classicFillers = listOf(
        "\\bum+\\b" to "um",           // um, umm, ummm
        "\\buh+\\b" to "uh",           // uh, uhh, uhhh
        "\\berm?\\b" to "er",          // er, erm
        "\\bah+\\b" to "ah",           // ah, ahh
        "\\bmm+\\b" to "mm",           // mm, mmm
        "\\bhmm+\\b" to "hmm",         // hmm, hmmm
    )
    
    // Sentence-starting fillers - these are fillers when starting a sentence
    // Pattern matches word at start of sentence (after . ! ? or at beginning)
    private val sentenceStartFillers = listOf(
        "(?:^|[.!?]\\s*)and\\b" to "and",      // "And this is..." as filler
        "(?:^|[.!?]\\s*)so\\b" to "so",        // "So I think..." as filler
        "(?:^|[.!?]\\s*)well\\b" to "well",    // "Well, you see..." as filler
        "(?:^|[.!?]\\s*)okay\\b" to "okay",    // "Okay so..." as filler
        "(?:^|[.!?]\\s*)ok\\b" to "okay",      // "Ok so..." as filler
        "(?:^|[.!?]\\s*)right\\b" to "right",  // "Right, so..." as filler
        "(?:^|[.!?]\\s*)yeah\\b" to "yeah",    // "Yeah, I think..." as filler
        "(?:^|[.!?]\\s*)yes\\b" to "yes",      // "Yes, so..." when used as filler
        "(?:^|[.!?]\\s*)now\\b" to "now",      // "Now, what I want..." as filler
        "(?:^|[.!?]\\s*)but\\b" to "but",      // "But anyway..." as filler starter
    )
    
    // Discourse markers - often used as fillers mid-sentence
    private val discourseFillers = listOf(
        "\\blike\\b" to "like",                // "I was like going..."
        "\\byou know\\b" to "you know",        // "It's, you know, hard"
        "\\bbasically\\b" to "basically",      // Often unnecessary
        "\\bactually\\b" to "actually",        // Often unnecessary  
        "\\bliterally\\b" to "literally",      // Often misused as filler
        "\\bhonestly\\b" to "honestly",        // Often unnecessary
        "\\bobviously\\b" to "obviously",      // Often unnecessary
    )
    
    // Hedge words and phrases - weaken the message
    private val hedgeFillers = listOf(
        "\\bi mean\\b" to "I mean",
        "\\bi guess\\b" to "I guess",
        "\\bi think\\b" to "I think",          // Can be filler when overused
        "\\bkind of\\b" to "kind of",
        "\\bsort of\\b" to "sort of",
        "\\bmaybe\\b" to "maybe",              // When used to hedge
        "\\bjust\\b" to "just",                // "I just want to say..." - minimizing
    )

    operator fun invoke(text: String, durationSeconds: Int): FillerWordAnalysis {
        val lowerText = text.lowercase()
        val fillerCounts = mutableMapOf<String, Int>()

        // Count classic fillers (always fillers)
        for ((pattern, name) in classicFillers) {
            val regex = Regex(pattern, RegexOption.IGNORE_CASE)
            val count = regex.findAll(lowerText).count()
            if (count > 0) {
                fillerCounts[name] = (fillerCounts[name] ?: 0) + count
            }
        }
        
        // Count sentence-starting fillers
        for ((pattern, name) in sentenceStartFillers) {
            val regex = Regex(pattern, RegexOption.IGNORE_CASE)
            val count = regex.findAll(lowerText).count()
            if (count > 0) {
                fillerCounts[name] = (fillerCounts[name] ?: 0) + count
            }
        }
        
        // Count discourse fillers (mid-sentence)
        for ((pattern, name) in discourseFillers) {
            val regex = Regex(pattern, RegexOption.IGNORE_CASE)
            val count = regex.findAll(lowerText).count()
            if (count > 0) {
                fillerCounts[name] = (fillerCounts[name] ?: 0) + count
            }
        }
        
        // Count hedge fillers
        for ((pattern, name) in hedgeFillers) {
            val regex = Regex(pattern, RegexOption.IGNORE_CASE)
            val count = regex.findAll(lowerText).count()
            if (count > 0) {
                fillerCounts[name] = (fillerCounts[name] ?: 0) + count
            }
        }

        val totalCount = fillerCounts.values.sum()
        val durationMinutes = durationSeconds / 60f
        val fillersPerMinute = if (durationMinutes > 0) totalCount / durationMinutes else 0f
        val rating = classifyFillerUsage(fillersPerMinute, totalCount)
        val feedback = generateFillerFeedback(totalCount, fillersPerMinute, fillerCounts, rating)

        return FillerWordAnalysis(
            totalCount = totalCount,
            fillerWords = fillerCounts,
            fillersPerMinute = fillersPerMinute,
            rating = rating,
            feedback = feedback
        )
    }

    private fun classifyFillerUsage(fillersPerMinute: Float, totalCount: Int): FillerRating {
        // Strict evaluation: even 1-2 fillers in a short speech matters
        return when {
            totalCount == 0 -> FillerRating.EXCELLENT
            fillersPerMinute < 1f && totalCount <= 2 -> FillerRating.GOOD
            fillersPerMinute < 2f -> FillerRating.FAIR
            fillersPerMinute < 4f -> FillerRating.FAIR
            else -> FillerRating.NEEDS_WORK
        }
    }

    private fun generateFillerFeedback(
        totalCount: Int,
        fillersPerMinute: Float,
        fillerCounts: Map<String, Int>,
        rating: FillerRating
    ): String {
        if (totalCount == 0) {
            return "Excellent! No filler words detected. Your speech sounds polished and professional."
        }

        val mostCommon = fillerCounts.maxByOrNull { it.value }
        val commonFillerTip = mostCommon?.let {
            "Your most common filler is '${it.key}' (${it.value} times). "
        } ?: ""

        return when (rating) {
            FillerRating.EXCELLENT -> "Great job! Only ${String.format("%.1f", fillersPerMinute)} fillers per minute. " +
                    "This is excellent for professional speaking."
            FillerRating.GOOD -> "${commonFillerTip}With ${String.format("%.1f", fillersPerMinute)} fillers per minute, " +
                    "you're doing well. Practice replacing fillers with strategic pauses."
            FillerRating.FAIR -> "${commonFillerTip}At ${String.format("%.1f", fillersPerMinute)} fillers per minute, " +
                    "there's room for improvement. Try pausing silently instead of using fillers."
            FillerRating.NEEDS_WORK -> "${commonFillerTip}With ${String.format("%.1f", fillersPerMinute)} fillers per minute, " +
                    "this is a key area to work on. Practice being comfortable with silence."
        }
    }
}
