package com.eva.feature_editor.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.editor.domain.TransformationProgress
import com.eva.feature_editor.R
import com.eva.feature_editor.event.TransformationState
import com.eva.designsystem.R as UiR

@Composable
internal fun TransformsSheetContent(
    state: TransformationState,
    onExport: () -> Unit,
    onTransform: () -> Unit,
    modifier: Modifier = Modifier,
    onCancelTransform: () -> Unit = {},
    onDismiss: () -> Unit = {},
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {

    val transformType by remember(state) {
        derivedStateOf {
            when {
                state.isTransforming -> TransformType.TRANSFORMING
                state.isExportFileReady -> TransformType.READY_FOR_EXPORT
                else -> TransformType.IDLE
            }
        }
    }

    Column(
        modifier = modifier
            .padding(contentPadding)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SheetTitleBar(
            title = stringResource(R.string.action_transform),
            subtitle = stringResource(R.string.transform_sheet_subtitle),
            onDismiss = onDismiss,
            isActionEnabled = !state.isTransforming,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Crossfade(
            targetState = transformType,
            animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            modifier = Modifier.defaultMinSize(minWidth = 140.dp, minHeight = 140.dp),
        ) { type ->
            when (type) {
                TransformType.IDLE -> Image(
                    painter = painterResource(R.drawable.ic_transformation),
                    contentDescription = stringResource(R.string.editor_transformation_description),
                    colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.size(120.dp),
                )

                TransformType.READY_FOR_EXPORT -> Image(
                    painter = painterResource(R.drawable.ic_transformation_success),
                    contentDescription = stringResource(R.string.editor_success_description),
                    colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.size(120.dp),
                )

                TransformType.TRANSFORMING -> TransformationProgressIndicator(progress = state.progress)
            }
        }
        Text(
            text = when (transformType) {
                TransformType.IDLE -> stringResource(R.string.transform_bottom_sheet_text)
                TransformType.TRANSFORMING -> stringResource(R.string.transforming_media_bottom_sheet_text)
                TransformType.READY_FOR_EXPORT -> stringResource(R.string.export_bottom_sheet_text)
            },
            color = MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.bodyMediumEmphasized,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(12.dp))
        TransformsSheetContentActions(
            onExport = onExport,
            onTransform = onTransform,
            onCancelTransform = onCancelTransform,
            transformType = transformType,
            isTransforming = state.isTransforming,
            isExportReady = state.isExportFileReady,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransformsSheetContentActions(
    onExport: () -> Unit,
    onTransform: () -> Unit,
    onCancelTransform: () -> Unit,
    modifier: Modifier = Modifier,
    transformType: TransformType = TransformType.IDLE,
    isTransforming: Boolean = false,
    isExportReady: Boolean = false,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(
            onClick = if (isExportReady) onExport else onTransform,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            enabled = !isTransforming,
            modifier = Modifier
                .weight(1f)
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            Text(
                text = when (transformType) {
                    TransformType.IDLE -> stringResource(R.string.action_transform)
                    TransformType.TRANSFORMING -> stringResource(R.string.action_transforming)
                    TransformType.READY_FOR_EXPORT -> stringResource(R.string.action_export)
                },
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
        AnimatedVisibility(
            visible = isTransforming,
            enter = fadeIn() + slideInHorizontally(animationSpec = MaterialTheme.motionScheme.slowEffectsSpec()) { width -> width / 2 },
            exit = fadeOut() + slideOutHorizontally(animationSpec = MaterialTheme.motionScheme.slowEffectsSpec()) { width -> width / 2 },
        ) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = {
                    PlainTooltip {
                        Text(
                            text = stringResource(UiR.string.action_cancel),
                        )
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onCancelTransform,
                    enabled = isTransforming,
                    shapes = IconButtonDefaults.shapes(
                        pressedShape = IconButtonDefaults.mediumPressedShape,
                        shape = IconButtonDefaults.standardShape,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_close),
                        contentDescription = stringResource(UiR.string.action_cancel),
                    )
                }
            }
        }
    }
}

@Composable
private fun TransformationProgressIndicator(
    progress: () -> TransformationProgress,
    modifier: Modifier = Modifier,
    arcColor: Color = MaterialTheme.colorScheme.secondary,
    textStyle: TextStyle = MaterialTheme.typography.titleMediumEmphasized,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val baseStroke = remember(density) { Stroke(width = with(density) { 10.dp.toPx() }, cap = StrokeCap.Round) }
    val trackStroke = remember(density) { Stroke(width = with(density) { 6.dp.toPx() }, cap = StrokeCap.Round) }

    Box(
        modifier = modifier.size(180.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularWavyProgressIndicator(
            progress = { ((progress() as? TransformationProgress.Progress)?.amount ?: 0) / 100f },
            stroke = baseStroke,
            trackStroke = trackStroke,
            color = arcColor,
            gapSize = 4.dp,
            modifier = Modifier.matchParentSize(),
        )
        Spacer(
            modifier = modifier
                .size(120.dp)
                .drawBehind {
                    val progressAmount = (progress() as? TransformationProgress.Progress)?.amount ?: 0
                    val textResults = textMeasurer.measure("$progressAmount %", style = textStyle)

                    val centerPos =
                        center - with(textResults.size) { Offset(width / 2f, height / 2f) }

                    drawText(
                        textLayoutResult = textResults,
                        topLeft = centerPos,
                        color = textColor,
                    )
                },
        )
    }
}


private enum class TransformType {
    IDLE,
    TRANSFORMING,
    READY_FOR_EXPORT
}

private class TransformsSheetContentPreviewParams :
    CollectionPreviewParameterProvider<TransformationState>(
        listOf(
            TransformationState(),
            TransformationState(exportFileUri = ""),
            TransformationState(
                isTransforming = true,
                progress = { TransformationProgress.Progress(10) },
            ),
        ),
    )

@PreviewLightDark
@Composable
private fun TransformSheetContentPreview(
    @PreviewParameter(TransformsSheetContentPreviewParams::class)
    state: TransformationState,
) = RecorderAppTheme {
    Surface {
        TransformsSheetContent(
            state = state,
            onExport = {},
            onTransform = {},
        )
    }
}
