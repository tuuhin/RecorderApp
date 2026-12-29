plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
	alias(libs.plugins.recorderapp.compose.compiler)
}

android {
	namespace = "com.eva.feature_categories"

	buildFeatures {
		compose = true
	}
}


dependencies {
	//navigation
	implementation(libs.bundles.navigation3)
	implementation(libs.androidx.hilt.navigation.compose)
	//local
	implementation(project(":core:designsystem"))
	implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":core:analytics:common"))
	implementation(project(":data:categories"))
	implementation(project(":data:recordings"))
}
