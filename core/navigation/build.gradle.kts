plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
	alias(libs.plugins.recorderapp.compose.compiler)
	alias(libs.plugins.kotlinx.serialization)
}

android {
	namespace = "com.eva.navigation"
	buildFeatures {
		compose = true
	}
}

dependencies {
	// navigation
	implementation(libs.androidx.navigation.compose)
	api(libs.androidx.navigation3.runtime)
	implementation(libs.androidx.navigation3.ui)
	implementation(libs.androidx.savedstate.compose)
	implementation(libs.kotlinx.serialization.json)

	// hilt viewmodel
	implementation(libs.androidx.hilt.navigation.compose)

	// material 3
	implementation(libs.materialKolor.material3)

	implementation(project(":core:designsystem"))
}
