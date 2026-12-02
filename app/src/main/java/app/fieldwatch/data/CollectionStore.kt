package app.fieldwatch.data

import app.fieldwatch.domain.CollectionHealth
import app.fieldwatch.domain.CollectionSample
import app.fieldwatch.domain.CollectionSpan
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Rolling collection history. One file, rewritten when the state changes or the checkpoint ages. */
class CollectionStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()
    private var spans: List<CollectionSpan> = emptyList()
    private var checkpointAt: Long = 0L
    private var lastFlushAt: Long = 0L

    init {
        load()
    }

    fun resume(now: Long) {
        synchronized(lock) {
            val next = CollectionHealth.resume(spans, checkpointAt, now)
            if (next != spans) {
                spans = next
                checkpointAt = now
                flush(now)
            }
        }
    }

    fun note(sample: CollectionSample, now: Long) {
        synchronized(lock) {
            val next = CollectionHealth.note(spans, sample, now)
            val changed = next != spans
            spans = next
            if (changed || now - lastFlushAt >= 60_000L) {
                checkpointAt = now
                flush(now)
            }
        }
    }

    fun spans(): List<CollectionSpan> = synchronized(lock) { spans.toList() }

    fun noteworthy(start: Long, end: Long): List<CollectionSpan> =
        CollectionHealth.noteworthy(spans(), start, end)

    fun section(start: Long, end: Long): String? =
        CollectionHealth.section(spans(), start, end, full = true)

    fun copyText(now: Long): String = CollectionHealth.copyText(spans(), now)

    private fun load() {
        val text = runCatching { file.readText() }.getOrNull() ?: return
        val saved = runCatching { json.decodeFromString<Saved>(text) }.getOrNull() ?: return
        spans = saved.spans
        checkpointAt = saved.checkpointAt
    }

    private fun flush(now: Long) {
        lastFlushAt = now
        val body = json.encodeToString(Saved(checkpointAt, spans))
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(body)
        }
    }

    @Serializable
    private data class Saved(
        val checkpointAt: Long = 0L,
        val spans: List<CollectionSpan> = emptyList(),
    )
}
