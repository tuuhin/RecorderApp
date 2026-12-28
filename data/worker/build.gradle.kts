plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
}

android {
	namespace = "com.eva.worker"
}

dependencies {
	// work manager
	implementation(libs.work.runtime.ktx)
	implementation(libs.androidx.hilt.work)
	//local
    implementation(project(":data:notifications"))
    implementation(project(":core:foundation"))
    implementation(project(":core:analytics:common"))
	implementation(project(":core:designsystem"))
	implementation(project(":data:recordings"))
    implementation(project(":data:transcribe-model-manager"))
    implementation(project(":data:transcribe-offline"))
    implementation(project(":data:speech-enhancements"))
}
