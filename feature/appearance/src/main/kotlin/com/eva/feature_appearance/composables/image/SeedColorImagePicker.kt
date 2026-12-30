package com.eva.feature_appearance.composables.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import android.graphics.Color as AndroidColor

private const val MAX_SEED_COLORS = 4
private const val SIMILAR_COLOR_DISTANCE = 60

internal suspend fun extractSeedColors(context: Context, uri: Uri): List<Color> = withContext(Dispatchers.Default) {
    runCatching {
        val bitmap = decodeSampledBitmap(context, uri) ?: return@runCatching emptyList()

        try {
            val palette = Palette.from(bitmap)
                .maximumColorCount(8)
                .generate()

            val candidates = buildList {
                palette.dominantSwatch?.let(::add)
                palette.vibrantSwatch?.let(::add)
                palette.darkVibrantSwatch?.let(::add)
                palette.lightVibrantSwatch?.let(::add)
                palette.mutedSwatch?.let(::add)
            }

            val picked = mutableListOf<Int>()
            for (swatch in candidates) {
                currentCoroutineContext().ensureActive()
                if (picked.size >= MAX_SEED_COLORS) break
                if (picked.none { isSimilar(it, swatch.rgb) }) picked += swatch.rgb
            }

            if (picked.size < MAX_SEED_COLORS) {
                val byPopulation = palette.swatches.sortedByDescending { it.population }
                for (swatch in byPopulation) {
                    currentCoroutineContext().ensureActive()
                    if (picked.size >= MAX_SEED_COLORS) break
                    if (picked.none { isSimilar(it, swatch.rgb) }) picked += swatch.rgb
                }
            }

            if (picked.isEmpty()) picked += bitmap.averageRgb()

            picked.map { Color(it).copy(alpha = 1f) }
        } finally {
            bitmap.recycle()
        }
    }.getOrElse { error ->
        if (error is CancellationException) throw error
        emptyList()
    }
}

private suspend fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? {
    val options = BitmapFactory.Options().apply {
        // reducing the sample size to save memory
        inSampleSize = calculateSampleSize(context, uri)
    }
    return context.contentResolver.openInputStream(uri)
        ?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun isSimilar(first: Int, second: Int): Boolean {
    val red = AndroidColor.red(first) - AndroidColor.red(second)
    val green = AndroidColor.green(first) - AndroidColor.green(second)
    val blue = AndroidColor.blue(first) - AndroidColor.blue(second)
    return red * red + green * green + blue * blue <= SIMILAR_COLOR_DISTANCE * SIMILAR_COLOR_DISTANCE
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
        currentCoroutineContext().ensureActive()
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
        currentCoroutineContext().ensureActive()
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
