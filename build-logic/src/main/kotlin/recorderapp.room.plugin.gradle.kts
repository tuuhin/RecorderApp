plugins {
    id("com.android.library")
    id("com.google.devtools.ksp")
    id("androidx.room3")
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

android {
    sourceSets {
        getByName("androidTest").assets.directories += "$projectDir/schemas"
    }
}

dependencies {
    addCatalogDependencies("implementation", "androidx.room.runtime")
    addCatalogDependencies("ksp", "androidx.room.compiler")
    addCatalogDependencies("androidTestImplementation", "androidx.room.testing")
}
