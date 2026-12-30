package com.eva.feature_settings.composables.transcribe

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.eva.feature_settings.R
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.fontsprovider.common.LocalAppExternalFonts
import com.eva.transcribe_models.domain.models.STTModelState
import kotlin.math.roundToInt
import com.eva.designsystem.R as UiR

@Composable
internal fun STTModelCardControllerButton(
    uiModel: SpeechToTextUIModel,
    onDownload: () -> Unit,
    onOpenDetails: () -> Unit,
    downloadContentDescription: String,
    detailsContentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    buttonContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    progressIndicatorColor: Color = MaterialTheme.colorScheme.tertiary,
) {
    val fonts = LocalAppExternalFonts.current
    val currentUiModel by rememberUpdatedState(uiModel)
    val isDownloaded = currentUiModel.model.state == STTModelState.DOWNLOADED && !currentUiModel.isDownloading

    Crossfade(
        targetState = uiModel.isDownloading,
        modifier = modifier,
        label = "STTModelCardControllerButton",
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
    ) { isDownloading ->
        if (isDownloading) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularWavyProgressIndicator(
                    progress = currentUiModel.progress,
                    color = progressIndicatorColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.matchParentSize(),
                )
                Text(
                    text = "${(currentUiModel.progress() * 100).roundToInt()}",
                    fontFamily = fonts.splineSansMono,
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = progressIndicatorColor,
                )
            }
        } else {
            IconButton(
                onClick = { if (isDownloaded) onOpenDetails() else onDownload() },
                enabled = enabled,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = buttonContainerColor,
                    contentColor = contentColorFor(buttonContainerColor),
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
            ) {
                Icon(
                    painter = painterResource(
                        if (isDownloaded) UiR.drawable.ic_info
                        else R.drawable.ic_download_rounded,
                    ),
                    contentDescription = if (isDownloaded) detailsContentDescription
                    else downloadContentDescription,
                    modifier = Modifier.size(IconButtonDefaults.smallIconSize),
                )
            }
        }
    }
}
