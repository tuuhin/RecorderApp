@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.eva.billing.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.billing.domain.models.ProStatus
import com.eva.billing.state.ProPaywallScreenState
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.features.billing.R
import com.eva.designsystem.R as UiR

@Composable
internal fun ProPaywallActiveContent(
    uiState: ProPaywallScreenState,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProActiveHeroCard(modifier = Modifier.padding(vertical = 40.dp))

        ProFeatureList()

        Spacer(modifier = Modifier.weight(1f))

        RestoreButtonActions(
            isRestoring = uiState.isRestoring,
            onRestore = onRestore,
        )
    }
}

@Composable
internal fun ProPaywallLoadingContent(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 200.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ContainedLoadingIndicator(modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = stringResource(R.string.pro_paywall_checking),
            style = MaterialTheme.typography.bodyLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

}

@Composable
private fun ProActiveHeroCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_pro_mode),
                contentDescription = null,
                modifier = Modifier
                    .padding(16.dp)
                    .size(40.dp),
            )
        }
        Text(
            text = stringResource(R.string.pro_paywall_active_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.pro_paywall_active_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
        )
    }

}

@Composable
private fun RestoreButtonActions(
    isRestoring: Boolean,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onRestore,
            enabled = !isRestoring,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isRestoring) {
                CircularWavyProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = LocalContentColor.current,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.pro_paywall_restoring))
            } else {
                Icon(
                    painter = painterResource(UiR.drawable.ic_refresh),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.MediumIconSpacing))
                Text(
                    text = stringResource(R.string.pro_paywall_restore_button),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
        Text(
            text = stringResource(R.string.pro_status_restore_hint),
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}


@PreviewLightDark
@Composable
private fun ProPaywallActiveContentPreview() = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        ProPaywallActiveContent(
            uiState = ProPaywallScreenState(
                isBillingAvailable = true,
                proStatus = ProStatus.UNLOCKED,
            ),
            onRestore = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
        )
    }
}
