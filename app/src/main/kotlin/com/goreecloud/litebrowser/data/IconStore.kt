package com.goreecloud.litebrowser.data

import android.content.Context
import android.graphics.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.createBitmap
import com.goreecloud.litebrowser.core.LiteApp
import java.io.File

/** Site artwork, decoded once with a size cap and re-encoded, so untrusted bytes are never kept. */
class IconStore(context: Context) {
    private val dir = File(context.filesDir, "icons").apply { mkdirs() }
    private val cache = android.util.LruCache<String, Bitmap>(80)

    /** Goes up when any artwork changes, so screens showing it redraw. */
    var revision by mutableIntStateOf(0); private set
    private fun changed() { cache.evictAll(); revision++ }

    private fun file(id: String) = File(dir, "$id.png")

    fun save(id: String, bitmap: Bitmap) { file(id).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; changed() }
    fun delete(id: String) { file(id).delete(); changed() }

    private fun source(id: String): Bitmap? = file(id).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    /** A full-bleed 108 dp-shaped tile. The launcher or the library applies the mask. */
    fun tile(app: LiteApp): Bitmap = cache[app.id + app.name + app.accent] ?: render(source(app.id), app.name, app.accent).also { cache.put(app.id + app.name + app.accent, it) }

    companion object {
        const val PX = 324
        private const val VISIBLE = PX * 72 / 108

        fun decode(bytes: ByteArray): Bitmap? {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
            if (o.outWidth !in 8..8192 || o.outHeight !in 8..8192) return null
            o.inJustDecodeBounds = false
            o.inSampleSize = generateSequence(1) { it * 2 }.first { maxOf(o.outWidth, o.outHeight) / it <= 1024 }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        }

        /** Drops an empty margin, so a tile drawn a little inside its canvas still counts as a full tile. */
        private fun trim(b: Bitmap): Bitmap {
            val row = IntArray(b.width)
            var left = b.width; var right = -1; var top = -1; var bottom = -1
            for (y in 0 until b.height) {
                b.getPixels(row, 0, b.width, 0, y, b.width, 1)
                val first = row.indexOfFirst { Color.alpha(it) > 127 }
                if (first < 0) continue
                left = minOf(left, first); right = maxOf(right, row.indexOfLast { Color.alpha(it) > 127 })
                if (top < 0) top = y
                bottom = y
            }
            val w = right - left + 1; val h = bottom - top + 1
            return if (right < 0 || w < 8 || h < 8 || (w == b.width && h == b.height)) b else Bitmap.createBitmap(b, left, top, w, h)
        }

        fun render(source: Bitmap?, name: String, accent: Int?): Bitmap {
            val icon = source?.let(::trim)
            val out = createBitmap(PX, PX)
            val c = Canvas(out)
            val color = accent ?: fallback(name)
            if (icon == null) {
                c.drawColor(color)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = if (light(color)) 0xFF1C1917.toInt() else Color.WHITE
                    textSize = VISIBLE * .56f; textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                val letter = name.trim().ifEmpty { "?" }.let { it.substring(0, it.offsetByCodePoints(0, 1)) }.uppercase()
                c.drawText(letter, PX / 2f, PX / 2f - (p.ascent() + p.descent()) / 2, p)
                return out
            }
            // Sampled a third of the way along each side: true for squares and rounded squares, false for circles and loose shapes.
            val edge = listOf(.33f, .67f).flatMap { t -> listOf(t to .03f, t to .97f, .03f to t, .97f to t) }.map { (x, y) -> icon.getPixel((x * (icon.width - 1)).toInt(), (y * (icon.height - 1)).toInt()) }
            val solid = edge.all { Color.alpha(it) > 250 }
            // Solid artwork fills the mask and its own edge colour continues outward: no white frame.
            c.drawColor(if (solid) edge[0] else if (accent != null && !light(accent)) 0xFFFFFFFF.toInt() else 0xFFFAFAF9.toInt())
            val box = if (solid) VISIBLE.toFloat() else VISIBLE * .68f
            val scale = box / maxOf(icon.width, icon.height)
            val w = icon.width * scale; val h = icon.height * scale
            c.drawBitmap(icon, null, RectF((PX - w) / 2, (PX - h) / 2, (PX + w) / 2, (PX + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            return out
        }

        private val fallbacks = intArrayOf(0xFF0F766E.toInt(), 0xFF1D4ED8.toInt(), 0xFFB45309.toInt(), 0xFFBE123C.toInt(), 0xFF4D7C0F.toInt(), 0xFF0369A1.toInt(), 0xFF57534E.toInt())
        private fun fallback(name: String) = fallbacks[Math.floorMod(name.hashCode(), fallbacks.size)]
        fun light(color: Int) = Color.luminance(color) > .45f
    }
}
