package com.eva.feature_recorder.di

import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.NavDestinations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet
import kotlinx.serialization.serializer

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object RecorderDeepLinkModule {

    @Provides
    @IntoSet
    fun providesRecorderDeepLinkMatcher(): DeepLinkMatcher<*, *> =
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri(NavDeepLinks.RECORDER_DESTINATION_PATTERN),
            serializer = serializer<NavDestinations.VoiceRecorder>(),
        )
}
