@file:androidx.media3.common.util.UnstableApi

package com.eva.simple_player.di

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.eva.simple_player.data.SimpleAudioPlayerImpl
import com.eva.simple_player.domain.SimpleAudioPlayer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Named

@Module
@InstallIn(ViewModelComponent::class)
object SimplePlayerModule {

    @Provides
    @ViewModelScoped
    @Named("SIMPLE_PLAYER")
    fun providesExoPlayer(
        @ApplicationContext context: Context,
        attributes: AudioAttributes,
        mediaSourceFactory: MediaSource.Factory,
    ): Player = ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .setAudioAttributes(attributes, true)
        .setTrackSelector(DefaultTrackSelector(context))
        .setName("SIMPLE_PLAYER")
        .build()

    @Provides
    @ViewModelScoped
    fun providesSimpleAudioPlayer(
        @Named("SIMPLE_PLAYER") player: Player,
    ): SimpleAudioPlayer = SimpleAudioPlayerImpl(player)
}
