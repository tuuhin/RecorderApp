package com.eva.feature_widget.data

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.eva.feature_widget.receivers.RecorderWidgetReceiver
import com.eva.feature_widget.receivers.RecordingsWidgetReceiver
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@OptIn(ExperimentalAtomicApi::class)
internal class WidgetPreviewManagerImpl(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : WidgetPreviewManager {

    private val hasAttempted = AtomicBoolean(false)
    private val _widgetManager by lazy { context.getSystemService<AppWidgetManager>() }

    override fun publish() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            Log.d(TAG, "API NOT AVAILABLE")
            return
        }
        if (!hasAttempted.compareAndSet(expectedValue = false, true)) {
            Log.d(TAG, "OPERATION IN PROGRESS")
            return
        }
        scope.launch { publishPreviews() }
            .invokeOnCompletion { hasAttempted.store(false) }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun publishPreviews() {
        val widgetManager = GlanceAppWidgetManager(context)
        receiverClasses
            .filterNot { receiver -> receiver.hasGeneratedPreview() }
            .forEach { receiver ->
                try {
                    val result = widgetManager.setWidgetPreviews(receiver)
                    when (result) {
                        GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_RATE_LIMITED ->
                            Log.w(TAG, "Widget previews are rate limited, retrying on next launch")

                        else -> Log.i(TAG, "Widget previews published for ${receiver.simpleName}")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to set previews for ${receiver.simpleName}", e)
                }
            }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun KClass<out GlanceAppWidgetReceiver>.hasGeneratedPreview(): Boolean {
        val component = ComponentName(context, java)
        val providerInfo = _widgetManager
            ?.installedProviders
            ?.firstOrNull { info -> info.provider == component }
            ?: return false

        return providerInfo.generatedPreviewCategories and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0
    }

    companion object {

        private const val TAG = "WIDGET_PREVIEWS"

        private val receiverClasses = listOf(
            RecorderWidgetReceiver::class,
            RecordingsWidgetReceiver::class,
        )
    }
}
