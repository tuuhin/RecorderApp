package com.eva.location.play.utils

import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
	addOnSuccessListener { result ->
		if (cont.isActive) cont.resume(result)
	}
	addOnFailureListener { exception ->
		if (cont.isActive) cont.resumeWithException(exception)
	}
	addOnCanceledListener {
		if (cont.isActive) cont.cancel()
	}
}
