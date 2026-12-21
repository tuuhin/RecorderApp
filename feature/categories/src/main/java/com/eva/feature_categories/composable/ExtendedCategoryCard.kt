package com.eva.feature_categories.composable

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_categories.CategoriesPreviewFakes
import com.eva.feature_categories.mapper.colorResource
import com.eva.feature_categories.mapper.painter
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_categories.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExtendedCategoryCard(
    category: RecordingCategoryModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
) {

    val interactionSource = remember { MutableInteractionSource() }

    var showDropDown by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val iconBackground = category.categoryColor.colorResource
        ?: MaterialTheme.colorScheme.surfaceVariant


    DeleteCategoryDialog(
        showDialog = showDeleteDialog,
        onDeleteAfterWarn = onDelete,
        onCancel = { showDeleteDialog = false },
    )

    Surface(
        color = color,
        shape = shape,
        contentColor = contentColorFor(color),
        modifier = modifier
            .semantics { role = Role.RadioButton }
            .sharedBoundsWrapper(key = SharedElementTransitionKeys.categoryCardSharedBoundsTransition(category.id)),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = dimensionResource(id = UiR.dimen.card_padding)),
        ) {
            Surface(
                shape = MaterialShapes.Square.toShape(),
                color = iconBackground,
                modifier = Modifier
                    .size(48.dp)
                    .border(
                        width = 2.dp,
                        color = contentColorFor(iconBackground),
                        shape = MaterialShapes.Square.toShape(),
                    ),
            ) {
                Icon(
                    painter = category.categoryType.painter,
                    contentDescription = stringResource(
                        UiR.string.category_icon_category,
                        category.name,
                    ),
                    tint = contentColorFor(iconBackground),
                    modifier = Modifier.padding(8.dp),

                    )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(
                    onClick = { showDropDown = true },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                    shapes = IconButtonDefaults.shapes(
                        shape = IconButtonDefaults.extraSmallRoundShape,
                        pressedShape = IconButtonDefaults.extraSmallPressedShape,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(UiR.string.menu_more_option),
                    )
                }
                DropdownMenu(
                    expanded = showDropDown,
                    shape = MaterialTheme.shapes.medium,
                    onDismissRequest = { showDropDown = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.menu_option_edit)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(UiR.drawable.ic_edit),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onEdit()
                            showDropDown = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.menu_option_delete)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(UiR.drawable.ic_delete),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showDropDown = false
                            showDeleteDialog = true
                        },
                        colors = MenuDefaults.itemColors(
                            leadingIconColor = MaterialTheme.colorScheme.error,
                            textColor = MaterialTheme.colorScheme.error,
                        ),
                    )
                }
            }
        }
    }
}


@PreviewLightDark
@Composable
private fun ExtendedCategoryCardPreview() = RecorderAppTheme {
    ExtendedCategoryCard(
        category = CategoriesPreviewFakes.FAKE_CATEGORY_WITH_COLOR_AND_TYPE,
        onDelete = {},
        onEdit = {},
    )
}
