import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("com.android.library")
}

android {
    compileSdk {
        version = release(catalog.requireVersion("android.compileSdk.major").toInt()) {
            minorApiLevel = catalog.requireVersion("android.compileSdk.revision").toInt()
        }
    }

    defaultConfig {
        minSdk = catalog.requireVersion("android.minSdk").toInt()
        testInstrumentationRunner = Constants.TEST_RUNNER_CLASS_NAME
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    addCatalogDependencies(
        "implementation",
        "androidx.core.ktx",
        "androidx.lifecycle.runtime.ktx",
        "androidx.activity.compose",
    )
    addCatalogDependencies(
        "testImplementation",
        "junit",
        "kotlin.test",
        "kotlin.test.junit",
        "kotlinx.coroutines.test",
        "turbine",
    )
    addCatalogDependencies(
        "androidTestImplementation",
        "androidx.junit",
        "androidx.espresso.core",
        "kotlin.test",
        "kotlin.test.junit",
        "kotlinx.coroutines.test",
        "turbine",
    )
    // include the testing runtime module
    add("androidTestImplementation", project(":testing:runtime"))
}
