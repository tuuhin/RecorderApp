package com.eva.feature_onboarding.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
internal fun SmartFeaturesPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val smartFeatures = remember {
        persistentListOf(
            FeatureItem(R.drawable.ic_illus_transcript, R.string.onboarding_smart_transcribe),
            FeatureItem(R.drawable.ic_illus_waveform, R.string.onboarding_smart_live),
            FeatureItem(R.drawable.ic_illus_sparkles, R.string.onboarding_smart_enhance),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier.padding(
                start = dimensionResource(UiR.dimen.sc_padding),
                end = dimensionResource(UiR.dimen.sc_padding),
                bottom = 32.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_page_smart_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.onboarding_page_smart_desc),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium,

                    )
            }
            FeatureSegmentedList(
                items = smartFeatures,
            )
        }
    }
}


@PreviewLightDark
@Composable
private fun SmartFeaturesPagePreview() = RecorderAppTheme {
    Surface {
        SmartFeaturesPage(contentPadding = PaddingValues(12.dp))
    }
}
