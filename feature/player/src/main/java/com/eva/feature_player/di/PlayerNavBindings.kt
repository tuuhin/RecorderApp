package com.eva.feature_player.di

import com.eva.feature_player.AudioPlayerNavEntry
import com.eva.navigation.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class PlayerNavBindings {

	@Binds
	@IntoSet
	abstract fun providesAudioPlayerNavEntry(impl: AudioPlayerNavEntry): NavDestinationBuilder
}
