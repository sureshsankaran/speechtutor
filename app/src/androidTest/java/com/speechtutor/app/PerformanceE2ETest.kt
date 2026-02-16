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
 * Performance & Stress E2E Tests
 * 
 * These tests verify the app handles stress scenarios and maintains good performance.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PerformanceE2ETest {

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

    // ==================== PERFORMANCE TEST: APP LAUNCH ====================
    /**
     * Verify app launches and shows home screen within acceptable time.
     */
    @Test
    fun testAppLaunchPerformance() {
        val startTime = System.currentTimeMillis()
        
        // Wait for home screen to appear
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Speech Tutor")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        val launchTime = System.currentTimeMillis() - startTime
        
        // App should launch within 5 seconds
        assert(launchTime < 5_000) { "App launch took too long: ${launchTime}ms" }
        
        composeTestRule.onNodeWithText("Speech Tutor").assertIsDisplayed()
    }

    // ==================== STRESS TEST: RAPID BUTTON CLICKS ====================
    /**
     * Verify app handles rapid button clicks without crashing.
     */
    @Test
    fun testRapidButtonClicks() {
        // GIVEN: Model is ready
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // WHEN: User rapidly clicks Start Recording multiple times
        repeat(5) {
            try {
                composeTestRule.onNodeWithText("Start Recording").performClick()
            } catch (e: Exception) {
                // Button may not be visible after first click
            }
        }
        
        // THEN: App should handle gracefully (either in recording or shows error)
        composeTestRule.waitForIdle()
        
        // App should be in a valid state
        val isRecording = composeTestRule
            .onAllNodesWithContentDescription("Recording indicator")
            .fetchSemanticsNodes().isNotEmpty()
        val isOnHome = composeTestRule
            .onAllNodesWithText("Start Recording")
            .fetchSemanticsNodes().isNotEmpty()
        
        assert(isRecording || isOnHome) { "App is in invalid state after rapid clicks" }
    }

    // ==================== STRESS TEST: MULTIPLE SESSION FLOW ====================
    /**
     * Verify app handles multiple recording sessions without memory issues.
     */
    @Test
    fun testMultipleSessionsStability() {
        // Complete 3 full recording sessions
        repeat(3) { sessionIndex ->
            // Navigate to feedback screen
            TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
            TestAppModule.testSpeechAnalyzer.setSimulatedDelay(50)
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
            Thread.sleep(200)
            composeTestRule.onNodeWithText("Stop").performClick()
            
            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                composeTestRule
                    .onAllNodesWithText("Speech Analysis")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            
            // Return to home for next session (New Speech clears session)
            composeTestRule.onNodeWithText("New Speech").performClick()
            
            composeTestRule.waitUntil(timeoutMillis = 2_000) {
                composeTestRule
                    .onAllNodesWithText("Start Recording")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            
            // Reset for next session
            TestAppModule.testAudioRecorder.resetTestState()
            TestAppModule.testSpeechAnalyzer.resetTestState()
            TestAppModule.resetProgressTracker()
        }
        
        // THEN: App should still be responsive
        composeTestRule.onNodeWithText("Speech Tutor").assertIsDisplayed()
    }

    // ==================== STRESS TEST: RAPID STATE TRANSITIONS ====================
    /**
     * Verify model state transitions don't cause UI issues.
     */
    @Test
    fun testRapidModelStateTransitions() {
        // GIVEN: Rapid model state changes
        val states = listOf(
            ModelState.NotLoaded,
            ModelState.Downloading(0.25f, "whisper-tiny"),
            ModelState.Downloading(0.50f, "whisper-tiny"),
            ModelState.Downloading(0.75f, "whisper-tiny"),
            ModelState.Loading("whisper-tiny"),
            ModelState.Ready
        )
        
        states.forEach { state ->
            TestAppModule.testSpeechAnalyzer.setModelState(state)
            composeTestRule.waitForIdle()
            Thread.sleep(50)
        }
        
        // THEN: Should end in Ready state with Start Recording visible
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Start Recording").assertIsDisplayed()
    }

    // ==================== STRESS TEST: RAPID CANCEL/START ====================
    /**
     * Verify rapid cancel and start cycles work correctly.
     */
    @Test
    fun testRapidCancelStartCycles() {
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testAudioRecorder.setHasPermission(true)
        composeTestRule.waitForIdle()
        
        repeat(3) {
            // Start recording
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
            
            // Cancel immediately
            composeTestRule.onNodeWithContentDescription("Cancel").performClick()
        }
        
        // THEN: Should be back on home screen
        composeTestRule.waitUntil(timeoutMillis = 2_000) {
            composeTestRule
                .onAllNodesWithText("Start Recording")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Speech Tutor").assertIsDisplayed()
    }

    // ==================== PERFORMANCE TEST: FEEDBACK SCREEN RENDER ====================
    /**
     * Verify feedback screen renders within acceptable time.
     */
    @Test
    fun testFeedbackScreenRenderPerformance() {
        TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
        TestAppModule.testSpeechAnalyzer.setSimulatedDelay(50)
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
        Thread.sleep(200)
        
        val stopTime = System.currentTimeMillis()
        composeTestRule.onNodeWithText("Stop").performClick()
        
        // Wait for feedback screen
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Speech Analysis")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        val renderTime = System.currentTimeMillis() - stopTime
        
        // Feedback screen should appear within 10 seconds (including analysis)
        assert(renderTime < 10_000) { "Feedback screen took too long: ${renderTime}ms" }
        
        // All cards should be rendered
        composeTestRule.onNodeWithText("Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pace").assertIsDisplayed()
    }

    // ==================== STRESS TEST: HIGH SCORE VARIATIONS ====================
    /**
     * Verify different score scenarios render correctly.
     */
    @Test
    fun testAllScoreVariationsRender() {
        val feedbackVariations = listOf(
            FakeSpeechAnalyzer.createHighScoreFeedback(),
            FakeSpeechAnalyzer.createMediumScoreFeedback(),
            FakeSpeechAnalyzer.createLowScoreFeedback()
        )
        
        feedbackVariations.forEachIndexed { index, feedback ->
            TestAppModule.testSpeechAnalyzer.setModelState(ModelState.Ready)
            TestAppModule.testSpeechAnalyzer.setSimulatedDelay(50)
            TestAppModule.testSpeechAnalyzer.setCustomFeedback(feedback)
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
            Thread.sleep(200)
            composeTestRule.onNodeWithText("Stop").performClick()
            
            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                composeTestRule
                    .onAllNodesWithText("Speech Analysis")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            
            // Verify score displays correctly
            composeTestRule.onNodeWithText("${feedback.overallScore}").assertIsDisplayed()
            
            // Return to home
            composeTestRule.onNodeWithText("New Speech").performClick()
            
            composeTestRule.waitUntil(timeoutMillis = 2_000) {
                composeTestRule
                    .onAllNodesWithText("Start Recording")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            
            // Reset for next variation
            TestAppModule.testAudioRecorder.resetTestState()
            TestAppModule.testSpeechAnalyzer.resetTestState()
            TestAppModule.resetProgressTracker()
        }
    }
}
