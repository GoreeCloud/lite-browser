package com.goreecloud.litebrowser.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect

/** Where someone is in the setup guide and the tips. Kept on this phone only. */
class Guide(context: Context, hasApps: Boolean) {
    private val prefs = context.getSharedPreferences("guide", Context.MODE_PRIVATE)

    init {
        // Someone who already has apps isn't new. Both stay available in Settings.
        if (!prefs.contains(SETUP)) prefs.edit().putString(SETUP, if (hasApps) DONE else "").putInt(TIP, if (hasApps) OVER else 1).apply()
    }

    /** Empty at the welcome page, then "site|address" or "ready|id", so an interrupted setup goes on where it was. */
    var setup by mutableStateOf(prefs.getString(SETUP, "")!!); private set
    val settingUp get() = setup != DONE
    fun at(step: String) { setup = step; prefs.edit().putString(SETUP, step).apply() }

    /** The tip that comes next, from 1. They come in order, each at its own real control. */
    var tip by mutableIntStateOf(prefs.getInt(TIP, OVER)); private set
    private fun tipAt(n: Int) { tip = n; prefs.edit().putInt(TIP, n).apply() }
    /** Pressed Next, or simply did what the tip says. */
    fun did(n: Int) { if (tip == n) tipAt(n + 1) }
    fun endTips() = tipAt(OVER)
    fun restartTips() = tipAt(1)

    /** Where each tip's control is on screen right now. */
    val spots = mutableStateMapOf<Int, Rect>()

    companion object { const val DONE = "done"; const val TIPS = 3; private const val OVER = TIPS + 1; private const val SETUP = "setup"; private const val TIP = "tip" }
}
