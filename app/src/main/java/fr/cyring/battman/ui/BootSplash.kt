package fr.cyring.battman.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import fr.cyring.battman.CentralColor
import fr.cyring.battman.CentralFont

class BootSplash(loaderText: String) {
    private var textSplash: String = loaderText

    companion object {
        @Volatile
        private var booted = false
    }

    @Composable
    fun Run(
        centralColor: CentralColor,
        fontConfig: CentralFont,
        fadeDurationMs: Int = 2200,
        onFinished: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        val alreadyBooted = remember { booted }
        if (alreadyBooted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(centralColor.splash.background)
            ) {
                content()
            }
        } else {
            val splashAlpha = remember { Animatable(0f) }
            val contentAlpha = remember { Animatable(0f) }

            LaunchedEffect(Unit) {
                val fadeInMs = (fadeDurationMs * 0.45f).toInt().coerceAtLeast(250)
                val holdMs = (fadeDurationMs * 0.15f).toLong().coerceAtLeast(200L)
                val crossFadeMs = (fadeDurationMs * 0.40f).toInt().coerceAtLeast(250)

                splashAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = fadeInMs,
                        easing = CubicBezierEasing(0.70f, 0f, 0.95f, 0.65f)
                    )
                )
                delay(holdMs.milliseconds)
                val fadeOutJob = launch {
                    splashAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = crossFadeMs)
                    )
                }
                val fadeInJob = launch {
                    contentAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = crossFadeMs)
                    )
                }
                fadeOutJob.join()
                fadeInJob.join()

                booted = true

                onFinished()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(centralColor.splash.background)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(centralColor.splash.background)
                        .graphicsLayer { alpha = contentAlpha.value }
                ) {
                    content()
                }
                if (splashAlpha.value > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = splashAlpha.value }
                            .background(Color.Transparent)
                            .clickable(
                                enabled = splashAlpha.value > 0.5f,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = textSplash,
                            color = centralColor.splash.foreground,
                            style = fontConfig.splashStyle,
                            textAlign = TextAlign.Center,
                            letterSpacing = 0.25.em
                        )
                    }
                }
            }
        }
    }
}