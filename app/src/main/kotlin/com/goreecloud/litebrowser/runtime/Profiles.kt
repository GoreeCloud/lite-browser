package com.goreecloud.litebrowser.runtime

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.goreecloud.litebrowser.core.ProfileNames
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.coroutines.resume

data class ProofLine(val label: String, val passed: Boolean)

/** Every place that touches engine sessions. Callers check [supported]; the runtime refuses to open without it. */
@SuppressLint("RequiresFeature")
object Profiles {
    val supported get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    fun cookies(name: String?): CookieManager = if (name == null) CookieManager.getInstance() else ProfileStore.getInstance().getOrCreateProfile(name).cookieManager
    private fun storage(name: String?): WebStorage = if (name == null) WebStorage.getInstance() else ProfileStore.getInstance().getOrCreateProfile(name).webStorage

    /** Signs out and empties a session. Deletes the profile itself when the engine lets go of it. */
    fun erase(name: String?) {
        cookies(name).run { removeAllCookies(null); flush() }
        storage(name).deleteAllData()
        if (name != null) runCatching { ProfileStore.getInstance().deleteProfile(name) }
    }

    /** Runs at cold start, before any window opens: finishes what a crash or force-stop interrupted. */
    fun sweep(ownedIds: Set<String>) {
        if (!supported) return
        val store = ProfileStore.getInstance()
        store.allProfileNames.filter { n -> ProfileNames.isDisposable(n) || (n.startsWith(ProfileNames.OWN) && n.removePrefix(ProfileNames.OWN) !in ownedIds) }
            .forEach { n -> runCatching { store.deleteProfile(n) } }
    }

    /**
     * Plants a random marker in one session and looks for it in another, on this phone's real engine.
     * The control re-reads the first session, so "not found" can't come from a test that never worked.
     */
    suspend fun prove(context: Context): List<ProofLine> {
        if (!supported) return listOf(ProofLine("This phone's WebView can keep sessions apart", false))
        val run = UUID.randomUUID().toString().take(8)
        val a = "${ProfileNames.PROOF}$run-a"; val b = "${ProfileNames.PROOF}$run-b"
        val marker = UUID.randomUUID().toString()
        val url = "https://isolation-proof.invalid/"
        val lines = mutableListOf<ProofLine>()
        val views = mutableListOf<WebView>()
        fun view(profile: String?) = WebView(context).also { if (profile != null) WebViewCompat.setProfile(it, profile); it.settings.javaScriptEnabled = true; it.settings.domStorageEnabled = true; views += it }
        try {
            val first = view(a); val second = view(b); val shared = view(null)
            listOf(first, second, shared).forEach { it.open(url) }
            suspendCancellableCoroutine { c -> cookies(a).setCookie(url, "proof=$marker; Secure; Path=/") { ok -> c.resume(ok) } }
            first.js("localStorage.setItem('proof','$marker'); window.saved=0; var r=indexedDB.open('proof',1); r.onupgradeneeded=function(e){e.target.result.createObjectStore('s').put('$marker','k')}; r.onsuccess=function(e){e.target.result.close(); window.saved=1}; 1")
            withTimeoutOrNull(4000) { while (first.js("window.saved") != "1") delay(50) }
            val list = "window.dbs='?'; indexedDB.databases().then(function(d){window.dbs=JSON.stringify(d.map(function(x){return x.name}))}); 1"
            listOf(first, second, shared).forEach { it.js(list) }
            suspend fun dbs(v: WebView): String { withTimeoutOrNull(4000) { while (v.js("window.dbs") == "\"?\"") delay(50) }; return v.js("window.dbs") }
            val control = cookies(a).getCookie(url)?.contains(marker) == true && first.js("localStorage.getItem('proof')").contains(marker) && dbs(first).contains("proof")
            lines += ProofLine("Test marker saved in session A", control)
            lines += ProofLine("Session B can't see its cookies", control && cookies(b).getCookie(url)?.contains(marker) != true)
            lines += ProofLine("Session B can't see its storage", control && second.js("localStorage.getItem('proof')") == "null")
            lines += ProofLine("Session B can't see its databases", control && dbs(second) == "\"[]\"")
            lines += ProofLine("The shared session can't see any of it", control && cookies(null).getCookie(url)?.contains(marker) != true && shared.js("localStorage.getItem('proof')") == "null" && dbs(shared) == "\"[]\"")
            erase(a)
            lines += ProofLine("Erasing session A removes the marker", control && cookies(a).getCookie(url)?.contains(marker) != true)
        } finally { views.forEach { it.destroy() }; listOf(a, b).forEach { runCatching { erase(it) } } }
        return lines
    }

    private suspend fun WebView.open(url: String) = withTimeoutOrNull(8000) {
        suspendCancellableCoroutine { c ->
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(v: WebView, u: String?) { if (c.isActive) c.resume(Unit) }
                // The control line then fails, so a crash reads as "not proven", never as a pass.
                override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail) = true
            }
            loadDataWithBaseURL(url, "<!doctype html><title>proof</title>", "text/html", "utf-8", null)
        }
    }
    private suspend fun WebView.js(code: String): String = withTimeoutOrNull(4000) { suspendCancellableCoroutine { c -> evaluateJavascript(code) { if (c.isActive) c.resume(it ?: "null") } } } ?: "timeout"
}
