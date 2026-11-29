package com.eva.editor.data.transformer

import androidx.media3.common.MimeTypes

internal sealed class AudioAssetWithMimeType(val assetName: String, val mimeType: String, val extension: String) {

    data object FlacAssetFile : AudioAssetWithMimeType("editor_flac.flac", "audio/flac", "flac")
    data object WavAssetFile : AudioAssetWithMimeType("editor_wav.wav", "audio/x-wav", "wav")
    data object AACAssetFile : AudioAssetWithMimeType("editor_mp3.mp3", MimeTypes.AUDIO_MPEG, "mp3")
    data object OggAssetFile : AudioAssetWithMimeType("editor_ogg.ogg", MimeTypes.AUDIO_OGG, "oga")
}
