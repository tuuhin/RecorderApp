package com.eva.datastore.data.repository

import androidx.datastore.core.DataStore
import com.eva.datastore.data.mappers.toDomain
import com.eva.datastore.domain.models.SpeechEnhancementSettings
import com.eva.datastore.domain.repository.SpeechEnhancementSettingsRepo
import com.eva.datastore.proto.SpeechEnhancementSettingsProto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class SpeechEnhancementSettingsRepoImpl(
    private val dataStore: DataStore<SpeechEnhancementSettingsProto>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SpeechEnhancementSettingsRepo {

    override val settingsFlow: Flow<SpeechEnhancementSettings>
        get() = dataStore.data.map(SpeechEnhancementSettingsProto::toDomain)

    override suspend fun setting(): SpeechEnhancementSettings {
        return withContext(ioDispatcher) {
            settingsFlow.first()
        }
    }

    override suspend fun onEnableOrDisable(isEnabled: Boolean) {
        dataStore.updateData { data ->
            data.toBuilder()
                .setIsEnabled(isEnabled)
                .build()
        }
    }

    override suspend fun onUpdatePresetId(presetId: String) {
        dataStore.updateData { data ->
            data.toBuilder()
                .setPresetId(presetId)
                .build()
        }
    }

    override suspend fun onUpdateCustomStrength(strength: Float) {
        dataStore.updateData { data ->
            data.toBuilder()
                .setCustomStrength(strength)
                .build()
        }
    }

    override suspend fun onUpdateCustomAdaptive(adaptive: Boolean) {
        dataStore.updateData { data ->
            data.toBuilder()
                .setCustomAdaptive(adaptive)
                .build()
        }
    }
}
