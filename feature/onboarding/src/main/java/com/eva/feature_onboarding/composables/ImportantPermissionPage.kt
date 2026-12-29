package com.eva.feature_onboarding.composables

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_onboarding.R
import com.eva.feature_onboarding.state.OnboardingPermission
import com.eva.feature_onboarding.utils.canRequestPermissionAgain
import com.eva.feature_onboarding.utils.evaluateMissingPermission
import com.eva.feature_onboarding.utils.hasNotificationPermission
import com.eva.feature_onboarding.utils.hasReadAudioPermission
import com.eva.feature_onboarding.utils.hasRecordAudioPermission
import com.eva.feature_onboarding.utils.openAppSettings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ImportantPermissionsPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onPermissionRequested: (Set<OnboardingPermission>) -> Unit = {},
    onPermissionResult: (OnboardingPermission, Boolean) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current

    var hasNotificationPermission by remember { mutableStateOf(context.hasNotificationPermission) }
    var hasMicPermission by remember { mutableStateOf(context.hasRecordAudioPermission) }
    var hasMediaReadPermission by remember { mutableStateOf(context.hasReadAudioPermission) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    val permissionsGranted = hasMicPermission && hasNotificationPermission && hasMediaReadPermission
    val permanentlyDenied = remember(
        permissionDenied,
        hasMicPermission,
        hasNotificationPermission,
        hasMediaReadPermission,
    ) {
        permissionDenied &&
            context.evaluateMissingPermission.none { context.canRequestPermissionAgain(it) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasMicPermission = context.hasRecordAudioPermission
        hasNotificationPermission = context.hasNotificationPermission
        hasMediaReadPermission = context.hasReadAudioPermission
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { result ->
            if (result.containsKey(Manifest.permission.RECORD_AUDIO)) {
                val isGranted = result[Manifest.permission.RECORD_AUDIO] == true
                hasMicPermission = isGranted
                onPermissionResult(OnboardingPermission.MICROPHONE, isGranted)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (result.containsKey(Manifest.permission.POST_NOTIFICATIONS)) {
                    val isGranted = result[Manifest.permission.POST_NOTIFICATIONS] == true
                    hasNotificationPermission = isGranted
                    onPermissionResult(OnboardingPermission.NOTIFICATION, isGranted)
                }
                if (result.containsKey(Manifest.permission.READ_MEDIA_AUDIO)) {
                    val isGranted = result[Manifest.permission.READ_MEDIA_AUDIO] == true
                    hasMediaReadPermission = isGranted
                    onPermissionResult(OnboardingPermission.MEDIA_READ, isGranted)
                }
            } else if (result.containsKey(Manifest.permission.READ_EXTERNAL_STORAGE)) {
                val isGranted = result[Manifest.permission.READ_EXTERNAL_STORAGE] == true
                hasMediaReadPermission = isGranted
                onPermissionResult(OnboardingPermission.MEDIA_READ, isGranted)
            }
            permissionDenied = result.values.any { granted -> !granted }
        },
    )

    val permissionsList = remember(
        hasMicPermission,
        hasNotificationPermission,
        hasMediaReadPermission,
    ) {
        persistentListOf(
            RequiredPermissions.Microphone(hasMicPermission),
            RequiredPermissions.MediaMusic(hasMediaReadPermission),
            RequiredPermissions.Notification(hasNotificationPermission),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(
                start = dimensionResource(UiR.dimen.sc_padding),
                end = dimensionResource(UiR.dimen.sc_padding),
            ),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialShapes.SoftBurst.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_illus_permissions),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(48.dp),
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.onboarding_page_title_permissions),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_page_title_permissions_text),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(30.dp))
            PermissionsSelector(permissions = permissionsList)
            Spacer(modifier = Modifier.height(24.dp))
            RequestPermissionsCTA(
                permissionsGranted = permissionsGranted,
                permanentlyDenied = permanentlyDenied,
                onRequestPermissions = {
                    val missingPermissions = context.evaluateMissingPermission
                    val requestedPermissions = buildSet {
                        if (Manifest.permission.RECORD_AUDIO in missingPermissions)
                            add(OnboardingPermission.MICROPHONE)
                        if (Manifest.permission.POST_NOTIFICATIONS in missingPermissions)
                            add(OnboardingPermission.NOTIFICATION)
                        if (Manifest.permission.READ_MEDIA_AUDIO in missingPermissions ||
                            Manifest.permission.READ_EXTERNAL_STORAGE in missingPermissions
                        ) add(OnboardingPermission.MEDIA_READ)
                    }
                    onPermissionRequested(requestedPermissions)
                    launcher.launch(missingPermissions)
                },
                onOpenSettings = { context.openAppSettings() },
            )
        }
    }
}

@Composable
internal fun RequestPermissionsCTA(
    permissionsGranted: Boolean,
    permanentlyDenied: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = permissionsGranted,
        label = "PermissionStatus",
        modifier = modifier,
    ) { isGranted ->
        when {
            isGranted -> Text(
                text = stringResource(R.string.onboarding_page_permission_all_granted),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.secondary,
            )

            permanentlyDenied -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.onboarding_page_permission_denied_text),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenSettings,
                    shapes = ButtonDefaults.shapes(
                        pressedShape = ButtonDefaults.pressedShape,
                        shape = ButtonDefaults.shape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                    modifier = Modifier.widthIn(min = 240.dp),
                ) {
                    Text(
                        text = stringResource(UiR.string.action_open_settings),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
            }

            else -> Button(
                onClick = onRequestPermissions,
                shapes = ButtonDefaults.shapes(
                    pressedShape = ButtonDefaults.pressedShape,
                    shape = ButtonDefaults.shape,
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier.widthIn(min = 240.dp),
            ) {
                Text(
                    text = stringResource(UiR.string.allow_permissions),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
    }
}

@Composable
internal fun PermissionsSelector(
    permissions: ImmutableList<RequiredPermissions>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        permissions.forEachIndexed { index, permission ->
            SegmentedListItem(
                modifier = Modifier.fillMaxWidth(),
                shapes = ListItemDefaults.segmentedShapes(
                    index = index,
                    count = permissions.size,
                ),
                content = { Text(text = permission.title) },
                supportingContent = { Text(text = permission.description) },
                leadingContent = {
                    Icon(
                        painter = permission.icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                },
                trailingContent = {
                    AnimatedVisibility(permission.isGranted) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_check_plain),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        }
    }
}

internal sealed class RequiredPermissions(
    open val isGranted: Boolean = false,
) {
    val title: String
        @Composable
        get() = when (this) {
            is Microphone -> stringResource(R.string.onboarding_page_permission_mic)
            is Notification -> stringResource(R.string.onboarding_page_permission_notification)
            is MediaMusic -> stringResource(R.string.onboarding_page_permission_media)
        }

    val description: String
        @Composable
        get() = when (this) {
            is Microphone -> stringResource(R.string.onboarding_page_permission_mic_desc)
            is Notification -> stringResource(R.string.onboarding_page_permission_notification_desc)
            is MediaMusic -> stringResource(R.string.onboarding_page_permission_media_desc)
        }

    val icon: Painter
        @Composable
        get() = when (this) {
            is Microphone -> painterResource(UiR.drawable.ic_microphone)
            is Notification -> painterResource(R.drawable.ic_bell)
            is MediaMusic -> painterResource(R.drawable.ic_music_note)
        }

    data class Microphone(override val isGranted: Boolean) : RequiredPermissions()
    data class Notification(override val isGranted: Boolean) : RequiredPermissions()
    data class MediaMusic(override val isGranted: Boolean) : RequiredPermissions()
}

@PreviewLightDark
@Composable
private fun ImportantPermissionsPagePreview() = RecorderAppTheme {
    Surface {
        ImportantPermissionsPage(contentPadding = PaddingValues(12.dp))
    }
}
