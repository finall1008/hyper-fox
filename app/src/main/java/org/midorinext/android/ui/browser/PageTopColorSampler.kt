package org.midorinext.android.ui.browser

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import mozilla.components.concept.engine.EngineView

private const val SAMPLE_WIDTH = 24
private const val SAMPLE_HEIGHT = 32
private const val PERIODIC_POLL_MS = 1800L
private const val SCROLL_QUIET_WINDOW_MS = 650L

internal fun findTextureView(view: View): TextureView? = when (view) {
    is TextureView -> view
    is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findTextureView(view.getChildAt(it)) }
    else -> null
}

/**
 * Extracts the dominant background color along the top edge of a scaled page bitmap.
 *
 * Samples rows 0..1 excluding horizontal outer margins, quantizes RGB channels into 16-step
 * buckets to resist small top-bar icons/text, and averages the pixels inside the winning bucket.
 */
internal fun extractTopEdgeColor(bitmap: Bitmap): Color? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null

    val pixels = IntArray(width * minOf(2, height))
    bitmap.getPixels(pixels, 0, width, 0, 0, width, minOf(2, height))
    return extractTopEdgeColorFromPixels(pixels, width, minOf(2, height))
}

internal fun extractTopEdgeColorFromPixels(pixels: IntArray, width: Int, rows: Int): Color? {
    if (width <= 0 || rows <= 0 || pixels.size < width * rows) return null

    val startX = if (width >= 6) 2 else 0
    val endX = if (width >= 6) width - 2 else width

    val bucketCounts = HashMap<Int, Int>(16)
    val bucketSumR = HashMap<Int, Long>(16)
    val bucketSumG = HashMap<Int, Long>(16)
    val bucketSumB = HashMap<Int, Long>(16)

    var validPixels = 0
    for (y in 0 until rows) {
        val rowOffset = y * width
        for (x in startX until endX) {
            val argb = pixels[rowOffset + x]
            val alpha = (argb ushr 24) and 0xFF
            if (alpha < 230) continue
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val bucket = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
            bucketCounts[bucket] = (bucketCounts[bucket] ?: 0) + 1
            bucketSumR[bucket] = (bucketSumR[bucket] ?: 0L) + r
            bucketSumG[bucket] = (bucketSumG[bucket] ?: 0L) + g
            bucketSumB[bucket] = (bucketSumB[bucket] ?: 0L) + b
            validPixels++
        }
    }

    if (validPixels == 0) return null

    var bestBucket = -1
    var bestCount = -1
    for ((bucket, count) in bucketCounts) {
        if (count > bestCount) {
            bestCount = count
            bestBucket = bucket
        }
    }
    if (bestBucket < 0 || bestCount <= 0) return null

    val avgR = ((bucketSumR[bestBucket] ?: 0L) / bestCount).toInt().coerceIn(0, 255)
    val avgG = ((bucketSumG[bestBucket] ?: 0L) / bestCount).toInt().coerceIn(0, 255)
    val avgB = ((bucketSumB[bestBucket] ?: 0L) / bestCount).toInt().coerceIn(0, 255)
    return Color(red = avgR, green = avgG, blue = avgB, alpha = 255)
}

private fun sampleEngineViewTopColor(engineView: EngineView?): Color? {
    val root = engineView?.asView() ?: return null
    val textureView = findTextureView(root) ?: return null
    if (!textureView.isAvailable || textureView.width <= 0 || textureView.height <= 0) return null
    val bitmap = runCatching { textureView.getBitmap(SAMPLE_WIDTH, SAMPLE_HEIGHT) }.getOrNull() ?: return null
    return try {
        extractTopEdgeColor(bitmap)
    } finally {
        bitmap.recycle()
    }
}

/**
 * Automatically tracks the top edge color of the active web page so the system status bar blends
 * seamlessly into both sites with `<meta name="theme-color">` and plain pages without one.
 */
@Composable
internal fun rememberSampledPageTopColor(
    engineView: EngineView?,
    url: String?,
    loadingProgress: Float,
    isLoading: Boolean,
    themeColor: Int?,
    fallbackColor: Color,
    enabled: Boolean,
    lastScrollTimestampMs: () -> Long = { 0L },
): Color {
    var sampledColor by remember(url) {
        mutableStateOf(themeColor?.let(::Color))
    }

    LaunchedEffect(themeColor, url) {
        if (sampledColor == null && themeColor != null) {
            sampledColor = Color(themeColor)
        }
    }

    // Immediate staged sampling on URL change or load completion.
    LaunchedEffect(engineView, url, isLoading, enabled) {
        if (!enabled || engineView == null) return@LaunchedEffect
        val delays = if (isLoading) listOf(120L, 420L) else listOf(60L, 280L, 750L)
        for (ms in delays) {
            delay(ms)
            withFrameNanos { }
            sampleEngineViewTopColor(engineView)?.let { sampledColor = it }
        }
    }

    // Extra sampling pulse as load crosses major visual milestones.
    val progressMilestone = when {
        loadingProgress >= 1f -> 3
        loadingProgress >= 0.7f -> 2
        loadingProgress >= 0.35f -> 1
        else -> 0
    }
    LaunchedEffect(engineView, url, progressMilestone, enabled) {
        if (!enabled || engineView == null || progressMilestone == 0) return@LaunchedEffect
        withFrameNanos { }
        sampleEngineViewTopColor(engineView)?.let { sampledColor = it }
    }

    // Low-frequency foreground poll so sticky-header color shifts stay matched without ever
    // stalling the UI/RenderThread with TextureView.getBitmap() during an active scroll or fling.
    LaunchedEffect(engineView, url, enabled) {
        if (!enabled || engineView == null) return@LaunchedEffect
        while (isActive) {
            delay(PERIODIC_POLL_MS)
            val elapsedSinceScroll = SystemClock.uptimeMillis() - lastScrollTimestampMs()
            if (elapsedSinceScroll < SCROLL_QUIET_WINDOW_MS) {
                delay((SCROLL_QUIET_WINDOW_MS - elapsedSinceScroll).coerceAtLeast(100L))
                if (SystemClock.uptimeMillis() - lastScrollTimestampMs() < SCROLL_QUIET_WINDOW_MS) {
                    continue
                }
            }
            withFrameNanos { }
            sampleEngineViewTopColor(engineView)?.let { sampledColor = it }
        }
    }

    return sampledColor ?: themeColor?.let(::Color) ?: fallbackColor
}
