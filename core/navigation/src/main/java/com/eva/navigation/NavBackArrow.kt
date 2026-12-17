package com.eva.navigation

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import com.eva.designsystem.R

@Composable
fun NavController.BackArrow(
    enabled: Boolean = true,
    iconColor: Color = MaterialTheme.colorScheme.secondary,
) {
    if (previousBackStackEntry?.destination?.route != null) {
        IconButton(
            onClick = dropUnlessResumed(block = ::popBackStack),
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = iconColor,
                contentColor = contentColorFor(iconColor),
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Narrow)),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.extraSmallRoundShape,
                pressedShape = IconButtonDefaults.extraSmallPressedShape,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.back_arrow),
                modifier = Modifier.size(IconButtonDefaults.smallIconSize),
            )
        }
    }
}
