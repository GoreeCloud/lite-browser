package com.goreecloud.litebrowser

import android.app.Application
import com.goreecloud.litebrowser.data.IconStore
import com.goreecloud.litebrowser.data.LibraryStore
import com.goreecloud.litebrowser.core.Blocklist

class LiteBrowserApp : Application() {
    val library by lazy { LibraryStore(this) }
    val icons by lazy { IconStore(this) }
    val blocklist by lazy { assets.open("trackers.txt").bufferedReader().useLines(Blocklist::parse) }
}
