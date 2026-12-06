package com.eva.feature_settings.composables.others

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.ui.R
import com.eva.ui.animation.SharedElementTransitionKeys
import com.eva.ui.animation.sharedBoundsWrapper
import com.eva.ui.theme.RecorderAppTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MoreSettingsTabContent(
    onNavigateToTranscription: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToChangelog: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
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
                style = MaterialTheme.typography.bodyMediumEmphasized,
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
                supportingContent = {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.speech_enhancement_experimental_label),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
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
                colors = ListItemDefaults.colors(containerColor = containerColor),
                shapes = ListItemDefaults.segmentedShapes(1, 2),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.menu_option_speech_enhancement))
            }
        }
        stickyHeader {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_settings_extra_option_about),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMediumEmphasized,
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

@PreviewLightDark
@Composable
private fun MoreSettingsTabContentPreview() = RecorderAppTheme {
    Surface {
        MoreSettingsTabContent(
            onNavigateToTranscription = {},
            onNavigateToAbout = {},
            onNavigateToChangelog = {},
        )
    }
}
