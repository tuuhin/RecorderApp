@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.eva.feature_settings.composables.others

import android.os.Build
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.billing.domain.models.ProStatus
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.composables.KeyboardArrowRightMirrorIcon
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.inapp_language.AppLanguage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR
import com.eva.features.billing.R as ProR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreSettingsTabContent(
    onNavigateToTranscription: () -> Unit,
    onNavigateToSpeechEnhancement: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToChangelog: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPro: () -> Unit = {},
    isBillingAvailable: Boolean = false,
    proStatus: ProStatus = ProStatus.UNLOCKED,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    appLanguages: ImmutableList<AppLanguage> = persistentListOf(),
    selectedLanguageTag: String? = null,
    onLanguageSelected: (String?) -> Unit = {},
) {
    val listColors = ListItemDefaults.colors(containerColor = containerColor)

    val currentLanguageLabel = selectedLanguageTag
        ?.let { tag -> appLanguages.firstOrNull { it.matches(tag) }?.nativeName }
        ?: stringResource(R.string.app_language_system_default)

    var openLanguageSheet by remember { mutableStateOf(false) }

    AppLanguageSheet(
        showSheet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && openLanguageSheet,
        languages = appLanguages,
        selectedLanguageTag = selectedLanguageTag,
        onLanguageSelected = { tag ->
            openLanguageSheet = false
            onLanguageSelected(tag)
        },
        onDismissRequest = { openLanguageSheet = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = dimensionResource(UiR.dimen.sc_padding),
            vertical = dimensionResource(UiR.dimen.sc_padding_secondary),
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        onDeviceAIHeaders(onNavigateToTranscription, onNavigateToSpeechEnhancement, listItemColors = listColors)
        customizationOptions(
            currentLanguageLabel = currentLanguageLabel,
            onOpenLanguageSheet = { openLanguageSheet = true },
            onNavigateToAppearance = onNavigateToAppearance,
            colors = listColors,
        )
        proSection(
            isBillingAvailable = isBillingAvailable,
            proStatus = proStatus,
            onOpenPro = onOpenPro,
            colors = listColors,
        )
        aboutSection(
            onNavigateToAbout = onNavigateToAbout,
            onNavigateToChangelog = onNavigateToChangelog,
            colors = listColors,
        )
    }
}

private fun LazyListScope.onDeviceAIHeaders(
    onNavigateToTranscription: () -> Unit,
    onNavigateToSpeechEnhancement: () -> Unit,
    listItemColors: ListItemColors,
) {
    stickyHeader {
        Text(
            text = stringResource(R.string.app_settings_on_device_ai),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
    item {
        ListItem(
            leadingContent = {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialShapes.Square.toShape(),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_speech_to_text),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
            supportingContent = { ExperimentalBanner() },
            trailingContent = { KeyboardArrowRightMirrorIcon() },
            colors = listItemColors,
            shapes = ListItemDefaults.segmentedShapes(0, 2),
            onClick = onNavigateToTranscription,
            modifier = Modifier
                .fillMaxWidth()
                .sharedBoundsWrapper(
                    key = SharedElementTransitionKeys.SETTINGS_TRANSCRIPTIONS_SHARED_BOUNDS,
                    placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                ),
        ) {
            Text(text = stringResource(UiR.string.app_settings_transcriptions))
        }
    }

    item {
        ListItem(
            leadingContent = {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialShapes.Square.toShape(),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_speech_enhancer),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
            supportingContent = { ExperimentalBanner() },
            trailingContent = { KeyboardArrowRightMirrorIcon() },
            colors = listItemColors,
            shapes = ListItemDefaults.segmentedShapes(1, 2),
            onClick = onNavigateToSpeechEnhancement,
            modifier = Modifier
                .fillMaxWidth()
                .sharedBoundsWrapper(
                    key = SharedElementTransitionKeys.SETTINGS_SPEECH_ENHANCER_SHARED_BOUNDS,
                    placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                ),
        ) {
            Text(text = stringResource(UiR.string.menu_option_speech_enhancement))
        }
    }
}

private fun LazyListScope.customizationOptions(
    currentLanguageLabel: String,
    onOpenLanguageSheet: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    colors: ListItemColors,
) {
    val itemCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) 2 else 1

    stickyHeader {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_settings_customization),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        item {
            ListItem(
                leadingContent = {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialShapes.Square.toShape(),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_language),
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                },
                trailingContent = { KeyboardArrowRightMirrorIcon() },
                supportingContent = {
                    Text(
                        text = currentLanguageLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = colors,
                shapes = ListItemDefaults.segmentedShapes(0, itemCount),
                onClick = onOpenLanguageSheet,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.app_settings_language))
            }
        }
    }
    item {
        ListItem(
            leadingContent = {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialShapes.Square.toShape(),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_paint),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
            trailingContent = { KeyboardArrowRightMirrorIcon() },
            colors = colors,
            shapes = ListItemDefaults.segmentedShapes(itemCount - 1, itemCount),
            onClick = onNavigateToAppearance,
            modifier = Modifier
                .fillMaxWidth()
                .sharedBoundsWrapper(
                    key = SharedElementTransitionKeys.SETTINGS_APPEARANCE_SHARED_BOUNDS,
                    placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                ),
        ) {
            Text(text = stringResource(UiR.string.appearance_screen_title))
        }
    }
}

private fun LazyListScope.proSection(
    isBillingAvailable: Boolean,
    proStatus: ProStatus,
    onOpenPro: () -> Unit,
    colors: ListItemColors,
) {
    stickyHeader {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(ProR.string.pro_settings_section),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
    item {
        val title = if (isBillingAvailable) {
            stringResource(ProR.string.pro_paywall_title)
        } else {
            stringResource(ProR.string.pro_support_title)
        }
        val supportingText = if (isBillingAvailable) {
            if (proStatus == ProStatus.UNLOCKED) {
                stringResource(ProR.string.pro_settings_active)
            } else {
                stringResource(ProR.string.pro_settings_locked)
            }
        } else {
            stringResource(ProR.string.pro_support_desc)
        }
        ListItem(
            leadingContent = {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialShapes.Square.toShape(),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isBillingAvailable) UiR.drawable.ic_pro_mode
                            else UiR.drawable.ic_github_sponsors,
                        ),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
            supportingContent = { Text(text = supportingText) },
            trailingContent = { KeyboardArrowRightMirrorIcon() },
            colors = colors,
            shapes = ListItemDefaults.segmentedShapes(0, 1),
            onClick = onOpenPro,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = title)
        }
    }
}


private fun LazyListScope.aboutSection(
    onNavigateToChangelog: () -> Unit,
    onNavigateToAbout: () -> Unit,
    colors: ListItemColors,
) {

    stickyHeader {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_settings_extra_option_about),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
    item {
        ListItem(
            leadingContent = {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialShapes.Square.toShape(),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_info),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
            trailingContent = { KeyboardArrowRightMirrorIcon() },
            colors = colors,
            shapes = ListItemDefaults.segmentedShapes(0, 2),
            onClick = onNavigateToAbout,
            modifier = Modifier
                .fillMaxWidth()
                .sharedBoundsWrapper(
                    key = SharedElementTransitionKeys.SETTINGS_ABOUT_SHARED_BOUNDS,
                    placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                ),
        ) {
            Text(text = stringResource(R.string.app_settings_extra_option_about))
        }
    }
    item {
        ListItem(
            leadingContent = {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialShapes.Square.toShape(),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_changelog),
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
            trailingContent = { KeyboardArrowRightMirrorIcon() },
            colors = colors,
            shapes = ListItemDefaults.segmentedShapes(1, 2),
            onClick = onNavigateToChangelog,
            modifier = Modifier
                .fillMaxWidth()
                .sharedBoundsWrapper(
                    key = SharedElementTransitionKeys.SETTINGS_CHANGELOG_SHARED_BOUNDS,
                    placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                ),
        ) {
            Text(text = stringResource(R.string.app_metadata_changelog))
        }
    }
}

@Composable
private fun ExperimentalBanner(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(UiR.string.speech_enhancement_experimental_label),
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun MoreSettingsTabContentPreview() = RecorderAppTheme {
    Surface {
        MoreSettingsTabContent(
            onNavigateToTranscription = {},
            onNavigateToAppearance = {},
            onNavigateToSpeechEnhancement = {},
            onNavigateToAbout = {},
            onNavigateToChangelog = {},
            appLanguages = persistentListOf(
                AppLanguage(tag = "en", nativeName = "English"),
                AppLanguage(tag = "bn", nativeName = "বাংলা"),
            ),
            selectedLanguageTag = "en",
        )
    }
}
