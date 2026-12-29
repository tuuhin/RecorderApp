package com.eva.fonts.bundled.di

import com.eva.fonts.bundled.BundledAppFontsProvider
import com.eva.fontsprovider.common.AppFontsProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BundledFontProviderModule {

    @Provides
    @Singleton
    fun providesFontFamilies(): AppFontsProvider = BundledAppFontsProvider()
}
