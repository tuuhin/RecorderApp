package com.eva.feature_simple_player

import kotlin.time.Duration

internal sealed interface SimplePlayerSheetEvents {

    data object OnPlay : SimplePlayerSheetEvents
    data object OnPause : SimplePlayerSheetEvents
    data class OnSeek(val duration: Duration) : SimplePlayerSheetEvents
    data object OnSeekEnd : SimplePlayerSheetEvents
}
