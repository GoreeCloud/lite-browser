package com.goreecloud.litebrowser.runtime

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.MainActivity
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.ui.*
import com.goreecloud.ui.material3.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuntimeScreen(a: RuntimeActivity) {
    val s = a.session; val app = a.app
    var menu by remember { mutableStateOf(false) }
    BackHandler { when { s.fullscreen != null -> a.closeFullscreen(); s.finding -> { s.finding = false; a.web?.clearMatches() }; a.web?.canGoBack() == true -> { s.trouble = null; a.web?.goBack() }; else -> if (app.isolation == Isolation.BURNER) a.finishAndRemoveTask() else a.moveTaskToBack(true) } }

    Surface(Modifier.fillMaxSize(), color = GoreeCloudTheme.colors.canvas) {
        if (!s.unlocked) return@Surface LockedPane(app.name, a::askUnlock)
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth().then(if (app.chrome == ChromeStyle.BAR) Modifier else Modifier.navigationBarsPadding()).imePadding()) {
                val stopped = s.trouble is Trouble.Stopped && a.web == null
                if (!stopped && s.trouble !is Trouble.Crashed) key(s.generation) { AndroidView({ a.web ?: a.createWeb() }, Modifier.fillMaxSize()) }
                s.trouble?.let { TroublePane(it, home = { a.go(app.startUrl) }, retry = a::retry, settings = { openSettings(a) }) }
                if (s.progress in 1..99 && s.trouble == null) LinearProgressIndicator({ s.progress / 100f }, Modifier.fillMaxWidth().height(3.dp))
                if (app.chrome == ChromeStyle.BUTTON) Surface({ menu = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp).size(48.dp), shape = CircleShape, color = GoreeCloudTheme.colors.lensSolid, shadowElevation = 4.dp) {
                    Box(contentAlignment = Alignment.Center) { Glyph(Glyphs.More, "Menu") }
                }
            }
            if (s.finding) FindBar(a)
            else if (app.chrome == ChromeStyle.BAR) Bar(a) { menu = true }
        }
        if (app.chrome == ChromeStyle.BAR && s.fullscreen == null && !s.finding && !menu) Tip(a.guide, 2, "This is the real address", "The glyph beside it says if the connection is encrypted. Tap here for the page menu.") {
            a.startActivity(Intent(a, MainActivity::class.java).putExtra(MainActivity.TAB, "sessions").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        s.fullscreen?.let { v -> AndroidView({ v }, Modifier.fillMaxSize().background(Color.Black)) }
    }
    if (menu) ModalBottomSheet({ menu = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = GoreeCloudTheme.colors.surface) { Menu(a) { menu = false } }
    Asks(s, app)
}

private fun openSettings(a: RuntimeActivity) = a.startActivity(Intent(a, MainActivity::class.java).putExtra(MainActivity.EDIT, a.app.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

@Composable
private fun Bar(a: RuntimeActivity, menu: () -> Unit) {
    val s = a.session
    Row(Modifier.fillMaxWidth().background(GoreeCloudTheme.colors.surface).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        BarButton(Glyphs.Back, "Back", s.canBack) { s.trouble = null; a.web?.goBack() }
        Row(Modifier.weight(1f).tipSpot(a.guide, 2).heightIn(min = 48.dp).clip(CircleShape).clickable(onClickLabel = "Page menu") { a.guide.did(2); menu() }.padding(horizontal = 12.dp), Arrangement.Center, Alignment.CenterVertically) {
            val host = Address.hostOf(s.url)
            val plain = Address.isHttp(s.url)
            // Never show a lock for a page that was refused or hasn't arrived.
            val sign = when {
                s.trouble is Trouble.Stopped -> Glyphs.Refused to "Not opened"
                s.trouble != null || host == null -> null
                plain -> Glyphs.Warning to "Not encrypted, home network"
                host in a.app.pins -> Glyphs.Lock to "Encrypted with the certificate you trusted"
                else -> Glyphs.Lock to "Encrypted"
            }
            if (a.app.isolation == Isolation.BURNER) { Glyph(Glyphs.Flame, "Burner session", size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(6.dp)) }
            sign?.let { (image, words) -> Glyph(image, words, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(6.dp)) }
            Text(host ?: a.app.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.StartEllipsis)
        }
        BarButton(Glyphs.Reload, "Reload", true, a::retry)
        BarButton(Glyphs.More, "Menu", true, menu)
    }
}

@Composable
private fun BarButton(image: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) = IconButton(onClick, Modifier.size(48.dp), enabled = enabled) { Glyph(image, label, size = 22.dp) }

@Composable
private fun Menu(a: RuntimeActivity, close: () -> Unit) {
    val s = a.session; val app = a.app
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
        Text(s.title.ifBlank { app.name }, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
        Text(sessionLine(app) + when (s.blocked) { 0 -> ""; 1 -> " · 1 request blocked"; else -> " · ${s.blocked} requests blocked" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.SpaceBetween) {
            Quick(Glyphs.Forward, "Forward", s.canForward) { a.web?.goForward(); close() }
            Quick(Glyphs.Home, "Start page") { a.go(app.startUrl); close() }
            Quick(Glyphs.Search, "Find") { s.finding = true; close() }
            Quick(Glyphs.Share, "Share", s.url.startsWith("http")) { a.shareText(); close() }
        }
        MenuRow(Glyphs.Outside, "Open in browser", s.url.startsWith("http")) { a.openOutside(); close() }
        MenuRow(Glyphs.Group, "Copy link", s.url.startsWith("http")) { a.copyLink(); close() }
        MenuRow(Glyphs.Settings, "Settings for ${app.name}") { openSettings(a); close() }
        MenuRow(Glyphs.Close, if (app.isolation == Isolation.BURNER) "Close and erase" else "Close") { a.finishAndRemoveTask() }
    }
}

@Composable
private fun Quick(image: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    GoreeExpressiveIconButton(label, onClick, Modifier.size(56.dp), enabled) { Glyph(image) }
    Text(label, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun MenuRow(image: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
    val c = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .38f)
    Glyph(image, size = 22.dp, tint = c); Spacer(Modifier.width(16.dp)); Text(label, color = c, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun FindBar(a: RuntimeActivity) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth().background(GoreeCloudTheme.colors.surface).navigationBarsPadding().imePadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(text, { text = it; if (it.isEmpty()) { a.web?.clearMatches(); a.session.matches = "" } else a.web?.findAllAsync(it) }, Modifier.weight(1f).focusRequester(focus), label = { Text("Find on page") },
            supportingText = a.session.matches.takeIf { it.isNotEmpty() }?.let { { Text(it) } }, singleLine = true, shape = RoundedCornerShape(18.dp))
        BarButton(Glyphs.Back, "Previous match", text.isNotEmpty()) { a.web?.findNext(false) }
        BarButton(Glyphs.Forward, "Next match", text.isNotEmpty()) { a.web?.findNext(true) }
        BarButton(Glyphs.Close, "Close find", true) { a.session.finding = false; a.session.matches = ""; a.web?.clearMatches() }
    }
}

@Composable
private fun LockedPane(name: String, unlock: () -> Unit) = Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
    Glyph(Glyphs.Lock, size = 40.dp); Spacer(Modifier.height(16.dp))
    Text("$name is locked", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(20.dp))
    GoreeExpressiveButton("Unlock", unlock)
}

@Composable
private fun TroublePane(t: Trouble, home: () -> Unit, retry: () -> Unit, settings: () -> Unit) = Column(
    Modifier.fillMaxSize().background(GoreeCloudTheme.colors.canvas).padding(32.dp), Arrangement.Center, Alignment.Start) {
    Glyph(if (t is Trouble.Stopped) Glyphs.Refused else Glyphs.Warning, size = 36.dp, tint = if (t is Trouble.Stopped) GoreeCloudTheme.colors.negative else MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(18.dp))
    Text(t.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() }); Spacer(Modifier.height(8.dp))
    Text(t.detail, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(24.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            t is Trouble.Stopped && t.fixInSettings -> { GoreeExpressiveButton("App settings", settings); GoreeExpressiveButton("Try again", home, variant = GoreeButtonVariant.Tonal) }
            t is Trouble.Stopped -> GoreeExpressiveButton("Start page", home)
            else -> GoreeExpressiveButton("Try again", retry)
        }
    }
}

@Composable
private fun Asks(s: Session, app: LiteApp) {
    s.certificate?.let { ask ->
        AlertDialog({ ask.answer(false) }, title = { Text("Is this your server?") }, text = {
            Column {
                Text("${ask.host} uses a certificate it made itself. Compare this fingerprint with the one on your server.")
                Text(ask.sha256.uppercase().chunked(4).chunked(4).joinToString("\n") { it.joinToString(" ") }, Modifier.padding(vertical = 14.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                Text("${app.name} will accept this exact certificate and nothing else. If it ever changes, Lite Browser stops and tells you.")
            }
        }, confirmButton = { TextButton({ ask.answer(true) }) { Text("Trust for ${app.name}") } }, dismissButton = { TextButton({ ask.answer(false) }) { Text("Don't open") } })
    }
    s.signIn?.let { ask ->
        var user by remember(ask) { mutableStateOf("") }; val pass = remember(ask) { TextFieldState() }
        AlertDialog({ ask.answer(null) }, title = { Text("Sign in to ${ask.host}") }, text = {
            Secret(app) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(user, { user = it }, label = { Text("User name") }, singleLine = true)
                OutlinedSecureTextField(pass, label = { Text("Password") })
                Text("Lite Browser doesn't save this.", style = MaterialTheme.typography.bodySmall)
            } }
        }, confirmButton = { TextButton({ ask.answer(user to pass.text.toString()) }, enabled = user.isNotEmpty()) { Text("Sign in") } }, dismissButton = { TextButton({ ask.answer(null) }) { Text("Cancel") } })
    }
    s.site?.let { ask ->
        AlertDialog({ ask.answer(false, false) }, title = { Text("Let ${app.name} use your ${ask.what}?") }, text = { Text("${ask.host} is asking. Only this lite app gets access.") },
            confirmButton = { Column(horizontalAlignment = Alignment.End) { TextButton({ ask.answer(true, false) }) { Text("Allow once") }; TextButton({ ask.answer(true, true) }) { Text("Always allow") }; TextButton({ ask.answer(false, true) }) { Text("Never allow") } } })
    }
}

/** A password window has its own screenshot choice. In a hidden app it stays hidden like everything else. */
@Composable
private fun Secret(app: LiteApp, content: @Composable () -> Unit) =
    if (app.hidden) content() else GoreeSecretScreen((LocalContext.current.applicationContext as LiteBrowserApp).screenshots, content)
