package com.eva.feature_widget

import android.content.Context
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.testing.unit.assertHasRunCallbackClickAction
import androidx.glance.appwidget.testing.unit.isIndeterminateCircularProgressIndicator
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasClickAction
import androidx.glance.testing.unit.hasContentDescription
import androidx.glance.testing.unit.hasTestTag
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eva.feature_widget.data.RefreshWidgetActions
import com.eva.feature_widget.recordings.composables.RECORDING_SEGMENT_DIVIDER_TAG
import com.eva.feature_widget.recordings.composables.RecordingsWidgetContent
import com.eva.feature_widget.utils.WidgetPreviewFakes
import com.eva.foundation.result.Resource
import kotlin.test.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordingsWidgetContentTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun loading_shows_progress_indicator() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable {
            RecordingsWidgetContent(resource = Resource.Loading, onRefresh = refreshAction())
        }

        onNode(isIndeterminateCircularProgressIndicator()).assertExists()
    }

    @Test
    fun success_shows_title_and_refresh_action() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Success(data = fakeRecordings()),
                onRefresh = refreshAction(),
            )
        }

        onNode(hasText(context.getString(R.string.widget_recordings_title))).assertExists()
        onNode(hasContentDescription(context.getString(R.string.widget_refresh))).assertExists()
        onNode(hasClickAction()).assertHasRunCallbackClickAction<RefreshWidgetActions>()
    }

    @Test
    fun success_shows_every_recording_name() = runGlanceAppWidgetUnitTest {
        setContext(context)
        val recordings = fakeRecordings()
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Success(data = recordings),
                onRefresh = refreshAction(),
            )
        }

        onAllNodes(hasText(recordingName(0))).assertCountEquals(1)
        onAllNodes(hasText(recordingName(1))).assertCountEquals(1)
        onAllNodes(hasText(recordingName(2))).assertCountEquals(1)
    }

    @Test
    fun success_with_favourites_shows_star_for_favourites() = runGlanceAppWidgetUnitTest {
        setContext(context)
        val recordings = fakeRecordings()
            .mapIndexed { index, model -> model.copy(isFavorite = index == 0) }
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Success(data = recordings),
                onRefresh = refreshAction(),
            )
        }

        onAllNodes(hasContentDescription(FAVOURITE_DESCRIPTION)).assertCountEquals(1)
    }

    @Test
    fun success_puts_divider_between_segments() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Success(data = fakeRecordings()),
                onRefresh = refreshAction(),
            )
        }

        onAllNodes(hasTestTag(RECORDING_SEGMENT_DIVIDER_TAG)).assertCountEquals(2)
    }

    @Test
    fun single_recording_has_no_divider() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Success(data = fakeRecordings().take(1)),
                onRefresh = refreshAction(),
            )
        }

        onAllNodes(hasTestTag(RECORDING_SEGMENT_DIVIDER_TAG)).assertCountEquals(0)
    }

    @Test
    fun empty_success_shows_empty_state() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Success(data = emptyList()),
                onRefresh = refreshAction(),
            )
        }

        onNode(hasText(context.getString(R.string.widget_recordings_no_recordings))).assertExists()
    }

    @Test
    fun error_shows_failure_state() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable {
            RecordingsWidgetContent(
                resource = Resource.Error(error = RuntimeException(), message = "disk unavailable"),
                onRefresh = refreshAction(),
            )
        }

        onNode(hasText(context.getString(R.string.recordings_load_failed))).assertExists()
        onNode(hasText("disk unavailable")).assertExists()
    }

    private fun refreshAction(): Action = actionRunCallback<RefreshWidgetActions>()

    private fun fakeRecordings() = List(3) { index ->
        WidgetPreviewFakes.FAKE_VOICE_RECORDING_MODEL.copy(
            id = index.toLong(),
            displayName = recordingName(index),
        )
    }

    private fun recordingName(index: Int) = "Voice_00$index.mp3"

    private companion object {
        const val FAVOURITE_DESCRIPTION = "Favourite"
    }
}
