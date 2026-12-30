package com.eva.feature_settings.composables.transcribe

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.transcribe_models.domain.models.STTModelState
import kotlin.math.roundToInt
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun STTModelOptionCard(
    sttModel: SpeechToTextUIModel,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit,
    onUnSelect: () -> Unit,
    onSelectInvalid: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shadowElevation: Dp = 0.dp,
    tonalElevation: Dp = 0.dp,
    isSelected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    shape: Shape = MaterialTheme.shapes.large,
    selectedContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    disabledContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val context = LocalContext.current

    val formattedSize = remember(sttModel.model.archiveSize) {
        Formatter.formatShortFileSize(context, sttModel.model.archiveSize)
    }

    var showDialog by remember { mutableStateOf(false) }

    val cardContainerColor = if (enabled && isSelected) selectedContainerColor
    else if (enabled) containerColor
    else disabledContainerColor

    DeleteSTTModelFilesDialog(
        showDialog = showDialog,
        modelId = sttModel.model.modelId,
        formattedSize = formattedSize,
        onDismiss = { showDialog = false },
        onConfirm = {
            onDelete()
            showDialog = false
        },
    )

    Row(
        modifier = modifier, verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = isSelected,
            enter = slideInHorizontally() + scaleIn(),
            exit = slideOutHorizontally() + shrinkOut(),
        ) {
            Surface(
                shape = MaterialShapes.Square.toShape(),
                color = if (enabled) MaterialTheme.colorScheme.secondaryContainer else disabledContainerColor,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_check_plain),
                    contentDescription = stringResource(R.string.stt_model_selected_description),
                    modifier = Modifier.padding(8.dp),
                    tint = contentColorFor(if (enabled) cardContainerColor else disabledContainerColor),
                )
            }
        }
        Surface(
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            onClick = {
                if (sttModel.model.state != STTModelState.DOWNLOADED) onSelectInvalid()
                if (isSelected) onUnSelect() else onSelect()
            },
            enabled = enabled,
            color = cardContainerColor,
            contentColor = contentColorFor(cardContainerColor),
            shape = shape,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .animateContentSize()
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = sttModel.model.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (enabled) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        STTModelCardDescription(
                            locale = sttModel.model.locale,
                            formattedSize = formattedSize,
                            enabled = enabled,
                            modifier = Modifier.height(IntrinsicSize.Min),
                        )
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Below,
                        ),
                        tooltip = {
                            PlainTooltip {
                                val modelText = when (sttModel.model.state) {
                                    STTModelState.UN_AVAILABLE -> stringResource(R.string.stt_model_state_downloadable)
                                    STTModelState.DOWNLOADING -> stringResource(R.string.stt_model_state_downloading)
                                    STTModelState.DOWNLOADED -> stringResource(R.string.stt_model_state_ready)
                                    STTModelState.UPDATE_AVAILABLE -> stringResource(R.string.stt_model_state_update_available)
                                }
                                Text(text = modelText)
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = {
                                when (sttModel.model.state) {
                                    STTModelState.UN_AVAILABLE -> onDownload()
                                    else -> showDialog = true
                                }
                            },
                            enabled = sttModel.model.state != STTModelState.DOWNLOADING,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        ) {
                            when (sttModel.model.state) {
                                STTModelState.UN_AVAILABLE, STTModelState.DOWNLOADING, STTModelState.UPDATE_AVAILABLE -> Icon(
                                    painter = painterResource(R.drawable.ic_download_rounded),
                                    contentDescription = stringResource(R.string.stt_model_downloadable_description),
                                )

                                STTModelState.DOWNLOADED -> Icon(
                                    painter = painterResource(R.drawable.ic_checked_batch),
                                    contentDescription = stringResource(R.string.stt_model_already_present_description),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = sttModel.isRunning,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LinearWavyProgressIndicator(
                            progress = sttModel.progress,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(sttModel.progress() * 100).roundToInt()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun STTModelCardDescription(
    locale: String,
    formattedSize: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val localeLabel = stringResource(R.string.stt_model_locale_label)
    val sizeLabel = stringResource(R.string.stt_model_size_label)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                append(localeLabel)
                withStyle(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ) { append(locale) }
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onBackground
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        VerticalDivider(
            thickness = 2.dp,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = buildAnnotatedString {
                append(sizeLabel)
                withStyle(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                ) {
                    append(formattedSize)
                }
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onBackground
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )

    }
}


@Preview
@Composable
private fun STTModelOptionCardPreview() = RecorderAppTheme {
    STTModelOptionCard(
        isSelected = true,
        sttModel = SettingsPreviewFakes.STT_MODEL,
        onDownload = { },
        onDelete = { },
        onSelect = {},
        onUnSelect = {},
        onSelectInvalid = { },
    )
}
