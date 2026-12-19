package com.eva.feature_transcriptions.di

import com.eva.feature_transcriptions.TranscriptionsNavEntry
import com.eva.navigation.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class TranscriptionsNavBindings {

	@Binds
	@IntoSet
	abstract fun providesTranscriptionsNavEntry(impl: TranscriptionsNavEntry): NavDestinationBuilder
}
