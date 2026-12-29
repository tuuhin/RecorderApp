package com.eva.feature_player.bookmarks

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.bookmarks.domain.provider.RecordingBookmarksProvider
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_player.bookmarks.state.BookMarkEvents
import com.eva.feature_player.bookmarks.state.CreateBookmarkState
import com.eva.foundation.result.Resource
import com.eva.foundation.time.roundToClosestSeconds
import com.eva.interactions.domain.ShareRecordingsUtil
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.time.Duration
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime

@HiltViewModel(assistedFactory = BookmarksViewmodelFactory::class)
internal class BookMarksViewModel @AssistedInject constructor(
    @Assisted private val audioId: Long,
    private val bookmarksProvider: RecordingBookmarksProvider,
    private val sharingUtil: ShareRecordingsUtil,
    private val analyticsManager: AnalyticsManager,
) : AppViewModel() {

    private val _createOrEditBookMarkState = MutableStateFlow(CreateBookmarkState())
    val bookmarkState = _createOrEditBookMarkState.asStateFlow()

    val bookMarksFlow = bookmarksProvider.getRecordingBookmarksFromId(audioId)
        .map { it.toImmutableList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(8_000L),
            initialValue = persistentListOf(),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()

    fun onBookMarkEvent(event: BookMarkEvents) {
        when (event) {
            is BookMarkEvents.OnDeleteBookmark -> onDeleteBookMark(event.bookmarkModel)

            BookMarkEvents.OnCloseDialog -> _createOrEditBookMarkState.update { state ->
                state.copy(showDialog = false, bookMarkModel = null)
            }

            BookMarkEvents.OpenDialogToCreate -> {
                _createOrEditBookMarkState.update { state ->
                    state.copy(showDialog = true, bookMarkModel = null)
                }
            }

            is BookMarkEvents.OpenDialogToEdit -> {
                _createOrEditBookMarkState.update { state ->
                    val bookMarkText = event.bookMark.text

                    val range = if (bookMarkText.isNotBlank())
                        TextRange(start = 0, end = bookMarkText.length)
                    else TextRange.Zero

                    state.copy(
                        bookMarkModel = event.bookMark,
                        showDialog = true,
                        textFieldState = TextFieldState(initialText = event.bookMark.text, initialSelection = range),
                    )
                }
            }

            is BookMarkEvents.OnAddOrUpdateBookMark -> {
                val state = _createOrEditBookMarkState.value
                if (state.isUpdate && state.bookMarkModel != null) {
                    onUpdateBookMark(bookmark = state.bookMarkModel, state.textFieldState.text.toString())
                } else {
                    val bookMarkText = state.textFieldState.text.toString().ifBlank { null }
                    onAddBookMark(bookMarkText, event.time)
                }
            }

            BookMarkEvents.OnExportBookMarkPoints -> exportBookMarks()
        }
    }

    private fun onAddBookMark(bookMarkText: String?, time: Duration) {

        viewModelScope.launch {
            // bookmarks should be lesser than recorderTime
            val bookMarkTime = LocalTime.fromMillisecondOfDay(time.inWholeMilliseconds.toInt())
                .roundToClosestSeconds()
            val presentBookmarkTime = bookmarksProvider.getRecordingBookmarksFromIdAsList(audioId)
                .map { it.timeStamp }

            if (bookMarkTime in presentBookmarkTime) {
                return@launch
            }

            val result = if (bookMarkText != null) {
                bookmarksProvider.createBookMark(audioId, bookMarkTime, bookMarkText)
            } else {
                val collection = setOf(bookMarkTime)
                bookmarksProvider.createBookMarks(audioId, collection)
            }
            when (result) {
                is Resource.Error -> {
                    val message = result.message ?: result.error.message ?: "Cannot add bookmark"
                    uiEvent.emit(UIEvents.ShowToast(message))
                }

                is Resource.Success -> {
                    analyticsManager.track(
                        event = AnalyticsEvent.BookmarkCreated,
                        properties = mapOf(AnalyticsProperty.Source to "player"),
                    )
                    _createOrEditBookMarkState.update { CreateBookmarkState() }
                }

                else -> {}
            }
        }
    }

    private fun onUpdateBookMark(bookmark: AudioBookmarkModel, text: String) {
        viewModelScope.launch {
            val bookmarkText = text.ifBlank { null }
            //show save toast
            when (val result = bookmarksProvider.updateBookMark(bookmark, bookmarkText)) {
                is Resource.Error -> {
                    val message = result.message ?: result.error.message ?: "Cannot add bookmark"
                    uiEvent.emit(UIEvents.ShowToast(message))
                }

                is Resource.Success -> {
                    analyticsManager.track(
                        event = AnalyticsEvent.BookmarkRenamed,
                        properties = mapOf(AnalyticsProperty.Source to "player"),
                    )
                    _createOrEditBookMarkState.update { CreateBookmarkState() }
                }

                else -> {}
            }
        }
    }

    private fun onDeleteBookMark(bookmarkModel: AudioBookmarkModel) {
        viewModelScope.launch {
            // bookmarks should be lesser than recorderTime
            val bookMarkTime = listOf(bookmarkModel)
            //show save toast
            when (val result = bookmarksProvider.deleteBookMarks(bookMarkTime)) {
                is Resource.Success -> analyticsManager.track(
                    event = AnalyticsEvent.BookmarkDeleted,
                    properties = mapOf(AnalyticsProperty.Source to "player"),
                )

                is Resource.Error -> {
                    val err = result.error
                    val message = result.message ?: err.message ?: "Cannot add bookmark"
                    uiEvent.emit(UIEvents.ShowToast(message))
                }

                else -> {}
            }
        }
    }

    private fun exportBookMarks() = viewModelScope.launch {
        val bookMarks = bookmarksProvider.getRecordingBookmarksFromIdAsList(audioId).ifEmpty {
            uiEvent.emit(UIEvents.ShowToast("No Bookmarks selected"))
            return@launch
        }

        when (val result = sharingUtil.shareBookmarksCsv(bookMarks)) {
            is Resource.Success -> analyticsManager.track(
                event = AnalyticsEvent.BookmarksExported,
                properties = mapOf(AnalyticsProperty.Count to bookMarks.size),
            )

            is Resource.Error -> {
                val err = result.error
                val message = result.message ?: err.message ?: "Cannot add bookmark"
                uiEvent.emit(UIEvents.ShowToast(message))
            }

            else -> {}
        }
    }
}
