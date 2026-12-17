package com.eva.feature_onboarding.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR
import com.eva.feature_onboarding.R

@Composable
internal fun FeaturesPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val recordingFeatureItems = remember {
        persistentListOf(
            FeatureItem(R.drawable.ic_illus_microphone, R.string.onboarding_feature_record),
            FeatureItem(R.drawable.ic_illus_waveform, R.string.onboarding_feature_codecs),
            FeatureItem(R.drawable.ic_illus_player, R.string.onboarding_feature_play),
            FeatureItem(R.drawable.ic_illus_edit, R.string.onboarding_feature_edit),
            FeatureItem(R.drawable.ic_illus_bookmark, R.string.onboarding_feature_organize),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = dimensionResource(UiR.dimen.sc_padding),
                    end = dimensionResource(UiR.dimen.sc_padding),
                    bottom = 32.dp,
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_page_feature_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.onboarding_page_feature_desc),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium,
                )
            }
            FeatureSegmentedList(
                items = recordingFeatureItems,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FeaturesPagePreview() = RecorderAppTheme {
    Surface {
        Box(modifier = Modifier.fillMaxSize()) {
            FeaturesPage()
        }
    }
}
