package com.eva.feature_player.bookmarks.composable

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.feature_player.bookmarks.utils.BookmarksPreviewFakes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioBookmarkSheet(
    isShown: Boolean,
    onDismiss: () -> Unit,
    onExportBookmarks: () -> Unit,
    bookmarks: ImmutableList<AudioBookmarkModel>,
    onEditBookMark: (AudioBookmarkModel) -> Unit,
    onDeleteBookMark: (AudioBookmarkModel) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()

    if (!isShown) return

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        AudioBookmarksListContent(
            bookmarks = bookmarks,
            contentPadding = contentPadding,
            onDeleteBookMark = onDeleteBookMark,
            onEditBookMark = onEditBookMark,
            onExportBookmarks = onExportBookmarks,
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
            },
        )
    }
}

@Composable
private fun AudioBookmarksListContent(
    bookmarks: ImmutableList<AudioBookmarkModel>,
    onEditBookMark: (AudioBookmarkModel) -> Unit,
    onDeleteBookMark: (AudioBookmarkModel) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    onExportBookmarks: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(
        start = dimensionResource(UiR.dimen.sheet_padding_horizontal),
        end = dimensionResource(UiR.dimen.sheet_padding_horizontal),
        bottom = dimensionResource(UiR.dimen.sheet_padding_bottom),
    ),
) {
    val isLocalInspectionMode = LocalInspectionMode.current

    val keys: ((Int, AudioBookmarkModel) -> Any)? = remember {
        if (isLocalInspectionMode) null
        else { _, device -> device.bookMarkId }
    }

    val contentType: ((Int, AudioBookmarkModel) -> Any?) = remember {
        { _, _ -> AudioBookmarkModel::class.simpleName }
    }

    val canExportBookmarks by remember(bookmarks) {
        derivedStateOf { bookmarks.isNotEmpty() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SheetTitleBar(
            title = stringResource(R.string.bookmarks_list_title),
            subtitle = stringResource(R.string.bookmarks_list_subtitle),
            onDismiss = onDismiss,
        )
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                if (canExportBookmarks) {
                    itemsIndexed(
                        items = bookmarks,
                        key = keys,
                        contentType = contentType,
                    ) { idx, bookmark ->
                        AudioBookMarkCard(
                            bookmark = bookmark,
                            onDelete = { onDeleteBookMark(bookmark) },
                            onEdit = { onEditBookMark(bookmark) },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = ListItemDefaults.segmentedShapes(idx, bookmarks.size),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                        )
                    }
                    item {
                        Spacer(
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth()
                                .animateItem(),
                        )
                    }
                } else {
                    item(key = "absent_items") {
                        EmptyBookmarksList(
                            modifier = Modifier
                                .sizeIn(minHeight = dimensionResource(R.dimen.bottom_sheet_min_height))
                                .animateItem(),
                        )
                    }
                }
            }
            ExportRecordingsButton(
                isVisible = canExportBookmarks,
                onExportBookmarks = onExportBookmarks,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportRecordingsButton(
    onExportBookmarks: () -> Unit,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    val motionScheme = MaterialTheme.motionScheme

    CapturedAnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(animationSpec = motionScheme.defaultEffectsSpec()) + fadeIn(),
        exit = slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) + fadeOut(),
        modifier = modifier,
    ) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.Above,
            ),
            tooltip = {
                PlainTooltip {
                    Text(text = stringResource(R.string.bookmark_action_export))
                }
            },
            state = rememberTooltipState(),
        ) {
            Button(
                onClick = onExportBookmarks,
                shapes = ButtonDefaults.shapes(
                    pressedShape = ButtonDefaults.mediumPressedShape,
                    shape = ButtonDefaults.shape,
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColorFor(containerColor),
                ),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_export),
                    contentDescription = stringResource(R.string.bookmark_action_export_description),
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(R.string.bookmark_action_export),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
    }
}

private class BooksMarksListPreviewParams :
    CollectionPreviewParameterProvider<ImmutableList<AudioBookmarkModel>>(
        listOf(
            BookmarksPreviewFakes.FAKE_BOOKMARKS_LIST,
            persistentListOf(),
        ),
    )

@PreviewLightDark
@Composable
private fun AudioBookMarksListContent(
    @PreviewParameter(BooksMarksListPreviewParams::class)
    bookmarks: ImmutableList<AudioBookmarkModel>,
) = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        AudioBookmarksListContent(
            bookmarks = bookmarks,
            onDeleteBookMark = {},
            onEditBookMark = {},
            contentPadding = PaddingValues(
                start = dimensionResource(UiR.dimen.sheet_padding_horizontal),
                end = dimensionResource(UiR.dimen.sheet_padding_horizontal),
                bottom = dimensionResource(UiR.dimen.sheet_padding_bottom),
            ),
        )
    }
}
