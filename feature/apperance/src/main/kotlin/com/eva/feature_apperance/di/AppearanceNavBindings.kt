package com.eva.feature_apperance.di

import com.eva.feature_apperance.AppearanceSettingsNavEntry
import com.eva.navigation.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AppearanceNavBindings {

	@Binds
	@IntoSet
	abstract fun providesAppearanceSettingsNavEntry(impl: AppearanceSettingsNavEntry): NavDestinationBuilder
}
