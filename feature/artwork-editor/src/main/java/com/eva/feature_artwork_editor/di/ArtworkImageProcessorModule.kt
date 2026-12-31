package com.eva.feature_artwork_editor.di

import android.content.Context
import com.eva.feature_artwork_editor.processing.ArtworkImageProcessor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
internal object ArtworkImageProcessorModule {

    @Provides
    @ViewModelScoped
    fun provideArtworkImageProcessor(
        @ApplicationContext context: Context,
    ): ArtworkImageProcessor = ArtworkImageProcessor(context)
}
