package com.eva.feature_widget

import androidx.glance.appwidget.action.ActionCallback
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetActionCallbackTest {

    @Test
    fun refresh_callback_is_instantiable_from_another_package() {
        val callbackClass = Class.forName("com.eva.feature_widget.data.RefreshWidgetActions")

        assertTrue(
            callbackClass.getDeclaredConstructor().newInstance() is ActionCallback,
            "RefreshWidgetActions must implement ActionCallback",
        )
    }
}
