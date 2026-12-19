package com.eva.feature_settings.di

import com.eva.feature_settings.AudioSettingsNavEntry
import com.eva.feature_settings.SpeechEnhancerSettingsNavEntry
import com.eva.feature_settings.TranscriptionSettingsNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class SettingsNavBindings {

    @Binds
    @IntoSet
    abstract fun providesAudioSettingsNavEntry(impl: AudioSettingsNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesTranscriptionSettingsNavEntry(impl: TranscriptionSettingsNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesSpeechEnhancerSettingsNavEntry(impl: SpeechEnhancerSettingsNavEntry): NavDestinationBuilder
}
