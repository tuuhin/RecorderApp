package com.eva.worker.di

import android.content.Context
import androidx.work.WorkManager
import com.eva.worker.controller.STTModelDeleteController
import com.eva.worker.controller.STTModelDownloadController
import com.eva.worker.controller.SpeechModelDownloadController
import com.eva.worker.controller.TranscriptionGenerationController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
internal object WorkerControllerModule {

    @Provides
    @ViewModelScoped
    fun providesSTTController(@ApplicationContext context: Context): STTModelDownloadController =
        STTModelDownloadController(context)

    @Provides
    @ViewModelScoped
    fun providesSTTDeleteController(@ApplicationContext context: Context): STTModelDeleteController =
        STTModelDeleteController(context)

    @Provides
    @ViewModelScoped
    fun providesSpeechModelDownloadController(@ApplicationContext context: Context): SpeechModelDownloadController =
        SpeechModelDownloadController(context)

    @Provides
    @ViewModelScoped
    fun providesTranscriptionGenerationController(@ApplicationContext context: Context): TranscriptionGenerationController =
        TranscriptionGenerationController(WorkManager.getInstance(context))
}
