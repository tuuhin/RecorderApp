plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "com.eva.recorderapp.benchmark"
    compileSdk {
        version = release(libs.versions.android.compileSdk.major.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdk.revision.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        testInstrumentationRunner = "androidx.benchmark.junit4.AndroidBenchmarkRunner"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("base") {
            dimension = "distribution"
            buildConfigField("String", "TARGET_APP_PACKAGE", "\"com.eva.recorderapp.benchmark\"")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("String", "TARGET_APP_PACKAGE", "\"com.eva.recorderapp.play.benchmark\"")
        }
        create("fdroid") {
            dimension = "distribution"
            buildConfigField("String", "TARGET_APP_PACKAGE", "\"com.eva.recorderapp.fdroid.benchmark\"")
        }
    }

    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = getByName("debug").signingConfig
            matchingFallbacks += listOf("release")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.benchmark.junit4)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
}

androidComponents {
    beforeVariants(selector().all()) {
        it.enable = it.buildType == "benchmark"
    }
}
