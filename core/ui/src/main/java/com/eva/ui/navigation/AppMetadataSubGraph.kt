package com.eva.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppMetadataSubGraph {

    @Serializable
    data object NavGraph : AppMetadataSubGraph

    @Serializable
    data object AboutRoute : AppMetadataSubGraph

    @Serializable
    data object ChangelogRoute : AppMetadataSubGraph

    @Serializable
    data object HelpAndFeedbackRoute : AppMetadataSubGraph

    @Serializable
    data object PrivacyRoute : AppMetadataSubGraph

    @Serializable
    data object LicensesRoute : AppMetadataSubGraph
}
