plugins {
    alias(libs.plugins.recorderapp.android.library)
}

android {
    namespace = "com.eva.transcribe_native"
    ndkVersion = libs.versions.android.ndk.get()

    defaultConfig {
        // This module has no Hilt graph, so use the plain runner instead of the
        // convention-provided HiltTestRunner.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += setOf("armeabi-v7a", "arm64-v8a")
            if (providers.gradleProperty("recorderapp.includeX86_64").orNull == "true")
                abiFilters += setOf("x86_64")
        }

        consumerProguardFiles("consumer-rules.keep")

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++20")
                arguments += "-DCMAKE_SYSTEM_VERSION=${libs.versions.android.minSdk.get().toInt()}"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "4.4.5"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    packaging {
        jniLibs {
            // data:speech-enhancements ships its own libonnxruntime.so; the app
            // keeps a single copy via this rule (both modules pin ORT 1.28.2).
            pickFirsts += "**/libonnxruntime.so"
        }
    }

}

dependencies {
    // coroutines (segments flow)
    implementation(libs.kotlinx.coroutines.core)

    // model download
    implementation(ktorLibs.client.core)
    implementation(ktorLibs.client.cio)
    implementation(ktorLibs.client.logging)

    // model management
    implementation(libs.okio)
    implementation(libs.kotlinx.serialization.json)

    // core testing
    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.assertk)
    // android annotations
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.media3.test.utils)
    androidTestImplementation(libs.androidx.media3.extractor)
}
