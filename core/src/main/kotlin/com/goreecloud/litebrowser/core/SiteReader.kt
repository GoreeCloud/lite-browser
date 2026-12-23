package com.goreecloud.litebrowser.core

import kotlinx.serialization.json.*
import java.net.URI

/** [vector] artwork is sharp at any size, so it counts as launcher sized. */
data class IconRef(val url: String, val size: Int, val maskable: Boolean = false, val vector: Boolean = false)

data class SiteFacts(
    val name: String?,
    val startUrl: String?,
    val accent: Int?,
    val icons: List<IconRef>,
    val manifestUrl: String? = null,
)

/** Reads only what a page says about itself. No scripts run. Input is untrusted and bounded by the caller. */
object SiteReader {
    private const val VECTOR = 512
    private val tag = Regex("<(link|meta)\\b([^>]{0,2000})>", RegexOption.IGNORE_CASE)
    private val attr = Regex("([a-zA-Z:-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+))")
    private val title = Regex("<title[^>]{0,200}>([^<]{1,300})</title>", RegexOption.IGNORE_CASE)
    private val hex = Regex("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")

    fun fromHtml(html: String, pageUrl: String): SiteFacts {
        var appName: String? = null; var siteName: String? = null; var accent: Int? = null; var manifest: String? = null
        val icons = mutableListOf<IconRef>()
        for (m in tag.findAll(html)) {
            val a = attr.findAll(m.groupValues[2]).associate { g ->
                g.groupValues[1].lowercase() to unescape(g.groupValues[2] + g.groupValues[3] + g.groupValues[4])
            }
            if (m.groupValues[1].equals("meta", true)) {
                val content = a["content"] ?: continue
                when ((a["name"] ?: a["property"])?.lowercase()) {
                    "application-name", "apple-mobile-web-app-title" -> appName = appName ?: content
                    "og:site_name" -> siteName = siteName ?: content
                    "theme-color" -> accent = accent ?: color(content)
                }
            } else {
                val href = a["href"]?.let { resolve(pageUrl, it) } ?: continue
                val rel = a["rel"].orEmpty().lowercase().split(' ')
                when {
                    "manifest" in rel -> manifest = manifest ?: href
                    "apple-touch-icon" in rel || "apple-touch-icon-precomposed" in rel -> icons += IconRef(href, size(a["sizes"]) ?: 180)
                    "icon" in rel -> icons += if (isSvg(href, a["type"])) IconRef(href, VECTOR, vector = true) else IconRef(href, size(a["sizes"]) ?: 32)
                }
            }
        }
        val name = appName ?: siteName ?: title.find(html)?.groupValues?.get(1)?.let(::unescape)
        return SiteFacts(tidy(name), null, accent, icons, manifest)
    }

    fun fromManifest(text: String, manifestUrl: String, pageUrl: String): SiteFacts? {
        val root = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return null
        fun str(key: String, from: JsonObject = root) = (from[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
        // The spec requires start_url to share the page's origin. Enforced, or a manifest could redirect the app.
        val start = str("start_url")?.let { resolve(manifestUrl, it) }?.takeIf { Address.originOf(it) == Address.originOf(pageUrl) }
        val icons = (root["icons"] as? JsonArray).orEmpty().take(40).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val url = str("src", o)?.let { resolve(manifestUrl, it) } ?: return@mapNotNull null
            val purpose = str("purpose", o).orEmpty().lowercase()
            val svg = isSvg(url, str("type", o))
            if (purpose == "monochrome") null
            else IconRef(url, if (svg) VECTOR else size(str("sizes", o)) ?: 48, "maskable" in purpose, svg)
        }
        return SiteFacts(tidy(str("short_name") ?: str("name")), start, color(str("theme_color")), icons, manifestUrl)
    }

    fun merge(html: SiteFacts, manifest: SiteFacts?): SiteFacts = if (manifest == null) html else SiteFacts(
        manifest.name ?: html.name, manifest.startUrl, manifest.accent ?: html.accent, manifest.icons + html.icons, html.manifestUrl)

    /** Prefer artwork that is sharp at launcher size without downloading a poster. */
    fun rank(icons: List<IconRef>): List<IconRef> = icons.distinctBy { it.url }
        .sortedWith(compareByDescending<IconRef> { it.size in 144..512 }.thenByDescending { it.maskable }.thenBy { it.vector }.thenByDescending { minOf(it.size, 512) })

    fun resolve(base: String, ref: String): String? = runCatching { URI(base).resolve(ref.trim()).toString() }.getOrNull()
        ?.takeIf { Address.hostOf(it) != null }

    fun color(text: String?): Int? {
        val h = hex.find(text?.trim().orEmpty())?.groupValues?.get(1) ?: return null
        val full = if (h.length == 3) h.map { "$it$it" }.joinToString("") else h
        return (0xFF000000 or full.toLong(16)).toInt()
    }

    private fun size(text: String?) = text?.lowercase()?.split(' ')?.mapNotNull { it.substringBefore('x').toIntOrNull() }?.maxOrNull()?.takeIf { it in 1..4096 }
    private fun isSvg(url: String, type: String?) = type?.contains("svg", true) == true || url.substringBefore('?').endsWith(".svg", true)
    private fun tidy(s: String?) = s?.replace(Regex("[\\p{Cntrl}\\p{Cf}\\s]+"), " ")?.trim()?.take(60)?.ifEmpty { null }
    private fun unescape(s: String) = s.replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
}
