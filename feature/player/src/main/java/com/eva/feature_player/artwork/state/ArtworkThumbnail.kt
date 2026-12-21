package com.eva.feature_player.artwork.state

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap

@Stable
internal data class ArtworkThumbnail(
    val bitmap: ImageBitmap,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ArtworkThumbnail) return false
        return bitmap == other.bitmap && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = bitmap.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}
