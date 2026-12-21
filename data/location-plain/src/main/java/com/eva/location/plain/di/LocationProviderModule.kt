package com.eva.location.plain.di

import android.content.Context
import com.eva.location.domain.repository.LocationProvider
import com.eva.location.plain.provider.AndroidLocationProviderImpl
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
    fun providesLocationProvider(@ApplicationContext context: Context): LocationProvider =
        AndroidLocationProviderImpl(context)
}
