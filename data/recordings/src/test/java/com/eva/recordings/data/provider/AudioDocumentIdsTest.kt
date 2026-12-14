package com.eva.recordings.data.provider

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioDocumentIdsTest {

    private val primaryRoot = "/storage/emulated/0"

    @Test
    fun `audio document id is parsed`() {
        assertEquals(123L, AudioDocumentIds.audioIdFromMediaDocumentId("audio:123"))
        assertEquals(987654321L, AudioDocumentIds.audioIdFromMediaDocumentId("audio:987654321"))
    }

    @Test
    fun `non audio document ids are rejected`() {
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("video:123"))
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("image:123"))
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("123"))
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("msf:123"))
    }

    @Test
    fun `malformed audio document ids are rejected`() {
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("audio:"))
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("audio:abc"))
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("audio:0"))
        assertNull(AudioDocumentIds.audioIdFromMediaDocumentId("audio:-5"))
    }

    @Test
    fun `primary and home external storage documents map onto primary storage`() {
        assertEquals(
            "$primaryRoot/Music/song.mp3",
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = "primary:Music/song.mp3",
                primaryStorageRoot = primaryRoot,
            ),
        )
        assertEquals(
            "$primaryRoot/Download/voice note.m4a",
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = "home:Download/voice note.m4a",
                primaryStorageRoot = primaryRoot,
            ),
        )
    }

    @Test
    fun `removable external storage documents map onto the volume storage root`() {
        assertEquals(
            "/storage/1A2B-3C4D/Music/song.mp3",
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = "1A2B-3C4D:Music/song.mp3",
                primaryStorageRoot = primaryRoot,
            ),
        )
    }

    @Test
    fun `malformed external storage documents are rejected`() {
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = "primary",
                primaryStorageRoot = primaryRoot,
            ),
        )
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = "primary:",
                primaryStorageRoot = primaryRoot,
            ),
        )
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = ":Music/song.mp3",
                primaryStorageRoot = primaryRoot,
            ),
        )
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = EXTERNAL_STORAGE_AUTHORITY,
                documentId = "",
                primaryStorageRoot = primaryRoot,
            ),
        )
    }

    @Test
    fun `downloads raw documents map onto their file path`() {
        assertEquals(
            "/storage/emulated/0/Download/song.mp3",
            AudioDocumentIds.filePathFromDocument(
                authority = DOWNLOADS_AUTHORITY,
                documentId = "raw:/storage/emulated/0/Download/song.mp3",
                primaryStorageRoot = primaryRoot,
            ),
        )
    }

    @Test
    fun `downloads documents without a raw path are rejected`() {
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = DOWNLOADS_AUTHORITY,
                documentId = "1234",
                primaryStorageRoot = primaryRoot,
            ),
        )
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = DOWNLOADS_AUTHORITY,
                documentId = "raw:",
                primaryStorageRoot = primaryRoot,
            ),
        )
    }

    @Test
    fun `documents of other providers are not mapped to a file path`() {
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = "com.google.android.apps.docs.storage",
                documentId = "primary:Music/song.mp3",
                primaryStorageRoot = primaryRoot,
            ),
        )
        assertNull(
            AudioDocumentIds.filePathFromDocument(
                authority = null,
                documentId = "primary:Music/song.mp3",
                primaryStorageRoot = primaryRoot,
            ),
        )
    }

    @Test
    fun `mount point paths are normalized to storage paths`() {
        assertEquals(
            "/storage/1A2B-3C4D/Music/song.mp3",
            AudioDocumentIds.normalizeStoragePath("/mnt/media_rw/1A2B-3C4D/Music/song.mp3"),
        )
        assertEquals(
            "/storage/emulated/0/Music/song.mp3",
            AudioDocumentIds.normalizeStoragePath("/data/media/0/Music/song.mp3"),
        )
    }

    @Test
    fun `already normalized or unrelated paths are left untouched`() {
        assertEquals(
            "/storage/emulated/0/Music/song.mp3",
            AudioDocumentIds.normalizeStoragePath("/storage/emulated/0/Music/song.mp3"),
        )
        assertEquals(
            "/storage/1A2B-3C4D/Music/song.mp3",
            AudioDocumentIds.normalizeStoragePath("/storage/1A2B-3C4D/Music/song.mp3"),
        )
        assertEquals(
            "/mnt/media_rw_backup/Music/song.mp3",
            AudioDocumentIds.normalizeStoragePath("/mnt/media_rw_backup/Music/song.mp3"),
        )
    }

    @Test
    fun `only media store and media documents authorities are trusted`() {
        assertTrue(AudioDocumentIds.isMediaStoreBackedAuthority("media"))
        assertTrue(AudioDocumentIds.isMediaStoreBackedAuthority("com.android.providers.media.documents"))
        assertFalse(AudioDocumentIds.isMediaStoreBackedAuthority("com.android.externalstorage.documents"))
        assertFalse(AudioDocumentIds.isMediaStoreBackedAuthority("com.google.android.apps.docs.storage"))
        assertFalse(AudioDocumentIds.isMediaStoreBackedAuthority(null))
    }

    companion object {
        private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
        private const val DOWNLOADS_AUTHORITY = "com.android.providers.downloads.documents"
    }
}
