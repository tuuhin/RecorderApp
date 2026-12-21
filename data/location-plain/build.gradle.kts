plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.location.plain"
}

dependencies {
    api(project(":data:location-core"))
    implementation(libs.kotlinx.coroutines.core)
}
