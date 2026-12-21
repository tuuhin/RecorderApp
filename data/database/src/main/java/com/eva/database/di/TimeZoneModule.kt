package com.eva.database.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.datetime.TimeZoneContext

@Module
@InstallIn(SingletonComponent::class)
object TimeZoneModule {

    @Provides
    @Singleton
    fun providesTimeZoneContext(): TimeZoneContext = TimeZoneContext.System
}
