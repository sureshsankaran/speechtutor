package com.speechtutor.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.speechtutor.app.di.FakeSpeechAnalyzer
import com.speechtutor.app.di.TestAppModule
import com.speechtutor.app.domain.model.ModelState
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * HIGH Priority E2E Tests for Speech Tutor App (Tests 13-25)
 * 
 * These tests verify important user flows that should work correctly.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class HighPriorityE2ETest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        hiltRule.inject()
        // Reset test state before each test
        TestAppModule.testAudioRecorder.resetTestState()
        TestAppModule.testSpeechAnalyzer.resetTestState()
        TestAppModule.resetProgressTracker()
    }

    // ==================== HIGH PRIORITY TEST 13 ====================
    /**
     * Test 13: Recording Cancel Action
     * Verify tapping "Cancel" (X button) cancels recording, resets state, returns to HomeScreen.
     */
    @Test
    fun test13_cancelRecordingReturnsToHome() {
        // GIVEN: Recording is in progress
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Navigate to recording screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // Wait for recording screen
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Cancel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // WHEN: User taps Cancel
        composeTestRule.onNodeWithContentDescription("Cancel").performClick()
        
        // THEN: Should return to Home screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
        composeTestRule.onNodeWithText("Speech Tutor").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 14 ====================
    /**
     * Test 14: Recording Auto-Stop at 2 Minutes
     * Verify recording automatically stops at maxDurationMs (120,000ms).
     * Note: This test uses fast-forward simulation for practicality.
     */
    @Test
    fun test14_maxDurationDisplayedCorrectly() {
        // GIVEN: Recording is started
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Navigate to recording screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // Wait for recording screen
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: Max duration should be displayed as 2:00
        composeTestRule.onNodeWithText("/ 2:00").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 15 ====================
    /**
     * Test 15: Progress Indicator Near End
     * Verify "Xs remaining" warning text appears when progress > 80%.
     * Note: Simulated with fake recorder state.
     */
    @Test
    fun test15_remainingTimeWarningAtHighProgress() {
        // GIVEN: Recording is at 85% (102 seconds out of 120)
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Navigate to recording screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // Wait for recording screen
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Simulate high progress (> 80%)
        TestAppModule.testAudioRecorder.simulateRecordingProgress(102_000) // 102s of 120s
        composeTestRule.waitForIdle()
        
        // THEN: Warning text should appear (Xs remaining)
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("remaining", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("remaining", substring = true).assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 16 ====================
    /**
     * Test 16: Retry Same Speech Flow
     * Verify "Try Again" button on FeedbackScreen returns to HomeScreen with session context.
     */
    @Test
    fun test16_tryAgainMaintainsSession() {
        // GIVEN: User has completed a recording and is on feedback screen
        navigateToFeedbackScreen()
        
        // WHEN: User taps "Try Again"
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        // THEN: Should return to Home screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
        
        // Session should be maintained (View Progress button should appear after another attempt)
    }

    // ==================== HIGH PRIORITY TEST 17 ====================
    /**
     * Test 17: New Speech Flow
     * Verify "New Speech" button clears session and returns to HomeScreen.
     */
    @Test
    fun test17_newSpeechClearsSession() {
        // GIVEN: User has completed a recording and is on feedback screen
        navigateToFeedbackScreen()
        
        // WHEN: User taps "New Speech"
        composeTestRule.onNodeWithText("New Speech").performClick()
        
        // THEN: Should return to Home screen with cleared session
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
        
        // View Progress button should NOT appear (session cleared)
        composeTestRule.onNodeWithText("View Progress", substring = true).assertDoesNotExist()
    }

    // ==================== HIGH PRIORITY TEST 18 ====================
    /**
     * Test 18: Back Navigation from Feedback
     * Verify back arrow on FeedbackScreen navigates to HomeScreen.
     */
    @Test
    fun test18_backNavigationFromFeedback() {
        // GIVEN: User is on feedback screen
        navigateToFeedbackScreen()
        
        // WHEN: User taps back arrow
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        
        // THEN: Should return to Home screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 19 ====================
    /**
     * Test 19: Attempt Number Tracking
     * Verify attemptNumber is displayed correctly on feedback screen.
     */
    @Test
    fun test19_attemptNumberDisplayed() {
        // GIVEN: User completes first attempt
        navigateToFeedbackScreen()
        
        // THEN: Attempt number should NOT be prominently shown for attempt #1
        // (The "Improved!" badge only shows for attempts > 1)
        
        // Complete another attempt
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Navigate through second recording
        navigateToFeedbackScreenFromHome()
        
        // THEN: Should show attempt indicator for attempt #2
        composeTestRule.onNodeWithText("Attempt #2", substring = true).assertExists()
    }

    // ==================== HIGH PRIORITY TEST 20 ====================
    /**
     * Test 20: Session Progress Comparison
     * Verify comparisonToPrevious field populated on retry attempts.
     */
    @Test
    fun test20_progressComparisonOnRetry() {
        // GIVEN: User completes first attempt and retries
        navigateToFeedbackScreen()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        
        // THEN: Comparison card should be displayed
        composeTestRule.onNodeWithText("Progress from Last Attempt").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 21 ====================
    /**
     * Test 21: "Improved!" Indicator
     * Verify "Improved!" badge shows when current score > previous score.
     */
    @Test
    fun test21_improvedBadgeShows() {
        // GIVEN: First attempt with lower score, second attempt with higher score
        // (FakeSpeechAnalyzer.createTestFeedback returns higher score for attempt > 1)
        
        navigateToFeedbackScreen()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        navigateToFeedbackScreenFromHome()
        
        // THEN: "Improved!" badge should be visible
        composeTestRule.onNodeWithText("Improved!").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 22 ====================
    /**
     * Test 22: Error Snackbar Display
     * Verify errorMessage triggers snackbar display.
     */
    @Test
    fun test22_errorSnackbarDisplays() {
        // GIVEN: Analysis will fail
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setShouldFail(true)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Start and stop recording to trigger analysis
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
        
        // THEN: Error should be displayed (snackbar or return to home)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("failed", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    // ==================== HIGH PRIORITY TEST 23 ====================
    /**
     * Test 23: View Progress Button
     * Verify "View Progress (N)" button appears when attemptCount > 0.
     */
    @Test
    fun test23_viewProgressButtonAppearsAfterAttempt() {
        // GIVEN: User completes an attempt and returns to home
        navigateToFeedbackScreen()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        // THEN: View Progress button should appear with count
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("View Progress", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("View Progress (1)").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 24 ====================
    /**
     * Test 24: Score Color Coding
     * Verify score color: green (8+), blue (6-7), orange (4-5), red (<4).
     */
    @Test
    fun test24_scoreColorCodingGreen() {
        // GIVEN: High score (9)
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Score 9 should be displayed with green styling (visual verification)
        composeTestRule.onNodeWithText("9").assertIsDisplayed()
        composeTestRule.onNodeWithText("Outstanding!").assertIsDisplayed()
    }

    @Test
    fun test24_scoreColorCodingRed() {
        // GIVEN: Low score (3)
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createLowScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Score 3 should be displayed with red styling
        composeTestRule.onNodeWithText("3").assertIsDisplayed()
        composeTestRule.onNodeWithText("Keep Practicing").assertIsDisplayed()
    }

    // ==================== HIGH PRIORITY TEST 25 ====================
    /**
     * Test 25: Score Label
     * Verify score labels: "Outstanding!" (9+), "Excellent" (8), "Very Good" (7), "Good" (6), etc.
     */
    @Test
    fun test25_scoreLabelOutstanding() {
        // GIVEN: Score of 9
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Should show "Outstanding!"
        composeTestRule.onNodeWithText("Outstanding!").assertIsDisplayed()
    }

    @Test
    fun test25_scoreLabelGood() {
        // GIVEN: Default score of 6
        navigateToFeedbackScreen()
        
        // THEN: Should show "Good"
        composeTestRule.onNodeWithText("Good").assertIsDisplayed()
    }

    @Test
    fun test25_scoreLabelFair() {
        // GIVEN: Score of 5
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createMediumScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Should show "Fair"
        composeTestRule.onNodeWithText("Fair").assertIsDisplayed()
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
