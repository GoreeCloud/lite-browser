package com.goreecloud.litebrowser.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** An address someone types, and what was found there. The Add screen and the setup guide share it, so they refuse the same things. */
class SiteLookup(private val context: Context, private val scope: CoroutineScope, private val keys: FocusManager, start: String) {
    var address by mutableStateOf(start); private set
    var error by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var preview by mutableStateOf<Preview?>(null); private set
    var name by mutableStateOf("")

    fun type(text: String) { address = text; error = null; preview = null }

    fun look() {
        if (busy) return
        when (val r = Address.parse(address)) {
            is AddressResult.Rejected -> error = r.reason
            is AddressResult.Ok -> if (Address.isHttp(r.url) && !Address.isPrivateHost(r.host)) error = "${r.host} needs https. Plain http only works for servers on your own network" else {
                error = null; busy = true; keys.clearFocus()
                val asked = address
                scope.launch { val p = SiteInspector.inspect(context, r); busy = false; if (asked == address) { preview = p; name = p.name } }
            }
        }
    }

    fun create(host: LiteBrowserApp, isolation: Isolation, space: String): LiteApp {
        val p = preview!!
        val app = LiteApp(host.library.newId(), name.trim().ifEmpty { p.host }, p.url, isolation, space.trim().takeIf { isolation == Isolation.SPACE }, accent = p.accent, createdAt = System.currentTimeMillis())
        p.icon?.let { host.icons.save(app.id, it) }
        host.library.save(app)
        return app
    }
}

@Composable
fun rememberSiteLookup(start: String): SiteLookup {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val keys = LocalFocusManager.current
    return remember { SiteLookup(context, scope, keys, start).also { if (start.isNotBlank()) it.look() } }
}

/** What is known about the connection, in words and with a glyph. */
@Composable
fun ConnectionNote(p: Preview) {
    val (g, words) = when (p.note) {
        Note.SECURE -> Glyphs.Lock to "Encrypted connection to ${p.host}"
        Note.PRIVATE_HTTP -> Glyphs.Warning to "${p.host} isn't encrypted. That's allowed because it's on your own network"
        Note.NEEDS_CERTIFICATE -> Glyphs.Shield to "${p.host} uses its own certificate. You'll check its fingerprint when you first open it"
        Note.UNREACHABLE -> Glyphs.Warning to "${p.host} didn't answer just now. You can still add it"
    }
    Row { Glyph(g, size = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(10.dp)); Text(words, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

/** Opens the file picker and adds what the backup holds. */
@Composable
fun rememberRestore(host: LiteBrowserApp, snack: SnackbarHostState, added: () -> Unit = {}): () -> Unit {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    fun say(t: String) { scope.launch { snack.showSnackbar(t) } }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) scope.launch {
        val r = withContext(Dispatchers.IO) { runCatching {
            val text = context.contentResolver.openInputStream(uri)!!.use { s -> val b = ByteArray(LibraryCodec.MAX_CHARS + 1); var n = 0; while (n < b.size) { val k = s.read(b, n, b.size - n); if (k < 0) break; n += k }; String(b, 0, n) }
            LibraryCodec.import(text, host.library.library.value.apps.map { it.id }.toSet(), host.library::newId)
        } }
        r.onSuccess { host.library.addAll(it); say(if (it.size == 1) "Added 1 app" else "Added ${it.size} apps"); added() }.onFailure { say((it as? ImportError)?.message ?: "Couldn't read that file") }
    } }
    return { load.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
}
