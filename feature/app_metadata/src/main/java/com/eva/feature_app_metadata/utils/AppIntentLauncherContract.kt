package com.eva.feature_app_metadata.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract

internal data class AppIntentRequest(
    val action: AppIntentActions,
    val includeDeviceInfo: Boolean = false,
    val link: String? = null,
)

internal class AppIntentLauncherContract : ActivityResultContract<AppIntentRequest, Boolean>() {

    override fun createIntent(context: Context, input: AppIntentRequest): Intent {
        val deviceInfo = if (input.includeDeviceInfo) context.readDeviceInfo() else null

        return input.action.createIntent(context = context, deviceInfo = deviceInfo, link = input.link)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
        resultCode == Activity.RESULT_OK
}

private fun Context.readDeviceInfo(): DeviceInfo {
    val appVersion = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull().orEmpty()

    return DeviceInfo(
        model = Build.MODEL,
        manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
        androidVersion = Build.VERSION.RELEASE,
        appVersion = appVersion,
    )
}
