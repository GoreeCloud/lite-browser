package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.data.Shortcuts
import com.goreecloud.litebrowser.data.SiteInspector
import com.goreecloud.litebrowser.runtime.Profiles
import com.goreecloud.ui.material3.*
import kotlinx.coroutines.launch

@Composable
fun EditScreen(host: LiteBrowserApp, app: LiteApp, apps: List<LiteApp>, snack: SnackbarHostState, close: () -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    val spaces = apps.mapNotNull { it.space }.distinct()
    fun change(f: (LiteApp) -> LiteApp) = host.library.edit(app.id, f)
    var name by remember(app.id) { mutableStateOf(app.name) }
    var url by remember(app.id) { mutableStateOf(app.startUrl) }; var urlError by remember { mutableStateOf<String?>(null) }
    var hosts by remember(app.id) { mutableStateOf(app.extraHosts.joinToString(", ")) }; var hostsError by remember { mutableStateOf<String?>(null) }
    var isolation by remember(app.id) { mutableStateOf(app.isolation) }; var space by remember(app.id) { mutableStateOf(app.space.orEmpty()) }
    var fetching by remember { mutableStateOf(false) }; var erase by remember { mutableStateOf(false) }; var remove by remember { mutableStateOf(false) }
    val ownProfile = ProfileNames.OWN + app.id
    fun leave() { Shortcuts.refresh(context, host.library.find(app.id) ?: app, host.icons); close() }

    Column(Modifier.fillMaxSize().clearOfEdges().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        ScreenTitle(app.name, ::leave) { GoreeExpressiveButton("Open", { context.startActivity(Shortcuts.intent(context, app.id)) }) }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(host, app, 64.dp); Spacer(Modifier.width(16.dp))
                Field("Name", name, null, Modifier.weight(1f)) { name = it.take(60); if (name.isNotBlank()) change { a -> a.copy(name = name.trim()) } }
            }
            Spacer(Modifier.height(10.dp))
            Field("Start page", url, urlError) { t -> url = t
                val r = Address.parse(t)
                urlError = when { r is AddressResult.Rejected -> r.reason; r is AddressResult.Ok && Address.isHttp(r.url) && !Address.isPrivateHost(r.host) -> "Plain http only works on your own network"; else -> null }
                // A new server means a new identity: certificates accepted for the old one don't carry over.
                if (urlError == null) (r as AddressResult.Ok).let { ok -> change { a -> a.copy(startUrl = ok.url, pins = if (ok.host == a.host) a.pins else emptyMap()) } }
            }

            GroupTitle("Sign-in")
            IsolationPicker(isolation, space, spaces, { v -> isolation = v; if (v != Isolation.SPACE || space.isNotBlank()) change { it.copy(isolation = v, space = space.trim().takeIf { v == Isolation.SPACE }) } },
                { s -> space = s; if (s.isNotBlank()) change { it.copy(isolation = Isolation.SPACE, space = s.trim()) } })

            GroupTitle("Links")
            GoreeExpressiveSwitch("Keep links to other sites here", app.offSite == OffSite.HERE, { v -> change { it.copy(offSite = if (v) OffSite.HERE else OffSite.BROWSER) } })
            GoreeExpressiveSwitch("Remove tracking from links", app.cleanLinks, { v -> change { it.copy(cleanLinks = v) } })
            Field("Also open these sites here", hosts, hostsError, hint = "Separate with commas") { t -> hosts = t
                val parts = t.split(',', ' ', '\n').filter { it.isNotBlank() }; val ok = parts.map { Address.parse(it) as? AddressResult.Ok }
                hostsError = if (ok.any { it == null }) "Check the spelling" else null
                if (hostsError == null) change { a -> a.copy(extraHosts = ok.map { it!!.host }.distinct()) }
            }

            GroupTitle("Window")
            GoreeExpressiveSegments(listOf(GoreeSegment("BAR", "Bar"), GoreeSegment("BUTTON", "Button"), GoreeSegment("NONE", "Nothing")), app.chrome.name, { v -> change { it.copy(chrome = ChromeStyle.valueOf(v)) } }, Modifier.fillMaxWidth().padding(vertical = 6.dp))
            if (app.chrome == ChromeStyle.NONE) Text("The page fills the window. Swipe back to leave, and long-press the icon in your library to change this.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GoreeExpressiveSwitch("Darken pages with the dark theme", app.darkenPages, { v -> change { it.copy(darkenPages = v) } })
            GoreeExpressiveSwitch("Ask for the desktop site", app.desktopSite, { v -> change { it.copy(desktopSite = v) } })
            var zoom by remember(app.id) { mutableFloatStateOf(app.textZoom.toFloat()) }
            GoreeExpressiveSlider("Text size, ${zoom.toInt()}%", zoom, { zoom = it }, valueRange = 50f..200f, steps = 14, onValueChangeFinished = { change { it.copy(textZoom = zoom.toInt()) } })

            GroupTitle("Privacy")
            GoreeExpressiveSwitch("Block ads and trackers", app.blockTrackers, { v -> change { it.copy(blockTrackers = v) } })
            GoreeExpressiveSwitch("Allow cookies from other sites", app.thirdPartyCookies, { v -> change { it.copy(thirdPartyCookies = v) } })
            GoreeExpressiveSwitch("Run scripts", app.javaScript, { v -> change { it.copy(javaScript = v) } })
            GrantRow("Camera", app.camera) { v -> change { it.copy(camera = v) } }
            GrantRow("Microphone", app.microphone) { v -> change { it.copy(microphone = v) } }
            GrantRow("Location", app.location) { v -> change { it.copy(location = v) } }

            GroupTitle("Lock")
            GoreeExpressiveSwitch("Unlock with your phone's screen lock", app.lock, { v -> change { it.locking(v) } })
            GoreeExpressiveSwitch("Hide from screenshots and Recents", app.hidden, { v -> change { it.hiding(v) } })
            if (app.lock && !app.hidden) Text("Its pages can be captured, and its picture can show in Recents, even though it is locked.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (app.pins.isNotEmpty()) {
                GroupTitle("Trusted certificates")
                app.pins.forEach { (h, print) -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(h); Text(print.uppercase().take(32).chunked(4).joinToString(" "), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    TextButton({ change { it.copy(pins = it.pins - h) } }) { Text("Remove") }
                } }
            }

            GroupTitle("Manage")
            if (Shortcuts.canPin(context)) ActionRow(Glyphs.Pin, "Add to home screen") { Shortcuts.pin(context, app, host.icons) }
            else Text(NO_PINNING, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ActionRow(Glyphs.Reload, if (fetching) "Getting the icon" else "Get the icon again", detail = "Reads it from ${app.host}") {
                if (!fetching) scope.launch {
                    fetching = true
                    val found = SiteInspector.inspect(context, Address.parse(app.startUrl) as AddressResult.Ok)
                    if (found.icon != null) { host.icons.save(app.id, found.icon); change { it.copy(accent = found.accent ?: it.accent) } }
                    fetching = false
                    snack.showSnackbar(if (found.icon != null) "Icon updated" else "${app.host} didn't offer an icon")
                }
            }
            if (app.isolation != Isolation.BURNER) ActionRow(Glyphs.Trash, when (app.isolation) { Isolation.SPACE -> "Erase the ${app.space} session"; Isolation.SHARED -> "Erase the shared session"; else -> "Erase sign-in and data" }) { erase = true }
            ActionRow(Glyphs.Close, "Remove ${app.name}", MaterialTheme.colorScheme.error) { remove = true }
            Spacer(Modifier.height(40.dp))
        }
    }
    if (erase) {
        val with = apps.filter { it.id != app.id && it.isolation == app.isolation && it.isolation != Isolation.OWN && (it.isolation != Isolation.SPACE || ProfileNames.spaceKey(it.space) == ProfileNames.spaceKey(app.space)) }
        Confirm("Erase this session?", "You'll be signed out of ${(listOf(app.name) + with.map { it.name }).joinToString()}. Anything saved only on this phone is lost.", "Erase", { erase = false }) {
            if (app.isolation == Isolation.SHARED || Profiles.supported) Profiles.erase(ProfileNames.forApp(app, "")); scope.launch { snack.showSnackbar("Session erased") } }
    }
    if (remove) Confirm("Remove ${app.name}?", if (app.isolation == Isolation.OWN) "Its sign-in and data are erased too." else "Its session is shared, so that stays for the other apps.", "Remove", { remove = false }) {
        if (Profiles.supported) Profiles.erase(ownProfile)
        host.icons.delete(app.id); Shortcuts.retire(context, app.id); host.library.remove(app.id); close()
    }
}

@Composable
private fun Field(label: String, value: String, error: String?, modifier: Modifier = Modifier.fillMaxWidth(), hint: String? = null, set: (String) -> Unit) =
    OutlinedTextField(value, set, modifier, label = { Text(label) }, isError = error != null, supportingText = (error ?: hint)?.let { { Text(it) } }, singleLine = true, shape = RoundedCornerShape(18.dp))

@Composable
private fun GrantRow(label: String, value: Grant, set: (Grant) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f)); GoreeExpressiveSegments(listOf(GoreeSegment("ASK", "Ask"), GoreeSegment("ALLOW", "Allow"), GoreeSegment("DENY", "Never")), value.name, { set(Grant.valueOf(it)) }, Modifier.width(236.dp))
}

@Composable
fun ActionRow(image: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface, detail: String? = null, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Glyph(image, size = 22.dp, tint = color); Spacer(Modifier.width(16.dp)); Column { Text(label, color = color, style = MaterialTheme.typography.bodyLarge); detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}

@Composable
fun Confirm(title: String, text: String, action: String, dismiss: () -> Unit, go: () -> Unit) = AlertDialog(dismiss, title = { Text(title) }, text = { Text(text) },
    confirmButton = { TextButton({ dismiss(); go() }) { Text(action, color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(dismiss) { Text("Cancel") } })
