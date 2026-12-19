package com.eva.recorderapp.navigation

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatchResult
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.invoke
import javax.inject.Inject

class AppDeepLinkResolver @Inject constructor(
    private val matchers: Set<@JvmSuppressWildcards DeepLinkMatcher<*, *>>,
) {

    fun match(intent: Intent): AppDeepLinkMatch? {
        // rejects intents that carry no uri or extras at all
        if (!ensureValidIntent(intent)) return null

        val request = DeepLinkRequest(intent = intent)
        val matchResult = matchers.mapNotNull { matcher -> matcher.match(request) }
            .maxOrNull() ?: return null

        val key = matchResult.key as NavKey
        val backStack: List<NavKey> = when (matchResult) {
            is BackStackMatchResult<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                matchResult.backStack as List<NavKey>
            }

            else -> listOf(key)
        }
        return AppDeepLinkMatch(key = key, backStack = backStack)
    }

    private fun ensureValidIntent(intent: Intent): Boolean {
        return intent.data != null || intent.action != null || intent.type != null || intent.extras != null
    }
}

data class AppDeepLinkMatch(
    val key: NavKey,
    val backStack: List<NavKey>,
)
