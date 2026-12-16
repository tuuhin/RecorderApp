package com.eva.feature_widget

import android.content.Context
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescription
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eva.feature_widget.recorder.composable.RecorderWidgetContent
import com.eva.feature_widget.recorder.models.RecorderModel
import com.eva.recorder.domain.models.RecorderState
import kotlin.test.Test
import kotlinx.datetime.LocalTime
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecorderWidgetContentTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun recording_shows_elapsed_time() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { RecorderWidgetContent(model = model(RecorderState.RECORDING)) }

        onNode(hasText(ELAPSED_TIME)).assertExists()
    }

    @Test
    fun recording_shows_recording_state() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { RecorderWidgetContent(model = model(RecorderState.RECORDING)) }

        onNode(hasText(context.getString(R.string.recorder_state_recording))).assertExists()
        onNode(hasText(context.getString(R.string.recorder_state_paused))).assertDoesNotExist()
    }

    @Test
    fun paused_shows_paused_state() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { RecorderWidgetContent(model = model(RecorderState.PAUSED)) }

        onNode(hasText(context.getString(R.string.recorder_state_paused))).assertExists()
        onNode(hasText(context.getString(R.string.recorder_state_recording))).assertDoesNotExist()
    }

    @Test
    fun idle_shows_elapsed_time_without_state_label() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { RecorderWidgetContent(model = model(RecorderState.IDLE)) }

        onNode(hasText(ELAPSED_TIME)).assertExists()
        onNode(hasText(context.getString(R.string.recorder_state_recording))).assertDoesNotExist()
        onNode(hasText(context.getString(R.string.recorder_state_paused))).assertDoesNotExist()
    }

    @Test
    fun widget_icon_has_content_description() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { RecorderWidgetContent(model = model(RecorderState.IDLE)) }

        onNode(hasContentDescription(context.getString(R.string.widget_recorder_widget)))
            .assertExists()
    }

    private fun model(state: RecorderState) =
        RecorderModel(state = state, time = LocalTime.fromSecondOfDay(5))

    private companion object {
        // 5 seconds formatted with LocalTimeFormats.LOCALTIME_FORMAT_MM_SS
        const val ELAPSED_TIME = "00:05"
    }
}
