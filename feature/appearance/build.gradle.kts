plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.feature_appearance"
    buildFeatures {
        compose = true
    }
}

dependencies {
    //navigation
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.palette)
    implementation(libs.coil.compose)

    implementation(project(":core:analytics:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:color-picker"))
    implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":core:billing:common"))
    implementation(project(":feature:billing"))
    implementation(project(":data:datastore"))
    implementation(libs.materialKolor.material3)
}
