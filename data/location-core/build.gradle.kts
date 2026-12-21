plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.location"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
}
