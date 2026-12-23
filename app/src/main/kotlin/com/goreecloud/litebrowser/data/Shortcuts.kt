package com.goreecloud.litebrowser.data

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import androidx.core.net.toUri
import com.goreecloud.litebrowser.core.LiteApp
import com.goreecloud.litebrowser.runtime.RuntimeActivity

object Shortcuts {
    fun intent(context: Context, id: String) = Intent(Intent.ACTION_VIEW, "liteapp://$id".toUri(), context, RuntimeActivity::class.java)

    private fun info(context: Context, app: LiteApp, icons: IconStore) = ShortcutInfo.Builder(context, app.id)
        .setShortLabel(app.name).setIcon(Icon.createWithAdaptiveBitmap(icons.tile(app))).setIntent(intent(context, app.id)).build()

    fun canPin(context: Context) = context.getSystemService(ShortcutManager::class.java).isRequestPinShortcutSupported
    fun pin(context: Context, app: LiteApp, icons: IconStore) = context.getSystemService(ShortcutManager::class.java).requestPinShortcut(info(context, app, icons), null)

    fun refresh(context: Context, app: LiteApp, icons: IconStore) {
        val m = context.getSystemService(ShortcutManager::class.java)
        if (m.pinnedShortcuts.any { it.id == app.id }) m.updateShortcuts(listOf(info(context, app, icons)))
    }
    fun retire(context: Context, id: String) = context.getSystemService(ShortcutManager::class.java).disableShortcuts(listOf(id), "This lite app was removed")
}
