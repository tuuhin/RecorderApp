package com.eva.feature_settings.composables.speechenhancer

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechEnhancerSettingsUIModel
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SpeechEnhancerModelCard(
    uiModel: SpeechEnhancerSettingsUIModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val sizeText by remember(uiModel.modelInfo) {
        val size = uiModel.modelInfo?.totalSizeBytes ?: 0
        derivedStateOf { Formatter.formatShortFileSize(context, size) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(all = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialShapes.Bun.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_models),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = uiModel.modelInfo?.displayName
                        ?: stringResource(id = R.string.speech_enhancement_model_fallback_name),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.speech_enhancement_model_version_chip,
                            uiModel.modelInfo?.version ?: "?",
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.speech_enhancement_model_size_chip, sizeText),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                uiModel.isModelReady -> Icon(
                    painter = painterResource(R.drawable.ic_checked_batch),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )

                !uiModel.isDownloadInProgress -> Icon(
                    painter = painterResource(R.drawable.ic_download_rounded),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SpeechEnhancerModelCardPreview() = RecorderAppTheme {
    Surface {
        SpeechEnhancerModelCard(
            uiModel = SpeechEnhancerSettingsUIModel(
                modelStatus = SpeechModelInstalledState.VALID,
                modelInfo = SettingsPreviewFakes.SPEECH_ENHANCER_MODEL_INFO,
            ),
            modifier = Modifier.padding(20.dp),
        )
    }
}
