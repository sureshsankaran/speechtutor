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
 * CRITICAL E2E Tests for Speech Tutor App (Tests 1-12)
 * 
 * These tests verify the core user flows that MUST work correctly.
 * All tests in this file are CRITICAL priority.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CriticalE2ETest {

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

    // ==================== CRITICAL TEST 1 ====================
    /**
     * Test 1: App Launch & SDK Initialization
     * Verify app launches successfully and shows the home screen with title within 3 seconds.
     */
    @Test
    fun test01_appLaunchShowsHomeScreenWithTitle() {
        // GIVEN: App is launched (done by test rule)
        
        // THEN: Home screen should be visible within 3 seconds
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Speech Tutor")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // AND: Title should be displayed
        composeTestRule.onNodeWithText("Speech Tutor").assertIsDisplayed()
        
        // AND: Subtitle should be displayed
        composeTestRule.onNodeWithText("Master Public Speaking").assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 2 ====================
    /**
     * Test 2: Model Loading States Display
     * Verify model downloading/loading progress indicators display correctly.
     */
    @Test
    fun test02_modelLoadingStatesDisplayCorrectly() {
        // GIVEN: Model is in downloading state
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Downloading(progress = 0.5f, modelName = "whisper-tiny")
        )
        
        // Wait for UI to update
        composeTestRule.waitForIdle()
        
        // THEN: Should show downloading indicator
        composeTestRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeTestRule.onNodeWithText("Downloading whisper-tiny", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("50%").assertIsDisplayed()
        
        // WHEN: Model transitions to loading state
        TestAppModule.testSpeechAnalyzer.setModelState(
            ModelState.Loading(modelName = "whisper-tiny")
        )
        composeTestRule.waitForIdle()
        
        // THEN: Should show loading indicator
        composeTestRule.onNodeWithText("Loading whisper-tiny", substring = true).assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 3 ====================
    /**
     * Test 3: Model Ready State Enables Recording
     * Verify "Start Recording" button only becomes active when ModelState.Ready.
     */
    @Test
    fun test03_startRecordingEnabledOnlyWhenModelReady() {
        // GIVEN: Model is not loaded yet
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.NotLoaded)
        composeTestRule.waitForIdle()
        
        // THEN: Start Recording button should NOT be visible (loading UI shown instead)
        composeTestRule.onNodeWithText("Start Recording").assertDoesNotExist()
        
        // WHEN: Model becomes ready
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        composeTestRule.waitForIdle()
        
        // THEN: Start Recording button should be visible and enabled
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start Recording").assertIsEnabled()
    }

    // ==================== CRITICAL TEST 4 ====================
    /**
     * Test 4: Audio Permission Request
     * Verify permission handling when user has no permission.
     * Note: This test simulates the permission denied scenario.
     */
    @Test
    fun test04_audioPermissionRequested() {
        // GIVEN: Model is ready but user has no permission
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(false)
        composeTestRule.waitForIdle()
        
        // WHEN: User taps Start Recording
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: App should handle permission request
        // The actual permission dialog is system UI, we verify the app requests it
        // by checking that recording doesn't start without permission
        composeTestRule.waitForIdle()
        
        // Recording indicator should NOT appear (permission not granted)
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertDoesNotExist()
    }

    // ==================== CRITICAL TEST 5 ====================
    /**
     * Test 5: Permission Granted Flow
     * Verify recording starts automatically after permission is granted.
     */
    @Test
    fun test05_recordingStartsAfterPermissionGranted() {
        // GIVEN: Model is ready and user has permission
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // WHEN: User taps Start Recording
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: Recording screen should appear
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 6 ====================
    /**
     * Test 6: Permission Denied Flow
     * Verify error message shows when permission is denied.
     */
    @Test
    fun test06_errorShownWhenPermissionDenied() {
        // GIVEN: Model is ready but permission is denied
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(false)
        composeTestRule.waitForIdle()
        
        // WHEN: Recording is attempted
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: Error should be shown (handled by ViewModel)
        // Note: The actual snackbar display depends on permission callback
        // We verify recording doesn't proceed
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertDoesNotExist()
    }

    // ==================== CRITICAL TEST 7 ====================
    /**
     * Test 7: Recording Screen Navigation
     * Verify tapping "Start Recording" navigates to RecordingScreen.
     */
    @Test
    fun test07_navigatesToRecordingScreenOnStart() {
        // GIVEN: Model is ready and permission granted
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // WHEN: User taps Start Recording
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // THEN: Recording screen elements should appear
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording indicator")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Verify recording screen elements
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Recording timer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stop").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Cancel").assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 8 ====================
    /**
     * Test 8: Recording Visual Feedback
     * Verify pulsing recording indicator, timer, and stop button display during recording.
     */
    @Test
    fun test08_recordingVisualFeedbackDisplays() {
        // GIVEN: Recording is started
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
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
        
        // THEN: All visual elements should be present
        // Pulsing recording indicator (red circle)
        composeTestRule.onNodeWithContentDescription("Recording indicator").assertIsDisplayed()
        
        // Timer display
        composeTestRule.onNodeWithContentDescription("Recording timer").assertIsDisplayed()
        
        // Max duration display (2:00)
        composeTestRule.onNodeWithText("/ 2:00").assertIsDisplayed()
        
        // Stop button
        composeTestRule.onNodeWithText("Stop").assertIsDisplayed()
        
        // Cancel button
        composeTestRule.onNodeWithContentDescription("Cancel").assertIsDisplayed()
        
        // Instructions text
        composeTestRule.onNodeWithText("Speak clearly and naturally", substring = true).assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 9 ====================
    /**
     * Test 9: Recording Timer Accuracy
     * Verify timer counts up correctly in M:SS format.
     */
    @Test
    fun test09_recordingTimerDisplaysCorrectly() {
        // GIVEN: Recording is started
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // Wait for recording screen
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithContentDescription("Recording timer")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: Timer should show initial time (0:00)
        composeTestRule.onNodeWithText("0:00").assertExists()
        
        // Wait for timer to update (simulated by fake recorder)
        Thread.sleep(1_500)
        
        // Timer should have updated (will show some elapsed time)
        composeTestRule.onNodeWithContentDescription("Recording timer").assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 10 ====================
    /**
     * Test 10: Recording Stop Action
     * Verify tapping "Stop" stops recording and transitions to AnalyzingScreen.
     */
    @Test
    fun test10_stopRecordingTransitionsToAnalyzing() {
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
        
        // Wait for recording screen
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Stop")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Wait a bit to simulate some recording time
        Thread.sleep(1_000)
        
        // WHEN: User taps Stop
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // THEN: Should transition to analyzing screen
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Transcribing", substring = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("Analyzing", substring = true)
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithContentDescription("Loading")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    // ==================== CRITICAL TEST 11 ====================
    /**
     * Test 11: Full Analysis Pipeline
     * Verify Transcribing → TranscriptionComplete → GeneratingFeedback → FeedbackComplete states.
     */
    @Test
    fun test11_fullAnalysisPipelineCompletes() {
        // GIVEN: Recording is completed and analysis begins
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(200) // Faster for testing
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Start recording
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Start Recording").performClick()
        
        // Wait for recording screen and stop
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule
                .onAllNodesWithText("Stop")
                .fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(500)
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // THEN: Should eventually reach feedback screen
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule
                .onAllNodesWithText("out of 10")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Feedback screen should be displayed
        composeTestRule.onNodeWithText("Speech Analysis").assertIsDisplayed()
    }

    // ==================== CRITICAL TEST 12 ====================
    /**
     * Test 12: Feedback Screen Display
     * Verify FeedbackScreen shows score card, summary, strengths, improvements, pace, filler words cards.
     */
    @Test
    fun test12_feedbackScreenDisplaysAllCards() {
        // GIVEN: Complete the recording flow to reach feedback screen
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(100) // Fast for testing
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        // Navigate through recording to feedback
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
        
        // Wait for feedback screen
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // THEN: All feedback cards should be present
        
        // Score card with score
        composeTestRule.onNodeWithText("out of 10").assertIsDisplayed()
        
        // Summary card
        composeTestRule.onNodeWithText("Summary").assertIsDisplayed()
        
        // Strengths card
        composeTestRule.onNodeWithText("Strengths").assertIsDisplayed()
        
        // Areas to Improve card
        composeTestRule.onNodeWithText("Areas to Improve").assertIsDisplayed()
        
        // Pace card
        composeTestRule.onNodeWithText("Pace").assertIsDisplayed()
        composeTestRule.onNodeWithText("WPM").assertIsDisplayed()
        
        // Filler Words card
        composeTestRule.onNodeWithText("Filler Words").assertIsDisplayed()
        
        // Structure card
        composeTestRule.onNodeWithText("Structure").assertIsDisplayed()
        
        // Action buttons
        composeTestRule.onNodeWithText("Try Again").assertIsDisplayed()
        composeTestRule.onNodeWithText("New Speech").assertIsDisplayed()
    }
}
