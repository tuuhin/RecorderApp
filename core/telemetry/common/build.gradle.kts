plugins {
    alias(libs.plugins.recorderapp.android.library)
}

android {
    namespace = "com.eva.telemetry.common"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
}
