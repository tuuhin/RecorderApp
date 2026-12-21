package com.eva.database

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.eva.database.convertors.LocalDateTimeConvertors
import com.eva.database.convertors.LocalTimeConvertors
import com.eva.database.convertors.STTModelConvertors
import com.eva.database.convertors.TranscriptionSourceAndStatusConvertors
import com.eva.database.dao.RecordingCategoryDao
import com.eva.database.dao.RecordingsBookmarkDao
import com.eva.database.dao.RecordingsMetadataDao
import com.eva.database.dao.RecordingsTranscriptionDao
import com.eva.database.dao.STTModelsDao
import com.eva.database.dao.TrashFileDao
import com.eva.database.entity.RecordingBookMarkEntity
import com.eva.database.entity.RecordingCategoryEntity
import com.eva.database.entity.RecordingTranscriptionBlockEntity
import com.eva.database.entity.RecordingTranscriptionEntity
import com.eva.database.entity.RecordingsMetaDataEntity
import com.eva.database.entity.STTModelEntity
import com.eva.database.entity.TrashFileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZoneContext


@Database(
    entities = [
        TrashFileEntity::class,
        RecordingsMetaDataEntity::class,
        RecordingCategoryEntity::class,
        RecordingBookMarkEntity::class,
        STTModelEntity::class,
        RecordingTranscriptionEntity::class,
        RecordingTranscriptionBlockEntity::class,
    ],
    version = 11,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        // manual migration from 5 to 6
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8, spec = DBMigrations.STTModelMigrationSpec::class),
        // manual migration from 8 to 9
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
    ],
)
@ColumnTypeConverters(
    value = [
        LocalDateTimeConvertors::class,
        LocalTimeConvertors::class,
        STTModelConvertors::class,
        TranscriptionSourceAndStatusConvertors::class,
    ],
)
abstract class RecorderDataBase : RoomDatabase() {

    abstract fun trashMetadataEntityDao(): TrashFileDao

    abstract fun categoriesDao(): RecordingCategoryDao

    abstract fun recordingMetaData(): RecordingsMetadataDao

    abstract fun recordingBookMarkDao(): RecordingsBookmarkDao

    abstract fun sTTModelDao(): STTModelsDao

    abstract fun recordingsTranscriptionDao(): RecordingsTranscriptionDao

    companion object {

        @Volatile
        private var instance: RecorderDataBase? = null

        private val localDateTimeConvertor = LocalDateTimeConvertors()
        private val localtimeConvertor = LocalTimeConvertors()
        private val sttStausConvertors = STTModelConvertors()
        private val transcriptionConvertors = TranscriptionSourceAndStatusConvertors()

        fun createDataBase(
            context: Context,
            timeZoneContext: TimeZoneContext,
        ): RecorderDataBase {
            return synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context,
                    RecorderDataBase::class.java,
                    DataBaseConstants.DATABASE_NAME,
                )
                    .addColumnTypeConverter(localtimeConvertor)
                    .addColumnTypeConverter(localDateTimeConvertor)
                    .addColumnTypeConverter(sttStausConvertors)
                    .addColumnTypeConverter(transcriptionConvertors)
                    .addMigrations(
                        DBMigrations.migrate5To6(timeZoneContext),
                        DBMigrations.MIGRATE_8_9,
                    )
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .build()
                    .also { db -> instance = db }
            }
        }

        fun createInMemoryDatabase(context: Context, timeZoneContext: TimeZoneContext): RecorderDataBase {
            return Room.inMemoryDatabaseBuilder(context, RecorderDataBase::class.java)
                .addColumnTypeConverter(localtimeConvertor)
                .addColumnTypeConverter(localDateTimeConvertor)
                .addColumnTypeConverter(sttStausConvertors)
                .addColumnTypeConverter(transcriptionConvertors)
                .addMigrations(
                    DBMigrations.migrate5To6(timeZoneContext),
                    DBMigrations.MIGRATE_8_9,
                )
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
        }
    }
}
