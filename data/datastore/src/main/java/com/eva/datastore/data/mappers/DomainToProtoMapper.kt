package com.eva.datastore.data.mappers

import com.eva.datastore.domain.enums.AppPaletteStyle
import com.eva.datastore.domain.enums.AppThemeMode
import com.eva.datastore.domain.enums.AudioFileNamingFormat
import com.eva.datastore.domain.enums.RecordQuality
import com.eva.datastore.domain.enums.RecordingEncoders
import com.eva.datastore.proto.NamingFormatProto
import com.eva.datastore.proto.PaletteStyleProto
import com.eva.datastore.proto.RecorderEncodingFormatsProto
import com.eva.datastore.proto.RecorderQualityProto
import com.eva.datastore.proto.ThemeModeProto

internal val RecordQuality.toProto: RecorderQualityProto
    get() = when (this) {
        RecordQuality.HIGH -> RecorderQualityProto.QUALITY_HIGH
        RecordQuality.NORMAL -> RecorderQualityProto.QUALITY_NORMAL
        RecordQuality.LOW -> RecorderQualityProto.QUALITY_LOW
    }

internal val AudioFileNamingFormat.toProto: NamingFormatProto
    get() = when (this) {
        AudioFileNamingFormat.DATE_TIME -> NamingFormatProto.FORMAT_VIA_DATE
        AudioFileNamingFormat.COUNT -> NamingFormatProto.FORMAT_VIA_COUNT
    }

internal val RecordingEncoders.toProto: RecorderEncodingFormatsProto
    get() = when (this) {
        RecordingEncoders.AMR_NB -> RecorderEncodingFormatsProto.ENCODER_AMR_NB
        RecordingEncoders.AMR_WB -> RecorderEncodingFormatsProto.ENCODER_AMR_WB
        RecordingEncoders.ACC -> RecorderEncodingFormatsProto.ENCODER_ACC
        RecordingEncoders.OPTUS -> RecorderEncodingFormatsProto.ENCODER_OPTUS
        RecordingEncoders.WAV -> RecorderEncodingFormatsProto.ENCODER_WAV
        RecordingEncoders.FLAC -> RecorderEncodingFormatsProto.ENCODER_FLAC
    }

internal val AppThemeMode.toProto: ThemeModeProto
    get() = when (this) {
        AppThemeMode.SYSTEM -> ThemeModeProto.THEME_MODE_SYSTEM
        AppThemeMode.LIGHT -> ThemeModeProto.THEME_MODE_LIGHT
        AppThemeMode.DARK -> ThemeModeProto.THEME_MODE_DARK
    }

internal val AppPaletteStyle.toProto: PaletteStyleProto
    get() = when (this) {
        AppPaletteStyle.TONAL_SPOT -> PaletteStyleProto.PALETTE_STYLE_TONAL_SPOT
        AppPaletteStyle.VIBRANT -> PaletteStyleProto.PALETTE_STYLE_VIBRANT
        AppPaletteStyle.EXPRESSIVE -> PaletteStyleProto.PALETTE_STYLE_EXPRESSIVE
        AppPaletteStyle.FIDELITY -> PaletteStyleProto.PALETTE_STYLE_FIDELITY
        AppPaletteStyle.CONTENT -> PaletteStyleProto.PALETTE_STYLE_CONTENT
        AppPaletteStyle.RAINBOW -> PaletteStyleProto.PALETTE_STYLE_RAINBOW
        AppPaletteStyle.FRUIT_SALAD -> PaletteStyleProto.PALETTE_STYLE_FRUIT_SALAD
        AppPaletteStyle.MONOCHROME -> PaletteStyleProto.PALETTE_STYLE_MONOCHROME
    }

internal val Long.toProtoSeedColor: Int?
    get() {
        val normalized = if (this and 0xFF000000L == 0L) null else this
        return normalized
            ?.coerceIn(0xFF000000L, 0xFFFFFFFFL)
            ?.toInt()
    }
