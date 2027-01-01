import java.util.Properties

plugins {
    alias(libs.plugins.recorderapp.android.library)
}

android {
    namespace = "com.eva.secrets"

    val secrets = Properties().apply {
        val file = project.file("secrets.properties")
        if (!file.exists()) return@apply
        file.inputStream().use(::load)
    }

    val telemetryDeckAppId = System.getenv("TELEMETRYDECK_APP_ID")
        ?: secrets.getProperty("TELEMETRYDECK_APP_ID") ?: ""
    val telemetryDeckNamespace = System.getenv("TELEMETRYDECK_NAMESPACE")
        ?: secrets.getProperty("TELEMETRYDECK_NAMESPACE") ?: ""
    val measureApiKey = System.getenv("MEASURE_API_KEY")
        ?: secrets.getProperty("MEASURE_API_KEY") ?: ""
    val measureApiUrl = System.getenv("MEASURE_API_URL")
        ?: secrets.getProperty("MEASURE_API_URL")
        ?: ""
    val revenueCatApiKey = System.getenv("REVENUECAT_API_KEY")
        ?: secrets.getProperty("REVENUECAT_API_KEY")
        ?: ""

    defaultConfig {
        buildConfigField("String", "TELEMETRYDECK_APP_ID", telemetryDeckAppId.toBuildConfigString())
        buildConfigField("String", "TELEMETRYDECK_NAMESPACE", telemetryDeckNamespace.toBuildConfigString())
        buildConfigField("String", "MEASURE_API_KEY", measureApiKey.toBuildConfigString())
        buildConfigField("String", "MEASURE_API_URL", measureApiUrl.toBuildConfigString())
        buildConfigField("String", "REVENUECAT_API_KEY", revenueCatApiKey.toBuildConfigString())
        manifestPlaceholders["MEASURE_API_KEY"] = measureApiKey
        manifestPlaceholders["MEASURE_API_URL"] = measureApiUrl
    }

    buildFeatures {
        buildConfig = true
    }
}

private fun String.toBuildConfigString(): String = buildString {
    append('"')
    append(
        replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r"),
    )
    append('"')
}
