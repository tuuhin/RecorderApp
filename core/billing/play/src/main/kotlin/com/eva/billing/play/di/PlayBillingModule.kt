package com.eva.billing.play.di

import android.content.Context
import com.eva.billing.domain.BillingManager
import com.eva.billing.play.PlayBillingManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlayBillingModule {

    @Provides
    @Singleton
    fun providesBillingManager(@ApplicationContext context: Context): BillingManager = PlayBillingManager(context)
}
