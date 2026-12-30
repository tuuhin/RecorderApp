plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.recorder_native"
    ndkVersion = libs.versions.android.ndk.get()

    defaultConfig {
        ndk {
            abiFilters += setOf("armeabi-v7a", "arm64-v8a")
            if (providers.gradleProperty("recorderapp.includeX86_64").orNull == "true")
                abiFilters += setOf("x86_64")
        }

        consumerProguardFiles("consumer-rules.keep")

        externalNativeBuild {
            cmake {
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
}

dependencies {
    // core testing
    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.assertk)
    // android annotations
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.media3.test.utils)
    androidTestImplementation(libs.androidx.media3.extractor)
}
