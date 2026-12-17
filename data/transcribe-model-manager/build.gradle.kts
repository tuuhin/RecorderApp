plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.kotlinx.serialization)
}

android {
    namespace = "com.eva.transcribe_models"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:foundation"))
    implementation(project(":data:database"))
    implementation(project(":data:archiver"))
    // coroutines
    implementation(libs.kotlinx.coroutines.core)
    // ktor
    implementation(ktorLibs.client.core)
    implementation(ktorLibs.client.okhttp)
    implementation(ktorLibs.client.logging)
    // okio
    implementation(libs.okio)
    // serialization
    implementation(libs.kotlinx.serialization.json)
}
