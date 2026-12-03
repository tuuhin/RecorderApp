plugins {
    alias(libs.plugins.recorderapp.android.library)
}

android {
    namespace = "com.eva.archiver"
    ndkVersion = libs.versions.android.ndk.get()

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.keep")

        ndk {
            abiFilters.addAll(setOf("armeabi-v7a", "arm64-v8a"))
        }

        externalNativeBuild {
            cmake {
                arguments += "-DCMAKE_SYSTEM_VERSION=${libs.versions.android.minSdk.get().toInt()}"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

dependencies {
    implementation(libs.okio)
    implementation(project(":data:compression"))
    androidTestImplementation(libs.assertk)
}
