package com.goreecloud.litebrowser.runtime

import android.Manifest
import android.app.ActivityManager
import android.app.DownloadManager
import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.goreecloud.litebrowser.LiteBrowserApp
import com.goreecloud.litebrowser.core.*
import com.goreecloud.litebrowser.ui.matchSystemBars
import com.goreecloud.ui.material3.GoreeCloudExpressiveTheme
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

sealed interface Trouble {
    val title: String; val detail: String
    data class Offline(override val title: String, override val detail: String) : Trouble
    /** [fixInSettings]: trying again can't help until something changes in this app's settings. */
    data class Stopped(override val title: String, override val detail: String, val fixInSettings: Boolean = false) : Trouble
    data class Crashed(override val title: String, override val detail: String) : Trouble
}

class CertificateAsk(val host: String, val sha256: String, val answer: (Boolean) -> Unit)
class SignInAsk(val host: String, val realm: String, val answer: (Pair<String, String>?) -> Unit)
class SiteAsk(val host: String, val what: String, val answer: (allow: Boolean, always: Boolean) -> Unit)

class Session {
    var title by mutableStateOf("")
    var url by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var canBack by mutableStateOf(false)
    var canForward by mutableStateOf(false)
    var blocked by mutableIntStateOf(0)
    var trouble by mutableStateOf<Trouble?>(null)
    var certificate by mutableStateOf<CertificateAsk?>(null)
    var signIn by mutableStateOf<SignInAsk?>(null)
    var site by mutableStateOf<SiteAsk?>(null)
    /** The host that may use your location until this page is left or reloaded. */
    var locationHost: String? = null
    var fullscreen by mutableStateOf<View?>(null)
    var unlocked by mutableStateOf(false)
    var finding by mutableStateOf(false)
    var matches by mutableStateOf("")
    var generation by mutableIntStateOf(0)
}

class RuntimeActivity : ComponentActivity() {
    private val host get() = application as LiteBrowserApp
    internal lateinit var app: LiteApp; private set
    internal val session = Session()
    internal var web: WebView? = null; private set
    private val launchToken = UUID.randomUUID().toString().take(12)
    private val profile by lazy { ProfileNames.forApp(app, launchToken) }
    private val blockedNow = AtomicInteger()
    private var filePick: ValueCallback<Array<Uri>>? = null
    private var afterPermission: ((Boolean) -> Unit)? = null
    private var leaveFullscreen: WebChromeClient.CustomViewCallback? = null
    private var restored: Bundle? = null

    private val pickFiles = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        filePick?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)); filePick = null
    }
    private val askAndroid = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> afterPermission?.invoke(r.values.any { it }); afterPermission = null }
    private val unlock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> if (r.resultCode == RESULT_OK) session.unlocked = true else finishAndRemoveTask() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val found = intent.data?.host?.let(host.library::find)
        if (found == null) { Toast.makeText(this, "This lite app was removed", Toast.LENGTH_LONG).show(); finishAndRemoveTask(); return }
        app = found
        if (app.hidden) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        nameTask()
        restored = savedInstanceState?.takeUnless { app.isolation == Isolation.BURNER }
        // Fails closed: without session support, a private app must not quietly open in the shared one.
        if (profile != null && !Profiles.supported) session.trouble = Trouble.Stopped("This phone can't keep ${app.name} separate", "Update Android System WebView, then open it again. Nothing was loaded.")
        host.library.edit(app.id) { it.copy(lastOpenedAt = System.currentTimeMillis()) }
        setContent {
            val dark = when (host.library.theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            LaunchedEffect(dark) { matchSystemBars(dark) }
            GoreeCloudExpressiveTheme(customAccent = Color(app.accent ?: 0xFFC2410C.toInt()), darkTheme = dark) { RuntimeScreen(this) }
        }
        if (app.lock) askUnlock() else session.unlocked = true
    }

    /** Android reports every window change here before it takes effect, so the choice for the whole app can never uncover a hidden one. */
    override fun onWindowAttributesChanged(params: WindowManager.LayoutParams) {
        if (::app.isInitialized && app.hidden) params.flags = params.flags or WindowManager.LayoutParams.FLAG_SECURE
        super.onWindowAttributesChanged(params)
    }

    internal fun askUnlock() {
        @Suppress("DEPRECATION") // The replacement needs API 30; this one works on every supported version.
        val ask = getSystemService(KeyguardManager::class.java).createConfirmDeviceCredentialIntent(app.name, "Unlock to open")
        if (ask != null) unlock.launch(ask) else { Toast.makeText(this, "Set a screen lock on your phone to open ${app.name}", Toast.LENGTH_LONG).show(); finishAndRemoveTask() }
    }

    override fun onResume() {
        super.onResume()
        if (!::app.isInitialized) return
        val current = host.library.find(app.id)
        when { current == null -> finishAndRemoveTask(); current.runsDifferentlyFrom(app) -> recreate() }
        web?.onResume()
    }
    override fun onPause() { web?.onPause(); countBlocked(); super.onPause() }
    override fun onStop() { super.onStop(); if (::app.isInitialized && app.lock && !isChangingConfigurations) session.unlocked = false }
    override fun onRestart() { super.onRestart(); if (::app.isInitialized && app.lock && !session.unlocked) askUnlock() }
    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); if (::app.isInitialized && app.isolation != Isolation.BURNER) web?.saveState(outState) }
    override fun onDestroy() {
        dropWeb()
        if (::app.isInitialized && app.isolation == Isolation.BURNER && Profiles.supported) profile?.let(Profiles::erase)
        super.onDestroy()
    }

    private fun countBlocked() { if (::app.isInitialized && app.isolation != Isolation.BURNER) host.library.countBlocked(blockedNow.getAndSet(0)) }

    @Suppress("DEPRECATION") // Builder only takes a resource icon; a site's own icon needs the bitmap form.
    private fun nameTask() {
        val tile = host.icons.tile(app)
        val inset = tile.width * 18 / 108
        val small = Bitmap.createScaledBitmap(Bitmap.createBitmap(tile, inset, inset, tile.width - 2 * inset, tile.height - 2 * inset), 144, 144, true)
        // The recent apps screen puts the icon on a circle of this colour, or on white without one.
        setTaskDescription(ActivityManager.TaskDescription(app.name, small, tile.getPixel(0, 0) or 0xFF000000.toInt()))
    }

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    internal fun createWeb(): WebView {
        val v = WebView(this)
        profile?.let { WebViewCompat.setProfile(v, it) } // Must be the first thing that touches the view.
        web = v
        val cookies = Profiles.cookies(profile)
        cookies.setAcceptCookie(true); cookies.setAcceptThirdPartyCookies(v, app.thirdPartyCookies)
        v.settings.run {
            javaScriptEnabled = app.javaScript
            domStorageEnabled = true
            allowFileAccess = false; allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(true); builtInZoomControls = true; displayZoomControls = false
            useWideViewPort = true; loadWithOverviewMode = true
            textZoom = app.textZoom
            setGeolocationEnabled(app.location != Grant.DENY)
            javaScriptCanOpenWindowsAutomatically = false
            val custom = app.userAgent
            if (custom != null) userAgentString = custom else if (app.desktopSite) userAgentString = desktop(userAgentString)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) WebSettingsCompat.setAlgorithmicDarkeningAllowed(v.settings, app.darkenPages)
        v.webViewClient = Client(); v.webChromeClient = Chrome()
        v.setDownloadListener { url, agent, disposition, mime, _ -> download(url, agent, disposition, mime) }
        v.setFindListener { at, count, done -> if (done) session.matches = if (count == 0) "No matches" else "${at + 1} of $count" }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) WebViewCompat.getProfile(v).serviceWorkerController.setServiceWorkerClient(object : ServiceWorkerClient() {
            override fun shouldInterceptRequest(request: WebResourceRequest) = gate(request)
        })
        val saved = restored; restored = null
        if (saved == null || v.restoreState(saved) == null) go(app.startUrl)
        return v
    }

    /** Chrome's own desktop form: keep the engine version, drop the phone and WebView markers. */
    private fun desktop(ua: String) = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${Regex("Chrome/(\\d+)").find(ua)?.groupValues?.get(1) ?: "140"}.0.0.0 Safari/537.36"

    private fun dropWeb() { web?.run { stopLoading(); (parent as? android.view.ViewGroup)?.removeView(this); destroy() }; web = null }

    internal fun go(url: String) { session.trouble = null; web?.loadUrl(url) }
    internal fun retry() { if (session.trouble is Trouble.Crashed || web == null) { session.trouble = null; session.generation++ } else { session.trouble = null; web?.run { if (this.url == null) loadUrl(app.startUrl) else reload() } } }
    internal fun shareText() { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, CleanLinks.clean(session.url)), null)) }
    internal fun copyLink() = getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Link", CleanLinks.clean(session.url)))
    internal fun openOutside(url: String = session.url) {
        val i = Intent(Intent.ACTION_VIEW, (if (app.cleanLinks) CleanLinks.clean(url) else url).toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
        try { startActivity(i) } catch (e: android.content.ActivityNotFoundException) { say("No app on this phone can open that link") }
    }
    internal fun closeFullscreen() { leaveFullscreen?.onCustomViewHidden(); leaveFullscreen = null; session.fullscreen = null; bars(true) }
    private fun bars(show: Boolean) = WindowCompat.getInsetsController(window, window.decorView).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (show) show(WindowInsetsCompat.Type.systemBars()) else hide(WindowInsetsCompat.Type.systemBars())
    }
    private fun say(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun download(url: String, agent: String, disposition: String?, mime: String?) {
        if (Address.hostOf(url) == null) return say("This kind of download isn't supported yet")
        val name = URLUtil.guessFileName(url, disposition, mime)
        val request = DownloadManager.Request(url.toUri()).setMimeType(mime).addRequestHeader("User-Agent", agent)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        Profiles.cookies(profile).getCookie(url)?.let { request.addRequestHeader("Cookie", it) }
        try { request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name); getSystemService(DownloadManager::class.java).enqueue(request); say("Downloading $name") }
        catch (e: RuntimeException) { say("Couldn't start the download") }
    }

    /** Runs on engine threads. Reads only the immutable [app] snapshot and an atomic counter. */
    private fun gate(r: WebResourceRequest): WebResourceResponse? {
        val scheme = r.url.scheme?.lowercase(); val h = r.url.host ?: return null
        val stop = when {
            scheme != "http" && scheme != "https" -> false
            scheme == "http" && !Address.isPrivateHost(h) -> true
            Address.isPrivateHost(h) && !Address.isPrivateHost(app.host) -> true
            r.isForMainFrame -> false
            else -> app.blockTrackers && host.blocklist.blocks(h, app.host)
        }
        if (!stop) return null
        blockedNow.incrementAndGet()
        runOnUiThread { session.blocked++ }
        return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), "".byteInputStream())
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) = gate(request)

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            val url = request.url.toString()
            return when (Scope.route(app, url, tapped = request.hasGesture() && !request.isRedirect)) {
                Route.HERE -> {
                    val clean = if (app.cleanLinks && request.method == "GET" && !request.isRedirect) CleanLinks.clean(url) else url
                    // After this answer, not during it: starting a page while the engine is still asking can crash it.
                    if (clean != url) { view.post { if (web === view) view.loadUrl(clean) }; true } else false
                }
                Route.BROWSER -> { openOutside(url); true }
                Route.REFUSE -> { refuse(url); true }
            }
        }
        private fun refuse(url: String) {
            val h = Address.hostOf(url)
            when {
                h == null -> say("${app.name} tried to open another app. Lite Browser stopped it")
                Address.isPrivateHost(h) -> say("${app.name} tried to reach $h on your home network. Lite Browser stopped it")
                else -> { session.trouble = Trouble.Stopped("$h isn't encrypted", "Anyone on this network could read or change the page, so it wasn't opened.") }
            }
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { session.url = url; session.progress = 5; session.matches = ""; session.locationHost = null; refresh(view) }
        override fun onPageFinished(view: WebView, url: String) { session.progress = 100; Profiles.cookies(profile).flush(); refresh(view) }
        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) { session.url = url; refresh(view) }
        private fun refresh(v: WebView) { session.canBack = v.canGoBack(); session.canForward = v.canGoForward() }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (!request.isForMainFrame || session.trouble is Trouble.Stopped) return
            val h = request.url.host.orEmpty()
            session.trouble = Trouble.Offline("Can't reach $h", when {
                error.errorCode == ERROR_HOST_LOOKUP -> "The name didn't lead anywhere. Check your connection, or your VPN if it's a home server."
                Address.isPrivateHost(h) -> "Your server didn't answer. You may be away from home, or it may be turned off."
                else -> "The site didn't answer. Check your connection and try again."
            })
        }

        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
            val h = Address.hostOf(error.url)
            val print = certificatePrint(error.certificate)
            if (h == null || print == null) return handler.cancel()
            when (Pins.check(app, h, print)) {
                PinCheck.MATCH -> handler.proceed()
                PinCheck.CHANGED -> { handler.cancel(); session.trouble = Trouble.Stopped("$h has a different certificate", "It isn't the one you trusted. That happens after a renewal, and also when someone is intercepting the connection. If you renewed it, remove the old one in this app's settings.", fixInSettings = true) }
                PinCheck.UNKNOWN -> {
                    if (!Pins.mayOffer(app, h) || session.certificate != null) { handler.cancel(); if (session.certificate == null && error.url == view.url) session.trouble = Trouble.Stopped("Couldn't verify $h", "Its certificate isn't trusted, so the page wasn't opened."); return }
                    session.certificate = CertificateAsk(h, print) { trust ->
                        session.certificate = null
                        if (trust) { app = Pins.add(app, h, print); host.library.edit(app.id) { Pins.add(it, h, print) }; handler.proceed() }
                        else { handler.cancel(); session.trouble = Trouble.Stopped("Couldn't verify $h", "You chose not to trust its certificate, so nothing was opened.") }
                    }
                }
            }
        }

        override fun onReceivedHttpAuthRequest(view: WebView, handler: HttpAuthHandler, h: String, realm: String) {
            if (!Scope.owns(app, h) || session.signIn != null) return handler.cancel()
            session.signIn = SignInAsk(h, realm) { pair -> session.signIn = null; if (pair == null) handler.cancel() else handler.proceed(pair.first, pair.second) }
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            dropWeb()
            session.trouble = Trouble.Crashed("${app.name} stopped", if (detail.didCrash()) "The page crashed. Your sign-in is safe." else "Android needed the memory. Your sign-in is safe.")
            return true
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onProgressChanged(view: WebView, p: Int) { session.progress = p }
        override fun onReceivedTitle(view: WebView, title: String?) { session.title = title.orEmpty() }
        override fun onShowCustomView(view: View, callback: CustomViewCallback) { leaveFullscreen = callback; session.fullscreen = view; bars(false) }
        override fun onHideCustomView() { leaveFullscreen = null; session.fullscreen = null; bars(true) }

        override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
            filePick?.onReceiveValue(null); filePick = callback
            return try { pickFiles.launch(params.createIntent()); true } catch (e: android.content.ActivityNotFoundException) { filePick = null; false }
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            val h = request.origin.host.orEmpty()
            val wanted = request.resources.filter { it == PermissionRequest.RESOURCE_VIDEO_CAPTURE || it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }
            val drm = request.resources.filter { it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID }
            if (wanted.isEmpty() || !Scope.owns(app, h)) return request.deny().also { if (drm.isNotEmpty()) say("Protected video isn't supported yet") }
            val cam = PermissionRequest.RESOURCE_VIDEO_CAPTURE in wanted; val mic = PermissionRequest.RESOURCE_AUDIO_CAPTURE in wanted
            val grants = listOfNotNull(app.camera.takeIf { cam }, app.microphone.takeIf { mic })
            if (Grant.DENY in grants) return request.deny()
            val android = listOfNotNull(Manifest.permission.CAMERA.takeIf { cam }, Manifest.permission.RECORD_AUDIO.takeIf { mic })
            decide(h, listOfNotNull("camera".takeIf { cam }, "microphone".takeIf { mic }).joinToString(" and "), grants.all { it == Grant.ALLOW }, android,
                remember = { g -> copy(camera = if (cam) g else camera, microphone = if (mic) g else microphone) }) { ok -> if (ok) request.grant(wanted.toTypedArray()) else request.deny() }
        }

        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
            val h = Address.hostOf(origin).orEmpty()
            if (!Scope.owns(app, h) || app.location == Grant.DENY) return callback.invoke(origin, false, false)
            val android = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            // Android's own question pauses the page, and the engine then asks us again for the request it is still waiting on.
            if (session.locationHost == h) return callback.invoke(origin, android.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }, false)
            decide(h, "location", app.location == Grant.ALLOW, android,
                remember = { g -> copy(location = g) }) { ok -> if (ok) session.locationHost = h; callback.invoke(origin, ok, false) }
        }
    }

    /** Two gates, in order: you allow the site, then Android allows Lite Browser. */
    private fun decide(h: String, what: String, already: Boolean, permissions: List<String>, remember: LiteApp.(Grant) -> LiteApp, done: (Boolean) -> Unit) {
        fun held(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
        fun android() {
            fun missing() = AndroidAsk.missing(permissions, anyIsEnough = what == "location", ::held)
            val ask = missing()
            if (ask.isEmpty()) return done(true)
            afterPermission = { done(missing().isEmpty()) }
            askAndroid.launch(ask.toTypedArray())
        }
        if (already) return android()
        if (session.site != null) return done(false)
        session.site = SiteAsk(h, what) { allow, always ->
            session.site = null
            if (always) { val g = if (allow) Grant.ALLOW else Grant.DENY; app = app.remember(g); host.library.edit(app.id) { it.remember(g) } }
            if (allow) android() else done(false)
        }
    }
}
