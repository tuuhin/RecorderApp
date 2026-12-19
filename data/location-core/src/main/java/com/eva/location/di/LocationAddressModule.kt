package com.eva.location.di

import android.content.Context
import com.eva.location.domain.repository.LocationAddressProvider
import com.eva.location.provider.LocationAddressProviderImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocationAddressModule {

	@Provides
	@Singleton
	fun providesLocationAddressProvider(
		@ApplicationContext context: Context,
	): LocationAddressProvider = LocationAddressProviderImpl(context)
}
