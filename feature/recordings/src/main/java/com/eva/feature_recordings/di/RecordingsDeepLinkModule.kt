package com.eva.feature_recordings.di

import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.NavRoutes
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.serialization.serializer

@Module
@InstallIn(SingletonComponent::class)
internal object RecordingsDeepLinkModule {

	@Provides
	@IntoSet
	fun providesRecordingsDeepLinkMatcher(): DeepLinkMatcher<*, *> =
		UriDeepLinkMatcher(
			uriPattern = DeepLinkUri(NavDeepLinks.RECORDING_DESTINATION_PATTERN),
			serializer = serializer<NavRoutes.VoiceRecordings>(),
		)
}
