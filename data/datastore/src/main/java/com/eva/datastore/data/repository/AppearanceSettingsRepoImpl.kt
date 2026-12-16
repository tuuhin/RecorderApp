package com.eva.datastore.data.repository

import androidx.datastore.core.DataStore
import com.eva.datastore.data.mappers.toDomain
import com.eva.datastore.data.mappers.toProto
import com.eva.datastore.data.mappers.toProtoSeedColor
import com.eva.datastore.domain.enums.AppPaletteStyle
import com.eva.datastore.domain.enums.AppThemeMode
import com.eva.datastore.domain.models.AppearanceSettings
import com.eva.datastore.domain.repository.AppearanceSettingsRepository
import com.eva.datastore.proto.AppearanceSettingsProto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class AppearanceSettingsRepoImpl(
    private val datastore: DataStore<AppearanceSettingsProto>,
) : AppearanceSettingsRepository {

    override val settingsFlow: Flow<AppearanceSettings>
        get() = datastore.data.map(AppearanceSettingsProto::toDomain)

    override suspend fun settings(): AppearanceSettings =
        withContext(Dispatchers.IO) { settingsFlow.first() }

    override suspend fun onThemeModeChange(themeMode: AppThemeMode) {
        datastore.updateData { settings ->
            settings.toBuilder()
                .setThemeMode(themeMode.toProto)
                .build()
        }
    }

    override suspend fun onDynamicColorChange(isEnabled: Boolean) {
        datastore.updateData { settings ->
            settings.toBuilder()
                .setUseDynamicColor(isEnabled)
                .build()
        }
    }

    override suspend fun onAmoledPaletteChange(isEnabled: Boolean) {
        datastore.updateData { settings ->
            settings.toBuilder()
                .setUseAmoledPalette(isEnabled)
                .build()
        }
    }

    override suspend fun onSeedColorChange(seedColor: Long) {
        datastore.updateData { settings ->
            val builder = settings.toBuilder()
            seedColor.toProtoSeedColor?.let { builder.setSeedColor(it) } ?: builder.clearSeedColor()
            builder.build()
        }
    }

    override suspend fun onPaletteStyleChange(style: AppPaletteStyle) {
        datastore.updateData { settings ->
            settings.toBuilder()
                .setPaletteStyle(style.toProto)
                .build()
        }
    }
}
