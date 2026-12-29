package com.eva.navigation.composables

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.eva.designsystem.R

@Composable
fun BackArrowIconPlaceholder(modifier: Modifier = Modifier) {

    val isLeftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(
                IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform),
            ),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
    ) {
        Icon(
            imageVector = if (isLeftToRight) BackArrowIcon.arrowBack else BackArrowIcon.arrowForward,
            contentDescription = stringResource(R.string.back_arrow),
            modifier = modifier.size(IconButtonDefaults.smallIconSize),
        )
    }
}
