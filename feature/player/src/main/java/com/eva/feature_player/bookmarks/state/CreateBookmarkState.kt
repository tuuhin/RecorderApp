package com.eva.feature_player.bookmarks.state

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import com.eva.bookmarks.domain.AudioBookmarkModel

@Stable
data class CreateBookmarkState(
    val textFieldState: TextFieldState = TextFieldState(),
    val showDialog: Boolean = false,
    val bookMarkModel: AudioBookmarkModel? = null,
) {
	val isUpdate: Boolean
		get() = bookMarkModel != null
}
