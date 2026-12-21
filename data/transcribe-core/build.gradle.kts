plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.transcribe_core"

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    sourceSets {
        getByName("androidTest") {
            // using the same assets from transcribe native
            assets.directories += rootProject.file("data/transcribe-native/src/androidTest/assets").path
        }
    }
}

dependencies {
    implementation(project(":core:foundation"))
    implementation(project(":data:transcribe-model-manager"))
    implementation(project(":data:transcribe-native"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.okio)
}
