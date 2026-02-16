package com.speechtutor.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.speechtutor.app.data.audio.AudioRecordingState
import com.speechtutor.app.di.TestAppModule
import com.speechtutor.app.domain.model.AnalysisState
import com.speechtutor.app.domain.model.ModelState
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI State Transitions E2E Tests
 * 
 * These tests verify that UI correctly reflects all possible state transitions.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class StateTransitionsE2ETest {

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

    // ==================== MODEL STATE TRANSITIONS ====================

    /**
     * Test: NotLoaded → Downloading transition shows progress.
     */
    @Test
    fun testNotLoadedToDownloadingTransition() {
        // GIVEN: Model is not loaded
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.NotLoaded)
        composeTestRule.waitForIdle()
        
        // THEN: Should show preparing text
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Preparing", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // WHEN: Transitions to Downloading
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Downloading(0.0f, "whisper-tiny")
        )
        composeTestRule.waitForIdle()
        
        // THEN: Should show downloading with 0%
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Downloading whisper-tiny")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("0%").assertIsDisplayed()
    }

    /**
     * Test: Downloading progress updates UI correctly.
     */
    @Test
    fun testDownloadingProgressUpdates() {
        // Test various progress percentages
        val progressValues = listOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)
        val expectedTexts = listOf("0%", "25%", "50%", "75%", "100%")
        
        progressValues.zip(expectedTexts).forEach { (progress, expectedText) ->
            TestAppModule.testSpeechAnalyzer.setModelState(
                ModelState.Downloading(progress, "whisper-tiny")
            )
            composeTestRule.waitForIdle()
            
            composeTestRule.waitUntil(timeoutMillis = 2_000) {
                composeTestRule
                    .onAllNodesWithText(expectedText)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithText(expectedText).assertIsDisplayed()
        }
    }

    /**
     * Test: Downloading → Loading transition.
     */
    @Test
    fun testDownloadingToLoadingTransition() {
        // GIVEN: Model is downloading
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Downloading(1.0f, "smollm2-360m")
        )
        composeTestRule.waitForIdle()
        
        // WHEN: Transitions to Loading
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Loading("smollm2-360m")
        )
        composeTestRule.waitForIdle()
        
        // THEN: Should show loading text
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Loading smollm2-360m")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Loading smollm2-360m").assertIsDisplayed()
    }

    /**
     * Test: Loading → Ready transition enables button.
     */
    @Test
    fun testLoadingToReadyTransition() {
        // GIVEN: Model is loading
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Loading("whisper-tiny")
        )
        composeTestRule.waitForIdle()
        
        // Start Recording should NOT exist
        composeTestRule.onNodeWithText("Start Recording").assertDoesNotExist()
        
        // WHEN: Transitions to Ready
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        composeTestRule.waitForIdle()
        
        // THEN: Start Recording should appear and be enabled
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start Recording").assertIsEnabled()
    }

    /**
     * Test: Any state → Error shows error message.
     */
    @Test
    fun testErrorStateShowsMessage() {
        val errorMessage = "Network error: Failed to download models"
        
        // GIVEN: Any state
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Downloading(0.5f, "whisper-tiny")
        )
        composeTestRule.waitForIdle()
        
        // WHEN: Transitions to Error
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Error(errorMessage)
        )
        composeTestRule.waitForIdle()
        
        // THEN: Error message should be displayed
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText(errorMessage, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Start Recording should NOT be available
        composeTestRule.onNodeWithText("Start Recording").assertDoesNotExist()
    }

    // ==================== RECORDING STATE TRANSITIONS ====================

    /**
     * Test: Idle → Recording transition shows recording UI.
     */
    @Test
    fun testIdleToRecordingTransition() {
        // GIVEN: Model ready, permission granted
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // WHEN: Start Recording clicked
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: Recording UI should appear
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Verify all recording elements
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Recording timer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stop").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Cancel").assertIsDisplayed()
    }

    /**
     * Test: Recording → Completed → Transcribing transition.
     */
    @Test
    fun testRecordingToTranscribingTransition() {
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
        
        // WHEN: Stop recording
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // THEN: Should transition to transcribing/analyzing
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
        
        // Stop button should no longer be visible
        composeTestRule.onNodeWithText("Stop").assertDoesNotExist()
    }

    /**
     * Test: Recording → Idle via Cancel.
     */
    @Test
    fun testRecordingToIdleViaCancel() {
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
        
        // WHEN: Cancel recording
        composeTestRule.onNodeWithContentDescription("Cancel").performClick()
        
        // THEN: Should return to home screen (Idle state)
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Recording UI should not be visible
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertDoesNotExist()
    }

    // ==================== ANALYSIS STATE TRANSITIONS ====================

    /**
     * Test: Transcribing → TranscriptionComplete → GeneratingFeedback.
     */
    @Test
    fun testAnalysisStateTransitions() {
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(300) // Slow enough to observe states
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
        Thread.sleep(300)
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // Should eventually reach feedback screen
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Verify feedback screen is displayed
        composeTestRule.onNodeWithText("Speech Analysis").assertIsDisplayed()
        composeTestRule.onNodeWithText("out of 10").assertIsDisplayed()
    }

    /**
     * Test: Analysis error shows error and returns to home.
     */
    @Test
    fun testAnalysisErrorTransition() {
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setShouldFail(true)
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
        Thread.sleep(300)
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // Should return to home screen (error handled)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Feedback screen should NOT be visible
        composeTestRule.onNodeWithText("Speech Analysis").assertDoesNotExist()
    }

    // ==================== FEEDBACK → HOME TRANSITIONS ====================

    /**
     * Test: FeedbackComplete → Home via Try Again.
     */
    @Test
    fun testFeedbackToHomeViaTryAgain() {
        navigateToFeedbackScreen()
        
        // WHEN: Tap Try Again
        composeTestRule.onNodeWithText("Try Again").performClick()
        
        // THEN: Should return to home
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Session should be maintained (View Progress visible)
        composeTestRule.onNodeWithText("View Progress (1)").assertIsDisplayed()
    }

    /**
     * Test: FeedbackComplete → Home via New Speech (clears session).
     */
    @Test
    fun testFeedbackToHomeViaNewSpeech() {
        navigateToFeedbackScreen()
        
        // WHEN: Tap New Speech
        composeTestRule.onNodeWithText("New Speech").performClick()
        
        // THEN: Should return to home with cleared session
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Session should be cleared (View Progress NOT visible)
        composeTestRule.onNodeWithText("View Progress", substring = true).assertDoesNotExist()
    }

    /**
     * Test: FeedbackComplete → Home via Back button.
     */
    @Test
    fun testFeedbackToHomeViaBack() {
        navigateToFeedbackScreen()
        
        // WHEN: Tap Back
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        
        // THEN: Should return to home
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Session should be maintained
        composeTestRule.onNodeWithText("View Progress (1)").assertIsDisplayed()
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
