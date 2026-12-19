package app.fieldwatch.domain

/**
 * Owner claim on the advertisement stored for this radio.
 * The list chip and the Filters switches both use this read.
 * Find Hub normal mode is not a claim. A phone that also sends Continuity is not a Find My claim.
 * The separated-tag warning reads the current packet. Find My uses these same lengths.
 */
enum class OwnerClaim { NEAR, AWAY }

object OwnerStatus {
    fun claims(device: Sighting): Set<OwnerClaim> {
        if (device.kind != RadioKind.BLE) return emptySet()
        val out = LinkedHashSet<OwnerClaim>()
        smartTag(device)?.let { out += it }
        dult(device)?.let { out += it }
        findHub(device)?.let { out += it }
        val findMy = findMy(device)
        if (findMy.away) out += OwnerClaim.AWAY
        if (findMy.seen || findMy.shortForm) out += OwnerClaim.NEAR
        return out
    }

    /** Find My words for the live row. DULT, Find Hub, and SmartTag already have their own chips. */
    fun findMyChips(device: Sighting): List<LiveDecodeChip> {
        val type = FindMyType.read(device)
        val chips = ArrayList<LiveDecodeChip>(4)
        FindMyType.chip(type)?.let { chips += it }
        if (applePhone(device)) return chips
        val read = findMy(device)
        if (!read.away && !read.seen && !read.shortForm) return chips
        val awayEmphasis = type !is FindMyType.Read.Known || type.kind != FindMyType.Kind.APPLE
        if (read.away) {
            chips += LiveDecodeChip(
                "Owner not seen in the current key window",
                emphasis = awayEmphasis,
            )
        }
        if (read.seen) {
            chips += LiveDecodeChip("Owner seen recently", emphasis = false)
        }
        if (read.shortForm) {
            chips += LiveDecodeChip(
                "Often near owner",
                emphasis = false,
                note = "This is not certain.",
            )
        }
        return chips
    }

    private fun smartTag(device: Sighting): OwnerClaim? {
        val read = SmartTag.read(device) ?: return null
        return when {
            read.separated -> OwnerClaim.AWAY
            read.state != null -> OwnerClaim.NEAR
            else -> null
        }
    }

    private fun dult(device: Sighting): OwnerClaim? {
        for (rec in device.facts.serviceData) {
            if (uuidShort(rec.uuid) != "FCB2") continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            if (bytes.size < 2) continue
            return if (bytes[1].toInt() and 0x01 == 0) OwnerClaim.AWAY else OwnerClaim.NEAR
        }
        return null
    }

    /** Frame 0x41 is separated. Frame 0x40 does not say the tag is with its owner. */
    private fun findHub(device: Sighting): OwnerClaim? {
        for (rec in device.facts.serviceData) {
            if (uuidShort(rec.uuid) != "FEAA") continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            if (bytes.isEmpty()) continue
            if (bytes[0].toInt() and 0xFF == 0x41) return OwnerClaim.AWAY
        }
        return null
    }

    private data class FindMyRead(val away: Boolean, val seen: Boolean, val shortForm: Boolean)

    private fun findMy(device: Sighting): FindMyRead {
        if (applePhone(device)) return FindMyRead(false, false, false)
        var away = false
        var seen = false
        var shortForm = false
        for (rec in mfgRecords(device)) {
            if (rec.companyId != 0x004C) continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            for (tlv in appleTlvs(bytes)) {
                if (tlv.type != 0x12) continue
                val data = tlv.data
                if (data.isEmpty()) continue
                when (data.size) {
                    0x02 -> shortForm = true
                    else -> if (data[0].toInt() and 0x04 != 0) seen = true else away = true
                }
            }
        }
        return FindMyRead(away, seen, shortForm)
    }

    /** Continuity on this radio is the phone locating itself, unless the name or FD44 says accessory. */
    private fun applePhone(device: Sighting): Boolean {
        if (device.name.contains("AirTag", ignoreCase = true)) return false
        if (hasFd44(device)) return false
        if ("fleet-apple-device" in device.fleetIds || "fleet-apple-audio" in device.fleetIds) return true
        for (rec in mfgRecords(device)) {
            if (rec.companyId != 0x004C) continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            if (appleTlvs(bytes).any { it.type in CONTINUITY }) return true
        }
        return false
    }

    private fun hasFd44(device: Sighting): Boolean =
        device.serviceUuids.any { uuidShort(it) == "FD44" } ||
            device.facts.serviceData.any { uuidShort(it.uuid) == "FD44" }

    private fun mfgRecords(device: Sighting): List<MfgRecord> =
        device.facts.mfgRecords.ifEmpty {
            device.manufacturerId?.let { listOf(MfgRecord(it, device.manufacturerDataHex)) } ?: emptyList()
        }

    private data class Tlv(val type: Int, val data: ByteArray)

    private fun appleTlvs(bytes: ByteArray): List<Tlv> {
        val out = ArrayList<Tlv>(3)
        var i = 0
        while (i + 2 <= bytes.size) {
            val type = bytes[i].toInt() and 0xFF
            val len = bytes[i + 1].toInt() and 0xFF
            if (len <= 0 || i + 2 + len > bytes.size) break
            out += Tlv(type, bytes.copyOfRange(i + 2, i + 2 + len))
            i += 2 + len
        }
        return out
    }

    private fun uuidShort(uuid: String): String {
        val hex = uuid.filter { it.isLetterOrDigit() }.uppercase()
        return when {
            hex.length == 4 -> hex
            hex.length == 32 && hex.startsWith("0000") -> hex.substring(4, 8)
            else -> hex
        }
    }

    private fun hexBytes(hex: String): ByteArray? {
        val clean = hex.filter { it.isLetterOrDigit() }
        if (clean.isEmpty() || clean.length % 2 != 0) return null
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private val CONTINUITY = setOf(
        0x05, 0x07, 0x08, 0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F, 0x10,
    )
}

/**
 * Device type in Find My status bits 5-4. Length 0x19 and 0x02 only.
 * A home-made tag can send any value. The chip is the claim, not proof.
 */
object FindMyType {
    enum class Kind { APPLE, AIRTAG, ACCESSORY, AIRPODS }

    sealed class Read {
        data object Absent : Read()
        data object NotRead : Read()
        data class Known(val kind: Kind, val status: Int) : Read()
    }

    fun read(device: Sighting): Read {
        if (device.kind != RadioKind.BLE) return Read.Absent
        return read(recordsOf(device))
    }

    fun read(records: List<MfgRecord>): Read {
        var saw = false
        var kind: Kind? = null
        var status = 0
        var conflict = false
        for (rec in records) {
            if (rec.companyId != 0x004C) continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            for (tlv in appleTlvs(bytes)) {
                if (tlv.type != 0x12) continue
                saw = true
                val data = tlv.data
                if (data.size != 0x19 && data.size != 0x02) continue
                val nextStatus = data[0].toInt() and 0xFF
                val next = kindOf((nextStatus shr 4) and 0x03)
                if (kind == null) {
                    kind = next
                    status = nextStatus
                } else if (kind != next) {
                    conflict = true
                }
            }
        }
        val found = kind
        return when {
            !saw -> Read.Absent
            conflict || found == null -> Read.NotRead
            else -> Read.Known(found, status)
        }
    }

    fun hidesAppleDevice(device: Sighting): Boolean {
        val read = read(device)
        return read is Read.Known && read.kind == Kind.APPLE
    }

    /** Chip text for a warning. Blank when the type was not read. */
    fun warningLabel(records: List<MfgRecord>): String = when (val read = read(records)) {
        is Read.Known -> label(read.kind)
        else -> ""
    }

    fun warningLabel(device: Sighting): String = when (val read = read(device)) {
        is Read.Known -> label(read.kind)
        else -> ""
    }

    fun chip(read: Read): LiveDecodeChip? = when (read) {
        Read.Absent -> null
        Read.NotRead -> LiveDecodeChip(NOT_READ, emphasis = false, note = NOT_READ_NOTE)
        is Read.Known -> LiveDecodeChip(label(read.kind), emphasis = false, note = note(read.kind))
    }

    /** First line of the Find My detail field. Null when the payload has no status byte. */
    fun detailLine(data: ByteArray): String? {
        if (data.isEmpty()) return null
        if (data.size != 0x19 && data.size != 0x02) return "Find My type: not read"
        val status = data[0].toInt() and 0xFF
        val kind = kindOf((status shr 4) and 0x03)
        return "Find My type: ${label(kind)} (status byte 0x${"%02X".format(status)})"
    }

    fun label(kind: Kind): String = when (kind) {
        Kind.APPLE -> "Apple device locating itself"
        Kind.AIRTAG -> "AirTag"
        Kind.ACCESSORY -> "Find My accessory"
        Kind.AIRPODS -> "AirPods"
    }

    private fun note(kind: Kind): String = when (kind) {
        Kind.APPLE -> "An iPhone, iPad or Mac sends this. A home-made tag can send it too."
        Kind.AIRTAG -> "The first-generation AirTag value. A home-made tag can send it too."
        Kind.ACCESSORY ->
            "Licensed third-party tags send this. A second-generation AirTag may too. A home-made tag can send it too."
        Kind.AIRPODS -> "The AirPods value. A home-made tag can send it too."
    }

    private fun kindOf(type: Int): Kind = when (type) {
        1 -> Kind.AIRTAG
        2 -> Kind.ACCESSORY
        3 -> Kind.AIRPODS
        else -> Kind.APPLE
    }

    private fun recordsOf(device: Sighting): List<MfgRecord> =
        device.facts.mfgRecords.ifEmpty {
            device.manufacturerId?.let { listOf(MfgRecord(it, device.manufacturerDataHex)) } ?: emptyList()
        }

    private data class Tlv(val type: Int, val data: ByteArray)

    private fun appleTlvs(bytes: ByteArray): List<Tlv> {
        val out = ArrayList<Tlv>(3)
        var i = 0
        while (i + 2 <= bytes.size) {
            val type = bytes[i].toInt() and 0xFF
            val len = bytes[i + 1].toInt() and 0xFF
            if (len <= 0 || i + 2 + len > bytes.size) break
            out += Tlv(type, bytes.copyOfRange(i + 2, i + 2 + len))
            i += 2 + len
        }
        return out
    }

    private fun hexBytes(hex: String): ByteArray? {
        val clean = hex.filter { it.isLetterOrDigit() }
        if (clean.isEmpty() || clean.length % 2 != 0) return null
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private const val NOT_READ = "Find My, type not read"
    private const val NOT_READ_NOTE = "The type bits are missing or do not agree."
}
