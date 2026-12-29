plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.feature_app_metadata"
    buildFeatures {
        compose = true
    }
}

dependencies {
    //navigation
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // coil for GitHub image
    implementation(libs.coil.network.ktor3)
    implementation(libs.coil.compose)
    //licenses
    implementation(libs.aboutlibraries.compose.m3)
    //local
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":core:telemetry:common"))
}
