plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.recorder"

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {

    // lifecyle service and media3 common
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.media3.common)

    //local
    implementation(project(":data:notifications"))
    implementation(project(":data:recorder-native"))
    implementation(project(":core:foundation"))
    implementation(project(":core:analytics:common"))
    implementation(project(":data:use_case"))
    implementation(project(":data:location-core"))
    implementation(project(":data:datastore"))
    implementation(project(":data:recordings"))
    implementation(project(":data:bookmarks"))
    implementation(project(":data:transcribe-core"))
    implementation(project(":data:transcribe-model-manager"))
    implementation(project(":data:transcribe-offline"))

    testImplementation(libs.mockk)
}
