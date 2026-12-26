package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.core.Isolation
import com.goreecloud.litebrowser.core.LiteApp
import com.goreecloud.litebrowser.data.Shortcuts
import com.goreecloud.ui.material3.*

@Composable
fun AppIcon(host: LiteBrowserApp, app: LiteApp, size: Dp) {
    val tile = remember(app.id, app.name, app.accent, host.icons.revision) { host.icons.tile(app).asImageBitmap() }
    // The tile carries a launcher's 18 dp bleed on each side; crop it away here.
    val shape = RoundedCornerShape(size * .28f)
    Box(Modifier.size(size).clip(shape).iconEdge(shape)) { Image(tile, null, Modifier.requiredSize(size * 1.5f), contentScale = ContentScale.Crop) }
}

/** The app at the top left of the library, where the first tip points. */
fun List<LiteApp>.firstShown() = sortedWith(compareBy(nullsFirst(String.CASE_INSENSITIVE_ORDER)) { a: LiteApp -> a.space.takeIf { a.isolation == Isolation.SPACE } }.thenBy { it.name.lowercase() }).firstOrNull()

@Composable
fun LibraryScreen(host: LiteBrowserApp, apps: List<LiteApp>, add: () -> Unit, edit: (String) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val shown = apps.filter { q.isEmpty() || it.name.contains(q, true) || it.startUrl.contains(q, true) || it.space?.contains(q, true) == true }
    val spaces = shown.groupBy { it.space.takeIf { _ -> it.isolation == Isolation.SPACE } }.toSortedMap(compareBy(nullsFirst(String.CASE_INSENSITIVE_ORDER)) { it })
    if (apps.isEmpty()) return Empty(add)
    val first = apps.firstShown()?.id
    LazyVerticalGrid(GridCells.Adaptive(84.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = TabEnd), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { ScreenTitle("Lite Browser", inset = 16.dp) { GoreeExpressiveButton("Add", add, leadingIcon = { Glyph(Glyphs.Add, size = 18.dp) }) } }
        if (apps.size > 8 || q.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { FilterField(query, { query = it }, "Search your apps", Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) }
        if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text("Nothing matches “$q”.", Modifier.padding(4.dp, 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        spaces.forEach { (space, list) ->
            if (space != null) item(span = { GridItemSpan(maxLineSpan) }) { Text(space, Modifier.padding(start = 4.dp, top = 22.dp, bottom = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(list.sortedBy { it.name.lowercase() }, key = { it.id }) { app -> Tile(host, app, if (app.id == first) Modifier.tipSpot(host.guide, 1) else Modifier, { context.startActivity(Shortcuts.intent(context, app.id)) }, { host.guide.did(1); edit(app.id) }) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tile(host: LiteBrowserApp, app: LiteApp, modifier: Modifier, open: () -> Unit, edit: () -> Unit) = Column(
    modifier.clip(RoundedCornerShape(18.dp)).combinedClickable(onClickLabel = "Open", onLongClickLabel = "Settings", onLongClick = edit, onClick = open).padding(vertical = 12.dp, horizontal = 4.dp).fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally) {
    Box(contentAlignment = Alignment.BottomEnd) {
        AppIcon(host, app, 60.dp)
        val badge = when { app.lock -> Glyphs.Lock to "Locked"; app.isolation == Isolation.BURNER -> Glyphs.Flame to "Burner"; app.isolation == Isolation.SHARED -> Glyphs.Sessions to "Shared session"; else -> null }
        badge?.let { (g, label) -> Surface(Modifier.offset(5.dp, 5.dp).size(24.dp), CircleShape, GoreeCloudTheme.colors.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Box(contentAlignment = Alignment.Center) { Glyph(g, label, size = 14.dp) } } }
    }
    Text(app.name, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2, minLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Empty(add: () -> Unit) = Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 28.dp).padding(bottom = 96.dp), Arrangement.Center) {
    Box(Modifier.size(84.dp)) {
        Surface(Modifier.size(58.dp), RoundedCornerShape(18.dp), MaterialTheme.colorScheme.primaryContainer) {}
        Surface(Modifier.size(54.dp).align(Alignment.BottomEnd), RoundedCornerShape(16.dp), MaterialTheme.colorScheme.primary, shadowElevation = 6.dp) { Box(contentAlignment = Alignment.Center) { Glyph(Glyphs.Outside, size = 28.dp) } }
    }
    Spacer(Modifier.height(26.dp))
    Text("Every site, its own app", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(10.dp))
    Text("Add a website or one of your own servers. It opens in its own window and keeps its own sign-in.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(26.dp))
    GoreeExpressiveButton("Add your first site", add, leadingIcon = { Glyph(Glyphs.Add, size = 18.dp) })
}

/** The question no other app answers: who is signed in together? */
@Composable
fun SessionsScreen(host: LiteBrowserApp, apps: List<LiteApp>, edit: (String) -> Unit) {
    val groups = buildList {
        apps.filter { it.isolation == Isolation.SPACE }.groupBy { it.space!!.trim().lowercase() }.values.sortedBy { it.first().space }.forEach { add(Triple(it.first().space!!, "These apps share one sign-in", it)) }
        apps.filter { it.isolation == Isolation.SHARED }.takeIf { it.isNotEmpty() }?.let { add(Triple("Shared", "These apps share one sign-in", it)) }
        apps.filter { it.isolation == Isolation.OWN }.takeIf { it.isNotEmpty() }?.let { add(Triple("On their own", "Nothing is shared between these", it)) }
        apps.filter { it.isolation == Isolation.BURNER }.takeIf { it.isNotEmpty() }?.let { add(Triple("Burners", "Erased every time they close", it)) }
    }
    val first = groups.firstOrNull()?.third?.minByOrNull { it.name.lowercase() }?.id
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = TabEnd)) {
        item { ScreenTitle("Sessions"); Text("Who stays signed in together. Tap an app to move it.", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (groups.isEmpty()) item { Text("Add an app and its session appears here.", Modifier.padding(20.dp, 28.dp)) }
        groups.forEach { (name, what, list) ->
            item { Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 6.dp)) { Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() }); Text(what, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            items(list.sortedBy { it.name.lowercase() }, key = { it.id }) { app ->
                val linked = name != "On their own" && name != "Burners" && list.size > 1
                Row((if (app.id == first) Modifier.tipSpot(host.guide, 3) else Modifier).fillMaxWidth().clickable(onClickLabel = "Settings") { host.guide.did(3); edit(app.id) }.padding(horizontal = 20.dp, vertical = 8.dp).height(IntrinsicSize.Min).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(if (linked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                    Spacer(Modifier.width(14.dp)); AppIcon(host, app, 40.dp); Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) { Text(app.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(app.host, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Glyph(Glyphs.Forward, size = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
