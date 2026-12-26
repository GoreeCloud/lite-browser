package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.data.Guide

/** Marks the real control that tip [n] points at. */
@Composable
fun Modifier.tipSpot(guide: Guide, n: Int): Modifier {
    DisposableEffect(n) { onDispose { guide.spots.remove(n) } }
    return onGloballyPositioned { guide.spots[n] = it.boundsInRoot() }
}

/** One tip: a ring around the control and a note beside it. Everything outside the note keeps working. */
@Composable
fun Tip(guide: Guide, n: Int, title: String, text: String, next: () -> Unit) {
    val spot = guide.spots[n]
    if (guide.tip != n || spot == null || spot.width <= 0 || spot.height <= 0) return
    val night = isNight(); val accent = MaterialTheme.colorScheme.primary
    val fill = if (night) Color(0xFFFFE3D3) else Color(0xFF2A1710); val ink = if (night) Color(0xFF2A1005) else Color.White; val soft = if (night) Color(0xFF7C2D12) else Color(0xFFF3CDB9)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = LocalDensity.current; val below = spot.center.y < constraints.maxHeight * .55f
        val width = minOf(maxWidth - 32.dp, 420.dp)
        val x = with(d) { spot.center.x.toDp() - width / 2 }.coerceIn(16.dp, maxOf(16.dp, maxWidth - width - 16.dp))
        val top = with(d) { spot.bottom.toDp() } + 18.dp; val bottom = maxHeight - with(d) { spot.top.toDp() } + 18.dp
        Canvas(Modifier.fillMaxSize()) {
            val grow = 3.dp.toPx(); val edges = 8.dp.toPx()
            // A row can be as wide as the screen; the ring stays fully visible.
            val at = Offset(maxOf(spot.left - grow, edges), spot.top - grow); val area = Size(minOf(spot.right + grow, size.width - edges) - at.x, spot.height + 2 * grow)
            val round = CornerRadius(minOf(24.dp.toPx(), area.height / 2))
            drawRoundRect(accent.copy(alpha = .22f), at, area, round, Stroke(11.dp.toPx())); drawRoundRect(accent, at, area, round, Stroke(3.dp.toPx()))
            val px = spot.center.x.coerceIn(x.toPx() + 34.dp.toPx(), (x + width).toPx() - 34.dp.toPx())
            val edge = if (below) top.toPx() + 1 else size.height - bottom.toPx() - 1; val up = if (below) -1 else 1
            val w = 12.dp.toPx(); val h = 12.dp.toPx()
            drawPath(Path().apply { moveTo(px - w, edge); lineTo(px - 2.dp.toPx(), edge + up * h); quadraticTo(px, edge + up * (h + 2.dp.toPx()), px + 2.dp.toPx(), edge + up * h); lineTo(px + w, edge); close() }, fill)
        }
        Surface(Modifier.align(if (below) Alignment.TopStart else Alignment.BottomStart).padding(start = x, top = if (below) top else 0.dp, bottom = if (below) 0.dp else bottom).width(width)
            .semantics { paneTitle = "Tip $n of ${Guide.TIPS}"; liveRegion = LiveRegionMode.Polite; isTraversalGroup = true; traversalIndex = -1f }, RoundedCornerShape(26.dp), fill, ink, shadowElevation = 10.dp) {
            Column(Modifier.padding(start = 18.dp, top = 18.dp, end = 10.dp, bottom = 8.dp)) {
                Row(Modifier.padding(end = 8.dp)) {
                    IconMark(44.dp, if (night) Color(0xFFF0936A) else Color(0xFFFFB48F), if (night) Color(0xFFC2410C) else Color.White, if (night) Color.White else Color(0xFFC2410C))
                    Spacer(Modifier.width(14.dp))
                    Column { Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() }); Spacer(Modifier.height(3.dp)); Text(text, color = soft, style = MaterialTheme.typography.bodyMedium) }
                }
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$n of ${Guide.TIPS}", Modifier.weight(1f), color = soft, style = MaterialTheme.typography.bodyMedium)
                    if (n < Guide.TIPS) TextButton(guide::endTips, Modifier.heightIn(min = 48.dp)) { Text("No more tips", color = soft) }
                    TextButton({ guide.did(n); next() }, Modifier.heightIn(min = 48.dp)) { Text(if (n < Guide.TIPS) "Next" else "Done", color = ink, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
