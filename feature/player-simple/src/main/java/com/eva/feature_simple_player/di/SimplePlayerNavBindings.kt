package com.eva.feature_simple_player.di

import com.eva.feature_simple_player.SimplePlayerSheetNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class SimplePlayerNavBindings {

    @Binds
    @IntoSet
    abstract fun providesSimplePlayerSheetNavEntry(impl: SimplePlayerSheetNavEntry): NavDestinationBuilder
}
