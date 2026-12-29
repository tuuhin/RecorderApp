package com.eva.feature_settings.composables.files

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.recordings.domain.models.DeviceTotalStorageModel

@Composable
internal fun StorageStatistics(
    model: DeviceTotalStorageModel,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues.Zero,
    titleStyle: TextStyle = MaterialTheme.typography.titleMediumEmphasized,
    titleColor: Color = MaterialTheme.colorScheme.primary,
) {
    val context = LocalContext.current

    val usedSpaceReadable = remember(model) {
        Formatter.formatFileSize(context, model.usedSpaceInBytes)
    }

    val totalSpaceReadable = remember(model) {
        Formatter.formatFileSize(context, model.totalAmountInBytes)
    }


    Column(
        modifier = modifier.padding(padding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(id = R.string.storage_statistics),
            style = titleStyle,
            color = titleColor,
        )
        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LinearWavyProgressIndicator(
                progress = { model.usedSpacePercentage },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurfaceVariant,
                gapSize = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(id = R.string.storage_statistics_used),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = usedSpaceReadable,
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.secondary,
                        fontFamily = LocalAppExternalFonts.current.splineSansMono,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(id = R.string.storage_statistics_total),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = totalSpaceReadable,
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.secondary,
                        fontFamily = LocalAppExternalFonts.current.splineSansMono,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun StorageStatisticsPreview() = RecorderAppTheme {
    Surface {
        StorageStatistics(
            model = DeviceTotalStorageModel(
                totalAmountInBytes = 128 * 1024 * 1024,
                freeAmountInBytes = 20 * 1024 * 1024,
            ),
        )
    }
}
