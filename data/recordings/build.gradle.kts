plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.recordings"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    // activity
    implementation(libs.androidx.activity.compose)
    //local
    implementation(project(":core:foundation"))
    implementation(project(":core:analytics:common"))
    implementation(project(":data:audio-tagger"))
    implementation(project(":data:database"))
    implementation(project(":data:datastore"))
    implementation(project(":data:location-core"))
    implementation(project(":data:categories"))
}
