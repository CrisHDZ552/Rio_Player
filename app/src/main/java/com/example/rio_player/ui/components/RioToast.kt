package com.example.rio_player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Non-queueing instant toast controller.
 * Calling [show] rapidly cancels the previous timer and replaces the visible message immediately
 * so messages never pile up or replay one-by-one.
 */
@Stable
class RioToastState(private val scope: CoroutineScope) {
    var currentMessage by mutableStateOf<String?>(null)
        private set

    var currentActionLabel by mutableStateOf<String?>(null)
        private set

    var messageVersion by mutableLongStateOf(0L)
        private set

    private var currentActionCallback: (() -> Unit)? = null
    private var dismissJob: Job? = null

    fun show(message: String, durationMs: Long = 2200L) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        dismissJob?.cancel()
        currentActionLabel = null
        currentActionCallback = null
        currentMessage = clean
        messageVersion += 1L
        dismissJob = scope.launch {
            delay(durationMs)
            currentMessage = null
            currentActionLabel = null
            currentActionCallback = null
        }
    }

    fun showWithAction(
        message: String,
        actionLabel: String,
        durationMs: Long = 5200L,
        onAction: () -> Unit
    ) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        dismissJob?.cancel()
        currentMessage = clean
        currentActionLabel = actionLabel.trim().takeIf { it.isNotEmpty() }
        currentActionCallback = onAction
        messageVersion += 1L
        dismissJob = scope.launch {
            delay(durationMs)
            currentMessage = null
            currentActionLabel = null
            currentActionCallback = null
        }
    }

    fun triggerAction() {
        val action = currentActionCallback
        dismiss()
        action?.invoke()
    }

    fun dismiss() {
        dismissJob?.cancel()
        dismissJob = null
        currentMessage = null
        currentActionLabel = null
        currentActionCallback = null
    }
}

@Composable
fun rememberRioToastState(): RioToastState {
    val scope = rememberCoroutineScope()
    return remember(scope) { RioToastState(scope) }
}

@Composable
fun RioToastHost(
    toastState: RioToastState,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val message = toastState.currentMessage

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(tween(150)) +
                slideInVertically(tween(190)) { it / 2 } +
                scaleIn(tween(190), initialScale = 0.94f),
            exit = fadeOut(tween(170)) +
                slideOutVertically(tween(170)) { it / 2 }
        ) {
            val shown = message.orEmpty()
            val actionLabel = toastState.currentActionLabel
            val hasAction = !actionLabel.isNullOrBlank()
            val formattedText = if (isMonochrome) sanitizeToastForMonochrome(shown) else shown
            val accentBarColor = if (hasAction && !isMonochrome) Color(0xFFFFB74D) else theme.primaryColor
            val actionContentColor = if (accentBarColor.luminance() > 0.45f) Color.Black else Color.White

            Surface(
                modifier = Modifier
                    .widthIn(min = 160.dp, max = 440.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { toastState.dismiss() },
                shape = RoundedCornerShape(18.dp),
                color = theme.cardContainerColor.copy(alpha = 0.97f),
                border = BorderStroke(1.2.dp, accentBarColor.copy(alpha = 0.72f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentBarColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accentBarColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasAction) Icons.Default.WarningAmber else Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = accentBarColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f, fill = false)) {
                        AnimatedContent(
                            targetState = formattedText,
                            transitionSpec = {
                                fadeIn(tween(110)) togetherWith fadeOut(tween(80))
                            },
                            label = "rioToastMessageSwap"
                        ) { targetText ->
                            Text(
                                text = targetText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (hasAction) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            onClick = { toastState.triggerAction() },
                            shape = RoundedCornerShape(50),
                            color = accentBarColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = null,
                                    tint = actionContentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = actionLabel!!,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = actionContentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sanitizeToastForMonochrome(text: String): String {
    return text.replace(Regex("[\\p{So}\\p{Cn}]+"), "").replace(Regex("\\s{2,}"), " ").trim()
}
