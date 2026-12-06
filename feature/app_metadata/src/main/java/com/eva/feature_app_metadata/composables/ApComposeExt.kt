package com.eva.feature_app_metadata.composables

import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.eva.feature_app_metadata.utils.DeviceInfo

@Composable
internal fun rememberAppVersionName(): String {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current

    if (isInspectionMode) return "1.0.0"

    return remember(context) {
        val packageInfo = try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: Exception) {
            Log.d("UI_TAG", "FAILED TO READ PACKAGE INFO", e)
            null
        }
        packageInfo?.versionName ?: "Unknown"
    }
}


@Composable
internal fun rememberDeviceInfo(): DeviceInfo {
    val appVersion = rememberAppVersionName()
    return remember(appVersion) {
        DeviceInfo(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE,
            appVersion = appVersion,
        )
    }
}
