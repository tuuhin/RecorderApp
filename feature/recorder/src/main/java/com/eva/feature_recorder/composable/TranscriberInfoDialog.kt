package com.eva.feature_recorder.composable

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.designsystem.theme.RecorderAppTheme
import java.util.Locale
import com.eva.designsystem.R as UiR
import com.eva.feature_recorder.R

@Composable
internal fun TranscriptionsDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    transcriptionSettings: TranscriptionSettings = TranscriptionSettings(),
    selectedModel: STTModel? = null,
    shape: Shape = AlertDialogDefaults.shape,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    containerColor: Color = AlertDialogDefaults.containerColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    properties: DialogProperties = DialogProperties(),
) {

    if (!showDialog) return

    val modelId = transcriptionSettings.modelId
    val isLegacyModel = selectedModel != null && selectedModel.isLegacyModel

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        properties = properties,
    ) {
        Surface(
            shape = shape,
            tonalElevation = tonalElevation,
            color = containerColor,
            contentColor = contentColorFor(containerColor),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_stt),
                    contentDescription = null,
                    tint = iconContentColor,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = stringResource(R.string.recorder_transcriptions_about_dialog_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = titleContentColor,
                )
                CompositionLocalProvider(
                    LocalContentColor provides textContentColor,
                    LocalTextStyle provides MaterialTheme.typography.bodyMediumEmphasized,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (modelId) {
                            null if transcriptionSettings.isEnabled -> Text(
                                text = stringResource(R.string.recorder_transcriptions_about_dialog_text_no_model_selected),
                                textAlign = TextAlign.Center,
                            )

                            null -> Text(
                                text = stringResource(R.string.recorder_transcriptions_about_dialog_text_not_enabled),
                                textAlign = TextAlign.Center,
                            )

                            else -> {
                                val running = transcriptionSettings.isEnabled && !isLegacyModel
                                Text(
                                    text = stringResource(
                                        if (running) R.string.recorder_transcriptions_status_enabled
                                        else R.string.recorder_transcriptions_status_off,
                                    ),
                                    textAlign = TextAlign.Center,
                                )
                                AnimatedVisibility(selectedModel != null) {
                                    if (selectedModel == null) return@AnimatedVisibility
                                    SelectedModelCard(
                                        model = selectedModel,
                                        isLegacy = isLegacyModel,
                                    )
                                }
                                if (isLegacyModel) LegacyModelNotice()
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onOpenSettings,
                        shapes = ButtonDefaults.shapes(
                            pressedShape = ButtonDefaults.pressedShape,
                            shape = ButtonDefaults.shape,
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        contentPadding = ButtonDefaults.contentPaddingFor(
                            ButtonDefaults.ExtraSmallContainerHeight,
                            false,
                        ),
                    ) {
                        Text(
                            text = stringResource(UiR.string.action_open_settings),
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedModelCard(
    model: STTModel,
    isLegacy: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val context = LocalContext.current

    val formattedSize by remember(model) {
        derivedStateOf {
            val size = model.archiveSize
            Formatter.formatShortFileSize(context, size)
        }
    }

    val localeName by remember(model) {
        derivedStateOf {
            val locale = runCatching { Locale.forLanguageTag(model.locale) }.getOrNull()
            val language = locale?.displayLanguage
            if (language.isNullOrBlank()) model.locale
            else language.replaceFirstChar(Char::titlecase)
        }
    }


    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
    ) {
        Row(
            modifier = Modifier.padding(dimensionResource(UiR.dimen.card_padding)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(if (isLegacy) UiR.drawable.ic_ai_failed else UiR.drawable.ic_language),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )

                Text(
                    text = buildAnnotatedString {
                        append(localeName)
                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                            append(" . ")
                        }
                        append(formattedSize.toString())
                    },
                    style = MaterialTheme.typography.bodySmallEmphasized,
                )
            }
        }
    }
}

@Composable
private fun LegacyModelNotice(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.recorder_transcriptions_legacy_model_unsupported),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}


@PreviewLightDark
@Composable
private fun TranscriptionsDialogPreview() = RecorderAppTheme {
    TranscriptionsDialog(
        showDialog = true,
        onDismiss = {},
        onOpenSettings = {},
        transcriptionSettings = TranscriptionSettings(isEnabled = true, modelId = "zipformer-hi-indic-lekhan"),
        selectedModel = STTModel(
            modelId = "zipformer-hi-indic-lekhan",
            name = "zipformer-hi-indic-lekhan",
            displayName = "Hindi",
            locale = "hi-IN",
            engine = "zipformer",
            archiveSize = 45_812_000L,
        ),
    )
}

@PreviewLightDark
@Composable
private fun TranscriptionsDialogLegacyPreview() = RecorderAppTheme {
    TranscriptionsDialog(
        showDialog = true,
        onDismiss = {},
        onOpenSettings = {},
        transcriptionSettings = TranscriptionSettings(isEnabled = true, modelId = "vosk-model-small-hi"),
        selectedModel = STTModel(
            modelId = "vosk-model-small-hi",
            name = "vosk-model-small-hi",
            displayName = "Hindi (Legacy)",
            locale = "hi-IN",
            engine = "vosk",
            archiveSize = 41_000_000L,
        ),
    )
}

@PreviewLightDark
@Composable
private fun TranscriptionsDialogNoModelPreview() = RecorderAppTheme {
    TranscriptionsDialog(
        showDialog = true,
        onDismiss = {},
        onOpenSettings = {},
        transcriptionSettings = TranscriptionSettings(isEnabled = false, modelId = null),
    )
}

