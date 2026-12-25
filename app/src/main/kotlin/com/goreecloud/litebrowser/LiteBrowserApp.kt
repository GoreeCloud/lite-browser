package com.goreecloud.litebrowser

import android.app.Application
import com.goreecloud.litebrowser.data.IconStore
import com.goreecloud.litebrowser.data.LibraryStore
import com.goreecloud.litebrowser.core.Blocklist
import com.goreecloud.ui.material3.GoreeScreenshots

class LiteBrowserApp : Application() {
    lateinit var screenshots: GoreeScreenshots; private set
    val library by lazy { LibraryStore(this) }
    val icons by lazy { IconStore(this) }
    val blocklist by lazy { assets.open("trackers.txt").bufferedReader().useLines(Blocklist::parse) }

    override fun onCreate() {
        super.onCreate()
        // Screenshots were allowed before this setting existed, so nobody's choice changes.
        screenshots = GoreeScreenshots.install(this, startsBlocked = false)
    }
}
