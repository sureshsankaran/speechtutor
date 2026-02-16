package com.speechtutor.app.data.repository

import android.content.Context
import android.util.Log
import com.speechtutor.app.data.db.*
import com.speechtutor.app.domain.model.SpeechAttempt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SpeechRepository"
private const val AUDIO_DIR = "recordings"

/**
 * Implementation of ISpeechRepository using Room database and file storage.
 */
@Singleton
class SpeechRepository @Inject constructor(
    private val context: Context,
    private val speechAttemptDao: SpeechAttemptDao,
    private val sessionDao: SessionDao
) : ISpeechRepository {

    private val audioDir: File by lazy {
        File(context.filesDir, AUDIO_DIR).also { it.mkdirs() }
    }

    override suspend fun saveAttempt(
        attempt: SpeechAttempt,
        sessionId: String,
        audioData: ByteArray?
    ): String = withContext(Dispatchers.IO) {
        // Ensure session exists
        getOrCreateSession(sessionId)

        // Save audio file if provided
        val audioFilePath = audioData?.let { data ->
            saveAudioFile(attempt.id, data)
        }

        // Save attempt to database
        val entity = attempt.toEntity(sessionId, audioFilePath)
        speechAttemptDao.insert(entity)

        // Update session timestamp
        sessionDao.updateTimestamp(sessionId, System.currentTimeMillis())

        Log.d(TAG, "Saved attempt ${attempt.id} with audio: ${audioFilePath != null}")
        attempt.id
    }

    override suspend fun getAttemptById(id: String): SpeechAttempt? = withContext(Dispatchers.IO) {
        speechAttemptDao.getById(id)?.toDomainModel()
    }

    override fun getAllAttemptsFlow(): Flow<List<SpeechAttempt>> {
        return speechAttemptDao.getAllFlow().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getAttemptsBySession(sessionId: String): List<SpeechAttempt> = 
        withContext(Dispatchers.IO) {
            speechAttemptDao.getBySessionId(sessionId).map { it.toDomainModel() }
        }

    override fun getHistoryFlow(): Flow<List<SpeechHistoryItem>> {
        return speechAttemptDao.getHistoryItemsFlow()
    }

    override suspend fun getAttemptCount(): Int = withContext(Dispatchers.IO) {
        speechAttemptDao.getCount()
    }

    override fun getAttemptCountFlow(): Flow<Int> {
        return speechAttemptDao.getCountFlow()
    }

    override suspend fun deleteAttempt(id: String) {
        withContext(Dispatchers.IO) {
            // Get attempt to find audio file
            val attempt = speechAttemptDao.getById(id)
            attempt?.audioFilePath?.let { deleteAudioFile(it) }
            
            // Delete from database
            speechAttemptDao.deleteById(id)
            Log.d(TAG, "Deleted attempt $id")
        }
    }

    override suspend fun deleteAttempts(ids: List<String>) {
        withContext(Dispatchers.IO) {
            // Get attempts to find audio files
            ids.forEach { id ->
                val attempt = speechAttemptDao.getById(id)
                attempt?.audioFilePath?.let { deleteAudioFile(it) }
            }
            
            // Delete from database
            speechAttemptDao.deleteByIds(ids)
            Log.d(TAG, "Deleted ${ids.size} attempts")
        }
    }

    override suspend fun deleteSession(sessionId: String) {
        withContext(Dispatchers.IO) {
            // Get all attempts for session to delete audio files
            val attempts = speechAttemptDao.getBySessionId(sessionId)
            attempts.forEach { attempt ->
                attempt.audioFilePath?.let { deleteAudioFile(it) }
            }

            // Delete attempts and session
            speechAttemptDao.deleteBySessionId(sessionId)
            sessionDao.deleteById(sessionId)
            Log.d(TAG, "Deleted session $sessionId with ${attempts.size} attempts")
        }
    }

    override suspend fun deleteAllData() {
        withContext(Dispatchers.IO) {
            // Delete all audio files
            audioDir.listFiles()?.forEach { it.delete() }

            // Delete from database
            speechAttemptDao.deleteAll()
            sessionDao.deleteAll()
            Log.d(TAG, "Deleted all data")
        }
    }

    override suspend fun deleteOlderThan(timestamp: Long): Int = withContext(Dispatchers.IO) {
        // Get old attempts to delete audio files
        val oldAttempts = speechAttemptDao.getOlderThan(timestamp)
        oldAttempts.forEach { attempt ->
            attempt.audioFilePath?.let { deleteAudioFile(it) }
        }

        // Delete from database
        val count = speechAttemptDao.deleteOlderThan(timestamp)
        Log.d(TAG, "Deleted $count attempts older than $timestamp")
        count
    }

    override suspend fun getAudioData(attemptId: String): ByteArray? = withContext(Dispatchers.IO) {
        val attempt = speechAttemptDao.getById(attemptId)
        attempt?.audioFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                file.readBytes()
            } else {
                null
            }
        }
    }

    override suspend fun hasAudio(attemptId: String): Boolean = withContext(Dispatchers.IO) {
        val attempt = speechAttemptDao.getById(attemptId)
        attempt?.audioFilePath?.let { path ->
            File(path).exists()
        } ?: false
    }

    override suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val totalAttempts = speechAttemptDao.getCount()
        val totalSessions = sessionDao.getCount()
        val audioFiles = audioDir.listFiles() ?: emptyArray()
        val audioFilesCount = audioFiles.size
        val totalAudioSizeBytes = audioFiles.sumOf { it.length() }

        StorageStats(
            totalAttempts = totalAttempts,
            totalSessions = totalSessions,
            audioFilesCount = audioFilesCount,
            totalAudioSizeBytes = totalAudioSizeBytes
        )
    }

    override suspend fun getOrCreateSession(sessionId: String, topic: String?): String = 
        withContext(Dispatchers.IO) {
            val existing = sessionDao.getById(sessionId)
            if (existing == null) {
                val now = System.currentTimeMillis()
                sessionDao.insert(
                    SessionEntity(
                        id = sessionId,
                        topic = topic,
                        createdAt = now,
                        lastUpdatedAt = now
                    )
                )
                Log.d(TAG, "Created new session $sessionId")
            }
            sessionId
        }

    override suspend fun updateSessionTopic(sessionId: String, topic: String?) {
        withContext(Dispatchers.IO) {
            sessionDao.updateTopic(sessionId, topic)
        }
    }

    // Private helper functions

    private fun saveAudioFile(attemptId: String, audioData: ByteArray): String {
        val file = File(audioDir, "$attemptId.pcm")
        file.writeBytes(audioData)
        Log.d(TAG, "Saved audio file: ${file.absolutePath} (${audioData.size} bytes)")
        return file.absolutePath
    }

    private fun deleteAudioFile(filePath: String) {
        val file = File(filePath)
        if (file.exists()) {
            file.delete()
            Log.d(TAG, "Deleted audio file: $filePath")
        }
    }
}
