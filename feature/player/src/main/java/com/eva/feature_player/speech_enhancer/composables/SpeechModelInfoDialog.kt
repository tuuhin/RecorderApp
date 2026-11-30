package com.eva.feature_player.speech_enhancer.composables

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_player.speech_enhancer.SpeechModelPreviewFakes
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme

@Composable
internal fun SpeechEnhancerModelInfoDialog(
    modelInfo: SpeechEnhancerModelMetadata?,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showDialog: Boolean = true,
) {
    val context = LocalContext.current

    val formattedFileSize by remember {
        derivedStateOf { Formatter.formatShortFileSize(context, modelInfo?.totalSizeBytes ?: 0) }
    }

    if (!showDialog) return

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
            )
        },
        title = {
            Text(text = modelInfo?.displayName ?: stringResource(id = R.string.speech_enhancement_model_fallback_name))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (modelInfo != null) {
                    Text(
                        text = stringResource(id = R.string.speech_enhancement_model_version, modelInfo.version),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = formattedFileSize,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(id = R.string.speech_enhancement_delete_model_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Text(text = stringResource(id = R.string.speech_enhancement_delete_model))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

@PreviewLightDark
@Composable
private fun SpeechEnhancerModelInfoDialogPreview() = RecorderAppTheme {
    SpeechEnhancerModelInfoDialog(
        modelInfo = SpeechModelPreviewFakes.PREVIEW_MODEL_INFO,
        onDismiss = {},
        onDelete = {},
    )
}
