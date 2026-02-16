package com.speechtutor.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.speechtutor.app.data.ai.ISpeechAnalyzer
import com.speechtutor.app.data.audio.IAudioRecorder
import com.speechtutor.app.data.audio.AudioRecordingState
import com.speechtutor.app.data.db.SpeechHistoryItem
import com.speechtutor.app.data.repository.ISpeechRepository
import com.speechtutor.app.data.repository.StorageStats
import com.speechtutor.app.domain.model.*
import com.speechtutor.app.domain.repository.ProgressTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "SpeechTutorViewModel"

/**
 * Main ViewModel for Speech Tutor app.
 * Orchestrates recording, analysis, progress tracking, and data persistence.
 */
@HiltViewModel
class SpeechTutorViewModel @Inject constructor(
    private val audioRecorder: IAudioRecorder,
    private val speechAnalyzer: ISpeechAnalyzer,
    private val progressTracker: ProgressTracker,
    private val repository: ISpeechRepository
) : ViewModel() {

    // UI State
    private val _uiState = MutableStateFlow(SpeechTutorUiState())
    val uiState: StateFlow<SpeechTutorUiState> = _uiState.asStateFlow()

    // Model state from analyzer
    val modelState: StateFlow<ModelState> = speechAnalyzer.modelState

    // Recording state
    val recordingState: StateFlow<AudioRecordingState> = audioRecorder.recordingState

    // Analysis state
    val analysisState: StateFlow<AnalysisState> = speechAnalyzer.analysisState

    // History state
    private val _historyState = MutableStateFlow(HistoryState())
    val historyState: StateFlow<HistoryState> = _historyState.asStateFlow()

    // Storage stats
    private val _storageStats = MutableStateFlow<StorageStats?>(null)
    val storageStats: StateFlow<StorageStats?> = _storageStats.asStateFlow()

    private var recordingJob: Job? = null
    private var lastAudioData: ByteArray? = null

    init {
        Log.d(TAG, "ViewModel init started")
        Log.d(TAG, "Initial modelState: ${modelState.value}")
        
        // Initialize SDK on startup
        viewModelScope.launch {
            try {
                Log.d(TAG, "Initializing speechAnalyzer...")
                speechAnalyzer.initialize()
                Log.d(TAG, "SpeechAnalyzer initialized, loading models...")
                speechAnalyzer.loadModels()
                Log.d(TAG, "Models loaded, modelState: ${modelState.value}")
            } catch (e: Exception) {
                Log.e(TAG, "Error during initialization: ${e.message}", e)
            }
        }

        // Observe model state
        viewModelScope.launch {
            modelState.collect { state ->
                Log.d(TAG, "ModelState changed: $state")
                _uiState.update { it.copy(isModelReady = state is ModelState.Ready) }
            }
        }

        // Observe history count for badge on home screen
        viewModelScope.launch {
            repository.getAttemptCountFlow().collect { count ->
                _uiState.update { it.copy(totalHistoryCount = count) }
            }
        }

        // Observe history items
        viewModelScope.launch {
            repository.getHistoryFlow().collect { items ->
                _historyState.update { it.copy(items = items, isLoading = false) }
            }
        }
        
        Log.d(TAG, "ViewModel init completed")
    }

    fun startRecording() {
        if (!audioRecorder.hasPermission()) {
            _uiState.update { it.copy(needsPermission = true) }
            return
        }

        recordingJob = viewModelScope.launch {
            _uiState.update { it.copy(screen = Screen.Recording) }
            
            audioRecorder.startRecording().collect { state ->
                when (state) {
                    is AudioRecordingState.Recording -> {
                        _uiState.update { 
                            it.copy(
                                recordingElapsedMs = state.elapsedMs,
                                recordingAmplitude = state.amplitude
                            )
                        }
                    }
                    is AudioRecordingState.Completed -> {
                        lastAudioData = state.audioData
                        analyzeRecording(state.audioData, state.durationMs)
                    }
                    is AudioRecordingState.Error -> {
                        _uiState.update { 
                            it.copy(
                                screen = Screen.Home,
                                errorMessage = state.message
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    fun stopRecording() {
        audioRecorder.stopRecording()
    }

    fun cancelRecording() {
        recordingJob?.cancel()
        audioRecorder.stopRecording()
        audioRecorder.reset()
        lastAudioData = null
        _uiState.update { 
            it.copy(
                screen = Screen.Home,
                recordingElapsedMs = 0,
                recordingAmplitude = 0f
            )
        }
    }

    private fun analyzeRecording(audioData: ByteArray, durationMs: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(screen = Screen.Analyzing) }

            val durationSeconds = (durationMs / 1000).toInt()
            val previousIssues = progressTracker.getPreviousIssues().takeIf { it.isNotEmpty() }
            val attemptNumber = progressTracker.getCurrentSession().attemptCount + 1

            val result = speechAnalyzer.analyzeSpeech(
                audioData = audioData,
                durationSeconds = durationSeconds,
                previousIssues = previousIssues,
                attemptNumber = attemptNumber
            )

            result.fold(
                onSuccess = { attempt ->
                    progressTracker.addAttempt(attempt)
                    
                    // Save to persistent storage with audio
                    val sessionId = progressTracker.getCurrentSession().sessionId
                    try {
                        repository.saveAttempt(
                            attempt = attempt,
                            sessionId = sessionId,
                            audioData = audioData
                        )
                        Log.d(TAG, "Saved attempt to repository: ${attempt.id}")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to save attempt: ${e.message}", e)
                    }
                    
                    _uiState.update { 
                        it.copy(
                            screen = Screen.Feedback,
                            currentAttempt = attempt,
                            sessionState = progressTracker.getCurrentSession()
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { 
                        it.copy(
                            screen = Screen.Home,
                            errorMessage = error.message ?: "Analysis failed"
                        )
                    }
                }
            )

            audioRecorder.reset()
            speechAnalyzer.reset()
            lastAudioData = null
        }
    }

    fun retryRecording() {
        _uiState.update { 
            it.copy(
                screen = Screen.Home,
                recordingElapsedMs = 0,
                recordingAmplitude = 0f
            )
        }
    }

    fun startNewSpeech() {
        progressTracker.startNewSession()
        _uiState.update { 
            it.copy(
                screen = Screen.Home,
                currentAttempt = null,
                sessionState = progressTracker.getCurrentSession(),
                recordingElapsedMs = 0,
                recordingAmplitude = 0f
            )
        }
    }

    fun navigateToHome() {
        _uiState.update { it.copy(screen = Screen.Home) }
        exitSelectionMode()
    }

    fun navigateToHistory() {
        viewModelScope.launch {
            _historyState.update { it.copy(isLoading = true) }
            _storageStats.value = repository.getStorageStats()
        }
        _uiState.update { it.copy(screen = Screen.History) }
    }

    fun onPermissionGranted() {
        _uiState.update { it.copy(needsPermission = false) }
        startRecording()
    }

    fun onPermissionDenied() {
        _uiState.update { 
            it.copy(
                needsPermission = false,
                errorMessage = "Microphone permission is required to record speeches"
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    // History screen functions
    
    fun onHistoryItemClick(item: SpeechHistoryItem) {
        // Open the detail drawer with this item
        viewModelScope.launch {
            _historyState.update { it.copy(selectedItem = item, isLoadingAudio = false, selectedAudioData = null) }
            // Load the full attempt data
            val attempt = repository.getAttemptById(item.id)
            _historyState.update { it.copy(selectedAttempt = attempt) }
        }
    }
    
    fun closeHistoryDrawer() {
        _historyState.update { 
            it.copy(
                selectedItem = null, 
                selectedAttempt = null, 
                selectedAudioData = null,
                isLoadingAudio = false
            ) 
        }
    }
    
    fun loadAudioForSelectedItem() {
        val selectedId = _historyState.value.selectedItem?.id ?: return
        viewModelScope.launch {
            _historyState.update { it.copy(isLoadingAudio = true) }
            val audioData = repository.getAudioData(selectedId)
            _historyState.update { it.copy(selectedAudioData = audioData, isLoadingAudio = false) }
        }
    }

    fun onHistoryItemLongPress(item: SpeechHistoryItem) {
        _historyState.update { 
            it.copy(
                isSelectionMode = true,
                selectedIds = setOf(item.id)
            )
        }
    }

    fun toggleSelection(id: String) {
        _historyState.update { state ->
            val newSelected = if (state.selectedIds.contains(id)) {
                state.selectedIds - id
            } else {
                state.selectedIds + id
            }
            state.copy(
                selectedIds = newSelected,
                isSelectionMode = newSelected.isNotEmpty()
            )
        }
    }

    fun selectAll() {
        _historyState.update { state ->
            state.copy(selectedIds = state.items.map { it.id }.toSet())
        }
    }

    fun exitSelectionMode() {
        _historyState.update { 
            it.copy(
                isSelectionMode = false,
                selectedIds = emptySet()
            )
        }
    }

    fun deleteSelectedItems() {
        viewModelScope.launch {
            val idsToDelete = _historyState.value.selectedIds.toList()
            if (idsToDelete.isNotEmpty()) {
                try {
                    repository.deleteAttempts(idsToDelete)
                    Log.d(TAG, "Deleted ${idsToDelete.size} items")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to delete items: ${e.message}", e)
                    _uiState.update { it.copy(errorMessage = "Failed to delete items") }
                }
            }
            exitSelectionMode()
            // Refresh storage stats
            _storageStats.value = repository.getStorageStats()
        }
    }

    fun deleteAllHistory() {
        viewModelScope.launch {
            try {
                repository.deleteAllData()
                Log.d(TAG, "Deleted all history")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete all data: ${e.message}", e)
                _uiState.update { it.copy(errorMessage = "Failed to delete all data") }
            }
            exitSelectionMode()
            // Refresh storage stats
            _storageStats.value = repository.getStorageStats()
        }
    }

    fun deleteOldRecordings(daysOld: Int) {
        viewModelScope.launch {
            val cutoffTimestamp = System.currentTimeMillis() - (daysOld.toLong() * 24 * 60 * 60 * 1000)
            try {
                val count = repository.deleteOlderThan(cutoffTimestamp)
                Log.d(TAG, "Deleted $count recordings older than $daysOld days")
                _uiState.update { 
                    it.copy(errorMessage = "Deleted $count old recording(s)")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete old recordings: ${e.message}", e)
                _uiState.update { it.copy(errorMessage = "Failed to delete old recordings") }
            }
            // Refresh storage stats
            _storageStats.value = repository.getStorageStats()
        }
    }

    fun getAudioForAttempt(attemptId: String, onResult: (ByteArray?) -> Unit) {
        viewModelScope.launch {
            val audioData = repository.getAudioData(attemptId)
            onResult(audioData)
        }
    }
}

/**
 * UI State for the Speech Tutor app.
 */
data class SpeechTutorUiState(
    val screen: Screen = Screen.Home,
    val isModelReady: Boolean = false,
    val needsPermission: Boolean = false,
    val recordingElapsedMs: Long = 0,
    val recordingAmplitude: Float = 0f,
    val currentAttempt: SpeechAttempt? = null,
    val sessionState: SessionState = SessionState(),
    val errorMessage: String? = null,
    val totalHistoryCount: Int = 0,
    val viewingFromHistory: Boolean = false
)

/**
 * History screen state.
 */
data class HistoryState(
    val items: List<SpeechHistoryItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    // For detail drawer
    val selectedItem: SpeechHistoryItem? = null,
    val selectedAttempt: SpeechAttempt? = null,
    val selectedAudioData: ByteArray? = null,
    val isLoadingAudio: Boolean = false
)

/**
 * Screens in the app.
 */
enum class Screen {
    Home,
    Recording,
    Analyzing,
    Feedback,
    History
}
