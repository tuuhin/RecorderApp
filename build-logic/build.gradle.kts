plugins {
	`kotlin-dsl`
}

group = "com.eva.plugins"

dependencies {

	compileOnly(libs.android.gradlePlugin)
	compileOnly(libs.kotlin.gradlePlugin)
	compileOnly(libs.room.gradlePlugin)
	compileOnly(libs.ksp.gradlePlugin)
	compileOnly(libs.protobuf.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
	compileOnly(libs.compose.compiler.gradlePlugin)
}
