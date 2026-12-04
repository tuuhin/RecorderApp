package com.eva.feature_settings.composables.others

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.ui.R
import com.eva.ui.animation.SharedElementTransitionKeys
import com.eva.ui.animation.sharedBoundsWrapper
import com.eva.ui.theme.RecorderAppTheme

@Composable
internal fun MoreSettingsTabContent(
    onNavigateToTranscription: () -> Unit,
    onNavigateToInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            ListItem(
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_listener),
                        contentDescription = null,
                    )
                },
                trailingContent = {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "Alpha",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                },
                colors = ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shapes = ListItemDefaults.shapes(MaterialTheme.shapes.extraLarge),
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
                    Icon(
                        painter = painterResource(R.drawable.ic_info),
                        contentDescription = null,
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                colors = ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shapes = ListItemDefaults.shapes(MaterialTheme.shapes.extraLarge),
                onClick = onNavigateToInfo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.app_settings_extra_option_about))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MoreSettingsTabContentPreview() = RecorderAppTheme {
    MoreSettingsTabContent(
        onNavigateToTranscription = {},
        onNavigateToInfo = {},
    )
}
