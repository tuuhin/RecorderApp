package com.eva.feature_recordings.search.state

import androidx.compose.foundation.text.input.TextFieldState
import com.eva.categories.domain.models.RecordingCategoryModel

internal data class SearchRecordingScreenState(
    val searchQuery: TextFieldState = TextFieldState(),
    val selectedCategory: RecordingCategoryModel? = null,
    val timeFilter: SearchFilterTimeOption? = null,
)
