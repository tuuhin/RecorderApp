package com.eva.billing.domain

import com.eva.billing.domain.models.ProStatus
import kotlinx.coroutines.flow.first

suspend fun BillingManager.awaitResolvedStatus(): ProStatus =
    proStatus.first { it != ProStatus.LOADING }
