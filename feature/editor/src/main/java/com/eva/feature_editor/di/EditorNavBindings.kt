package com.eva.feature_editor.di

import com.eva.feature_editor.AudioEditorNavEntry
import com.eva.navigation.builder.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal abstract class EditorNavBindings {

    @Binds
    @IntoSet
    abstract fun providesAudioEditorNavEntry(impl: AudioEditorNavEntry): NavDestinationBuilder
}
