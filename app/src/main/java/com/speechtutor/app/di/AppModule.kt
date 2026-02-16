package com.speechtutor.app.di

import android.content.Context
import com.speechtutor.app.data.ai.ISpeechAnalyzer
import com.speechtutor.app.data.ai.SpeechAnalyzer
import com.speechtutor.app.data.audio.AudioRecorder
import com.speechtutor.app.data.audio.IAudioRecorder
import com.speechtutor.app.data.db.SessionDao
import com.speechtutor.app.data.db.SpeechAttemptDao
import com.speechtutor.app.data.db.SpeechTutorDatabase
import com.speechtutor.app.data.repository.ISpeechRepository
import com.speechtutor.app.data.repository.SpeechRepository
import com.speechtutor.app.domain.repository.ProgressTracker
import com.speechtutor.app.domain.usecase.CalculatePaceUseCase
import com.speechtutor.app.domain.usecase.CountFillerWordsUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // Database
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): SpeechTutorDatabase = SpeechTutorDatabase.getInstance(context)

    @Provides
    @Singleton
    fun provideSpeechAttemptDao(database: SpeechTutorDatabase): SpeechAttemptDao = 
        database.speechAttemptDao()

    @Provides
    @Singleton
    fun provideSessionDao(database: SpeechTutorDatabase): SessionDao = 
        database.sessionDao()

    @Provides
    @Singleton
    fun provideSpeechRepository(
        @ApplicationContext context: Context,
        speechAttemptDao: SpeechAttemptDao,
        sessionDao: SessionDao
    ): ISpeechRepository = SpeechRepository(context, speechAttemptDao, sessionDao)

    // Audio
    @Provides
    @Singleton
    fun provideAudioRecorder(
        @ApplicationContext context: Context
    ): IAudioRecorder = AudioRecorder(context)

    @Provides
    @Singleton
    fun provideProgressTracker(): ProgressTracker = ProgressTracker()

    @Provides
    @Singleton
    fun provideCalculatePaceUseCase(): CalculatePaceUseCase = CalculatePaceUseCase()

    @Provides
    @Singleton
    fun provideCountFillerWordsUseCase(): CountFillerWordsUseCase = CountFillerWordsUseCase()

    @Provides
    @Singleton
    fun provideSpeechAnalyzer(
        @ApplicationContext context: Context,
        calculatePaceUseCase: CalculatePaceUseCase,
        countFillerWordsUseCase: CountFillerWordsUseCase
    ): ISpeechAnalyzer = SpeechAnalyzer(context, calculatePaceUseCase, countFillerWordsUseCase)
}
