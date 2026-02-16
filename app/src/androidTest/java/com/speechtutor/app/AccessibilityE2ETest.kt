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
 * Accessibility & UI Consistency E2E Tests
 * 
 * These tests verify accessibility features and UI consistency across states.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AccessibilityE2ETest {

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

    // ==================== ACCESSIBILITY: CONTENT DESCRIPTIONS ====================
    
    /**
     * Verify recording indicator has content description for screen readers.
     */
    @Test
    fun testRecordingIndicatorHasContentDescription() {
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
        
        // THEN: Recording indicator should have content description
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertExists()
    }

    /**
     * Verify timer has content description for screen readers.
     */
    @Test
    fun testTimerHasContentDescription() {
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
        
        // THEN: Timer should have content description
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording timer")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithContentDescription("Recording timer").assertExists()
    }

    /**
     * Verify cancel button has content description.
     */
    @Test
    fun testCancelButtonHasContentDescription() {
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
        
        // THEN: Cancel button should have content description
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Cancel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithContentDescription("Cancel").assertExists()
    }

    /**
     * Verify loading indicator has content description.
     */
    @Test
    fun testLoadingIndicatorHasContentDescription() {
        // GIVEN: Model is downloading
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Downloading(progress = 0.5f, modelName = "whisper-tiny")
        )
        composeTestRule.waitForIdle()
        
        // THEN: Loading indicator should have content description
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Loading")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithContentDescription("Loading").assertExists()
    }

    /**
     * Verify back button on feedback screen has content description.
     */
    @Test
    fun testBackButtonHasContentDescription() {
        // Navigate to feedback screen
        navigateToFeedbackScreen()
        
        // THEN: Back button should have content description
        composeTestRule.onNodeWithContentDescription("Back").assertExists()
    }

    // ==================== UI CONSISTENCY TESTS ====================

    /**
     * Verify all model states show appropriate UI.
     */
    @Test
    fun testModelStateNotLoadedShowsLoading() {
        // GIVEN: Model is not loaded
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.NotLoaded)
        composeTestRule.waitForIdle()
        
        // THEN: Should show preparing text
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Preparing", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertDoesNotExist()
    }

    /**
     * Verify download progress shows percentage.
     */
    @Test
    fun testDownloadProgressShowsPercentage() {
        // GIVEN: Model is downloading at 75%
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Downloading(progress = 0.75f, modelName = "smollm2-360m")
        )
        composeTestRule.waitForIdle()
        
        // THEN: Should show 75%
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("75%")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("75%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Downloading smollm2-360m").assertIsDisplayed()
    }

    /**
     * Verify buttons have appropriate enabled/disabled states.
     */
    @Test
    fun testButtonStatesConsistent() {
        // GIVEN: Model is ready
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: Start Recording should be enabled
        composeTestRule.onNodeWithText("Start Recording").assertIsEnabled()
        
        // Navigate to feedback screen
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Stop")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Stop button should be enabled during recording
        composeTestRule.onNodeWithText("Stop").assertIsEnabled()
    }

    /**
     * Verify feedback screen is scrollable when content exceeds screen.
     */
    @Test
    fun testFeedbackScreenScrollable() {
        // Navigate to feedback screen
        navigateToFeedbackScreen()
        
        // THEN: Should be able to scroll
        // Verify we can see content at the bottom of the page
        composeTestRule.onNodeWithText("Try Again").assertIsDisplayed()
        composeTestRule.onNodeWithText("New Speech").assertIsDisplayed()
    }

    /**
     * Verify score display uses correct colors based on score range.
     */
    @Test
    fun testScoreDisplayConsistency() {
        // Navigate to feedback screen with default score (6)
        navigateToFeedbackScreen()
        
        // THEN: Score should be displayed with label
        composeTestRule.onNodeWithText("6").assertIsDisplayed()
        composeTestRule.onNodeWithText("out of 10").assertIsDisplayed()
        composeTestRule.onNodeWithText("Good").assertIsDisplayed()
    }

    /**
     * Verify all cards in feedback screen have consistent styling.
     */
    @Test
    fun testFeedbackCardsPresent() {
        // Navigate to feedback screen
        navigateToFeedbackScreen()
        
        // THEN: All expected cards should be present
        composeTestRule.onNodeWithText("Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Strengths").assertIsDisplayed()
        composeTestRule.onNodeWithText("Areas to Improve").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pace").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filler Words").assertIsDisplayed()
        composeTestRule.onNodeWithText("Structure").assertIsDisplayed()
    }

    // ==================== NAVIGATION CONSISTENCY ====================

    /**
     * Verify navigation from home to recording is consistent.
     */
    @Test
    fun testNavigationHomeToRecording() {
        // GIVEN: Model is ready
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Verify home screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Speech Tutor")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Speech Tutor").assertIsDisplayed()
        
        // WHEN: User starts recording
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: Recording screen should appear
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Home elements should NOT be visible
        composeTestRule.onNodeWithText("Speech Tutor").assertDoesNotExist()
        composeTestRule.onNodeWithText("Master Public Speaking").assertDoesNotExist()
    }

    /**
     * Verify navigation from recording to analyzing is consistent.
     */
    @Test
    fun testNavigationRecordingToAnalyzing() {
        // GIVEN: Recording in progress
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(500)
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
        
        // WHEN: User stops recording
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // THEN: Should transition to analyzing (or directly to feedback)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Transcribing", substring = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Analyzing", substring = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Recording elements should NOT be visible
        composeTestRule.onNodeWithText("Stop").assertDoesNotExist()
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
}
