package com.eva.recorderapp.navigation

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eva.navigation.NavRoutes
import com.eva.navigation.PlayerSubGraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDeepLinksTest {

	private fun viewIntent(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))

	@Test
	fun recorderHomePatternResolvesToRecorderRoute() {
		assertEquals(NavRoutes.VoiceRecorder, AppDeepLinks.match(viewIntent("app://com.eva.recorderapp")))
	}

	@Test
	fun recordingsPatternResolvesToRecordingsRoute() {
		assertEquals(NavRoutes.VoiceRecordings, AppDeepLinks.match(viewIntent("app://com.eva.recorderapp/recordings")))
	}

	@Test
	fun playerPatternDecodesArguments() {
		val key = AppDeepLinks.match(viewIntent("app://com.eva.recorderapp/player/42?show_actions=true"))
		assertEquals(PlayerSubGraph.AudioPlayerRoute(audioId = 42, appActionsEnabled = true), key)
	}

	@Test
	fun foreignContentUriDoesNotMatch() {
		assertNull(AppDeepLinks.match(viewIntent("content://media/external/audio/media/9")))
	}

	@Test
	fun stackKeepsRecorderAsRootExit() {
		val player = PlayerSubGraph.AudioPlayerRoute(audioId = 3, appActionsEnabled = true)
		assertEquals(listOf(NavRoutes.VoiceRecorder, player), AppDeepLinks.backStackFor(player))
	}
}
