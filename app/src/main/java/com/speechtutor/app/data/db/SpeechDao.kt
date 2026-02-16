package com.speechtutor.app.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for speech attempts.
 */
@Dao
interface SpeechAttemptDao {
    
    /**
     * Insert a new speech attempt.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attempt: SpeechAttemptEntity)

    /**
     * Insert multiple speech attempts.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attempts: List<SpeechAttemptEntity>)

    /**
     * Get a speech attempt by ID.
     */
    @Query("SELECT * FROM speech_attempts WHERE id = :id")
    suspend fun getById(id: String): SpeechAttemptEntity?

    /**
     * Get all speech attempts, ordered by timestamp descending.
     */
    @Query("SELECT * FROM speech_attempts ORDER BY timestamp DESC")
    fun getAllFlow(): Flow<List<SpeechAttemptEntity>>

    /**
     * Get all speech attempts for a specific session.
     */
    @Query("SELECT * FROM speech_attempts WHERE sessionId = :sessionId ORDER BY attemptNumber ASC")
    suspend fun getBySessionId(sessionId: String): List<SpeechAttemptEntity>

    /**
     * Get all speech attempts for a specific session as Flow.
     */
    @Query("SELECT * FROM speech_attempts WHERE sessionId = :sessionId ORDER BY attemptNumber ASC")
    fun getBySessionIdFlow(sessionId: String): Flow<List<SpeechAttemptEntity>>

    /**
     * Get history items with session info.
     */
    @Query("""
        SELECT 
            a.id, a.sessionId, a.transcription, a.durationSeconds, 
            a.timestamp, a.attemptNumber, a.overallScore, a.audioFilePath,
            s.topic as sessionTopic
        FROM speech_attempts a
        LEFT JOIN sessions s ON a.sessionId = s.id
        ORDER BY a.timestamp DESC
    """)
    fun getHistoryItemsFlow(): Flow<List<SpeechHistoryItem>>

    /**
     * Get the count of all attempts.
     */
    @Query("SELECT COUNT(*) FROM speech_attempts")
    suspend fun getCount(): Int

    /**
     * Get the count of all attempts as Flow.
     */
    @Query("SELECT COUNT(*) FROM speech_attempts")
    fun getCountFlow(): Flow<Int>

    /**
     * Delete a speech attempt by ID.
     */
    @Query("DELETE FROM speech_attempts WHERE id = :id")
    suspend fun deleteById(id: String)

    /**
     * Delete all speech attempts for a session.
     */
    @Query("DELETE FROM speech_attempts WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: String)

    /**
     * Delete multiple speech attempts by IDs.
     */
    @Query("DELETE FROM speech_attempts WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    /**
     * Delete all speech attempts.
     */
    @Query("DELETE FROM speech_attempts")
    suspend fun deleteAll()

    /**
     * Get attempts older than a given timestamp.
     */
    @Query("SELECT * FROM speech_attempts WHERE timestamp < :timestamp")
    suspend fun getOlderThan(timestamp: Long): List<SpeechAttemptEntity>

    /**
     * Delete attempts older than a given timestamp.
     */
    @Query("DELETE FROM speech_attempts WHERE timestamp < :timestamp")
    suspend fun deleteOlderThan(timestamp: Long): Int

    /**
     * Get total storage used by audio files (count of attempts with audio).
     */
    @Query("SELECT COUNT(*) FROM speech_attempts WHERE audioFilePath IS NOT NULL")
    suspend fun getAudioFileCount(): Int
}

/**
 * Data Access Object for sessions.
 */
@Dao
interface SessionDao {

    /**
     * Insert a new session.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SessionEntity)

    /**
     * Get a session by ID.
     */
    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: String): SessionEntity?

    /**
     * Get all sessions, ordered by last updated descending.
     */
    @Query("SELECT * FROM sessions ORDER BY lastUpdatedAt DESC")
    fun getAllFlow(): Flow<List<SessionEntity>>

    /**
     * Get all sessions.
     */
    @Query("SELECT * FROM sessions ORDER BY lastUpdatedAt DESC")
    suspend fun getAll(): List<SessionEntity>

    /**
     * Update a session's last updated timestamp.
     */
    @Query("UPDATE sessions SET lastUpdatedAt = :timestamp WHERE id = :id")
    suspend fun updateTimestamp(id: String, timestamp: Long)

    /**
     * Update a session's topic.
     */
    @Query("UPDATE sessions SET topic = :topic, lastUpdatedAt = :timestamp WHERE id = :id")
    suspend fun updateTopic(id: String, topic: String?, timestamp: Long = System.currentTimeMillis())

    /**
     * Delete a session by ID.
     */
    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    /**
     * Delete all sessions.
     */
    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    /**
     * Get count of sessions.
     */
    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun getCount(): Int
}
