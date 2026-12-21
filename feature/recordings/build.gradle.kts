plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
	alias(libs.plugins.recorderapp.compose.compiler)
}

android {
	namespace = "com.eva.feature_recordings"

	buildFeatures {
		compose = true
	}
}


dependencies {
	//navigation
	implementation(libs.bundles.navigation3)
	implementation(libs.androidx.navigationevent.compose)
	implementation(libs.androidx.hilt.navigation.compose)
	//icons
	implementation(libs.androidx.icons.extended)

	implementation(project(":core:designsystem"))
	implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))

	implementation(project(":data:datastore"))
	implementation(project(":data:categories"))
	implementation(project(":data:recordings"))
	implementation(project(":data:use_case"))
	implementation(project(":data:interactions"))

	implementation(project(":feature:categories"))
}
