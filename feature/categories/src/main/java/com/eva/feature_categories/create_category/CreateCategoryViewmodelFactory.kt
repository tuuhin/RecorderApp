package com.eva.feature_categories.create_category

import dagger.assisted.AssistedFactory

@AssistedFactory
internal fun interface CreateCategoryViewmodelFactory {
    fun create(categoryId: Long?): CreateCategoryViewModel
}
