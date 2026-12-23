plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.player_player"
}

dependencies {
    // media3
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.exoplayer)

    implementation(project(":core:foundation"))
    implementation(project(":data:player"))
}
