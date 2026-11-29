plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

dependencies {
    addCatalogDependencies("implementation", "hilt.android")
    addCatalogDependencies("ksp", "hilt.android.compiler", "androidx.hilt.compiler")
    addCatalogDependencies("androidTestImplementation", "hilt.test")
    addCatalogDependencies("kspAndroidTest", "hilt.android.compiler")
}
