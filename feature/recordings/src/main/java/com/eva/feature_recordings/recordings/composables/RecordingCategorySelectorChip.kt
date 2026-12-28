package com.eva.feature_recordings.recordings.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.designsystem.R
import com.eva.feature_categories.mapper.colorResource
import com.eva.feature_categories.mapper.painter
import com.eva.fontsprovider.common.LocalAppExternalFonts

@Composable
internal fun RecordingCategoryChipSelectorChip(
    isSelected: Boolean,
    category: RecordingCategoryModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    totalNumberOfItems: Int = 0,
    selectedCategoryRecordingsCount: Int = 0,
) {
    val chipBackground = category.categoryColor.colorResource
        ?: MaterialTheme.colorScheme.secondaryContainer

    ToggleButton(
        checked = isSelected,
        onCheckedChange = { onClick() },
        colors = ToggleButtonDefaults.colors(
            checkedContainerColor = chipBackground,
            checkedContentColor = contentColorFor(chipBackground),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        shapes =
            when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                totalNumberOfItems -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            },
        modifier = modifier.semantics { role = Role.RadioButton },
    ) {
        AnimatedVisibility(visible = isSelected) {
            Icon(
                painter = category.categoryType.painter,
                contentDescription = stringResource(
                    R.string.category_icon_category,
                    category.name,
                ),
                modifier = Modifier.size(ToggleButtonDefaults.IconSize),
            )
        }
        Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
        Text(text = category.name)
        Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
        AnimatedVisibility(
            visible = selectedCategoryRecordingsCount > 0 && isSelected,
            enter = slideInHorizontally() + fadeIn(),
            exit = slideOutHorizontally() + fadeOut(),
        ) {
            Text(
                text = "(${selectedCategoryRecordingsCount})",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = LocalAppExternalFonts.current.figtree,
            )
        }
    }
}
