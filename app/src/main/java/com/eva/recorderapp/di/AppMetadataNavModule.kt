package com.eva.recorderapp.di

import com.eva.feature_app_metadata.AppMetadataNavEntry
import com.eva.navigation.NavDestinationBuilder
import com.eva.recorderapp.R
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal object AppMetadataNavModule {

	@Provides
	@IntoSet
	fun providesAppMetadataNavEntry(): NavDestinationBuilder =
		AppMetadataNavEntry(R.raw.aboutlibraries)
}
