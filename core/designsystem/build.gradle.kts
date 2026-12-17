plugins {
	alias(libs.plugins.recorderapp.android.library)
	alias(libs.plugins.recorderapp.hilt)
	alias(libs.plugins.recorderapp.compose.compiler)
}

android {
	namespace = "com.eva.designsystem"
	buildFeatures {
		compose = true
	}
}

dependencies {
	//splashscreen
	implementation(libs.androidx.core.splashscreen)

	//dynamic color
	implementation(libs.materialKolor.material3)

	//dynamic font
	implementation(libs.androidx.ui.text.google.fonts)

	//commons
	api(libs.kotlinx.collections.immutable)
	api(libs.androidx.graphics.shapes)
	//icons
	api(libs.androidx.icons.extended)
}
