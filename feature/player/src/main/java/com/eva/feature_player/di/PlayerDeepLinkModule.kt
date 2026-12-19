package com.eva.feature_player.di

import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.PlayerNavDestinations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet
import kotlinx.serialization.serializer

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object PlayerDeepLinkModule {

    @Provides
    @IntoSet
    fun providesPlayerDeepLinkMatcher(): DeepLinkMatcher<*, *> = UriDeepLinkMatcher(
        uriPattern = DeepLinkUri(NavDeepLinks.PLAYER_DESTINATION_PATTERN),
        serializer = serializer<PlayerNavDestinations.AudioPlayerRoute>(),
    )
}
