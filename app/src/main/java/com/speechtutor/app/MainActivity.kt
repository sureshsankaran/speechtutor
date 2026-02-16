package com.speechtutor.app

import android.Manifest
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speechtutor.app.data.audio.AudioRecordingState
import com.speechtutor.app.data.audio.RecordingConfig
import com.speechtutor.app.domain.model.AnalysisState
import com.speechtutor.app.ui.Screen
import com.speechtutor.app.ui.SpeechTutorViewModel
import com.speechtutor.app.ui.TestViewModel
import com.speechtutor.app.ui.screens.*
import com.speechtutor.app.ui.theme.SpeechTutorTheme
import dagger.hilt.android.AndroidEntryPoint

private const val TAG = "MainActivity"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate started")
        enableEdgeToEdge()
        setContent {
            Log.d(TAG, "setContent started")
            SpeechTutorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Log.d(TAG, "Rendering SimpleSpeechTutorApp")
                    SimpleSpeechTutorApp()
                }
            }
        }
        Log.d(TAG, "onCreate completed")
    }
}

@Composable
fun SimpleTestUI() {
    Log.d(TAG, "SimpleTestUI composing")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Speech Tutor",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Test UI - No ViewModel",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TestSpeechTutorApp(
    viewModel: TestViewModel = hiltViewModel()
) {
    Log.d(TAG, "TestSpeechTutorApp composing - BEFORE hiltViewModel()")
    val message by viewModel.message.collectAsStateWithLifecycle()
    Log.d(TAG, "TestSpeechTutorApp composing - AFTER hiltViewModel(), message: $message")
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Speech Tutor",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Hilt ViewModel Test Passed!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.tertiary
        )
    }
}

/**
 * SimpleSpeechTutorApp - Uses REAL SpeechTutorViewModel with permission handling
 * but simpler screen transitions (no AnimatedContent)
 */
@Composable
fun SimpleSpeechTutorApp(
    viewModel: SpeechTutorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val modelState by viewModel.modelState.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()

    // Handle system back button
    BackHandler(enabled = uiState.screen != Screen.Home) {
        when (uiState.screen) {
            Screen.Feedback -> {
                // Go back to where we came from
                viewModel.navigateToHome()
            }
            Screen.History -> {
                // If drawer is open, close it first; otherwise go home
                if (historyState.selectedItem != null) {
                    viewModel.closeHistoryDrawer()
                } else if (historyState.isSelectionMode) {
                    viewModel.exitSelectionMode()
                } else {
                    viewModel.navigateToHome()
                }
            }
            Screen.Recording -> {
                viewModel.cancelRecording()
            }
            Screen.Analyzing -> {
                // Don't allow back during analysis
            }
            Screen.Home -> {
                // Already at home, let system handle
            }
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.onPermissionGranted()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    // Handle permission request
    LaunchedEffect(uiState.needsPermission) {
        if (uiState.needsPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Error snackbar
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (uiState.screen) {
                Screen.Home -> {
                    HomeScreen(
                        modelState = modelState,
                        attemptCount = uiState.totalHistoryCount,
                        onStartRecording = { viewModel.startRecording() },
                        onViewHistory = { viewModel.navigateToHistory() }
                    )
                }
                Screen.Recording -> {
                    RecordingScreen(
                        elapsedMs = uiState.recordingElapsedMs,
                        maxDurationMs = RecordingConfig().maxDurationMs,
                        amplitude = uiState.recordingAmplitude,
                        onStopClick = { viewModel.stopRecording() },
                        onCancelClick = { viewModel.cancelRecording() }
                    )
                }
                Screen.Analyzing -> {
                    AnalyzingScreen(analysisState = analysisState)
                }
                Screen.Feedback -> {
                    uiState.currentAttempt?.let { attempt ->
                        FeedbackScreen(
                            attempt = attempt,
                            hasImproved = uiState.sessionState.hasImproved,
                            onRetry = { viewModel.retryRecording() },
                            onNewSpeech = { viewModel.startNewSpeech() },
                            onBack = { viewModel.navigateToHome() }
                        )
                    }
                }
                Screen.History -> {
                    HistoryScreen(
                        historyItems = historyState.items,
                        storageStats = storageStats,
                        isSelectionMode = historyState.isSelectionMode,
                        selectedIds = historyState.selectedIds,
                        selectedItem = historyState.selectedItem,
                        selectedAttempt = historyState.selectedAttempt,
                        selectedAudioData = historyState.selectedAudioData,
                        isLoadingAudio = historyState.isLoadingAudio,
                        onItemClick = { viewModel.onHistoryItemClick(it) },
                        onItemLongPress = { viewModel.onHistoryItemLongPress(it) },
                        onSelectionToggle = { viewModel.toggleSelection(it) },
                        onDeleteSelected = { viewModel.deleteSelectedItems() },
                        onDeleteAll = { viewModel.deleteAllHistory() },
                        onCancelSelection = { viewModel.exitSelectionMode() },
                        onCloseDrawer = { viewModel.closeHistoryDrawer() },
                        onLoadAudio = { viewModel.loadAudioForSelectedItem() },
                        onBack = { viewModel.navigateToHome() }
                    )
                }
            }
        }
    }
}

@Composable
fun SpeechTutorApp(
    viewModel: SpeechTutorViewModel = hiltViewModel()
) {
    Log.d(TAG, "SpeechTutorApp composing - ViewModel obtained")
    
    Log.d(TAG, "SpeechTutorApp - BEFORE collecting uiState")
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Log.d(TAG, "SpeechTutorApp - AFTER collecting uiState")
    
    Log.d(TAG, "SpeechTutorApp - BEFORE collecting modelState")
    val modelState by viewModel.modelState.collectAsStateWithLifecycle()
    Log.d(TAG, "SpeechTutorApp - AFTER collecting modelState")
    
    Log.d(TAG, "SpeechTutorApp - BEFORE collecting analysisState")
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    Log.d(TAG, "SpeechTutorApp - AFTER collecting analysisState")

    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()

    Log.d(TAG, "SpeechTutorApp: uiState.screen=${uiState.screen}, modelState=$modelState")

    // Handle system back button
    BackHandler(enabled = uiState.screen != Screen.Home) {
        when (uiState.screen) {
            Screen.Feedback -> {
                viewModel.navigateToHome()
            }
            Screen.History -> {
                if (historyState.selectedItem != null) {
                    viewModel.closeHistoryDrawer()
                } else if (historyState.isSelectionMode) {
                    viewModel.exitSelectionMode()
                } else {
                    viewModel.navigateToHome()
                }
            }
            Screen.Recording -> {
                viewModel.cancelRecording()
            }
            Screen.Analyzing -> {
                // Don't allow back during analysis
            }
            Screen.Home -> {
                // Already at home
            }
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.onPermissionGranted()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    // Handle permission request
    LaunchedEffect(uiState.needsPermission) {
        if (uiState.needsPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Error snackbar
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            AnimatedContent(
                targetState = uiState.screen,
                transitionSpec = {
                    fadeIn() + slideInHorizontally() togetherWith 
                    fadeOut() + slideOutHorizontally()
                },
                label = "screen"
            ) { screen ->
                when (screen) {
                    Screen.Home -> {
                        HomeScreen(
                            modelState = modelState,
                            attemptCount = uiState.totalHistoryCount,
                            onStartRecording = { viewModel.startRecording() },
                            onViewHistory = { viewModel.navigateToHistory() }
                        )
                    }
                    Screen.Recording -> {
                        RecordingScreen(
                            elapsedMs = uiState.recordingElapsedMs,
                            maxDurationMs = RecordingConfig().maxDurationMs,
                            amplitude = uiState.recordingAmplitude,
                            onStopClick = { viewModel.stopRecording() },
                            onCancelClick = { viewModel.cancelRecording() }
                        )
                    }
                    Screen.Analyzing -> {
                        AnalyzingScreen(analysisState = analysisState)
                    }
                    Screen.Feedback -> {
                        uiState.currentAttempt?.let { attempt ->
                            FeedbackScreen(
                                attempt = attempt,
                                hasImproved = uiState.sessionState.hasImproved,
                                onRetry = { viewModel.retryRecording() },
                                onNewSpeech = { viewModel.startNewSpeech() },
                                onBack = { viewModel.navigateToHome() }
                            )
                        }
                    }
                    Screen.History -> {
                        HistoryScreen(
                            historyItems = historyState.items,
                            storageStats = storageStats,
                            isSelectionMode = historyState.isSelectionMode,
                            selectedIds = historyState.selectedIds,
                            selectedItem = historyState.selectedItem,
                            selectedAttempt = historyState.selectedAttempt,
                            selectedAudioData = historyState.selectedAudioData,
                            isLoadingAudio = historyState.isLoadingAudio,
                            onItemClick = { viewModel.onHistoryItemClick(it) },
                            onItemLongPress = { viewModel.onHistoryItemLongPress(it) },
                            onSelectionToggle = { viewModel.toggleSelection(it) },
                            onDeleteSelected = { viewModel.deleteSelectedItems() },
                            onDeleteAll = { viewModel.deleteAllHistory() },
                            onCancelSelection = { viewModel.exitSelectionMode() },
                            onCloseDrawer = { viewModel.closeHistoryDrawer() },
                            onLoadAudio = { viewModel.loadAudioForSelectedItem() },
                            onBack = { viewModel.navigateToHome() }
                        )
                    }
                }
            }
        }
    }
}
