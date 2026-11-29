package app.fieldwatch.data

import app.fieldwatch.domain.TrackerPassLine
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One file of separated hears. Stays on this phone. Oldest lines drop past [capBytes]. */
class TrackerPassFile(
    private val file: File,
    private val capBytes: Long = CAP_BYTES,
) {
    private val lock = Any()
    private val _bytes = MutableStateFlow(if (file.isFile) file.length() else 0L)
    val bytes: StateFlow<Long> = _bytes.asStateFlow()

    fun shareFile(): File? = synchronized(lock) {
        if (!file.isFile || file.length() == 0L) return null
        file
    }

    fun append(text: String) = synchronized(lock) {
        if (text.isEmpty()) return
        val parent = file.parentFile
        if (parent != null && !parent.isDirectory && !parent.mkdirs()) return
        val fresh = !file.isFile || file.length() == 0L
        val wrote = runCatching {
            file.appendText(if (fresh) TrackerPassLine.HEADER + text else text)
        }.isSuccess
        if (!wrote) return
        if (file.length() > capBytes) trimLocked()
        _bytes.value = file.length()
    }

    private fun trimLocked() {
        var guard = 0
        while (file.length() > capBytes && guard < 8) {
            val lines = runCatching { file.readLines() }.getOrNull() ?: return
            val body = lines.filter { it.isNotEmpty() && !it.startsWith("t,") }
            if (body.size < 2) return
            val keep = body.takeLast(body.size / 2)
            val wrote = runCatching {
                file.writeText(TrackerPassLine.HEADER + keep.joinToString("\n") + "\n")
            }.isSuccess
            if (!wrote) return
            guard++
        }
    }

    companion object {
        const val CAP_BYTES = 2_000_000L
        const val NAME = "separated.csv"
    }
}
