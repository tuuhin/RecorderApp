import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.requireLibrary(alias: String) = findLibrary(alias).orElseThrow {
    IllegalStateException("Unknown version catalog library alias: '$alias'")
}

internal fun VersionCatalog.requireVersion(alias: String): String = findVersion(alias).orElseThrow {
    IllegalStateException("Unknown version catalog version alias: '$alias'")
}.toString()

internal fun Project.addCatalogDependencies(scope: String, vararg aliases: String) {
    for (alias in aliases)
        dependencies.add(scope, catalog.requireLibrary(alias))
}
