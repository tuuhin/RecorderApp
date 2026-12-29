plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.feature_player_simple"

    buildFeatures {
        compose = true
    }
}

dependencies {
    // navigation
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.hilt.navigation.compose)

    // core
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:analytics:common"))

    implementation(project(":data:player"))
    implementation(project(":data:player-simple"))
    implementation(project(":feature:player-shared"))
}
