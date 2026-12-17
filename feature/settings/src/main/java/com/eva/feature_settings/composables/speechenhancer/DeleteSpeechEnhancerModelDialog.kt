package com.eva.feature_settings.composables.speechenhancer

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.eva.designsystem.R as UiR
import com.eva.feature_settings.R

@Composable
internal fun DeleteSpeechEnhancerModelDialog(
    showDialog: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!showDialog) return

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(text = stringResource(R.string.speech_enhancement_delete_model))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = stringResource(UiR.string.action_cancel))
            }
        },
        icon = {
            Icon(
                painter = painterResource(UiR.drawable.ic_delete),
                contentDescription = null,
            )
        },
        title = { Text(text = stringResource(R.string.speech_enhancement_delete_model)) },
        text = { Text(text = stringResource(R.string.speech_enhancement_delete_model_message)) },
        modifier = modifier,
    )
}
