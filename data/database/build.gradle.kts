plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
	alias(libs.plugins.recorderapp.room)
}
android {
	namespace = "com.eva.database"
}

dependencies {
    implementation(project(":core:foundation"))
	androidTestImplementation(libs.assertk)
}
