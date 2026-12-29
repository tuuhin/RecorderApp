plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.telemetry.play"
}

dependencies {
    api(project(":core:telemetry:common"))
    implementation(project(":core:analytics:common"))
    implementation(project(":core:monitoring"))
    implementation(libs.kotlinx.coroutines.core)
}
