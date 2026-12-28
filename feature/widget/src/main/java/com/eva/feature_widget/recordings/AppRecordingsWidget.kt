package com.eva.feature_widget.recordings

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import com.eva.feature_widget.data.RefreshWidgetActions
import com.eva.feature_widget.di.WidgetsEntryPoint
import com.eva.feature_widget.recordings.composables.RecordingsWidgetContent
import com.eva.feature_widget.utils.BaseGlanceWidget
import com.eva.feature_widget.utils.RecorderAppWidgetTheme
import com.eva.feature_widget.utils.WidgetPreviewFakes
import com.eva.foundation.intent.IntentConstants
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.foundation.result.Resource
import dagger.hilt.EntryPoints

private val RECORDINGS_WIDGET_SIZES = setOf(
    DpSize(245.dp, 115.dp),
    DpSize(420.dp, 115.dp),
    DpSize(420.dp, 260.dp),
)

internal class AppRecordingsWidget : BaseGlanceWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Responsive(RECORDINGS_WIDGET_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {

        val entryPoint = EntryPoints.get(
            context.applicationContext,
            WidgetsEntryPoint::class.java,
        )

        val recordingsProvider = entryPoint.providesCurrentAppRecordings()

        provideContent {
            val resource by recordingsProvider.invoke().collectAsState(initial = Resource.Loading)

            RecorderAppWidgetTheme {
                RecordingsWidgetContent(
                    resource = resource,
                    onRefresh = actionRunCallback<RefreshWidgetActions>(),
                    modifier = GlanceModifier.clickable(
                        onClick = actionStartActivity(
                            Intent().apply {
                                setClassName(context.applicationContext, IntentConstants.MAIN_ACTIVITY)
                                action = Intent.ACTION_VIEW
                                data = NavDeepLinks.recordingDestinationPattern(context.packageName).toUri()
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                putExtra(
                                    IntentConstants.EXTRA_OPEN_APP_SOURCE,
                                    IntentConstants.EXTRA_SOURCE_RECORDINGS_WIDGET,
                                )
                            },
                        ),
                    ),
                )
            }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            RecorderAppWidgetTheme {
                RecordingsWidgetContent(
                    resource = Resource.Success(
                        data = WidgetPreviewFakes.FAKE_VOICE_RECORDING_MODELS.recordings,
                    ),
                    onRefresh = actionRunCallback<RefreshWidgetActions>(),
                )
            }
        }
    }
}
