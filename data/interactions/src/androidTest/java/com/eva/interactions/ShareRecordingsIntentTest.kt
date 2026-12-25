package com.eva.interactions

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.bookmarks.domain.provider.BookMarksExportRepository
import com.eva.foundation.result.Resource
import com.eva.interactions.data.ShareRecordingsUtilImpl
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.models.RecordedVoiceModel
import java.io.File
import java.time.LocalDateTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toKotlinLocalDateTime
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.Description
import org.hamcrest.TypeSafeMatcher
import org.junit.Rule
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ShareRecordingsIntentTest {

    lateinit var context: Context
    private lateinit var shareUtil: ShareRecordingsUtilImpl

    @get:Rule
    val intentRule = IntentsRule()

    @BeforeTest
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        shareUtil = ShareRecordingsUtilImpl(
            context,
            object : BookMarksExportRepository {
                override suspend fun invoke(points: List<AudioBookmarkModel>): String {
                    return "content://${context.packageName}.provider/bookmarks.csv"
                }
            },
        )
    }

    private fun File.toContentURI() =
        FileProvider.getUriForFile(context, "${context.packageName}.provider", this)

    private fun chooserSharing(action: String, mimeType: String, uris: List<Uri>) =
        object : TypeSafeMatcher<Intent>() {

            override fun describeTo(description: Description) {
                description.appendText("chooser for $action/$mimeType with readable URIs $uris")
            }

            @Suppress("DEPRECATION")
            override fun matchesSafely(chooser: Intent): Boolean {
                if (chooser.action != Intent.ACTION_CHOOSER) return false
                if (chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK == 0) return false
                if (chooser.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION == 0) return false

                val sendIntent = chooser.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
                    ?: return false

                if (sendIntent.action != action || sendIntent.type != mimeType) return false
                if (sendIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION == 0) return false

                val clip = sendIntent.clipData ?: return false
                if (clip.itemCount != uris.size) return false
                if (uris.indices.any { clip.getItemAt(it).uri != uris[it] }) return false

                return if (action == Intent.ACTION_SEND) {
                    // if single we check the stream
                    (sendIntent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri) == uris.single()
                } else {
                    // otherwise parcelable list extra
                    sendIntent.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM) == uris
                }
            }
        }

    @Test
    fun check_if_sharing_intent_is_shown_for_single_audio_file() = runTest {

        val someFile = withContext(Dispatchers.IO) {
            File(context.cacheDir, "some.mp3").apply { createNewFile() }
        }
        advanceUntilIdle()

        val contentURI = someFile.toContentURI()

        val audioFile = AudioFileModel(
            id = 0L,
            title = "Voice_001",
            displayName = "Voice_001.abc",
            duration = 5.minutes,
            size = 1024 * 20,
            lastModified = LocalDateTime.now().toKotlinLocalDateTime(),
            fileUri = contentURI.toString(),
            mimeType = "audio/mp3",
            path = "",
        )

        try {
            val result = shareUtil.shareAudioFile(audioFile)
            assertTrue(result is Resource.Success, message = "Intent was successfully launched")

            Intents.intended(chooserSharing(Intent.ACTION_SEND, "audio/*", listOf(contentURI)))

        } finally {
            // clear the uri when done
            withContext(Dispatchers.IO) {
                someFile.delete()
            }
        }
    }

    @Test
    fun check_if_sharing_intent_is_shown_for_list_of_recordings() = runTest {

        val someFile = withContext(Dispatchers.IO) {
            File(context.cacheDir, "some.mp3").apply { createNewFile() }
        }
        advanceUntilIdle()

        val contentURI = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            someFile,
        )

        val fakeModel = RecordedVoiceModel(
            id = 0L,
            title = "Voice_001",
            displayName = "Voice_001.abc",
            duration = 5.minutes,
            sizeInBytes = 1024 * 20,
            modifiedAt = LocalDateTime.now().toKotlinLocalDateTime(),
            recordedAt = LocalDateTime.now().toKotlinLocalDateTime(),
            fileUri = contentURI.toString(),
            mimeType = "audio/mp3",
        )

        val models = List(10) { fakeModel.copy(id = it.toLong()) }

        try {
            val result = shareUtil.shareAudioFiles(models)
            assertTrue(result is Resource.Success, message = "Intent was successfully launched")

            Intents.intended(
                chooserSharing(Intent.ACTION_SEND_MULTIPLE, "audio/mp3", List(10) { contentURI }),
            )

        } finally {
            // clear the uri when done
            withContext(Dispatchers.IO) {
                someFile.delete()
            }
        }
    }

    @Test
    fun check_if_sharing_recordings_with_different_mime_types_uses_generic_audio_type() = runTest {
        val someFile = withContext(Dispatchers.IO) {
            File(context.cacheDir, "mixed-mime.mp3").apply { createNewFile() }
        }

        advanceUntilIdle()

        val contentURI = someFile.toContentURI()
        val recording = RecordedVoiceModel(
            id = 0L,
            title = "Voice_001",
            displayName = "Voice_001.mp3",
            duration = 5.minutes,
            sizeInBytes = 1024 * 20,
            modifiedAt = LocalDateTime.now().toKotlinLocalDateTime(),
            recordedAt = LocalDateTime.now().toKotlinLocalDateTime(),
            fileUri = contentURI.toString(),
            mimeType = "audio/mp3",
        )

        try {
            val result = shareUtil.shareAudioFiles(listOf(recording, recording.copy(id = 1L, mimeType = "audio/ogg")))
            assertTrue(result is Resource.Success, message = "Intent was successfully launched")
            Intents.intended(chooserSharing(Intent.ACTION_SEND_MULTIPLE, "audio/*", listOf(contentURI, contentURI)))
        } finally {
            withContext(Dispatchers.IO) { someFile.delete() }
        }
    }

    @Test
    fun check_if_sharing_intent_is_sent_as_single_file_for_one_selected_recording() = runTest {

        val someFile = withContext(Dispatchers.IO) {
            File(context.cacheDir, "some.mp3").apply { createNewFile() }
        }
        advanceUntilIdle()

        val contentURI = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            someFile,
        )

        val fakeModel = RecordedVoiceModel(
            id = 0L,
            title = "Voice_001",
            displayName = "Voice_001.abc",
            duration = 5.minutes,
            sizeInBytes = 1024 * 20,
            modifiedAt = LocalDateTime.now().toKotlinLocalDateTime(),
            recordedAt = LocalDateTime.now().toKotlinLocalDateTime(),
            fileUri = contentURI.toString(),
            mimeType = "audio/mp3",
        )

        try {
            val result = shareUtil.shareAudioFiles(listOf(fakeModel))
            assertTrue(result is Resource.Success, message = "Intent was successfully launched")

            Intents.intended(chooserSharing(Intent.ACTION_SEND, "audio/mp3", listOf(contentURI)))

        } finally {
            // clear the uri when done
            withContext(Dispatchers.IO) {
                someFile.delete()
            }
        }
    }

    @Test
    fun check_sharing_intent_for_bookmarks_shown() = runTest {

        val bookMarks = List(10) {
            AudioBookmarkModel(
                bookMarkId = it.toLong(),
                text = "Some test",
                recordingId = 0,
                timeStamp = LocalTime(0, it),
            )
        }
        val result = shareUtil.shareBookmarksCsv(bookMarks)
        advanceUntilIdle()
        assertTrue(result is Resource.Success, message = "Bookmark intent is launched")

        Intents.intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(
                    `is`(Intent.EXTRA_INTENT),
                    allOf(
                        hasAction(Intent.ACTION_SEND),
                        hasType("text/csv"),
                    ),
                ),
            ),
        )
    }
}
