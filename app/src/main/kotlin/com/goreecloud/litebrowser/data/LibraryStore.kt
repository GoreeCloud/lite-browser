package com.goreecloud.litebrowser.data

import android.content.Context
import android.util.AtomicFile
import com.goreecloud.litebrowser.core.LibraryCodec
import com.goreecloud.litebrowser.core.LibraryFile
import com.goreecloud.litebrowser.core.LiteApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.UUID

/** One JSON file, written atomically. If it can't be read it is set aside, never overwritten. */
class LibraryStore(context: Context) {
    private val dir = context.filesDir
    private val file = AtomicFile(File(dir, "library.json"))
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Set when an unreadable library was moved aside, so the UI can say so. */
    var recoveredFrom: File? = null; private set
    private val state = MutableStateFlow(read())
    val library: StateFlow<LibraryFile> = state

    private fun read(): LibraryFile {
        if (!file.baseFile.exists()) return LibraryFile()
        return try { LibraryCodec.decode(file.readFully().toString(Charsets.UTF_8)) } catch (e: Exception) {
            val aside = File(dir, "library-unreadable-${System.currentTimeMillis()}.json")
            file.baseFile.copyTo(aside, overwrite = false)
            recoveredFrom = aside
            LibraryFile()
        }
    }

    @Synchronized private fun update(change: (LibraryFile) -> LibraryFile) {
        val next = change(state.value)
        if (next == state.value) return
        val out = file.startWrite()
        try { out.write(LibraryCodec.encode(next).toByteArray()); file.finishWrite(out) } catch (e: Exception) { file.failWrite(out); throw e }
        state.value = next
    }

    fun find(id: String) = state.value.apps.firstOrNull { it.id == id }
    fun newId(): String = UUID.randomUUID().toString().take(13)
    fun save(app: LiteApp) = update { f -> f.copy(apps = if (f.apps.any { it.id == app.id }) f.apps.map { if (it.id == app.id) app else it } else f.apps + app) }
    fun edit(id: String, change: (LiteApp) -> LiteApp) = update { f -> f.copy(apps = f.apps.map { if (it.id == id) change(it) else it }) }
    fun remove(id: String) = update { f -> f.copy(apps = f.apps.filterNot { it.id == id }) }
    fun addAll(apps: List<LiteApp>) = update { it.copy(apps = it.apps + apps) }
    fun countBlocked(n: Int) { if (n > 0) update { it.copy(blockedTotal = it.blockedTotal + n) } }

    var theme: String
        get() = prefs.getString("theme", "system")!!
        set(v) = prefs.edit().putString("theme", v).apply()
}
