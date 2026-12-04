package com.eva.transcribe_core.di

import android.content.Context
import com.eva.transcribe_core.data.TranscriptionResultsProvider
import com.eva.transcribe_core.data.transcription.TextPunctuatorImpl
import com.eva.transcribe_core.data.transcription.VoiceDetectorImpl
import com.eva.transcribe_core.data.transcription.ZipFormerTranscriptionEngineImpl
import com.eva.transcribe_core.domain.AudioTranscriptor
import com.eva.transcribe_core.domain.transcription.TextPunctuator
import com.eva.transcribe_core.domain.transcription.TranscriptionEngine
import com.eva.transcribe_core.domain.transcription.VoiceDetector
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TranscriberModule {

    @Provides
    @Singleton
    internal fun textPunctuator(): TextPunctuator = TextPunctuatorImpl()

    @Provides
    @Singleton
    internal fun providesVAD(@ApplicationContext context: Context): VoiceDetector =
        VoiceDetectorImpl(context)

    @Provides
    @Singleton
    internal fun providesEngine(): TranscriptionEngine = ZipFormerTranscriptionEngineImpl()

    @Provides
    @Singleton
    internal fun providersTranscriptor(
        repository: STTModelsRepository,
        vad: VoiceDetector,
        punctuator: TextPunctuator,
        engine: TranscriptionEngine,
    ): AudioTranscriptor = TranscriptionResultsProvider(
        repository = repository,
        engine = engine,
        voiceDetector = vad,
        punctuator = punctuator,
    )
}
