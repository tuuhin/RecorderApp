package com.eva.feature_player.composable

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.DialogProperties
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.feature_player.R
import com.eva.feature_player.bookmarks.composable.AddBookmarkDialogContent
import com.eva.feature_player.bookmarks.composable.AudioBookmarkSheet
import com.eva.feature_player.bookmarks.state.BookMarkEvents
import com.eva.feature_player.bookmarks.state.CreateBookmarkState
import com.eva.player.domain.model.PlayerTrackData
import kotlin.time.Duration
import kotlinx.collections.immutable.ImmutableList
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerBookMarks(
    trackCurrentTime: () -> Duration,
    bookmarks: ImmutableList<AudioBookmarkModel>,
    onBookmarkEvent: (BookMarkEvents) -> Unit,
    modifier: Modifier = Modifier,
    showCreateDialog: Boolean = false,
    isBookmarkActionEnabled: Boolean = true,
    textFieldState: TextFieldState = rememberTextFieldState(),
    isBookmarkUpdate: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    var isSheetOpen by remember { mutableStateOf(false) }

    AudioBookmarkSheet(
        isShown = isSheetOpen,
        onDismiss = { isSheetOpen = false },
        bookmarks = bookmarks,
        onExportBookmarks = { onBookmarkEvent(BookMarkEvents.OnExportBookMarkPoints) },
        onEditBookMark = { onBookmarkEvent(BookMarkEvents.OpenDialogToEdit(it)) },
        onDeleteBookMark = { onBookmarkEvent(BookMarkEvents.OnDeleteBookmark(it)) },
    )

    if (showCreateDialog) {
        BasicAlertDialog(
            onDismissRequest = { onBookmarkEvent(BookMarkEvents.OnCloseDialog) },
            properties = DialogProperties(dismissOnClickOutside = false),
        ) {
            AddBookmarkDialogContent(
                isUpdate = isBookmarkUpdate,
                textFieldState = textFieldState,
                onDismiss = { onBookmarkEvent(BookMarkEvents.OnCloseDialog) },
                onConfirm = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    val currentTime = trackCurrentTime()
                    onBookmarkEvent(BookMarkEvents.OnAddOrUpdateBookMark(currentTime))
                },
            )
        }
    }

    SplitButtonLayout(
        modifier = modifier,
        leadingButton = {
            SplitButtonDefaults.LeadingButton(
                onClick = { isSheetOpen = true },
                enabled = isBookmarkActionEnabled,
                colors = ButtonDefaults.filledTonalButtonColors(),
                elevation = ButtonDefaults.filledTonalButtonElevation(),
            ) {
                Text(
                    text = stringResource(id = R.string.player_action_show_bookmarks),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        trailingButton = {
            SplitButtonDefaults.TrailingButton(
                onClick = {
                    onBookmarkEvent(BookMarkEvents.OpenDialogToCreate)
                },
                enabled = isBookmarkActionEnabled,
                colors = ButtonDefaults.filledTonalButtonColors(),
                elevation = ButtonDefaults.filledTonalButtonElevation(),
            ) {
                Icon(
                    painter = painterResource(id = UiR.drawable.ic_boomark_add),
                    contentDescription = stringResource(id = R.string.player_action_show_bookmarks),
                    modifier = Modifier.size(SplitButtonDefaults.TrailingIconSize),
                )
            }
        },
    )
}

@Composable
internal fun PlayerBookMarks(
    trackData: () -> PlayerTrackData,
    bookmarks: ImmutableList<AudioBookmarkModel>,
    bookMarkState: CreateBookmarkState,
    onBookmarkEvent: (BookMarkEvents) -> Unit,
    modifier: Modifier = Modifier,
    isBookmarkActionEnabled: Boolean = true,
) {
    PlayerBookMarks(
        bookmarks = bookmarks,
        trackCurrentTime = { trackData().current },
        showCreateDialog = bookMarkState.showDialog,
        textFieldState = bookMarkState.textFieldState,
        isBookmarkUpdate = bookMarkState.isUpdate,
        onBookmarkEvent = onBookmarkEvent,
        isBookmarkActionEnabled = isBookmarkActionEnabled,
        modifier = modifier,
    )
}
