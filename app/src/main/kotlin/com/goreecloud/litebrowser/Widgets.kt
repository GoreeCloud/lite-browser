package com.goreecloud.litebrowser

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.net.toUri
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.data.IconStore
import com.goreecloud.litebrowser.data.Shortcuts

/** Opens picked sites in one tap. */
class AppsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = ids.forEach { Widgets.apps(context, manager, it) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = Widgets.apps(context, manager, id)
    override fun onDeleted(context: Context, ids: IntArray) = ids.forEach { Widgets.forget(context, it) }
}

/** What was blocked, and who may use what. */
class ShieldWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = ids.forEach { Widgets.shield(context, manager, it) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = Widgets.shield(context, manager, id)
}

object Widgets {
    private fun ids(context: Context, kind: Class<*>) = AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, kind)) ?: IntArray(0)

    /** Draws every placed widget again. Cheap when there are none. */
    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        ids(context, AppsWidget::class.java).forEach { apps(context, manager, it) }
        ids(context, ShieldWidget::class.java).forEach { shield(context, manager, it) }
    }

    private fun picks(context: Context) = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    fun picked(context: Context, id: Int): List<String> = picks(context).getString("$id", "")!!.split(' ').filter { it.isNotEmpty() }
    fun pick(context: Context, id: Int, apps: List<String>) { picks(context).edit().putString("$id", apps.joinToString(" ")).apply(); apps(context, AppWidgetManager.getInstance(context), id) }
    fun forget(context: Context, id: Int) = picks(context).edit().remove("$id").apply()
    /** True only for a Your apps widget of ours, so nobody can pass in a made-up number. */
    fun mine(context: Context, id: Int) = id in ids(context, AppsWidget::class.java)

    private const val FIXED = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    private fun open(context: Context, app: LiteApp) = PendingIntent.getActivity(context, 0, Shortcuts.intent(context, app.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), FIXED)
    private fun choose(context: Context, id: Int) = PendingIntent.getActivity(context, id, Intent(context, ChooseAppsActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).setData("widget://$id".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK), FIXED)
    private fun shieldPage(context: Context) = PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java).putExtra(MainActivity.TAB, "shield").setData("litebrowser://shield".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), FIXED)

    /** One picture for each size the home screen uses, so it can switch without asking. */
    private fun sized(manager: AppWidgetManager, id: Int, build: (Int, Int) -> RemoteViews): RemoteViews {
        val o = manager.getAppWidgetOptions(id)
        if (Build.VERSION.SDK_INT >= 31) {
            @Suppress("DEPRECATION") val real = o.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().take(8)
            return RemoteViews(real.ifEmpty { listOf(SizeF(140f, 140f), SizeF(250f, 60f), SizeF(250f, 140f)) }.associateWith { build(it.width.toInt(), it.height.toInt()) })
        }
        fun n(key: String, fallback: Int) = o.getInt(key).takeIf { it > 0 } ?: fallback
        return RemoteViews(build(n(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 250), n(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)), build(n(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250), n(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 140)))
    }

    fun apps(context: Context, manager: AppWidgetManager, id: Int) {
        val host = context.applicationContext as LiteBrowserApp; val pkg = context.packageName
        val shown = WidgetWords.shown(picked(context, id), host.library.library.value.apps)
        val faces = HashMap<String, Bitmap>()
        manager.updateAppWidget(id, sized(manager, id) { w, h ->
            val shape = AppsShape.of(w, h); val v = RemoteViews(pkg, if (shape.title) R.layout.widget_apps else R.layout.widget_apps_slim)
            v.removeAllViews(R.id.w_rows)
            if (shown.isEmpty()) {
                v.addView(R.id.w_rows, RemoteViews(pkg, if (!shape.title) R.layout.widget_empty_slim else if (shape.labels) R.layout.widget_empty else R.layout.widget_empty_small).apply { setOnClickPendingIntent(R.id.w_choose, choose(context, id)) })
                v.setOnClickPendingIntent(R.id.w_root, choose(context, id))
            } else shown.take(shape.places).chunked(shape.columns).let { rows -> rows.forEach { row ->
                val line = RemoteViews(pkg, R.layout.widget_row); line.removeAllViews(R.id.w_row)
                row.forEach { app -> line.addView(R.id.w_row, RemoteViews(pkg, if (shape.labels) R.layout.widget_app else R.layout.widget_app_plain).apply {
                    setImageViewBitmap(R.id.w_icon, faces.getOrPut(app.id) { IconStore.face(host.icons.tile(app), 144) })
                    val badge = when { app.lock -> R.drawable.w_badge_lock; app.isolation == Isolation.BURNER -> R.drawable.w_badge_flame; else -> 0 }
                    setViewVisibility(R.id.w_badge, if (badge == 0) View.GONE else View.VISIBLE); if (badge != 0) setImageViewResource(R.id.w_badge, badge)
                    if (shape.labels) setTextViewText(R.id.w_name, app.name)
                    setContentDescription(R.id.w_app, "Open ${app.name}" + if (app.lock) ", locked" else "")
                    setOnClickPendingIntent(R.id.w_app, open(context, app))
                }) }
                // Keeps a short last row in line with the one above.
                if (rows.size > 1) repeat(shape.columns - row.size) { line.addView(R.id.w_row, RemoteViews(pkg, R.layout.widget_gap)) }
                v.addView(R.id.w_rows, line)
            } }
            v
        })
    }

    fun shield(context: Context, manager: AppWidgetManager, id: Int) {
        val library = (context.applicationContext as LiteBrowserApp).library.library.value
        val count = "%,d".format(library.blockedTotal); val words = WidgetWords.blocked(library.blockedTotal); val access = WidgetWords.access(library.apps)
        manager.updateAppWidget(id, sized(manager, id) { w, h ->
            val wide = w >= 230; val tall = h >= 120
            RemoteViews(context.packageName, if (!tall) R.layout.widget_shield_slim else if (wide) R.layout.widget_shield_wide else R.layout.widget_shield_small).apply {
                setTextViewText(R.id.w_count, count); setTextViewText(R.id.w_words, words)
                if (tall && wide) setTextViewText(R.id.w_access, access)
                setContentDescription(R.id.w_root, "Lite Browser. ${if (library.blockedTotal == 0L) words else "$count $words"}. $access"); setOnClickPendingIntent(R.id.w_root, shieldPage(context))
            }
        })
    }

    /** False when the home screen app doesn't take widgets this way. */
    fun ask(context: Context, kind: Class<*>): Boolean { val m = AppWidgetManager.getInstance(context) ?: return false; return m.isRequestPinAppWidgetSupported && m.requestPinAppWidget(ComponentName(context, kind), null, null) }
}
