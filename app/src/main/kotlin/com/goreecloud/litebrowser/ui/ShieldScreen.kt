package com.goreecloud.litebrowser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.webkit.WebViewCompat
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.runtime.ProofLine
import com.goreecloud.litebrowser.runtime.Profiles
import com.goreecloud.ui.material3.*
import kotlinx.coroutines.launch

@Composable
fun ShieldScreen(library: LibraryFile, edit: (String) -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var proof by remember { mutableStateOf<List<ProofLine>?>(null) }; var running by remember { mutableStateOf(false) }
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = TabEnd)) {
        ScreenTitle("Shield")
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("%,d".format(library.blockedTotal), style = MaterialTheme.typography.displayMedium)
            Text(if (library.blockedTotal == 1L) "request blocked" else "requests blocked", color = soft)

            GroupTitle("Isolation proof")
            Text("Don't take our word for it. This plants a secret in one session and tries to find it from others, on this phone.", color = soft)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                proof?.let { lines ->
                    val ok = lines.all { it.passed }
                    Text(if (ok) "Sessions are separate" else "Sessions are not fully separate", style = MaterialTheme.typography.titleMedium, color = if (ok) GoreeCloudTheme.colors.positive else GoreeCloudTheme.colors.negative)
                    Spacer(Modifier.height(6.dp))
                    lines.forEach { l -> Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Glyph(if (l.passed) Glyphs.Check else Glyphs.Close, if (l.passed) "Passed" else "Failed", size = 20.dp, tint = if (l.passed) GoreeCloudTheme.colors.positive else GoreeCloudTheme.colors.negative); Spacer(Modifier.width(12.dp)); Text(l.label)
                    } }
                    Spacer(Modifier.height(12.dp))
                }
            }
            GoreeExpressiveButton(if (proof == null) "Run the proof" else "Run again", { running = true; scope.launch { proof = try { Profiles.prove(context) } finally { running = false } } }, busyLabel = "Testing".takeIf { running }, variant = GoreeButtonVariant.Tonal)

            GroupTitle("Always allowed")
            val granted = library.apps.flatMap { a -> listOf("Camera" to a.camera, "Microphone" to a.microphone, "Location" to a.location).filter { it.second == Grant.ALLOW }.map { a to it.first } }
            if (granted.isEmpty()) Text("No app can use your camera, microphone or location without asking.", color = soft)
            granted.forEach { (a, what) -> Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Settings") { edit(a.id) }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { Text(a.name, Modifier.weight(1f)); Text(what, color = soft); Glyph(Glyphs.Forward, size = 18.dp, tint = soft) } }

            GroupTitle("Weaker settings")
            val weak = library.apps.flatMap { a -> listOfNotNull("Not encrypted".takeIf { Address.isHttp(a.startUrl) }, "Tracker blocking off".takeIf { !a.blockTrackers }, "Cookies from other sites on".takeIf { a.thirdPartyCookies }).map { a to it } }
            if (weak.isEmpty()) Text("Every app is using the protected defaults.", color = soft)
            weak.forEach { (a, what) -> Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Settings") { edit(a.id) }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(a.name); Text(what, color = soft, style = MaterialTheme.typography.bodySmall) }; Glyph(Glyphs.Forward, size = 18.dp, tint = soft) } }

            GroupTitle("Engine")
            val engine = remember { WebViewCompat.getCurrentWebViewPackage(context) }
            Text(engine?.let { "Android System WebView ${it.versionName}" } ?: "No WebView found on this phone")
            Text("Your phone updates it. Lite Browser depends on it for security fixes, so keep it current.", color = soft, style = MaterialTheme.typography.bodySmall)
        }
    }
}
