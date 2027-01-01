plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.features.billing"
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)

    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":core:billing:common"))
}
