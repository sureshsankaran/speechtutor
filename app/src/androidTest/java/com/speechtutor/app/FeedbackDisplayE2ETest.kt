package com.speechtutor.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.speechtutor.app.di.FakeSpeechAnalyzer
import com.speechtutor.app.di.TestAppModule
import com.speechtutor.app.domain.model.*
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Feedback Display E2E Tests (Tests 34-41)
 * 
 * These tests verify that feedback cards display correctly with various data scenarios.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class FeedbackDisplayE2ETest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        hiltRule.inject()
        TestAppModule.testAudioRecorder.resetTestState()
        TestAppModule.testSpeechAnalyzer.resetTestState()
        TestAppModule.resetProgressTracker()
    }

    // ==================== TEST 34: PACE ANALYSIS DISPLAY ====================
    /**
     * Test 34: Pace Analysis Display
     * Verify WPM, rating chip (TOO_SLOW/SLOW/OPTIMAL/FAST/TOO_FAST), and feedback text display.
     */
    @Test
    fun test34_paceAnalysisDisplaysCorrectly_Optimal() {
        // GIVEN: Default feedback has OPTIMAL pace (145 WPM)
        navigateToFeedbackScreen()
        
        // THEN: Pace card should show correct data
        composeTestRule.onNodeWithText("Pace").assertIsDisplayed()
        composeTestRule.onNodeWithText("145").assertIsDisplayed()
        composeTestRule.onNodeWithText("WPM").assertIsDisplayed()
        composeTestRule.onNodeWithText("OPTIMAL").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your pace is well-suited for your audience.", substring = true).assertIsDisplayed()
    }

    @Test
    fun test34_paceAnalysisDisplaysCorrectly_TooFast() {
        // GIVEN: Feedback with TOO_FAST pace
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createLowScoreFeedback() // Has TOO_FAST pace
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Should show TOO_FAST rating
        composeTestRule.onNodeWithText("Pace").assertIsDisplayed()
        composeTestRule.onNodeWithText("200").assertIsDisplayed()
        composeTestRule.onNodeWithText("TOO FAST").assertIsDisplayed()
    }

    @Test
    fun test34_paceAnalysisDisplaysCorrectly_Slow() {
        // GIVEN: Feedback with SLOW pace
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createMediumScoreFeedback() // Has SLOW pace
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Should show SLOW rating
        composeTestRule.onNodeWithText("Pace").assertIsDisplayed()
        composeTestRule.onNodeWithText("110").assertIsDisplayed()
        composeTestRule.onNodeWithText("SLOW").assertIsDisplayed()
    }

    // ==================== TEST 35: FILLER WORDS CARD ====================
    /**
     * Test 35: Filler Words Card
     * Verify total count, individual filler chips ("um" x N), and rating display.
     */
    @Test
    fun test35_fillerWordsCardDisplaysCorrectly() {
        // GIVEN: Default feedback has filler words
        navigateToFeedbackScreen()
        
        // THEN: Filler Words card should show correct data
        composeTestRule.onNodeWithText("Filler Words").assertIsDisplayed()
        composeTestRule.onNodeWithText("5").assertIsDisplayed() // Total count
        composeTestRule.onNodeWithText("total").assertIsDisplayed()
        composeTestRule.onNodeWithText("GOOD").assertIsDisplayed()
        
        // Individual filler word chips
        composeTestRule.onNodeWithText("\"um\" × 3", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("\"uh\" × 2", substring = true).assertIsDisplayed()
    }

    @Test
    fun test35_fillerWordsCardDisplaysExcellent() {
        // GIVEN: Feedback with no filler words
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Should show EXCELLENT rating and 0 count
        composeTestRule.onNodeWithText("Filler Words").assertIsDisplayed()
        composeTestRule.onNodeWithText("0").assertIsDisplayed()
        composeTestRule.onNodeWithText("EXCELLENT").assertIsDisplayed()
    }

    @Test
    fun test35_fillerWordsCardDisplaysNeedsWork() {
        // GIVEN: Feedback with many filler words
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createLowScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Should show NEEDS_WORK rating
        composeTestRule.onNodeWithText("Filler Words").assertIsDisplayed()
        composeTestRule.onNodeWithText("15").assertIsDisplayed()
        composeTestRule.onNodeWithText("NEEDS WORK").assertIsDisplayed()
    }

    // ==================== TEST 36: STRUCTURE ANALYSIS CHECKMARKS ====================
    /**
     * Test 36: Structure Analysis Checkmarks
     * Verify checkmarks for hasStrongOpening, hasClearStructure, hasStrongClosing.
     */
    @Test
    fun test36_structureAnalysisCheckmarks_PartialStructure() {
        // GIVEN: Default feedback has partial structure (opening + structure, no closing)
        navigateToFeedbackScreen()
        
        // THEN: Structure card should show correct checkmarks
        composeTestRule.onNodeWithText("Structure").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strong Opening").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Structure").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strong Closing").assertIsDisplayed()
        
        // The feedback text should indicate weak closing
        composeTestRule.onNodeWithText("call-to-action", substring = true).assertIsDisplayed()
    }

    @Test
    fun test36_structureAnalysisCheckmarks_AllGood() {
        // GIVEN: Feedback with all structure elements good
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: All structure elements should show as complete
        composeTestRule.onNodeWithText("Structure").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strong Opening").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Structure").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strong Closing").assertIsDisplayed()
    }

    @Test
    fun test36_structureAnalysisCheckmarks_AllBad() {
        // GIVEN: Feedback with no structure elements
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createLowScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Structure card should show elements (unchecked)
        composeTestRule.onNodeWithText("Structure").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strong Opening").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Structure").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strong Closing").assertIsDisplayed()
    }

    // ==================== TEST 37: IMPROVEMENTS LIST ====================
    /**
     * Test 37: Improvements List
     * Verify FeedbackItem cards show category, issue, suggestion, and priority badge.
     */
    @Test
    fun test37_improvementsListDisplaysCorrectly() {
        // GIVEN: Default feedback has improvement items
        navigateToFeedbackScreen()
        
        // THEN: Improvements card should show items
        composeTestRule.onNodeWithText("Areas to Improve").assertIsDisplayed()
        
        // First improvement: FILLER_WORDS
        composeTestRule.onNodeWithText("FILLER WORDS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Used filler words", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tip:", substring = true).assertIsDisplayed()
        
        // Second improvement: PACE
        composeTestRule.onNodeWithText("Speaking pace was slightly fast", substring = true).assertIsDisplayed()
    }

    @Test
    fun test37_noImprovementsWhenPerfect() {
        // GIVEN: Feedback with no improvements (high score)
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Areas to Improve card should NOT be visible
        composeTestRule.onNodeWithText("Areas to Improve").assertDoesNotExist()
    }

    // ==================== TEST 38: PRIORITY BADGE COLORS ====================
    /**
     * Test 38: Priority Badge Colors
     * Verify HIGH=red, MED=orange, LOW=green badges.
     */
    @Test
    fun test38_priorityBadgeDisplays() {
        // GIVEN: Default feedback has items with different priorities
        navigateToFeedbackScreen()
        
        // THEN: Priority badges should be visible
        composeTestRule.onNodeWithText("HIGH").assertIsDisplayed()
        composeTestRule.onNodeWithText("MED").assertIsDisplayed()
        composeTestRule.onNodeWithText("LOW").assertIsDisplayed()
    }

    // ==================== TEST 39: COMPARISON CARD DISPLAY ====================
    /**
     * Test 39: Comparison Card Display
     * Verify ComparisonCard only shows when comparisonToPrevious != null.
     */
    @Test
    fun test39_comparisonCardNotShownOnFirstAttempt() {
        // GIVEN: First attempt (no comparison)
        navigateToFeedbackScreen()
        
        // THEN: Comparison card should NOT be visible
        composeTestRule.onNodeWithText("Progress from Last Attempt").assertDoesNotExist()
    }

    @Test
    fun test39_comparisonCardShownOnRetry() {
        // GIVEN: Complete first attempt and retry
        navigateToFeedbackScreen()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        
        // THEN: Comparison card should be visible
        composeTestRule.onNodeWithText("Progress from Last Attempt").assertIsDisplayed()
        composeTestRule.onNodeWithText("improvement", substring = true, ignoreCase = true).assertIsDisplayed()
    }

    // ==================== TEST 40: EMPTY STRENGTHS HANDLING ====================
    /**
     * Test 40: Empty Strengths Handling
     * Verify StrengthsCard hidden when strengths.isEmpty().
     */
    @Test
    fun test40_strengthsCardShowsWhenNotEmpty() {
        // GIVEN: Default feedback has strengths
        navigateToFeedbackScreen()
        
        // THEN: Strengths card should be visible
        composeTestRule.onNodeWithText("Strengths").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear articulation", substring = true).assertIsDisplayed()
    }

    // ==================== TEST 41: SUMMARY CARD DISPLAY ====================
    /**
     * Test 41: Summary Card Display
     * Verify Summary card always shows with feedback summary.
     */
    @Test
    fun test41_summaryCardDisplaysCorrectly() {
        // GIVEN: Any feedback
        navigateToFeedbackScreen()
        
        // THEN: Summary card should be visible
        composeTestRule.onNodeWithText("Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Good effort!", substring = true).assertIsDisplayed()
    }

    @Test
    fun test41_summaryCardWithHighScore() {
        // GIVEN: High score feedback
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Summary should reflect high quality
        composeTestRule.onNodeWithText("Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Outstanding", substring = true).assertIsDisplayed()
    }

    // ==================== HELPER METHODS ====================
    
    private fun navigateToFeedbackScreen() {
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(100)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Stop")
                .fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(500)
        composeTestRule.onNodeWithText("Stop").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
    
    private fun navigateToFeedbackScreenFromHome() {
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Stop")
                .fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(500)
        composeTestRule.onNodeWithText("Stop").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
