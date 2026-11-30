package com.eva.speech_enhancements.di

import android.content.Context
import com.eva.speech_enhancements.model_manager.SpeechModelDownloaderImpl
import com.eva.speech_enhancements.model_manager.SpeechModelManager
import com.eva.speech_enhancements.model_manager.SpeechModelManagerImpl
import com.eva.speech_enhancements.model_manager.SpeechModelReaderImpl
import com.eva.speech_enhancements.model_manager.data.SpeechModelManifestReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SpeechEnhancerModelManagerModule {

    @Provides
    @Singleton
    internal fun providesSpeechModelManifestReader(
        @ApplicationContext context: Context,
    ): SpeechModelManifestReader = SpeechModelManifestReader(context)

    @Provides
    @Singleton
    internal fun providesSpeechModelReaderImpl(
        @ApplicationContext context: Context,
        manifestReader: SpeechModelManifestReader,
    ): SpeechModelReaderImpl = SpeechModelReaderImpl(context, manifestReader)

    @Provides
    @Singleton
    internal fun providesSpeechModelDownloader(
        reader: SpeechModelReaderImpl,
        httpClient: HttpClient,
    ): SpeechModelDownloaderImpl = SpeechModelDownloaderImpl(reader, httpClient)

    @Provides
    @Singleton
    internal fun providesSpeechModelManager(
        reader: SpeechModelReaderImpl,
        downloader: SpeechModelDownloaderImpl,
    ): SpeechModelManager = SpeechModelManagerImpl(reader, downloader)
}
