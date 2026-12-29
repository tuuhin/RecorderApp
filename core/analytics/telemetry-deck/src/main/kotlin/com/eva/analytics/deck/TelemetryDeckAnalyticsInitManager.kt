package com.eva.analytics.deck

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.eva.analytics.base.domain.AnalyticsInitManager
import com.telemetrydeck.sdk.TelemetryDeck
import com.telemetrydeck.sdk.providers.EnvironmentParameterProvider
import com.telemetrydeck.sdk.providers.PlatformContextProvider
import kotlin.uuid.Uuid
import com.eva.secrets.BuildConfig as SecretsBuildConfig

internal class TelemetryDeckAnalyticsInitManager(
    private val context: Context,
) : AnalyticsInitManager {

    private var initialized = false
    private var started = false

    override fun setup(): Boolean {

        val appId = SecretsBuildConfig.TELEMETRYDECK_APP_ID
        val namespace = SecretsBuildConfig.TELEMETRYDECK_NAMESPACE

        if (appId.isBlank() || namespace.isBlank()) {
            Log.w(TAG, "FAILED TO READ TELEMETRY-DECK CREDENTIALS")
            return false
        }

        try {
            Uuid.parse(appId)
        } catch (_: Exception) {
            Log.e(TAG, "FAILED TO PARSE APP ID")
            return false
        }

        if (initialized) {
            Log.d(TAG, "SETUP IS ALREADY READY")
            return true
        }

        initialized = true
        return true
    }

    override fun turnOffDataCollection() {
        if (!started) return
        TelemetryDeck.stop()
        started = false
    }

    override fun turnOnDataCollection() {
        if (started) return
        TelemetryDeck.start(context, createBuilder())
        started = true
    }

    internal fun createBuilder(): TelemetryDeck.Builder = TelemetryDeck.Builder()
        .appID(SecretsBuildConfig.TELEMETRYDECK_APP_ID)
        .namespace(SecretsBuildConfig.TELEMETRYDECK_NAMESPACE)
        .providers(
            listOf(
                EnvironmentParameterProvider(),
                PlatformContextProvider(),
            ),
        )
        .inMemoryOnly(true)
        .sendNewSessionBeganSignal(false)
        .showDebugLogs(isDebuggable())

    private fun isDebuggable(): Boolean =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    companion object {
        private const val TAG = "TelemetryDeckAnalytics"
    }
}
