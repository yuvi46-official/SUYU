package com.music.vivi.ui.player.lyricsanimation

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import com.music.vivi.ui.component.SquircleShape
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Size
import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.toPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val COOKIE_COUNT = 3
private val COOKIE_SIZE = 20.dp
private val COOKIE_GAP = 10.dp
private val ROW_HEIGHT = 44.dp
private val ROW_SPACING = 16.dp

private const val MIN_TAIL_MS = 600f
private const val MAX_TAIL_MS = 1800f
private const val TAIL_FRACTION = 0.18f

private const val MIN_ROTATION_PERIOD_MS = 1200f
private const val MAX_ROTATION_PERIOD_MS = 2800f

private val COOKIE_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)

/**
 * Creates and caches the normalized 9-sided "cookie" polygon path using
 * official Material 3 Expressive [MaterialShapes.Cookie9Sided], centered
 * exactly at (0, 0) with a radius of 1.0f so it rotates perfectly on its own axis.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object CookiePolygonCache {
    val path: AndroidPath by lazy {
        // Squircle centred at (0, 0) with radius 1
        val outline = SquircleShape.createOutline(Size(2f, 2f), LayoutDirection.Ltr, Density(1f)) as Outline.Generic
        AndroidPath(outline.path.asAndroidPath()).apply { offset(-1f, -1f) }
    }
}

/**
 * Animated 9-sided rotating "cookie" pause indicator for musical interludes and instrumental breaks.
 *
 * Built with Material 3 Expressive [MaterialShapes.Cookie9Sided].
 *
 * The rotation is a continuous, uninterrupted rhythm throughout the break.
 * As each cookie sequentially pops up, it dynamically joins the ongoing spinning rhythm
 * without stopping or pausing previous cookies. In the final countdown tail before vocals resume,
 * all visible cookies smoothly scale down and close together.
 */
@Composable
fun InstrumentalCookieIndicator(
    timeMs: Long,
    untilMs: Long,
    isActive: Boolean,
    clock: State<Long>,
    color: Color,
    lineAlpha: Float,
    blurRadius: Dp,
    glowRoom: Dp,
    onSeek: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    val swell by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isActive) 400 else 350,
            easing = COOKIE_EASING
        ),
        label = "cookieSwell"
    )

    val maybeBlur = if (blurRadius > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(blurRadius, BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    val totalWidth = COOKIE_SIZE * COOKIE_COUNT + COOKIE_GAP * (COOKIE_COUNT - 1)
    val boxAlignment = when (alignment) {
        Alignment.CenterHorizontally -> Alignment.Center
        Alignment.End -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    Box(
        contentAlignment = boxAlignment,
        modifier = modifier
            .fillMaxWidth()
            .height((ROW_HEIGHT + ROW_SPACING) * swell)
            .clipToBounds()
    ) {
        Box(
            modifier = Modifier
                .then(maybeBlur)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onSeek)
                .padding(glowRoom)
                .size(width = totalWidth, height = COOKIE_SIZE)
                .graphicsLayer {
                    alpha = lineAlpha * swell
                }
                .drawBehind {
                    val totalSpan = (untilMs - timeMs).coerceAtLeast(1L).toFloat()
                    val elapsedMs = (clock.value - timeMs).toFloat().coerceIn(0f, totalSpan)
                    // Shuru me aate, aakhir me gayab hote floating notes
                    val tailMs = (totalSpan * TAIL_FRACTION).coerceIn(MIN_TAIL_MS, MAX_TAIL_MS)
                    val fade = (elapsedMs / 400f).coerceIn(0f, 1f) *
                        ((totalSpan - elapsedMs) / tailMs).coerceIn(0f, 1f)
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 30.dp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    val stride = (COOKIE_SIZE + COOKIE_GAP).toPx()
                    listOf("\u266A", "\u266B", "\u266A").forEachIndexed { i, note ->
                        val phase = (elapsedMs - i * 400f) / 1800f * 2f * PI.toFloat()
                        val wave = (1f - kotlin.math.cos(phase)) / 2f
                        paint.color = color.copy(alpha = (0.3f + 0.7f * wave) * fade).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(
                            note,
                            COOKIE_SIZE.toPx() / 2f + i * stride,
                            size.height / 2f + 10.dp.toPx() + 6.dp.toPx() - 12.dp.toPx() * wave,
                            paint
                        )
                    }
                }
        )
    }
}

