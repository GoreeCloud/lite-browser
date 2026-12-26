package com.goreecloud.litebrowser.core

/** What fits in the Your apps widget. Sizes are in dp, as the home screen reports them. */
data class AppsShape(val columns: Int, val rows: Int, val labels: Boolean, val title: Boolean) {
    val places get() = columns * rows

    companion object {
        fun of(width: Int, height: Int): AppsShape {
            val title = height >= 120
            val labels = title && width >= 230
            val inner = height - if (title) 30 else 14
            return AppsShape((width / if (labels) 78 else 62).coerceIn(2, 8), (inner / if (labels) 96 else 60).coerceIn(1, 4), labels, title)
        }
    }
}

/** What the widgets say. Anyone near the phone can read a home screen. */
object WidgetWords {
    /** Only apps the owner picked, in that order, and only while they exist. */
    fun shown(picked: List<String>, apps: List<LiteApp>): List<LiteApp> = picked.distinct().mapNotNull { id -> apps.firstOrNull { it.id == id } }

    fun blocked(total: Long) = when (total) { 0L -> "Nothing blocked yet"; 1L -> "request blocked"; else -> "requests blocked" }

    fun access(apps: List<LiteApp>): String {
        val granted = apps.map { it to rights(it) }.filter { it.second.isNotEmpty() }
        if (granted.isEmpty()) return "Every app must ask before it uses your camera, microphone or location"
        val rights = join(granted.flatMap { it.second }.distinct())
        val only = granted.singleOrNull()?.first
        return when {
            only == null -> "${granted.size} apps may always use your $rights"
            private(only) -> "One app may always use your $rights. Every other app must ask"
            else -> "${only.name} may always use your $rights. Every other app must ask"
        }
    }

    /** A locked, hidden or burner app is never named by itself. */
    private fun private(app: LiteApp) = app.lock || app.hidden || app.isolation == Isolation.BURNER

    private fun rights(a: LiteApp) = listOf("camera" to a.camera, "microphone" to a.microphone, "location" to a.location).filter { it.second == Grant.ALLOW }.map { it.first }
    private fun join(words: List<String>): String {
        val w = listOf("camera", "microphone", "location").filter { it in words }
        return if (w.size < 2) w.joinToString() else w.dropLast(1).joinToString() + " or " + w.last()
    }
}
