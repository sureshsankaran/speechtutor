package com.speechtutor.app.data.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface for audio recording functionality.
 * Allows for easy testing with fake implementations.
 */
interface IAudioRecorder {
    /**
     * Observable state of the recording process.
     */
    val recordingState: StateFlow<AudioRecordingState>

    /**
     * Check if the app has microphone permission.
     */
    fun hasPermission(): Boolean

    /**
     * Start recording audio.
     * Emits AudioRecordingState updates as recording progresses.
     */
    suspend fun startRecording(): Flow<AudioRecordingState>

    /**
     * Stop the current recording.
     * Will trigger a Completed state with the recorded audio data.
     */
    fun stopRecording()

    /**
     * Reset the recorder to Idle state.
     */
    fun reset()
}
