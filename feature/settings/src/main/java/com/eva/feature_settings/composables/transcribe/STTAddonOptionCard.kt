package com.eva.feature_settings.composables.transcribe

import android.text.format.Formatter
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechToTextUIModel

private const val BUNDLED_VAD_SIZE_BYTES = 643_854L

@Composable
internal fun STTAddonOptionCard(
    addon: SpeechToTextUIModel,
    onDownload: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ListItemDefaults.ContentPadding,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    colors: ListItemColors = ListItemDefaults.colors(),
) {
    val context = LocalContext.current

    val formattedSize = remember(addon.model.archiveSize) {
        Formatter.formatShortFileSize(context, addon.model.archiveSize)
    }

    ListItem(
        supportingContent = {
            Text(text = stringResource(R.string.speech_enhancement_model_size_chip, formattedSize))
        },
        trailingContent = {
            STTModelCardControllerButton(
                uiModel = addon,
                onDownload = onDownload,
                onOpenDetails = onOpenDetails,
                downloadContentDescription = "Download add-on",
                detailsContentDescription = "Add-on details",
                enabled = enabled,
            )
        },
        onClick = onOpenDetails,
        modifier = modifier,
        enabled = enabled,
        contentPadding = contentPadding,
        colors = colors,
        shapes = shapes,
    ) {
        Text(text = addon.model.displayName)
    }
}

@Composable
internal fun BundledVadAddonCard(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ListItemDefaults.ContentPadding,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    colors: ListItemColors = ListItemDefaults.colors(),
) {
    val context = LocalContext.current
    val formattedSize = remember { Formatter.formatShortFileSize(context, BUNDLED_VAD_SIZE_BYTES) }

    ListItem(
        modifier = modifier,
        enabled = enabled,
        contentPadding = contentPadding,
        colors = colors,
        shapes = shapes,
        supportingContent = { Text(text = stringResource(R.string.stt_addon_bundled_desc, formattedSize)) },
    ) {
        Text(
            text = stringResource(R.string.stt_addon_vad_label),
        )
    }
}

@PreviewLightDark
@Composable
private fun STTAddonOptionCardPreview() = RecorderAppTheme {
    STTAddonOptionCard(
        addon = SettingsPreviewFakes.STT_ADDONS_LIST.first(),
        onDownload = {},
        onOpenDetails = {},
    )
}

@PreviewLightDark
@Composable
private fun BundledVadAddonCardPreview() = RecorderAppTheme {
    BundledVadAddonCard()
}
