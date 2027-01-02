package com.eva.recorderapp

import android.app.Application
import android.os.StrictMode
import androidx.compose.runtime.Composer
import androidx.compose.runtime.tooling.ComposeStackTraceMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.util.DebugLogger
import com.eva.billing.domain.BillingManager
import com.eva.feature_widget.data.WidgetPreviewManager
import com.eva.interactions.domain.AppShortcutFacade
import com.eva.notifications.domain.NotificationChannelFactory
import com.eva.telemetry.domain.TelemetryConsentManager
import com.eva.worker.RemoveTrashRecordingWorker
import com.eva.worker.UpdateRecordingPathWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class RecorderApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var notificationChannelFactory: NotificationChannelFactory

    @Inject
    lateinit var shortcutFacade: AppShortcutFacade

    @Inject
    lateinit var widgetPreviewManager: WidgetPreviewManager

    @Inject
    lateinit var telemetryConsentManager: TelemetryConsentManager

    @Inject
    lateinit var billingManager: BillingManager


    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val builder = ImageLoader.Builder(context)
            .crossfade(true)

        // only add the debug logger in debug builds
        if (BuildConfig.DEBUG) builder.logger(DebugLogger())

        // base config
        builder.diskCachePolicy(CachePolicy.ENABLED)
        builder.memoryCachePolicy(CachePolicy.DISABLED)

        return builder.build()
    }

    override fun onCreate() {
        super.onCreate()

        enableComposeStackTrace()
        enableStrictMode()

        // prepares notification channels
        notificationChannelFactory.prepareNotificationChannels()

        //shortcuts
        shortcutFacade.createRecordingsShortCut()

        //start workers
        RemoveTrashRecordingWorker.startRepeatWorker(applicationContext)
        // update path worker
        UpdateRecordingPathWorker.startWorker(applicationContext)
        // publish widget previews for launchers that support generated previews
        widgetPreviewManager.publish()

        syncTelemetryConsent()
        initializeBilling()
    }

    private fun initializeBilling() = applicationScope.launch {
        // prepare billing sdks and refresh user billing status
        billingManager.initialize()
        billingManager.refreshStatus()
    }

    private fun syncTelemetryConsent() = applicationScope.launch {
        // read telemetry status and apply it so that telemetry manager can be enabled if allowed
        if (!telemetryConsentManager.isTelemetryAvailable) return@launch
        telemetryConsentManager.applySavedConsent()
    }

    private fun enableComposeStackTrace() {
        if (!BuildConfig.DEBUG) return
        Composer.setDiagnosticStackTraceMode(ComposeStackTraceMode.SourceInformation)
    }

    private fun enableStrictMode() {
        if (!BuildConfig.DEBUG) return
        // thread policy
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectAll()  // Detect all thread violations
                .penaltyLog() // Log to console
                .build(),
        )

        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectAll()  // Detect all VM violations
                .penaltyLog()
                .build(),
        )
    }
}
