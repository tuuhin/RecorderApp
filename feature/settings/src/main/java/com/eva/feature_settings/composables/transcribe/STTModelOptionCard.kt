package com.eva.feature_settings.composables.transcribe

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.transcribe_models.domain.models.STTModelState

@Composable
internal fun STTModelOptionCard(
    sttModel: SpeechToTextUIModel,
    onDownload: () -> Unit,
    onOpenDetails: () -> Unit,
    onSelect: () -> Unit,
    onUnSelect: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    contentPadding: PaddingValues = ListItemDefaults.ContentPadding,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    colors: ListItemColors = ListItemDefaults.colors(),
) {
    val context = LocalContext.current

    val formattedSize = remember(sttModel.model.archiveSize) {
        Formatter.formatShortFileSize(context, sttModel.model.archiveSize)
    }

    val isDownloaded = sttModel.model.state == STTModelState.DOWNLOADED && !sttModel.isDownloading

    ListItem(
        selected = isSelected,
        onClick = {
            if (isDownloaded) {
                if (isSelected) onUnSelect() else onSelect()
            } else {
                onOpenDetails()
            }
        },
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        shapes = shapes,
        contentPadding = contentPadding,
        leadingContent = {
            RadioButton(
                selected = isSelected,
                onClick = null,
                enabled = enabled && isDownloaded,
            )
        },
        supportingContent = {
            STTModelCardDescription(
                locale = sttModel.model.locale,
                formattedSize = formattedSize,
                enabled = enabled,
                modifier = Modifier.height(IntrinsicSize.Min),
            )
        },
        trailingContent = {
            STTModelCardControllerButton(
                uiModel = sttModel,
                onDownload = onDownload,
                onOpenDetails = onOpenDetails,
                downloadContentDescription = "Download model",
                detailsContentDescription = "Model details",
                enabled = enabled,
            )
        },
    ) {
        Text(
            text = sttModel.model.displayName,
            style = MaterialTheme.typography.titleMedium,
        )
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
        onOpenDetails = { },
        onSelect = {},
        onUnSelect = {},
    )
}
