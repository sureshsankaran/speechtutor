package com.speechtutor.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.speechtutor.app.domain.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Room entity for persisting speech attempts.
 */
@Entity(tableName = "speech_attempts")
@TypeConverters(SpeechConverters::class)
data class SpeechAttemptEntity(
    @PrimaryKey
    val id: String,
    val sessionId: String,
    val transcription: String,
    val durationSeconds: Int,
    val timestamp: Long,
    val attemptNumber: Int,
    val overallScore: Int,
    val feedbackJson: String, // Serialized SpeechFeedback
    val audioFilePath: String? = null // Path to saved audio file
)

/**
 * Room entity for persisting sessions.
 */
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey
    val id: String,
    val topic: String? = null,
    val createdAt: Long,
    val lastUpdatedAt: Long
)

/**
 * Type converters for Room database.
 */
class SpeechConverters {
    private val json = Json { 
        ignoreUnknownKeys = true 
        encodeDefaults = true
    }

    @TypeConverter
    fun feedbackToJson(feedback: SpeechFeedback): String {
        return json.encodeToString(feedback)
    }

    @TypeConverter
    fun jsonToFeedback(jsonString: String): SpeechFeedback {
        return json.decodeFromString(jsonString)
    }

    @TypeConverter
    fun stringListToJson(list: List<String>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun jsonToStringList(jsonString: String): List<String> {
        return json.decodeFromString(jsonString)
    }
}

/**
 * Extension to convert entity to domain model.
 */
fun SpeechAttemptEntity.toDomainModel(): SpeechAttempt {
    val json = Json { ignoreUnknownKeys = true }
    return SpeechAttempt(
        id = id,
        transcription = transcription,
        durationSeconds = durationSeconds,
        feedback = json.decodeFromString(feedbackJson),
        timestamp = timestamp,
        attemptNumber = attemptNumber
    )
}

/**
 * Extension to convert domain model to entity.
 */
fun SpeechAttempt.toEntity(sessionId: String, audioFilePath: String? = null): SpeechAttemptEntity {
    val json = Json { encodeDefaults = true }
    return SpeechAttemptEntity(
        id = id,
        sessionId = sessionId,
        transcription = transcription,
        durationSeconds = durationSeconds,
        timestamp = timestamp,
        attemptNumber = attemptNumber,
        overallScore = feedback.overallScore,
        feedbackJson = json.encodeToString(feedback),
        audioFilePath = audioFilePath
    )
}

/**
 * Data class for history list items with summary info.
 */
data class SpeechHistoryItem(
    val id: String,
    val sessionId: String,
    val transcription: String,
    val durationSeconds: Int,
    val timestamp: Long,
    val attemptNumber: Int,
    val overallScore: Int,
    val audioFilePath: String?,
    val sessionTopic: String?
)
