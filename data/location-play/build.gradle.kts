plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.location.play"
}

dependencies {
    api(project(":data:location-core"))
    implementation(libs.gms.play.services.location)
    implementation(libs.kotlinx.coroutines.core)
}
