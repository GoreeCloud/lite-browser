package com.goreecloud.litebrowser.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONTokener
import kotlin.coroutines.resume

/**
 * Turns a site's SVG logo into a bitmap with the engine we already have, so there is no extra SVG library to trust.
 * The logo is loaded as an image: the engine then runs no scripts in it and fetches nothing it points to.
 */
object SvgIcons {
    private const val SIDE = 512
    private const val MAX_BYTES = 512_000

    fun isSvg(bytes: ByteArray) = String(bytes, 0, minOf(bytes.size, 4096), Charsets.UTF_8).contains("<svg", ignoreCase = true)

    @SuppressLint("SetJavaScriptEnabled") // Runs only the short script below, on a page with no network.
    suspend fun render(context: Context, svg: ByteArray): Bitmap? = withContext(Dispatchers.Main) {
        if (svg.size > MAX_BYTES) return@withContext null
        val view = WebView(context)
        try {
            view.settings.run { javaScriptEnabled = true; blockNetworkLoads = true; allowFileAccess = false; allowContentAccess = false }
            view.webViewClient = object : WebViewClient() { override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail) = true }
            view.loadDataWithBaseURL(null, page(Base64.encodeToString(svg, Base64.NO_WRAP)), "text/html", "utf-8", null)
            val out = withTimeoutOrNull(6000) {
                var r = ""
                while (r.isEmpty()) { delay(60); r = suspendCancellableCoroutine { c -> view.evaluateJavascript("window.out||''") { if (c.isActive) c.resume(text(it)) } } }
                r
            }
            out?.takeIf { it.startsWith(PNG) }?.let { IconStore.decode(Base64.decode(it.removePrefix(PNG), Base64.DEFAULT)) }
        } finally { view.destroy() }
    }

    private const val PNG = "data:image/png;base64,"
    private fun text(json: String?) = runCatching { JSONTokener(json.orEmpty()).nextValue() as? String }.getOrNull().orEmpty()

    private fun page(data: String) = """<!doctype html><meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src data:; script-src 'unsafe-inline'"><script>
        var i = new Image();
        i.onload = function () { try {
            var w = i.naturalWidth || $SIDE, h = i.naturalHeight || $SIDE, s = $SIDE / Math.max(w, h), c = document.createElement('canvas');
            c.width = c.height = $SIDE; c.getContext('2d').drawImage(i, ($SIDE - w * s) / 2, ($SIDE - h * s) / 2, w * s, h * s); window.out = c.toDataURL('image/png');
        } catch (e) { window.out = 'failed' } };
        i.onerror = function () { window.out = 'failed' };
        i.src = 'data:image/svg+xml;base64,$data';</script>"""
}
