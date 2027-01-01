package com.eva.billing.plain.di

import com.eva.billing.domain.BillingManager
import com.eva.billing.plain.PlainBillingManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlainBillingModule {

    @Provides
    @Singleton
    fun providesBillingManager(): BillingManager = PlainBillingManager()
}
