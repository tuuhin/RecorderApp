package com.eva.recorderapp.navigation

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.NavRoutes
import com.eva.navigation.PlayerSubGraph
import kotlinx.serialization.serializer

/**
 * Resolves [app://com.eva.recorderapp] intents coming from notifications, the widget and the
 * launcher into navigation keys. Replaces the in-graph deep link declarations of navigation 2.
 */
object AppDeepLinks {

    private val matchers: List<DeepLinkMatcher<*, *>> = listOf(
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri(NavDeepLinks.RECORDER_DESTINATION_PATTERN),
            serializer = serializer<NavRoutes.VoiceRecorder>(),
        ),
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri(NavDeepLinks.RECORDING_DESTINATION_PATTERN),
            serializer = serializer<NavRoutes.VoiceRecordings>(),
        ),
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri(NavDeepLinks.PLAYER_DESTINATION_PATTERN),
            serializer = serializer<PlayerSubGraph.AudioPlayerRoute>(),
        ),
    )

    fun match(intent: Intent): NavKey? {
        val uri = intent.data ?: return null
        val request = DeepLinkRequest(uri)
        return matchers.firstNotNullOfOrNull { matcher -> matcher.match(request)?.key as? NavKey }
    }

    /**
     * Synthetic stack for a matched key, keeping the recorder as the exit destination like
     * navigation 2 did when it built the back stack for a deep link.
     */
    fun backStackFor(key: NavKey?): List<NavKey> = when (key) {
        null, is NavRoutes.VoiceRecorder -> listOf(NavRoutes.VoiceRecorder)
        else -> listOf(NavRoutes.VoiceRecorder, key)
    }
}
