package com.goreecloud.litebrowser

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import com.goreecloud.litebrowser.runtime.Profiles
import com.goreecloud.litebrowser.ui.Root
import com.goreecloud.ui.material3.GoreeCloudExpressiveTheme

class MainActivity : ComponentActivity() {
    private val host get() = application as LiteBrowserApp
    /** What another screen or app asked for. Consumed once by the UI. */
    var request by mutableStateOf<Pair<String, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        if (savedInstanceState == null) read(intent)
        // After the first frame: starting the engine must not slow the library down.
        window.decorView.postDelayed({ Profiles.sweep(host.library.library.value.apps.map { it.id }.toSet()) }, 1500)
        setContent {
            var theme by remember { mutableStateOf(host.library.theme) }
            val dark = when (theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            LaunchedEffect(dark) { WindowCompat.getInsetsController(window, window.decorView).run { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark } }
            GoreeCloudExpressiveTheme(customAccent = Color(0xFFC2410C), darkTheme = dark, reduceMotion = !android.animation.ValueAnimator.areAnimatorsEnabled()) {
                Root(host, this, theme) { theme = it; host.library.theme = it }
            }
        }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); read(intent) }
    private fun read(i: Intent) {
        i.getStringExtra(EDIT)?.let { if (host.library.find(it) != null) request = EDIT to it }
        if (i.action == Intent.ACTION_SEND) i.getStringExtra(Intent.EXTRA_TEXT)?.take(4096)?.let { t -> request = ADD to (Regex("https?://\\S+").find(t)?.value ?: t.trim()) }
    }
    companion object { const val EDIT = "edit"; const val ADD = "add" }
}
