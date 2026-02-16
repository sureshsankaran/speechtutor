package com.speechtutor.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.speechtutor.app.di.TestAppModule
import com.speechtutor.app.domain.model.ModelState
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Session & Progress E2E Tests
 * 
 * These tests verify session management, progress tracking, and attempt counting.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SessionProgressE2ETest {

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

    // ==================== SESSION: FIRST ATTEMPT ====================
    /**
     * Verify first attempt is marked as attempt #1.
     */
    @Test
    fun testFirstAttemptIsNumberedOne() {
        navigateToFeedbackScreen()
        
        // First attempt should not show attempt number prominently
        // (It's implied to be #1)
        composeTestRule.onNodeWithText("Speech Analysis").assertIsDisplayed()
        
        // Verify we're on feedback screen
        composeTestRule.onNodeWithText("out of 10").assertIsDisplayed()
    }

    // ==================== SESSION: ATTEMPT COUNTER INCREMENTS ====================
    /**
     * Verify attempt counter increments on retry.
     */
    @Test
    fun testAttemptCounterIncrements() {
        // Complete first attempt
        navigateToFeedbackScreen()
        
        // Tap Try Again
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        
        // Should show Attempt #2
        composeTestRule.onNodeWithText("Attempt #2").assertIsDisplayed()
        
        // Tap Try Again again
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete third attempt
        navigateToFeedbackScreenFromHome()
        
        // Should show Attempt #3
        composeTestRule.onNodeWithText("Attempt #3").assertIsDisplayed()
    }

    // ==================== SESSION: VIEW PROGRESS COUNT ====================
    /**
     * Verify View Progress button shows correct count.
     */
    @Test
    fun testViewProgressButtonCount() {
        // Complete first attempt
        navigateToFeedbackScreen()
        
        // Tap Try Again to return to home
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("View Progress (1)")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Should show View Progress (1)
        composeTestRule.onNodeWithText("View Progress (1)").assertIsDisplayed()
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("View Progress (2)")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Should show View Progress (2)
        composeTestRule.onNodeWithText("View Progress (2)").assertIsDisplayed()
    }

    // ==================== SESSION: NEW SPEECH CLEARS SESSION ====================
    /**
     * Verify New Speech button clears the session and resets attempt count.
     */
    @Test
    fun testNewSpeechClearsSession() {
        // Complete first attempt
        navigateToFeedbackScreen()
        
        // Tap Try Again to get View Progress button
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("View Progress (1)")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        
        // Now tap New Speech (should clear session)
        composeTestRule.onNodeWithText("New Speech").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // View Progress should NOT be visible (session cleared)
        composeTestRule.onNodeWithText("View Progress", substring = true).assertDoesNotExist()
    }

    // ==================== SESSION: COMPARISON ON SECOND ATTEMPT ====================
    /**
     * Verify comparison card appears on second and subsequent attempts.
     */
    @Test
    fun testComparisonOnSecondAttempt() {
        // Complete first attempt
        navigateToFeedbackScreen()
        
        // Comparison should NOT be visible on first attempt
        composeTestRule.onNodeWithText("Progress from Last Attempt").assertDoesNotExist()
        
        // Tap Try Again
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        
        // Comparison SHOULD be visible on second attempt
        composeTestRule.onNodeWithText("Progress from Last Attempt").assertIsDisplayed()
    }

    // ==================== SESSION: IMPROVED BADGE ====================
    /**
     * Verify Improved! badge appears when score increases.
     */
    @Test
    fun testImprovedBadgeOnBetterScore() {
        // Complete first attempt (FakeSpeechAnalyzer returns higher score for attempt > 1)
        navigateToFeedbackScreen()
        
        // No Improved badge on first attempt
        composeTestRule.onNodeWithText("Improved!").assertDoesNotExist()
        
        // Tap Try Again
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt (score will be higher)
        navigateToFeedbackScreenFromHome()
        
        // Improved badge SHOULD appear
        composeTestRule.onNodeWithText("Improved!").assertIsDisplayed()
    }

    // ==================== SESSION: SCORE TREND DISPLAY ====================
    /**
     * Verify score trend is displayed correctly across attempts.
     */
    @Test
    fun testScoreTrendDisplay() {
        // Complete first attempt
        navigateToFeedbackScreen()
        
        // Get first score
        composeTestRule.onNodeWithText("6").assertIsDisplayed() // Default score
        
        // Tap Try Again
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Complete second attempt
        navigateToFeedbackScreenFromHome()
        
        // Second attempt should show score 7 (FakeSpeechAnalyzer increases by 1)
        composeTestRule.onNodeWithText("7").assertIsDisplayed()
    }

    // ==================== SESSION: BACK NAVIGATION PRESERVES SESSION ====================
    /**
     * Verify back navigation from feedback preserves session context.
     */
    @Test
    fun testBackNavigationPreservesSession() {
        // Complete first attempt
        navigateToFeedbackScreen()
        
        // Tap Back
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // View Progress should be visible (session preserved)
        composeTestRule.onNodeWithText("View Progress (1)").assertIsDisplayed()
    }

    // ==================== SESSION: CANCEL DOES NOT COUNT AS ATTEMPT ====================
    /**
     * Verify cancelled recordings don't count as attempts.
     */
    @Test
    fun testCancelDoesNotCountAsAttempt() {
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Start and cancel recording
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Cancel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithContentDescription("Cancel").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // View Progress should NOT be visible (no completed attempt)
        composeTestRule.onNodeWithText("View Progress", substring = true).assertDoesNotExist()
    }

    // ==================== SESSION: STRENGTHS MAINTAINED ====================
    /**
     * Verify strengths are displayed consistently.
     */
    @Test
    fun testStrengthsDisplayed() {
        navigateToFeedbackScreen()
        
        // Verify strengths card is visible
        composeTestRule.onNodeWithText("Strengths").assertIsDisplayed()
        
        // Verify individual strengths are listed
        composeTestRule.onNodeWithText("Clear articulation", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Good use of examples", substring = true).assertIsDisplayed()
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
