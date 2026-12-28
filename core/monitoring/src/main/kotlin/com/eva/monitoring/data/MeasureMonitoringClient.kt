package com.eva.monitoring.data

import android.content.Context
import android.util.Log
import com.eva.monitoring.domain.MonitoringClient
import com.eva.secrets.BuildConfig
import sh.measure.android.Measure
import sh.measure.android.config.MeasureConfig

internal class MeasureMonitoringClient(
    private val context: Context,
) : MonitoringClient {

    private var initialized = false

    override fun start(): Boolean {
        if (BuildConfig.MEASURE_API_KEY.isBlank() || BuildConfig.MEASURE_API_URL.isBlank()) {
            Log.w(TAG, "FAILED TO READ MEASURE CREDENTIALS")
            return false
        }
        if (!initialized) {
            Log.d(TAG, "INITIALIZING MEASURE INSTANCE")
            Measure.init(context, createConfig())
            initialized = true
        }
        Measure.start()
        return true
    }

    override fun stop() {
        if (initialized) Measure.stop()
    }

    private fun createConfig(): MeasureConfig = MeasureConfig(
        enableLogging = false,
        autoStart = false,
        trackActivityIntentData = false,
        enableFullCollectionMode = false,
        enableDiagnosticMode = false,
        errorFatalTakeScreenshot = false,
        errorFatalReplayEnabled = false,
        errorUnhandledReplayEnabled = false,
        errorHandledReplayEnabled = false,
        anrTakeScreenshot = false,
        layoutSnapshotClickEnabled = false,
        layoutSnapshotScreenViewEnabled = false,
        logAutocollectEnabled = false,
    )

    companion object {
        private const val TAG = "MeasureMonitoringClient"
    }
}
