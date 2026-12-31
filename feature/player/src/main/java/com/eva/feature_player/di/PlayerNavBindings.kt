package com.eva.feature_player.di

import com.eva.feature_player.AudioPlayerNavEntry
import com.eva.feature_player.ArtworkCollageNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class PlayerNavBindings {

    @Binds
    @IntoSet
    abstract fun providesAudioPlayerNavEntry(impl: AudioPlayerNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesArtworkCollageNavEntry(impl: ArtworkCollageNavEntry): NavDestinationBuilder
}
