package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlinx.serialization.json.Json

class NavigationKeysTest {

	private val serializer = NavKeySerializer<NavKey>()
	private val json = Json

	private fun roundTrip(key: NavKey) {
		val encoded = json.encodeToString(serializer, key)
		val decoded = json.decodeFromString(serializer, encoded)
		assertEquals(key, decoded)
	}

	@Test
	fun `routes survive serialization round trip`() {
		roundTrip(NavRoutes.VoiceRecorder)
		roundTrip(NavRoutes.VoiceRecordings)
		roundTrip(NavRoutes.TrashRecordings)
		roundTrip(NavRoutes.SearchRecordings)
		roundTrip(NavRoutes.ManageCategories)
		roundTrip(NavRoutes.AudioSettings)
		roundTrip(NavRoutes.TranscriptionSettings)
		roundTrip(NavRoutes.SpeechEnhancementSettings)
		roundTrip(NavRoutes.AppearanceSettings)
		roundTrip(NavRoutes.CreateOrUpdateCategory(categoryId = 9))
		roundTrip(NavRoutes.SelectRecordingCategoryRoute(recordingIds = listOf(1, 2, 3)))
		roundTrip(PlayerSubGraph.AudioPlayerRoute(audioId = 5, appActionsEnabled = true))
		roundTrip(PlayerSubGraph.AudioPlayerRoute(audioId = -1, appActionsEnabled = false, mediaURI = "content://a"))
		roundTrip(PlayerSubGraph.AudioEditorRoute(audioId = 5, mediaURI = "content://a"))
		roundTrip(PlayerSubGraph.TranscriptionsRoute(audioId = 2))
		roundTrip(AppMetadataSubGraph.AboutRoute)
		roundTrip(AppMetadataSubGraph.LicensesRoute)
		roundTrip(NavDialogs.RenameRecordingDialog(recordingId = 7))
	}

	@Test
	fun `player and editor of same file share store key`() {
		val player = PlayerSubGraph.AudioPlayerRoute(audioId = -1, appActionsEnabled = false, mediaURI = "content://a")
		val editor = PlayerSubGraph.AudioEditorRoute(audioId = -1, mediaURI = "content://a")
		assertEquals(player.sharedStoreKey(), editor.sharedStoreKey())
	}

	@Test
	fun unindexedFilesWithDifferentUrisKeepStoresApart() {
		val first = PlayerSubGraph.AudioPlayerRoute(audioId = -1, mediaURI = "content://a")
		val second = PlayerSubGraph.AudioPlayerRoute(audioId = -1, mediaURI = "content://b")
		assertNotEquals(first.sharedStoreKey(), second.sharedStoreKey())
	}
}
