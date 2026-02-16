package com.speechtutor.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Room database for Speech Tutor app.
 * Stores speech attempts and sessions for persistence.
 */
@Database(
    entities = [SpeechAttemptEntity::class, SessionEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(SpeechConverters::class)
abstract class SpeechTutorDatabase : RoomDatabase() {

    abstract fun speechAttemptDao(): SpeechAttemptDao
    abstract fun sessionDao(): SessionDao

    companion object {
        const val DATABASE_NAME = "speechtutor.db"

        @Volatile
        private var INSTANCE: SpeechTutorDatabase? = null

        fun getInstance(context: Context): SpeechTutorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): SpeechTutorDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SpeechTutorDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
