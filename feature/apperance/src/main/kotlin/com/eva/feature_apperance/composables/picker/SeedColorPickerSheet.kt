package com.eva.feature_apperance.composables.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eva.ui.R
import com.eva.ui.theme.DownloadableFonts
import com.materialkolor.hct.Hct
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeedColorPickerSheet(
    showSheet: Boolean,
    initialColor: Color,
    onDismissRequest: () -> Unit,
    onColorPicked: (Color) -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Expanded, SheetValue.Hidden),
    ),
) {
    val state = rememberHctPickerState(initialColor)

    if (!showSheet) return

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = dimensionResource(R.dimen.sc_padding)),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "picker_header") {
                PickerHeader(color = state.color)
            }
            item(key = "gamut_plane") {
                GamutPlane(
                    state = state,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
            }
            item(key = "hue_tracker") {
                HueTrack(state = state)
            }
            item(key = "channel_tiles") {
                ChannelTiles(state = state)
            }
            item(key = "tonal_stops") {
                ToneStops(state = state)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text(text = stringResource(R.string.appearance_picker_cancel))
                    }
                    Button(onClick = { onColorPicked(state.color) }) {
                        Text(text = stringResource(R.string.appearance_picker_done))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PickerHeader(
    color: Color,
    indicatorShape: Shape = MaterialShapes.Sunny.toShape(),
) {
    val hct = remember(color) { Hct.fromInt(color.toArgb()) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.appearance_picker_title),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = color.toArgb().toHexText(),
                style = MaterialTheme.typography.displayMediumEmphasized,
                fontFamily = DownloadableFonts.SPLINE_SANS_MONO_FONT_FAMILY,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "HCT ${hct.hue.roundToInt()} · ${hct.chroma.roundToInt()} · ${hct.tone.roundToInt()}",
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(
            modifier = Modifier
                .size(48.dp)
                .drawBehind {
                    drawOutline(
                        outline = indicatorShape.createOutline(size, layoutDirection, this),
                        color = color,
                    )
                },
        )
    }
}

internal fun Int.toHexText(): String = "#%06X".format(this and 0xFFFFFF)
