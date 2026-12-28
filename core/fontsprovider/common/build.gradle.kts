plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.fontsprovider.common"
    buildFeatures {
        compose = true
    }
}
