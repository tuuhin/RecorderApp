package com.eva.feature_recordings.search.composables

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import com.eva.feature_recordings.search.contracts.RecognizeWithSpeechContract
import com.eva.feature_recordings.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchBarTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    onSearch: (String) -> Unit = {},
    onVoiceInput: (List<String>) -> Unit = {},
    colors: TextFieldColors = SearchBarDefaults.inputFieldColors(),
) {
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val onUpdateVoiceInput by rememberUpdatedState(onVoiceInput)

    val launcher = rememberLauncherForActivityResult(
        contract = RecognizeWithSpeechContract(),
        onResult = { result -> onUpdateVoiceInput(result) },
    )

    val hasPermission = remember(resources) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PermissionChecker.PERMISSION_GRANTED
    }

    TextField(
        state = state,
        placeholder = { Text(text = stringResource(R.string.voice_recognizer)) },
        trailingIcon = {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = {
                    PlainTooltip {
                        Text(text = stringResource(R.string.recordings_search_via_mic))
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = { launcher.launch(Unit) },
                    modifier = Modifier.offset(x = (-4).dp),
                    enabled = hasPermission,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MicNone,
                        contentDescription = stringResource(R.string.voice_recognizer),
                    )
                }
            }
        },
        contentPadding = TextFieldDefaults.contentPaddingWithoutLabel(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = 8.dp,
        ),
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = SearchBarDefaults.inputFieldShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = {
            onSearch(state.text.toString())
            focusManager.clearFocus()
        },
        colors = colors.copy(
            unfocusedIndicatorColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTrailingIconColor = MaterialTheme.colorScheme.secondary,
            errorTrailingIconColor = MaterialTheme.colorScheme.secondary,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = modifier
            .focusable()
            .sizeIn(
                minWidth = 360.dp,
                maxWidth = 720.dp,
                minHeight = SearchBarDefaults.InputFieldHeight,
            ),
    )
}
