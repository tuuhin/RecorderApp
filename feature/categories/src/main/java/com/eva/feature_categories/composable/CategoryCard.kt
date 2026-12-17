package com.eva.feature_categories.composable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_categories.CategoriesPreviewFakes
import com.eva.feature_categories.mapper.colorResource
import com.eva.feature_categories.mapper.painter
import com.eva.designsystem.theme.RecorderAppTheme

@Composable
internal fun CategoryCard(
    category: RecordingCategoryModel,
    onItemClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    borderColor: Color = MaterialTheme.colorScheme.primary,
) {
    val containerColor = category.categoryColor.colorResource
        ?: MaterialTheme.colorScheme.surfaceContainerHigh


    val progress by animateFloatAsState(if (isSelected) 1f else 0f)

    val shape = remember {
        MorphPolygonShape(
            start = PolygonShape.rectangle(CornerRounding.dp(12.dp)),
            end = PolygonShape.rectangle(rounding = CornerRounding.dp(20.dp)),
            progress = { progress },
        )
    }

    Surface(
        onClick = onItemClick,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        modifier = modifier
            .semantics { role = Role.RadioButton }
            .drawWithContent {
                if (isSelected)
                    drawOutline(
                        shape.createOutline(size, layoutDirection, this),
                        color = borderColor,
                        style = Stroke(2.dp.toPx()),
                    )
                drawContent()
            }
            .graphicsLayer {
                clip = true
                this.shape = shape
            },
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = category.categoryType.painter,
                contentDescription = category.name,
                modifier = Modifier
                    .sizeIn(minHeight = 24.dp, minWidth = 24.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                overflow = TextOverflow.Ellipsis,
                maxLines = 2,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CategoryCardPreview() = RecorderAppTheme {
    CategoryCard(
        category = CategoriesPreviewFakes.FAKE_CATEGORY_WITH_COLOR_AND_TYPE,
        onItemClick = {},
        isSelected = true,
        modifier = Modifier.padding(4.dp),
    )
}
