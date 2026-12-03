package com.anthonyla.paperize.domain.model

data class WallpaperCrop(
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val isDefault: Boolean get() = zoom == MIN_ZOOM && offsetX == 0f && offsetY == 0f

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
    }

    fun validate(): WallpaperCrop = copy(
        zoom = (zoom.takeIf(Float::isFinite) ?: MIN_ZOOM).coerceIn(MIN_ZOOM, MAX_ZOOM),
        offsetX = (offsetX.takeIf(Float::isFinite) ?: 0f).coerceIn(-1f, 1f),
        offsetY = (offsetY.takeIf(Float::isFinite) ?: 0f).coerceIn(-1f, 1f)
    )
}
