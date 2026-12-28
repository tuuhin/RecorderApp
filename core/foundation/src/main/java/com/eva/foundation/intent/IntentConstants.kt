package com.eva.foundation.intent

object IntentConstants {
    const val APPLICATION_NAME = "com.eva.recorderapp"
    const val MAIN_ACTIVITY = "com.eva.recorderapp.MainActivity"
    const val RECORDER_WIDGET_RECEIVER = "com.eva.feature_widget.receivers.RecorderWidgetReceiver"
    const val RECORDINGS_WIDGET_RECEIVER =
        "com.eva.feature_widget.receivers.RecordingsWidgetReceiver"

    const val ACTION_UPDATE_WIDGET = "$APPLICATION_NAME.update_widget"
    const val ACTION_RESET_RECORDING_WIDGET = "$APPLICATION_NAME.reset_recordings_widget"

    const val EXTRAS_RECORDER_TIME = "$APPLICATION_NAME.extras_recorder_time"
    const val EXTRAS_RECORDER_STATE = "$APPLICATION_NAME.extras_recorder_state"

    const val EXTRA_OPEN_APP_SOURCE = "$APPLICATION_NAME.extra_open_source"
    const val EXTRA_SOURCE_SHORTCUT = "shortcut"
    const val EXTRA_SOURCE_RECORDER_WIDGET = "recorder_widget"
    const val EXTRA_SOURCE_RECORDINGS_WIDGET = "recordings_widget"
}
