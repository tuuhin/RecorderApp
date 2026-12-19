package com.eva.feature_recorder.di

import com.eva.feature_recorder.RecorderNavEntry
import com.eva.navigation.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RecorderNavBindings {

	@Binds
	@IntoSet
	abstract fun providesRecorderNavEntry(impl: RecorderNavEntry): NavDestinationBuilder
}
