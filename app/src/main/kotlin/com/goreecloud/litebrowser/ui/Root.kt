package com.goreecloud.litebrowser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.MainActivity
import com.goreecloud.litebrowser.data.Shortcuts
import com.goreecloud.ui.material3.*

@Composable
fun Root(host: LiteBrowserApp, activity: MainActivity, theme: String, setTheme: (String) -> Unit) {
    val library by host.library.library.collectAsState()
    var tab by rememberSaveable { mutableStateOf("library") }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(activity.request) {
        activity.request?.let { (kind, value) -> when (kind) { MainActivity.EDIT -> { adding = null; editing = value }; MainActivity.TAB -> { adding = null; editing = null; tab = value }; else -> { editing = null; adding = value } }; activity.request = null }
    }
    val target = editing?.let { id -> library.apps.firstOrNull { it.id == id } }
    BackHandler(!host.guide.settingUp && (adding != null || target != null || tab != "library") || host.guide.settingUp && (adding != null || target != null)) { when { adding != null -> adding = null; target != null -> editing = null; else -> tab = "library" } }

    Box(Modifier.fillMaxSize().background(GoreeCloudTheme.colors.canvas)) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            when {
                // Something another app shared goes first; the guide waits.
                host.guide.settingUp && adding == null && target == null -> SetupScreen(host, activity, snack)
                adding != null -> AddScreen(host, adding!!, library.apps.mapNotNull { it.space }.distinct(), snack) { adding = null }
                target != null -> EditScreen(host, target, library.apps, snack) { editing = null }
                else -> GoreeAdaptiveNavigation(listOf(
                    GoreeDestination("library", "Library") { Glyph(Glyphs.Library, size = 22.dp) },
                    GoreeDestination("sessions", "Sessions") { Glyph(Glyphs.Sessions, size = 22.dp) },
                    GoreeDestination("shield", "Shield") { Glyph(Glyphs.Shield, size = 22.dp) },
                    GoreeDestination("settings", "Settings") { Glyph(Glyphs.Settings, size = 22.dp) },
                ), tab, { tab = it }) {
                    // GC UI already keeps this area clear of the navigation bar.
                    Box(Modifier.fillMaxSize().fadeOutBottom(GoreeCloudTheme.colors.canvas)) { when (tab) {
                        "library" -> LibraryScreen(host, library.apps, add = { adding = "" }, edit = { editing = it })
                        "sessions" -> SessionsScreen(host, library.apps) { editing = it }
                        "shield" -> ShieldScreen(library) { editing = it }
                        else -> SettingsScreen(host, library, theme, setTheme, snack) { host.guide.restartTips(); if (library.apps.isNotEmpty()) tab = "library" }
                    } }
                }
            }
        }
        if (!host.guide.settingUp && adding == null && target == null) when (tab) {
            "library" -> Tip(host.guide, 1, "Hold an app to change it", "Its name, sign-in, lock and what it blocks.") { library.apps.firstShown()?.let { activity.startActivity(Shortcuts.intent(activity, it.id)) } }
            "sessions" -> Tip(host.guide, 3, "Tap an app to move it", "Put it in a space, on its own, or make it a burner.") {}
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 84.dp))
    }
}

/** Space after the last item on a tab, so it can scroll clear of the fade. */
val TabEnd = 32.dp

/** Scrolling text fades out above the navigation bar instead of being cut in half. */
private fun Modifier.fadeOutBottom(canvas: Color) = drawWithContent {
    drawContent()
    val h = 24.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(canvas.copy(alpha = 0f), canvas), size.height - h, size.height), Offset(0f, size.height - h), Size(size.width, h))
}

/** Keeps a full screen clear of the clock and, in landscape, of the camera. */
@Composable
fun Modifier.clearOfEdges() = windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))

/** A thin edge, so a pale icon doesn't melt into the background. */
@Composable
fun Modifier.iconEdge(shape: Shape) = border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .12f), shape)

/** [inset] is the side margin that the parent has already added. */
@Composable
fun ScreenTitle(text: String, back: (() -> Unit)? = null, inset: Dp = 0.dp, actions: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(start = (if (back == null) 20.dp else 6.dp) - inset, end = 20.dp - inset), verticalAlignment = Alignment.CenterVertically) {
    if (back != null) IconButton(back, Modifier.size(48.dp)) { Glyph(Glyphs.Back, "Back") }
    Text(text, Modifier.weight(1f).padding(start = if (back == null) 0.dp else 6.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    actions()
}

/** Filters as you type, so there is no search button to press. */
@Composable
fun FilterField(query: String, set: (String) -> Unit, label: String, modifier: Modifier = Modifier) = OutlinedTextField(query, set, modifier.fillMaxWidth(), placeholder = { Text(label) }, singleLine = true,
    shape = androidx.compose.foundation.shape.RoundedCornerShape(50), leadingIcon = { Glyph(Glyphs.Search, size = 20.dp) },
    trailingIcon = if (query.isEmpty()) null else { { IconButton({ set("") }) { Glyph(Glyphs.Close, "Clear", size = 20.dp) } } })

@Composable
fun GroupTitle(text: String) = Text(text, Modifier.padding(top = 26.dp, bottom = 6.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
