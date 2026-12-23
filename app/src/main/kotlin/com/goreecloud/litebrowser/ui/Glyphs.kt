package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Original line glyphs, drawn on one 24-unit grid with one stroke. */
object Glyphs {
    private fun glyph(name: String, path: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()

    val Library = glyph("library", "M5.5 4h3a1.5 1.5 0 0 1 1.5 1.5v3a1.5 1.5 0 0 1-1.5 1.5h-3a1.5 1.5 0 0 1-1.5-1.5v-3a1.5 1.5 0 0 1 1.5-1.5zM15.5 4h3a1.5 1.5 0 0 1 1.5 1.5v3a1.5 1.5 0 0 1-1.5 1.5h-3a1.5 1.5 0 0 1-1.5-1.5v-3a1.5 1.5 0 0 1 1.5-1.5zM5.5 14h3a1.5 1.5 0 0 1 1.5 1.5v3a1.5 1.5 0 0 1-1.5 1.5h-3a1.5 1.5 0 0 1-1.5-1.5v-3a1.5 1.5 0 0 1 1.5-1.5zM15.5 14h3a1.5 1.5 0 0 1 1.5 1.5v3a1.5 1.5 0 0 1-1.5 1.5h-3a1.5 1.5 0 0 1-1.5-1.5v-3a1.5 1.5 0 0 1 1.5-1.5z")
    val Sessions = glyph("sessions", "M9 5a5.5 5.5 0 1 0 0 11a5.5 5.5 0 1 0 0-11zM15 8a5.5 5.5 0 1 0 0 11a5.5 5.5 0 1 0 0-11z")
    val Shield = glyph("shield", "M12 3l7.5 2.8v5.7c0 4.6-3.1 8-7.5 9.5c-4.4-1.5-7.5-4.9-7.5-9.5V5.800zM8.800 12l2.300 2.300l4.200-4.500")
    val Refused = glyph("refused", "M12 3l7.5 2.8v5.7c0 4.6-3.1 8-7.5 9.5c-4.4-1.5-7.5-4.9-7.5-9.5V5.800zM9.500 9.500l5 5M14.500 9.500l-5 5")
    val Settings = glyph("settings", "M4 7.500h9M17.500 7.500h2.500M15.250 5.250a2.250 2.250 0 1 0 0 4.500a2.250 2.250 0 1 0 0-4.500zM4 16.500h2.500M11 16.500h9M8.750 14.250a2.250 2.250 0 1 0 0 4.500a2.250 2.250 0 1 0 0-4.500z")
    val Add = glyph("add", "M12 5v14M5 12h14")
    val Back = glyph("back", "M14.500 5.500l-6.500 6.500l6.500 6.500")
    val Forward = glyph("forward", "M9.500 5.500l6.500 6.500l-6.500 6.500")
    val Close = glyph("close", "M6.500 6.500l11 11M17.500 6.500l-11 11")
    val Reload = glyph("reload", "M19.500 12a7.500 7.500 0 1 1-2.200-5.300L19.500 9M19.500 4.500V9H15")
    val Home = glyph("home", "M4 11.500l8-7l8 7M6 10v9.500h12V10")
    val More = glyph("more", "M5.500 12h.01M12 12h.01M18.500 12h.01")
    val Share = glyph("share", "M12 14.500V4M8 7.500L12 3.700l4 3.800M5.500 12v7.500h13V12")
    val Lock = glyph("lock", "M7 11h10a1.500 1.500 0 0 1 1.500 1.500v6a1.500 1.500 0 0 1-1.500 1.500H7a1.500 1.500 0 0 1-1.500-1.500v-6A1.500 1.500 0 0 1 7 11zM8 11V8a4 4 0 0 1 8 0v3")
    val Search = glyph("search", "M10.500 4.500a6 6 0 1 0 0 12a6 6 0 1 0 0-12zM15 15l5 5")
    val Outside = glyph("outside", "M14 4.500h5.500V10M19.500 4.500L11 13M17.500 13.500v6h-13v-13h6")
    val Flame = glyph("flame", "M12.500 3.500c.5 3.500 5.500 5.500 5.500 10.500a6 6 0 0 1-12 0c0-2.200 1-3.700 2.200-4.900c.4 1.500 1.200 2.200 2.200 2.400c.5-2.800 0-5.500 2.100-8z")
    val Trash = glyph("trash", "M4.500 7h15M9 7V4.500h6V7M6.500 7l.8 12.500h9.400L17.500 7")
    val Edit = glyph("edit", "M4.500 19.500h3.500L19 8.500L15.500 5L4.500 16z")
    val Check = glyph("check", "M5 12.500l4.500 4.500L19 7.500")
    val Warning = glyph("warning", "M12 4.500l8.500 15h-17zM12 10v4.500M12 17h.01")
    val Pin = glyph("pin", "M8 3.500h8a1.500 1.500 0 0 1 1.500 1.500v14a1.500 1.500 0 0 1-1.500 1.500H8A1.500 1.500 0 0 1 6.500 19V5A1.500 1.500 0 0 1 8 3.500zM12 8.500v7M8.500 12h7")
    val Group = glyph("group", "M7.500 7.500h12v12h-12zM4.500 16V4.500H16")
}

@Composable
fun Glyph(image: ImageVector, label: String? = null, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = androidx.compose.material3.LocalContentColor.current) =
    Icon(image, label, modifier.size(size), tint)
