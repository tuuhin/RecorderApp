package com.eva.billing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.eva.billing.composables.FossSupportContent
import com.eva.billing.composables.ProPaywallActiveContent
import com.eva.billing.composables.ProPaywallLoadingContent
import com.eva.billing.composables.ProPaywallLockedContent
import com.eva.billing.domain.models.ProStatus
import com.eva.billing.state.ProPaywallScreenState
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.features.billing.R
import com.eva.foundation.appinfo.ApplicationInfo
import com.eva.designsystem.R as UiR

@Composable
internal fun ProPaywallScreen(
    uiState: ProPaywallScreenState,
    onProductSelected: (String) -> Unit,
    onPurchase: () -> Unit,
    onRestore: () -> Unit,
    onRetryLoadProducts: () -> Unit,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val layoutDirection = LocalLayoutDirection.current
    val snackBarProvider = LocalSnackBarProvider.current

    val onSponsor: () -> Unit = {
        runCatching { uriHandler.openUri(ApplicationInfo.GITHUB_SPONSORS_LINK) }
    }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isBillingAvailable) stringResource(R.string.pro_paywall_title)
                        else stringResource(R.string.pro_foss_title),
                    )
                },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { scPadding ->
        Box(
            modifier = Modifier.padding(
                start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
            ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                !uiState.isBillingAvailable -> FossSupportContent(onSponsor = onSponsor)
                uiState.proStatus == ProStatus.LOADING -> ProPaywallLoadingContent()
                uiState.proStatus == ProStatus.UNLOCKED -> ProPaywallActiveContent(
                    uiState = uiState,
                    onRestore = onRestore,
                )

                else -> ProPaywallLockedContent(
                    uiState = uiState,
                    onProductSelected = onProductSelected,
                    onPurchase = onPurchase,
                    onRestore = onRestore,
                    onRetryLoadProducts = onRetryLoadProducts,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
