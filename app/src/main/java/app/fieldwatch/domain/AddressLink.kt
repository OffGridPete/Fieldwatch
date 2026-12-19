package app.fieldwatch.domain

import java.util.ArrayDeque

/**
 * Links a new random Bluetooth address to the one it replaced.
 * Each address stays its own radio. A tie stays unlinked.
 * The Handoff counter is used for the match and is not returned.
 *
 * Payload: the first advertisement matches the last one from an address that
 * went quiet within 15 seconds, ignoring flags and transmit power. The old
 * address stays quiet for 30 seconds. Find My keeps the company, frame, and
 * status, and drops the key bytes. Several Find My devices that change
 * together at a similar signal are not linked. Another device with the same
 * advertisement links only when this signal is within 8 dB and at least 4 dB
 * closer than the others.
 *
 * Handoff: the first counter is 1 to 4 past the last counter of one quiet
 * address. The new address started within 15 seconds of that quiet, and the
 * counter arrived within 2 minutes. Two matches link nothing. Two addresses
 * sending the same counter, within 8 dB, and still doing so 5 seconds later,
 * are one radio's two sets.
 *
 * A set that rotates together links only after the next rotation also ends
 * together. The first rotation is remembered and not shown.
 */
class AddressLink {
    enum class Reason {
        EARLIER,
        SIGNAL,
        HANDOFF,
        SAME_HANDOFF,
        ROTATED,
        ;

        /** Saved on a sit. A closer signal is not. */
        fun wire(): String = when (this) {
            EARLIER -> "earlier"
            SIGNAL -> "signal"
            HANDOFF -> "handoff"
            SAME_HANDOFF -> "same-handoff"
            ROTATED -> "rotated"
        }
    }

    data class Note(
        val otherKey: String,
        val otherMac: String,
        val reason: Reason,
    )

    /**
     * One link, taken once. [report] is a strong link for the sit.
     * [carry] is the one Find My case that can keep a separated clock.
     */
    data class Settled(
        val key: String,
        val mac: String,
        val otherKey: String,
        val otherMac: String,
        val reason: Reason,
        val at: Long,
        val report: Boolean,
        val carry: Boolean,
    )

    private val lock = Any()
    private val devices = LinkedHashMap<String, Dev>()
    private val payloadWaits = ArrayList<PayloadWait>()
    private val handoffWaits = ArrayList<HandoffWait>()
    private val rotations = ArrayList<Rotation>()
    private val notes = LinkedHashMap<String, MutableList<Note>>()
    private val fresh = ArrayList<Settled>()

    fun hearHex(key: String, mac: String, rawHex: String, rssi: Int, now: Long) {
        hear(key, mac, decodeHex(rawHex), rssi, now)
    }

    fun hear(key: String, mac: String, raw: ByteArray, rssi: Int, now: Long) {
        if (key.isEmpty()) return
        synchronized(lock) {
            trim(now)
            val dev = devices.getOrPut(key) { Dev(key, mac, now) }
            dev.mac = mac
            if (dev.firstSeen == 0L) dev.firstSeen = now
            dev.lastSeen = now
            if (Rssi.measured(rssi)) {
                dev.rssi.addLast(Sample(now, rssi))
                while (dev.rssi.isNotEmpty() && now - dev.rssi.first().at > RSSI_WINDOW_MS) {
                    dev.rssi.removeFirst()
                }
            }
            dropPredecessorHeardAgain(key, now)
            val parsed = parse(raw)
            if (parsed.handoffSeq != null) {
                if (dev.handoffSeq == null) dev.firstHandoffAt = now
                dev.handoffSeq = parsed.handoffSeq
                dev.handoffAt = now
                considerHandoff(dev, now)
                considerConcurrent(dev, now)
            }
            if (parsed.payload != null && !parsed.payload.contentEquals(dev.payload)) {
                dev.payload = parsed.payload
                dev.payloadSince = now
                dev.findmy = parsed.findmy
                considerPayload(dev, now)
            }
            if (parsed.structure != null && parsed.structure != dev.structure) {
                dev.structure = parsed.structure
                dev.structureSince = now
            }
        }
    }

    fun settle(now: Long) {
        synchronized(lock) {
            settlePayload(now)
            settleHandoff(now)
            settleConcurrent(now)
            settleCorotation(now)
        }
    }

    fun snapshot(): Map<String, List<Note>> {
        synchronized(lock) {
            if (notes.isEmpty()) return emptyMap()
            return notes.mapValues { it.value.toList() }
        }
    }

    /** Links that settled since the last take. The list on screen is [snapshot]. */
    fun takeSettled(): List<Settled> {
        synchronized(lock) {
            if (fresh.isEmpty()) return emptyList()
            val out = fresh.toList()
            fresh.clear()
            return out
        }
    }

    fun clear() {
        synchronized(lock) {
            devices.clear()
            payloadWaits.clear()
            handoffWaits.clear()
            rotations.clear()
            concurrentPairs.clear()
            notes.clear()
            fresh.clear()
        }
    }

    fun hasState(): Boolean {
        synchronized(lock) {
            return devices.isNotEmpty() || notes.isNotEmpty() || fresh.isNotEmpty()
        }
    }

    private fun considerPayload(dev: Dev, now: Long) {
        val fp = dev.payload ?: return
        val candidates = ArrayList<String>()
        for (other in devices.values) {
            if (other.key == dev.key) continue
            if (other.payload == null || !other.payload.contentEquals(fp)) continue
            if (other.lastSeen > dev.payloadSince) continue
            if (dev.payloadSince - other.lastSeen > QUIET_WITHIN_MS) continue
            candidates.add(other.key)
        }
        payloadWaits.removeAll { it.key == dev.key }
        if (candidates.size != 1) {
            // Another address with this advertisement is around, so a payload
            // link still waiting could belong to either one.
            payloadWaits.removeAll { wait ->
                wait.candidates.size == 1 && wait.payload.contentEquals(fp)
            }
        }
        if (candidates.isEmpty()) return
        payloadWaits.add(PayloadWait(dev.key, fp.copyOf(), dev.payloadSince, dev.findmy, candidates))
        if (now - dev.payloadSince >= SETTLE_MS) settlePayload(now)
    }

    private fun settlePayload(now: Long) {
        val ready = payloadWaits.filter { now - it.since >= SETTLE_MS }
        if (ready.isEmpty()) return
        payloadWaits.removeAll(ready)
        for (wait in ready) {
            val dev = devices[wait.key] ?: continue
            if (dev.payload == null || !dev.payload.contentEquals(wait.payload)) continue
            val quiet = wait.candidates.mapNotNull { devices[it] }.filter { other ->
                other.payload != null &&
                    other.payload.contentEquals(wait.payload) &&
                    other.lastSeen <= wait.since
            }
            if (quiet.isEmpty()) continue
            if (quiet.size == 1) {
                linkOne(dev, quiet[0], Reason.EARLIER, now)
                continue
            }
            if (wait.findmy && sameMoment(quiet)) continue
            val pick = closer(dev, quiet) ?: continue
            linkOne(dev, pick, Reason.SIGNAL, now)
        }
    }

    private fun considerHandoff(dev: Dev, now: Long) {
        val seq = dev.handoffSeq ?: return
        val matches = ArrayList<String>()
        for (other in devices.values) {
            val previous = other.handoffSeq ?: continue
            if (other.key == dev.key || other.handoffTaken) continue
            if (other.lastSeen > dev.firstSeen) continue
            if (dev.firstSeen - other.lastSeen > QUIET_WITHIN_MS) continue
            if (dev.firstHandoffAt - other.lastSeen > HANDOFF_COUNTER_MS) continue
            val step = forward(previous, seq)
            if (step !in 1..HANDOFF_STEP) continue
            matches.add(other.key)
        }
        val replaced = handoffWaits.filter { it.key == dev.key }
        for (wait in replaced) devices[wait.other]?.handoffTaken = false
        handoffWaits.removeAll(replaced)
        if (matches.size != 1) return
        devices[matches[0]]?.handoffTaken = true
        handoffWaits.add(HandoffWait(dev.key, seq, now, matches[0]))
        if (now - dev.firstHandoffAt >= CONCURRENT_HOLD_MS) settleHandoff(now)
    }

    private fun settleHandoff(now: Long) {
        val ready = handoffWaits.filter { now - it.at >= CONCURRENT_HOLD_MS }
        if (ready.isEmpty()) return
        handoffWaits.removeAll(ready)
        for (wait in ready) {
            val dev = devices[wait.key]
            val other = devices[wait.other]
            if (dev == null || other == null || dev.handoffSeq != wait.seq) {
                other?.handoffTaken = false
                continue
            }
            val previous = other.handoffSeq ?: continue
            val release = {
                other.handoffTaken = false
            }
            if (other.lastSeen > dev.firstSeen || forward(previous, wait.seq) !in 1..HANDOFF_STEP) {
                release()
                continue
            }
            val stillUnique = devices.values.count { candidate ->
                val candidateSeq = candidate.handoffSeq ?: return@count false
                if (candidate.key == dev.key) return@count false
                if (candidate.handoffTaken && candidate.key != wait.other) return@count false
                candidate.lastSeen <= dev.firstSeen &&
                    dev.firstSeen - candidate.lastSeen <= QUIET_WITHIN_MS &&
                    dev.firstHandoffAt - candidate.lastSeen <= HANDOFF_COUNTER_MS &&
                    forward(candidateSeq, wait.seq) in 1..HANDOFF_STEP
            } == 1
            if (!stillUnique) {
                release()
                continue
            }
            linkOne(dev, other, Reason.HANDOFF, now)
        }
    }

    private fun considerConcurrent(dev: Dev, now: Long) {
        val seq = dev.handoffSeq ?: return
        for (other in devices.values) {
            if (other.key == dev.key || other.handoffSeq != seq) continue
            if (kotlin.math.abs(dev.handoffAt - other.handoffAt) > CONCURRENT_WINDOW_MS) continue
            if (!withinDb(dev, other, SIGNAL_DB)) continue
            if (concurrentPairs.any { it.a == dev.key && it.b == other.key && it.seq == seq }) continue
            concurrentPairs.add(Concurrent(dev.key, other.key, seq, now))
        }
        if (now >= CONCURRENT_HOLD_MS) settleConcurrent(now)
    }

    private val concurrentPairs = ArrayList<Concurrent>()

    private fun settleConcurrent(now: Long) {
        val done = ArrayList<Concurrent>()
        for (pair in concurrentPairs) {
            if (now - pair.at < CONCURRENT_HOLD_MS) continue
            val a = devices[pair.a]
            val b = devices[pair.b]
            if (a == null || b == null || a.handoffSeq != pair.seq || b.handoffSeq != pair.seq) {
                done.add(pair)
                continue
            }
            // Both have to be heard again after the pair was noticed.
            if (a.lastSeen <= pair.at || b.lastSeen <= pair.at) continue
            if (now - a.lastSeen > CONCURRENT_WINDOW_MS || now - b.lastSeen > CONCURRENT_WINDOW_MS ||
                !withinDb(a, b, SIGNAL_DB)
            ) {
                done.add(pair)
                continue
            }
            linkBoth(a, b, Reason.SAME_HANDOFF, now)
            done.add(pair)
        }
        if (done.isNotEmpty()) concurrentPairs.removeAll(done)
    }

    private fun settleCorotation(now: Long) {
        rotations.removeAll { rot ->
            now - rot.quietAt > COROTATION_MAX_MS || heardAfter(rot.oldKeys, rot.quietAt)
        }
        val seen = HashSet<String>()
        for (wave in waves()) {
            val quiet = quietAt(wave.keys, now) ?: continue
            for (fresh in waves()) {
                if (fresh.structure != wave.structure || fresh.keys.size != wave.keys.size) continue
                if (fresh.keys.any { it in wave.keys }) continue
                val gap = fresh.started - quiet
                if (gap < -COROTATION_WINDOW_MS || gap > COROTATION_WINDOW_MS) continue
                val id = (wave.keys.sorted() + fresh.keys.sorted()).joinToString(",")
                if (!seen.add(id) || rotations.any { it.id == id }) continue
                rotations.add(Rotation(id, wave.keys, fresh.keys, quiet))
            }
        }
        for (rot in rotations) {
            if (rot.confirmed) continue
            if (quietAt(rot.newKeys, now) == null) continue
            val members = (rot.oldKeys + rot.newKeys).mapNotNull { devices[it] }
            if (members.size < 2) continue
            linkGroup(members, now)
            rot.confirmed = true
        }
    }

    private fun waves(): List<Wave> {
        val out = ArrayList<Wave>()
        val grouped = devices.values.filter { it.structure != null }.groupBy { it.structure }
        for ((structure, devs) in grouped) {
            if (devs.size < 2 || structure == null) continue
            val sorted = devs.sortedBy { it.structureSince }
            var index = 0
            while (index < sorted.size) {
                val start = sorted[index].structureSince
                val cluster = ArrayList<Dev>()
                var next = index
                while (next < sorted.size && sorted[next].structureSince - start <= COROTATION_WINDOW_MS) {
                    cluster.add(sorted[next])
                    next++
                }
                if (cluster.size >= 2 && rssiSpan(cluster) <= SIGNAL_DB) {
                    out.add(Wave(cluster.map { it.key }, start, structure))
                }
                index = if (next == index) index + 1 else next
            }
        }
        return out
    }

    private fun quietAt(keys: List<String>, now: Long): Long? {
        if (keys.size < 2) return null
        val devs = keys.mapNotNull { devices[it] }
        if (devs.size != keys.size) return null
        val latest = devs.maxOf { it.lastSeen }
        val earliest = devs.minOf { it.lastSeen }
        if (latest - earliest > COROTATION_WINDOW_MS) return null
        if (now - latest < COROTATION_WINDOW_MS) return null
        return latest
    }

    private fun heardAfter(keys: List<String>, at: Long): Boolean {
        for (key in keys) {
            val dev = devices[key] ?: continue
            if (dev.lastSeen > at) return true
        }
        return false
    }

    private fun dropPredecessorHeardAgain(key: String, now: Long) {
        val named = notes.entries.toList()
        var released = false
        for ((from, list) in named) {
            if (from == key) continue
            val dev = devices[from] ?: continue
            val dropped = list.removeAll { note ->
                note.otherKey == key &&
                    note.reason != Reason.SAME_HANDOFF &&
                    note.reason != Reason.ROTATED &&
                    now > dev.payloadSince &&
                    now > dev.firstSeen
            }
            if (dropped) {
                released = true
                fresh.removeAll { settled ->
                    settled.key == from &&
                        settled.otherKey == key &&
                        settled.reason != Reason.SAME_HANDOFF &&
                        settled.reason != Reason.ROTATED
                }
            }
            if (dropped && list.isEmpty()) notes.remove(from)
        }
        if (released) devices[key]?.handoffTaken = false
        payloadWaits.forEach { it.candidates.remove(key) }
        val waiting = handoffWaits.filter { it.other == key }
        if (waiting.isNotEmpty()) {
            devices[key]?.handoffTaken = false
            handoffWaits.removeAll(waiting)
        }
    }

    private fun linkOne(from: Dev, to: Dev, reason: Reason, now: Long) {
        val list = notes.getOrPut(from.key) { ArrayList() }
        if (list.any { it.otherKey == to.key }) return
        if (list.size >= NOTE_CAP) return
        list.add(Note(to.key, to.mac, reason))
        val report = when (reason) {
            Reason.HANDOFF, Reason.SAME_HANDOFF, Reason.ROTATED -> true
            Reason.EARLIER -> !from.findmy
            Reason.SIGNAL -> false
        }
        val carry = reason == Reason.EARLIER && from.findmy && to.findmy && onlyFindMy(from, to, now)
        if (!report && !carry) return
        fresh.add(
            Settled(
                key = from.key,
                mac = from.mac,
                otherKey = to.key,
                otherMac = to.mac,
                reason = reason,
                at = now,
                report = report,
                carry = carry,
            ),
        )
    }

    /** Another Find My heard in this window leaves the separated clock on the address. */
    private fun onlyFindMy(from: Dev, to: Dev, now: Long): Boolean {
        for (other in devices.values) {
            if (other.key == from.key || other.key == to.key) continue
            if (!other.findmy) continue
            if (now - other.lastSeen <= FIND_MY_HEARD_MS) return false
        }
        return true
    }

    private fun linkBoth(a: Dev, b: Dev, reason: Reason, now: Long) {
        linkOne(a, b, reason, now)
        linkOne(b, a, reason, now)
    }

    private fun linkGroup(members: List<Dev>, now: Long) {
        for (dev in members) {
            for (other in members) {
                if (other.key == dev.key) continue
                linkOne(dev, other, Reason.ROTATED, now)
            }
        }
    }

    private fun sameMoment(quiet: List<Dev>): Boolean {
        val latest = quiet.maxOf { it.lastSeen }
        val earliest = quiet.minOf { it.lastSeen }
        if (latest - earliest > COROTATION_WINDOW_MS) return false
        return rssiSpan(quiet) <= SIGNAL_DB
    }

    private fun closer(dev: Dev, quiet: List<Dev>): Dev? {
        val here = average(dev) ?: return null
        var best: Dev? = null
        var bestGap = Int.MAX_VALUE
        for (other in quiet) {
            val there = average(other) ?: return null
            val gap = kotlin.math.abs(here - there)
            if (gap < bestGap) {
                bestGap = gap
                best = other
            }
        }
        val pick = best ?: return null
        if (bestGap > SIGNAL_DB) return null
        for (other in quiet) {
            if (other.key == pick.key) continue
            val there = average(other) ?: return null
            if (bestGap + CLOSER_DB > kotlin.math.abs(here - there)) return null
        }
        return pick
    }

    private fun withinDb(a: Dev, b: Dev, db: Int): Boolean {
        val left = average(a) ?: return false
        val right = average(b) ?: return false
        return kotlin.math.abs(left - right) <= db
    }

    private fun average(dev: Dev): Int? {
        if (dev.rssi.isEmpty()) return null
        var sum = 0
        for (sample in dev.rssi) sum += sample.rssi
        return sum / dev.rssi.size
    }

    private fun rssiSpan(devs: List<Dev>): Int {
        val values = devs.mapNotNull { average(it) }
        if (values.size != devs.size) return Int.MAX_VALUE
        return values.max() - values.min()
    }

    private fun trim(now: Long) {
        if (devices.size <= DEVICE_CAP) return
        val drop = devices.values
            .filter { now - it.lastSeen > COROTATION_MAX_MS && notes[it.key].isNullOrEmpty() }
            .sortedBy { it.lastSeen }
            .take(devices.size - DEVICE_CAP)
        for (dev in drop) devices.remove(dev.key)
    }

    private class Dev(
        val key: String,
        var mac: String,
        var firstSeen: Long,
    ) {
        var lastSeen: Long = firstSeen
        var payload: ByteArray? = null
        var payloadSince: Long = 0
        var findmy: Boolean = false
        var structure: String? = null
        var structureSince: Long = 0
        var handoffSeq: Int? = null
        var handoffAt: Long = 0
        var firstHandoffAt: Long = 0
        var handoffTaken: Boolean = false
        val rssi = ArrayDeque<Sample>()
    }

    private data class Sample(val at: Long, val rssi: Int)
    private data class PayloadWait(
        val key: String,
        val payload: ByteArray,
        val since: Long,
        val findmy: Boolean,
        val candidates: MutableList<String>,
    )
    private data class HandoffWait(val key: String, val seq: Int, val at: Long, val other: String)
    private data class Concurrent(val a: String, val b: String, val seq: Int, val at: Long)
    private data class Wave(val keys: List<String>, val started: Long, val structure: String)
    private data class Rotation(
        val id: String,
        val oldKeys: List<String>,
        val newKeys: List<String>,
        val quietAt: Long,
        var confirmed: Boolean = false,
    )

    private class Parsed(
        val payload: ByteArray?,
        val findmy: Boolean,
        val structure: String?,
        val handoffSeq: Int?,
    )

    companion object {
        const val QUIET_WITHIN_MS = 15_000L
        const val SETTLE_MS = 30_000L
        const val HANDOFF_COUNTER_MS = 120_000L
        const val HANDOFF_STEP = 4
        const val CONCURRENT_WINDOW_MS = 2_000L
        const val CONCURRENT_HOLD_MS = 5_000L
        const val COROTATION_WINDOW_MS = 1_000L
        const val COROTATION_MAX_MS = 45L * 60L * 1000L
        /** A second Find My heard inside this window blocks the separated-clock carry. */
        const val FIND_MY_HEARD_MS = 15L * 60L * 1000L
        const val SIGNAL_DB = 8
        const val CLOSER_DB = 4
        private const val RSSI_WINDOW_MS = 5_000L
        private const val DEVICE_CAP = 512
        private const val NOTE_CAP = 8
        private const val MIN_PAYLOAD = 8

        fun forward(previous: Int, next: Int): Int = (next - previous) and 0xFFFF

        /** Primary line for the list. The radio page lists every note. */
        fun primary(notes: List<Note>): Note? {
            if (notes.isEmpty()) return null
            return notes.firstOrNull {
                it.reason == Reason.EARLIER || it.reason == Reason.SIGNAL || it.reason == Reason.HANDOFF
            } ?: notes.first()
        }

        fun line(note: Note, demoMode: Boolean): String {
            val key = when (note.reason) {
                Reason.EARLIER -> "related.earlier"
                Reason.SIGNAL -> "related.signal"
                Reason.HANDOFF -> "related.handoff"
                Reason.SAME_HANDOFF -> "related.same.handoff"
                Reason.ROTATED -> "related.rotated"
            }
            val raw = LanguageText.text(key, mapOf("mac" to note.otherMac))
            return MacUtil.redactMacIn(raw, note.otherMac, demoMode)
        }

        private fun parse(raw: ByteArray): Parsed {
            val payload = ArrayList<Byte>()
            val structure = ArrayList<Byte>()
            var anchored = false
            var findmy = false
            var handoff: Int? = null
            var i = 0
            while (i < raw.size) {
                val len = raw[i].toInt() and 0xFF
                if (len == 0 || i + 1 + len > raw.size) break
                val type = raw[i + 1].toInt() and 0xFF
                val data = raw.copyOfRange(i + 2, i + 1 + len)
                i += 1 + len
                if (type == 0x01 || type == 0x0A) continue
                payload.add(type.toByte())
                payload.add(data.size.toByte())
                structure.add(type.toByte())
                structure.add(data.size.toByte())
                if (type == 0xFF && data.size >= 2) {
                    val company = (data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)
                    if (company == 0x004C && isFindMy(data)) {
                        findmy = true
                        val keep = minOf(5, data.size)
                        for (b in 0 until keep) payload.add(data[b])
                        // The key changes with the address, and every tag of this kind
                        // shares the bytes that remain. That is not a rotation set.
                        structure.clear()
                        anchored = false
                        continue
                    }
                    if (company == 0x004C) {
                        handoff = handoff ?: handoffSeq(data)
                        appendContinuityShape(data, structure)
                        anchored = true
                    } else if (data.size >= 2) {
                        anchored = true
                        structure.add(data[0])
                        structure.add(data[1])
                    }
                    for (b in data) payload.add(b)
                    continue
                }
                when (type) {
                    0x02, 0x03, 0x04, 0x05, 0x06, 0x07 -> {
                        if (data.isNotEmpty()) anchored = true
                        for (b in data) {
                            payload.add(b)
                            structure.add(b)
                        }
                    }
                    0x08, 0x09, 0x19 -> for (b in data) {
                        payload.add(b)
                        structure.add(b)
                    }
                    0x16 -> {
                        val keep = minOf(2, data.size)
                        if (keep >= 2) anchored = true
                        for (b in data) payload.add(b)
                        for (b in 0 until keep) structure.add(data[b])
                    }
                    0x20 -> {
                        val keep = minOf(4, data.size)
                        if (keep >= 4) anchored = true
                        for (b in data) payload.add(b)
                        for (b in 0 until keep) structure.add(data[b])
                    }
                    0x21 -> {
                        val keep = minOf(16, data.size)
                        if (keep >= 16) anchored = true
                        for (b in data) payload.add(b)
                        for (b in 0 until keep) structure.add(data[b])
                    }
                    else -> for (b in data) payload.add(b)
                }
            }
            val payloadBytes = if (findmy || payload.size >= MIN_PAYLOAD) payload.toByteArray() else null
            val structureText = if (anchored) structure.toByteArray().toHex() else null
            return Parsed(payloadBytes, findmy, structureText, handoff)
        }

        private fun isFindMy(data: ByteArray): Boolean {
            var off = 2
            while (off + 2 <= data.size) {
                val type = data[off].toInt() and 0xFF
                val len = data[off + 1].toInt() and 0xFF
                if (type == 0x12 && len >= 1 && off + 2 + len <= data.size) return true
                if (len == 0 || off + 2 + len > data.size) break
                off += 2 + len
            }
            return false
        }

        private fun handoffSeq(data: ByteArray): Int? {
            var off = 2
            while (off + 2 <= data.size) {
                val type = data[off].toInt() and 0xFF
                val len = data[off + 1].toInt() and 0xFF
                if (len == 0 || off + 2 + len > data.size) break
                if (type == 0x0C && len >= 3) {
                    val value = off + 2
                    val lo = data[value + 1].toInt() and 0xFF
                    val hi = data[value + 2].toInt() and 0xFF
                    return lo or (hi shl 8)
                }
                off += 2 + len
            }
            return null
        }

        private fun appendContinuityShape(data: ByteArray, structure: ArrayList<Byte>) {
            structure.add(data[0])
            structure.add(data[1])
            var off = 2
            while (off + 2 <= data.size) {
                val len = data[off + 1].toInt() and 0xFF
                structure.add(data[off])
                structure.add(data[off + 1])
                if (len == 0 || off + 2 + len > data.size) break
                off += 2 + len
            }
        }

        private fun decodeHex(hex: String): ByteArray {
            val clean = hex.filter { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
            if (clean.length < 2) return ByteArray(0)
            val even = if (clean.length % 2 == 0) clean else clean.dropLast(1)
            return ByteArray(even.length / 2) { i ->
                even.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }

        private fun ByteArray.toHex(): String {
            val out = CharArray(size * 2)
            val digits = "0123456789ABCDEF"
            for (i in indices) {
                val v = this[i].toInt() and 0xFF
                out[i * 2] = digits[v ushr 4]
                out[i * 2 + 1] = digits[v and 0x0F]
            }
            return String(out)
        }
    }
}
