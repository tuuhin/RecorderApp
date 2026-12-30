package com.eva.feature_settings.composables.transcribe

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.composables.SettingsItemTitle
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.transcribe_models.domain.models.STTModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import com.eva.designsystem.R as UiR

@Composable
internal fun VoskLegacyModelsSection(
    legacyModels: ImmutableList<SpeechToTextUIModel>,
    onDelete: (STTModel) -> Unit,
    onRemoveAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        SettingsItemTitle(
            title = stringResource(R.string.stt_legacy_section_title),
            text = stringResource(R.string.stt_legacy_section_warning),
            titleStyle = MaterialTheme.typography.titleMedium,
            titleColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 6.dp),
        )

        legacyModels.forEachIndexed { i, legacyModel ->
            val formattedSize = remember(legacyModel.model) {
                Formatter.formatShortFileSize(context, legacyModel.model.archiveSize)
            }

            ListItem(
                supportingContent = {
                    Text(text = stringResource(R.string.speech_enhancement_model_size_chip, formattedSize))
                },
                trailingContent = {
                    IconButton(
                        onClick = { onDelete(legacyModel.model) },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_delete),
                            contentDescription = "Delete model",
                            modifier = Modifier.size(IconButtonDefaults.smallIconSize),
                        )
                    }
                },
                colors = ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shapes = ListItemDefaults.segmentedShapes(i, legacyModels.size),
            ) {
                Text(
                    text = legacyModel.model.displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        if (legacyModels.isNotEmpty()) {
            TextButton(
                onClick = onRemoveAll,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(text = stringResource(R.string.stt_legacy_remove_all))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun VoskLegacyModelsSectionPreview() = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        VoskLegacyModelsSection(
            legacyModels = SettingsPreviewFakes.STT_LEGACY_MODELS_LIST.toImmutableList(),
            onDelete = {},
            onRemoveAll = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        )
    }
}
