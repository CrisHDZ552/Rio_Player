package com.example.rio_player.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.data.GifDecoder
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * Pure Jetpack Compose animated GIF renderer backed by our streaming GifDecoder.
 *
 * - Zero AndroidView and zero AnimatedImageDrawable (completely eliminates AOSP
 *   AnimatedImageDrawable NPE crashes and RenderThread freezes).
 * - Starts animating immediately on Frame 0 and loops infinitely without ever stalling.
 * - Automatically pauses ticking when the Activity stops and resumes immediately on start.
 */
@Composable
fun LoopingGifView(
    sourceUriOrPath: String,
    modifier: Modifier = Modifier,
    maxDimension: Int = 360,
    isMonochrome: Boolean = false,
    scale: Float = 1f,
    translationXPx: Float = 0f,
    translationYPx: Float = 0f,
    contentDescription: String? = null,
    onIntrinsicSizeKnown: ((width: Float, height: Float) -> Unit)? = null,
    onLoadFailed: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var decoder by remember(sourceUriOrPath, maxDimension) { mutableStateOf<GifDecoder?>(null) }
    var displayedBitmap by remember(sourceUriOrPath, maxDimension) { mutableStateOf<ImageBitmap?>(null) }
    var currentFrameIndex by remember(sourceUriOrPath, maxDimension) { mutableIntStateOf(0) }

    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateGif = perfState.canAnimateGifs && isScreenActive

    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isLifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Lock-free cleanup when leaving composition or changing source (never stalls Main Thread)
    DisposableEffect(decoder) {
        val active = decoder
        onDispose {
            active?.release()
        }
    }

    // Load GIF header + immediately decode Frame 0 off the main thread.
    // When GIF animations are disabled OR this screen/drawer is currently hidden (isScreenActive == false),
    // decode only a lightweight cached static preview instead of retaining a multi-MB GifDecoder in RAM!
    val wantsAnimatedDecoder = perfState.settings.animationsEnabled &&
        perfState.settings.gifAnimationsEnabled &&
        isScreenActive

    LaunchedEffect(sourceUriOrPath, maxDimension, wantsAnimatedDecoder) {
        decoder?.release()
        decoder = null
        currentFrameIndex = 0

        if (!wantsAnimatedDecoder) {
            val staticBmp = withContext(Dispatchers.IO) {
                AvatarStorageManager.decodePreviewBitmap(context, sourceUriOrPath, maxDimension = maxDimension)
            }
            if (staticBmp != null) {
                onIntrinsicSizeKnown?.invoke(
                    staticBmp.width.toFloat().coerceAtLeast(1f),
                    staticBmp.height.toFloat().coerceAtLeast(1f)
                )
                displayedBitmap = staticBmp.asImageBitmap()
            } else {
                displayedBitmap = null
                onLoadFailed?.invoke()
            }
            return@LaunchedEffect
        }

        val parsed = withContext(Dispatchers.IO) {
            GifDecoder.loadFromSource(context, sourceUriOrPath, maxDimension = maxDimension)
        }

        if (parsed != null) {
            try {
                onIntrinsicSizeKnown?.invoke(
                    parsed.sourceWidth.toFloat().coerceAtLeast(1f),
                    parsed.sourceHeight.toFloat().coerceAtLeast(1f)
                )
                val firstFrame = withContext(Dispatchers.Default) {
                    parsed.decodeFrame(0)
                }
                if (isActive && !parsed.isReleased()) {
                    decoder = parsed
                    displayedBitmap = firstFrame.asImageBitmap()
                } else {
                    parsed.release()
                }
            } catch (t: Throwable) {
                parsed.release()
                throw t
            }
        } else {
            // Graceful fallback if the file is actually a static image with a .gif extension
            val fallbackBmp = withContext(Dispatchers.IO) {
                AvatarStorageManager.decodePreviewBitmap(context, sourceUriOrPath, maxDimension = maxDimension)
            }
            if (fallbackBmp != null) {
                onIntrinsicSizeKnown?.invoke(
                    fallbackBmp.width.toFloat().coerceAtLeast(1f),
                    fallbackBmp.height.toFloat().coerceAtLeast(1f)
                )
                displayedBitmap = fallbackBmp.asImageBitmap()
            } else {
                displayedBitmap = null
                onLoadFailed?.invoke()
            }
        }
    }

    // Smooth infinite frame loop — pauses immediately when backgrounded, occluded by another screen, or optimization disables GIFs
    LaunchedEffect(decoder, isLifecycleResumed, canAnimateGif) {
        val activeDecoder = decoder ?: return@LaunchedEffect
        if (!isLifecycleResumed || !canAnimateGif || activeDecoder.frameCount <= 1) return@LaunchedEffect

        val minDelayMs = if (perfState.isLightThermalThrottle) 80L else 50L
        while (isActive && !activeDecoder.isReleased()) {
            val frameDelay = activeDecoder.getFrameDelayMs(currentFrameIndex).toLong().coerceAtLeast(minDelayMs)
            delay(frameDelay)
            if (!isActive || activeDecoder.isReleased()) break
            val nextIdx = (currentFrameIndex + 1) % activeDecoder.frameCount
            val nextBmp = withContext(Dispatchers.Default) {
                activeDecoder.decodeFrame(nextIdx)
            }
            if (!isActive || activeDecoder.isReleased()) break
            currentFrameIndex = nextIdx
            displayedBitmap = nextBmp.asImageBitmap()
        }
    }

    val bmp = displayedBitmap
    if (bmp != null) {
        val monoFilter = remember(isMonochrome) {
            if (isMonochrome) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else null
        }

        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            colorFilter = monoFilter,
            modifier = modifier.graphicsLayer {
                if (scale != 1f || translationXPx != 0f || translationYPx != 0f) {
                    scaleX = scale
                    scaleY = scale
                    translationX = translationXPx
                    translationY = translationYPx
                }
            }
        )
    }
}
