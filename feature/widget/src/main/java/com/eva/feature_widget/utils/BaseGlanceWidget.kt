package com.eva.feature_widget.utils

import android.appwidget.AppWidgetManager
import android.content.Context
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.getSystemService
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import com.eva.feature_widget.R

private const val TAG = "GLANCE_WIDGET"

internal abstract class BaseGlanceWidget :
    GlanceAppWidget(R.layout.widget_loading_failed_layout) {

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        Log.e(TAG, "Failed to compose widget $glanceId", throwable)

        val widgetManager = context.getSystemService<AppWidgetManager>() ?: return

        val remoteViews = RemoteViews(context.packageName, R.layout.widget_loading_failed_layout)
            .apply {
                setTextViewText(
                    R.id.widget_error_description,
                    throwable.message ?: context.getString(R.string.widget_error_text),
                )
            }

        widgetManager.updateAppWidget(appWidgetId, remoteViews)
    }
}
