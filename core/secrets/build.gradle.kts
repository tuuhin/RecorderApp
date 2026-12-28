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

    val postHogApiKey = System.getenv("POST_HOG_API_KEY")
        ?: secrets.getProperty("POST_HOG_API_KEY") ?: ""
    val postHogApiHost = System.getenv("POST_HOG_API_HOST")
        ?: secrets.getProperty("POST_HOG_API_HOST") ?: ""
    val measureApiKey = System.getenv("MEASURE_API_KEY")
        ?: secrets.getProperty("MEASURE_API_KEY") ?: ""
    val measureApiUrl = System.getenv("MEASURE_API_URL")
        ?: secrets.getProperty("MEASURE_API_URL")
        ?: ""

    defaultConfig {
        buildConfigField("String", "POST_HOG_API_KEY", postHogApiKey.toBuildConfigString())
        buildConfigField("String", "POST_HOG_API_HOST", postHogApiHost.toBuildConfigString())
        buildConfigField("String", "MEASURE_API_KEY", measureApiKey.toBuildConfigString())
        buildConfigField("String", "MEASURE_API_URL", measureApiUrl.toBuildConfigString())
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
