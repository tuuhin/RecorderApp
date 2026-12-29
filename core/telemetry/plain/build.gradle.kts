plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.telemetry.plain"
}

dependencies {
    api(project(":core:telemetry:common"))
    implementation(libs.kotlinx.coroutines.core)
}
