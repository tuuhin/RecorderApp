package com.eva.transcribe_offline.data.di

import android.content.Context
import com.eva.database.RecorderDataBase
import com.eva.database.dao.RecordingCategoryDao
import com.eva.database.dao.RecordingsBookmarkDao
import com.eva.database.dao.RecordingsMetadataDao
import com.eva.database.dao.RecordingsTranscriptionDao
import com.eva.database.dao.STTModelsDao
import com.eva.database.dao.TrashFileDao
import com.eva.database.di.DatabaseModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import kotlinx.datetime.TimeZoneContext

@Module
@TestInstallIn(
	components = [SingletonComponent::class],
	replaces = [DatabaseModule::class],
)
object TranscriptionsDatabaseTestModule {

	@Provides
	@Singleton
	fun providesInMemoryRoomDatabase(
		@ApplicationContext context: Context,
        timeZoneContext: TimeZoneContext,
    ): RecorderDataBase = RecorderDataBase.createInMemoryDatabase(context, timeZoneContext)

	@Provides
	@Singleton
	fun providesTrashDataDao(dataBase: RecorderDataBase): TrashFileDao =
		dataBase.trashMetadataEntityDao()

	@Provides
	@Singleton
	fun providesCategoryDao(dataBase: RecorderDataBase): RecordingCategoryDao =
		dataBase.categoriesDao()

	@Provides
	@Singleton
	fun providesRecordingsMetadataDao(dataBase: RecorderDataBase): RecordingsMetadataDao =
		dataBase.recordingMetaData()

	@Provides
	@Singleton
	fun providesBookMarkDao(dataBase: RecorderDataBase): RecordingsBookmarkDao =
		dataBase.recordingBookMarkDao()

	@Provides
	@Singleton
	fun providesSTTModelsDao(dataBase: RecorderDataBase): STTModelsDao =
		dataBase.sTTModelDao()

	@Provides
	@Singleton
	fun providesRecordingsTranscriptionDao(dataBase: RecorderDataBase): RecordingsTranscriptionDao =
		dataBase.recordingsTranscriptionDao()
}
