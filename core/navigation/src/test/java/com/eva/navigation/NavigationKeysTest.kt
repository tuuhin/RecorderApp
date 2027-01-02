package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import com.eva.navigation.decorators.parentKeyId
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
        roundTrip(NavDestinations.VoiceRecorder)
        roundTrip(NavDestinations.VoiceRecordings)
        roundTrip(NavDestinations.TrashRecordings)
        roundTrip(NavDestinations.SearchRecordings)
        roundTrip(NavDestinations.ManageCategories)
        roundTrip(NavDestinations.AudioSettings)
        roundTrip(NavDestinations.TranscriptionSettings)
        roundTrip(NavDestinations.SpeechEnhancementSettings)
        roundTrip(NavDestinations.AppearanceSettings)
        roundTrip(NavDestinations.ProPaywall)
        roundTrip(NavDestinations.ProFeatureExplainerRoute(ProFeature.APPEARANCE))
        roundTrip(NavDestinations.ProFeatureExplainerRoute(ProFeature.ARTWORK))
        roundTrip(NavDestinations.CreateOrUpdateCategory(categoryId = 9))
        roundTrip(NavDestinations.SelectRecordingCategoryRoute(recordingIds = setOf(1, 2, 3)))
        roundTrip(PlayerNavDestinations.AudioPlayerRoute(audioId = 5, appActionsEnabled = true))
        roundTrip(
            PlayerNavDestinations.AudioPlayerRoute(audioId = -1, appActionsEnabled = false, mediaURI = "content://a"),
        )
        roundTrip(PlayerNavDestinations.AudioEditorRoute(audioId = 5, mediaURI = "content://a"))
        roundTrip(PlayerNavDestinations.ArtworkCollageRoute(audioId = 5, mediaURI = "content://a"))
        roundTrip(PlayerNavDestinations.TranscriptionsRoute(audioId = 2))
        roundTrip(PlayerNavDestinations.SimplePlayerRoute(mediaURI = "content://recordings/5"))
        roundTrip(AppMetadataNavDestinations.AboutRoute)
        roundTrip(AppMetadataNavDestinations.LicensesRoute)
        roundTrip(NavDialogs.RenameRecordingDialog(recordingId = 7))
    }

    @Test
    fun `player and editor of same file share store key`() {
        val player =
            PlayerNavDestinations.AudioPlayerRoute(audioId = -1, appActionsEnabled = false, mediaURI = "content://a")
        val editor = PlayerNavDestinations.AudioEditorRoute(audioId = -1, mediaURI = "content://a")
        assertEquals(player.parentKeyId(), editor.parentKeyId())
    }

    @Test
    fun `unindexed files with different uris keep stores apart`() {
        val first = PlayerNavDestinations.AudioPlayerRoute(audioId = -1, mediaURI = "content://a")
        val second = PlayerNavDestinations.AudioPlayerRoute(audioId = -1, mediaURI = "content://b")
        assertNotEquals(first.parentKeyId(), second.parentKeyId())
    }
}
