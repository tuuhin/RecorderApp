package com.eva.feature_widget.receivers

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.feature_widget.recordings.AppRecordingsWidget
import com.eva.foundation.intent.IntentConstants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers

@AndroidEntryPoint
class RecordingsWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var analyticsManager: AnalyticsManager

    override val glanceAppWidget: GlanceAppWidget
        get() = AppRecordingsWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        analyticsManager.track(
            event = AnalyticsEvent.WidgetAdded,
            properties = mapOf(AnalyticsProperty.Widget to WIDGET_NAME),
        )
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        analyticsManager.track(
            event = AnalyticsEvent.WidgetRemoved,
            properties = mapOf(
                AnalyticsProperty.Widget to WIDGET_NAME,
                AnalyticsProperty.Count to appWidgetIds.size,
            ),
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // do stuff to update the widget
        if (intent.action != IntentConstants.ACTION_UPDATE_WIDGET) return
        // update the widget from here
        goAsync(Dispatchers.Main) {
            // do async stuff here
            AppRecordingsWidget().updateAll(context)
        }
    }

    private companion object {
        private const val WIDGET_NAME = "recordings"
    }
}
