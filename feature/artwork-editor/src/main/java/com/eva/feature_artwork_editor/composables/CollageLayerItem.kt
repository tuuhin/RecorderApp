package com.eva.feature_artwork_editor.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_artwork_editor.R
import com.eva.feature_artwork_editor.state.ArtWorkCollageItem
import kotlinx.collections.immutable.ImmutableList
import com.eva.designsystem.R as UiR

@Composable
internal fun ArtworkLayersSection(
    photos: ImmutableList<ArtWorkCollageItem>,
    selectedPhotoIndex: Int,
    onAddPhoto: () -> Unit,
    isApplying: Boolean,
    onSelectPhoto: (Int) -> Unit,
    onMoveLayer: (Int, Int) -> Unit,
    onRemoveLayer: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (photos.isNotEmpty()) {
            ListItem(
                supportingContent = {
                    Text(text = stringResource(R.string.artwork_collage_layer_order_hint))
                },
            ) {
                Text(
                    text = stringResource(R.string.artwork_collage_layers),
                )
            }

            photos.indices.reversed().forEach { index ->
                val photo = photos[index]
                val displayIndex = photos.lastIndex - index
                key(photo.id) {
                    CollageLayerItem(
                        index = index,
                        totalLayers = photos.size,
                        isSelected = selectedPhotoIndex == index,
                        isApplying = isApplying,
                        onSelect = { onSelectPhoto(index) },
                        onMoveUp = { onMoveLayer(index, index + 1) },
                        onMoveDown = { onMoveLayer(index, index - 1) },
                        onRemoveLayer = { onRemoveLayer(index) },
                        shapes = ListItemDefaults.segmentedShapes(displayIndex, photos.size),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAddPhoto,
            enabled = !isApplying,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_file_image),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.MediumIconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.MediumIconSpacing))
            Text(
                text = stringResource(R.string.artwork_collage_pick_image),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

@Composable
private fun CollageLayerItem(
    index: Int,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemoveLayer: () -> Unit,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit = {},
    isApplying: Boolean = false,
    isSelected: Boolean = false,
    totalLayers: Int = 1,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {
    ListItem(
        selected = isSelected,
        onClick = onSelect,
        enabled = !isApplying,
        leadingContent = {
            IconButton(
                onClick = onRemoveLayer,
                enabled = !isApplying,
                shapes = IconButtonDefaults.shapes(
                    pressedShape = IconButtonDefaults.smallPressedShape,
                    shape = IconButtonDefaults.standardShape,
                ),
                colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_delete),
                    contentDescription = stringResource(R.string.artwork_collage_delete_photo),
                )
            }
        },
        trailingContent = {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = onMoveUp,
                        enabled = index < totalLayers - 1 && !isApplying,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_keyboard_arrow_up),
                            contentDescription = stringResource(R.string.artwork_collage_move_forward, index + 1),
                        )

                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                        onClick = onMoveDown,
                        enabled = index > 0 && !isApplying,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_keyboard_arrow_down),
                            contentDescription = stringResource(R.string.artwork_collage_move_backward, index + 1),
                        )
                    }
                },
            )
        },
        modifier = modifier,
        colors = ListItemDefaults.colors(containerColor = containerColor),
        shapes = shapes,
    ) {
        Text(text = stringResource(R.string.artwork_collage_photo_number, index + 1))
    }
}

@PreviewLightDark
@Composable
private fun CollageLayerItemPreview() = RecorderAppTheme {
    CollageLayerItem(
        index = 0,
        totalLayers = 2,
        onRemoveLayer = {},
        onMoveUp = {},
        onMoveDown = {},
    )
}
