package com.eva.feature_widget.recorder

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.state.GlanceStateDefinition
import com.eva.feature_widget.di.WidgetsEntryPoint
import com.eva.feature_widget.proto.RecorderWidgetDataProto
import com.eva.feature_widget.recorder.composable.RecorderWidgetContent
import com.eva.feature_widget.recorder.models.RecorderModel
import com.eva.feature_widget.recorder.models.toModel
import com.eva.feature_widget.recorder.repository.RecorderWidgetRepoImpl.Companion.FILE_LOCATION
import com.eva.feature_widget.recorder.repository.RecorderWidgetRepoImpl.Companion.recorderWidgetData
import com.eva.feature_widget.utils.BaseGlanceWidget
import com.eva.feature_widget.utils.RecorderAppWidgetTheme
import com.eva.foundation.intent.IntentConstants
import com.eva.foundation.navigation.NavDeepLinks
import com.eva.recorder.domain.models.RecorderState
import dagger.hilt.EntryPoints
import java.io.File
import kotlinx.datetime.LocalTime

internal class AppRecorderWidget : BaseGlanceWidget() {

    override val sizeMode: SizeMode
        get() = SizeMode.Single

    override val stateDefinition: GlanceStateDefinition<RecorderWidgetDataProto>
        get() = object : GlanceStateDefinition<RecorderWidgetDataProto> {

            override suspend fun getDataStore(context: Context, fileKey: String)
                : DataStore<RecorderWidgetDataProto> = context.recorderWidgetData

            override fun getLocation(context: Context, fileKey: String)
                : File = context.dataStoreFile(FILE_LOCATION)

        }

    override suspend fun provideGlance(context: Context, id: GlanceId): Unit = provideContent {
        val protoState = currentState<RecorderWidgetDataProto>()
        RecorderAppWidgetTheme {
            RecorderWidgetContent(
                model = protoState.toModel(),
                modifier = GlanceModifier
                    .clickable(
                        onClick = actionStartActivity(
                            Intent().apply {
                                setClassName(
                                    context.applicationContext,
                                    IntentConstants.MAIN_ACTIVITY,
                                )
                                action = Intent.ACTION_VIEW
                                data = NavDeepLinks.recorderDestinationPattern(context.packageName).toUri()
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                putExtra(
                                    IntentConstants.EXTRA_OPEN_APP_SOURCE,
                                    IntentConstants.EXTRA_SOURCE_RECORDER_WIDGET,
                                )
                            },
                        ),
                    ),
            )
        }
    }


    override suspend fun providePreview(context: Context, widgetCategory: Int): Unit = provideContent {
        RecorderAppWidgetTheme {
            RecorderWidgetContent(
                model = RecorderModel(
                    state = RecorderState.RECORDING,
                    time = LocalTime.fromSecondOfDay(5),
                ),
            )
        }
    }


    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        EntryPoints.get(context.applicationContext, WidgetsEntryPoint::class.java)
            .providesRecorderWidgetRepo()
            .resetRecorderWidget()
    }
}
