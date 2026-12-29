package com.eva.feature_app_metadata.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_app_metadata.R
import com.eva.feature_app_metadata.composables.MetadataIconTile
import com.eva.feature_app_metadata.viewmodel.PrivacyUiState
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR

@Composable
internal fun PrivacyScreen(
    onOpenAppSettings: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    uiState: PrivacyUiState = PrivacyUiState(),
    onTelemetryConsentChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(R.string.app_metadata_privacy)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.SETTINGS_PRIVACY_SHARED_BOUNDS,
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
                PrivacyHeader()
            }
            if (uiState.isTelemetryAvailable) {
                item {
                    TelemetryConsentItem(
                        enabled = uiState.isTelemetryEnabled,
                        onEnabledChange = onTelemetryConsentChanged,
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.privacy_permissions_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item {
                PermissionsList()
            }
            item {
                Button(
                    onClick = onOpenAppSettings,
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                    shapes = ButtonDefaults.shapes(
                        pressedShape = ButtonDefaults.pressedShape,
                        shape = ButtonDefaults.shape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.privacy_manage_permissions),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
            }
            item {
                Button(
                    onClick = onOpenPrivacyPolicy,
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                    shapes = ButtonDefaults.shapes(
                        pressedShape = ButtonDefaults.pressedShape,
                        shape = ButtonDefaults.shape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_open_link),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.privacy_policy_link),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrivacyHeader(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialShapes.Arch.toShape(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = 2.dp,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_privacy),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(28.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.privacy_headline),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.privacy_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun TelemetryConsentItem(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    ListItem(
        leadingContent = {
            MetadataIconTile {
                Icon(
                    painter = painterResource(R.drawable.ic_public),
                    contentDescription = null,
                )
            }
        },
        supportingContent = { Text(text = stringResource(R.string.privacy_telemetry_desc)) },
        trailingContent = {
            Switch(
                checked = enabled,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.secondary,
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                ),
            )
        },
        checked = enabled,
        onCheckedChange = { isChecked ->
            val feedback = if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            haptics.performHapticFeedback(feedback)
            onEnabledChange(isChecked)
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shapes = ListItemDefaults.shapes(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(R.string.privacy_telemetry_title))
    }
}

@Composable
private fun PermissionsList(modifier: Modifier = Modifier) {

    val permissions = remember {
        listOf(
            PermissionUiModel(
                title = R.string.privacy_permission_microphone_title,
                description = R.string.privacy_permission_microphone_desc,
                icon = R.drawable.ic_mic,
            ),
            PermissionUiModel(
                title = R.string.privacy_permission_notifications_title,
                description = R.string.privacy_permission_notifications_desc,
                icon = R.drawable.ic_notifications,
            ),
            PermissionUiModel(
                title = R.string.privacy_permission_phone_state_title,
                description = R.string.privacy_permission_phone_state_desc,
                icon = R.drawable.ic_phone,
            ),
            PermissionUiModel(
                title = R.string.privacy_permission_location_title,
                description = R.string.privacy_permission_location_desc,
                icon = R.drawable.ic_location_on,
            ),
            PermissionUiModel(
                title = R.string.privacy_permission_audio_title,
                description = R.string.privacy_permission_audio_desc,
                icon = R.drawable.ic_audio_file,
            ),
            PermissionUiModel(
                title = R.string.privacy_permission_internet_title,
                description = R.string.privacy_permission_internet_desc,
                icon = R.drawable.ic_public,
            ),
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        permissions.forEachIndexed { index, permission ->
            ListItem(
                leadingContent = {
                    MetadataIconTile {
                        Icon(
                            painter = painterResource(permission.icon),
                            contentDescription = null,
                        )
                    }
                },
                supportingContent = { Text(text = stringResource(permission.description)) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shapes = ListItemDefaults.segmentedShapes(index, permissions.size),
            ) {
                Text(text = stringResource(permission.title))
            }
        }
    }
}

private data class PermissionUiModel(
    @StringRes val title: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int,
)

@PreviewLightDark
@Composable
private fun PrivacyScreenPreview() = RecorderAppTheme {
    Surface {
        PrivacyScreen(
            onOpenAppSettings = {},
            onOpenPrivacyPolicy = {},
            uiState = PrivacyUiState(
                isTelemetryAvailable = true,
                isTelemetryEnabled = false,
            ),
        )
    }
}
