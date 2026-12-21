package com.eva.audio_tagger.di

import android.content.Context
import com.eva.audio_tagger.data.provider.AudioArtworkProviderImpl
import com.eva.audio_tagger.data.provider.AudioTagWriterImpl
import com.eva.audio_tagger.domain.provider.AudioArtworkProvider
import com.eva.audio_tagger.domain.provider.AudioTagWriter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AudioTaggerModule {

    @Provides
    @Singleton
    fun providesAudioTagWriter(): AudioTagWriter = AudioTagWriterImpl()

    @Provides
    @Singleton
    fun providesAudioArtworkProvider(@ApplicationContext context: Context): AudioArtworkProvider =
        AudioArtworkProviderImpl(context)
}
