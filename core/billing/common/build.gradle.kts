plugins {
    alias(libs.plugins.recorderapp.android.library)
}

android {
    namespace = "com.eva.billing.common"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
}
