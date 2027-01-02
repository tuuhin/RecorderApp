package com.eva.feature_appearance

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.billing.domain.BillingManager
import com.eva.billing.domain.awaitResolvedStatus
import com.eva.billing.domain.models.ProStatus
import com.eva.billing.naivgation.NavigateToProEvent
import com.eva.datastore.domain.repository.AppearanceSettingsRepository
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_appearance.models.toDomainStyle
import com.eva.feature_appearance.models.toDomainTheme
import com.eva.feature_appearance.models.toUIModel
import com.eva.feature_appearance.state.AppearanceSettingsEvent
import com.eva.feature_appearance.state.UIAppearanceSettingsModel
import com.eva.navigation.ProFeature
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class AppearanceSettingsViewModel @Inject constructor(
    private val repository: AppearanceSettingsRepository,
    private val analyticsManager: AnalyticsManager,
    private val billingManager: BillingManager,
) : AppViewModel() {

    val settings = repository.settingsFlow
        .map { it.toUIModel().copy(isSetupDone = true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = UIAppearanceSettingsModel(),
        )

    val isStatusLocked: StateFlow<Boolean> = billingManager.proStatus
        .map { status -> billingManager.isBillingAvailable && status == ProStatus.LOCKED }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = billingManager.isBillingAvailable && billingManager.proStatus.value == ProStatus.LOCKED,
        )


    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    val proNavEvent: SharedFlow<NavigateToProEvent<Unit>>
        field = MutableSharedFlow<NavigateToProEvent<Unit>>(extraBufferCapacity = 1)

    private var isResolvingCustomColorAction = false

    fun onEvent(event: AppearanceSettingsEvent) = viewModelScope.launch {
        when (event) {
            is AppearanceSettingsEvent.OnRequestCustomColorAction -> onRequestCustomColorAction(event.onAllowed)

            is AppearanceSettingsEvent.OnSeedColorChange -> {
                repository.onSeedColorChange(event.seedColor.toArgb().toLong() and 0xFFFFFFFFL)
                analyticsManager.track(event = AnalyticsEvent.SettingsSeedColorChanged)
            }

            is AppearanceSettingsEvent.OnThemeModeChange -> {
                repository.onThemeModeChange(event.themeMode.toDomainTheme)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsThemeModeChanged,
                    properties = mapOf(AnalyticsProperty.ThemeMode to event.themeMode.name.lowercase()),
                )
            }

            is AppearanceSettingsEvent.OnPaletteStyleChange -> {
                repository.onPaletteStyleChange(event.style.toDomainStyle)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsPaletteStyleChanged,
                    properties = mapOf(AnalyticsProperty.PaletteStyle to event.style.name.lowercase()),
                )
            }

            is AppearanceSettingsEvent.OnDynamicColorChange -> {
                repository.onDynamicColorChange(event.isEnabled)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsDynamicColorToggled,
                    properties = mapOf(AnalyticsProperty.Enabled to event.isEnabled),
                )
            }

            is AppearanceSettingsEvent.OnAmoledPaletteChange -> {
                repository.onAmoledPaletteChange(event.isEnabled)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsAmoledPaletteToggled,
                    properties = mapOf(AnalyticsProperty.Enabled to event.isEnabled),
                )
            }

            AppearanceSettingsEvent.OnImageDecodeError -> uiEvent.emit(UIEvents.ShowToast("Failed to read image"))
        }
    }

    private suspend fun onRequestCustomColorAction(onAllowed: () -> Unit) {
        if (!billingManager.isBillingAvailable) {
            onAllowed()
            return
        }
        if (isResolvingCustomColorAction) return
        try {
            isResolvingCustomColorAction = true
            val status = billingManager.awaitResolvedStatus()
            if (status == ProStatus.UNLOCKED) onAllowed()
            else proNavEvent.emit(NavigateToProEvent.OpenFeatureExplainer(ProFeature.APPEARANCE))
        } finally {
            isResolvingCustomColorAction = false
        }
    }
}
