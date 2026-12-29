package com.eva.designsystem.composables

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import com.eva.designsystem.R

@Composable
fun KeyboardArrowRightMirrorIcon(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val isLtoR = LocalLayoutDirection.current == LayoutDirection.Ltr

    Icon(
        painter = if (isLtoR) painterResource(R.drawable.ic_keyboard_arrow_right)
        else painterResource(R.drawable.ic_keyboard_arrow_left),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}
