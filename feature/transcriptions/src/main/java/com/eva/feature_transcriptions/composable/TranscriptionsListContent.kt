package com.eva.feature_transcriptions.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.DurationText
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_transcriptions.PreviewFakes
import com.eva.feature_transcriptions.R
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import kotlin.time.Duration
import com.eva.designsystem.R as UiR

@Composable
internal fun TranscriptionListContent(
    transcription: TranscriptionModel,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(transcription.blocks, key = { _, block -> block.id.toString() }) { _, block ->
                TranscriptionBlockItem(
                    block = block,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                )
            }

        }
        OutlinedButton(
            onClick = onRegenerate,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.transcriptions_regenerate),
                style = ButtonDefaults.textStyleFor(
                    ButtonDefaults.MediumContainerHeight,
                ),
            )
        }
    }
}

@Composable
internal fun TranscriptionBlockItem(
    block: TranscriptionBlockModel,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .height(IntrinsicSize.Max)
                .padding(all = dimensionResource(UiR.dimen.card_padding)),
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxHeight(),
            ) {
                BlockTimestamp(
                    duration = block.start,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 3.dp),
                )
                BlockTimestamp(
                    duration = block.end,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(Alignment.End),
                )
            }
            Text(
                text = block.text,
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun BlockTimestamp(
    duration: Duration,
    color: Color,
    modifier: Modifier = Modifier,
) {
    DurationText(
        duration = duration,
        modifier = modifier,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = color,
        fontFamily = LocalAppExternalFonts.current.splineSansMono,
        fontWeight = FontWeight.Bold,
        fontStyle = FontStyle.Italic,
    )
}

@Preview
@Composable
private fun TranscriptionBlockItemPreview() = RecorderAppTheme {
    TranscriptionBlockItem(
        block = PreviewFakes.FAKE_TRANSCRIPTION_BLOCK,
        modifier = Modifier.padding(16.dp),
    )
}
