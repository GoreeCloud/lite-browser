package com.goreecloud.litebrowser.ui

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.webkit.WebViewCompat
import com.goreecloud.litebrowser.AppsWidget
import com.goreecloud.litebrowser.BuildConfig
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.ShieldWidget
import com.goreecloud.litebrowser.Widgets
import com.goreecloud.litebrowser.core.*
import com.goreecloud.ui.material3.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val REPO = "https://github.com/GoreeCloud/lite-browser"

@Composable
fun SettingsScreen(host: LiteBrowserApp, library: LibraryFile, theme: String, setTheme: (String) -> Unit, snack: SnackbarHostState, showTips: () -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    fun say(t: String) { scope.launch { snack.showSnackbar(t, duration = if (t.length > 60) SnackbarDuration.Long else SnackbarDuration.Short) } }
    fun web(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)) }.onFailure { say("No browser found") } }
    fun widget(kind: Class<*>) { if (!Widgets.ask(context, kind)) say("Your home screen app doesn't add widgets from here. Hold an empty spot on the home screen, choose Widgets, then Lite Browser") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) scope.launch {
        // Certificates and consent stay on this phone, so the file only holds what import would accept.
        val text = LibraryCodec.encode(library.copy(blockedTotal = 0, apps = library.apps.map { it.copy(pins = emptyMap(), camera = Grant.ASK, microphone = Grant.ASK, location = Grant.ASK, lastOpenedAt = 0) }))
        val ok = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) } }.isSuccess }
        say(if (ok) "Backup saved" else "Couldn't save the backup")
    } }
    val restore = rememberRestore(host, snack)
    val engine = remember { WebViewCompat.getCurrentWebViewPackage(context)?.versionName ?: "none" }
    val build = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

    class Entry(val group: String, val words: String, val row: @Composable () -> Unit)
    val all = listOf(
        Entry("Appearance", "theme dark light system") { GoreeExpressiveSegments(listOf(GoreeSegment("system", "Match phone"), GoreeSegment("light", "Light"), GoreeSegment("dark", "Dark")), theme, setTheme, Modifier.fillMaxWidth().padding(vertical = 6.dp)) },
        Entry("Home screen", "widget your apps home screen open") { ActionRow(Glyphs.Library, "Your apps widget", detail = "Opens the sites you pick in one tap") { widget(AppsWidget::class.java) } },
        Entry("Home screen", "widget shield blocked home screen") { ActionRow(Glyphs.Shield, "Shield widget", detail = "What was blocked, and who may use what") { widget(ShieldWidget::class.java) } },
        Entry("Backup", "save backup export file") { ActionRow(Glyphs.Share, "Save a backup", detail = "Your apps and their settings. Not your sign-ins") { save.launch("lite-browser-backup.json") } },
        Entry("Backup", "restore backup import file") { ActionRow(Glyphs.Reload, "Restore a backup", detail = "Adds to what's here. You'll be asked again before any app uses your camera, microphone or location", onClick = restore) },
        Entry("Privacy", "screenshots screen recording sharing recent apps passwords block allow") {
            GoreeScreenshotSettings(host.screenshots, Modifier.padding(vertical = 6.dp), hasSecretScreens = true, text = GoreeScreenshotText(
                detail = "Choose how screenshots, screen recording and screen sharing work here and in your apps. An app you hide in its own settings stays hidden.",
                secretsHeading = "Sign-in windows")) },
        Entry("Help", "help guide troubleshooting faq questions") { ActionRow(Glyphs.Library, "Help and troubleshooting") { web("$REPO/blob/main/docs/HELP.md") } },
        Entry("Help", "setup guide welcome first start again") { ActionRow(Glyphs.Home, "See the setup guide again", detail = "Your apps and settings stay as they are") { host.guide.at("") } },
        Entry("Help", "tips hints learn again") { ActionRow(Glyphs.Edit, "Show the tips again", detail = if (library.apps.isEmpty()) "They start when you have an app" else "Three short tips at the real buttons", onClick = showTips) },
        Entry("Help", "report bug problem issue") { ActionRow(Glyphs.Warning, "Report a problem", detail = "Opens GitHub with your versions filled in. Your apps are never included") {
            web("$REPO/issues/new".toUri().buildUpon().appendQueryParameter("title", "Problem: ").appendQueryParameter("body", "What happened:\n\nWhat I expected:\n\n---\nLite Browser $build ${BuildConfig.REVISION}\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nWebView $engine").build().toString()) } },
        Entry("Help", "request feature idea feedback") { ActionRow(Glyphs.Add, "Suggest a feature") { web("$REPO/issues/new".toUri().buildUpon().appendQueryParameter("title", "Idea: ").build().toString()) } },
        Entry("About", "changes changelog release notes known issues") { ActionRow(Glyphs.Edit, "What's new and known issues") { web("$REPO/blob/main/CHANGELOG.md") } },
        Entry("About", "source code github repository") { ActionRow(Glyphs.Outside, "Source code") { web(REPO) } },
        Entry("About", "goreecloud github organization") { ActionRow(Glyphs.Outside, "GoreeCloud on GitHub") { web("https://github.com/GoreeCloud") } },
        Entry("About", "licence license gpl acknowledgments open source") { ActionRow(Glyphs.Check, "License and acknowledgments", detail = "GPL-3.0-or-later. Free, with no ads and nothing to unlock") { web("$REPO/blob/main/NOTICE.md") } },
        Entry("About", "version build channel revision date") { Column(Modifier.padding(vertical = 10.dp)) { Text("Lite Browser $build"); Text("${BuildConfig.CHANNEL} · ${BuildConfig.REVISION} · ${BuildConfig.REVISION_DATE}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("Every site, its own app.", Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) } },
    )
    val q = query.trim()
    val shown = all.filter { q.isEmpty() || it.words.contains(q, true) || it.group.contains(q, true) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = TabEnd)) {
        ScreenTitle("Settings")
        Column(Modifier.padding(horizontal = 20.dp)) {
            FilterField(query, { query = it }, "Search settings")
            host.library.recoveredFrom?.let { Text("Your library couldn't be read, so Lite Browser started fresh. The old file is kept on this phone as ${it.name}. Please report this.", Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.error) }
            if (shown.isEmpty()) Text("No setting matches “$q”.", Modifier.padding(vertical = 24.dp))
            shown.groupBy { it.group }.forEach { (g, rows) -> GroupTitle(g); rows.forEach { it.row() } }
        }
    }
}
