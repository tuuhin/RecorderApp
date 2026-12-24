package com.eva.feature_settings.composables.speechenhancer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechEnhancerDownloadState
import com.eva.feature_settings.utils.SpeechEnhancerSettingsEvents
import com.eva.feature_settings.utils.SpeechEnhancerSettingsUIModel
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.designsystem.R as UiR

private enum class SpeechEnhancerSection { DOWNLOAD, DOWNLOADING, INSTALLED }

@Composable
internal fun SpeechEnhancerSettingsContent(
    uiModel: SpeechEnhancerSettingsUIModel,
    onEvent: (SpeechEnhancerSettingsEvents) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    DeleteSpeechEnhancerModelDialog(
        showDialog = showDeleteDialog,
        onConfirm = {
            showDeleteDialog = false
            onEvent(SpeechEnhancerSettingsEvents.OnDeleteModel)
        },
        onDismiss = { showDeleteDialog = false },
    )

    val section = when {
        uiModel.isDownloadInProgress -> SpeechEnhancerSection.DOWNLOADING
        !uiModel.isModelReady -> SpeechEnhancerSection.DOWNLOAD
        else -> SpeechEnhancerSection.INSTALLED
    }

    val motionScheme = MaterialTheme.motionScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.speech_enhancement_settings_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        AnimatedVisibility(
            visible = uiModel.isModelReady,
            enter = slideInVertically(),
            exit = slideOutVertically(),
        ) {
            ListItem(
                onClick = {
                    val feedback = if (uiModel.settings.isEnabled) HapticFeedbackType.ToggleOff
                    else HapticFeedbackType.ToggleOn
                    haptics.performHapticFeedback(feedback)
                    onEvent(SpeechEnhancerSettingsEvents.OnToggleEnhancement)
                },
                trailingContent = {
                    Switch(checked = uiModel.settings.isEnabled, onCheckedChange = null)
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.large),
            ) {
                Text(text = stringResource(UiR.string.option_enable))
            }
        }
        SpeechEnhancerModelCard(uiModel = uiModel)

        AnimatedContent(
            targetState = section,
            transitionSpec = {
                (fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                    expandVertically(animationSpec = motionScheme.defaultSpatialSpec())) togetherWith
                    fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
            },
            label = "SpeechEnhancerSection",
        ) { target ->
            when (target) {
                SpeechEnhancerSection.DOWNLOADING -> SpeechEnhancerDownloadingSection(
                    uiModel = uiModel,
                    onCancel = { onEvent(SpeechEnhancerSettingsEvents.OnCancelDownload) },
                )

                SpeechEnhancerSection.DOWNLOAD -> SpeechEnhancerDownloadSection(
                    uiModel = uiModel,
                    onDownload = { onEvent(SpeechEnhancerSettingsEvents.OnDownloadModel) },
                )

                SpeechEnhancerSection.INSTALLED -> Button(
                    onClick = { showDeleteDialog = true },
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                    shapes = ButtonDefaults.shapes(
                        pressedShape = ButtonDefaults.pressedShape,
                        shape = ButtonDefaults.shape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_delete),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.speech_enhancement_delete_model),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }

            }
        }
    }
}

private class SpeechEnhancerContentPreviewParams : CollectionPreviewParameterProvider<SpeechEnhancerSettingsUIModel>(
    listOf(
        SpeechEnhancerSettingsUIModel(
            modelStatus = SpeechModelInstalledState.MISSING,
            modelInfo = SettingsPreviewFakes.SPEECH_ENHANCER_MODEL_INFO,
        ),
        SpeechEnhancerSettingsUIModel(
            modelInfo = SettingsPreviewFakes.SPEECH_ENHANCER_MODEL_INFO,
            downloadState = SpeechEnhancerDownloadState.Running(progress = { 42 }),
        ),
        SpeechEnhancerSettingsUIModel(
            modelStatus = SpeechModelInstalledState.VALID,
            modelInfo = SettingsPreviewFakes.SPEECH_ENHANCER_MODEL_INFO,
        ),
    ),
)

@PreviewLightDark
@Composable
private fun SpeechEnhancerSettingsContentPreview(
    @PreviewParameter(SpeechEnhancerContentPreviewParams::class)
    uiModel: SpeechEnhancerSettingsUIModel,
) = RecorderAppTheme {
    Surface {
        SpeechEnhancerSettingsContent(
            uiModel = uiModel,
            onEvent = {},
            contentPadding = PaddingValues(20.dp),
        )
    }
}
