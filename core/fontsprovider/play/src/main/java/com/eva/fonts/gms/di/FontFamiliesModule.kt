package com.eva.fonts.gms.di

import com.eva.fonts.gms.GoogleFontProvider
import com.eva.fontsprovider.common.AppFontsProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FontFamiliesModule {

    @Provides
    @Singleton
    fun providesFontFamilies(): AppFontsProvider = GoogleFontProvider()
}
