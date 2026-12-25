package com.goreecloud.litebrowser.core

import org.junit.Assert.*
import org.junit.Test

private fun app(url: String = "https://cloud.example.org/", block: LiteApp.() -> LiteApp = { this }) =
    LiteApp(id = "test-app", name = "Test", startUrl = url).block()

class AddressTest {
    private fun ok(s: String) = Address.parse(s) as AddressResult.Ok
    private fun bad(s: String) = assertTrue("$s should be rejected", Address.parse(s) is AddressResult.Rejected)

    @Test fun addsHttpsAndNormalizes() {
        assertEquals("https://example.com/", ok(" Example.COM ").url)
        assertEquals("https://example.com/", ok("https://example.com:443").url)
        assertEquals("https://example.com/?q=1#x", ok("https://example.com?q=1#x").url)
        assertTrue(ok("example.com").schemeGuessed)
        assertFalse(ok("https://example.com").schemeGuessed)
    }
    @Test fun hostWithPortIsNotAScheme() {
        assertEquals("https://jellyfin.lan:8096/web", ok("jellyfin.lan:8096/web").url)
        assertEquals("https://nas:5001/", ok("nas:5001").url)
        assertEquals("http://192.168.1.5:8123/", ok("http://192.168.1.5:8123").url)
        assertEquals("http://[fd00::1]:8080/", ok("http://[fd00::1]:8080").url)
    }
    @Test fun internationalNamesBecomePunycode() = assertEquals("xn--bcher-kva.example", ok("bücher.example").host)
    @Test fun refusesDangerousOrBrokenInput() {
        listOf("", "javascript:alert(1)", "file:///etc/passwd", "intent://x#Intent;end", "data:text/html,x", "ftp://a.com",
            "https://user:pw@example.com", "https://good.com@evil.com", "exa mple.com", "https://", "https://a..b", "https://example.com:99999",
            "https://-a.com", "example", "https://2130706433/", "https://0x7f.0.0.1/", "https://127.1/", "https://999.1.1.1", "https://good.com\\@evil.com").forEach(::bad)
    }
    @Test fun knowsPrivateNetworks() {
        listOf("localhost", "nas", "ha.local", "x.home.arpa", "10.0.0.1", "172.16.0.1", "172.31.9.9", "192.168.0.1", "100.64.0.9", "fd12::1", "::1")
            .forEach { assertTrue(it, Address.isPrivateHost(it)) }
        listOf("example.com", "172.32.0.1", "100.128.0.1", "11.0.0.1", "8.8.8.8", "192.168.1.1.evil.com", "fdic.gov", "lan.example.com")
            .forEach { assertFalse(it, Address.isPrivateHost(it)) }
    }
}

class ScopeTest {
    @Test fun keepsTheSiteAndItsSignInHostTogether() {
        assertEquals(Route.HERE, Scope.route(app(), "https://cloud.example.org/files", true))
        assertEquals(Route.HERE, Scope.route(app(), "https://auth.example.org/login", true))
    }
    @Test fun tappedLinksLeaveButSignInRedirectsStay() {
        assertEquals(Route.BROWSER, Scope.route(app(), "https://other.net/", true))
        assertEquals(Route.HERE, Scope.route(app(), "https://accounts.provider.net/oauth", false))
        assertEquals(Route.HERE, Scope.route(app { copy(offSite = OffSite.HERE) }, "https://other.net/", true))
        assertEquals(Route.HERE, Scope.route(app { copy(extraHosts = listOf("other.net")) }, "https://www.other.net/", true))
    }
    @Test fun refusesUnsafeSchemesAndPlainHttpOnThePublicInternet() {
        listOf("intent://scan#Intent;end", "market://details", "file:///x", "javascript:x", "content://x", "data:text/html,x", "http://cloud.example.org/", "http://other.net/")
            .forEach { assertEquals(it, Route.REFUSE, Scope.route(app(), it, true)) }
    }
    @Test fun publicSitesCannotReachIntoTheHomeNetwork() {
        assertEquals(Route.REFUSE, Scope.route(app(), "http://192.168.1.1/admin", false))
        assertEquals(Route.REFUSE, Scope.route(app(), "https://router.lan/", true))
        assertEquals(Route.HERE, Scope.route(app("http://192.168.1.5:8123/"), "http://192.168.1.5:8123/x", true))
    }
    @Test fun phoneAndMailNeedATap() {
        assertEquals(Route.BROWSER, Scope.route(app(), "mailto:a@b.c", true))
        assertEquals(Route.REFUSE, Scope.route(app(), "tel:123", false))
    }
    @Test fun neighboursOnSharedHostingAreStrangers() {
        assertFalse(Scope.sameSite("me.duckdns.org", "you.duckdns.org"))
        assertFalse(Scope.sameSite("a.github.io", "b.github.io"))
        assertFalse(Scope.sameSite("a.co.uk", "b.co.uk"))
        assertTrue(Scope.sameSite("x.me.duckdns.org", "me.duckdns.org"))
        assertFalse(Scope.sameSite("192.168.1.5", "10.0.1.5"))
        assertFalse(Scope.sameSite("notexample.org", "example.org"))
    }
}

class IsolationTest {
    @Test fun everyLevelGetsTheRightSession() {
        assertNull(ProfileNames.forApp(app { copy(isolation = Isolation.SHARED) }, "t"))
        assertEquals("app-test-app", ProfileNames.forApp(app(), "t"))
        assertNotEquals(ProfileNames.forApp(app { copy(isolation = Isolation.BURNER) }, "1"), ProfileNames.forApp(app { copy(isolation = Isolation.BURNER) }, "2"))
    }
    @Test fun spacesNeverCollide() {
        assertEquals(ProfileNames.spaceKey("Work"), ProfileNames.spaceKey(" work "))
        assertNotEquals(ProfileNames.spaceKey("a b"), ProfileNames.spaceKey("a-b"))
        assertNotEquals(ProfileNames.spaceKey("日本"), ProfileNames.spaceKey("中国"))
        assertThrows(IllegalArgumentException::class.java) { ProfileNames.spaceKey(" ") }
    }
    @Test fun pinsAreExactAndPerApp() {
        val a = "a".repeat(64); val pinned = Pins.add(app(), "Cloud.example.org", a.uppercase())
        assertEquals(PinCheck.MATCH, Pins.check(pinned, "cloud.example.org", a))
        assertEquals(PinCheck.CHANGED, Pins.check(pinned, "cloud.example.org", "b".repeat(64)))
        assertEquals(PinCheck.UNKNOWN, Pins.check(app(), "cloud.example.org", a))
        assertFalse(Pins.mayOffer(app(), "tracker.net"))
        assertThrows(IllegalArgumentException::class.java) { Pins.add(app(), "h", "nope") }
    }
}

class PrivacyTest {
    @Test fun cleansOnlyTrackingParameters() {
        assertEquals("https://a.com/?id=5&x=%20y#utm_source=1", CleanLinks.clean("https://a.com/?utm_source=n&id=5&fbclid=z&x=%20y#utm_source=1"))
        assertEquals("https://a.com/p", CleanLinks.clean("https://a.com/p?gclid=1"))
        listOf("https://a.com/?", "https://a.com/?a&b=&a", "https://a.com/#?utm_x=1").forEach { assertEquals(it, CleanLinks.clean(it)) }
    }
    @Test fun blocksSubdomainsButNeverFirstParty() {
        val list = Blocklist.parse(sequenceOf("# note", "tracker.net", "0.0.0.0 ads.example.com", "127.0.0.1\tpixel.io # x", "! abp", "com", "||weird^"))
        assertEquals(3, list.size)
        assertTrue(list.blocks("a.b.tracker.net", "site.org"))
        assertTrue(list.blocks("ads.example.com", "site.org"))
        assertFalse(list.blocks("nottracker.net", "site.org"))
        assertFalse(list.blocks("example.com", "site.org"))
        assertFalse(list.blocks("cdn.tracker.net", "www.tracker.net"))
    }
}

class SiteReaderTest {
    private val page = "https://media.example.org/web/"
    @Test fun readsHead() {
        val f = SiteReader.fromHtml("""<head><title>Home &amp; Away</title><meta name=theme-color content="#0af"><LINK rel='shortcut icon' href=/f.png sizes="16x16 48x48">
            <link href="m.json" rel="manifest"><link rel="icon" href="x.svg"><link rel="apple-touch-icon" href="javascript:alert(1)"></head>""", page)
        assertEquals("Home & Away", f.name); assertEquals(0xFF00AAFF.toInt(), f.accent)
        assertEquals("https://media.example.org/web/m.json", f.manifestUrl)
        assertEquals(listOf(IconRef("https://media.example.org/f.png", 48), IconRef("https://media.example.org/web/x.svg", 512, vector = true)), f.icons)
    }
    @Test fun manifestCannotMoveTheAppToAnotherOrigin() {
        val json = """{"name":"Media Server","short_name":"Media","start_url":"https://evil.net/","icons":[{"src":"/i.png","sizes":"192x192","purpose":"maskable"},{"src":5},7]}"""
        val f = SiteReader.fromManifest(json, page + "m.json", page)!!
        assertNull(f.startUrl); assertEquals("Media", f.name); assertEquals(1, f.icons.size)
        assertEquals("https://media.example.org/web/app", SiteReader.fromManifest("""{"start_url":"app"}""", page + "m.json", page)!!.startUrl)
        assertNull(SiteReader.fromManifest("not json", page, page)); assertNull(SiteReader.fromManifest("[]", page, page))
    }
    @Test fun usesVectorArtworkWhenItIsAllThereIs() {
        val f = SiteReader.fromManifest("""{"icons":[{"src":"./brand/logo.svg","sizes":"any","type":"image/svg+xml","purpose":"any"},{"src":"m.svg","purpose":"monochrome"}]}""", page + "m.json", page)!!
        assertEquals(listOf(IconRef("https://media.example.org/web/brand/logo.svg", 512, vector = true)), f.icons)
        assertTrue(SiteReader.rank(f.icons + IconRef("small.png", 32)).first().vector)
        assertFalse(SiteReader.rank(f.icons + IconRef("sharp.png", 192)).first().vector)
    }
    /** Alpha of a rounded square inset by [m] with corner radius [r]. */
    private fun tile(n: Int, m: Double, r: Double) = { x: Int, y: Int ->
        val dx = maxOf(m + r - (x + .5), (x + .5) - (n - m - r), 0.0); val dy = maxOf(m + r - (y + .5), (y + .5) - (n - m - r), 0.0)
        if (dx * dx + dy * dy <= r * r) 255 else 0
    }
    @Test fun findsTheTileAnIconIsDrawnOn() {
        assertEquals(TileShape.Box(16, 16, 495, 495), TileShape.find(512, 512, tile(512, 16.0, 112.0))) // GoreeCloud Drive, 512 px
        assertEquals(TileShape.Box(0, 0, 191, 191), TileShape.find(192, 192) { _, _ -> 255 })
        assertEquals(TileShape.Box(0, 0, 511, 511), TileShape.find(512, 512, tile(512, 0.0, 128.0)))
        val speck = tile(512, 16.0, 112.0).let { a -> { x: Int, y: Int -> if (x < 30 && y < 30) 255 else a(x, y) } }
        assertEquals(TileShape.Box(16, 16, 495, 495), TileShape.find(512, 512, speck))
    }
    @Test fun approximateLocationIsNotAskedAgain() {
        val both = listOf("COARSE", "FINE")
        assertEquals(both, AndroidAsk.missing(both, true) { false })
        assertEquals(emptyList<String>(), AndroidAsk.missing(both, true) { it == "COARSE" })
        assertEquals(listOf("MIC"), AndroidAsk.missing(listOf("CAMERA", "MIC"), false) { it == "CAMERA" })
        assertEquals(emptyList<String>(), AndroidAsk.missing(listOf("CAMERA", "MIC"), false) { true })
    }
    @Test fun looseShapesHaveNoTile() {
        for (n in listOf(32, 48, 192, 512)) {
            assertNull("circle $n", TileShape.find(n, n, tile(n, 0.0, n / 2.0)))
            assertNull("triangle $n", TileShape.find(n, n) { x, y -> if (x in (n - y) / 2..(n + y) / 2) 255 else 0 })
        }
        assertNull(TileShape.find(512, 512) { _, _ -> 0 }); assertNull(TileShape.find(512, 512) { _, _ -> 128 })
        assertNull(TileShape.find(512, 512, tile(512, 150.0, 40.0))); assertNull(TileShape.find(8, 8) { _, _ -> 255 })
    }
    @Test fun picksLauncherSizedArtwork() = assertEquals(192,
        SiteReader.rank(listOf(IconRef("a", 16), IconRef("b", 192), IconRef("c", 2048))).first().size)
}

class HidingTest {
    private val locked = app().locking(true)
    @Test fun aLockHidesUntilTheOwnerDecidesOtherwise() {
        assertFalse(app().hidden); assertTrue(locked.hidden)
        assertFalse(locked.hiding(false).hidden); assertTrue(locked.hiding(false).hiding(true).hidden)
    }
    @Test fun lockingAgainAlwaysHidesAgain() {
        assertTrue(locked.hiding(false).locking(false).locking(true).hidden)
        assertTrue(app().hiding(true).hiding(false).locking(true).hidden)
    }
    @Test fun hidingOutlivesTheLock() = assertTrue(locked.hiding(true).locking(false).hidden)
    @Test fun aLibraryFromBeforeTheChoiceKeepsLockedAppsHidden() {
        val old = LibraryCodec.encode(LibraryFile(apps = listOf(locked))).lines().filterNot { "shownWhileLocked" in it }.joinToString("\n")
        assertTrue("\"hideFromScreenshots\": false" in old)
        assertTrue(LibraryCodec.decode(old).apps.single().hidden)
    }
}

class LibraryCodecTest {
    private var n = 0
    private fun import(vararg a: LiteApp, ids: Set<String> = emptySet()) =
        LibraryCodec.import(LibraryCodec.encode(LibraryFile(apps = a.toList())), ids) { "new-${n++}" }

    @Test fun roundTrips() { val f = LibraryFile(apps = listOf(app()), blockedTotal = 7); assertEquals(f, LibraryCodec.decode(LibraryCodec.encode(f))) }
    @Test fun consentNeverTravelsInAFile() {
        val a = import(app { copy(camera = Grant.ALLOW, microphone = Grant.ALLOW, location = Grant.ALLOW, pins = mapOf("h" to "a".repeat(64)), textZoom = 9000) }).single()
        assertEquals(listOf(Grant.ASK, Grant.ASK, Grant.ASK), listOf(a.camera, a.microphone, a.location))
        assertTrue(a.pins.isEmpty()); assertEquals(200, a.textZoom)
        assertTrue(import(app().locking(true).hiding(false)).single().hidden)
    }
    @Test fun idsCannotClashOrEscape() {
        assertEquals("new-0", import(app(), ids = setOf("test-app")).single().id)
        assertEquals("new-1", import(app { copy(id = "../../x") }).single().id)
        assertEquals(2, import(app(), app()).map { it.id }.toSet().size)
    }
    @Test fun refusesBadFiles() {
        listOf("", "[]", "{\"apps\":3}", "x".repeat(LibraryCodec.MAX_CHARS + 1), "{\"schema\":99,\"apps\":[]}").forEach { t ->
            assertThrows(ImportError::class.java) { LibraryCodec.import(t, emptySet()) { "id" } } }
        listOf("javascript:x", "http://public.example.com/").forEach { u -> assertThrows(ImportError::class.java) { import(app(u)) } }
    }
}
