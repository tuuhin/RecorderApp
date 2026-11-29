plugins {
    id("org.jetbrains.kotlin.plugin.compose")
}

composeCompiler {
    val compilerReportDirectory = layout.buildDirectory.dir("compose_compiler")
    reportsDestination.set(compilerReportDirectory)
    metricsDestination.set(compilerReportDirectory)

    stabilityConfigurationFiles.add(
        layout.projectDirectory.file(rootDir.resolve("stability_config.conf").path),
    )
}

dependencies {
    addCatalogDependencies(
        "implementation",
        "androidx.ui",
        "androidx.ui.graphics",
        "androidx.ui.tooling.preview",
        "androidx.material3",
    )
    addCatalogDependencies(
        "debugImplementation",
        "androidx.ui.tooling",
        "androidx.ui.test.manifest",
    )

    // compose platform
    val composeBom = platform(catalog.requireLibrary("androidx.compose.bom").get())
    add("implementation", composeBom)
    add("androidTestImplementation", composeBom)
}
