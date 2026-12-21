package com.eva.location.play.di

import android.content.Context
import com.eva.location.domain.repository.LocationProvider
import com.eva.location.play.provider.CoarseLocationProviderImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocationProviderModule {

    @Provides
    @Singleton
    fun providesLocationProvider(
        @ApplicationContext context: Context,
    ): LocationProvider = CoarseLocationProviderImpl(context)
}
