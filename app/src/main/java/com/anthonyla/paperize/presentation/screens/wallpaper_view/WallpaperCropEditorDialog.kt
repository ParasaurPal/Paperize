package com.anthonyla.paperize.presentation.screens.wallpaper_view

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.anthonyla.paperize.R
import com.anthonyla.paperize.core.ScreenType
import com.anthonyla.paperize.core.WallpaperMode
import com.anthonyla.paperize.domain.model.WallpaperCrop
import com.anthonyla.paperize.service.image.getDeviceScreenSize
import kotlinx.coroutines.flow.Flow
import kotlin.math.max

@Composable
fun WallpaperCropEditorDialog(
    wallpaperUri: String,
    wallpaperName: String,
    wallpaperMode: WallpaperMode,
    cropFlow: (ScreenType) -> Flow<WallpaperCrop>,
    onSave: (ScreenType, WallpaperCrop) -> Unit,
    onDismiss: () -> Unit
) {
    val screens = if (wallpaperMode == WallpaperMode.LIVE) listOf(ScreenType.LIVE)
        else listOf(ScreenType.HOME, ScreenType.LOCK)
    var selectedName by rememberSaveable { mutableStateOf(screens.first().name) }
    val selected = screens.firstOrNull { it.name == selectedName } ?: screens.first()
    val flow = remember(selected) { cropFlow(selected) }
    val saved by flow.collectAsStateWithLifecycle(initialValue = WallpaperCrop())
    var draft by remember(selected) { mutableStateOf(saved) }
    LaunchedEffect(saved, selected) { draft = saved }

    val context = LocalContext.current
    // Use the same physical display dimensions as the wallpaper renderer, not an
    // arbitrary phone-shaped mockup. This keeps the crop preview's aspect ratio exact.
    val deviceScreenSize = remember(context) { getDeviceScreenSize(context) }
    val viewportAspectRatio = deviceScreenSize.width.toFloat() / deviceScreenSize.height.toFloat()
    val painter = rememberAsyncImagePainter(model = wallpaperUri.toUri())
    val intrinsic = painter.intrinsicSize
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val currentDraft by rememberUpdatedState(draft)
    val zoomSliderState = remember {
        SliderState(
            draft.zoom,
            0,
            WallpaperCrop.MIN_ZOOM..WallpaperCrop.MAX_ZOOM
        )
    }
    LaunchedEffect(draft.zoom) {
        zoomSliderState.value = draft.zoom
    }
    val baseScale = remember(intrinsic, viewport) {
        if (intrinsic.width > 0f && intrinsic.height > 0f && viewport.width > 0 && viewport.height > 0)
            max(viewport.width / intrinsic.width, viewport.height / intrinsic.height)
        else 1f
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.adjust_crop)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (screens.size > 1) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        screens.forEachIndexed { index, screen ->
                            SegmentedButton(
                                selected = selected == screen,
                                onClick = { selectedName = screen.name },
                                shape = SegmentedButtonDefaults.itemShape(index, screens.size)
                            ) {
                                Text(stringResource(if (screen == ScreenType.HOME) R.string.home else R.string.lock))
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.home_lock_crop_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(R.string.live_crop_shared_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier.height(336.dp)
                        .aspectRatio(viewportAspectRatio)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(18.dp))
                        .onSizeChanged { viewport = it }
                ) {
                    Image(
                        painter = painter,
                        contentDescription = wallpaperName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                            .graphicsLayer {
                                val maxX = ((intrinsic.width * baseScale * draft.zoom - size.width) / 2f).coerceAtLeast(0f)
                                val maxY = ((intrinsic.height * baseScale * draft.zoom - size.height) / 2f).coerceAtLeast(0f)
                                scaleX = draft.zoom
                                scaleY = draft.zoom
                                translationX = -draft.offsetX * maxX
                                translationY = -draft.offsetY * maxY
                            }
                            .pointerInput(viewport, intrinsic, baseScale) {
                                detectTransformGestures { _, pan, zoomChange, _ ->
                                    val zoom = (currentDraft.zoom * zoomChange)
                                        .coerceIn(WallpaperCrop.MIN_ZOOM, WallpaperCrop.MAX_ZOOM)
                                    val maxX = ((intrinsic.width * baseScale * zoom - viewport.width) / 2f).coerceAtLeast(1f)
                                    val maxY = ((intrinsic.height * baseScale * zoom - viewport.height) / 2f).coerceAtLeast(1f)
                                    draft = currentDraft.copy(
                                        zoom = zoom,
                                        offsetX = (currentDraft.offsetX - pan.x / maxX).coerceIn(-1f, 1f),
                                        offsetY = (currentDraft.offsetY - pan.y / maxY).coerceIn(-1f, 1f)
                                    )
                                }
                            }
                    )
                }
                Text(
                    text = stringResource(R.string.crop_gesture_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.zoom), modifier = Modifier.weight(1f))
                    Text("${(draft.zoom * 100).toInt()}%")
                }
                Slider(
                    state = zoomSliderState,
                    onValueChange = {
                        zoomSliderState.value = it
                        draft = draft.copy(zoom = it)
                    }
                )
                TextButton(onClick = { draft = WallpaperCrop() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.reset_to_default))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected, draft); onDismiss() }) {
                Text(stringResource(R.string.save_crop))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
