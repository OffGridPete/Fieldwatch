package app.fieldwatch.domain

import java.util.Locale

/**
 * Bluetooth Tire Pressure Monitoring Service advertisement, UUID 1860.
 * The payload here is after that UUID.
 * Pressure is the first two bytes, little-endian. The low 15 bits are
 * absolute pressure in sixteenths of a kilopascal. Bit 15 set means the
 * sensor says the value might not be accurate. FFFF means it could not measure.
 * The low 15 bits all set means 2047.875 kPa or higher.
 * Byte 2 is pressure accuracy and stays off the page.
 * Byte 3 is temperature in Celsius plus 60. 0 means -60 or lower.
 * 210 means 150 or higher. 255 means it could not measure, and 211 through 254 are reserved.
 * A full advertisement then has indicators, optional fields, a 4-byte sequence number,
 * and a 4-byte message authentication code. The Position option is one byte and uses
 * the service's position table. 0 and the reserved values stay off the page.
 * Accuracy, the sequence number, and the authentication code stay off the page.
 * A shorter frame shows only the bytes it has. This is the standard service,
 * not a decode of another tire sensor.
 */
internal object TpmsService {
    const val FLEET_ID = "fleet-tpms-service"

    private const val PRESSURE_SATURATED = 0x7FFF
    private const val INDICATORS_AT = 4
    private const val TRAILER_BYTES = 8
    private const val POSITION_TYPE = 0x2
    private const val TEMP_FLOOR = 0x00
    private const val TEMP_CEILING = 0xD2
    private const val TEMP_MISSING = 0xFF

    fun readings(
        fleet: Fleet,
        device: Sighting,
        already: List<DecodedFieldValue>,
    ): List<DecodedFieldValue> {
        val payload = serviceData(device) ?: return emptyList()
        val have = already.map { it.id }.toSet()
        val out = ArrayList<DecodedFieldValue>(3)
        if (payload.size >= 2 && "pressure" !in have) {
            pressure(payload)?.let { out += it.copy(fleetId = fleet.id, fleetName = fleet.name) }
        }
        if (payload.size >= 4 && "temperature" !in have) {
            temperature(payload[3].toInt() and 0xFF)?.let { out += it.copy(fleetId = fleet.id, fleetName = fleet.name) }
        }
        if ("wheel" !in have) {
            wheel(payload)?.let { out += it.copy(fleetId = fleet.id, fleetName = fleet.name) }
        }
        return out
    }

    private fun pressure(payload: ByteArray): DecodedFieldValue? {
        val raw = (payload[0].toInt() and 0xFF) or ((payload[1].toInt() and 0xFF) shl 8)
        if (raw == 0xFFFF) return null
        val magnitude = raw and 0x7FFF
        val uncertain = raw and 0x8000 != 0
        val note = if (uncertain) "The sensor says this pressure might not be accurate." else ""
        if (magnitude == PRESSURE_SATURATED) {
            return DecodedFieldValue(
                fleetId = "",
                fleetName = "",
                id = "pressure",
                label = "Pressure",
                display = "2047.875 kPa or higher",
                offset = 0,
                length = 2,
                note = note,
                live = false,
            )
        }
        val kpa = magnitude / 16.0
        return DecodedFieldValue(
            fleetId = "",
            fleetName = "",
            id = "pressure",
            label = "Pressure",
            display = "${text(kpa)} kPa",
            offset = 0,
            length = 2,
            number = kpa,
            note = note,
            live = false,
        )
    }

    private fun temperature(raw: Int): DecodedFieldValue? {
        val (display, number) = when (raw) {
            TEMP_FLOOR -> "-60 °C or lower" to null
            in 0x01 until TEMP_CEILING -> {
                val celsius = (raw - 60).toDouble()
                "${text(celsius)} °C" to celsius
            }
            TEMP_CEILING -> "150 °C or higher" to null
            else -> return null
        }
        return DecodedFieldValue(
            fleetId = "",
            fleetName = "",
            id = "temperature",
            label = "Temperature",
            display = display,
            offset = 3,
            length = 1,
            number = number,
            live = false,
        )
    }

    /**
     * Profile advertising data, after the service UUID.
     * Bytes 0–3 are pressure, accuracy, and temperature.
     * Indicators follow. Bit 7 set means another indicators byte follows.
     * Options follow the indicators. Bits 0–3 of the first byte are the type.
     * Bits 4–7 are the length of the option data.
     * Type 2 with one data byte is the wheel.
     * The last 8 bytes are the sequence number and the authentication code.
     */
    private fun wheel(payload: ByteArray): DecodedFieldValue? {
        if (payload.size < INDICATORS_AT + TRAILER_BYTES) return null
        val trailer = payload.size - TRAILER_BYTES
        var index = INDICATORS_AT
        while (true) {
            if (index >= trailer) return null
            val extension = payload[index].toInt() and 0x80
            index++
            if (extension == 0) break
        }
        while (index < trailer) {
            val header = payload[index].toInt() and 0xFF
            val type = header and 0x0F
            val length = header ushr 4
            val data = index + 1
            val next = data + length
            if (next > trailer) return null
            if (type == POSITION_TYPE && length == 1) {
                val value = payload[data].toInt() and 0xFF
                val name = positionName(value)
                if (name != null) {
                    return DecodedFieldValue(
                        fleetId = "",
                        fleetName = "",
                        id = "wheel",
                        label = "Wheel",
                        display = name,
                        offset = data,
                        length = 1,
                        number = value.toDouble(),
                        live = false,
                    )
                }
            }
            index = next
        }
        return null
    }

    /** Service position table. 0 is not set. 31 through 255 are reserved. */
    private fun positionName(value: Int): String? = when (value) {
        1 -> "Center front"
        2 -> "Center rear"
        in 3..6 -> "Spare tire ${value - 2}"
        in 7..30 -> {
            val axle = (value - 7) / 4 + 1
            val place = when ((value - 7) % 4) {
                0 -> "outer left"
                1 -> "inner left or single tire on left"
                2 -> "inner right or single tire on right"
                else -> "outer right"
            }
            "Axle $axle $place"
        }
        else -> null
    }

    private fun serviceData(device: Sighting): ByteArray? {
        val hex = device.facts.serviceData
            .firstOrNull { uuidKey(it.uuid) == "1860" && it.dataHex.isNotBlank() }
            ?.dataHex
            ?: return null
        return hexToBytes(hex)
    }

    private fun text(n: Double): String {
        if (n == n.toLong().toDouble()) return n.toLong().toString()
        return "%.6f".format(Locale.US, n).trimEnd('0').trimEnd('.')
    }

    private fun uuidKey(uuid: String): String {
        val hex = uuid.filter { it.isLetterOrDigit() }.uppercase()
        return when {
            hex.length == 4 -> hex
            hex.length == 32 && hex.startsWith("0000") && hex.endsWith("00001000800000805F9B34FB") ->
                hex.substring(4, 8)
            else -> hex
        }
    }

    private fun hexToBytes(hex: String): ByteArray? {
        val h = hex.filter { it.isLetterOrDigit() }
        if (h.isEmpty() || h.length % 2 != 0) return null
        return runCatching {
            ByteArray(h.length / 2) { i ->
                h.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
