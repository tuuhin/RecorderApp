pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("ktorLibs") {
            from("io.ktor:ktor-version-catalog:3.6.2")
        }
    }
}

rootProject.name = "RecorderApp"
// app
include(":app")
// core layer
include(":core:designsystem")
include(":core:color-picker")
include(":core:fontsprovider:common")
include(":core:fontsprovider:bundled")
include(":core:fontsprovider:play")
include(":core:navigation")
include(":core:foundation")
include(":core:analytics:common")
include(":core:analytics:telemetry-deck")
include(":core:monitoring")
include(":core:secrets")
include(":core:telemetry:common")
include(":core:telemetry:plain")
include(":core:telemetry:play")
include(":core:billing:common")
include(":core:billing:plain")
include(":core:billing:play")
// data layer
include(":data:location-core")
include(":data:location-plain")
include(":data:location-play")
include(":data:interactions")
include(":data:inapp-language")
include(":data:datastore")
include(":data:database")
include(":data:player")
include(":data:recordings")
include(":data:audio-tagger")
include(":data:recorder")
include(":data:visualizer")
include(":data:transcribe-core")
include(":data:transcribe-model-manager")
include(":data:transcribe-native")
include(":data:recorder-native")
include(":data:worker")
include(":data:bookmarks")
include(":data:transcribe-offline")
include(":data:categories")
include(":data:use_case")
include(":data:compression")
include(":data:archiver")
include(":data:speech-enhancements")
include(":data:editor")
include(":data:player-simple")
include(":data:notifications")
// ui features cons
include(":feature:recorder")
include(":feature:settings")
include(":feature:categories")
include(":feature:recordings")
include(":feature:player")
include(":feature:artwork-editor")
include(":feature:transcriptions")
include(":feature:widget")
include(":feature:editor")
include(":feature:player-shared")
include(":feature:player-simple")
include(":feature:onboarding")
include(":feature:app_metadata")
include(":feature:appearance")
include(":feature:billing")
// testing commons
include(":testing:runtime")
// benchmarking commons
include(":benchmark")
include(":baselineprofile")
