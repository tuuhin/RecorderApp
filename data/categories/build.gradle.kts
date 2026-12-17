plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
}

android {
	namespace = "com.eva.categories"
}

dependencies {
	implementation(project(":core:ui"))
    implementation(project(":core:foundation"))
	implementation(project(":data:database"))
}
