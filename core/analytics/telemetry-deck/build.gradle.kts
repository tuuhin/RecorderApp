plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.analytics.telemetry.deck"
}

dependencies {
    api(project(":core:analytics:common"))
    implementation(project(":core:secrets"))
    implementation(libs.telemetrydeck.kotlin.sdk)
}
