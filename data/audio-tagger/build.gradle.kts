plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.audio_tagger"
}

dependencies {
    implementation(libs.kotlinx.io.core)
    implementation(libs.jaudiotagger.kmp)
}
