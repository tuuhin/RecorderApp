plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.compose.compiler)
}

android {
    namespace = "com.eva.colorpicker"
    buildFeatures {
        compose = true
    }
}

dependencies {
    api(libs.androidx.material3)
    implementation(libs.materialKolor.material3)

    implementation(project(":core:designsystem"))
    implementation(project(":core:fontsprovider:common"))
}
