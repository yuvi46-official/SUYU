package com.music.vivi.ui.component

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** Superellipse (n = 4) filling the given bounds. */
object SquircleShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val halfWidth = size.width / 2f
        val halfHeight = size.height / 2f
        val path = Path()
        val steps = 180
        for (i in 0 until steps) {
            val angle = 2.0 * PI * i / steps
            val c = cos(angle).toFloat()
            val s = sin(angle).toFloat()
            val x = halfWidth + halfWidth * sign(c) * abs(c).pow(0.5f)
            val y = halfHeight + halfHeight * sign(s) * abs(s).pow(0.5f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
