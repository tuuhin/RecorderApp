package com.eva.billing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.features.billing.R
import com.eva.navigation.ProFeature
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProFeatureLockedScreen(
    feature: ProFeature,
    title: String,
    onNavigateToPaywall: () -> Unit,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val content = feature.lockedContent()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { scPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding_secondary),
                    end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding_secondary),
                    top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding),
                    bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_lock),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(20.dp)
                        .size(40.dp),
                )
            }
            Spacer(modifier = Modifier.size(20.dp))
            Text(
                text = content.title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = content.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onNavigateToPaywall,
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                modifier = Modifier.fillMaxWidth(.75f),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_pro_mode),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(R.string.pro_paywall_unlock_button),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
    }
}

private data class LockedFeatureContent(
    val title: String,
    val message: String,
)

@Composable
private fun ProFeature.lockedContent(): LockedFeatureContent = when (this) {
    ProFeature.APPEARANCE -> LockedFeatureContent(
        title = stringResource(R.string.pro_explainer_title_appearance),
        message = stringResource(R.string.pro_explainer_desc_appearance),
    )

    ProFeature.ARTWORK -> LockedFeatureContent(
        title = stringResource(R.string.pro_explainer_title_artwork),
        message = stringResource(R.string.pro_explainer_desc_artwork),
    )
}

private class ProFeatureLockedPreviewParams : CollectionPreviewParameterProvider<ProFeature>(ProFeature.entries)

@Preview
@Composable
private fun ProFeatureLockedScreenPreview(
    @PreviewParameter(ProFeatureLockedPreviewParams::class)
    feature: ProFeature,
) = RecorderAppTheme {
    ProFeatureLockedScreen(
        feature = feature,
        title = feature.name,
        onNavigateToPaywall = {},
        navigation = {},
    )
}
