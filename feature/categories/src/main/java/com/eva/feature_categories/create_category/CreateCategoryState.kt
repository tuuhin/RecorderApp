package com.eva.feature_categories.create_category

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import com.eva.categories.domain.models.CategoryColor
import com.eva.categories.domain.models.CategoryType
import com.eva.categories.domain.models.RecordingCategoryModel

@Stable
internal data class CreateCategoryState(
    val textFieldState: TextFieldState = TextFieldState(),
    val error: String = "",
    val color: CategoryColor = CategoryColor.COLOR_UNKNOWN,
    val type: CategoryType = CategoryType.CATEGORY_NONE,
    val isEditMode: Boolean = false,
) {
    val hasError: Boolean
        get() = error.isNotBlank()

}

internal fun CreateCategoryState.toModel(categoryId: Long): RecordingCategoryModel {
    return RecordingCategoryModel(
        id = categoryId,
        categoryType = type,
        categoryColor = color,
        name = textFieldState.text.toString(),
    )
}
