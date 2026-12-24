package com.eva.interactions.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.bookmarks.domain.exceptions.ExportBookMarksFailedException
import com.eva.bookmarks.domain.provider.BookMarksExportRepository
import com.eva.foundation.result.Resource
import com.eva.interactions.R
import com.eva.interactions.domain.ShareRecordingsUtil
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.models.RecordedVoiceModel

internal class ShareRecordingsUtilImpl(
    private val context: Context,
    private val bookMarksExportRepository: BookMarksExportRepository,
) : ShareRecordingsUtil {

    override fun shareAudioFiles(collection: List<RecordedVoiceModel>): Resource<Unit, Exception> {

        val uris = collection.map { item -> item.fileUri.toUri() }

        // "Save as" targets of file managers only accept ACTION_SEND
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = collection.first().mimeType.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }.apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_audio_extra_subject))
        }

        val intentChooser = Intent
            .createChooser(intent, context.getString(R.string.share_intent_choose_title))
            .apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

        return try {
            context.startActivity(intentChooser)
            Resource.Success(Unit)
        } catch (e: ActivityNotFoundException) {
            Resource.Error(e, "No Activity found to share content to")
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e)
        }
    }

    override fun shareAudioFile(audioFileModel: AudioFileModel): Resource<Unit, Exception> {
        val uri = audioFileModel.fileUri.toUri()

        val intent = Intent(Intent.ACTION_SEND).apply {
            setDataAndType(uri, "audio/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_audio_extra_subject))
        }

        val intentChooser = Intent
            .createChooser(intent, context.getString(R.string.share_intent_choose_title))
            .apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

        return try {
            context.startActivity(intentChooser)
            Resource.Success(Unit)
        } catch (e: ActivityNotFoundException) {
            Resource.Error(e, "No Activity found to share content to")
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e)
        }
    }

    override suspend fun shareBookmarksCsv(bookmarks: Collection<AudioBookmarkModel>): Resource<Unit, Exception> {

        val uri = bookMarksExportRepository.invoke(bookmarks.toList())?.toUri()
            ?: return Resource.Error(ExportBookMarksFailedException())

        val intent = Intent(Intent.ACTION_SEND).apply {
            setDataAndType(uri, "text/csv")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val picker = Intent.createChooser(intent, context.getString(R.string.sharing_bookmarks))
            .apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        return try {
            context.startActivity(picker)
            Resource.Success(Unit)
        } catch (e: ActivityNotFoundException) {
            Resource.Error(e, "No Activity found to share content to")
        } catch (e: Exception) {
            e.printStackTrace()
            Resource.Error(e)
        }
    }

    override fun shareFile(uri: String, mimeType: String): Result<Unit> {
        val contentUri = uri.toUri()

        val intent = Intent(Intent.ACTION_SEND).apply {
            setDataAndType(contentUri, mimeType)
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val picker = Intent.createChooser(intent, context.getString(R.string.share_intent_choose_title))
            .apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        return try {
            context.startActivity(picker)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Log.w(TAG, "CANNOT FIND ANY ACTIVITY TO COMPLETE THE REQUEST")
            Result.failure(IllegalStateException("No Activity found to share content with"))
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO SHARE FILE", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "ShareContentProvider"
    }

}
