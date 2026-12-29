package com.eva.recorderapp.navigation

import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.actionFilter
import androidx.navigation3.runtime.deeplink.withBackStack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import kotlinx.serialization.serializer
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDeepLinkResolverTest {

    private val packageName = InstrumentationRegistry.getInstrumentation().targetContext.packageName
    private val baseUri = NavDeepLinks.baseUri(packageName)

    private val resolver = AppDeepLinkResolver(
        setOf(
            UriDeepLinkMatcher(
                uriPattern = DeepLinkUri(NavDeepLinks.recorderDestinationPattern(packageName)),
                serializer = serializer<NavDestinations.VoiceRecorder>(),
                filters = listOf(DeepLinkMatcher.actionFilter(Intent.ACTION_VIEW)),
            ).withBackStack { matchResult -> listOf(matchResult.key) },
            UriDeepLinkMatcher(
                uriPattern = DeepLinkUri(NavDeepLinks.recordingDestinationPattern(packageName)),
                serializer = serializer<NavDestinations.VoiceRecordings>(),
                filters = listOf(DeepLinkMatcher.actionFilter(Intent.ACTION_VIEW)),
            ).withBackStack { matchResult ->
                listOf(NavDestinations.VoiceRecorder, matchResult.key)
            },
            UriDeepLinkMatcher(
                uriPattern = DeepLinkUri(NavDeepLinks.playerDestinationPattern(packageName)),
                serializer = serializer<PlayerNavDestinations.AudioPlayerRoute>(),
                filters = listOf(DeepLinkMatcher.actionFilter(Intent.ACTION_VIEW)),
            ).withBackStack { matchResult ->
                listOf(NavDestinations.VoiceRecorder, matchResult.key)
            },
        ),
    )


    @Test
    fun recorder_home_pattern_resolves_to_recorder_route() {
        val match = resolver.match(viewIntent(baseUri))

        assertThat(match?.key).isNotNull().isEqualTo(NavDestinations.VoiceRecorder)
        assertThat(match?.backStack).isNotNull().isEqualTo(listOf(NavDestinations.VoiceRecorder))
    }

    @Test
    fun recordings_pattern_resolves_to_recordings_route() {
        val match = resolver.match(viewIntent("$baseUri/recordings"))

        assertThat(match?.key).isNotNull().isEqualTo(NavDestinations.VoiceRecordings)
        assertThat(match?.backStack).isNotNull()
            .isEqualTo(listOf(NavDestinations.VoiceRecorder, NavDestinations.VoiceRecordings))
    }

    @Test
    fun player_pattern_decodes_arguments() {
        val player = PlayerNavDestinations.AudioPlayerRoute(audioId = 42, appActionsEnabled = true)
        val match = resolver.match(viewIntent(NavDeepLinks.audioPlayerDestinationUri(packageName, 42)))
        assertThat(match?.key).isNotNull().isEqualTo(player)
        assertThat(match?.backStack).isNotNull()
            .isEqualTo(listOf(NavDestinations.VoiceRecorder, player))
    }

    @Test
    fun foreign_content_uri_does_not_match() {
        val result = resolver.match(viewIntent("content://media/external/audio/media/9"))
        assertThat(result).isNotNull()
    }

    @Test
    fun non_view_action_does_not_match() {
        val result = resolver.match(Intent(Intent.ACTION_MAIN, Uri.parse(baseUri)))
        assertThat(result).isNotNull()
    }

    @Test
    fun empty_intent_does_not_match() {
        val result = resolver.match(Intent())
        assertThat(result).isNull()
    }

    private fun viewIntent(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
}
