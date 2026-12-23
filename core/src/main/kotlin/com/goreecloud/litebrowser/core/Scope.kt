package com.goreecloud.litebrowser.core

enum class Route { HERE, BROWSER, REFUSE }

/** Decides where a navigation goes. Pure, so every rule is unit tested. */
object Scope {
    // Shared registries: neighbours under these belong to different people.
    // A deliberately small list; the full Public Suffix List is tracked in the roadmap.
    private val shared = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk", "com.au", "net.au", "org.au", "co.nz", "co.jp", "ne.jp", "or.jp",
        "com.br", "com.mx", "com.ar", "co.in", "co.kr", "co.za", "com.cn", "com.tw", "com.hk", "com.sg", "com.tr",
        "github.io", "gitlab.io", "pages.dev", "workers.dev", "netlify.app", "vercel.app", "web.app", "firebaseapp.com",
        "herokuapp.com", "onrender.com", "fly.dev", "blogspot.com", "wordpress.com", "duckdns.org", "ddns.net",
        "dynv6.net", "ts.net", "nohost.me", "noho.st", "synology.me", "myqnapcloud.com", "azurewebsites.net", "cloudfront.net",
    )

    fun siteOf(host: String): String {
        val h = host.lowercase()
        if (':' in h || Address.ipv4(h) != null) return h
        val labels = h.split('.')
        if (labels.size <= 2) return h
        val two = labels.takeLast(2).joinToString(".")
        return if (two in shared) labels.takeLast(3).joinToString(".") else two
    }

    fun sameSite(a: String, b: String) = siteOf(a) == siteOf(b)

    fun owns(app: LiteApp, host: String): Boolean =
        sameSite(app.host, host) || app.extraHosts.any { it.equals(host, true) || host.endsWith(".$it", true) }

    /**
     * @param tapped the user touched a link. Sign-in redirects are not taps, so they stay
     * inside the app and "Sign in with…" keeps working.
     */
    fun route(app: LiteApp, url: String, tapped: Boolean): Route {
        if (url == "about:blank") return Route.HERE
        when (url.substringBefore(':').lowercase()) {
            "http", "https" -> Unit
            "mailto", "tel", "sms", "geo" -> return if (tapped) Route.BROWSER else Route.REFUSE
            else -> return Route.REFUSE
        }
        val host = Address.hostOf(url) ?: return Route.REFUSE
        if (Address.isHttp(url) && !Address.isPrivateHost(host)) return Route.REFUSE
        if (owns(app, host)) return Route.HERE
        // A public page must not steer the app into the home network.
        if (Address.isPrivateHost(host) && !Address.isPrivateHost(app.host)) return Route.REFUSE
        if (!tapped) return Route.HERE
        return if (app.offSite == OffSite.HERE) Route.HERE else Route.BROWSER
    }
}

enum class PinCheck { UNKNOWN, MATCH, CHANGED }

object Pins {
    fun check(app: LiteApp, host: String, sha256: String): PinCheck = when (app.pins[host.lowercase()]) {
        null -> PinCheck.UNKNOWN
        sha256.lowercase() -> PinCheck.MATCH
        else -> PinCheck.CHANGED
    }

    fun mayOffer(app: LiteApp, host: String) = host.equals(app.host, true) || app.extraHosts.any { it.equals(host, true) }

    fun add(app: LiteApp, host: String, sha256: String): LiteApp {
        require(sha256.matches(Regex("[0-9a-fA-F]{64}"))) { "Not a SHA-256 fingerprint" }
        return app.copy(pins = app.pins + (host.lowercase() to sha256.lowercase()))
    }
}
