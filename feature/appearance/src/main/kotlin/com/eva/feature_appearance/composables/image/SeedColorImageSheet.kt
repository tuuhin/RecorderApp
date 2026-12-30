@file:OptIn(ExperimentalCoilApi::class)

package com.eva.feature_appearance.composables.image

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_appearance.R
import com.eva.feature_appearance.composables.AppColorSwatchOptions
import com.eva.feature_appearance.models.AppSeedColors
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeedColorImageSheet(
    showSheet: Boolean,
    selectedColor: Color,
    onDismissRequest: () -> Unit,
    onColorPicked: (Color) -> Unit,
    onImagePickError: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Expanded, SheetValue.Hidden),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()

    if (!showSheet) return

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        SeedColorImageSheetContent(
            selectedColor = selectedColor,
            contentPadding = contentPadding,
            onColorPicked = onColorPicked,
            onDismissRequest = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
            },
            onImagePickError = onImagePickError,
        )
    }
}

@Composable
private fun SeedColorImageSheetContent(
    selectedColor: Color,
    contentPadding: PaddingValues,
    onColorPicked: (Color) -> Unit,
    onDismissRequest: () -> Unit,
    onImagePickError: () -> Unit,
    modifier: Modifier = Modifier,
    initialImageUri: String? = null,
    initialColors: List<Color> = emptyList(),
) {
    val context = LocalContext.current
    var imageUri by rememberSaveable { mutableStateOf(initialImageUri) }
    var colorInts by rememberSaveable { mutableStateOf(initialColors) }
    var isExtracting by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            colorInts = emptyList()
            imageUri = uri.toString()
        },
    )

    LaunchedEffect(imageUri) {
        val uri = imageUri
        if (uri == null) {
            isExtracting = false
            return@LaunchedEffect
        }

        isExtracting = true
        val colors = extractSeedColors(context, uri.toUri())
        if (colors.isEmpty()) {
            colorInts = emptyList()
            imageUri = null
            onImagePickError()
        } else {
            colorInts = colors
        }
        isExtracting = false
    }

    Column(
        modifier = modifier.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SheetTitleBar(
            title = stringResource(R.string.appearance_image_picker_title),
            subtitle = stringResource(R.string.appearance_image_picker_desc),
            onDismiss = onDismissRequest,
            modifier = Modifier.fillMaxWidth(),
        )
        ImageSelector(
            imageUri = imageUri,
            onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth(),
        )
        ColorOptionsRow(
            colors = colorInts,
            selectedColor = selectedColor,
            isExtracting = isExtracting,
            onColorSelected = onColorPicked,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun ImageSelector(
    imageUri: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

    val platformContext = LocalPlatformContext.current
    val shape = MaterialTheme.shapes.extraLargeIncreased
    var imageSize by remember(imageUri) { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val hasImageSize = imageUri != null && imageSize.width > 0 && imageSize.height > 0
        val ratio = if (hasImageSize) imageSize.width.toFloat() / imageSize.height else 1f
        val targetHeight = if (hasImageSize) {
            (maxWidth / ratio).coerceIn(MinPreviewHeight, MaxPreviewHeight)
        } else {
            PlaceholderPreviewHeight
        }
        val targetWidth = if (hasImageSize) {
            (targetHeight * ratio).coerceAtMost(maxWidth)
        } else {
            maxWidth
        }
        val previewHeight by animateDpAsState(
            targetValue = targetHeight,
            animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
            label = "image_preview_height",
        )
        val previewWidth by animateDpAsState(
            targetValue = targetWidth,
            animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
            label = "image_preview_width",
        )

        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.wrapContentSize(),
        ) {
            Box(
                modifier = Modifier
                    .size(width = previewWidth, height = previewHeight)
                    .clip(shape),
                contentAlignment = Alignment.Center,
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(platformContext)
                            .data(imageUri)
                            .build(),
                        contentDescription = stringResource(R.string.appearance_image_picker_preview),
                        contentScale = ContentScale.Fit,
                        onSuccess = { state ->
                            val width = state.result.image.width
                            val height = state.result.image.height
                            imageSize = if (width > 0 && height > 0) {
                                IntSize(width, height)
                            } else {
                                IntSize.Zero
                            }
                        },
                        onError = { imageSize = IntSize.Zero },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_file_image),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = stringResource(R.string.appearance_image_picker_select),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColorOptionsRow(
    colors: List<Color>,
    selectedColor: Color,
    isExtracting: Boolean,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(SWATCH_COUNT) { index ->
                val colorInt = colors.getOrNull(index)
                val color = colorInt ?: placeholderColor
                AppColorSwatchOptions(
                    color = color,
                    isSelected = colorInt != null && color == selectedColor,
                    enabled = colorInt != null && !isExtracting,
                    onClick = { colorInt?.let { onColorSelected(it) } },
                )
            }
            if (isExtracting) {
                val description = stringResource(R.string.appearance_image_picker_extracting)

                Spacer(modifier = Modifier.width(8.dp))
                LoadingIndicator(
                    modifier = Modifier
                        .size(24.dp)
                        .semantics { contentDescription = description },
                )
            }
        }
    }
}

private const val SWATCH_COUNT = 4
private val PlaceholderPreviewHeight = 180.dp
private val MinPreviewHeight = 120.dp
private val MaxPreviewHeight = 260.dp

@PreviewLightDark
@Composable
private fun SeedColorImageSheetEmptyPreview() = RecorderAppTheme {
    val previewHandler = AsyncImagePreviewHandler {
        ColorImage(color = Color(0xFF4F7CAC).toArgb(), width = 256, height = 256)
    }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
        Surface {
            SeedColorImageSheetContent(
                selectedColor = AppSeedColors.teal,
                contentPadding = PaddingValues(20.dp),
                onColorPicked = {},
                onDismissRequest = {},
                onImagePickError = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SeedColorImageSheetColorsPreview() = RecorderAppTheme {
    val previewHandler = AsyncImagePreviewHandler {
        ColorImage(color = Color(0xFF4F7CAC).toArgb(), width = 256, height = 256)
    }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
        Surface {
            SeedColorImageSheetContent(
                selectedColor = AppSeedColors.teal,
                contentPadding = PaddingValues(20.dp),
                onColorPicked = {},
                onDismissRequest = {},
                onImagePickError = {},
                initialImageUri = "preview://image",
            )
        }
    }
}
