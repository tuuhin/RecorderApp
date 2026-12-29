package com.eva.navigation.composables

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.designsystem.R

@Composable
fun BackArrow(
    backStack: NavBackStack<NavKey>,
    enabled: Boolean = true,
    iconColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val isLeftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr

    val isStackHasItem by remember(backStack) {
        computedStateOf { backStack.size > 1 }
    }

    CapturedAnimatedVisibility(
        visible = isStackHasItem,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
    ) {
        IconButton(
            onClick = dropUnlessResumed { backStack.removeLastOrNull() },
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = iconColor,
                contentColor = contentColorFor(iconColor),
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
            shape = MaterialTheme.shapes.extraLargeIncreased,
        ) {
            Icon(
                imageVector = if (isLeftToRight) BackArrowIcon.arrowBack else BackArrowIcon.arrowForward,
                contentDescription = stringResource(R.string.back_arrow),
                modifier = Modifier.size(IconButtonDefaults.smallIconSize),
            )
        }
    }
}
