package com.eva.feature_categories.composable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.categories.domain.models.CategoryType
import com.eva.feature_categories.mapper.painter
import com.eva.feature_categories.mapper.toText
import com.eva.ui.theme.RecorderAppTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CategoryTypePicker(
    modifier: Modifier = Modifier,
    selectedCategory: CategoryType = CategoryType.CATEGORY_NONE,
    onSelectionChange: (CategoryType) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(10.dp),
) {

    val allowedType = remember {
        CategoryType.entries.filter { it != CategoryType.CATEGORY_NONE }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(count = 4),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false,
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        itemsIndexed(items = allowedType) { _, type ->
            CategoryTypeSelector(
                categoryType = type,
                selected = type == selectedCategory,
                onSelectionChange = onSelectionChange,
                shape = MaterialShapes.Cookie12Sided.toShape(),
            )
        }
    }
}

@Composable
private fun CategoryTypeSelector(
    categoryType: CategoryType,
    onSelectionChange: (CategoryType) -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    selectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    borderColor: Color = MaterialTheme.colorScheme.primary,
) {

    val color = if (selected) selectedContainerColor else containerColor
    val progress by animateFloatAsState(if (selected) 1f else 0f)

    val morphShape = remember {
        MorphPolygonShape(
            start = PolygonShape.star(
                numPoints = 8,
                innerRadiusRatio = 0.8f,
                outerRounding = CornerRounding.fraction(fraction = 0.3f, smoothing = 0.3f),
            ),
            end = PolygonShape.rectangle(rounding = CornerRounding.dp(12.dp, .2f)),
            progress = { progress },
        )
    }

    Surface(
        onClick = { onSelectionChange(categoryType) },
        color = color,
        contentColor = contentColorFor(color),
        modifier = modifier
            .aspectRatio(1f)
            .drawWithContent {
                if (selected) {
                    drawOutline(
                        shape.createOutline(size, layoutDirection, this),
                        color = borderColor,
                        style = Stroke(2.dp.toPx()),
                    )
                }
                drawContent()
            }
            .graphicsLayer {
                clip = true
                this.shape = morphShape
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = categoryType.painter,
                    contentDescription = categoryType.toText,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = categoryType.toText,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                )
            }
        }
    }

}

@PreviewLightDark
@Composable
private fun CategoryTypePickerPreview() = RecorderAppTheme {
    Surface {
        CategoryTypePicker(
            selectedCategory = CategoryType.CATEGORY_STUDY,
            onSelectionChange = {},
        )
    }
}
