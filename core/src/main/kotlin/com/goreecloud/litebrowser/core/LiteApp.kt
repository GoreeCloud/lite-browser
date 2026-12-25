package com.goreecloud.litebrowser.core

import kotlinx.serialization.Serializable

/** Who a lite app shares its sign-ins, cookies and storage with. */
@Serializable
enum class Isolation {
    /** One session for every app that chooses it. Needed for "Sign in with" across sites. */
    SHARED,
    /** A named session shared only by the apps in that space. */
    SPACE,
    /** Its own session. The default. */
    OWN,
    /** Its own session, erased when the app closes. */
    BURNER,
}

@Serializable enum class ChromeStyle { BAR, BUTTON, NONE }
@Serializable enum class Grant { ASK, ALLOW, DENY }
@Serializable enum class OffSite { BROWSER, HERE }

@Serializable
data class LiteApp(
    val id: String,
    val name: String,
    val startUrl: String,
    val isolation: Isolation = Isolation.OWN,
    val space: String? = null,
    val extraHosts: List<String> = emptyList(),
    val offSite: OffSite = OffSite.BROWSER,
    val chrome: ChromeStyle = ChromeStyle.BAR,
    val accent: Int? = null,
    val javaScript: Boolean = true,
    val thirdPartyCookies: Boolean = false,
    val blockTrackers: Boolean = true,
    val cleanLinks: Boolean = true,
    val desktopSite: Boolean = false,
    val darkenPages: Boolean = false,
    val textZoom: Int = 100,
    val userAgent: String? = null,
    val camera: Grant = Grant.ASK,
    val microphone: Grant = Grant.ASK,
    val location: Grant = Grant.ASK,
    val lock: Boolean = false,
    val hideFromScreenshots: Boolean = false,
    /** The owner chose to let this locked app be captured. Libraries from before this choice hide every locked app. */
    val shownWhileLocked: Boolean = false,
    /** host -> SHA-256 of the exact certificate accepted for this app only. */
    val pins: Map<String, String> = emptyMap(),
    val createdAt: Long = 0,
    val lastOpenedAt: Long = 0,
) {
    val host: String get() = Address.hostOf(startUrl).orEmpty()

    /** Kept out of screenshots, recordings and Recents, whatever the choice for the whole of Lite Browser is. */
    val hidden: Boolean get() = hideFromScreenshots || lock && !shownWhileLocked

    fun hiding(hide: Boolean) = copy(hideFromScreenshots = hide, shownWhileLocked = lock && !hide)

    /** Turning the lock on always hides the app again. */
    fun locking(on: Boolean) = copy(lock = on, shownWhileLocked = false)

    /** True when a running window has to restart to pick up the change. */
    fun runsDifferentlyFrom(other: LiteApp): Boolean =
        copy(lastOpenedAt = 0) != other.copy(lastOpenedAt = 0)
}

/** WebView profile names. A burner gets a new one per launch, so a crash can never revive a session. */
object ProfileNames {
    const val SPACE = "space-"
    const val OWN = "app-"
    const val BURNER = "burner-"
    const val PROOF = "proof-"

    /** null means the engine's default profile. */
    fun forApp(app: LiteApp, launchToken: String): String? = when (app.isolation) {
        Isolation.SHARED -> null
        Isolation.SPACE -> SPACE + spaceKey(app.space)
        Isolation.OWN -> OWN + app.id
        Isolation.BURNER -> BURNER + launchToken
    }

    /** Lossless, so two differently spelled spaces can never fall into the same session. */
    fun spaceKey(space: String?): String {
        val name = space?.trim().orEmpty()
        require(name.isNotEmpty()) { "A space needs a name" }
        return name.lowercase().toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
    }

    fun isDisposable(profile: String) = profile.startsWith(BURNER) || profile.startsWith(PROOF)
}
