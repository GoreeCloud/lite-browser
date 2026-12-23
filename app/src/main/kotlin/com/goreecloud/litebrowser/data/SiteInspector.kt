package com.goreecloud.litebrowser.data

import android.content.Context
import android.graphics.Bitmap
import com.goreecloud.litebrowser.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.SSLException

data class Preview(val url: String, val host: String, val name: String, val accent: Int?, val icon: Bitmap?, val note: Note)
enum class Note { SECURE, PRIVATE_HTTP, NEEDS_CERTIFICATE, UNREACHABLE }

/** Reads a site's name, colour and icon. No cookies, no scripts, small limits. */
object SiteInspector {
    private class Page(val url: String, val body: ByteArray, val type: String)

    suspend fun inspect(context: Context, address: AddressResult.Ok): Preview = withContext(Dispatchers.IO) {
        try { read(context, address.url) } catch (e: SSLException) {
            if (address.schemeGuessed && Address.isPrivateHost(address.host)) runCatching { read(context, address.url.replaceFirst("https:", "http:")) }.getOrNull()?.let { return@withContext it }
            bare(address, Note.NEEDS_CERTIFICATE)
        } catch (e: IOException) {
            if (address.schemeGuessed && Address.isPrivateHost(address.host)) runCatching { read(context, address.url.replaceFirst("https:", "http:")) }.getOrNull()?.let { return@withContext it }
            bare(address, Note.UNREACHABLE)
        }
    }

    private fun bare(a: AddressResult.Ok, note: Note) = Preview(a.url, a.host, a.host.removePrefix("www."), null, null, note)

    private suspend fun read(context: Context, url: String): Preview {
        val page = get(url, 768_000)
        val html = if (page.type.contains("html")) page.body.toString(Charsets.UTF_8) else ""
        val head = SiteReader.fromHtml(html, page.url)
        val manifest = head.manifestUrl?.let { m -> runCatching { SiteReader.fromManifest(get(m, 256_000).body.toString(Charsets.UTF_8), m, page.url) }.getOrNull() }
        val facts = SiteReader.merge(head, manifest)
        val fallback = IconRef(Address.originOf(page.url) + "/favicon.ico", 32)
        val icon = (SiteReader.rank(facts.icons).take(4) + fallback).firstNotNullOfOrNull { ref -> runCatching { get(ref.url, 2_000_000).body }.getOrNull()?.let { if (SvgIcons.isSvg(it)) SvgIcons.render(context, it) else IconStore.decode(it) } }
        val host = Address.hostOf(page.url)!!
        return Preview(CleanLinks.clean(facts.startUrl ?: page.url), host, facts.name ?: host.removePrefix("www."), facts.accent, icon,
            if (Address.isHttp(page.url)) Note.PRIVATE_HTTP else Note.SECURE)
    }

    private fun get(start: String, limit: Int): Page {
        var url = start
        repeat(6) {
            val host = Address.hostOf(url) ?: throw IOException("Unusable address")
            if (Address.isHttp(url) && !Address.isPrivateHost(host)) url = url.replaceFirst("http:", "https:")
            // A public site can't use the inspector to look around the home network.
            if (Address.isPrivateHost(host) && !Address.isPrivateHost(Address.hostOf(start)!!)) throw IOException("Refused")
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.instanceFollowRedirects = false; c.connectTimeout = 7000; c.readTimeout = 7000; c.useCaches = false
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36")
                c.setRequestProperty("Accept", "text/html,application/manifest+json,image/*,*/*;q=0.5")
                val code = c.responseCode
                if (code in 300..399) { url = SiteReader.resolve(url, c.getHeaderField("Location") ?: throw IOException("Bad redirect")) ?: throw IOException("Bad redirect"); return@repeat }
                // A 401 or 403 still proves the server is there; it just won't describe itself before sign-in.
                val stream = if (code < 400) c.inputStream else c.errorStream ?: "".byteInputStream()
                if (code >= 400 && url != start) throw IOException("HTTP $code")
                return Page(url, stream.use { it.readNBytesCompat(limit) }, c.contentType.orEmpty())
            } finally { c.disconnect() }
        }
        throw IOException("Too many redirects")
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(16_384)
        while (out.size() < limit) { val n = read(buf, 0, minOf(buf.size, limit - out.size())); if (n < 0) break; out.write(buf, 0, n) }
        return out.toByteArray()
    }
}
