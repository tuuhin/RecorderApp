package com.eva.feature_player.artwork.di

import android.content.Context
import com.eva.audio_tagger.domain.provider.AudioArtworkProvider
import com.eva.feature_player.artwork.manager.ArtworkImageProcessor
import com.eva.feature_player.artwork.manager.ArtworkManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
internal object ArtworkModule {

    @Provides
    @ViewModelScoped
    fun provideArtworkImageProcessor(
        @ApplicationContext context: Context,
    ): ArtworkImageProcessor = ArtworkImageProcessor(context)

    @Provides
    @ViewModelScoped
    fun provideArtworkManager(
        artworkProvider: AudioArtworkProvider,
        artworkImageProcessor: ArtworkImageProcessor,
    ): ArtworkManager = ArtworkManager(artworkProvider, artworkImageProcessor)
}
