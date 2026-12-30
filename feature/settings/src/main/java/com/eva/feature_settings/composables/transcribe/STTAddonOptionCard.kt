package com.eva.feature_settings.composables.transcribe

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.transcribe_models.domain.models.STTModelState
import kotlin.math.roundToInt
import com.eva.designsystem.R as UiR

private const val BUNDLED_VAD_SIZE_BYTES = 643_854L

@Composable
internal fun STTAddonOptionCard(
    addon: SpeechToTextUIModel,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {

    val context = LocalContext.current

    val formattedSize = remember(addon.model.archiveSize) {
        Formatter.formatShortFileSize(context, addon.model.archiveSize)
    }

    var showDialog by remember { mutableStateOf(false) }

    DeleteSTTModelFilesDialog(
        showDialog = showDialog,
        modelId = addon.model.modelId,
        formattedSize = formattedSize,
        onDismiss = { showDialog = false },
        onConfirm = {
            onDelete()
            showDialog = false
        },
    )

    Surface(
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        shape = shape,
        modifier = modifier,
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
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = addon.model.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.speech_enhancement_model_size_chip, formattedSize),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        when (addon.model.state) {
                            STTModelState.UN_AVAILABLE,
                            STTModelState.UPDATE_AVAILABLE,
                                -> onDownload()

                            else -> showDialog = true
                        }
                    },
                    enabled = addon.model.state != STTModelState.DOWNLOADING,
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    when (addon.model.state) {
                        STTModelState.UN_AVAILABLE,
                        STTModelState.UPDATE_AVAILABLE,
                        STTModelState.DOWNLOADING,
                            -> Icon(
                            painter = painterResource(R.drawable.ic_download_rounded),
                            contentDescription = stringResource(R.string.stt_addon_downloadable_description),
                        )

                        else -> Icon(
                            painter = painterResource(UiR.drawable.ic_delete),
                            contentDescription = stringResource(R.string.stt_addon_delete_description),
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = addon.isRunning,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LinearProgressIndicator(
                        progress = addon.progress,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${(addon.progress() * 100).roundToInt()} %",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BundledVadAddonCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val context = LocalContext.current
    val formattedSize = remember { Formatter.formatShortFileSize(context, BUNDLED_VAD_SIZE_BYTES) }

    Surface(
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        shape = shape,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.stt_addon_vad_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.stt_addon_bundled_desc, formattedSize),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_checked_batch),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun STTAddonOptionCardPreview() = RecorderAppTheme {
    STTAddonOptionCard(
        addon = SettingsPreviewFakes.STT_ADDONS_LIST.first(),
        onDownload = {},
        onDelete = {},
    )
}

@PreviewLightDark
@Composable
private fun BundledVadAddonCardPreview() = RecorderAppTheme {
    BundledVadAddonCard()
}
