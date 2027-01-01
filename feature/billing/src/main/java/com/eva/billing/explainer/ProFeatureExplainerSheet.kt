package com.eva.billing.explainer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.billing.domain.models.ProStatus
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.features.billing.R
import com.eva.navigation.ProFeature
import com.eva.designsystem.R as UiR

@Composable
internal fun ProFeatureExplainerSheet(
    feature: ProFeature,
    proStatus: ProStatus,
    onDismissSheet: () -> Unit,
    onNavigateToPaywall: () -> Unit,
    modifier: Modifier = Modifier,
    isBillingAvailable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    val content = feature.explainerContent()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetTitleBar(
            subtitle = content.titleRes,
            title = stringResource(R.string.pro_explainer_subtitle),
            onDismiss = onDismissSheet,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = content.descriptionRes,
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            content.bulletRes.forEachIndexed { index, bullet ->
                ListItem(
                    leadingContent = {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_check_plain),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shapes = ListItemDefaults.segmentedShapes(index, content.bulletRes.size),
                ) {
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        when {
            !isBillingAvailable || proStatus == ProStatus.UNLOCKED -> Unit
            proStatus == ProStatus.LOADING -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularWavyProgressIndicator(modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.pro_paywall_checking),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                )
            }

            else -> {
                Button(
                    onClick = onNavigateToPaywall,
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_pro_mode),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.pro_explainer_unlock),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
                Text(
                    text = stringResource(R.string.pro_paywall_one_time_note),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}


private data class FeatureExplainerContent(
    val titleRes: String,
    val descriptionRes: String,
    val bulletRes: List<String>,
    val iconRes: Painter,
)

@Composable
private fun ProFeature.explainerContent(): FeatureExplainerContent = when (this) {
    ProFeature.APPEARANCE -> FeatureExplainerContent(
        titleRes = stringResource(R.string.pro_explainer_title_appearance),
        descriptionRes = stringResource(R.string.pro_explainer_desc_appearance),
        bulletRes = listOf(
            stringResource(R.string.pro_explainer_bullet_appearance_1),
            stringResource(R.string.pro_explainer_bullet_appearance_2),
            stringResource(R.string.pro_explainer_bullet_appearance_3),
        ),
        iconRes = painterResource(UiR.drawable.ic_paint),
    )

    ProFeature.ARTWORK -> FeatureExplainerContent(
        titleRes = stringResource(R.string.pro_explainer_title_artwork),
        descriptionRes = stringResource(R.string.pro_explainer_desc_artwork),
        bulletRes = listOf(
            stringResource(R.string.pro_explainer_bullet_artwork_1),
            stringResource(R.string.pro_explainer_bullet_artwork_2),
            stringResource(R.string.pro_explainer_bullet_artwork_3),
        ),
        iconRes = painterResource(UiR.drawable.ic_file_image),
    )
}

private class ProFeatureExplainerPreviewParams : CollectionPreviewParameterProvider<ProFeature>(ProFeature.entries)

@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun ProFeatureExplainerSheetPreview(
    @PreviewParameter(ProFeatureExplainerPreviewParams::class)
    feature: ProFeature,
) = RecorderAppTheme {
    Surface(
        color = BottomSheetDefaults.ContainerColor,
        shape = BottomSheetDefaults.ExpandedShape,
    ) {
        ProFeatureExplainerSheet(
            feature = feature,
            proStatus = ProStatus.LOCKED,
            isBillingAvailable = true,
            onDismissSheet = {},
            onNavigateToPaywall = {},
            contentPadding = AppSheetDefaults.ContentPadding,
        )
    }
}
