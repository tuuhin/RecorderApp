package com.eva.billing.domain

import com.eva.billing.domain.models.BillingError
import com.eva.billing.domain.models.ProStatus

sealed interface RestoreOutcome {
    data class Restored(val proStatus: ProStatus) : RestoreOutcome
    data class Failed(val error: BillingError) : RestoreOutcome
}
