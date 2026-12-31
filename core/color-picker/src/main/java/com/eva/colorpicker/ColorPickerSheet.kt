package com.eva.colorpicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.colorpicker.R
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.materialkolor.hct.Hct
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(
    showSheet: Boolean,
    initialColor: Color,
    title: String,
    subtitle: String? = null,
    onDismissRequest: () -> Unit,
    onColorPicked: (Color) -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Expanded, SheetValue.Hidden),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()
    val state = rememberHctPickerState(initialColor)

    if (!showSheet) return

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        ColorPickerContent(
            state = state,
            title = title,
            subtitle = subtitle,
            contentPadding = contentPadding,
            onColorPicked = { color ->
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onColorPicked(color) }
            },
            onDismissRequest = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
            },
        )
    }
}

@Composable
private fun ColorPickerContent(
    state: HctPickerState,
    title: String,
    subtitle: String?,
    onDismissRequest: () -> Unit,
    onColorPicked: (Color) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    Column(
        modifier = modifier.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetTitleBar(
            title = title,
            subtitle = subtitle,
            onDismiss = onDismissRequest,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        shapes = ButtonDefaults.shapes(
                            pressedShape = ButtonDefaults.mediumPressedShape,
                            shape = ButtonDefaults.shape,
                        ),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(R.string.color_picker_cancel))
                    }
                    Button(
                        onClick = { onColorPicked(state.color) },
                        shapes = ButtonDefaults.shapes(
                            pressedShape = ButtonDefaults.mediumPressedShape,
                            shape = ButtonDefaults.shape,
                        ),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.color_picker_done),
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                        )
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
    indicatorShape: Shape = MaterialShapes.Ghostish.toShape(),
) {
    val hct = remember(color) { Hct.fromInt(color.toArgb()) }

    val formattedHex = remember(color) {
        "%06X".format(color.toArgb() and 0xFFFFFF)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = FontStyle.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        append("#")
                    }
                    append(formattedHex)
                },
                color = { color },
                style = MaterialTheme.typography.displayMediumEmphasized,
                fontFamily = LocalAppExternalFonts.current.splineSansMono,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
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

@PreviewLightDark
@Composable
private fun ColorPickerContentPreview() = RecorderAppTheme {
    Surface {
        ColorPickerContent(
            state = rememberHctPickerState(Color.Red),
            title = "Color picker",
            subtitle = null,
            onColorPicked = {},
            onDismissRequest = {},
            contentPadding = PaddingValues(20.dp),
        )
    }
}
