package com.eva.transcribe_models.di

import android.content.Context
import com.eva.database.dao.STTModelsDao
import com.eva.transcribe_models.BuildConfig
import com.eva.transcribe_models.data.AssetsMetadataReader
import com.eva.transcribe_models.data.ModelDownloadManagerImpl
import com.eva.transcribe_models.data.extractor.TarBzip2ArchiveExtractor
import com.eva.transcribe_models.data.repository.STTModelsRepositoryImpl
import com.eva.transcribe_models.domain.ArchiveExtractor
import com.eva.transcribe_models.domain.ModelDownloadManager
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import javax.inject.Singleton
import kotlinx.datetime.TimeZoneContext
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
internal object ModelProviderModule {

    @Provides
    @Singleton
    fun providesJsonConfig(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun providesHTTPClient(): HttpClient = HttpClient(OkHttp) {
        install(Logging) {
            level = if (BuildConfig.DEBUG) LogLevel.HEADERS else LogLevel.NONE
            logger = Logger.ANDROID
        }
        install(HttpTimeout) {
            socketTimeoutMillis = 60_000
            connectTimeoutMillis = 15_000
        }
        engine {
            config {
                followRedirects(true)
                followSslRedirects(true)
                retryOnConnectionFailure(true)
            }
        }
    }

    @Provides
    @Singleton
    fun providesModelDownloader(
        @ApplicationContext context: Context,
        client: HttpClient,
        repo: STTModelsRepository,
        archiveExtractor: ArchiveExtractor,
    ): ModelDownloadManager = ModelDownloadManagerImpl(
        context = context,
        httpClient = client,
        repository = repo,
        archiveExtractor = archiveExtractor,
    )

    @Provides
    @Singleton
    fun providesArchiveExtractor(): ArchiveExtractor = TarBzip2ArchiveExtractor()

    @Provides
    @Singleton
    fun providesAssetsMetadataReader(
        @ApplicationContext context: Context,
        json: Json,
    ): AssetsMetadataReader = AssetsMetadataReader(context, json)

    @Provides
    @Singleton
    fun providesSTTModelsRepo(
        dao: STTModelsDao,
        metadataReader: AssetsMetadataReader,
        timeZoneContext: TimeZoneContext,
    ): STTModelsRepository = STTModelsRepositoryImpl(
        dao = dao,
        assetsMetadataReader = metadataReader,
        timeZoneContext = timeZoneContext,
    )
}
