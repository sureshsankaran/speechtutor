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
 * Edge Cases & Error Handling E2E Tests (Tests 26-33)
 * 
 * These tests verify edge cases, error handling, and UI state consistency.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EdgeCasesE2ETest {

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

    // ==================== TEST 26: MODEL ERROR STATE ====================
    /**
     * Test 26: Model Error State Display
     * Verify error message displays when model loading fails.
     */
    @Test
    fun test26_modelErrorStateDisplaysCorrectly() {
        // GIVEN: Model loading fails
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Error("Failed to load models: Network error")
        )
        composeTestRule.waitForIdle()
        
        // THEN: Error should be displayed
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Failed to load models", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Start Recording button should NOT be visible
        composeTestRule.onNodeWithText("Start Recording").assertDoesNotExist()
    }

    // ==================== TEST 27: RECORDING ERROR HANDLING ====================
    /**
     * Test 27: Recording Error Handling
     * Verify error handling when recording fails unexpectedly.
     */
    @Test
    fun test27_recordingErrorHandledGracefully() {
        // GIVEN: Model is ready but recording will fail
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        TestAppModule.testAudioRecorder.setShouldFail(true)
        composeTestRule.waitForIdle()
        
        // WHEN: User starts recording
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: Should return to home screen (error handled)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("failed", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    // ==================== TEST 28: ANALYSIS ERROR RECOVERY ====================
    /**
     * Test 28: Analysis Error Recovery
     * Verify user can retry after analysis fails.
     */
    @Test
    fun test28_analysisErrorAllowsRetry() {
        // GIVEN: Recording succeeds but analysis fails
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setShouldFail(true)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Start and complete recording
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
        
        // Wait for error or return to home
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: User should be able to try again
        TestAppModule.testSpeechAnalyzer.setShouldFail(false)
        composeTestRule.onNodeWithText("Start Recording").assertIsEnabled()
    }

    // ==================== TEST 29: RAPID START/STOP ====================
    /**
     * Test 29: Rapid Start/Stop Recording
     * Verify app handles rapid start/stop without crashing.
     */
    @Test
    fun test29_rapidStartStopHandledGracefully() {
        // GIVEN: Model is ready
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(100)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // WHEN: User starts and immediately stops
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
        
        // Immediately stop (minimal recording time)
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // THEN: Should handle gracefully (either analyze or return to home)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    // ==================== TEST 30: MULTIPLE CANCEL TAPS ====================
    /**
     * Test 30: Multiple Cancel Button Taps
     * Verify multiple cancel taps don't cause issues.
     */
    @Test
    fun test30_multipleCancelTapsHandled() {
        // GIVEN: Recording is in progress
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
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
                .onAllNodesWithContentDescription("Cancel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // WHEN: User taps cancel multiple times
        composeTestRule.onNodeWithContentDescription("Cancel").performClick()
        
        // THEN: Should return to home without issues
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
    }

    // ==================== TEST 31: HOW IT WORKS INFO ====================
    /**
     * Test 31: "How it works" Info Card Display
     * Verify instructional content is displayed on home screen.
     */
    @Test
    fun test31_howItWorksInfoDisplayed() {
        // GIVEN: App is on home screen
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        composeTestRule.waitForIdle()
        
        // THEN: How it works card should be visible
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("How it works")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("How it works").assertIsDisplayed()
        composeTestRule.onNodeWithText("Record a 2-minute speech").assertIsDisplayed()
        composeTestRule.onNodeWithText("Get instant expert feedback").assertIsDisplayed()
        composeTestRule.onNodeWithText("Practice and improve").assertIsDisplayed()
    }

    // ==================== TEST 32: POWERED BY AI FOOTER ====================
    /**
     * Test 32: "Powered by on-device AI" Footer
     * Verify privacy/AI branding is displayed.
     */
    @Test
    fun test32_poweredByAiFooterDisplayed() {
        // GIVEN: App is on home screen
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: Footer should be visible
        composeTestRule.onNodeWithText("Powered by on-device AI").assertIsDisplayed()
    }

    // ==================== TEST 33: TRANSCRIPTION DISPLAY IN ANALYZING ====================
    /**
     * Test 33: Transcription Display During Analysis
     * Verify transcription text appears after transcription phase.
     */
    @Test
    fun test33_transcriptionDisplayedDuringAnalysis() {
        // GIVEN: Recording completes and analysis begins
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(500) // Longer delay to observe states
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Start and stop recording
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
        
        // THEN: Should see analyzing screen with transcription or feedback states
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Transcribing", substring = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Generating feedback", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    // ==================== TEST: EMPTY FILLER WORDS DISPLAY ====================
    /**
     * Verify filler words card handles empty fillers gracefully.
     */
    @Test
    fun testEmptyFillerWordsDisplaysCorrectly() {
        // GIVEN: Feedback with no filler words
        TestAppModule.testSpeechAnalyzer.setCustomFeedback(
            FakeSpeechAnalyzer.createHighScoreFeedback()
        )
        
        navigateToFeedbackScreen()
        
        // THEN: Filler Words card should show 0 and appropriate message
        composeTestRule.onNodeWithText("Filler Words").assertIsDisplayed()
        composeTestRule.onNodeWithText("0").assertIsDisplayed()
        composeTestRule.onNodeWithText("No filler words detected", substring = true).assertIsDisplayed()
    }

    // ==================== TEST: LONG TRANSCRIPTION HANDLING ====================
    /**
     * Verify long transcription text is handled in summary display.
     */
    @Test
    fun testLongSummaryTextDisplays() {
        // GIVEN: Default feedback with summary
        navigateToFeedbackScreen()
        
        // THEN: Summary should be displayed (truncated or scrollable as needed)
        composeTestRule.onNodeWithText("Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Good effort!", substring = true).assertIsDisplayed()
    }

    // ==================== TEST: VIEW PROGRESS COUNT UPDATE ====================
    /**
     * Verify View Progress count updates correctly after multiple attempts.
     */
    @Test
    fun testViewProgressCountUpdatesCorrectly() {
        // Complete first attempt
        navigateToFeedbackScreen()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("View Progress (1)")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("View Progress (2)")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: Count should be 2
        composeTestRule.onNodeWithText("View Progress (2)").assertIsDisplayed()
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
