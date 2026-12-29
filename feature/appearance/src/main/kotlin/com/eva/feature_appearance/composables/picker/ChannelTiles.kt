package com.eva.feature_appearance.composables.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_appearance.R
import kotlin.math.roundToInt

@Composable
internal fun ChannelTiles(
    state: HctPickerState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (channel in HctChannel.entries) {
            ChannelTile(
                label = stringResource(channel.labelRes),
                rangeHint = stringResource(channel.rangeRes),
                value = state.shownOf(channel),
                range = channel.range.start.roundToInt()..channel.range.endInclusive.roundToInt(),
                onValueChange = { state.set(channel, it.toDouble()) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ChannelTile(
    label: String,
    rangeHint: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    // follow the picker while the field is not being typed in
    LaunchedEffect(value, focused) {
        if (!focused && text != value.toString()) text = value.toString()
    }

    val state = rememberTextFieldState()

    OutlinedTextField(
        value = text,
        onValueChange = { typed ->
            val digits = typed.filter(Char::isDigit).take(4)
            text = digits
            digits.toIntOrNull()?.let(onValueChange)
        },
        label = { Text(text = label) },
        supportingText = {
            Text(
                text = rangeHint,
                style = MaterialTheme.typography.labelSmall,
            )
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.onFocusChanged { state ->
            if (focused && !state.isFocused) {
                // normalize whatever was left in the field
                val typed = text.toIntOrNull()
                val fixed = (typed ?: value).coerceIn(range.first, range.last)
                text = fixed.toString()
                onValueChange(fixed)
            }
            focused = state.isFocused
        },
    )
}

internal val HctChannel.labelRes: Int
    get() = when (this) {
        HctChannel.HUE -> R.string.appearance_picker_hue
        HctChannel.CHROMA -> R.string.appearance_picker_chroma
        HctChannel.TONE -> R.string.appearance_picker_tone
    }

private val HctChannel.rangeRes: Int
    get() = when (this) {
        HctChannel.HUE -> R.string.appearance_picker_hue_range
        HctChannel.CHROMA -> R.string.appearance_picker_chroma_range
        HctChannel.TONE -> R.string.appearance_picker_tone_range
    }

@PreviewLightDark
@Composable
private fun ChannelTilesPreview() = RecorderAppTheme {
    val state = rememberHctPickerState(Color(0xFF8DCFC2))
    Column(modifier = Modifier.padding(12.dp)) {
        ChannelTiles(state = state)
    }
}
