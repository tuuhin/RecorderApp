plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.use_notifications"
}

dependencies {
    implementation(project(":core:foundation"))
}
