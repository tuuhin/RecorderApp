plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
}

android {
	namespace = "com.eva.interactions"
}

dependencies {
    implementation(project(":core:foundation"))
    implementation(project(":core:designsystem"))
	implementation(project(":data:bookmarks"))
	implementation(project(":data:recordings"))

	// testing
    androidTestImplementation(libs.assertk)
	androidTestImplementation(libs.androidx.espresso.intents)

}
