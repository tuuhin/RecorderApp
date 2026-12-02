package com.eva.speech_enhancements.di

import com.eva.speech_enhancements.ClearSpeechEnhancer
import com.eva.speech_enhancements.ClearSpeechEnhancerImpl
import com.eva.speech_enhancements.model_manager.SpeechModelManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SpeechEnhancerModule {

    @Provides
    @Singleton
    fun providesClearSpeechEnhancer(
        modelManager: SpeechModelManager,
    ): ClearSpeechEnhancer = ClearSpeechEnhancerImpl(modelManager)
}
