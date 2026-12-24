package com.eva.feature_apperance.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.theme.UIPaletteStyle
import com.eva.feature_apperance.R
import com.eva.feature_apperance.models.AppSeedColors
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@Composable
internal fun PaletteStyleListItem(
    style: UIPaletteStyle,
    seedColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    colors: ListItemColors = ListItemDefaults.colors(),
) {
    ListItem(
        supportingContent = { Text(text = style.labelString) },
        trailingContent = {
            PalettePreviewStrip(style = style, seedColor = seedColor, isDark = isDark)
        },
        leadingContent = {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = modifier,
        onClick = onClick,
        shapes = shapes,
        colors = colors,
    ) {
        Text(text = stringResource(R.string.appearance_palette_style_title))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PaletteStyleSheet(
    isVisible: Boolean,
    selectedStyle: UIPaletteStyle,
    seedColor: Color,
    isDark: Boolean,
    onStyleSelected: (UIPaletteStyle) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()

    if (!isVisible) return

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheetTitleBar(
                title = stringResource(R.string.appearance_palette_style_picker_title),
                subtitle = stringResource(R.string.appearance_palette_style_desc),
                onDismiss = {
                    scope.launch { sheetState.hide() }
                        .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(items = UIPaletteStyle.entries) { idx, style ->
                    ListItem(
                        checked = style == selectedStyle,
                        onCheckedChange = {
                            scope.launch { sheetState.hide() }
                                .invokeOnCompletion { if (!sheetState.isVisible) onStyleSelected(style) }
                        },
                        leadingContent = {
                            AnimatedVisibility(
                                visible = style == selectedStyle,
                                enter = scaleIn(), exit = scaleOut(),
                            ) {
                                Icon(
                                    painter = painterResource(UiR.drawable.ic_check_plain),
                                    contentDescription = null,
                                )
                            }
                        },
                        trailingContent = {
                            PalettePreviewStrip(
                                style = style,
                                seedColor = seedColor,
                                isDark = isDark,
                                itemWidth = 16.dp,
                                itemHeight = 24.dp,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shapes = ListItemDefaults.segmentedShapes(idx, UIPaletteStyle.entries.size),
                    ) {
                        Text(text = style.labelString)
                    }
                }
            }
        }
    }
}

internal val UIPaletteStyle.labelString: String
    @Composable
    get() = when (this) {
        UIPaletteStyle.TONAL_SPOT -> stringResource(R.string.appearance_palette_style_tonal_spot)
        UIPaletteStyle.VIBRANT -> stringResource(R.string.appearance_palette_style_vibrant)
        UIPaletteStyle.EXPRESSIVE -> stringResource(R.string.appearance_palette_style_expressive)
        UIPaletteStyle.FIDELITY -> stringResource(R.string.appearance_palette_style_fidelity)
        UIPaletteStyle.CONTENT -> stringResource(R.string.appearance_palette_style_content)
        UIPaletteStyle.RAINBOW -> stringResource(R.string.appearance_palette_style_rainbow)
        UIPaletteStyle.FRUIT_SALAD -> stringResource(R.string.appearance_palette_style_fruit_salad)
        UIPaletteStyle.MONOCHROME -> stringResource(R.string.appearance_palette_style_monochrome)
    }

@PreviewLightDark
@Composable
private fun PaletteStyleListItemPreview() = RecorderAppTheme {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(12.dp),
    ) {
        PaletteStyleListItem(
            style = UIPaletteStyle.EXPRESSIVE,
            seedColor = AppSeedColors.teal,
            isDark = false,
            onClick = {},
        )
        PaletteStyleListItem(
            style = UIPaletteStyle.MONOCHROME,
            seedColor = AppSeedColors.lavender,
            isDark = true,
            onClick = {},
        )
    }
}
