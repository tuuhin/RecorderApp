package com.eva.feature_recorder.util

import com.eva.foundation.audio.RecorderConstants
import com.eva.recorder.domain.models.RecordedPoint
import kotlin.random.Random

internal object RecorderPreviewFakes {

    val PREVIEW_RECORDER_AMPLITUDE_FLOAT_ARRAY_LARGE: List<RecordedPoint> = List(100) {
		Random.nextFloat()
	}.mapIndexed { idx, amp ->
		RecordedPoint(
			timeInMillis = RecorderConstants.AMPS_READ_DELAY_RATE.times(idx).inWholeMilliseconds,
			rmsValue = amp
		)
	}

}
