package com.eva.feature_app_metadata.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_app_metadata.R
import com.eva.feature_app_metadata.composables.rememberAppVersionName
import com.eva.feature_app_metadata.models.ChangelogEntry
import com.eva.feature_app_metadata.models.ChangelogInfo
import com.eva.feature_app_metadata.models.ChangelogUIModel
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR

@Composable
internal fun ChangelogScreen(
    modifier: Modifier = Modifier,
    model: ChangelogUIModel = ChangelogInfo.currentData,
    navigation: @Composable () -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val packageInfo = rememberAppVersionName()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_metadata_changelog_title)) },
                subtitle = { Text("Version $packageInfo") },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.SETTINGS_CHANGELOG_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .sharedBoundsWrapper(key = SharedElementTransitionKeys.ABOUT_CHANGELOG_SHARED_BOUNDS),
            contentPadding = PaddingValues(
                start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            if (model.new.isNotEmpty()) {
                item {
                    Text(
                        text = "Whats New",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                itemsIndexed(model.new, key = { _, entry -> entry.id }) { idx, item ->
                    ChangelogEntryCard(
                        entry = item,
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ListItemDefaults.segmentedShapes(idx, model.new.size),
                    )
                }
            }
            if (model.previous.isNotEmpty()) {
                item {
                    Text(
                        text = "Whats New",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                itemsIndexed(model.previous, key = { _, entry -> entry.id }) { idx, item ->
                    ChangelogEntryCard(
                        entry = item,
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ListItemDefaults.segmentedShapes(idx, model.new.size),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChangelogEntryCard(
    entry: ChangelogEntry,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {
    ListItem(
        supportingContent = { Text(entry.text) },
        leadingContent = {
            AnimatedVisibility(entry.icon == null) {
                if (entry.icon != null) {
                    Icon(painter = entry.icon, contentDescription = null)
                }
            }
        },
        shapes = shapes, colors = ListItemDefaults.colors(containerColor = containerColor),
        modifier = modifier,
    ) {
        Text(entry.title)
    }
}

@PreviewLightDark
@Composable
private fun ChangelogScreenPreview() = RecorderAppTheme {
    Surface {
        ChangelogScreen()
    }
}
