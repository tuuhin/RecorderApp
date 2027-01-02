plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.feature_player"
    buildFeatures {
        compose = true
    }
}

dependencies {
    //navigation
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    //core
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":core:analytics:common"))
    implementation(project(":core:billing:common"))

    // coil
    implementation(libs.coil.compose)

    //data
    implementation(project(":data:player"))
    implementation(project(":data:bookmarks"))
    implementation(project(":data:recordings"))
    implementation(project(":data:audio-tagger"))
    implementation(project(":data:interactions"))
    implementation(project(":data:datastore"))
    implementation(project(":data:speech-enhancements"))

    // feature
    implementation(project(":feature:artwork-editor"))
    implementation(project(":feature:billing"))
    implementation(project(":feature:player-shared"))
    // ui test for the player
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
