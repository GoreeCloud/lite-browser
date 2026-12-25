package com.goreecloud.litebrowser.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LibraryFile(val schema: Int = LibraryCodec.SCHEMA, val apps: List<LiteApp> = emptyList(), val blockedTotal: Long = 0)

class ImportError(message: String) : Exception(message)

object LibraryCodec {
    const val SCHEMA = 1
    const val MAX_CHARS = 2_000_000
    const val MAX_APPS = 500
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val idShape = Regex("^[a-z0-9-]{4,40}$")

    fun encode(file: LibraryFile): String = json.encodeToString(file)

    /** Trusted path: our own file. Throws rather than returning an empty library, so a bad read never overwrites good data. */
    fun decode(text: String): LibraryFile {
        val file = json.decodeFromString<LibraryFile>(text)
        if (file.schema > SCHEMA) throw ImportError("This library was made by a newer version of Lite Browser")
        return file
    }

    /**
     * Untrusted path: a file someone else may have written. Consent never travels in a file, so
     * camera, microphone and location go back to Ask, accepted certificates are dropped and locked apps are hidden.
     */
    fun import(text: String, existingIds: Set<String>, newId: () -> String): List<LiteApp> {
        if (text.length > MAX_CHARS) throw ImportError("That file is too large to be a Lite Browser backup")
        val file = try { decode(text) } catch (e: ImportError) { throw e } catch (e: Exception) { throw ImportError("That file isn't a Lite Browser backup") }
        if (file.apps.size > MAX_APPS) throw ImportError("That backup has more than $MAX_APPS apps")
        val used = existingIds.toMutableSet()
        return file.apps.map { a ->
            val url = (Address.parse(a.startUrl) as? AddressResult.Ok)?.takeUnless { it.schemeGuessed }
                ?: throw ImportError("One app in the backup has an address that can't be used")
            if (Address.isHttp(url.url) && !Address.isPrivateHost(url.host)) throw ImportError("${url.host} isn't encrypted, so it can't be imported")
            val id = a.id.takeIf { idShape.matches(it) && it !in used } ?: newId()
            used += id
            a.copy(
                id = id, startUrl = url.url, name = a.name.replace(Regex("[\\p{Cntrl}\\p{Cf}]"), "").trim().take(60).ifEmpty { url.host },
                isolation = if (a.isolation == Isolation.SPACE && a.space.isNullOrBlank()) Isolation.OWN else a.isolation,
                space = a.space?.trim()?.take(40)?.ifEmpty { null },
                extraHosts = a.extraHosts.take(50).mapNotNull { (Address.parse("https://$it") as? AddressResult.Ok)?.host },
                userAgent = a.userAgent?.take(400)?.takeIf { ua -> ua.isNotBlank() && ua.all { it.code in 32..126 } },
                textZoom = a.textZoom.coerceIn(50, 200),
                camera = Grant.ASK, microphone = Grant.ASK, location = Grant.ASK, shownWhileLocked = false, pins = emptyMap(), lastOpenedAt = 0,
            )
        }
    }
}
