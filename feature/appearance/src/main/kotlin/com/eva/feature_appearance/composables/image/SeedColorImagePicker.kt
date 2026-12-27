package com.eva.feature_appearance.composables.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Color as AndroidColor

@Composable
internal fun rememberSeedColorImagePicker(
    onColorExtracted: (Color) -> Unit,
    onError: () -> Unit,
): () -> Unit {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val color = extractDominantColor(context, uri)
                    if (color == null) onError() else onColorExtracted(color)
                }
            }
        },
    )

    return remember(launcher) {
        {
            launcher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }
}

private suspend fun extractDominantColor(context: Context, uri: Uri): Color? = withContext(Dispatchers.IO) {
    runCatching {
        val options = BitmapFactory.Options().apply {
            // reducing the sample size to save memory
            inSampleSize = calculateSampleSize(context, uri)
        }
        val bitmap = context.contentResolver.openInputStream(uri)
            ?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return@runCatching null

        val rgb = try {
            // generate palette
            val palette = Palette.from(bitmap)
                .maximumColorCount(8)
                .generate()
            // if no dominant swatch then avg of the whole bitmap
            palette.dominantSwatch?.rgb ?: bitmap.averageRgb()
        } finally {
            bitmap.recycle()
        }

        Color(rgb).copy(alpha = 1f)
    }.getOrNull()
}

private suspend fun calculateSampleSize(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }

    var sampleSize = 1
    var width = bounds.outWidth
    var height = bounds.outHeight
    while (width / 2 >= 128 && height / 2 >= 128) {
        width /= 2
        height /= 2
        sampleSize *= 2
    }
    sampleSize
}

private suspend fun Bitmap.averageRgb() = withContext(Dispatchers.Default) {
    if (width <= 0 || height <= 0) return@withContext AndroidColor.GRAY

    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)

    var red = 0L
    var green = 0L
    var blue = 0L
    var count = 0L
    for (pixel in pixels) {
        if (AndroidColor.alpha(pixel) < 128) continue
        red += AndroidColor.red(pixel)
        green += AndroidColor.green(pixel)
        blue += AndroidColor.blue(pixel)
        count++
    }
    if (count == 0L) return@withContext AndroidColor.GRAY

    AndroidColor.rgb(
        (red / count).toInt(),
        (green / count).toInt(),
        (blue / count).toInt(),
    )
}
