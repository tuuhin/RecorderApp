package com.eva.feature_app_metadata.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_app_metadata.R
import com.eva.feature_app_metadata.utils.AppIntentActions
import com.eva.feature_app_metadata.utils.AppIntentLauncherContract
import com.eva.feature_app_metadata.utils.AppIntentRequest
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import com.eva.designsystem.R as UiR

@Composable
internal fun LicensesScreen(
    libraries: Libs?,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val launcher = rememberLauncherForActivityResult(AppIntentLauncherContract()) { }
    val libraryCount = libraries?.libraries?.size ?: 0

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(stringResource(R.string.app_metadata_licenses_credits)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.SETTINGS_LICENSES_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        LibrariesContainer(
            libraries = libraries,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
            ),
            header = { creditsHeader() },
            detailMode = LibraryDetailMode.None,
            libraryRow = { index, library, _, _, _ ->
                val licenses = library.licenses
                    .map { license -> license.spdxId ?: license.name }
                    .distinct()
                    .joinToString(separator = ", ")

                key(library.artifactId) {
                    ListItem(
                        supportingContent = if (licenses.isNotBlank()) {
                            {
                                Text(
                                    text = licenses,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            null
                        },
                        trailingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_open_link),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        shapes = ListItemDefaults.segmentedShapes(index, libraryCount),
                        onClick = {
                            val url = library.website ?: library.scm?.url
                            if (!url.isNullOrBlank()) {
                                launcher.launch(
                                    AppIntentRequest(
                                        action = AppIntentActions.OPEN_URL,
                                        link = url,
                                    ),
                                )
                            }
                        },
                        modifier = modifier
                            .fillMaxWidth()
                            .padding(bottom = if (index < libraryCount - 1) ListItemDefaults.SegmentedGap else 0.dp),
                    ) {
                        Text(
                            text = library.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
        )
    }
}

private fun LazyListScope.creditsHeader() = item {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.licenses_intro),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.licenses_credits_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            ListItem(
                shapes = ListItemDefaults.segmentedShapes(0, 2),
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                supportingContent = { Text(text = stringResource(R.string.licenses_credits_speech_models_desc)) },
            ) {
                Text(text = stringResource(R.string.licenses_credits_speech_models))
            }
            ListItem(
                shapes = ListItemDefaults.segmentedShapes(1, 2),
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                supportingContent = { Text(stringResource(R.string.licenses_credits_inference_desc)) },
            ) {
                Text(text = stringResource(R.string.licenses_credits_inference))
            }
        }

        Text(
            text = stringResource(R.string.licenses_open_source_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun previewLibrary(
    uniqueId: String,
    name: String,
    version: String,
    license: String,
) = Library(
    uniqueId = uniqueId,
    artifactVersion = version,
    name = name,
    description = null,
    website = "https://example.com/$uniqueId",
    developers = emptyList(),
    organization = null,
    scm = null,
    licenses = setOf(
        License(
            name = license,
            url = null,
            spdxId = license,
            hash = uniqueId,
        ),
    ),
)

private val PREVIEW_LIBRARIES = Libs(
    libraries = listOf(
        previewLibrary("androidx.compose.ui", "Compose UI", "1.9.0", "Apache-2.0"),
        previewLibrary("sherpa-onnx", "sherpa-onnx", "2.0.3", "Apache-2.0"),
        previewLibrary("flac", "FLAC", "1.5.0", "BSD-3-Clause"),
    ),
    licenses = emptySet(),
)

@PreviewLightDark
@Composable
private fun LicensesScreenPreview() = RecorderAppTheme {
    Surface {
        LicensesScreen(libraries = PREVIEW_LIBRARIES)
    }
}
