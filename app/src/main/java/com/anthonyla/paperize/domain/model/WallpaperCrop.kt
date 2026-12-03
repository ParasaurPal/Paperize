package com.anthonyla.paperize.domain.model

data class WallpaperCrop(
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val isDefault: Boolean get() = zoom == 1f && offsetX == 0f && offsetY == 0f

    fun validate(): WallpaperCrop = copy(
        zoom = (zoom.takeIf(Float::isFinite) ?: 1f).coerceIn(1f, 4f),
        offsetX = (offsetX.takeIf(Float::isFinite) ?: 0f).coerceIn(-1f, 1f),
        offsetY = (offsetY.takeIf(Float::isFinite) ?: 0f).coerceIn(-1f, 1f)
    )
}
