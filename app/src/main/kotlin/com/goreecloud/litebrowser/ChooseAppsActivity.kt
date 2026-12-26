package com.goreecloud.litebrowser

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.goreecloud.litebrowser.core.Isolation
import com.goreecloud.litebrowser.ui.*
import com.goreecloud.ui.material3.*

/** Picks the apps for one Your apps widget. Nothing is on the home screen until it is picked here. */
class ChooseAppsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_CANCELED, result)
        if (!Widgets.mine(this, id)) { finish(); return }
        enableEdgeToEdge()
        val host = application as LiteBrowserApp
        setContent {
            val dark = when (host.library.theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            LaunchedEffect(dark) { matchSystemBars(dark) }
            GoreeCloudExpressiveTheme(customAccent = Color(0xFFC2410C), darkTheme = dark, reduceMotion = !android.animation.ValueAnimator.areAnimatorsEnabled()) {
                val library by host.library.library.collectAsState()
                var picked by remember { mutableStateOf(Widgets.picked(this, id).filter { p -> library.apps.any { it.id == p } }) }
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                    Column(Modifier.fillMaxSize().background(GoreeCloudTheme.colors.canvas).clearOfEdges()) {
                        ScreenTitle("Choose apps", ::finish)
                        Text(if (library.apps.isEmpty()) "Your library is empty. Add a site first, then choose it here." else "They appear on your home screen in the order you pick them. Anyone who sees your phone can see their names.", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 12.dp)) {
                            items(library.apps.sortedBy { it.name.lowercase() }, key = { it.id }) { app ->
                                val place = picked.indexOf(app.id)
                                Row(Modifier.fillMaxWidth().toggleable(place >= 0, role = Role.Checkbox) { picked = if (it) picked + app.id else picked - app.id }.padding(horizontal = 20.dp, vertical = 8.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AppIcon(host, app, 44.dp); Spacer(Modifier.width(16.dp))
                                    Column(Modifier.weight(1f)) { Text(app.name, style = MaterialTheme.typography.bodyLarge)
                                        val note = if (app.lock) "Asks for your screen lock when you open it" else if (app.isolation == Isolation.BURNER) "Burner" else null
                                        note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                                    if (place >= 0) Text("${place + 1}", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Checkbox(place >= 0, null)
                                }
                            }
                        }
                        Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp).navigationBarsPadding()) {
                            if (library.apps.isEmpty()) GoreeExpressiveButton("Open Lite Browser", { startActivity(Intent(this@ChooseAppsActivity, MainActivity::class.java)); finish() }, Modifier.fillMaxWidth())
                            else GoreeExpressiveButton("Save", { Widgets.pick(this@ChooseAppsActivity, id, picked); setResult(RESULT_OK, result); finish() }, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}
