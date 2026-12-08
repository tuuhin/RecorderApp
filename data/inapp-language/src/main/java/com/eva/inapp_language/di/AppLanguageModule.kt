package com.eva.inapp_language.di

import android.content.Context
import com.eva.inapp_language.AppLanguageReader
import com.eva.inapp_language.AppLanguageReaderImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppLanguageModule {

    @Provides
    @Singleton
    fun providesAppLanguageReader(@ApplicationContext context: Context): AppLanguageReader =
        AppLanguageReaderImpl(context)
}
