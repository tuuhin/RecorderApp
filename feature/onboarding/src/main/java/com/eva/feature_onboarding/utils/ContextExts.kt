package com.eva.feature_onboarding.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker

internal val Context.hasRecordAudioPermission: Boolean
    get() = ContextCompat.checkSelfPermission(
		this,
        Manifest.permission.RECORD_AUDIO,
	) == PermissionChecker.PERMISSION_GRANTED

internal val Context.hasNotificationPermission: Boolean
    get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PermissionChecker.PERMISSION_GRANTED

internal val Context.hasReadAudioPermission: Boolean
    get() {
        val check = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
        else ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
        return check == PermissionChecker.PERMISSION_GRANTED
    }

internal val Context.evaluateMissingPermission: Array<String>
    get() = buildList {
        if (!hasRecordAudioPermission) add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!hasNotificationPermission) add(Manifest.permission.POST_NOTIFICATIONS)
            if (!hasReadAudioPermission) add(Manifest.permission.READ_MEDIA_AUDIO)
        } else if (!hasReadAudioPermission) {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }.toTypedArray()

internal fun Context.canRequestPermissionAgain(permission: String): Boolean =
    findActivity()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, permission) }
        ?: false

internal fun Context.openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
