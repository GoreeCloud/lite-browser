package com.goreecloud.litebrowser.data

import android.content.Context
import android.graphics.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.createBitmap
import com.goreecloud.litebrowser.core.LiteApp
import com.goreecloud.litebrowser.core.TileShape
import java.io.File

/** Site artwork, decoded once with a size cap and re-encoded, so untrusted bytes are never kept. */
class IconStore(context: Context) {
    private val dir = File(context.filesDir, "icons").apply { mkdirs() }
    private val cache = android.util.LruCache<String, Bitmap>(80)

    /** Goes up when any artwork changes, so screens showing it redraw. */
    var revision by mutableIntStateOf(0); private set
    /** Told after any artwork changes. */
    var onChange: () -> Unit = {}
    private fun changed() { cache.evictAll(); revision++; onChange() }

    private fun file(id: String) = File(dir, "$id.png")

    fun save(id: String, bitmap: Bitmap) { file(id).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; changed() }
    fun delete(id: String) { file(id).delete(); changed() }

    private fun source(id: String): Bitmap? = file(id).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    /** A full-bleed 108 dp-shaped tile. The launcher or the library applies the mask. */
    fun tile(app: LiteApp): Bitmap = cache[app.id + app.name + app.accent] ?: render(source(app.id), app.name, app.accent).also { cache.put(app.id + app.name + app.accent, it) }

    companion object {
        const val PX = 324
        private const val VISIBLE = PX * 72 / 108

        /** The part a launcher would show: without the bleed, still square. */
        fun crop(tile: Bitmap, px: Int): Bitmap { val inset = tile.width * 18 / 108; return Bitmap.createScaledBitmap(Bitmap.createBitmap(tile, inset, inset, tile.width - 2 * inset, tile.height - 2 * inset), px, px, true) }

        /** The same with rounded corners, for places that don't mask icons themselves. */
        fun face(tile: Bitmap, px: Int = 216): Bitmap = createBitmap(px, px).also { out ->
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(crop(tile, px), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
            Canvas(out).drawRoundRect(0f, 0f, px.toFloat(), px.toFloat(), px * .3f, px * .3f, p)
        }

        fun decode(bytes: ByteArray): Bitmap? {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
            if (o.outWidth !in 8..8192 || o.outHeight !in 8..8192) return null
            o.inJustDecodeBounds = false
            o.inSampleSize = generateSequence(1) { it * 2 }.first { maxOf(o.outWidth, o.outHeight) / it <= 1024 }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        }

        fun render(source: Bitmap?, name: String, accent: Int?): Bitmap {
            val out = createBitmap(PX, PX)
            val c = Canvas(out)
            val color = accent ?: fallback(name)
            if (source == null) {
                c.drawColor(color)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = if (light(color)) 0xFF1C1917.toInt() else Color.WHITE
                    textSize = VISIBLE * .56f; textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                val letter = name.trim().ifEmpty { "?" }.let { it.substring(0, it.offsetByCodePoints(0, 1)) }.uppercase()
                c.drawText(letter, PX / 2f, PX / 2f - (p.ascent() + p.descent()) / 2, p)
                return out
            }
            val box = TileShape.find(source.width, source.height) { x, y -> Color.alpha(source.getPixel(x, y)) }
            val icon = if (box == null) source else Bitmap.createBitmap(source, box.left, box.top, box.width, box.height)
            // A little inside the left edge, clear of its soft outline.
            val edge = icon.getPixel(icon.width / 40, icon.height / 2)
            // Solid artwork fills the mask and its own edge colour continues outward: no white frame.
            c.drawColor(if (box != null) edge else if (accent != null && !light(accent)) 0xFFFFFFFF.toInt() else 0xFFFAFAF9.toInt())
            val side = if (box != null) VISIBLE.toFloat() else VISIBLE * .68f
            val scale = side / maxOf(icon.width, icon.height)
            val w = icon.width * scale; val h = icon.height * scale
            c.drawBitmap(icon, null, RectF((PX - w) / 2, (PX - h) / 2, (PX + w) / 2, (PX + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            return out
        }

        private val fallbacks = intArrayOf(0xFF0F766E.toInt(), 0xFF1D4ED8.toInt(), 0xFFB45309.toInt(), 0xFFBE123C.toInt(), 0xFF4D7C0F.toInt(), 0xFF0369A1.toInt(), 0xFF57534E.toInt())
        private fun fallback(name: String) = fallbacks[Math.floorMod(name.hashCode(), fallbacks.size)]
        fun light(color: Int) = Color.luminance(color) > .45f
    }
}
