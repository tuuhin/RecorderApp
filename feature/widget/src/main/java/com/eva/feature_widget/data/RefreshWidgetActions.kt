package com.eva.feature_widget.data

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.eva.feature_widget.recordings.AppRecordingsWidget

internal class RefreshWidgetActions : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        AppRecordingsWidget().update(context, glanceId)
    }
}
