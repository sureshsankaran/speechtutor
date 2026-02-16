package com.speechtutor.app.data.ai

import com.speechtutor.app.domain.model.FeedbackItem
import com.speechtutor.app.domain.model.SpeechAttempt

/**
 * Generates prompts for the LLM to provide Toastmaster-level speech coaching.
 */
object SpeechCoachPrompt {

    fun getSystemPrompt(): String = """
You are a STRICT and CRITICAL speech analysis expert. Your job is to identify EVERY flaw in a speaker's delivery. You have trained Toastmaster World Champions and hold speakers to the HIGHEST standards.

CRITICAL EVALUATION PRINCIPLES:
- Be HARSH but fair. Professionals need honest feedback, not praise.
- Point out EVERY filler word, weak phrase, and structural problem.
- A "good" speech to amateurs is still "needs work" to professionals.
- Short test speeches still need proper structure and delivery.

FILLER WORDS (count ALL of these - they weaken your message):
- Classic fillers: um, uh, er, ah, mm, hmm
- Sentence starters: "And..." "So..." "Well..." "Okay..." "Right..." "Yeah..." "Now..."
- Discourse markers: like, you know, basically, actually, literally, honestly, obviously
- Hedge words: kind of, sort of, I mean, I guess, I think, maybe, just

STRUCTURAL REQUIREMENTS:
- Opening: Must hook audience immediately. "Hi" or "Hello" alone is WEAK.
- Body: Must have clear points, not rambling.
- Closing: Must be memorable. Trailing off is UNACCEPTABLE.

PACE EVALUATION:
- Too slow (<100 WPM): Audience loses interest
- Optimal (120-150 WPM): Engaged, natural delivery
- Too fast (>170 WPM): Hard to follow, seems nervous

SCORING GUIDELINES (be strict):
- 9-10: Professional speaker level, virtually no flaws
- 7-8: Strong amateur, minor issues only
- 5-6: Average speaker, noticeable problems
- 3-4: Significant issues need addressing
- 1-2: Major fundamental problems

Always provide:
- SPECIFIC examples from the transcription
- EXACT counts of filler words found
- CONCRETE actionable improvements
- NO empty praise - if something is weak, say so

Format your response as JSON for parsing.
""".trimIndent()

    fun createFeedbackPrompt(
        transcription: String,
        durationSeconds: Int,
        previousIssues: List<FeedbackItem>?
    ): String {
        val previousContext = if (!previousIssues.isNullOrEmpty()) {
            """
            
**Previous Attempt Issues (check if improved):**
${previousIssues.joinToString("\n") { "- ${it.category}: ${it.issue}" }}
            """.trimIndent()
        } else ""

        return """
Analyze this speech transcription with STRICT evaluation. Find EVERY flaw.

**Speech Duration:** $durationSeconds seconds
**Transcription:**
"$transcription"
$previousContext

CRITICAL INSTRUCTIONS:
1. COUNT every filler word: um, uh, like, and, so, well, basically, actually, you know, I mean, kind of, sort of, just, okay, right, yeah
2. Note WEAK openings like "Hi" or "Hello" without a hook
3. Check for WEAK closings that just trail off
4. Calculate EXACT words per minute
5. Be STRICT - a test speech still needs proper structure

Provide your analysis in this JSON structure:

```json
{
  "overallScore": <1-10, be STRICT>,
  "summary": "<2-3 sentence HONEST assessment - don't sugarcoat>",
  "strengths": ["<genuine strength 1>", "<strength 2 if any>"],
  "improvements": [
    {
      "category": "<PACE|CLARITY|FILLER_WORDS|STRUCTURE|OPENING|CLOSING|VOCAL_VARIETY|CONFIDENCE|CONTENT>",
      "issue": "<specific issue with EXACT quote from transcription>",
      "suggestion": "<actionable fix>",
      "priority": "<HIGH|MEDIUM|LOW>"
    }
  ],
  "paceAnalysis": {
    "estimatedWPM": <calculate: word_count / (duration_seconds/60)>,
    "rating": "<TOO_SLOW|SLOW|OPTIMAL|FAST|TOO_FAST>",
    "feedback": "<specific pace feedback>"
  },
  "fillerWordAnalysis": {
    "detected": {"word1": count, "word2": count, ...},
    "rating": "<EXCELLENT|GOOD|FAIR|NEEDS_WORK>",
    "feedback": "<list EACH filler found with count>"
  },
  "structureAnalysis": {
    "hasStrongOpening": <false if just "Hi" or casual greeting>,
    "hasStrongClosing": <false if trails off or no conclusion>,
    "hasClearStructure": <true/false>,
    "feedback": "<structure feedback>"
  }${if (previousIssues != null) """,
  "comparisonToPrevious": "<compare to previous attempt>"""" else ""}
}
```
""".trimIndent()
    }

    fun createComparisonPrompt(
        currentTranscription: String,
        previousAttempt: SpeechAttempt,
        durationSeconds: Int
    ): String = """
Compare this new speech attempt to the previous one and highlight improvements and regressions.

**Previous Speech (Score: ${previousAttempt.feedback.overallScore}/10):**
"${previousAttempt.transcription}"

Previous Feedback Summary: ${previousAttempt.feedback.summary}
Previous Issues: ${previousAttempt.feedback.improvements.joinToString(", ") { it.issue }}

**Current Speech ($durationSeconds seconds):**
"$currentTranscription"

Analyze how the speaker has improved or regressed. Be specific about:
1. Which previous issues have been addressed
2. Which issues persist
3. Any new issues that emerged
4. Overall progress assessment

Provide response in the same JSON format as before, with special attention to the "comparisonToPrevious" field.
""".trimIndent()

    fun createQuickTipsPrompt(transcription: String): String = """
Based on this short speech, give 3 quick, actionable tips for immediate improvement.
Keep each tip to one sentence.

Speech: "$transcription"

Format:
1. [Tip 1]
2. [Tip 2]  
3. [Tip 3]
""".trimIndent()
}
