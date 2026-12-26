package com.goreecloud.litebrowser.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetRulesTest {
    private fun app(id: String, name: String = id, change: LiteApp.() -> LiteApp = { this }) = LiteApp(id, name, "https://$id.example/").change()

    @Test fun shapesMatchTheDrawings() {
        assertEquals(AppsShape(4, 1, labels = true, title = true), AppsShape.of(342, 158))
        assertEquals(AppsShape(4, 2, labels = true, title = true), AppsShape.of(342, 256))
        assertEquals(AppsShape(5, 1, labels = false, title = false), AppsShape.of(342, 84))
        assertEquals(AppsShape(2, 2, labels = false, title = true), AppsShape.of(162, 172))
        assertEquals(AppsShape(2, 1, labels = false, title = false), AppsShape.of(40, 40))
    }

    @Test fun onlyPickedAppsAreShownInOrder() {
        val apps = listOf(app("a"), app("b"), app("c"))
        assertEquals(listOf("c", "a"), WidgetWords.shown(listOf("c", "gone", "a", "c"), apps).map { it.id })
        assertTrue(WidgetWords.shown(emptyList(), apps).isEmpty())
    }

    @Test fun saysWhoMayUseWhat() {
        assertTrue(WidgetWords.access(listOf(app("a"))).startsWith("Every app must ask"))
        assertEquals("Photos may always use your camera. Every other app must ask", WidgetWords.access(listOf(app("a", "Photos") { copy(camera = Grant.ALLOW) }, app("b"))))
        assertEquals("2 apps may always use your camera, microphone or location", WidgetWords.access(listOf(app("a") { copy(location = Grant.ALLOW, camera = Grant.ALLOW) }, app("b") { copy(microphone = Grant.ALLOW) })))
        assertTrue(WidgetWords.access(listOf(app("a") { copy(camera = Grant.DENY) })).startsWith("Every app must ask"))
    }

    @Test fun neverNamesAPrivateApp() {
        listOf<LiteApp.() -> LiteApp>({ copy(lock = true) }, { copy(lock = true, shownWhileLocked = true) }, { copy(hideFromScreenshots = true) }, { copy(isolation = Isolation.BURNER) }).forEach { private ->
            val said = WidgetWords.access(listOf(app("a", "Secret") { copy(camera = Grant.ALLOW).private() }))
            assertFalse(said, said.contains("Secret")); assertTrue(said.startsWith("One app may always use your camera"))
        }
    }

    @Test fun countsInWords() = assertEquals(listOf("Nothing blocked yet", "request blocked", "requests blocked"), listOf(0L, 1L, 1284L).map(WidgetWords::blocked))
}
