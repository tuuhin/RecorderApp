package com.eva.recordings.di

import android.content.Context
import android.os.Build
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.audio_tagger.domain.provider.AudioTagWriter
import com.eva.database.dao.RecordingsMetadataDao
import com.eva.database.dao.TrashFileDao
import com.eva.datastore.domain.repository.RecorderFileSettingsRepo
import com.eva.location.domain.repository.LocationAddressProvider
import com.eva.recordings.data.RecordingWidgetInteractorImpl
import com.eva.recordings.data.provider.AudioInfoExtractorImpl
import com.eva.recordings.data.provider.IncomingAudioResolverImpl
import com.eva.recordings.data.provider.PlayerFileProviderImpl
import com.eva.recordings.data.provider.RecorderFileProviderImpl
import com.eva.recordings.data.provider.RecordingSecondaryDataProviderImpl
import com.eva.recordings.data.provider.StorageInfoProviderImpl
import com.eva.recordings.data.provider.TrashRecordingsProviderApi29Impl
import com.eva.recordings.data.provider.TrashRecordingsProviderImpl
import com.eva.recordings.data.provider.VoiceRecordingsProviderImpl
import com.eva.recordings.domain.provider.AudioInfoExtractor
import com.eva.recordings.domain.provider.IncomingAudioResolver
import com.eva.recordings.domain.provider.PlayerFileProvider
import com.eva.recordings.domain.provider.RecorderFileProvider
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import com.eva.recordings.domain.provider.StorageInfoProvider
import com.eva.recordings.domain.provider.TrashRecordingsProvider
import com.eva.recordings.domain.provider.VoiceRecordingsProvider
import com.eva.recordings.domain.widgets.RecordingWidgetInteractor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.datetime.TimeZoneContext

@Module
@InstallIn(SingletonComponent::class)
object RecordingsProviderModule {

    @Provides
    @Singleton
    fun providesAudioExtractor(
        @ApplicationContext context: Context,
        locationProvider: LocationAddressProvider,
    ): AudioInfoExtractor = AudioInfoExtractorImpl(context, locationProvider)

    @Provides
    @Singleton
    fun providesRecordingsProvider(
        @ApplicationContext context: Context,
        fileSettingsRepo: RecorderFileSettingsRepo,
        timeZoneContext: TimeZoneContext,
    ): VoiceRecordingsProvider = VoiceRecordingsProviderImpl(
        context = context,
        fileSettingsRepo = fileSettingsRepo,
        timeZoneContext = timeZoneContext,
    )

    @Provides
    @Singleton
    fun providesTrashedRecordingsProvider(
        @ApplicationContext context: Context,
        trashMetaData: TrashFileDao,
        metadataDao: RecordingsMetadataDao,
        fileSettingsRepo: RecorderFileSettingsRepo,
        timeZoneContext: TimeZoneContext,
    ): TrashRecordingsProvider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        TrashRecordingsProviderImpl(
            context = context,
            recordingsDao = metadataDao,
            fileSettingsRepo = fileSettingsRepo,
            timeZoneContext = timeZoneContext,
        )
    else TrashRecordingsProviderApi29Impl(
        context = context,
        trashMediaDao = trashMetaData,
        recordingsDao = metadataDao,
        timeZoneContext = timeZoneContext,
    )

    @Provides
    @Singleton
    fun providesSecondaryProvider(
        @ApplicationContext context: Context,
        recordingsMetadataDao: RecordingsMetadataDao,
    ): RecordingsSecondaryDataProvider =
        RecordingSecondaryDataProviderImpl(context = context, recordingsDao = recordingsMetadataDao)

    @Provides
    @Singleton
    fun providesPlayerFileProvider(
        @ApplicationContext context: Context,
        extractor: AudioInfoExtractor,
        timeZoneContext: TimeZoneContext,
    ): PlayerFileProvider = PlayerFileProviderImpl(context, extractor, timeZoneContext)

    @Provides
    @Singleton
    fun providesIncomingAudioResolver(
        @ApplicationContext context: Context,
        analyticsManager: AnalyticsManager,
    ): IncomingAudioResolver = IncomingAudioResolverImpl(context, analyticsManager)


    @Provides
    @Singleton
    fun providesRecorderFileProvider(
        @ApplicationContext context: Context,
        recordingsDao: RecordingsMetadataDao,
        settings: RecorderFileSettingsRepo,
        tagWriter: AudioTagWriter,
    ): RecorderFileProvider = RecorderFileProviderImpl(context, recordingsDao, settings, tagWriter)

    @Provides
    @Singleton
    fun providesWidgetInteractor(@ApplicationContext context: Context): RecordingWidgetInteractor =
        RecordingWidgetInteractorImpl(context)

    @Provides
    @Singleton
    fun providesStorageInfoProvider(@ApplicationContext context: Context): StorageInfoProvider =
        StorageInfoProviderImpl(context)
}
