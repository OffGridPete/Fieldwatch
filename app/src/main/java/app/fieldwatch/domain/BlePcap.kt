package app.fieldwatch.domain

import java.io.ByteArrayOutputStream

/**
 * One BLE scan callback, kept for the advertisement file.
 * [bytes] is the ScanRecord, capped at [BlePcap.MAX_AD_BYTES]. Empty is still a hear.
 * [primaryPhy] and [secondaryPhy] are the Android values: 0 unused, 1 LE 1M, 2 LE 2M, 3 LE Coded.
 */
data class BleAdvert(
    val at: Long,
    val mac: String,
    val rssi: Int,
    val connectable: Boolean,
    val legacy: Boolean,
    val primaryPhy: Int,
    val secondaryPhy: Int,
    val addressType: String?,
    val localBit: Boolean,
    val bytes: ByteArray,
)

enum class BlePcapWindow { LAST_15, LAST_HOUR, SESSION }

/** A written pcap, or a refusal that must not become a file. */
sealed class BlePcapOutcome {
    class Ready(
        val bytes: ByteArray,
        val sitTrimmed: Boolean,
        val truncated: Boolean,
        val ringShort: Boolean,
    ) : BlePcapOutcome()

    class Refused(val why: String) : BlePcapOutcome()
}

/** Classic pcap of Android BLE scan results. Not every packet on the air. */
object BlePcap {
    const val MAX_AD_BYTES = 512
    const val BYTE_CAP = 32L * 1024 * 1024
    const val RING_AGE_MS = 60L * 60 * 1000L
    const val EXPORT_CAP = BYTE_CAP
    const val MARK_TRIMMED = 1
    const val MARK_TRUNCATED = 2
    const val MARK_SHORT = 4

    const val NEED_SIT = "export.ble.pcap.need.sit"
    const val EMPTY = "export.ble.pcap.empty"
    const val RING_SHORT = "export.ble.pcap.ring.short"

    data class Written(val bytes: ByteArray, val truncated: Boolean, val packets: Int)

    /**
     * [privacyOn] does not change the bytes. Privacy mode masks the screen.
     * The file stays full, same as the other sit and log exports.
     */
    fun write(
        ads: List<BleAdvert>,
        limitBytes: Long = Long.MAX_VALUE,
        privacyOn: Boolean = false,
    ): Written {
        val rows = if (privacyOn) ads else ads
        val out = Out()
        writeGlobal(out)
        var packets = 0
        var truncated = false
        for (ad in rows) {
            val body = packet(ad) ?: continue
            val need = 16 + body.size
            if (out.size + need > limitBytes) {
                truncated = true
                break
            }
            val sec = ad.at / 1000L
            val usec = (ad.at % 1000L) * 1000L
            out.u32(sec)
            out.u32(usec)
            out.u32(body.size.toLong())
            out.u32(body.size.toLong())
            out.bytes(body)
            packets++
        }
        return Written(out.toByteArray(), truncated, packets)
    }

    fun logName(stamp: String): String = "fieldwatch-log-ble-$stamp.pcap"

    /** Sentences for a file that was written. Null when nothing was left out. */
    fun notice(ready: BlePcapOutcome.Ready): String? {
        val parts = ArrayList<String>(3)
        if (ready.sitTrimmed) parts += LanguageText.text("export.ble.pcap.trimmed")
        if (ready.truncated) parts += LanguageText.text("export.ble.pcap.truncated")
        if (ready.ringShort) parts += LanguageText.text("export.ble.pcap.ring.short")
        return parts.joinToString(" ").ifBlank { null }
    }

    /** Start of the window. Null means this session has not started. */
    fun windowStart(window: BlePcapWindow, now: Long, sessionAt: Long?): Long? = when (window) {
        BlePcapWindow.LAST_15 -> now - DebriefPrompt.WINDOW_MS
        BlePcapWindow.LAST_HOUR -> now - RING_AGE_MS
        BlePcapWindow.SESSION -> sessionAt
    }

    data class Diag(
        val ringCount: Int = 0,
        val ringBytes: Long = 0L,
        val oldestAt: Long? = null,
        val open: Boolean = false,
        val openCount: Int = 0,
        val openBytes: Long = 0L,
        val openTrimmed: Boolean = false,
        val lastExportAt: Long? = null,
        val lastExportMarks: Int = 0,
        val sessionAt: Long? = null,
    )

    data class DiagText(val rows: List<Pair<String, String>>, val notes: List<String>)

    fun diagRows(diag: Diag, sdk: Int, now: Long): DiagText {
        val rows = listOf(
            LanguageText.text("diag.ble.kept") to ringValue(diag, now),
            LanguageText.text("diag.ble.sit") to sitValue(diag),
            LanguageText.text("diag.ble.last") to lastValue(diag, now),
        )
        val notes = ArrayList<String>(6)
        notes += LanguageText.text("diag.ble.air")
        notes += LanguageText.text("diag.ble.channel")
        notes += LanguageText.text("diag.ble.crc")
        notes += LanguageText.text("diag.ble.pdu")
        if (sdk < 35) notes += LanguageText.text("diag.ble.txadd")
        notes += LanguageText.text("diag.ble.session")
        return DiagText(rows, notes)
    }

    private fun ringValue(diag: Diag, now: Long): String {
        val oldest = diag.oldestAt ?: return LanguageText.text("diag.ble.none")
        if (diag.ringCount == 0) return LanguageText.text("diag.ble.none")
        return "${diag.ringCount} · ${bytesText(diag.ringBytes)} · ${ageText(now - oldest)}"
    }

    private fun sitValue(diag: Diag): String {
        if (!diag.open) return LanguageText.text("diag.ble.sit.none")
        val base = "${diag.openCount} · ${bytesText(diag.openBytes)}"
        return if (diag.openTrimmed) {
            base + " · " + LanguageText.text("export.ble.pcap.trimmed")
        } else {
            base
        }
    }

    private fun lastValue(diag: Diag, now: Long): String {
        val at = diag.lastExportAt ?: return LanguageText.text("diag.ble.last.none")
        val extra = ArrayList<String>(3)
        if (diag.lastExportMarks and MARK_TRIMMED != 0) extra += LanguageText.text("export.ble.pcap.trimmed")
        if (diag.lastExportMarks and MARK_TRUNCATED != 0) extra += LanguageText.text("export.ble.pcap.truncated")
        if (diag.lastExportMarks and MARK_SHORT != 0) extra += LanguageText.text("export.ble.pcap.ring.short")
        val age = ageText(now - at)
        return if (extra.isEmpty()) age else age + " · " + extra.joinToString(" ")
    }

    private fun bytesText(n: Long): String = if (n < 1024L) "$n B" else "${n / 1024L} KB"

    private fun ageText(ageMs: Long): String {
        if (ageMs < 0L) return LanguageText.text("diag.none")
        val sec = (ageMs / 1000L).toInt()
        return if (sec < 60) {
            LanguageText.text("diag.seconds.ago", mapOf("n" to sec.toString()))
        } else {
            LanguageText.text("diag.minutes.ago", mapOf("n" to (sec / 60).toString()))
        }
    }

    private fun writeGlobal(out: Out) {
        out.u32(0xA1B2C3D4L)
        out.u16(2)
        out.u16(4)
        out.u32(0)
        out.u32(0)
        out.u32(1024)
        out.u32(256)
    }

    private fun packet(ad: BleAdvert): ByteArray? {
        val addr = macOnAir(ad.mac) ?: return null
        val extended = !ad.legacy || ad.bytes.size > 31
        val tx = txAdd(ad)
        val pdu = if (extended) extendedPdu(ad, addr, tx) else legacyPdu(ad, addr, tx)
        val phy = if (!extended) {
            ad.primaryPhy
        } else if (ad.secondaryPhy != 0) {
            ad.secondaryPhy
        } else {
            ad.primaryPhy
        }
        var flags = 0x0001 or 0x0002 or phyBits(phy)
        if (extended) flags = flags or 0x0080
        val out = Out()
        out.u8(0)
        out.u8(ad.rssi.coerceIn(-128, 127))
        out.u8(0)
        out.u8(0)
        out.u32(0)
        out.u16(flags)
        out.bytes(byteArrayOf(0xD6.toByte(), 0xBE.toByte(), 0x89.toByte(), 0x8E.toByte()))
        out.bytes(pdu)
        out.u8(0)
        out.u8(0)
        out.u8(0)
        return out.toByteArray()
    }

    private fun legacyPdu(ad: BleAdvert, addr: ByteArray, tx: Boolean): ByteArray {
        val type = if (ad.connectable) 0 else 2
        val hdr = type or (if (tx) 0x40 else 0)
        val len = 6 + ad.bytes.size
        val out = ByteArray(2 + len)
        out[0] = hdr.toByte()
        out[1] = len.toByte()
        addr.copyInto(out, 2)
        ad.bytes.copyInto(out, 8)
        return out
    }

    private fun extendedPdu(ad: BleAdvert, addr: ByteArray, tx: Boolean): ByteArray {
        val first = 7 or (if (ad.connectable) 0x40 else 0)
        val lenByte = (8 + ad.bytes.size).coerceAtMost(255)
        val hdr = 0x07 or (if (tx) 0x40 else 0)
        val out = ByteArray(2 + 8 + ad.bytes.size)
        out[0] = hdr.toByte()
        out[1] = lenByte.toByte()
        out[2] = first.toByte()
        out[3] = 0x01
        addr.copyInto(out, 4)
        ad.bytes.copyInto(out, 10)
        return out
    }

    /** Random is 1. Public is 0. Anything else follows the local bit, not a public address. */
    internal fun txAdd(ad: BleAdvert): Boolean = when (ad.addressType) {
        "Random" -> true
        "Public" -> false
        else -> ad.localBit
    }

    private fun phyBits(androidPhy: Int): Int = when (androidPhy) {
        2 -> 0x4000
        3 -> 0x8000
        else -> 0
    }

    internal fun macOnAir(mac: String): ByteArray? {
        val parts = mac.split(':')
        if (parts.size != 6) return null
        val out = ByteArray(6)
        for (i in 0 until 6) {
            val text = parts[i]
            if (text.length != 2) return null
            val value = text.toIntOrNull(16) ?: return null
            if (value !in 0..255) return null
            out[5 - i] = value.toByte()
        }
        return out
    }

    internal fun localBit(mac: String): Boolean {
        val first = mac.substringBefore(':')
        val value = first.toIntOrNull(16) ?: return false
        return value and 0x02 != 0
    }

    private class Out {
        private val buf = ByteArrayOutputStream()
        val size: Int get() = buf.size()
        fun u8(v: Int) { buf.write(v and 0xFF) }
        fun u16(v: Int) { u8(v); u8(v shr 8) }
        fun u32(v: Long) {
            u16((v and 0xFFFFL).toInt())
            u16(((v shr 16) and 0xFFFFL).toInt())
        }
        fun bytes(b: ByteArray) { buf.write(b) }
        fun toByteArray(): ByteArray = buf.toByteArray()
    }
}

/** On-disk records for the ring and the sit file. A torn tail is dropped. */
object BleAdvertFile {
    fun capped(ad: BleAdvert): BleAdvert {
        if (ad.bytes.size <= BlePcap.MAX_AD_BYTES) return ad
        return ad.copy(bytes = ad.bytes.copyOf(BlePcap.MAX_AD_BYTES))
    }

    fun size(ad: BleAdvert): Int {
        val mac = ad.mac.toByteArray(Charsets.UTF_8).size
        val type = ad.addressType?.toByteArray(Charsets.UTF_8)?.size ?: 0
        return 2 + mac + 8 + 4 + 1 + 1 + 1 + 1 + type + 2 + ad.bytes.size
    }

    fun encode(ad: BleAdvert): ByteArray {
        val mac = ad.mac.toByteArray(Charsets.UTF_8)
        val type = ad.addressType?.toByteArray(Charsets.UTF_8)
        val out = ByteArray(size(ad))
        var i = 0
        fun u8(v: Int) { out[i++] = (v and 0xFF).toByte() }
        fun u16(v: Int) { u8(v); u8(v shr 8) }
        fun i32(v: Int) { u16(v and 0xFFFF); u16((v ushr 16) and 0xFFFF) }
        fun i64(v: Long) {
            i32((v and 0xFFFFFFFFL).toInt())
            i32(((v ushr 32) and 0xFFFFFFFFL).toInt())
        }
        u16(mac.size)
        mac.copyInto(out, i)
        i += mac.size
        i64(ad.at)
        i32(ad.rssi)
        var flags = 0
        if (ad.connectable) flags = flags or 1
        if (ad.legacy) flags = flags or 2
        if (ad.localBit) flags = flags or 4
        u8(flags)
        u8(ad.primaryPhy)
        u8(ad.secondaryPhy)
        u8(type?.size ?: 0)
        if (type != null) {
            type.copyInto(out, i)
            i += type.size
        }
        u16(ad.bytes.size)
        ad.bytes.copyInto(out, i)
        return out
    }

    fun decodeAll(raw: ByteArray): List<BleAdvert> {
        val out = ArrayList<BleAdvert>()
        var i = 0
        while (i < raw.size) {
            val next = decodeOne(raw, i) ?: break
            out += next.first
            i = next.second
        }
        return out
    }

    fun encodeSit(ads: List<BleAdvert>, trimmed: Boolean): ByteArray {
        val body = ByteArrayOutputStream()
        body.write(1)
        body.write(if (trimmed) 1 else 0)
        for (ad in ads) body.write(encode(ad))
        return body.toByteArray()
    }

    /** Null when the file is not a sit advert file. */
    fun decodeSit(raw: ByteArray): Pair<List<BleAdvert>, Boolean>? {
        if (raw.size < 2 || raw[0].toInt() != 1) return null
        val trimmed = raw[1].toInt() != 0
        return decodeAll(raw.copyOfRange(2, raw.size)) to trimmed
    }

    private fun decodeOne(raw: ByteArray, start: Int): Pair<BleAdvert, Int>? {
        var i = start
        fun need(n: Int): Boolean = i + n <= raw.size
        if (!need(2)) return null
        val macLen = u16(raw, i)
        i += 2
        if (macLen < 0 || !need(macLen)) return null
        val mac = raw.copyOfRange(i, i + macLen).toString(Charsets.UTF_8)
        i += macLen
        if (!need(8 + 4 + 4)) return null
        val at = i64(raw, i)
        i += 8
        val rssi = i32(raw, i)
        i += 4
        val flags = raw[i].toInt() and 0xFF
        val primary = raw[i + 1].toInt() and 0xFF
        val secondary = raw[i + 2].toInt() and 0xFF
        val typeLen = raw[i + 3].toInt() and 0xFF
        i += 4
        if (!need(typeLen)) return null
        val type = if (typeLen == 0) null else raw.copyOfRange(i, i + typeLen).toString(Charsets.UTF_8)
        i += typeLen
        if (!need(2)) return null
        val payloadLen = u16(raw, i)
        i += 2
        if (payloadLen < 0 || !need(payloadLen)) return null
        val bytes = raw.copyOfRange(i, i + payloadLen)
        i += payloadLen
        val ad = BleAdvert(
            at = at,
            mac = mac,
            rssi = rssi,
            connectable = flags and 1 != 0,
            legacy = flags and 2 != 0,
            primaryPhy = primary,
            secondaryPhy = secondary,
            addressType = type,
            localBit = flags and 4 != 0,
            bytes = bytes,
        )
        return ad to i
    }

    private fun u16(raw: ByteArray, i: Int): Int =
        (raw[i].toInt() and 0xFF) or ((raw[i + 1].toInt() and 0xFF) shl 8)

    private fun i32(raw: ByteArray, i: Int): Int =
        u16(raw, i) or (u16(raw, i + 2) shl 16)

    private fun i64(raw: ByteArray, i: Int): Long {
        val lo = i32(raw, i).toLong() and 0xFFFFFFFFL
        val hi = i32(raw, i + 4).toLong() and 0xFFFFFFFFL
        return lo or (hi shl 32)
    }
}
