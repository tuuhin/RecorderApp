plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.editor"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {

    // media3
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effects)

    implementation(project(":core:foundation"))
    implementation(project(":data:player"))
    implementation(project(":data:recorder-native"))
    implementation(project(":data:recordings"))
    implementation(project(":data:worker"))
    implementation(project(":data:datastore"))

    androidTestImplementation(libs.assertk)
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.androidx.media3.test.utils)
}
