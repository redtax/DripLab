package com.driplab.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import kotlin.math.abs
import kotlin.math.min

@Composable
fun NotePhotoThumbnailStrip(
    photoPaths: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    onClick: (Int) -> Unit
) {
    val existing = photoPaths.filter { it.isNotBlank() && File(it).exists() }
    if (existing.isEmpty()) return
    val listState = rememberLazyListState()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxItemWidth = if (existing.size == 1) maxWidth else maxWidth * 0.9f
        Row(
            modifier = Modifier.fillMaxWidth().height(height),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (existing.size > 1) {
                Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                    if (listState.canScrollBackward) {
                        Icon(
                            Icons.Default.KeyboardArrowLeft,
                            contentDescription = "向左还有照片",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f).height(height),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = true
            ) {
                itemsIndexed(existing) { index, path ->
                    val bitmap = remember(path) { BitmapFactory.decodeFile(path) }
                    val naturalWidth = if (bitmap != null && bitmap.height > 0) {
                        height * (bitmap.width.toFloat() / bitmap.height.toFloat())
                    } else {
                        height
                    }
                    val itemWidth = min(naturalWidth.value, maxItemWidth.value).dp
                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(height)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onClick(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "照片 ${index + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Text(
                                "图片无法加载",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (existing.size > 1) {
                Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                    if (listState.canScrollForward) {
                        Icon(
                            Icons.Default.KeyboardArrowRight,
                            contentDescription = "向右还有照片",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotePhotoViewerDialog(
    photoPaths: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    val existing = remember(photoPaths) { photoPaths.filter { it.isNotBlank() && File(it).exists() } }
    if (existing.isEmpty()) return
    val startIndex = initialIndex.coerceIn(0, existing.lastIndex)
    val pagerState = rememberPagerState(initialPage = startIndex) { existing.size }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                ZoomablePhoto(path = existing[page], onTap = onDismiss)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${existing.size}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
                    }
                }
                if (pagerState.currentPage > 0 || pagerState.currentPage < existing.lastIndex) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            Icon(
                                Icons.Default.KeyboardArrowLeft,
                                contentDescription = "左侧还有照片",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (pagerState.currentPage < existing.lastIndex) {
                            Icon(
                                Icons.Default.KeyboardArrowRight,
                                contentDescription = "右侧还有照片",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomablePhoto(path: String, onTap: () -> Unit) {
    val bitmap = remember(path) {
        File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(path) }
    }
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offset by remember(path) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap == null) {
            Text("图片无法加载", color = Color.White)
        } else {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "放大查看照片",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .pointerInput(path) {
                        detectTapGestures(
                            onTap = { onTap() },
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2f
                                }
                            }
                        )
                    }
                    .pointerInput(path) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    scale = (scale * zoomChange).coerceIn(1f, 5f)
                                    offset = if (scale <= 1f) Offset.Zero
                                    else clampOffset(offset + panChange, scale, containerSize)
                                    event.changes.forEach { it.consume() }
                                } else if (pressed.size == 1 && scale > 1f) {
                                    val panChange = event.calculatePan()
                                    offset = clampOffset(offset + panChange, scale, containerSize)
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentScale = ContentScale.Fit
            )
        }
    }
}

private fun clampOffset(offset: Offset, scale: Float, size: IntSize): Offset {
    if (size.width == 0 || size.height == 0) return offset
    val maxX = abs(size.width * (scale - 1f) / 2f)
    val maxY = abs(size.height * (scale - 1f) / 2f)
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}
