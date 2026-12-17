package com.eva.recorder.domain

import com.eva.foundation.result.Resource
import com.eva.recorder.domain.models.RecorderAction

fun interface RecorderActionHandler {

	fun onRecorderAction(action: RecorderAction): Resource<Unit, Exception>
}
