package com.eva.feature_categories.category_picker

import dagger.assisted.AssistedFactory

@AssistedFactory
internal fun interface CategoryPickerViewmodelFactory {
    fun create(recordingIds: Set<Long>): CategoryPickerViewModel
}
