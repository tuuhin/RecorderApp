package com.eva.speech_enhancements.di

import android.content.Context
import com.eva.speech_enhancements.BuildConfig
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
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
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
    @SpeechModelHttpClient
    internal fun providesSpeechModelHttpClient(): HttpClient = HttpClient(CIO) {
        install(Logging) {
            level = if (BuildConfig.DEBUG) LogLevel.HEADERS else LogLevel.NONE
            logger = Logger.ANDROID
        }
        install(HttpTimeout) {
            socketTimeoutMillis = 60_000
            connectTimeoutMillis = 15_000
        }
    }

    @Provides
    @Singleton
    internal fun providesSpeechModelDownloader(
        reader: SpeechModelReaderImpl,
        @SpeechModelHttpClient httpClient: HttpClient,
    ): SpeechModelDownloaderImpl = SpeechModelDownloaderImpl(reader, httpClient)

    @Provides
    @Singleton
    internal fun providesSpeechModelManager(
        reader: SpeechModelReaderImpl,
        downloader: SpeechModelDownloaderImpl,
    ): SpeechModelManager = SpeechModelManagerImpl(reader, downloader)
}
