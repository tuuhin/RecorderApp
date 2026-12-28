package com.eva.feature_recordings.di

import android.content.Context
import android.content.Intent
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.actionFilter
import androidx.navigation3.runtime.deeplink.withBackStack
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.NavDestinations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.multibindings.IntoSet
import kotlinx.serialization.serializer

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object RecordingsDeepLinkModule {

    @Provides
    @IntoSet
    fun providesRecordingsDeepLinkMatcher(
        @ApplicationContext context: Context,
    ): DeepLinkMatcher<*, *> = UriDeepLinkMatcher(
        uriPattern = DeepLinkUri(NavDeepLinks.recordingDestinationPattern(context.packageName)),
        serializer = serializer<NavDestinations.VoiceRecordings>(),
        filters = listOf(DeepLinkMatcher.actionFilter(Intent.ACTION_VIEW)),
    ).withBackStack { matchResult ->
        listOf(NavDestinations.VoiceRecorder, matchResult.key)
    }
}
