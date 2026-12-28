plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.fontsprovider.play"
    buildFeatures {
        compose = true
    }
}

dependencies {
    api(project(":core:fontsprovider:common"))
    implementation(libs.androidx.ui.text.google.fonts)
}
