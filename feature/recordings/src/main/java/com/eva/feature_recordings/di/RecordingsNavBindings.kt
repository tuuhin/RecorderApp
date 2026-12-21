package com.eva.feature_recordings.di

import com.eva.feature_recordings.bin.TrashRecordingsNavEntry
import com.eva.feature_recordings.recordings.RecordingsNavEntry
import com.eva.feature_recordings.rename.RenameDialogNavEntry
import com.eva.feature_recordings.search.RecordingsSearchNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class RecordingsNavBindings {

    @Binds
    @IntoSet
    abstract fun providesRecordingsNavEntry(impl: RecordingsNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesTrashRecordingsNavEntry(impl: TrashRecordingsNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesRecordingsSearchNavEntry(impl: RecordingsSearchNavEntry): NavDestinationBuilder

    @Binds
    @IntoSet
    abstract fun providesRenameDialogNavEntry(impl: RenameDialogNavEntry): NavDestinationBuilder
}
