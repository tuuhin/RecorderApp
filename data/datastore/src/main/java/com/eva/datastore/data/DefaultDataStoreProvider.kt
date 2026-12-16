package com.eva.datastore.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.eva.datastore.data.serializers.AppearanceSettingsSerializer
import com.eva.datastore.data.serializers.FileSettingsSerializer
import com.eva.datastore.data.serializers.RecorderSettingsSerializer
import com.eva.datastore.data.serializers.RecordingsListOrderSerializer
import com.eva.datastore.data.serializers.SpeechEnhancementSettingsSerializer
import com.eva.datastore.data.serializers.TranscriptionSettingsSerializer
import com.eva.datastore.domain.DataStoreProvider
import com.eva.datastore.proto.AppearanceSettingsProto
import com.eva.datastore.proto.FileSettingsProto
import com.eva.datastore.proto.RecorderSettingsProto
import com.eva.datastore.proto.RecordingListSettingsProto
import com.eva.datastore.proto.SpeechEnhancementSettingsProto
import com.eva.datastore.proto.TranscriptionSettingsProto

private val Context.preferences by preferencesDataStore(
	name = DataStoreConstants.PREFERENCES_DATASTORE_FILE
)

private val Context.recorderSettings: DataStore<RecorderSettingsProto> by dataStore(
	fileName = DataStoreConstants.RECORDER_SETTINGS_FILE_NAME,
	serializer = RecorderSettingsSerializer
)

private val Context.recorderFileSettings: DataStore<FileSettingsProto> by dataStore(
	fileName = DataStoreConstants.RECORDER_FILE_SETTINGS_FILE_NAME,
	serializer = FileSettingsSerializer
)

private val Context.transcriptionSettings: DataStore<TranscriptionSettingsProto> by dataStore(
	fileName = DataStoreConstants.TRANSCRIPTION_SETTINGS_FILE_NAME,
	serializer = TranscriptionSettingsSerializer
)

private val Context.recordingsListSettings: DataStore<RecordingListSettingsProto> by dataStore(
	fileName = DataStoreConstants.RECORDINGS_LIST_SETTINGS_FILE_NAME,
	serializer = RecordingsListOrderSerializer
)

private val Context.speechEnhancementSettings: DataStore<SpeechEnhancementSettingsProto> by dataStore(
    fileName = DataStoreConstants.SPEECH_ENHANCEMENT_SETTINGS_FILE_NAME,
    serializer = SpeechEnhancementSettingsSerializer,
)

private val Context.appearanceSettings: DataStore<AppearanceSettingsProto> by dataStore(
    fileName = DataStoreConstants.APPEARANCE_SETTINGS_FILE_NAME,
    serializer = AppearanceSettingsSerializer,
)

internal class DefaultDataStoreProvider(private val context: Context) : DataStoreProvider {

	override val preferencesDataStore: DataStore<Preferences>
		get() = context.preferences

	override val audioSettingsDataStore: DataStore<RecorderSettingsProto>
		get() = context.recorderSettings

	override val fileSettingsDataStore: DataStore<FileSettingsProto>
		get() = context.recorderFileSettings

	override val transcriptionsDataStore: DataStore<TranscriptionSettingsProto>
		get() = context.transcriptionSettings

	override val recordingsListSettingsDataStore: DataStore<RecordingListSettingsProto>
		get() = context.recordingsListSettings

    override val speechEnhancementSettingsDataStore: DataStore<SpeechEnhancementSettingsProto>
        get() = context.speechEnhancementSettings

    override val appearanceSettingsDataStore: DataStore<AppearanceSettingsProto>
        get() = context.appearanceSettings

	override suspend fun cleanUp() = Unit

}
