package com.eva.feature_player.speech_enhancer.composables

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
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
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    iconColor: Color = AlertDialogDefaults.iconContentColor,
) {
    if (!showDialog) return


    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = contentColorFor(containerColor),
            tonalElevation = tonalElevation,
            modifier = Modifier.wrapContentSize(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_models),
                    contentDescription = "model Icon",
                    tint = iconColor,
                    modifier = Modifier
                        .size(32.dp)
                        .padding(6.dp),
                )
                Text(
                    text = modelInfo?.displayName
                        ?: stringResource(R.string.speech_enhancement_model_fallback_name),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    modifier = Modifier.padding(12.dp),
                )
                Text(
                    text = stringResource(R.string.speech_enhancement_delete_model_message),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp),
                )

                ModelInfoRow(modelInfo)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }

                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.speech_enhancement_delete_model),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModelInfoRow(
    modelInfo: SpeechEnhancerModelMetadata?,
    modifier: Modifier = Modifier,
) {

    val context = LocalContext.current

    val formattedFileSize = remember(modelInfo?.totalSizeBytes) {
        Formatter.formatShortFileSize(context, modelInfo?.totalSizeBytes ?: 0)
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
        ) {
            Text(
                text = "Version: ${modelInfo?.version ?: 0}",
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmallEmphasized,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
        ) {
            Text(
                text = "Size: $formattedFileSize",
                style = MaterialTheme.typography.bodySmallEmphasized,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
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
