package com.igor.frosthome.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import com.igor.frosthome.data.FolderShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val HexagonShape = GenericShape { size, _ ->
    val r = min(size.width, size.height) / 2f
    val cx = size.width / 2f
    val cy = size.height / 2f
    for (i in 0 until 6) {
        val a = PI / 3 * i - PI / 2
        val x = cx + r * cos(a).toFloat()
        val y = cy + r * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val FlowerShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = min(size.width, size.height) / 2f
    val petals = 8
    val steps = 120
    for (i in 0..steps) {
        val t = 2 * PI * i / steps
        val rr = r * (0.88 + 0.12 * cos(petals * t))
        val x = cx + (rr * cos(t)).toFloat()
        val y = cy + (rr * sin(t)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun FolderShape.toShape(): Shape = when (this) {
    FolderShape.Circle -> CircleShape
    FolderShape.Squircle -> RoundedCornerShape(32)
    FolderShape.Square -> RoundedCornerShape(14)
    FolderShape.Teardrop -> RoundedCornerShape(50, 50, 50, 12)
    FolderShape.Hexagon -> HexagonShape
    FolderShape.Flower -> FlowerShape
}
