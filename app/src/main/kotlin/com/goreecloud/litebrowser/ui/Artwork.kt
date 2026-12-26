package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/** The colours of the icon's two windows, for pictures. The approved drawings set them, not the site or the phone. */
class ArtColors(val ground: Color, val band: Color, val track: Color, val far: Color, val back: Color, val mid: Color, val front: Color, val dot: Color, val ink: Color, val onBand: Color)

private val Day = ArtColors(Color(0xFFC2410C), Color(0xFFFFE3D3), Color(0xFFFFCFB5), Color(0xFFFFE3D3), Color(0xFFFFB48F), Color(0xFFFFC3A3), Color.White, Color(0xFFC2410C), Color.White, Color(0xFF7C2D12))
private val Night = ArtColors(Color(0xFF1D1210), Color(0xFF2E1A12), Color(0xFF4A2614), Color(0xFF5A2811), Color(0xFF8A3A17), Color(0xFF8A3A17), Color(0xFFFF9A6B), Color(0xFF1D1210), Color(0xFFFFF3EC), Color(0xFFFFC7AB))

@Composable fun isNight() = MaterialTheme.colorScheme.background.luminance() < .5f
@Composable fun artColors() = if (isNight()) Night else Day

private fun parse(d: String) = PathParser().parsePathString(d).toPath()

object Drawn {
    val Photos by lazy { parse("M4 6.5h16v12H4zM4 16l5-5l4 4l2.5-2.5L20 17M15.5 10h.01") }
    val Notes by lazy { parse("M6 4h12v16H6zM9 8.5h6M9 12h6M9 15.5h3.5") }
    val News by lazy { parse("M4.5 5h15v14h-15zM8 9h8M8 12.5h8M8 16h4") }
    val Movies by lazy { parse("M4.5 6h15v12h-15zM10.5 9.5v5l4-2.5z") }
    val Key by lazy { parse("M8.5 8.5a4 4 0 1 0 0 8a4 4 0 1 0 0-8zM12.5 12.5H20M17 12.5v3.5") }
    val Back by lazy { parse("M36 33h30a7 7 0 0 1 7 7v4h-20a9 9 0 0 0-9 9v20h-8a7 7 0 0 1-7-7v-26a7 7 0 0 1 7-7z") }
    val Front by lazy { parse("M56 48h17a8 8 0 0 1 8 8v17a8 8 0 0 1-8 8h-17a8 8 0 0 1-8-8v-17a8 8 0 0 1 8-8z") }
    val Arrow by lazy { parse("M58 71l13-13M61 58h10v10") }
}

fun DrawScope.window(x: Float, y: Float, w: Float, h: Float, fill: Color, dot: Color, r: Float = 30f, halo: Color? = null) {
    if (halo != null) drawRoundRect(halo, Offset(x - 9, y - 9), Size(w + 18, h + 18), CornerRadius(r + 9))
    drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r))
    drawCircle(dot, 4f, Offset(x + 20, y + 19)); drawCircle(dot, 4f, Offset(x + 35, y + 19))
}

fun DrawScope.lines(path: Path, x: Float, y: Float, side: Float, color: Color, stroke: Float = 1.9f) =
    withTransform({ translate(x, y); scale(side / 24, side / 24, Offset.Zero) }) { drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

fun DrawScope.tile(path: Path, x: Float, y: Float, side: Float, fill: Color, ink: Color) {
    drawRoundRect(fill, Offset(x, y), Size(side, side), CornerRadius(side * .3f)); lines(path, x + side / 4, y + side / 4, side / 2, ink)
}

fun DrawScope.face(image: ImageBitmap, x: Float, y: Float, side: Float) = drawImage(image, dstOffset = IntOffset(x.toInt(), y.toInt()), dstSize = IntSize(side.toInt(), side.toInt()), filterQuality = FilterQuality.High)

/** The two windows of the app's icon, without its tile. */
@Composable
fun IconMark(size: Dp, back: Color, front: Color, arrow: Color) = Canvas(Modifier.size(size)) {
    val s = this.size.width / 56
    withTransform({ scale(s, s, Offset.Zero); translate(-27f, -29f) }) {
        drawPath(Drawn.Back, back); drawPath(Drawn.Front, front); drawPath(Drawn.Arrow, arrow, style = Stroke(4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
