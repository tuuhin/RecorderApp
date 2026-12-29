package com.eva.feature_player.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.feature_player.R
import com.eva.feature_player.bookmarks.state.BookMarkEvents
import com.eva.feature_player.bookmarks.state.CreateBookmarkState
import com.eva.feature_player.state.PlayerEvents
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.player.domain.model.PlayerMetaData
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.composables.PlayerDurationText
import com.eva.player_shared.util.PlayerGraphData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import com.eva.designsystem.R as UiR

@Composable
internal fun AudioPlayerScreenContent(
    waveforms: PlayerGraphData,
    bookMarkState: CreateBookmarkState,
    trackData: () -> PlayerTrackData,
    playerMetaData: PlayerMetaData,
    bookmarks: ImmutableList<AudioBookmarkModel>,
    onPlayerEvents: (PlayerEvents) -> Unit,
    modifier: Modifier = Modifier,
    onBookmarkEvent: (BookMarkEvents) -> Unit = {},
    isControllerReady: Boolean = false,
    isPlayerPlaying: Boolean = true,
    isBookmarksEnabled: Boolean = true,
    isSpeechEnhancementActive: Boolean = false,
    onSpeechEnhancementClick: () -> Unit = {},
) {
    val bookMarkTimeStamps by remember(bookmarks) {
        derivedStateOf {
            bookmarks.map(AudioBookmarkModel::timeStamp)
                .toImmutableList()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        PlayerDurationText(
            track = trackData,
            fontFamily = LocalAppExternalFonts.current.splineSansMono,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .offset(y = (-80).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PlayerAmplitudeGraph2(
                    trackData = trackData,
                    bookMarksTimeStamps = bookMarkTimeStamps,
                    graphData = waveforms,
                    isSwipeToScrollEnabled = true,
                    onSeek = { amount -> onPlayerEvents(PlayerEvents.OnSeekingPlayer(amount)) },
                    onSeekEnd = { onPlayerEvents(PlayerEvents.OnSeekEndPlayer) },
                    timelineFontFamily = LocalAppExternalFonts.current.splineSansMono,
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(
                        horizontal = dimensionResource(UiR.dimen.graph_card_horizontal),
                        vertical = dimensionResource(UiR.dimen.graph_card_padding_vertical),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                SpeechEnhancementActiveMarker(
                    isActive = isSpeechEnhancementActive,
                    onClick = onSpeechEnhancementClick,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 6.dp),
                )
            }
            PlayerBookMarks(
                trackData = trackData,
                isBookmarkActionEnabled = isBookmarksEnabled,
                bookmarks = bookmarks,
                bookMarkState = bookMarkState,
                onBookmarkEvent = onBookmarkEvent,
                modifier = Modifier.align(Alignment.End),
            )
        }
        PlayerActionsAndSlider(
            metaData = playerMetaData,
            trackData = trackData,
            isPlayerPlaying = isPlayerPlaying,
            isControllerSet = isControllerReady,
            onPlayerAction = onPlayerEvents,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        )
    }
}


@Composable
fun SpeechEnhancementActiveMarker(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isActive,
        modifier = modifier,
        enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec()) +
            fadeIn(MaterialTheme.motionScheme.defaultSpatialSpec()),
        exit = scaleOut() + fadeOut(),
    ) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_speech_enhancer),
                    contentDescription = stringResource(id = R.string.speech_enhancement_active_desc),
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            }
        }
    }
}
