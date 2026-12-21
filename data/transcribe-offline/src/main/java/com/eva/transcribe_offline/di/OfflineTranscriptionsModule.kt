package com.eva.transcribe_offline.di

import android.content.Context
import com.eva.database.dao.RecordingsTranscriptionDao
import com.eva.recordings.domain.provider.PlayerFileProvider
import com.eva.recordings.domain.provider.RecordingsSecondaryDataProvider
import com.eva.transcribe_core.domain.AudioTranscriptor
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_offline.data.OfflineTranscriptionManagerImpl
import com.eva.transcribe_offline.data.RecordingsTranscriptionProviderImpl
import com.eva.transcribe_offline.data.decoder.MediaCodecPcmDecoder
import com.eva.transcribe_offline.domain.decoder.AudioPcmDecoder
import com.eva.transcribe_offline.domain.manager.OfflineTranscriptionManager
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.datetime.TimeZoneContext

@Module
@InstallIn(SingletonComponent::class)
object OfflineTranscriptionsModule {

    @Provides
    @Singleton
    fun providesRecordingsTranscriptionProvider(
        dao: RecordingsTranscriptionDao,
        recordingsProvider: RecordingsSecondaryDataProvider,
        timeZoneContext: TimeZoneContext,
    ): RecordingsTranscriptionProvider = RecordingsTranscriptionProviderImpl(dao, recordingsProvider, timeZoneContext)

    @Provides
    @Singleton
    internal fun providesAudioPcmDecoder(@ApplicationContext context: Context): AudioPcmDecoder =
        MediaCodecPcmDecoder(context)

    @Provides
    @Singleton
    internal fun providesOfflineTranscriptionManager(
        fileProvider: PlayerFileProvider,
        decoder: AudioPcmDecoder,
        transcriptor: AudioTranscriptor,
        transcriptionProvider: RecordingsTranscriptionProvider,
        modelsRepository: STTModelsRepository,
    ): OfflineTranscriptionManager = OfflineTranscriptionManagerImpl(
        fileProvider = fileProvider,
        decoder = decoder,
        transcriptor = transcriptor,
        transcriptionProvider = transcriptionProvider,
        modelsRepository = modelsRepository,
    )
}
