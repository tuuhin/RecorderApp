package com.eva.feature_app_metadata.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_app_metadata.R
import com.eva.feature_app_metadata.composables.MetadataIconTile
import com.eva.feature_app_metadata.composables.MetadataListItem
import com.eva.feature_app_metadata.utils.DeviceInfo
import com.eva.foundation.appinfo.ApplicationInfo
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR

@Composable
internal fun HelpAndFeedbackScreen(
    deviceInfo: DeviceInfo,
    onSendEmail: (includeDeviceInfo: Boolean) -> Unit,
    onReportProblem: (includeDeviceInfo: Boolean) -> Unit,
    onMessageOnX: () -> Unit,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
) {

    val layoutDirection = LocalLayoutDirection.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var includeDeviceInfo by rememberSaveable { mutableStateOf(true) }

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(R.string.app_metadata_help_feedback)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.SETTINGS_HELP_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.help_subtitle),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    MetadataListItem(
                        title = stringResource(R.string.help_email),
                        supporting = ApplicationInfo.SUPPORT_EMAIL,
                        leading = {
                            Icon(
                                painter = painterResource(R.drawable.ic_email),
                                contentDescription = null,
                            )
                        },
                        shapes = ListItemDefaults.segmentedShapes(0, 3),
                        onClick = { onSendEmail(includeDeviceInfo) },
                        trailing = { OpenLinkIcon() },
                    )
                    MetadataListItem(
                        title = stringResource(R.string.help_report_a_problem),
                        leading = {
                            Icon(
                                painter = painterResource(R.drawable.ic_bug_report),
                                contentDescription = null,
                            )
                        },
                        shapes = ListItemDefaults.segmentedShapes(1, 3),
                        onClick = { onReportProblem(includeDeviceInfo) },
                        trailing = { OpenLinkIcon() },
                    )
                    MetadataListItem(
                        title = stringResource(R.string.help_x),
                        supporting = ApplicationInfo.PROJECT_AUTHOR_X_HANDLE,
                        leading = {
                            Icon(
                                painter = painterResource(R.drawable.ic_x_logo),
                                contentDescription = null,
                            )
                        },
                        shapes = ListItemDefaults.segmentedShapes(2, 3),
                        onClick = onMessageOnX,
                        trailing = { OpenLinkIcon() },
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.help_when_you_ask),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item {
                DeviceInfoListItem(
                    checked = includeDeviceInfo,
                    onCheckedChange = { includeDeviceInfo = it },
                    summary = stringResource(
                        R.string.help_device_info_summary,
                        deviceInfo.model,
                        deviceInfo.manufacturer,
                        deviceInfo.androidVersion,
                        deviceInfo.appVersion,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DeviceInfoListItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    summary: String,
    modifier: Modifier = Modifier,
) {
    ListItem(
        leadingContent = {
            MetadataIconTile {
                Icon(
                    painter = painterResource(R.drawable.ic_phone_android),
                    contentDescription = null,
                )
            }
        },
        supportingContent = {
            Text(text = summary)
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shapes = ListItemDefaults.segmentedShapes(0, 1),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(R.string.help_include_device_info))
    }
}

@Composable
private fun OpenLinkIcon() {
    Icon(
        painter = painterResource(R.drawable.ic_open_link),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
    )
}

@PreviewLightDark
@Composable
private fun HelpAndFeedbackScreenPreview() = RecorderAppTheme {
    Surface {
        HelpAndFeedbackScreen(
            deviceInfo = DeviceInfo(
                model = "SM",
                manufacturer = "Samsung",
                androidVersion = "13",
                appVersion = "1.6.0-beta01",
            ),
            onSendEmail = {},
            onReportProblem = {},
            onMessageOnX = {},
        )
    }
}
