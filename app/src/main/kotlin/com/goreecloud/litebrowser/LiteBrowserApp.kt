package com.goreecloud.litebrowser

import android.app.Application
import com.goreecloud.litebrowser.core.Blocklist
import com.goreecloud.litebrowser.core.LibraryFile
import com.goreecloud.litebrowser.data.Guide
import com.goreecloud.litebrowser.data.IconStore
import com.goreecloud.litebrowser.data.LibraryStore
import com.goreecloud.ui.material3.GoreeScreenshots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class LiteBrowserApp : Application() {
    lateinit var screenshots: GoreeScreenshots; private set
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val library by lazy { LibraryStore(this).also { store ->
        // Widgets only need to know when something they show has changed.
        background.launch { store.library.distinctUntilChangedBy(::onWidgets).drop(1).collect { Widgets.refresh(this@LiteBrowserApp) } }
    } }
    val icons by lazy { IconStore(this).also { it.onChange = { background.launch { Widgets.refresh(this@LiteBrowserApp) } } } }
    val guide by lazy { Guide(this, library.library.value.apps.isNotEmpty()) }
    val blocklist by lazy { assets.open("trackers.txt").bufferedReader().useLines(Blocklist::parse) }

    override fun onCreate() {
        super.onCreate()
        // Screenshots were allowed before this setting existed, so nobody's choice changes.
        screenshots = GoreeScreenshots.install(this, startsBlocked = false)
    }

    private fun onWidgets(f: LibraryFile) = f.blockedTotal to f.apps.map { it.copy(lastOpenedAt = 0) }
}
