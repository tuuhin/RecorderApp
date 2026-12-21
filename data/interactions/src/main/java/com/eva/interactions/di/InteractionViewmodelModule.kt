package com.eva.interactions.di

import android.content.Context
import com.eva.bookmarks.domain.provider.BookMarksExportRepository
import com.eva.interactions.data.ShareRecordingsUtilImpl
import com.eva.interactions.data.file_saver.RecordingFolderSaverImpl
import com.eva.interactions.domain.ShareRecordingsUtil
import com.eva.interactions.domain.file_saver.RecordingFolderSaver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object InteractionViewmodelModule {

    @Provides
    @ViewModelScoped
    fun providesShareRecordingHelper(
        @ApplicationContext context: Context,
        bookmarkProvider: BookMarksExportRepository,
    ): ShareRecordingsUtil = ShareRecordingsUtilImpl(context, bookmarkProvider)

    @Provides
    @ViewModelScoped
    fun providesRecordingFolderSaver(@ApplicationContext context: Context): RecordingFolderSaver =
        RecordingFolderSaverImpl(context)
}
