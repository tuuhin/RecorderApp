package com.eva.feature_app_metadata.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.eva.feature_app_metadata.R
import com.eva.foundation.appinfo.ApplicationInfo
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun DeveloperCard(
    onOpenGithub: () -> Unit,
    onOpenX: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = contentColorFor(containerColor),
) {
    val previewHandler = AsyncImagePreviewHandler {
        ColorImage(Color.Black.toArgb())
    }

    val context = LocalContext.current

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(all = dimensionResource(UiR.dimen.graph_card_horizontal)),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(ApplicationInfo.GITHUB_MY_PROFILE_IMAGE_RAW)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.app_metadata_github_profile_image),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_metadata_crafted_by),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = ApplicationInfo.APP_DEV_NAME,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
            }
            FilledTonalIconButton(
                onClick = onOpenGithub,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = contentColor,
                    contentColor = containerColor,
                ),
                shapes = IconButtonDefaults.shapes(
                    pressedShape = IconButtonDefaults.largePressedShape,
                    shape = IconButtonDefaults.standardShape,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_github),
                    contentDescription = stringResource(R.string.app_metadata_github),
                )
            }
            FilledTonalIconButton(
                onClick = onOpenX,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = contentColor,
                    contentColor = containerColor,
                ),
                shapes = IconButtonDefaults.shapes(
                    pressedShape = IconButtonDefaults.largePressedShape,
                    shape = IconButtonDefaults.standardShape,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_x_logo),
                    contentDescription = stringResource(R.string.app_metadata_x),
                )
            }
        }
    }
}
