package com.eva.billing.composables

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.features.billing.R

@Composable
fun ProFeatureMarker(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
) {
    CapturedAnimatedVisibility(
        visible = isVisible,
        enter = scaleIn(MaterialTheme.motionScheme.slowSpatialSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.slowSpatialSpec()),
    ) {
        Surface(
            color = containerColor,
            contentColor = contentColorFor(containerColor),
            shape = MaterialTheme.shapes.medium,
            modifier = modifier,
        ) {
            Text(
                text = stringResource(R.string.pro_feature_marker),
                maxLines = 1,
                style = MaterialTheme.typography.labelSmallEmphasized,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}
