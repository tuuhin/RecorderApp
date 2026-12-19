package com.eva.feature_editor.di

import com.eva.feature_editor.AudioEditorNavEntry
import com.eva.navigation.NavDestinationBuilder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class EditorNavBindings {

	@Binds
	@IntoSet
	abstract fun providesAudioEditorNavEntry(impl: AudioEditorNavEntry): NavDestinationBuilder
}
