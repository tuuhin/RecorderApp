package com.eva.recorderapp.navigation

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppDeepLinkResolverTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    private lateinit var scenario: ActivityScenario<DeepLinkTestActivity>
    private lateinit var resolver: AppDeepLinkResolver

    @Before
    fun setUp() {
        hiltRule.inject()
        scenario = ActivityScenario.launch(DeepLinkTestActivity::class.java)
        scenario.onActivity { resolver = it.resolver }
    }

    @After
    fun tearDown() {
        scenario.close()
    }


    @Test
    fun recorder_home_pattern_resolves_to_recorder_route() {
        val match = resolver.match(viewIntent("app://com.eva.recorderapp"))
        assertEquals(NavDestinations.VoiceRecorder, match?.key)
        assertEquals(listOf(NavDestinations.VoiceRecorder), match?.backStack)
    }

    @Test
    fun recordings_pattern_resolves_to_recordings_route() {
        val match = resolver.match(viewIntent("app://com.eva.recorderapp/recordings"))
        assertEquals(NavDestinations.VoiceRecordings, match?.key)
        assertEquals(
            listOf(NavDestinations.VoiceRecorder, NavDestinations.VoiceRecordings),
            match?.backStack,
        )
    }

    @Test
    fun player_pattern_decodes_arguments() {
        val player = PlayerNavDestinations.AudioPlayerRoute(audioId = 42, appActionsEnabled = true)
        val match = resolver.match(viewIntent("app://com.eva.recorderapp/player/42?show_actions=true"))
        assertEquals(player, match?.key)
        assertEquals(listOf(NavDestinations.VoiceRecorder, player), match?.backStack)
    }

    @Test
    fun foreign_content_uri_does_not_match() {
        assertNull(resolver.match(viewIntent("content://media/external/audio/media/9")))
    }

    @Test
    fun non_view_action_does_not_match() {
        val intent = Intent(Intent.ACTION_MAIN, Uri.parse("app://com.eva.recorderapp"))
        assertNull(resolver.match(intent))
    }

    private fun viewIntent(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
}
