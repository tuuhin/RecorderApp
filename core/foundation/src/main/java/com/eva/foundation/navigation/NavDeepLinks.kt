package com.eva.foundation.navigation

object NavDeepLinks {
    private const val SCHEME = "app"

    fun baseUri(packageName: String) = "$SCHEME://$packageName"

    fun recorderDestinationPattern(packageName: String) = baseUri(packageName)

    fun recordingDestinationPattern(packageName: String) = "${baseUri(packageName)}/recordings"

    fun playerDestinationPattern(packageName: String) =
        "${baseUri(packageName)}/player/{audioId}?show_actions={actions}"

    fun audioPlayerDestinationUri(packageName: String, id: Long) =
        "${baseUri(packageName)}/player/$id?show_actions=true"
}
