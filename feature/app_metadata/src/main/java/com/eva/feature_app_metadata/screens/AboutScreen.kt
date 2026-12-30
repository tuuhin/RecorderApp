package com.eva.feature_app_metadata.screens

import android.os.Build
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_app_metadata.R
import com.eva.feature_app_metadata.composables.DeveloperCard
import com.eva.feature_app_metadata.composables.MetadataListItem
import com.eva.feature_app_metadata.composables.WaveformBackdrop
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.designsystem.R as UiR

@Composable
internal fun AboutScreen(
    versionName: String,
    onShareApp: () -> Unit,
    onNavigateToChangelog: () -> Unit,
    onNavigateToHelpAndFeedback: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGithub: () -> Unit = {},
    onOpenX: () -> Unit = {},
    onOpenSponsorURL: () -> Unit = {},
    navigation: @Composable () -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(R.string.app_metadata_about_title)) },
                modifier = modifier,
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.SETTINGS_ABOUT_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            WaveformBackdrop(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                barWidth = 10.dp,
                barGap = 10.dp,
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                            Modifier.blur(18.dp, BlurredEdgeTreatment.Unbounded)
                        else Modifier.alpha(.35f),
                    ),
            )
            AboutScreenContent(
                versionName = versionName,
                onShareApp = onShareApp,
                onNavigateToChangelog = onNavigateToChangelog,
                onNavigateToHelpAndFeedback = onNavigateToHelpAndFeedback,
                onNavigateToPrivacy = onNavigateToPrivacy,
                onNavigateToLicenses = onNavigateToLicenses,
                onOpenGithub = onOpenGithub,
                onOpenX = onOpenX,
                onOpenSponsorURL = onOpenSponsorURL,
                contentPadding = PaddingValues(
                    start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                    end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                    top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                    bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                ),
            )
        }

    }
}

@Composable
private fun AboutScreenContent(
    versionName: String,
    onShareApp: () -> Unit,
    onNavigateToChangelog: () -> Unit,
    onNavigateToHelpAndFeedback: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    onOpenGithub: () -> Unit,
    onOpenX: () -> Unit,
    onOpenSponsorURL: () -> Unit,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            AboutHeader(
                versionName = versionName,
                onVersionClick = onNavigateToChangelog,
                modifier = Modifier.fillMaxSize(.9f),
            )
        }
        item {
            Button(
                onClick = onShareApp,
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                shapes = ButtonDefaults.shapes(
                    pressedShape = ButtonDefaults.pressedShape,
                    shape = ButtonDefaults.shape,
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(R.string.app_metadata_share_app),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                MetadataListItem(
                    title = stringResource(R.string.app_metadata_help_feedback),
                    leading = {
                        Icon(
                            painter = painterResource(R.drawable.ic_feedback),
                            contentDescription = null,
                        )
                    },
                    shapes = ListItemDefaults.segmentedShapes(0, 4),
                    onClick = onNavigateToHelpAndFeedback,
                    modifier = Modifier.sharedBoundsWrapper(
                        key = SharedElementTransitionKeys.SETTINGS_HELP_SHARED_BOUNDS,
                        placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    ),
                )
                MetadataListItem(
                    title = stringResource(R.string.app_metadata_privacy),
                    leading = {
                        Icon(
                            painter = painterResource(R.drawable.ic_privacy),
                            contentDescription = null,
                        )
                    },
                    shapes = ListItemDefaults.segmentedShapes(1, 4),
                    onClick = onNavigateToPrivacy,
                    modifier = Modifier.sharedBoundsWrapper(
                        key = SharedElementTransitionKeys.SETTINGS_PRIVACY_SHARED_BOUNDS,
                        placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    ),
                )
                MetadataListItem(
                    title = stringResource(R.string.app_metadata_sponsors),
                    leading = {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_github_sponsors),
                            contentDescription = null,
                        )
                    },
                    shapes = ListItemDefaults.segmentedShapes(2, 4),
                    onClick = onOpenSponsorURL,
                )
                MetadataListItem(
                    title = stringResource(R.string.app_metadata_licenses_credits),
                    leading = {
                        Icon(
                            painter = painterResource(R.drawable.ic_description),
                            contentDescription = null,
                        )
                    },
                    shapes = ListItemDefaults.segmentedShapes(3, 4),
                    onClick = onNavigateToLicenses,
                    modifier = Modifier
                        .sharedBoundsWrapper(
                            key = SharedElementTransitionKeys.SETTINGS_LICENSES_SHARED_BOUNDS,
                            placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        ),
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(20.dp))
            DeveloperCard(
                onOpenGithub = onOpenGithub,
                onOpenX = onOpenX,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutHeader(
    versionName: String,
    onVersionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {

        Surface(
            shape = MaterialShapes.Sunny.toShape(),
            color = MaterialTheme.colorScheme.inversePrimary,
            modifier = Modifier.size(80.dp),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_launcher_foreground),
                contentDescription = stringResource(UiR.string.app_name),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(8.dp),
            )
        }
        Surface(
            onClick = onVersionClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier
                .sharedBoundsWrapper(SharedElementTransitionKeys.ABOUT_CHANGELOG_SHARED_BOUNDS),
        ) {
            Text(
                text = stringResource(R.string.app_metadata_version_format, versionName),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = LocalAppExternalFonts.current.splineSansMono,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(UiR.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.app_metadata_tagline),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}


@PreviewLightDark
@Composable
private fun AboutScreenPreview() = RecorderAppTheme {

    AboutScreen(
        versionName = "1.6.0-beta01",
        onShareApp = {},
        onNavigateToChangelog = {},
        onNavigateToHelpAndFeedback = {},
        onNavigateToPrivacy = {},
        onNavigateToLicenses = {},
    )

}
