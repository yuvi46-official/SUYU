/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// x, y (0..100 grid) and scale of one dot at each quarter of the loop
private val frames = listOf(
    Triple(35f, 35f, 1f),
    Triple(65f, 35f, 0.35f),
    Triple(65f, 65f, 1.35f),
    Triple(35f, 65f, 0.35f),
)

@Composable
fun SuyuLoader(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
) {
    val phase by rememberInfiniteTransition(label = "suyu_loader").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "phase"
    )
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension / 100f
            val base = progress?.invoke()?.times(0.75f) ?: phase
            colors.forEachIndexed { index, color ->
                val p = ((base + index / 3f) % 1f) * 4f
                val step = p.toInt() % 4
                val t = FastOutSlowInEasing.transform(p - p.toInt())
                val from = frames[step]
                val to = frames[(step + 1) % 4]
                fun mix(a: Float, b: Float) = a + (b - a) * t
                drawCircle(
                    color = color,
                    radius = 9f * unit * mix(from.third, to.third),
                    center = Offset(mix(from.first, to.first) * unit, mix(from.second, to.second) * unit)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuyuRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val fraction = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
    if (fraction <= 0f) return
    SuyuLoader(
        modifier = modifier.graphicsLayer {
            alpha = fraction
            scaleX = fraction
            scaleY = fraction
            translationY = 16.dp.toPx() * fraction
        },
        progress = if (isRefreshing) null else ({ fraction })
    )
}
