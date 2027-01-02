plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
	alias(libs.plugins.recorderapp.compose.compiler)
}

android {
	namespace = "com.eva.feature_settings"
	buildFeatures {
		compose = true
	}
}


dependencies {
	//navigation
	implementation(libs.bundles.navigation3)
	implementation(libs.androidx.hilt.navigation.compose)

    implementation(project(":core:analytics:common"))
	implementation(project(":core:designsystem"))
	implementation(project(":core:navigation"))
    implementation(project(":core:foundation"))
    implementation(project(":core:billing:common"))
    implementation(project(":data:inapp-language"))
    implementation(project(":data:recordings"))
    implementation(project(":data:datastore"))
    implementation(project(":data:transcribe-model-manager"))
    implementation(project(":data:speech-enhancements"))
    implementation(project(":data:worker"))
    implementation(project(":feature:billing"))
}
