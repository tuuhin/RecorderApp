package com.eva.recorderapp.navigation

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import com.eva.navigation.NavDestinations
import javax.inject.Inject

/**
 * Resolves [app://com.eva.recorderapp] intents coming from notifications, the widget and the
 * launcher into navigation keys using the matchers contributed by each feature.
 *
 * The uri patterns are mutually exclusive, so the unspecified multibinding order is harmless.
 */
class AppDeepLinkResolver @Inject constructor(
    private val matchers: Set<@JvmSuppressWildcards DeepLinkMatcher<*, *>>,
) {
    fun match(intent: Intent): NavKey? {
        val uri = intent.data ?: return null
        val request = DeepLinkRequest(uri)
        return matchers.firstNotNullOfOrNull { matcher -> matcher.match(request)?.key as? NavKey }
    }

    /**
     * Synthetic stack for a matched key, keeping the recorder as the exit destination like
     * navigation 2 did when it built the back stack for a deep link.
     */
    fun backStackFor(key: NavKey?): List<NavKey> =
        when (key) {
            null, is NavDestinations.VoiceRecorder -> listOf(NavDestinations.VoiceRecorder)
            else -> listOf(NavDestinations.VoiceRecorder, key)
        }
}
