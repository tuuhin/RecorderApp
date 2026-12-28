plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.feature_transcriptions"
    buildFeatures {
        compose = true
    }
}

dependencies {
    //navigation
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    //core
    implementation(project(":core:analytics:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":data:transcribe-offline"))

    //data
    implementation(project(":data:worker"))
    implementation(project(":data:transcribe-model-manager"))
    implementation(project(":data:datastore"))
    implementation(project(":data:recordings"))
    implementation(project(":data:interactions"))
}
