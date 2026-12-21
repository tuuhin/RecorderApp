package com.eva.feature_categories.di

import com.eva.feature_categories.routes.CategoryPickerNavEntry
import com.eva.feature_categories.routes.CreateOrEditCategoryNavEntry
import com.eva.feature_categories.routes.ManageCategoriesNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class CategoriesNavBindings {

    @Binds
    @IntoSet
    abstract fun providesManageCategoriesNavEntry(impl: ManageCategoriesNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesCreateOrEditCategoryNavEntry(impl: CreateOrEditCategoryNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesCategoryPickerNavEntry(impl: CategoryPickerNavEntry): NavDestinationBuilder
}
