package com.eva.datastore.domain.repository

import com.eva.datastore.domain.enums.AppPaletteStyle
import com.eva.datastore.domain.enums.AppThemeMode
import com.eva.datastore.domain.models.AppearanceSettings
import kotlinx.coroutines.flow.Flow

interface AppearanceSettingsRepository {

    val settingsFlow: Flow<AppearanceSettings>

    suspend fun settings(): AppearanceSettings

    suspend fun onThemeModeChange(themeMode: AppThemeMode)

    suspend fun onDynamicColorChange(isEnabled: Boolean)

    suspend fun onAmoledPaletteChange(isEnabled: Boolean)

    suspend fun onSeedColorChange(seedColor: Long)

    suspend fun onPaletteStyleChange(style: AppPaletteStyle)
}
