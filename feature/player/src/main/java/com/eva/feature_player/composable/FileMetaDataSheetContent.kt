package com.eva.feature_player.composable

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.feature_player.artwork.composables.ArtworkCropDialog
import com.eva.feature_player.artwork.composables.ArtworkMetadataItem
import com.eva.feature_player.artwork.events.ArtworkEvents
import com.eva.feature_player.artwork.state.ArtworkCropState
import com.eva.feature_player.artwork.state.ArtworkUIState
import com.eva.foundation.time.LocalTimeFormats
import com.eva.foundation.time.LocalizedDateTimeFormats
import com.eva.player_shared.util.PlayerPreviewFakes
import com.eva.recordings.domain.models.AudioFileModel
import kotlinx.datetime.format

@Composable
internal fun FileMetaDataSheetContent(
    audio: AudioFileModel,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
    artworkState: ArtworkUIState = ArtworkUIState(),
    onArtworkEvent: (ArtworkEvents) -> Unit = {},
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]

    val fileSize = remember(audio.size) {
        Formatter.formatFileSize(context, audio.size)
    }

    val durationText = remember(audio.duration) {
        audio.durationAsLocaltime.format(LocalTimeFormats.LOCALTIME_HH_MM_SS_FORMAT)
    }

    val lastModified = remember(audio.lastModified, locale) {
        LocalizedDateTimeFormats.formatFullDateTime(audio.lastModified, locale)
    }

    val sections = buildList {
        add(
            FileMetaDataSection(
                key = "file",
                title = stringResource(R.string.audio_metadata_section_file),
                items = buildList {
                    add(FileMetaDataItem(stringResource(R.string.audio_metadata_name_title), audio.displayName))
                    add(FileMetaDataItem(stringResource(R.string.audio_metadata_file_size_title), fileSize))
                    add(FileMetaDataItem(stringResource(R.string.audio_metadata_mime_type_title), audio.mimeType))
                    add(FileMetaDataItem(stringResource(R.string.audio_metadata_last_edit_title), lastModified))
                    audio.path?.let { path ->
                        add(FileMetaDataItem(stringResource(R.string.audio_metadata_path_title), path))
                    }
                },
            ),
        )
        add(
            FileMetaDataSection(
                key = "audio",
                title = stringResource(R.string.audio_metadata_section_audio),
                items = buildList {
                    add(FileMetaDataItem(stringResource(R.string.audio_metadata_duration_title), durationText))
                    audio.metaData?.let { metaData ->
                        add(
                            FileMetaDataItem(
                                title = stringResource(R.string.audio_metadata_channel_title),
                                text = stringResource(if (metaData.channelCount == 1) R.string.audio_metadata_channel_mono else R.string.audio_metadata_channel_stereo),
                            ),
                        )
                        add(
                            FileMetaDataItem(
                                title = stringResource(R.string.audio_metadata_bitrate_title),
                                text = stringResource(R.string.audio_metadata_bitrate, metaData.bitRateInKbps),
                            ),
                        )
                        add(
                            FileMetaDataItem(
                                title = stringResource(R.string.audio_metadata_sample_rate_title),
                                text = stringResource(R.string.audio_metadata_sample_rate, metaData.sampleRateInKHz),
                            ),
                        )
                    }
                },
            ),
        )
        val tagItems = buildList {
            audio.metaData?.artists?.let {
                add(
                    FileMetaDataItem(
                        stringResource(R.string.audio_metadata_file_artist_name),
                        it,
                    ),
                )
            }
            audio.metaData?.author?.let {
                add(
                    FileMetaDataItem(
                        stringResource(R.string.audio_metadata_file_author_name),
                        it,
                    ),
                )
            }
        }
        if (tagItems.isNotEmpty()) {
            add(
                FileMetaDataSection(
                    key = "tags",
                    title = stringResource(R.string.audio_metadata_section_tags),
                    items = tagItems,
                ),
            )
        }
        val locationItems = buildList {
            audio.metaData?.locationString?.let { location ->
                add(FileMetaDataItem(stringResource(R.string.audio_metadata_file_location), location))
            }
        }
        if (locationItems.isNotEmpty()) {
            add(
                FileMetaDataSection(
                    key = "location",
                    title = stringResource(R.string.audio_metadata_section_location),
                    items = locationItems,
                ),
            )
        }
    }

    val cropState = artworkState.cropState
    if (cropState is ArtworkCropState.Cropping) {
        ArtworkCropDialog(
            sourceUri = cropState.sourceUri,
            isProcessing = cropState.isProcessing,
            onDismiss = { onArtworkEvent(ArtworkEvents.OnCancelArtworkUpdate) },
            onConfirm = { rect ->
                onArtworkEvent(ArtworkEvents.OnConfirmArtwork(audio = audio, cropRect = rect))
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        SheetTitleBar(
            title = stringResource(id = R.string.meta_data_sheet_heading),
            onDismiss = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {

            sections.forEach { section ->
                item(key = "header_${section.key}") {
                    FileMetaDataSectionHeader(
                        title = section.title,
                        modifier = Modifier.animateItem(),
                    )
                }
                itemsIndexed(
                    items = section.items,
                    key = { _, item -> "${section.key}_${item.title}" },
                ) { index, item ->
                    FileMetaData(
                        title = item.title,
                        text = item.text,
                        shapes = ListItemDefaults.segmentedShapes(index, section.items.size),
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            item(key = "artwork") {
                FileMetaDataSectionHeader(
                    title = "Artwork",
                    modifier = Modifier.animateItem(),
                )
                ArtworkMetadataItem(
                    bitmap = artworkState.thumbnail?.bitmap,
                    isLoading = artworkState.isLoading,
                    isUpdating = artworkState.isUpdating,
                    isProcessing = artworkState.cropState.isBusy,
                    errorMessage = artworkState.errorMessage,
                    shapes = ListItemDefaults.segmentedShapes(0, 1),
                    onArtworkPicked = { uri ->
                        onArtworkEvent(ArtworkEvents.OnArtworkPicked(uri.toString()))
                    },
                    onRemoveArtwork = {
                        onArtworkEvent(ArtworkEvents.OnRemoveArtwork(audio))
                    },
                    modifier = Modifier.animateItem(),
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            }
        }
    }
}

private data class FileMetaDataItem(
    val title: String,
    val text: String,
)

private data class FileMetaDataSection(
    val key: String,
    val title: String,
    val items: List<FileMetaDataItem>,
)

@Composable
private fun FileMetaDataSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleMediumEmphasized,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun FileMetaData(
    title: String,
    text: String,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    ListItem(
        modifier = modifier,
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = textColor,
            supportingContentColor = titleColor,
        ),
        shapes = shapes,
        supportingContent = { Text(text = text) },
    ) {
        Text(text = title)
    }

}

@PreviewLightDark
@Composable
private fun FileMetaDataSheetPreview() = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        FileMetaDataSheetContent(
            audio = PlayerPreviewFakes.FAKE_AUDIO_MODEL,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
