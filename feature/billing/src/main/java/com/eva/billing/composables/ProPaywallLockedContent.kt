package com.eva.billing.composables

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.billing.domain.models.ProProduct
import com.eva.billing.domain.models.ProStatus
import com.eva.billing.state.ProPaywallScreenState
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.features.billing.R
import com.eva.designsystem.R as UiR

@Composable
internal fun ProPaywallLockedContent(
    uiState: ProPaywallScreenState,
    onProductSelected: (String) -> Unit,
    onPurchase: () -> Unit,
    onRestore: () -> Unit,
    onRetryLoadProducts: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    val product = uiState.selectedProduct
    val canPurchase = product != null && !uiState.isBusy && uiState.proStatus == ProStatus.LOCKED

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.pro_paywall_subtitle),
            style = MaterialTheme.typography.bodyLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        ProFeatureList()

        Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProProductSection(
                screenState = uiState,
                onProductSelected = onProductSelected,
                onRetryLoadProducts = onRetryLoadProducts,
            )
            PaywallActionButtons(
                onPurchase = onPurchase,
                onRestore = onRestore,
                modifier = Modifier.fillMaxWidth(),
                product = product,
                canPurchase = canPurchase,
                isPurchasing = uiState.isPurchasing,
                isRestoring = uiState.isRestoring,
                isRestoreBusy = uiState.isBusy,
            )
        }
    }
}

@Composable
private fun PaywallActionButtons(
    onPurchase: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    product: ProProduct? = null,
    canPurchase: Boolean = true,
    isPurchasing: Boolean = false,
    isRestoreBusy: Boolean = false,
    isRestoring: Boolean = true,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(
            onClick = onPurchase,
            enabled = canPurchase,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Crossfade(
                targetState = isPurchasing,
                animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            ) { isWorking ->
                if (isWorking) CircularProgressIndicator(modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                else Icon(
                    painter = painterResource(UiR.drawable.ic_pro_mode),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                )
            }
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = when {
                    isPurchasing -> stringResource(R.string.pro_paywall_unlocking)
                    product != null -> stringResource(R.string.pro_paywall_unlock_button_price, product.priceText)
                    else -> stringResource(R.string.pro_paywall_unlock_button)
                },
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
        TextButton(
            onClick = onRestore,
            enabled = !isRestoreBusy,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
        ) {
            // leading item
            Crossfade(
                targetState = isRestoring,
                animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            ) { isWorking ->
                if (isWorking) CircularWavyProgressIndicator(
                    modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                ) else
                    Icon(
                        painter = painterResource(UiR.drawable.ic_refresh),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                    )
            }
            Spacer(modifier = Modifier.width(ButtonDefaults.MediumIconSpacing))
            // text item
            CompositionLocalProvider(LocalTextStyle provides ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight)) {
                Crossfade(
                    targetState = isRestoring,
                    animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
                ) { isWorking ->
                    if (isWorking) Text(text = stringResource(R.string.pro_paywall_restoring))
                    else Text(text = stringResource(R.string.pro_paywall_restore_button))
                }
            }

        }
        Text(
            text = stringResource(R.string.pro_paywall_one_time_note),
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@PreviewLightDark
@Composable
private fun ProPaywallLockedContentPreview() = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        ProPaywallLockedContent(
            uiState = ProPaywallScreenState(
                isBillingAvailable = true,
                proStatus = ProStatus.LOCKED,
                products = listOf(
                    ProProduct(id = "pro_unlock", title = "RecorderApp Pro", priceText = "$6.99"),
                ),
                hasLoadedProducts = true,
                selectedProductId = "pro_unlock",
            ),
            onProductSelected = {},
            onPurchase = {},
            onRestore = {},
            onRetryLoadProducts = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
        )
    }
}
