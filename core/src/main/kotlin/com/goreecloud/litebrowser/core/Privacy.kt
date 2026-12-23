package com.goreecloud.litebrowser.core

object CleanLinks {
    private val exact = setOf(
        "fbclid", "gclid", "gclsrc", "dclid", "gbraid", "wbraid", "msclkid", "twclid", "ttclid", "yclid", "igshid", "igsh",
        "mc_cid", "mc_eid", "mkt_tok", "_hsenc", "_hsmi", "vero_id", "oly_anon_id", "oly_enc_id", "rb_clickid", "s_cid", "wickedid",
    )

    /** Removes known tracking parameters and leaves every other byte of the URL alone. */
    fun clean(url: String): String {
        val hash = url.indexOf('#').let { if (it < 0) url.length else it }
        val q = url.indexOf('?')
        if (q < 0 || q > hash) return url
        val parts = url.substring(q + 1, hash).split('&')
        val kept = parts.filterNot { val k = it.substringBefore('=').lowercase(); k in exact || k.startsWith("utm_") }
        if (kept.size == parts.size) return url
        return url.substring(0, q) + (if (kept.isEmpty()) "" else "?" + kept.joinToString("&")) + url.substring(hash)
    }
}

class Blocklist private constructor(private val hosts: Set<String>) {
    val size get() = hosts.size

    /** First-party requests are never blocked: a site can always load its own files. */
    fun blocks(requestHost: String, appHost: String): Boolean {
        if (Scope.sameSite(requestHost, appHost)) return false
        var h = requestHost.lowercase()
        while (true) {
            if (h in hosts) return true
            val dot = h.indexOf('.')
            if (dot < 0) return false
            h = h.substring(dot + 1)
        }
    }

    companion object {
        const val MAX_LINES = 400_000

        /** Reads plain domain lists and hosts files. Anything else on a line is ignored. */
        fun parse(lines: Sequence<String>): Blocklist {
            val out = HashSet<String>()
            for (raw in lines.take(MAX_LINES)) {
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty() || line.startsWith("!")) continue
                val host = line.split(' ', '\t').last().lowercase()
                if ('.' !in host || host.startsWith(".") || Address.ipv4(host) != null) continue
                if (host.all { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }) out += host
            }
            return Blocklist(out)
        }
    }
}
