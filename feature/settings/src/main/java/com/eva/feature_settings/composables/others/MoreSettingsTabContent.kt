package com.eva.feature_settings.composables.others

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.inapp_language.AppLanguage
import com.eva.ui.R
import com.eva.ui.animation.SharedElementTransitionKeys
import com.eva.ui.animation.sharedBoundsWrapper
import com.eva.ui.theme.RecorderAppTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
)
@Composable
internal fun MoreSettingsTabContent(
    onNavigateToTranscription: () -> Unit,
    onNavigateToSpeechEnhancement: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToChangelog: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    appLanguages: ImmutableList<AppLanguage> = persistentListOf(),
    selectedLanguageTag: String? = null,
    onLanguageSelected: (String?) -> Unit = {},
) {
    val currentLanguageLabel = selectedLanguageTag
        ?.let { tag -> appLanguages.firstOrNull { it.matches(tag) }?.nativeName }
        ?: stringResource(R.string.app_language_system_default)

    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var openLanguageSheet by remember { mutableStateOf(false) }

    if (openLanguageSheet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AppLanguageSheet(
            languages = appLanguages,
            sheetState = sheetState,
            selectedLanguageTag = selectedLanguageTag,
            onLanguageSelected = { tag ->
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    openLanguageSheet = false
                    onLanguageSelected(tag)
                }
            },
            onDismissRequest = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { openLanguageSheet = false }
            },
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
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
                            painter = painterResource(R.drawable.ic_speech_to_text),
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                },
                supportingContent = { ExperimentalBanner() },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = containerColor),
                shapes = ListItemDefaults.segmentedShapes(0, 2),
                onClick = onNavigateToTranscription,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedBoundsWrapper(SharedElementTransitionKeys.SETTINGS_TRANSCRIPTIONS_SHARED_BOUNDS),
            ) {
                Text(text = stringResource(R.string.app_settings_transcriptions))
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
                            painter = painterResource(R.drawable.ic_speech_enhancer),
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                },
                supportingContent = { ExperimentalBanner() },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = containerColor),
                shapes = ListItemDefaults.segmentedShapes(1, 2),
                onClick = onNavigateToSpeechEnhancement,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedBoundsWrapper(SharedElementTransitionKeys.SETTINGS_SPEECH_ENHANCER_SHARED_BOUNDS),
            ) {
                Text(text = stringResource(R.string.menu_option_speech_enhancement))
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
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
                                painter = painterResource(R.drawable.ic_language),
                                contentDescription = null,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentLanguageLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = containerColor),
                    shapes = ListItemDefaults.segmentedShapes(0, 1),
                    onClick = {
                        scope.launch { sheetState.show() }
                            .invokeOnCompletion { openLanguageSheet = true }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.app_settings_language))
                }
            }
        }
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
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = containerColor),
                shapes = ListItemDefaults.segmentedShapes(0, 2),
                onClick = onNavigateToAbout,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedBoundsWrapper(SharedElementTransitionKeys.SETTINGS_ABOUT_SHARED_BOUNDS),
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
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = containerColor),
                shapes = ListItemDefaults.segmentedShapes(1, 2),
                onClick = onNavigateToChangelog,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedBoundsWrapper(SharedElementTransitionKeys.SETTINGS_CHANGELOG_SHARED_BOUNDS),
            ) {
                Text(text = stringResource(R.string.app_metadata_changelog))
            }
        }
    }
}

@Composable
fun ExperimentalBanner(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.speech_enhancement_experimental_label),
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
