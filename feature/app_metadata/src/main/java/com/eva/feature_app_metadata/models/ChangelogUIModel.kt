package com.eva.feature_app_metadata.models

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.painter.Painter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
internal data class ChangelogEntry(val id: String, val title: String, val text: String, val icon: Painter? = null)

internal data class ChangelogUIModel(
    val previous: ImmutableList<ChangelogEntry> = persistentListOf(),
    val new: ImmutableList<ChangelogEntry> = persistentListOf(),
)


internal object ChangelogInfo {
    val currentData = ChangelogUIModel()
}
