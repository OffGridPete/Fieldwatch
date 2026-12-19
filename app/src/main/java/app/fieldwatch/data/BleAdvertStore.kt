package app.fieldwatch.data

import app.fieldwatch.domain.BleAdvert
import app.fieldwatch.domain.BleAdvertFile
import app.fieldwatch.domain.BlePcap
import app.fieldwatch.domain.BlePcapOutcome
import app.fieldwatch.domain.BlePcapWindow
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayDeque
import java.util.concurrent.Executors

/**
 * Advertisements this phone already received.
 * [prior] is the ring. [open] is the sit that is open, and those records are exempt
 * from the ring cap until the sit ends. The ring file is append-only until a compact.
 * Never take [state] while holding [io].
 */
class BleAdvertStore(
    private val dir: File,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val ringCapBytes: Long = BlePcap.BYTE_CAP,
    private val ringAgeMs: Long = BlePcap.RING_AGE_MS,
    private val sitCapBytes: Long = BlePcap.BYTE_CAP,
    private val inlineCompact: Boolean = false,
) {
    private val state = Any()
    private val io = Any()
    private val prior = ArrayDeque<Held>()
    private val open = ArrayDeque<Held>()
    private val tail = ArrayDeque<Held>()
    private var priorBytes = 0L
    private var openBytes = 0L
    private var openId: String? = null
    private var openTrimmed = false
    private var fileDrop = 0L
    private var trimmedDuring = 0L
    private var compacting = false
    private var sessionAt: Long? = null
    private var lastExportAt: Long? = null
    private var lastExportMarks = 0
    private var stream: BufferedOutputStream? = null
    private val executor = if (inlineCompact) {
        null
    } else {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "fieldwatch-ble-pcap").apply { isDaemon = true }
        }
    }

    init {
        dir.mkdirs()
        sitsDir().mkdirs()
    }

    fun record(ad: BleAdvert) {
        if (ad.mac.isBlank()) return
        val capped = BleAdvertFile.capped(ad)
        val encoded = BleAdvertFile.encode(capped)
        val held = Held(capped, encoded.size, encoded)
        val writeNow = synchronized(state) {
            if (openId != null) {
                open.addLast(held)
                openBytes += held.size
                trimOpenLocked()
            } else {
                prior.addLast(held)
                priorBytes += held.size
                trimPriorLocked()
            }
            if (!live(held)) return@synchronized null
            if (compacting) {
                tail.addLast(held)
                null
            } else {
                held.encoded
            }
        }
        var marker: String? = null
        synchronized(state) {
            if (openTrimmed && openId != null && !markerWritten) {
                markerWritten = true
                marker = openId
            }
        }
        if (writeNow != null) {
            synchronized(io) { append(writeNow) }
        }
        if (marker != null) runCatching { markerFile(marker!!).writeText("1") }
        scheduleCompactIfNeeded()
    }

    /** Most recent successful Bluetooth scan start. Not saved across a process death. */
    fun noteSession(at: Long) {
        synchronized(state) { sessionAt = at }
    }

    fun sitStarted(id: String, startAt: Long) {
        val safe = safeId(id) ?: return
        synchronized(state) {
            if (openId != null && openId != safe) {
                while (open.isNotEmpty()) {
                    val held = open.removeFirst()
                    openBytes -= held.size
                    prior.addLast(held)
                    priorBytes += held.size
                }
                openTrimmed = false
                markerWritten = false
            }
            openId = safe
            openTrimmed = markerFile(safe).exists()
            markerWritten = openTrimmed
            splitOpenLocked(startAt)
            trimOpenLocked()
            trimPriorLocked()
        }
        scheduleCompactIfNeeded()
    }

    /** Copy the open sit, then let the ring age those records. Scanning can continue. */
    fun sitEnded(id: String) {
        val safe = safeId(id) ?: return
        val ads = ArrayList<BleAdvert>()
        val trimmed: Boolean
        synchronized(state) {
            if (openId != safe) return
            for (held in open) ads.add(held.ad)
            trimmed = openTrimmed
        }
        val file = sitFile(safe)
        file.parentFile?.mkdirs()
        file.writeBytes(BleAdvertFile.encodeSit(ads, trimmed))
        synchronized(state) {
            if (openId != safe) return
            while (open.isNotEmpty()) {
                val held = open.removeFirst()
                openBytes -= held.size
                prior.addLast(held)
                priorBytes += held.size
            }
            openId = null
            openTrimmed = false
            markerWritten = false
            trimPriorLocked()
        }
        runCatching { markerFile(safe).delete() }
        synchronized(io) { stream?.flush() }
        scheduleCompactIfNeeded()
    }

    fun sitDeleted(ids: List<String>) {
        for (id in ids) {
            val safe = safeId(id) ?: continue
            runCatching { sitFile(safe).delete() }
            runCatching { markerFile(safe).delete() }
        }
    }

    /**
     * Restore the ring, then protect the open sit, then trim the ring.
     * Splitting first keeps a sit that has already run longer than the ring age.
     */
    fun load(openSitId: String?, openStart: Long?) {
        val raw = ringFile().takeIf { it.isFile }?.readBytes() ?: ByteArray(0)
        val decoded = BleAdvertFile.decodeAll(raw)
        val saved = readExport()
        synchronized(state) {
            prior.clear()
            open.clear()
            tail.clear()
            priorBytes = 0L
            openBytes = 0L
            fileDrop = 0L
            trimmedDuring = 0L
            compacting = false
            for (ad in decoded) {
                val encoded = BleAdvertFile.encode(ad)
                val held = Held(ad, encoded.size, encoded)
                prior.addLast(held)
                priorBytes += held.size
            }
            lastExportAt = saved.first
            lastExportMarks = saved.second
            val safe = openSitId?.let { safeId(it) }
            if (safe != null && openStart != null) {
                openId = safe
                openTrimmed = markerFile(safe).exists()
                markerWritten = openTrimmed
                splitOpenLocked(openStart)
                trimOpenLocked()
            } else {
                openId = null
                openTrimmed = false
                markerWritten = false
            }
            trimPriorLocked()
        }
        val markId = synchronized(state) { if (openTrimmed) openId else null }
        if (markId != null) runCatching { markerFile(markId).writeText("1") }
        rewriteFromMemory()
    }

    fun exportSit(id: String, privacyOn: Boolean): BlePcapOutcome {
        val safe = safeId(id) ?: return BlePcapOutcome.Refused(BlePcap.EMPTY)
        val fromMemory = synchronized(state) {
            if (openId == safe) open.map { it.ad } to openTrimmed else null
        }
        val (ads, trimmed) = fromMemory ?: run {
            val file = sitFile(safe)
            if (!file.isFile) return BlePcapOutcome.Refused(BlePcap.EMPTY)
            val decoded = BleAdvertFile.decodeSit(file.readBytes()) ?: return BlePcapOutcome.Refused(BlePcap.EMPTY)
            decoded
        }
        if (ads.isEmpty()) return BlePcapOutcome.Refused(BlePcap.EMPTY)
        val written = BlePcap.write(ads, limitBytes = Long.MAX_VALUE, privacyOn = privacyOn)
        val marks = if (trimmed) BlePcap.MARK_TRIMMED else 0
        noteExport(now(), marks)
        return BlePcapOutcome.Ready(written.bytes, trimmed, written.truncated, ringShort = false)
    }

    fun exportLog(
        window: BlePcapWindow,
        at: Long,
        privacyOn: Boolean,
        limitBytes: Long = BlePcap.EXPORT_CAP,
    ): BlePcapOutcome {
        val snap = ArrayList<BleAdvert>()
        val session = synchronized(state) {
            for (held in prior) snap.add(held.ad)
            for (held in open) snap.add(held.ad)
            sessionAt
        }
        val start = BlePcap.windowStart(window, at, session)
        if (start == null) {
            val why = if (snap.isEmpty()) BlePcap.EMPTY else BlePcap.RING_SHORT
            return BlePcapOutcome.Refused(why)
        }
        val inWindow = snap.filter { it.at >= start }
        if (inWindow.isEmpty()) {
            val why = if (snap.isEmpty()) BlePcap.EMPTY else BlePcap.RING_SHORT
            return BlePcapOutcome.Refused(why)
        }
        val oldest = snap.minOf { it.at }
        val ringShort = oldest > start
        val written = BlePcap.write(inWindow, limitBytes, privacyOn)
        var marks = 0
        if (written.truncated) marks = marks or BlePcap.MARK_TRUNCATED
        if (ringShort) marks = marks or BlePcap.MARK_SHORT
        noteExport(at, marks)
        return BlePcapOutcome.Ready(
            written.bytes,
            sitTrimmed = false,
            truncated = written.truncated,
            ringShort = ringShort,
        )
    }

    fun diag(): BlePcap.Diag = synchronized(state) {
        BlePcap.Diag(
            ringCount = prior.size,
            ringBytes = priorBytes,
            oldestAt = prior.firstOrNull()?.ad?.at,
            open = openId != null,
            openCount = open.size,
            openBytes = openBytes,
            openTrimmed = openTrimmed,
            lastExportAt = lastExportAt,
            lastExportMarks = lastExportMarks,
            sessionAt = sessionAt,
        )
    }

    fun sitFileExists(id: String): Boolean {
        val safe = safeId(id) ?: return false
        return sitFile(safe).isFile
    }

    fun flush() {
        synchronized(io) { stream?.flush() }
    }

    /** Rewrite the ring from memory. Tests use this after a trim. */
    fun compactNow() {
        val job = synchronized(state) {
            if (compacting) return
            if (fileDrop <= 0L) return@synchronized null
            compacting = true
            trimmedDuring = 0L
            CompactJob(prior.toList(), open.toList())
        }
        if (job == null) {
            synchronized(io) { stream?.flush() }
            return
        }
        compactBody(job, 0)
    }

    private var markerWritten = false

    private fun live(held: Held): Boolean = if (openId != null) {
        open.lastOrNull() === held
    } else {
        prior.lastOrNull() === held
    }

    private fun splitOpenLocked(startAt: Long) {
        if (prior.isEmpty()) return
        val keep = ArrayDeque<Held>()
        val move = ArrayDeque<Held>()
        var keepBytes = 0L
        var moveBytes = 0L
        for (held in prior) {
            if (held.ad.at >= startAt) {
                move.addLast(held)
                moveBytes += held.size
            } else {
                keep.addLast(held)
                keepBytes += held.size
            }
        }
        prior.clear()
        prior.addAll(keep)
        priorBytes = keepBytes
        open.addAll(move)
        openBytes += moveBytes
    }

    private fun trimOpenLocked() {
        while (open.isNotEmpty() && openBytes > sitCapBytes) {
            val held = open.removeFirst()
            openBytes -= held.size
            openTrimmed = true
            noteDroppedLocked(held)
        }
    }

    private fun trimPriorLocked() {
        val cutoff = now() - ringAgeMs
        while (prior.isNotEmpty() && prior.first().ad.at < cutoff) dropPriorFront()
        while (prior.isNotEmpty() && priorBytes > ringCapBytes) dropPriorFront()
    }

    private fun dropPriorFront() {
        val held = prior.removeFirst()
        priorBytes -= held.size
        noteDroppedLocked(held)
    }

    private fun noteDroppedLocked(held: Held) {
        if (compacting) {
            if (!removeTail(held)) trimmedDuring += held.size
        } else {
            fileDrop += held.size
        }
    }

    private fun removeTail(held: Held): Boolean {
        val it = tail.iterator()
        while (it.hasNext()) {
            if (it.next() === held) {
                it.remove()
                return true
            }
        }
        return false
    }

    private fun noteExport(at: Long, marks: Int) {
        synchronized(state) {
            lastExportAt = at
            lastExportMarks = marks
        }
        val text = "$at\n$marks\n"
        synchronized(io) {
            runCatching { File(dir, "export.txt").writeText(text) }
        }
    }

    private fun readExport(): Pair<Long?, Int> {
        val file = File(dir, "export.txt")
        if (!file.isFile) return null to 0
        val lines = runCatching { file.readLines() }.getOrNull() ?: return null to 0
        val at = lines.getOrNull(0)?.toLongOrNull()
        val marks = lines.getOrNull(1)?.toIntOrNull() ?: 0
        return at to marks
    }

    private fun scheduleCompactIfNeeded(depth: Int = 0) {
        if (depth > 2) return
        val job = synchronized(state) {
            if (compacting) return
            if (fileDrop < compactThreshold()) return
            compacting = true
            trimmedDuring = 0L
            CompactJob(prior.toList(), open.toList())
        }
        if (inlineCompact) compactBody(job, depth) else executor?.execute { compactBody(job, depth) }
    }

    private fun compactBody(job: CompactJob, depth: Int) {
        var follow = false
        try {
            swapFile(encodeJob(job))
            drainTail()
            follow = true
        } catch (_: Throwable) {
            runCatching { drainTail() }
            synchronized(state) {
                tail.clear()
                compacting = false
            }
        }
        if (follow) scheduleCompactIfNeeded(depth + 1)
    }

    private fun encodeJob(job: CompactJob): ByteArray {
        val out = ByteArrayOutputStream()
        for (held in job.prior) out.write(held.encoded)
        for (held in job.open) out.write(held.encoded)
        return out.toByteArray()
    }

    private fun swapFile(bytes: ByteArray) {
        val tmp = File(dir, "ring.bin.tmp")
        tmp.writeBytes(bytes)
        synchronized(io) {
            stream?.flush()
            stream?.close()
            stream = null
            val dest = ringFile()
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
            stream = BufferedOutputStream(FileOutputStream(dest, true), BUFFER)
        }
    }

    private fun drainTail() {
        while (true) {
            val batch = synchronized(state) {
                if (tail.isEmpty()) {
                    fileDrop = trimmedDuring
                    trimmedDuring = 0L
                    compacting = false
                    return
                }
                val taken = ArrayList(tail)
                tail.clear()
                taken
            }
            synchronized(io) {
                val out = openStream()
                for (held in batch) out.write(held.encoded)
            }
        }
    }

    private fun rewriteFromMemory() {
        val bytes = synchronized(state) {
            fileDrop = 0L
            encodeJob(CompactJob(prior.toList(), open.toList()))
        }
        synchronized(io) {
            stream?.flush()
            stream?.close()
            stream = null
            val dest = ringFile()
            val tmp = File(dir, "ring.bin.tmp")
            tmp.writeBytes(bytes)
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
            stream = BufferedOutputStream(FileOutputStream(dest, true), BUFFER)
        }
    }

    private fun append(bytes: ByteArray) {
        openStream().write(bytes)
    }

    private fun openStream(): BufferedOutputStream {
        val existing = stream
        if (existing != null) return existing
        val opened = BufferedOutputStream(FileOutputStream(ringFile(), true), BUFFER)
        stream = opened
        return opened
    }

    private fun compactThreshold(): Long {
        val cap = minOf(1024L * 1024L, ringCapBytes)
        return if (cap < 1L) 1L else cap
    }

    private fun ringFile(): File = File(dir, "ring.bin")

    private fun sitsDir(): File = File(dir, "sits")

    private fun sitFile(id: String): File = File(sitsDir(), "$id.bin")

    private fun markerFile(id: String): File = File(dir, "trim-$id")

    private fun safeId(id: String): String? {
        if (id.isEmpty() || id.length > 80) return null
        if (!id.all { it.isLetterOrDigit() || it == '-' }) return null
        return id
    }

    private class Held(val ad: BleAdvert, val size: Int, val encoded: ByteArray)

    private class CompactJob(val prior: List<Held>, val open: List<Held>)

    private companion object {
        const val BUFFER = 64 * 1024
    }
}
