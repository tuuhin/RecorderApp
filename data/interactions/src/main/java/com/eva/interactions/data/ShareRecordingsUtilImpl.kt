package com.eva.interactions.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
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
        if (collection.isEmpty()) return Resource.Success(Unit)

        val uris = collection.map { item -> item.fileUri.toUri() }

        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = collection.first().mimeType.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {

            val mimeTypes = collection
                .mapNotNull { it.mimeType.takeIf(String::isNotBlank) }
                .distinct()



            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                // if all are same then distinct will give 1 otherwise use the generic one
                type = when {
                    mimeTypes.size == 1 -> mimeTypes.first()
                    else -> "audio/*"
                }
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }.apply {
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_audio_extra_subject))
            grantReadAccess(uris)
        }

        val intentChooser = Intent
            .createChooser(intent, context.getString(R.string.share_intent_choose_title))
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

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
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_audio_extra_subject))
            grantReadAccess(listOf(uri))
        }

        val intentChooser = Intent
            .createChooser(intent, context.getString(R.string.share_intent_choose_title))
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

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

    private fun Intent.grantReadAccess(uris: List<Uri>) {
        // attaching  clip data to uris
        val clip = ClipData.newRawUri(null, uris.first())
        uris.drop(1).forEach { uri -> clip.addItem(ClipData.Item(uri)) }
        // android needs clip data+ extra stream for preview
        clipData = clip
        // grant temp read permission to the receiving app
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    companion object {
        private const val TAG = "ShareContentProvider"
    }

}
