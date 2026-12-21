package com.eva.feature_player.artwork

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.eva.feature_player.artwork.composables.calculateArtworkCropRect
import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkCropTest {

    @Test
    fun `landscape source center crop produces normalized bounds`() {
        val rect = calculateArtworkCropRect(
            viewportSize = IntSize(100, 100),
            sourceSize = IntSize(200, 100),
            zoom = 1f,
            offset = Offset.Zero,
        )

        assertEquals(0.25f, rect.left, TOLERANCE)
        assertEquals(0f, rect.top, TOLERANCE)
        assertEquals(0.75f, rect.right, TOLERANCE)
        assertEquals(1f, rect.bottom, TOLERANCE)
    }

    @Test
    fun `portrait source center crop produces normalized bounds`() {
        val rect = calculateArtworkCropRect(
            viewportSize = IntSize(100, 100),
            sourceSize = IntSize(100, 200),
            zoom = 1f,
            offset = Offset.Zero,
        )

        assertEquals(0f, rect.left, TOLERANCE)
        assertEquals(0.25f, rect.top, TOLERANCE)
        assertEquals(1f, rect.right, TOLERANCE)
        assertEquals(0.75f, rect.bottom, TOLERANCE)
    }

    @Test
    fun `zoom crops center portion`() {
        val rect = calculateArtworkCropRect(
            viewportSize = IntSize(100, 100),
            sourceSize = IntSize(100, 100),
            zoom = 2f,
            offset = Offset.Zero,
        )

        assertEquals(0.25f, rect.left, TOLERANCE)
        assertEquals(0.25f, rect.top, TOLERANCE)
        assertEquals(0.75f, rect.right, TOLERANCE)
        assertEquals(0.75f, rect.bottom, TOLERANCE)
    }

    @Test
    fun `pan is reflected in normalized bounds`() {
        val rect = calculateArtworkCropRect(
            viewportSize = IntSize(100, 100),
            sourceSize = IntSize(200, 100),
            zoom = 2f,
            offset = Offset(50f, 0f),
        )

        assertEquals(0.25f, rect.left, TOLERANCE)
        assertEquals(0.25f, rect.top, TOLERANCE)
        assertEquals(0.5f, rect.right, TOLERANCE)
        assertEquals(0.75f, rect.bottom, TOLERANCE)
    }

    @Test
    fun `invalid viewport or source returns zero rect`() {
        val invalidViewport = calculateArtworkCropRect(
            viewportSize = IntSize.Zero,
            sourceSize = IntSize(100, 100),
            zoom = 1f,
            offset = Offset.Zero,
        )
        assertEquals(ArtworkCropRect(0f, 0f, 0f, 0f), invalidViewport)

        val invalidSource = calculateArtworkCropRect(
            viewportSize = IntSize(100, 100),
            sourceSize = IntSize.Zero,
            zoom = 1f,
            offset = Offset.Zero,
        )
        assertEquals(ArtworkCropRect(0f, 0f, 0f, 0f), invalidSource)
    }

    @Test
    fun `source bounds map normalized crop to pixels`() {
        val bounds = ArtworkCropRect(0.25f, 0f, 0.75f, 1f).toSourceBounds(200, 100)

        assertEquals(ArtworkSourceBounds(left = 50, top = 0, right = 150, bottom = 100), bounds)
    }

    @Test
    fun `source bounds clamp out of range values`() {
        val bounds = ArtworkCropRect(-1f, -0.5f, 2f, 1.5f).toSourceBounds(100, 50)

        assertEquals(ArtworkSourceBounds(left = 0, top = 0, right = 100, bottom = 50), bounds)
    }

    @Test
    fun `source bounds keep at least one pixel for inverted crop`() {
        val bounds = ArtworkCropRect(0.5f, 0.5f, 0.5f, 0.5f).toSourceBounds(100, 80)

        assertEquals(ArtworkSourceBounds(left = 50, top = 40, right = 51, bottom = 41), bounds)
    }

    @Test
    fun `source bounds return zero for invalid dimensions`() {
        val bounds = ArtworkCropRect(0f, 0f, 1f, 1f).toSourceBounds(0, 100)

        assertEquals(ArtworkSourceBounds(0, 0, 0, 0), bounds)
    }

    private companion object {
        private const val TOLERANCE = 0.0001f
    }
}
