package com.eva.transcribe_offline.di

import android.content.Context
import com.eva.transcribe_offline.data.exports.TranscriptionFileExportRepositoryImpl
import com.eva.transcribe_offline.domain.exports.TranscriptionExportRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal class TranscriptionExportModule {

    @Provides
    @Singleton
    fun providesTranscriptionExportRepository(
        @ApplicationContext context: Context,
    ): TranscriptionExportRepository = TranscriptionFileExportRepositoryImpl(context)

}
