package com.example.rio_player.ui.components

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun AvatarCropDialog(
    sourceUriOrPath: String,
    theme: PlayerThemeOption,
    initialScale: Float = 1f,
    initialNormX: Float = 0f,
    initialNormY: Float = 0f,
    onDismiss: () -> Unit,
    onSaved: (storedPath: String, isGif: Boolean, scale: Float, normX: Float, normY: Float) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var isLoading by remember(sourceUriOrPath) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var isGif by remember(sourceUriOrPath) { mutableStateOf(false) }
    var previewBitmap by remember(sourceUriOrPath) { mutableStateOf<Bitmap?>(null) }
    var sourceWidth by remember(sourceUriOrPath) { mutableFloatStateOf(1f) }
    var sourceHeight by remember(sourceUriOrPath) { mutableFloatStateOf(1f) }
    var loadFailed by remember(sourceUriOrPath) { mutableStateOf(false) }

    var scale by remember(sourceUriOrPath) { mutableFloatStateOf(initialScale.coerceIn(1f, 3.5f)) }
    var normOffsetX by remember(sourceUriOrPath) { mutableFloatStateOf(initialNormX.coerceIn(-1f, 1f)) }
    var normOffsetY by remember(sourceUriOrPath) { mutableFloatStateOf(initialNormY.coerceIn(-1f, 1f)) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(sourceUriOrPath) {
        isLoading = true
        loadFailed = false
        val detectedGif = withContext(Dispatchers.IO) {
            AvatarStorageManager.isGifSource(context, sourceUriOrPath)
        }
        isGif = detectedGif
        if (!detectedGif) {
            val bmp = withContext(Dispatchers.IO) {
                AvatarStorageManager.decodePreviewBitmap(context, sourceUriOrPath, maxDimension = 1024)
            }
            if (bmp != null) {
                previewBitmap = bmp
                sourceWidth = bmp.width.toFloat().coerceAtLeast(1f)
                sourceHeight = bmp.height.toFloat().coerceAtLeast(1f)
            } else {
                loadFailed = true
            }
        }
        isLoading = false
    }

    // Compute exact pan bounds matching AvatarStorageManager.saveCroppedStaticAvatar
    val vpSide = viewportSize.width.toFloat().coerceAtLeast(1f)
    val baseScale = max(vpSide / sourceWidth, vpSide / sourceHeight)
    val dispW = sourceWidth * baseScale * scale
    val dispH = sourceHeight * baseScale * scale
    val maxPanX = ((dispW - vpSide) / 2f).coerceAtLeast(0f)
    val maxPanY = ((dispH - vpSide) / 2f).coerceAtLeast(0f)
    val translationXPx = normOffsetX * maxPanX
    val translationYPx = normOffsetY * maxPanY

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGif) Icons.Default.Gif else Icons.Default.Crop,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGif) "Encuadrar GIF de perfil" else "Recortar foto de perfil",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = if (isGif) "Animado • Se guarda optimizado en la app" else "Arrastra o haz zoom para encuadrar",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Square Viewport with Circular Vignette Cutout
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(sourceWidth, sourceHeight) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                                val curSide = viewportSize.width.toFloat().coerceAtLeast(1f)
                                val curBase = max(curSide / sourceWidth, curSide / sourceHeight)
                                val curMaxX = ((sourceWidth * curBase * newScale - curSide) / 2f).coerceAtLeast(0f)
                                val curMaxY = ((sourceHeight * curBase * newScale - curSide) / 2f).coerceAtLeast(0f)

                                val oldMaxX = ((sourceWidth * curBase * scale - curSide) / 2f).coerceAtLeast(0f)
                                val oldMaxY = ((sourceHeight * curBase * scale - curSide) / 2f).coerceAtLeast(0f)
                                val nextPxX = (normOffsetX * oldMaxX + pan.x).coerceIn(-curMaxX, curMaxX)
                                val nextPxY = (normOffsetY * oldMaxY + pan.y).coerceIn(-curMaxY, curMaxY)

                                scale = newScale
                                normOffsetX = if (curMaxX > 0.5f) (nextPxX / curMaxX).coerceIn(-1f, 1f) else 0f
                                normOffsetY = if (curMaxY > 0.5f) (nextPxY / curMaxY).coerceIn(-1f, 1f) else 0f
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                color = theme.primaryColor,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        loadFailed -> {
                            Text(
                                text = "No se pudo cargar la imagen",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                        }
                        isGif -> {
                            LoopingGifView(
                                sourceUriOrPath = sourceUriOrPath,
                                maxDimension = 420,
                                isMonochrome = isMonochrome,
                                scale = scale,
                                translationXPx = translationXPx,
                                translationYPx = translationYPx,
                                contentDescription = "Vista previa GIF",
                                onIntrinsicSizeKnown = { w, h ->
                                    sourceWidth = w
                                    sourceHeight = h
                                },
                                onLoadFailed = { loadFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        previewBitmap != null -> {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "Vista previa de recorte",
                                contentScale = ContentScale.Crop,
                                colorFilter = if (isMonochrome) {
                                    ColorFilter.colorMatrix(
                                        androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
                                    )
                                } else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = translationXPx
                                        translationY = translationYPx
                                    }
                            )
                        }
                    }

                    // Circular Vignette Mask & Ring Overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val maskPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            addOval(Rect(0f, 0f, size.width, size.height))
                        }
                        drawPath(
                            path = maskPath,
                            color = Color.Black.copy(alpha = 0.62f)
                        )
                        drawCircle(
                            color = theme.primaryColor,
                            radius = (size.minDimension / 2f) - 1.5.dp.toPx(),
                            style = Stroke(width = 2.2.dp.toPx())
                        )
                    }
                }

                // Zoom Slider + Reset Button
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zoom ${(scale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        TextButton(
                            onClick = {
                                scale = 1f
                                normOffsetX = 0f
                                normOffsetY = 0f
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Centrar",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor
                            )
                        }
                    }

                    Slider(
                        value = scale,
                        onValueChange = { nextScale ->
                            scale = nextScale
                            if (nextScale <= 1.01f) {
                                // Keep horizontal/vertical pan valid for non-square images
                                normOffsetX = normOffsetX.coerceIn(-1f, 1f)
                                normOffsetY = normOffsetY.coerceIn(-1f, 1f)
                            }
                        },
                        valueRange = 1f..3.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = theme.primaryColor,
                            activeTrackColor = theme.primaryColor,
                            inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.3f)
                        )
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.surfaceColor.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = if (isGif) {
                            "Tu GIF se copiará optimizado dentro de la app para cargar más rápido y funcionar siempre."
                        } else {
                            "El recorte se guardará en 512×512 WebP dentro de la app para ocupar menos memoria."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading && !loadFailed && !isSaving,
                onClick = {
                    isSaving = true
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            if (isGif) {
                                AvatarStorageManager.saveGifAvatar(context, sourceUriOrPath)
                            } else {
                                AvatarStorageManager.saveCroppedStaticAvatar(
                                    context = context,
                                    sourceUriOrPath = sourceUriOrPath,
                                    scale = scale,
                                    normOffsetX = normOffsetX,
                                    normOffsetY = normOffsetY
                                )
                            }
                        }
                        isSaving = false
                        if (saved != null) {
                            if (saved.isGif) {
                                onSaved(saved.storedPath, true, scale, normOffsetX, normOffsetY)
                            } else {
                                onSaved(saved.storedPath, false, 1f, 0f, 0f)
                            }
                        } else {
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = onPrimaryColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardando...", fontFamily = customization.fontFamily, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = if (isGif) "Guardar GIF" else "Guardar recorte",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text("Cancelar", fontFamily = customization.fontFamily, color = theme.textColorSecondary)
            }
        }
    )
}
