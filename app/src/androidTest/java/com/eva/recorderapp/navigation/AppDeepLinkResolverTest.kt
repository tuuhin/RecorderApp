package com.eva.recorderapp.navigation

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eva.navigation.NavRoutes
import com.eva.navigation.PlayerSubGraph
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

	private fun viewIntent(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))

	@Test
	fun recorderHomePatternResolvesToRecorderRoute() {
		assertEquals(NavRoutes.VoiceRecorder, resolver.match(viewIntent("app://com.eva.recorderapp")))
	}

	@Test
	fun recordingsPatternResolvesToRecordingsRoute() {
		assertEquals(NavRoutes.VoiceRecordings, resolver.match(viewIntent("app://com.eva.recorderapp/recordings")))
	}

	@Test
	fun playerPatternDecodesArguments() {
		val key = resolver.match(viewIntent("app://com.eva.recorderapp/player/42?show_actions=true"))
		assertEquals(PlayerSubGraph.AudioPlayerRoute(audioId = 42, appActionsEnabled = true), key)
	}

	@Test
	fun foreignContentUriDoesNotMatch() {
		assertNull(resolver.match(viewIntent("content://media/external/audio/media/9")))
	}

	@Test
	fun stackKeepsRecorderAsRootExit() {
		val player = PlayerSubGraph.AudioPlayerRoute(audioId = 3, appActionsEnabled = true)
		assertEquals(listOf(NavRoutes.VoiceRecorder, player), resolver.backStackFor(player))
	}
}
