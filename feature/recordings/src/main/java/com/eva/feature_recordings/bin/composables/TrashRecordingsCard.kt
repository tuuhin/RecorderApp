package com.eva.feature_recordings.bin.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recordings.R
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.foundation.time.LocalizedDateTimeFormats
import com.eva.recordings.domain.models.TrashRecordingModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TrashRecordingsCard(
    trashRecording: TrashRecordingModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectable: Boolean = false,
    isSelected: Boolean = false,
    colors: ListItemColors = ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {
    val resources = LocalResources.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isInspectionMode = LocalInspectionMode.current
    val motionScheme = MaterialTheme.motionScheme
    val locale = LocalConfiguration.current.locales[0]


    val expiryDateText = remember(trashRecording.expiresAt, locale) {
        val readableText = LocalizedDateTimeFormats.formatCompactDateTime(trashRecording.expiresAt, locale)
        resources.getString(R.string.recording_info_expires_at, readableText)
    }

    val otherAppText = remember(trashRecording.owner, context) {
        if (isInspectionMode || trashRecording.owner == context.packageName) return@remember null
        trashRecording.owner ?: resources.getString(R.string.other_app_subtitle)
    }

    ListItem(
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = expiryDateText)
                otherAppText?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        },
        leadingContent = {
            AnimatedContent(
                targetState = isSelectable,
                label = "Radio Button Selection",
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    scaleIn(motionScheme.defaultEffectsSpec()) togetherWith
                        scaleOut(motionScheme.slowEffectsSpec()) + fadeOut()
                },
            ) { showSelectOption ->
                if (showSelectOption) RadioButton(
                    selected = isSelected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.size(40.dp),
                )
                else Surface(
                    shape = MaterialShapes.Slanted.toShape(),
                    color = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_recording_dvd),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        },
        onClick = {
            if (isSelectable) {
                val feedback = if (isSelected) HapticFeedbackType.ToggleOff
                else HapticFeedbackType.ToggleOn
                haptics.performHapticFeedback(feedback)
            }
            onClick()
        },
        onLongClick = { if (!isSelected) onLongClick() },
        onLongClickLabel = stringResource(R.string.select_recording_action),
        selected = isSelected,
        shapes = shapes,
        colors = colors,
        modifier = modifier,
    ) {
        Text(text = trashRecording.displayName)
    }

}

private class BooleanPreviewParams : CollectionPreviewParameterProvider<Boolean>(listOf(true, false))

@PreviewLightDark
@Composable
private fun TrashRecordingsSelectableCardPreview(
    @PreviewParameter(BooleanPreviewParams::class)
    isSelected: Boolean,
) = RecorderAppTheme {
    TrashRecordingsCard(
        isSelectable = false,
        isSelected = isSelected,
        trashRecording = RecordingsPreviewFakes.FAKE_TRASH_RECORDINGS_MODEL,
        onClick = { },
        onLongClick = { },
    )
}
