package com.speechtutor.app.data.repository

import com.speechtutor.app.data.db.SpeechHistoryItem
import com.speechtutor.app.domain.model.SpeechAttempt
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for speech data persistence.
 */
interface ISpeechRepository {

    /**
     * Save a speech attempt with optional audio data.
     * @param attempt The speech attempt to save
     * @param sessionId The session this attempt belongs to
     * @param audioData Optional raw audio data to save as file
     * @return The saved attempt's ID
     */
    suspend fun saveAttempt(
        attempt: SpeechAttempt,
        sessionId: String,
        audioData: ByteArray? = null
    ): String

    /**
     * Get a speech attempt by ID.
     */
    suspend fun getAttemptById(id: String): SpeechAttempt?

    /**
     * Get all attempts as a Flow.
     */
    fun getAllAttemptsFlow(): Flow<List<SpeechAttempt>>

    /**
     * Get all attempts for a session.
     */
    suspend fun getAttemptsBySession(sessionId: String): List<SpeechAttempt>

    /**
     * Get history items with session info as a Flow.
     */
    fun getHistoryFlow(): Flow<List<SpeechHistoryItem>>

    /**
     * Get total count of saved attempts.
     */
    suspend fun getAttemptCount(): Int

    /**
     * Get total count as Flow.
     */
    fun getAttemptCountFlow(): Flow<Int>

    /**
     * Delete a single attempt by ID.
     * Also deletes associated audio file if exists.
     */
    suspend fun deleteAttempt(id: String)

    /**
     * Delete multiple attempts by IDs.
     * Also deletes associated audio files.
     */
    suspend fun deleteAttempts(ids: List<String>)

    /**
     * Delete all attempts for a session.
     * Also deletes associated audio files and the session itself.
     */
    suspend fun deleteSession(sessionId: String)

    /**
     * Delete all data (attempts, sessions, and audio files).
     */
    suspend fun deleteAllData()

    /**
     * Delete attempts older than a given timestamp.
     * @param timestamp Unix timestamp in milliseconds
     * @return Number of deleted attempts
     */
    suspend fun deleteOlderThan(timestamp: Long): Int

    /**
     * Get audio data for an attempt.
     * @return ByteArray of audio data, or null if not found
     */
    suspend fun getAudioData(attemptId: String): ByteArray?

    /**
     * Check if audio exists for an attempt.
     */
    suspend fun hasAudio(attemptId: String): Boolean

    /**
     * Get storage statistics.
     */
    suspend fun getStorageStats(): StorageStats

    /**
     * Create or get a session.
     */
    suspend fun getOrCreateSession(sessionId: String, topic: String? = null): String

    /**
     * Update session topic.
     */
    suspend fun updateSessionTopic(sessionId: String, topic: String?)
}

/**
 * Storage statistics for the app.
 */
data class StorageStats(
    val totalAttempts: Int,
    val totalSessions: Int,
    val audioFilesCount: Int,
    val totalAudioSizeBytes: Long
)
