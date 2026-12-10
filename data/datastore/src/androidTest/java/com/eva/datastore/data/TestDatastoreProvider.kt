package com.eva.datastore.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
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
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TestDatastoreProvider(private val context: Context) : DataStoreProvider {

	private val _tempDir by lazy {
		File(context.cacheDir, "fake_datastore")
			.apply(File::mkdirs)
	}

    private val uniqueId: Long = System.nanoTime()

	override val preferencesDataStore: DataStore<Preferences>
		get() = PreferenceDataStoreFactory.create { File(_tempDir, "prefs_test.preferences_pb") }

	override val audioSettingsDataStore: DataStore<RecorderSettingsProto>
		get() = DataStoreFactory.create(
			serializer = RecorderSettingsSerializer,
			produceFile = { File(_tempDir, "audio_test.pb") },
		)

	override val fileSettingsDataStore: DataStore<FileSettingsProto>
		get() = DataStoreFactory.create(
			serializer = FileSettingsSerializer,
			produceFile = { File(_tempDir, "file_test_2.pb") }
		)

	override val transcriptionsDataStore: DataStore<TranscriptionSettingsProto>
		get() = DataStoreFactory.create(
			serializer = TranscriptionSettingsSerializer,
			produceFile = { File(_tempDir, "file_test_3.pb") }
		)

	override val recordingsListSettingsDataStore: DataStore<RecordingListSettingsProto>
		get() = DataStoreFactory.create(
            serializer = RecordingsListOrderSerializer,
            produceFile = { File(_tempDir, "file_test_4.pb") },
        )

    override val speechEnhancementSettingsDataStore: DataStore<SpeechEnhancementSettingsProto>
        get() = DataStoreFactory.create(
            serializer = SpeechEnhancementSettingsSerializer,
            produceFile = { File(_tempDir, "file_test_5.pb") },
        )

    override val appearanceSettingsDataStore: DataStore<AppearanceSettingsProto> by lazy {
        DataStoreFactory.create(
            serializer = AppearanceSettingsSerializer,
            // unique per instance, each test gets its own provider and datastores must not collide
            produceFile = { File(_tempDir, "file_test_6_$uniqueId.pb") },
        )
    }

	override suspend fun cleanUp() {
		withContext(Dispatchers.IO) {
			_tempDir.deleteRecursively()
		}
	}
}
