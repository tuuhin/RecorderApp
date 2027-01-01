plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.billing.plain"
}

dependencies {
    api(project(":core:billing:common"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
}
