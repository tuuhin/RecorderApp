package com.eva.transcribe_offline.domain.decoder

import android.net.Uri
import kotlinx.coroutines.flow.Flow

interface AudioPcmDecoder {
    fun decode(uri: Uri, sampleRate: Int = 16_000): Flow<PCMChunks>
}
