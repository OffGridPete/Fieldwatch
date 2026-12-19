package app.fieldwatch.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Readings Kismet names and Fieldwatch shows on the radio page.
 * Live chips are only the short facts worth seeing without opening the radio.
 */
object AdvertisedRead {
    private const val MIN_C = -200.0
    private const val MAX_C = 200.0
    private const val MAX_MV = 20_000

    fun xiaomi(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size < 2) return emptyList()
        val model = if (bytes.size >= 4) XiaomiModels.name(u16le(bytes, 2)) else null
        val fc = u16le(bytes, 0)
        if (fc and 0x0008 != 0) {
            val out = ArrayList<AdvPayloadDecoder.Field>(2)
            if (model != null) out += AdvPayloadDecoder.Field("Model", model)
            out += AdvPayloadDecoder.Field("Xiaomi", "Encrypted. The reading is not shown.")
            return out
        }
        if (fc and 0x0080 != 0 || (fc ushr 12) < 2 || fc and 0x0040 == 0 || bytes.size < 5) {
            return model?.let { listOf(AdvPayloadDecoder.Field("Model", it)) } ?: emptyList()
        }
        var i = 5
        if (fc and 0x0010 != 0) {
            if (i + 6 > bytes.size) return emptyList()
            i += 6
        }
        if (fc and 0x0020 != 0) {
            if (i >= bytes.size) return emptyList()
            val cap = u8(bytes, i)
            i += 1
            if (cap and 0x20 != 0) {
                if (i >= bytes.size) return emptyList()
                i += 1
            }
        }
        var temp: Double? = null
        var humidity: Double? = null
        while (i + 3 <= bytes.size) {
            val id = u16le(bytes, i)
            val len = u8(bytes, i + 2)
            if (i + 3 + len > bytes.size) break
            val at = i + 3
            if (id == 0x1004 && len == 2 && temp == null) {
                temp = acceptTemp(s16le(bytes, at) / 10.0)
            } else if (id == 0x1006 && len == 2 && humidity == null) {
                humidity = acceptHumidity(u16le(bytes, at) / 10.0)
            } else if (id == 0x100D && len == 4) {
                if (temp == null) temp = acceptTemp(s16le(bytes, at) / 10.0)
                if (humidity == null) humidity = acceptHumidity(u16le(bytes, at + 2) / 10.0)
            }
            i += 3 + len
        }
        val reading = climate(temp, humidity)
        if (model == null) return reading
        return listOf(AdvPayloadDecoder.Field("Model", model)) + reading
    }

    /** Extra fields after the existing Fast Pair sentence. Empty when there is no battery. */
    fun fastPairBattery(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size <= 3) return emptyList()
        var i = 1
        while (i < bytes.size) {
            val hdr = u8(bytes, i)
            if (hdr == 0) break
            val fieldLen = hdr ushr 4
            val fieldType = hdr and 0x0F
            i += 1
            if (i + fieldLen > bytes.size) return emptyList()
            if ((fieldType == 3 || fieldType == 4) && fieldLen in 1..3) {
                return fastPairLevels(bytes, i, fieldLen)
            }
            i += fieldLen
        }
        return emptyList()
    }

    fun eddystoneTlm(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size < 2 || u8(bytes, 1) != 0) {
            return listOf(AdvPayloadDecoder.Field("Eddystone-TLM", "Telemetry. This version is not read."))
        }
        val out = ArrayList<AdvPayloadDecoder.Field>(4)
        if (bytes.size >= 4) {
            val mv = u16be(bytes, 2)
            if (mv in 1..MAX_MV) out += AdvPayloadDecoder.Field("Voltage", "$mv mV")
        }
        if (bytes.size >= 6) {
            val raw = u16be(bytes, 4)
            if (raw != 0x8000) {
                acceptTemp(s16be(bytes, 4) / 256.0)?.let {
                    out += AdvPayloadDecoder.Field("Temperature", tempText(it, 1))
                }
            }
        }
        if (bytes.size >= 14) {
            out += AdvPayloadDecoder.Field("Advertisement count", u32be(bytes, 6).toString())
            out += AdvPayloadDecoder.Field("Uptime", uptimeText(u32be(bytes, 10)))
        }
        if (out.isEmpty()) {
            return listOf(
                AdvPayloadDecoder.Field("Eddystone-TLM", "Telemetry. Battery and temperature are not reported."),
            )
        }
        return out
    }

    fun batteryService(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size != 1) return emptyList()
        val pct = u8(bytes, 0)
        if (pct > 100) return emptyList()
        return listOf(AdvPayloadDecoder.Field("Battery", "$pct%"))
    }

    fun envSensing(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size == 15) {
            return thermo(
                acceptTemp(s16le(bytes, 6) * 0.01),
                acceptHumidity(u16le(bytes, 8) * 0.01),
                acceptMv(u16le(bytes, 10)),
                percentOrNull(u8(bytes, 12)),
                tempDecimals = 2,
                humidityDecimals = 2,
            )
        }
        if (bytes.size == 13) {
            return thermo(
                acceptTemp(s16be(bytes, 6) * 0.1),
                acceptHumidity(u8(bytes, 8).toDouble()),
                acceptMv(u16be(bytes, 10)),
                percentOrNull(u8(bytes, 9)),
                tempDecimals = 1,
                humidityDecimals = 0,
            )
        }
        return emptyList()
    }

    fun carKey(): List<AdvPayloadDecoder.Field> = listOf(
        AdvPayloadDecoder.Field("Car key", "Car key advertisement. The payload is not public."),
    )

    fun meshProxy(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.isEmpty()) return emptyList()
        val id = u8(bytes, 0)
        val known = (id == 0x00 && bytes.size == 9) || (id in 0x01..0x03 && bytes.size == 17)
        if (!known) return emptyList()
        return listOf(AdvPayloadDecoder.Field("Bluetooth mesh", "A mesh network is advertising."))
    }

    fun meshProvisioning(bytes: ByteArray, demo: Boolean): List<AdvPayloadDecoder.Field> {
        if (bytes.size != 18) return emptyList()
        return meshSetup(bytes.copyOfRange(0, 16), u16be(bytes, 16), demo)
    }

    fun publicBroadcast(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size < 2) return emptyList()
        val features = u8(bytes, 0)
        val metaLen = u8(bytes, 1)
        if (bytes.size < 2 + metaLen) return emptyList()
        var program: String? = null
        var language: String? = null
        var i = 2
        val end = 2 + metaLen
        while (i < end) {
            val ltvLen = u8(bytes, i)
            i += 1
            if (ltvLen == 0) continue
            if (i + ltvLen > end) return emptyList()
            val type = u8(bytes, i)
            val value = bytes.copyOfRange(i + 1, i + ltvLen)
            if (type == 0x03 && program == null) program = sanitize(value, 128)
            if (type == 0x04 && value.size == 3 && language == null) language = sanitize(value, 3)
            i += ltvLen
        }
        val out = ArrayList<AdvPayloadDecoder.Field>(3)
        val quality = buildString {
            append(if (features and 0x01 != 0) "Encrypted." else "Not encrypted.")
            if (features and 0x02 != 0) append(" Standard quality.")
            if (features and 0x04 != 0) append(" High quality.")
        }
        out += AdvPayloadDecoder.Field("Broadcast", quality)
        if (!program.isNullOrEmpty()) out += AdvPayloadDecoder.Field("Program", program)
        if (!language.isNullOrEmpty()) out += AdvPayloadDecoder.Field("Language", language)
        return out
    }

    fun broadcastAudio(bytes: ByteArray): List<AdvPayloadDecoder.Field> {
        if (bytes.size < 3) return emptyList()
        val id = u8(bytes, 0) or (u8(bytes, 1) shl 8) or (u8(bytes, 2) shl 16)
        return listOf(AdvPayloadDecoder.Field("Broadcast ID", "%06X".format(Locale.US, id)))
    }

    fun airPlay(data: ByteArray, demo: Boolean): List<AdvPayloadDecoder.Field> {
        val base = "This device is an AirPlay target, such as a speaker or Apple TV."
        if (data.size < 6) return listOf(AdvPayloadDecoder.Field("AirPlay Target", base))
        val address = if (demo) "masked" else ipv4(data, 2)
        val text = "$base Address $address. Configuration ${u8(data, 1)}."
        return listOf(AdvPayloadDecoder.Field("AirPlay Target", text))
    }

    fun airPrint(data: ByteArray, demo: Boolean): List<AdvPayloadDecoder.Field> {
        if (data.size < 22) return listOf(AdvPayloadDecoder.Field("Payload", "${data.size} bytes"))
        val address = if (demo) "masked" else ipv6(data, 5)
        return listOf(AdvPayloadDecoder.Field("AirPrint", "Address $address."))
    }

    /** Raw advertisement lines, plus a car-key line when the UUID is listed without service data. */
    fun detailFields(device: Sighting, demo: Boolean): List<AdvPayloadDecoder.Field> {
        val out = ArrayList<AdvPayloadDecoder.Field>(4)
        if (!serviceHas(device.facts.serviceData, 0xFFF5) && uuidListed(device.serviceUuids, 0xFFF5)) {
            out += carKey()
        }
        out += rawFields(device.rawHex, demo)
        return out
    }

    fun liveChips(device: Sighting): List<LiveDecodeChip> {
        val out = ArrayList<LiveDecodeChip>(2)
        if (uuidListed(device.serviceUuids, 0xFFF5) || serviceHas(device.facts.serviceData, 0xFFF5)) {
            out += LiveDecodeChip(
                "Car key",
                emphasis = true,
                note = "Car key advertisement. The payload is not public.",
            )
        }
        if (meshSetupAdvertised(device)) {
            out += LiveDecodeChip(
                "Mesh setup",
                emphasis = true,
                note = "This device is offering itself to a Bluetooth mesh.",
            )
        }
        return out
    }

    private fun meshSetupAdvertised(device: Sighting): Boolean {
        if (serviceHas(device.facts.serviceData, 0x1827)) {
            val bytes = serviceBytes(device.facts.serviceData, 0x1827)
            if (bytes != null && bytes.size == 18) return true
        }
        return rawStructures(device.rawHex).any { (type, data) ->
            type == 0x2B && data.isNotEmpty() && u8(data, 0) == 0x00 && (data.size == 19 || data.size == 23)
        }
    }

    private fun rawFields(rawHex: String, demo: Boolean): List<AdvPayloadDecoder.Field> {
        val out = ArrayList<AdvPayloadDecoder.Field>(4)
        for ((type, data) in rawStructures(rawHex)) {
            when (type) {
                0x25 -> out += indoor(data, demo)
                0x2B -> out += meshBeacon(data, demo)
                0x30 -> broadcastName(data)?.let { out += it }
            }
        }
        return out
    }

    private fun indoor(data: ByteArray, demo: Boolean): List<AdvPayloadDecoder.Field> {
        if (data.isEmpty()) {
            return listOf(
                AdvPayloadDecoder.Field(
                    "Indoor position",
                    "Indoor positioning beacon. Coordinates are not in this advertisement.",
                ),
            )
        }
        val flags = u8(data, 0)
        val coordinates = flags and 0x01 != 0
        val local = flags and 0x02 != 0
        val hasTx = flags and 0x04 != 0
        val hasAlt = flags and 0x08 != 0
        val hasFloor = flags and 0x10 != 0
        val hasUncertainty = flags and 0x20 != 0
        val nameInGatt = flags and 0x40 != 0
        var need = 1
        if (coordinates) need += if (local) 4 else 8
        if (hasTx) need += 1
        if (hasFloor) need += 1
        if (hasAlt) need += 2
        if (hasUncertainty) need += 1
        if (data.size != need) return emptyList()
        val out = ArrayList<AdvPayloadDecoder.Field>(6)
        var i = 1
        if (coordinates && !local) {
            val latSet = data.size >= i + 8 && u32le(data, i) != 0x80000000L
            val lonSet = data.size >= i + 8 && u32le(data, i + 4) != 0x80000000L
            if (latSet && lonSet) {
                val lat = signedDegrees(u32le(data, i), 90.0)
                val lon = signedDegrees(u32le(data, i + 4), 180.0)
                Geo.screenCoord(lat, lon, demo)?.let { out += AdvPayloadDecoder.Field("Coordinates", it) }
            }
            i += 8
        } else if (coordinates) {
            val north = u16le(data, i)
            val east = u16le(data, i + 2)
            if (north != 0x8000 && east != 0x8000) {
                val text = if (demo) "masked" else localText(north.toShort().toInt(), east.toShort().toInt())
                out += AdvPayloadDecoder.Field("Local position", text)
            }
            i += 4
        }
        if (hasTx) {
            out += AdvPayloadDecoder.Field("Transmit power", "${data[i].toInt()} dBm")
            i += 1
        }
        if (hasFloor) {
            floorText(u8(data, i))?.let { out += AdvPayloadDecoder.Field("Floor", it) }
            i += 1
        }
        if (hasAlt) {
            val raw = u16le(data, i)
            if (raw != 0xFFFF) {
                val meters = (raw - 1000) / 10.0
                out += AdvPayloadDecoder.Field("Altitude", "%.1f m".format(Locale.US, meters))
            }
            i += 2
        }
        if (hasUncertainty) {
            uncertaintyText(u8(data, i))?.let { out += AdvPayloadDecoder.Field("Position", it) }
        }
        if (nameInGatt) {
            out += AdvPayloadDecoder.Field("Place name", "The place name is not in this advertisement.")
        }
        if (out.isEmpty()) {
            return listOf(
                AdvPayloadDecoder.Field(
                    "Indoor position",
                    "Indoor positioning beacon. Coordinates are not in this advertisement.",
                ),
            )
        }
        return out
    }

    private fun meshBeacon(data: ByteArray, demo: Boolean): List<AdvPayloadDecoder.Field> {
        if (data.isEmpty()) return emptyList()
        return when (u8(data, 0)) {
            0x00 -> {
                if (data.size != 19 && data.size != 23) emptyList()
                else meshSetup(data.copyOfRange(1, 17), u16be(data, 17), demo)
            }
            0x01 -> {
                if (data.size < 22) emptyList()
                else listOf(AdvPayloadDecoder.Field("Bluetooth mesh", "A mesh network is advertising."))
            }
            0x02 -> {
                if (data.size < 27) emptyList()
                else listOf(AdvPayloadDecoder.Field("Bluetooth mesh", "A mesh network is advertising."))
            }
            else -> emptyList()
        }
    }

    private fun meshSetup(uuid: ByteArray, oob: Int, demo: Boolean): List<AdvPayloadDecoder.Field> {
        val out = ArrayList<AdvPayloadDecoder.Field>(3)
        out += AdvPayloadDecoder.Field("Mesh setup", "This device is offering itself to a Bluetooth mesh.")
        out += AdvPayloadDecoder.Field("Mesh device", if (demo) "masked" else formatUuid(uuid))
        val methods = oobText(oob)
        if (methods.isNotEmpty()) out += AdvPayloadDecoder.Field("Setup methods", methods)
        return out
    }

    private fun broadcastName(data: ByteArray): AdvPayloadDecoder.Field? {
        if (data.size !in 4..128) return null
        val name = sanitize(data, 128)
        if (name.isEmpty()) return null
        return AdvPayloadDecoder.Field("Broadcast name", name)
    }

    private fun climate(temp: Double?, humidity: Double?): List<AdvPayloadDecoder.Field> {
        val out = ArrayList<AdvPayloadDecoder.Field>(2)
        temp?.let { out += AdvPayloadDecoder.Field("Temperature", tempText(it, 1)) }
        humidity?.let { out += AdvPayloadDecoder.Field("Humidity", percentText(it, 1)) }
        return out
    }

    private fun thermo(
        temp: Double?,
        humidity: Double?,
        mv: Int?,
        percent: Int?,
        tempDecimals: Int,
        humidityDecimals: Int,
    ): List<AdvPayloadDecoder.Field> {
        val out = ArrayList<AdvPayloadDecoder.Field>(4)
        temp?.let { out += AdvPayloadDecoder.Field("Temperature", tempText(it, tempDecimals)) }
        humidity?.let { out += AdvPayloadDecoder.Field("Humidity", percentText(it, humidityDecimals)) }
        mv?.let { out += AdvPayloadDecoder.Field("Voltage", "$it mV") }
        percent?.let { out += AdvPayloadDecoder.Field("Battery", "$it%") }
        return out
    }

    private fun fastPairLevels(bytes: ByteArray, at: Int, len: Int): List<AdvPayloadDecoder.Field> {
        fun level(index: Int): String? {
            val b = u8(bytes, at + index)
            val pct = b and 0x7F
            if (pct > 100) return null
            return if (b and 0x80 != 0) "$pct%, charging" else "$pct%"
        }
        if (len == 1) {
            val one = level(0) ?: return emptyList()
            return listOf(AdvPayloadDecoder.Field("Fast Pair battery", one))
        }
        val out = ArrayList<AdvPayloadDecoder.Field>(3)
        level(0)?.let { out += AdvPayloadDecoder.Field("Fast Pair left", it) }
        level(1)?.let { out += AdvPayloadDecoder.Field("Fast Pair right", it) }
        if (len == 3) level(2)?.let { out += AdvPayloadDecoder.Field("Fast Pair case", it) }
        return out
    }

    private fun floorText(x: Int): String? = when (x) {
        255 -> null
        253 -> "Ground floor"
        254 -> "Ground floor, floor 1"
        0 -> "Floor -20 or lower"
        252 -> "Floor 232 or higher"
        else -> "Floor ${x - 20}"
    }

    private fun uncertaintyText(u: Int): String? {
        val mobile = u and 0x01 != 0
        val precision = (u ushr 4) and 0x07
        val precisionText = when (precision) {
            0 -> "under 0.1 m"
            1 -> "0.1 to 1 m"
            2 -> "1 to 2 m"
            3 -> "2 to 5 m"
            4 -> "5 to 10 m"
            5 -> "10 to 50 m"
            6 -> "over 50 m"
            else -> null
        }
        val where = if (mobile) "Mobile" else "Stationary"
        val updated = if (mobile) updateText((u ushr 1) and 0x07) else null
        return buildString {
            append(where)
            if (updated != null) append(". ").append(updated)
            if (precisionText != null) append(". Precision ").append(precisionText)
            append('.')
        }
    }

    /** t = round(e^(1.35^x)). 0 is within 3 seconds. 7 is 59 minutes or more. */
    private fun updateText(code: Int): String = when (code) {
        0 -> "Updated within 3 seconds"
        1 -> "Updated about 4 seconds ago"
        2 -> "Updated about 6 seconds ago"
        3 -> "Updated about 12 seconds ago"
        4 -> "Updated about 28 seconds ago"
        5 -> "Updated about 1 minute ago"
        6 -> "Updated about 7 minutes ago"
        else -> "Updated 59 minutes ago or more"
    }

    private fun localText(northDm: Int, eastDm: Int): String {
        fun side(dm: Int, positive: String, negative: String): String {
            val meters = abs(dm) / 10.0
            val name = if (dm >= 0) positive else negative
            return "%.1f m $name".format(Locale.US, meters)
        }
        return side(northDm, "north", "south") + ", " + side(eastDm, "east", "west")
    }

    private fun signedDegrees(raw: Long, range: Double): Double {
        val mag = (raw and 0x7FFFFFFF) / 2147483648.0 * range
        return if (raw and 0x80000000L != 0L) -mag else mag
    }

    private fun oobText(oob: Int): String {
        val names = arrayOf(
            "Other",
            "Web address",
            "QR code",
            "Barcode",
            "NFC",
            "Number",
            "Text",
            "Certificate",
            "Records",
            null,
            null,
            "On the box",
            "Inside the box",
            "On paper",
            "In the manual",
            "On the device",
        )
        return names.mapIndexedNotNull { bit, name ->
            if (name != null && oob and (1 shl bit) != 0) name else null
        }.joinToString(", ")
    }

    private fun uptimeText(tenths: Long): String {
        if (tenths < 600) {
            val seconds = tenths / 10
            val frac = tenths % 10
            val shown = if (frac == 0L) seconds.toString() else "$seconds.$frac"
            return if (tenths == 10L) "1 second" else "$shown seconds"
        }
        val total = tenths / 10
        val days = total / 86_400
        val hours = (total % 86_400) / 3_600
        val minutes = (total % 3_600) / 60
        val seconds = total % 60
        return buildString {
            if (days > 0) append(count(days, "day"))
            if (hours > 0) append(if (isNotEmpty()) " " else "").append(count(hours, "hour"))
            if (minutes > 0 && days == 0L) {
                append(if (isNotEmpty()) " " else "").append(count(minutes, "minute"))
            }
            if (seconds > 0 && days == 0L && hours == 0L) {
                append(if (isNotEmpty()) " " else "").append(count(seconds, "second"))
            }
            if (isEmpty()) append("0 seconds")
        }
    }

    private fun count(n: Long, word: String): String = if (n == 1L) "1 $word" else "$n ${word}s"

    private fun tempText(c: Double, decimals: Int): String =
        "%.${decimals}f °C".format(Locale.US, c)

    private fun percentText(pct: Double, decimals: Int): String =
        if (decimals <= 0) "${pct.roundToInt()}%" else "%.${decimals}f%%".format(Locale.US, pct)

    private fun acceptTemp(c: Double): Double? = c.takeIf { it in MIN_C..MAX_C }

    private fun acceptHumidity(pct: Double): Double? = pct.takeIf { it in 0.0..100.0 }

    private fun acceptMv(mv: Int): Int? = mv.takeIf { it in 1..MAX_MV }

    private fun percentOrNull(pct: Int): Int? = pct.takeIf { it in 0..100 }

    private fun ipv4(data: ByteArray, at: Int): String =
        "${u8(data, at)}.${u8(data, at + 1)}.${u8(data, at + 2)}.${u8(data, at + 3)}"

    private fun ipv6(data: ByteArray, at: Int): String {
        val mapped = (0 until 10).all { u8(data, at + it) == 0 } &&
            u8(data, at + 10) == 0xFF &&
            u8(data, at + 11) == 0xFF
        if (mapped) return ipv4(data, at + 12)
        val groups = IntArray(8) { i -> u16be(data, at + i * 2) }
        var bestStart = -1
        var bestLen = 0
        var i = 0
        while (i < 8) {
            if (groups[i] == 0) {
                var j = i
                while (j < 8 && groups[j] == 0) j++
                if (j - i > bestLen) {
                    bestStart = i
                    bestLen = j - i
                }
                i = j
            } else {
                i++
            }
        }
        if (bestLen < 2) bestStart = -1
        val sb = StringBuilder()
        var k = 0
        while (k < 8) {
            if (bestStart == k) {
                sb.append(':')
                sb.append(':')
                k += bestLen
                continue
            }
            if (sb.isNotEmpty() && sb.last() != ':') sb.append(':')
            sb.append(groups[k].toString(16))
            k++
        }
        return sb.toString()
    }

    private fun formatUuid(uuid: ByteArray): String {
        val hex = uuid.toHexUpper().lowercase(Locale.US)
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
            "${hex.substring(16, 20)}-${hex.substring(20, 32)}"
    }

    private fun sanitize(data: ByteArray, cap: Int): String = buildString {
        for (b in data) {
            if (length >= cap) break
            val c = b.toInt() and 0xFF
            append(if (c in 0x20..0x7E) c.toChar() else '?')
        }
    }

    private fun rawStructures(rawHex: String): List<Pair<Int, ByteArray>> {
        val bytes = hexToBytes(rawHex) ?: return emptyList()
        val out = ArrayList<Pair<Int, ByteArray>>(4)
        var i = 0
        while (i < bytes.size) {
            val len = u8(bytes, i)
            if (len == 0) break
            if (i + len >= bytes.size) break
            val type = u8(bytes, i + 1)
            out += type to bytes.copyOfRange(i + 2, i + 1 + len)
            i += len + 1
        }
        return out
    }

    private fun uuidListed(uuids: List<String>, short: Int): Boolean = uuids.any { matchesUuid(it, short) }

    private fun serviceHas(records: List<ServiceDataRecord>, short: Int): Boolean =
        records.any { matchesUuid(it.uuid, short) }

    private fun serviceBytes(records: List<ServiceDataRecord>, short: Int): ByteArray? {
        val hex = records.firstOrNull { matchesUuid(it.uuid, short) }?.dataHex ?: return null
        return hexToBytes(hex)
    }

    private fun matchesUuid(uuid: String, short: Int): Boolean {
        val hex = uuid.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
        val want = "%04X".format(Locale.US, short)
        return when {
            hex == want -> true
            hex.length == 8 && hex == "0000$want" -> true
            hex.length == 32 && hex.startsWith("0000$want") && hex.endsWith("00001000800000805F9B34FB") -> true
            else -> false
        }
    }

    private fun u8(b: ByteArray, i: Int) = b[i].toInt() and 0xFF

    private fun u16le(b: ByteArray, i: Int) = u8(b, i) or (u8(b, i + 1) shl 8)

    private fun u16be(b: ByteArray, i: Int) = (u8(b, i) shl 8) or u8(b, i + 1)

    private fun s16le(b: ByteArray, i: Int) = u16le(b, i).toShort().toInt()

    private fun s16be(b: ByteArray, i: Int) = u16be(b, i).toShort().toInt()

    private fun u32be(b: ByteArray, i: Int): Long =
        (u8(b, i).toLong() shl 24) or
            (u8(b, i + 1).toLong() shl 16) or
            (u8(b, i + 2).toLong() shl 8) or
            u8(b, i + 3).toLong()

    private fun u32le(b: ByteArray, i: Int): Long =
        u8(b, i).toLong() or
            (u8(b, i + 1).toLong() shl 8) or
            (u8(b, i + 2).toLong() shl 16) or
            (u8(b, i + 3).toLong() shl 24)

    private fun hexToBytes(hex: String): ByteArray? {
        val h = hex.filter { it.isLetterOrDigit() }
        if (h.isEmpty() || h.length % 2 != 0) return null
        return try {
            ByteArray(h.length / 2) { i -> h.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
