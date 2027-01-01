package com.eva.billing.composables

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.features.billing.R
import com.eva.designsystem.R as UiR

@Composable
internal fun ProFeatureList(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    Column(
        modifier = modifier
            .padding(contentPadding)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        ProFeatureRow(
            icon = UiR.drawable.ic_file_image,
            title = stringResource(R.string.pro_paywall_feature_artwork_title),
            description = stringResource(R.string.pro_paywall_feature_artwork_desc),
            shapes = ListItemDefaults.segmentedShapes(0, 2),
        )
        ProFeatureRow(
            icon = UiR.drawable.ic_paint,
            title = stringResource(R.string.pro_paywall_feature_themes_title),
            description = stringResource(R.string.pro_paywall_feature_themes_desc),
            shapes = ListItemDefaults.segmentedShapes(1, 2),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProFeatureRow(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {
    ListItem(
        supportingContent = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
            )
        },
        leadingContent = {
            Surface(
                shape = MaterialShapes.Square.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp),
                )
            }
        },
        modifier = modifier,
        shapes = shapes,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
    }
}

@PreviewLightDark
@Composable
private fun ProFeatureListPreview() = RecorderAppTheme {
    Surface {
        ProFeatureList(contentPadding = PaddingValues(20.dp))
    }
}
