plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.transcribe_offline"

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(project(":core:foundation"))
    implementation(project(":data:database"))
    implementation(project(":data:recordings"))
    implementation(project(":data:transcribe-core"))
    implementation(project(":data:transcribe-model-manager"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.assertk)
    androidTestImplementation(libs.turbine)
    androidTestImplementation(libs.assertk)
    androidTestImplementation(libs.androidx.room.runtime)
}
