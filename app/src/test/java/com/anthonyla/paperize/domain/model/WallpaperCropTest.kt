package com.anthonyla.paperize.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperCropTest {
    @Test
    fun validateClampsZoomAndOffsets() {
        val crop = WallpaperCrop(zoom = 9f, offsetX = -3f, offsetY = 2f).validate()

        assertEquals(WallpaperCrop.MAX_ZOOM, crop.zoom, 0f)
        assertEquals(-1f, crop.offsetX, 0f)
        assertEquals(1f, crop.offsetY, 0f)
    }

    @Test
    fun validateReplacesNonFiniteValuesWithDefaults() {
        val crop = WallpaperCrop(
            zoom = Float.NaN,
            offsetX = Float.POSITIVE_INFINITY,
            offsetY = Float.NEGATIVE_INFINITY
        ).validate()

        assertEquals(WallpaperCrop.MIN_ZOOM, crop.zoom, 0f)
        assertEquals(0f, crop.offsetX, 0f)
        assertEquals(0f, crop.offsetY, 0f)
    }

    @Test
    fun defaultCropIsIdentifiedCorrectly() {
        assertTrue(WallpaperCrop().isDefault)
        assertFalse(WallpaperCrop(zoom = 1.1f).isDefault)
    }
}
