package com.eva.feature_app_metadata.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
import com.eva.feature_app_metadata.R
import com.eva.foundation.appinfo.ApplicationInfo

internal enum class AppIntentActions {
    SHARE_APP,
    SEND_EMAIL,
    REPORT_ISSUE,
    OPEN_APP_SETTINGS,
    OPEN_PRIVACY_POLICY,
    OPEN_X_PROFILE,
    OPEN_GITHUB_PROFILE,
    OPEN_URL,
    OPEN_SPONSORS_URL;

    fun createIntent(
        context: Context,
        deviceInfo: DeviceInfo? = null,
        link: String? = null,
    ): Intent = when (this) {
        SHARE_APP -> {
            val text = context.getString(R.string.app_metadata_share_app_text, ApplicationInfo.SHARE_LINK)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TITLE, "RecorderApp")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            Intent.createChooser(shareIntent, context.getString(R.string.app_metadata_share_app_via))
        }

        SEND_EMAIL -> {
            val subject = context.getString(R.string.help_email_subject)
            val body = if (deviceInfo != null) {
                context.getString(
                    R.string.help_email_body_device_info,
                    deviceInfo.model,
                    deviceInfo.manufacturer,
                    deviceInfo.androidVersion,
                    deviceInfo.appVersion,
                )
            } else ""

            val uri = "mailto:${Uri.encode(ApplicationInfo.SUPPORT_EMAIL)}?subject=${Uri.encode(subject)}&body=${
                Uri.encode(body)
            }".toUri()

            Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(ApplicationInfo.SUPPORT_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
        }

        REPORT_ISSUE -> {
            val uri = ApplicationInfo.PROJECT_NEW_ISSUE_LINK.toUri().buildUpon().apply {
                if (deviceInfo != null) {
                    appendQueryParameter(
                        "body",
                        context.getString(
                            R.string.help_issue_body_device_info,
                            deviceInfo.model,
                            deviceInfo.manufacturer,
                            deviceInfo.androidVersion,
                            deviceInfo.appVersion,
                        ),
                    )
                }
            }.build()
            Intent(Intent.ACTION_VIEW, uri)
        }

        OPEN_APP_SETTINGS -> Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )

        OPEN_SPONSORS_URL -> viewIntent(ApplicationInfo.GITHUB_SPONSORS_LINK)
        OPEN_PRIVACY_POLICY -> viewIntent(ApplicationInfo.PRIVACY_POLICY_LINK)
        OPEN_X_PROFILE -> viewIntent(ApplicationInfo.PROJECT_AUTHOR_X_LINK)
        OPEN_GITHUB_PROFILE -> viewIntent(ApplicationInfo.PROJECT_AUTHOR_LINK)
        OPEN_URL -> viewIntent(requireNotNull(link) { "A link is required to open a URL" })
    }

    private fun viewIntent(link: String): Intent = Intent(Intent.ACTION_VIEW, link.toUri())
}
