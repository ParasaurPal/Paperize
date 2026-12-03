package com.anthonyla.paperize.service.livewallpaper.renderer

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import com.anthonyla.paperize.core.ScalingType
import com.anthonyla.paperize.domain.model.WallpaperCrop
import com.anthonyla.paperize.service.image.decodeBitmap
import com.anthonyla.paperize.service.image.wallpaperCropRect

sealed interface ImageLoader {
    fun load(targetWidth: Int, targetHeight: Int): Bitmap?
}

object EmptyImageLoader : ImageLoader {
    override fun load(targetWidth: Int, targetHeight: Int): Bitmap? = null
}

class ContentUriImageLoader(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val scalingType: ScalingType,
    private val crop: WallpaperCrop = WallpaperCrop()
) : ImageLoader {
    override fun load(targetWidth: Int, targetHeight: Int): Bitmap? =
        decodeBitmap(contentResolver, uri, targetWidth, targetHeight, scalingType) { decodedWidth, decodedHeight ->
            if (scalingType == ScalingType.FILL && !crop.isDefault) {
                this.crop = wallpaperCropRect(decodedWidth, decodedHeight, targetWidth, targetHeight, crop)
            }
        }
}
