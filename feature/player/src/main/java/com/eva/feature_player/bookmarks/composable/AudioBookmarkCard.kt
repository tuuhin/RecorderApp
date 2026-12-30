package com.eva.feature_player.bookmarks.composable

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.feature_player.bookmarks.utils.BookmarksPreviewFakes
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.foundation.time.LocalTimeFormats
import kotlinx.datetime.format
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AudioBookMarkCard(
    bookmark: AudioBookmarkModel,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: ListItemShapes = ListItemDefaults.shapes(),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    selectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val timeText = remember {
        bookmark.timeStamp.format(LocalTimeFormats.LOCALTIME_FORMAT_MM_SS)
    }

    val bookmarkText = bookmark.text.ifBlank { stringResource(R.string.enter_your_bookmark) }
    val haptics = LocalHapticFeedback.current

    ListItem(
        onClick = onEdit,
        trailingContent = {
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDelete()
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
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
                    painter = painterResource(R.drawable.ic_minus),
                    contentDescription = stringResource(R.string.delete_bookmark),
                )
            }
        },
        supportingContent = {
            Text(
                text = timeText,
                fontFamily = LocalAppExternalFonts.current.splineSansMono,
            )
        },
        leadingContent = {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = MaterialShapes.Square.toShape(),
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_bookmark),
                    contentDescription = stringResource(R.string.bookmarks_list_title),
                    modifier = Modifier.padding(8.dp),
                )
            }
        },
        modifier = modifier,
        interactionSource = interactionSource,
        colors = ListItemDefaults.colors(
            containerColor = containerColor,
            selectedContainerColor = selectedContainerColor,
            contentColor = if (bookmark.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
        ),
        shapes = shape,
    ) {
        Text(text = bookmarkText)
    }
}

@PreviewLightDark
@Composable
private fun AudioBookmarkCardPreview() = RecorderAppTheme {
    Surface {
        AudioBookMarkCard(
            bookmark = BookmarksPreviewFakes.FAKE_BOOKMARK_MODEL,
            onEdit = {},
            onDelete = {},
        )
    }
}
