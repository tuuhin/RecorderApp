plugins {
    alias(libs.plugins.recorderapp.android.library)
    alias(libs.plugins.recorderapp.hilt)
}

android {
    namespace = "com.eva.compression"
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
    implementation(libs.okio)
    androidTestImplementation(libs.assertk)
}
