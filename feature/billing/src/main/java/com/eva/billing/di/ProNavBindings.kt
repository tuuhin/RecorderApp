package com.eva.billing.di

import com.eva.billing.ProPaywallNavEntry
import com.eva.billing.explainer.ProFeatureExplainerNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class ProNavBindings {

    @Binds
    @IntoSet
    abstract fun providesProPaywallNavEntry(impl: ProPaywallNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesProFeatureExplainerNavEntry(impl: ProFeatureExplainerNavEntry): NavDestinationBuilder
}
