package com.eva.feature_recorder.di

import com.eva.feature_recorder.RecorderNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class RecorderNavBindings {

    @Binds
    @IntoSet
    abstract fun providesRecorderNavEntry(impl: RecorderNavEntry): NavDestinationBuilder
}
