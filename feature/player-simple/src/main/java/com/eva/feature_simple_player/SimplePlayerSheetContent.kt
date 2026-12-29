package com.eva.feature_simple_player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.R
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.composables.AnimatedPlayPauseButton
import com.eva.player_shared.composables.PlayerDurationText
import com.eva.player_shared.composables.PlayerTrackSlider2
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun SimplePlayerSheetContent(
    trackData: () -> PlayerTrackData,
    isPlaying: Boolean,
    onEvent: (SimplePlayerSheetEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerDurationText(
                track = trackData,
                showMilliseconds = false,
                fontFamily = LocalAppExternalFonts.current.splineSansMono,
                horizontalAlignment = Alignment.Start,
                durationTextStyle = MaterialTheme.typography.displaySmallEmphasized.copy(fontWeight = FontWeight.SemiBold),
                totalDurationTextStyle = MaterialTheme.typography.titleLargeEmphasized.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f),
            )
            AnimatedPlayPauseButton(
                isPlaying = isPlaying,
                onPlay = { onEvent(SimplePlayerSheetEvents.OnPlay) },
                onPause = { onEvent(SimplePlayerSheetEvents.OnPause) },
                iconSize = IconButtonDefaults.largeIconSize,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(IconButtonDefaults.largeContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)),
            )
        }
        PlayerTrackSlider2(
            trackData = trackData,
            onSeek = { duration -> onEvent(SimplePlayerSheetEvents.OnSeek(duration)) },
            onSeekEnd = { onEvent(SimplePlayerSheetEvents.OnSeekEnd) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun SimplePlayerSheetContentPreview() = RecorderAppTheme {
    Surface(shape = BottomSheetDefaults.ExpandedShape) {
        SimplePlayerSheetContent(
            trackData = { PlayerTrackData(current = 30.seconds, total = 4.minutes) },
            isPlaying = true,
            onEvent = {},
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.sheet_padding_horizontal),
                vertical = dimensionResource(R.dimen.sheet_padding_bottom),
            ),
        )
    }
}
