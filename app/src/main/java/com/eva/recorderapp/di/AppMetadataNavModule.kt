package com.eva.recorderapp.di

import com.eva.feature_app_metadata.AppMetadataNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.recorderapp.R
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object AppMetadataNavModule {

    @Provides
    @IntoSet
    fun providesAppMetadataNavEntry(): NavDestinationBuilder = AppMetadataNavEntry(R.raw.aboutlibraries)
}
