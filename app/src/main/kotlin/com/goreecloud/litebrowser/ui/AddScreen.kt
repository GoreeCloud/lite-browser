package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.data.*
import com.goreecloud.ui.material3.*
import kotlinx.coroutines.launch

@Composable
fun AddScreen(host: LiteBrowserApp, start: String, spaces: List<String>, snack: SnackbarHostState, close: () -> Unit) {
    val scope = rememberCoroutineScope(); val focus = remember { FocusRequester() }; val keys = LocalFocusManager.current; val context = LocalContext.current
    var address by remember { mutableStateOf(start) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Preview?>(null) }
    var name by remember { mutableStateOf("") }
    var isolation by remember { mutableStateOf(Isolation.OWN) }
    var space by remember { mutableStateOf(spaces.firstOrNull().orEmpty()) }

    fun look() {
        if (busy) return
        when (val r = Address.parse(address)) {
            is AddressResult.Rejected -> error = r.reason
            is AddressResult.Ok -> if (Address.isHttp(r.url) && !Address.isPrivateHost(r.host)) error = "${r.host} needs https. Plain http only works for servers on your own network" else {
                error = null; busy = true; keys.clearFocus()
                scope.launch { val p = SiteInspector.inspect(context, r); preview = p; name = p.name; busy = false }
            }
        }
    }
    LaunchedEffect(Unit) { if (start.isBlank()) focus.requestFocus() else look() }

    Column(Modifier.fillMaxSize().clearOfEdges().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        ScreenTitle("Add a site", close)
        Column(Modifier.padding(horizontal = 20.dp)) {
            OutlinedTextField(address, { address = it; error = null; preview = null }, Modifier.fillMaxWidth().focusRequester(focus), label = { Text("Address") }, placeholder = { Text("example.com or 192.168.1.20:8096") },
                isError = error != null, supportingText = error?.let { { Text(it) } }, singleLine = true, shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { look() }))
            Spacer(Modifier.height(16.dp))
            val p = preview
            if (p == null) GoreeExpressiveButton("Continue", ::look, enabled = address.isNotBlank(), busyLabel = "Reading the site".takeIf { busy })
            else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tile = remember(p, name) { IconStore.render(p.icon, name, p.accent).asImageBitmap() }
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).iconEdge(RoundedCornerShape(20.dp))) { Image(tile, null, Modifier.requiredSize(108.dp)) }
                    Spacer(Modifier.width(16.dp))
                    OutlinedTextField(name, { name = it.take(60) }, Modifier.weight(1f), label = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(18.dp))
                }
                Spacer(Modifier.height(14.dp))
                val (g, words) = when (p.note) {
                    Note.SECURE -> Glyphs.Lock to "Encrypted connection to ${p.host}"
                    Note.PRIVATE_HTTP -> Glyphs.Warning to "${p.host} isn't encrypted. That's allowed because it's on your own network"
                    Note.NEEDS_CERTIFICATE -> Glyphs.Shield to "${p.host} uses its own certificate. You'll check its fingerprint when you first open it"
                    Note.UNREACHABLE -> Glyphs.Warning to "${p.host} didn't answer just now. You can still add it"
                }
                Row { Glyph(g, size = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(10.dp)); Text(words, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                GroupTitle("Sign-in")
                IsolationPicker(isolation, space, spaces, { isolation = it }, { space = it })
                Spacer(Modifier.height(24.dp))
                val ready = name.isNotBlank() && (isolation != Isolation.SPACE || space.isNotBlank())
                fun create(pin: Boolean) {
                    val app = LiteApp(host.library.newId(), name.trim(), p.url, isolation, space.trim().takeIf { isolation == Isolation.SPACE }, accent = p.accent, createdAt = System.currentTimeMillis())
                    p.icon?.let { host.icons.save(app.id, it) }
                    host.library.save(app)
                    if (pin) Shortcuts.pin(context, app, host.icons)
                    close()
                }
                if (Shortcuts.canPin(context)) { GoreeExpressiveButton("Add to home screen", { create(true) }, Modifier.fillMaxWidth(), enabled = ready); Spacer(Modifier.height(10.dp))
                    GoreeExpressiveButton("Add to library only", { create(false) }, Modifier.fillMaxWidth(), GoreeButtonVariant.Quiet, ready)
                } else {
                    GoreeExpressiveButton("Add to library", { create(false) }, Modifier.fillMaxWidth(), enabled = ready)
                    Text(NO_PINNING, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

const val NO_PINNING = "Your home screen app doesn't accept icons from other apps, so open this from your library. A different home screen app may allow it."

@Composable
fun IsolationPicker(value: Isolation, space: String, spaces: List<String>, set: (Isolation) -> Unit, setSpace: (String) -> Unit) = Column {
    @Composable fun choice(v: Isolation, title: String, detail: String) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).selectable(value == v, role = Role.RadioButton) { set(v) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(value == v, null, Modifier.padding(end = 14.dp)); Column { Text(title, style = MaterialTheme.typography.bodyLarge); Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    choice(Isolation.OWN, "On its own", "Nothing is shared. Use this for a second account")
    choice(Isolation.SPACE, "In a space", "Shares its sign-in with the apps in that space")
    if (value == Isolation.SPACE) {
        OutlinedTextField(space, { setSpace(it.take(40)) }, Modifier.fillMaxWidth().padding(start = 34.dp, bottom = 4.dp), label = { Text("Space name") }, singleLine = true, shape = RoundedCornerShape(18.dp), isError = space.isBlank())
        if (spaces.isNotEmpty()) Row(Modifier.padding(start = 34.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { spaces.forEach { s -> FilterChip(s.equals(space.trim(), true), { setSpace(s) }, { Text(s, maxLines = 1, overflow = TextOverflow.Ellipsis) }, shape = RoundedCornerShape(50)) } }
    }
    choice(Isolation.SHARED, "Shared", "Shares one sign-in with every app set to Shared")
    choice(Isolation.BURNER, "Burner", "Starts signed out and is erased when you close it")
}
