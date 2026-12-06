package fr.cyring.battman.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.Composable

class BootSplash {

    companion object {
        val visibleState = MutableTransitionState(initialState = false)
        private var booted = false
    }

    @Composable
    fun Run(fadeDurationMs: Int = 3600, content: @Composable () -> Unit) {
        if (booted == false) {
            booted = true
            visibleState.targetState = true
        }

        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(animationSpec = tween(durationMillis = fadeDurationMs))
        ) {
            content()
        }
    }
}