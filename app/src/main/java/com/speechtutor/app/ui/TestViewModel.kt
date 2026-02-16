package com.speechtutor.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speechtutor.app.data.ai.ISpeechAnalyzer
import com.speechtutor.app.data.audio.AudioRecordingState
import com.speechtutor.app.data.audio.IAudioRecorder
import com.speechtutor.app.domain.model.AnalysisState
import com.speechtutor.app.domain.model.ModelState
import com.speechtutor.app.domain.repository.ProgressTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "TestViewModel"

/**
 * Test ViewModel - now with ALL properties like SpeechTutorViewModel
 * Testing: uiState, recordingJob, and all 3 StateFlows
 */
@HiltViewModel
class TestViewModel @Inject constructor(
    private val audioRecorder: IAudioRecorder,
    private val speechAnalyzer: ISpeechAnalyzer,
    private val progressTracker: ProgressTracker
) : ViewModel() {
    
    private val _message = MutableStateFlow("TestViewModel Created!")
    val message: StateFlow<String> = _message.asStateFlow()
    
    // UI State - SAME AS SpeechTutorViewModel
    private val _uiState = MutableStateFlow(SpeechTutorUiState())
    val uiState: StateFlow<SpeechTutorUiState> = _uiState.asStateFlow()
    
    // Model state from analyzer - SAME AS SpeechTutorViewModel
    val modelState: StateFlow<ModelState> = speechAnalyzer.modelState
    
    // Recording state - SAME AS SpeechTutorViewModel
    val recordingState: StateFlow<AudioRecordingState> = audioRecorder.recordingState
    
    // Analysis state - SAME AS SpeechTutorViewModel
    val analysisState: StateFlow<AnalysisState> = speechAnalyzer.analysisState
    
    // Recording job - SAME AS SpeechTutorViewModel
    private var recordingJob: Job? = null

    init {
        Log.d(TAG, "TestViewModel init started")
        Log.d(TAG, "Initial modelState: ${modelState.value}")
        
        // Initialize SDK on startup - SAME AS SpeechTutorViewModel
        viewModelScope.launch {
            try {
                Log.d(TAG, "Initializing speechAnalyzer...")
                speechAnalyzer.initialize()
                Log.d(TAG, "SpeechAnalyzer initialized, loading models...")
                speechAnalyzer.loadModels()
                Log.d(TAG, "Models loaded, modelState: ${modelState.value}")
                _message.value = "Models loaded successfully!"
            } catch (e: Exception) {
                Log.e(TAG, "Error during initialization: ${e.message}", e)
                _message.value = "Error: ${e.message}"
            }
        }

        // Observe model state - SAME AS SpeechTutorViewModel
        viewModelScope.launch {
            modelState.collect { state ->
                Log.d(TAG, "ModelState changed: $state")
                _uiState.update { it.copy(isModelReady = state is ModelState.Ready) }
            }
        }
        
        Log.d(TAG, "TestViewModel init completed")
    }
}
