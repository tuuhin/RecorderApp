package com.eva.analytics.base

/**
 * Shared property keys used across analytics events.
 *
 * Only attach non-sensitive values (enums, booleans, counts, formats). Never attach recording names,
 * search queries, file paths, error messages, or user identifiers.
 */
sealed class AnalyticsProperty(open val propertyName: String) {
    data object Action : AnalyticsProperty("action")
    data object Codec : AnalyticsProperty("codec")
    data object Count : AnalyticsProperty("count")
    data object Direction : AnalyticsProperty("direction")
    data object Enabled : AnalyticsProperty("enabled")
    data object Engine : AnalyticsProperty("engine")
    data object Filter : AnalyticsProperty("filter")
    data object Format : AnalyticsProperty("format")
    data object Index : AnalyticsProperty("index")
    data object Language : AnalyticsProperty("language")
    data object Locale : AnalyticsProperty("locale")
    data object Mode : AnalyticsProperty("mode")
    data object ModelId : AnalyticsProperty("model_id")
    data object Page : AnalyticsProperty("page")
    data object PaletteStyle : AnalyticsProperty("palette_style")
    data object Permission : AnalyticsProperty("permission")
    data object Preference : AnalyticsProperty("preference")
    data object Quality : AnalyticsProperty("quality")
    data object Reason : AnalyticsProperty("reason")
    data object Screen : AnalyticsProperty("screen")
    data object SeedColor : AnalyticsProperty("seed_color")
    data object SortBy : AnalyticsProperty("sort_by")
    data object SortOrder : AnalyticsProperty("sort_order")
    data object Source : AnalyticsProperty("source")
    data object Speed : AnalyticsProperty("speed")
    data object Step : AnalyticsProperty("step")
    data object ThemeMode : AnalyticsProperty("theme_mode")
    data object Value : AnalyticsProperty("value")
    data object Widget : AnalyticsProperty("widget")

    data class Custom(override val propertyName: String) : AnalyticsProperty(propertyName) {
        init {
            require(propertyName.isNotBlank()) { "Analytics property name cannot be blank" }
        }
    }
}
