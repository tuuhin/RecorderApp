import com.android.build.api.dsl.ApkSigningConfig
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // custom plugins
    alias(libs.plugins.recorderapp.hilt)
    alias(libs.plugins.recorderapp.compose.compiler)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.aboutlibraries)
}

android {
    namespace = "com.eva.recorderapp"
    compileSdk {
        version = release(libs.versions.android.compileSdk.major.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdk.revision.get().toInt()
        }
    }
    ndkVersion = libs.versions.android.ndk.get()

    defaultConfig {
        applicationId = "com.eva.recorderapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.compileSdk.major.get().toInt()
        versionCode = 21
        versionName = "1.6.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("base") {
            dimension = "distribution"
        }
        create("play") {
            dimension = "distribution"
            applicationIdSuffix = ".play"
        }
        create("fdroid") {
            dimension = "distribution"
            applicationIdSuffix = ".fdroid"
        }
    }

    androidResources {
        // will auto generate and add locale config
        generateLocaleConfig = true
        localeFilters.addAll(
            setOf(
                "bn", "hi", "tr", "es", "de",
                "ru", "fr", "uk",
                "pt-rBR", "pt-rPT",
                "zh-rCN", "zh-rTW",
                "ko", "ja", "id",
                "vi", "es-rES", "bn-rBD", "bn-rIN", "fr-rCA", "de-rCH",
                "ar", "ar-rSA", "ar-rEG",
            ),
        )
    }

    signingConfigs {
        createReleaseConfig()
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            // using the release config if not configured unsigned apk
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
        }

        create("benchmark") {
            // initiate with the release build
            initWith(buildTypes.getByName("release"))
            applicationIdSuffix = ".benchmark"
            // signed with debug key
            signingConfig = signingConfigs.findByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
            isProfileable = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            // data:transcribe-native (sherpa-onnx) and data:speech-enhancements
            // both ship libonnxruntime.so, pinned to the same ORT version (1.28.2) and keep exactly one instance
            pickFirsts += "**/libonnxruntime.so"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

aboutLibraries {
    collect {
        configPath = file("config")
    }
}

baselineProfile {
    // one merged profile for every variant (release + benchmark),
    // output to src/main/generated/baselineProfiles
    mergeIntoMain = true
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    // profile
    implementation(libs.coil.core)
    implementation(libs.androidx.profileinstaller)

    implementation(project(":core:foundation"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":data:notifications"))
    implementation(project(":data:worker"))
    implementation(project(":data:interactions"))
    implementation(project(":data:datastore"))
    implementation(project(":data:recordings"))
    implementation(project(":feature:categories"))
    implementation(project(":feature:player"))
    implementation(project(":feature:player-simple"))
    implementation(project(":feature:transcriptions"))
    implementation(project(":feature:recorder"))
    implementation(project(":feature:recordings"))
    implementation(project(":feature:editor"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:widget"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:app_metadata"))
    implementation(project(":feature:appearance"))
    implementation(project(":core:fontsprovider:common"))
    // analytics
    implementation(project(":core:analytics:common"))
    add("playImplementation", project(":core:analytics:telemetry-deck", ":core:analytics:telemetry-deck"))
    // monitoring
    add("playImplementation", project(":core:monitoring"))
    // telemetry consent
    implementation(project(":core:telemetry:common"))
    add("baseImplementation", project(":core:telemetry:plain"))
    add("playImplementation", project(":core:telemetry:play"))
    add("fdroidImplementation", project(":core:telemetry:plain"))
    // location
    add("baseImplementation", project(":data:location-plain"))
    add("playImplementation", project(":data:location-play"))
    add("fdroidImplementation", project(":data:location-plain"))
    // fonts
    add("baseImplementation", project(":core:fontsprovider:bundled"))
    add("playImplementation", project(":core:fontsprovider:play"))
    add("fdroidImplementation", project(":core:fontsprovider:bundled"))
    // android testing
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.assertk)
    // baseline profile producer module
    baselineProfile(project(":baselineprofile"))
    // leakcanary
    debugImplementation(libs.leakcanary)
}


fun NamedDomainObjectContainer<out ApkSigningConfig>.createReleaseConfig() {
    val keySecretFile = project.file("keystore.properties")

    var storeFileName: String? = null
    var keyAlias: String? = null
    var keyPassword: String? = null
    var storePassword: String? = null

    // first check if keystore exists in the root project
    if (keySecretFile.exists()) {
        val properties = Properties()
        keySecretFile.inputStream().use { properties.load(it) }
        storeFileName = properties.getProperty("STORE_FILE_NAME")
        keyAlias = properties.getProperty("KEY_ALIAS")
        keyPassword = properties.getProperty("KEY_PASSWORD")
        storePassword = properties.getProperty("STORE_PASSWORD")
    }

    // if not found fallback to env
    if (storeFileName.isNullOrBlank()) storeFileName = System.getenv("STORE_FILE_NAME")
    if (keyAlias.isNullOrBlank()) keyAlias = System.getenv("KEY_ALIAS")
    if (keyPassword.isNullOrBlank()) keyPassword = System.getenv("KEY_PASSWORD")
    if (storePassword.isNullOrBlank()) storePassword = System.getenv("STORE_PASSWORD")

    // finally search for the jks file
    val jksFile = storeFileName?.takeIf { it.isNotBlank() }?.let(project::file)

    val propertiesOk = !keyAlias.isNullOrBlank() && !keyPassword.isNullOrBlank() && !storePassword.isNullOrBlank()
    val isJskFileOk = jksFile?.exists() == true

    if (!propertiesOk || !isJskFileOk) return

    // Create the release config
    create("release") {
        storeFile = jksFile
        this.keyAlias = keyAlias
        this.keyPassword = keyPassword
        this.storePassword = storePassword
    }
}
