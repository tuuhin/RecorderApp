package com.eva.navigation.decorators

import com.eva.navigation.PlayerNavDestinations

private fun playerSharedStoreKey(
    audioId: Long,
    mediaURI: String?,
): String = "player/$audioId/${mediaURI.orEmpty()}"

fun PlayerNavDestinations.AudioPlayerRoute.parentKeyId(): String = playerSharedStoreKey(audioId, mediaURI)

fun PlayerNavDestinations.AudioEditorRoute.parentKeyId(): String = playerSharedStoreKey(audioId, mediaURI)
