package com.anthonyla.paperize.service.wallpaper

import android.content.Context
import android.graphics.Bitmap
import androidx.core.net.toUri
import com.anthonyla.paperize.core.ScalingType
import com.anthonyla.paperize.core.ScreenType
import com.anthonyla.paperize.domain.model.ScheduleSettings
import com.anthonyla.paperize.domain.model.Wallpaper
import com.anthonyla.paperize.domain.repository.SettingsRepository
import com.anthonyla.paperize.service.image.adaptiveBrightnessAdjustment
import com.anthonyla.paperize.service.image.getDeviceScreenSize
import com.anthonyla.paperize.service.image.processBitmap
import com.anthonyla.paperize.service.image.retrieveBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class WallpaperRenderer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    suspend fun render(wallpaper: Wallpaper, screen: ScreenType, settings: ScheduleSettings): Bitmap? = withContext(Dispatchers.IO) {
        // HOME or LOCK: BOTH is split earlier, LIVE renders itself
        val home = screen != ScreenType.LOCK
        val effects = if (home) settings.homeEffects else settings.lockEffects
        val scaling = settings.scalingType
        val crop = settingsRepository.getWallpaperCrop(wallpaper.id, screen)
        // Preserve launcher scrolling unless this wallpaper has a custom crop.
        val keepOverflow = home && scaling == ScalingType.FILL &&
            settings.homeScrollingEnabled && crop.isDefault
        val size = getDeviceScreenSize(context)
        var bitmap = retrieveBitmap(
            context, wallpaper.uri.toUri(), size.width, size.height, scaling,
            keepOverflow, settings.blurFitBackground, crop
        ) ?: return@withContext null
        try {
            val processed = processBitmap(bitmap, effects)
            if (processed !== bitmap) bitmap.recycle()
            bitmap = processed
            if (settings.adaptiveBrightness) adaptiveBrightnessAdjustment(context, bitmap)
            ensureActive()
            bitmap
        } catch (e: Exception) {
            bitmap.recycle()
            throw e
        }
    }
}
