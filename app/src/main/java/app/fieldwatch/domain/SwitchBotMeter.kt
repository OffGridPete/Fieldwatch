package app.fieldwatch.domain

import java.util.Locale

/**
 * SwitchBot meter readings. The catalog field stays the device type.
 * Temperature is a sign bit plus a separate tenth, and a meter can put
 * the same reading in manufacturer data. The catalog map cannot say that.
 *
 * Service data is FD3D, after the UUID. Byte 2, bits 6–0, is the battery
 * percent on every device once that byte is present. A value above 100 is hidden.
 * Temperature and humidity are only for a meter. Manufacturer data after
 * company id 2409 is preferred: byte 8 is the tenth, byte 9 bit 7 set means
 * above zero, and byte 10 bits 6–0 are humidity. Service bytes 3–5 are the
 * fallback, and only for the original meter. Meter Pro carbon dioxide is
 * manufacturer bytes 13–14, big-endian. Temperature stays Celsius.
 * The display-scale bit is not the number's unit.
 * A curtain's service byte 3 holds the position in the low 7 bits, and bit 7
 * means it is moving. A contact's byte 3, bits 1–2, is closed, open, or
 * not closed. Bit 6 of byte 1 on a contact or a motion sensor means
 * someone is moving.
 */
internal object SwitchBotMeter {
    const val FLEET_ID = "fleet-switchbot"

    private const val COMPANY = 0x0969

    /** Meter, Meter Plus, indoor/outdoor, Meter Pro, and Meter Pro CO2. Normal and add mode. */
    private val METER_TYPES = setOf(84, 116, 105, 73, 119, 87, 52, 20, 53, 21)

    /** WoSensorTH. The service-data temperature bytes are documented for this meter only. */
    private val ORIGINAL_METER = setOf(84, 116)

    private val CO2_TYPES = setOf(53, 21)

    /** Curtain and Curtain 3, normal and pair mode. Position is service byte 3. */
    private val CURTAIN_TYPES = setOf(99, 67, 123, 91)

    /** Contact sensor, normal and pair mode. */
    private val CONTACT_TYPES = setOf(100, 68)

    /** Motion sensor, normal and pair mode. */
    private val MOTION_TYPES = setOf(115, 83)

    fun readings(
        fleet: Fleet,
        device: Sighting,
        already: List<DecodedFieldValue>,
    ): List<DecodedFieldValue> {
        val service = serviceData(device) ?: return emptyList()
        if (service.isEmpty()) return emptyList()
        val have = already.map { it.id }.toSet()
        val type = service[0].toInt() and 0x7F
        val out = ArrayList<DecodedFieldValue>(6)
        if (service.size >= 3 && "battery" !in have) {
            val percent = service[2].toInt() and 0x7F
            if (percent <= 100) {
                out += row(fleet, "battery", "Battery", "$percent %", 2, 1, percent.toDouble())
            }
        }
        val mfg = manufacturerData(device)
        if (mfg != null && mfg.size >= 11 && type in METER_TYPES) {
            addClimate(out, fleet, have, mfg[8].toInt(), mfg[9].toInt(), mfg[10].toInt(), tempOffset = 8, humidityOffset = 10)
        } else if (type in ORIGINAL_METER && service.size >= 6) {
            addClimate(out, fleet, have, service[3].toInt(), service[4].toInt(), service[5].toInt(), tempOffset = 3, humidityOffset = 5)
        }
        if ("co2" !in have && type in CO2_TYPES && mfg != null && mfg.size >= 15) {
            val ppm = ((mfg[13].toInt() and 0xFF) shl 8) or (mfg[14].toInt() and 0xFF)
            if (ppm in 1..10_000) {
                out += row(fleet, "co2", "CO2", "$ppm ppm", 13, 2, ppm.toDouble())
            }
        }
        when (type) {
            in CURTAIN_TYPES -> curtain(out, fleet, have, service)
            in CONTACT_TYPES -> contact(out, fleet, have, service)
            in MOTION_TYPES -> motion(out, fleet, have, service)
        }
        return out
    }

    /** Service byte 3. Low 7 bits are the position, 0 through 100. Bit 7 means moving. */
    private fun curtain(
        out: MutableList<DecodedFieldValue>,
        fleet: Fleet,
        have: Set<String>,
        service: ByteArray,
    ) {
        if (service.size < 4) return
        val raw = service[3].toInt() and 0xFF
        val position = raw and 0x7F
        if ("position" !in have && position <= 100) {
            out += row(fleet, "position", "Position", "$position %", 3, 1, position.toDouble())
        }
        if ("moving" !in have) {
            val moving = raw and 0x80 != 0
            out += row(fleet, "moving", "Moving", if (moving) "yes" else "no", 3, 1, if (moving) 1.0 else 0.0)
        }
    }

    /**
     * Byte 1 bit 6 is someone moving. Byte 3 bits 1–2 are the contact:
     * 0 closed, 1 open, 2 not closed. 3 is not a published value.
     */
    private fun contact(
        out: MutableList<DecodedFieldValue>,
        fleet: Fleet,
        have: Set<String>,
        service: ByteArray,
    ) {
        if (service.size >= 2 && "motion" !in have) {
            val moving = service[1].toInt() and 0x40 != 0
            out += row(fleet, "motion", "Motion", if (moving) "yes" else "no", 1, 1, if (moving) 1.0 else 0.0)
        }
        if (service.size < 4 || "contact" in have) return
        val state = (service[3].toInt() and 0x06) shr 1
        val name = when (state) {
            0 -> "closed"
            1 -> "open"
            2 -> "not closed"
            else -> null
        } ?: return
        out += row(fleet, "contact", "Contact", name, 3, 1, state.toDouble())
    }

    /** Byte 1 bit 6 is someone moving. */
    private fun motion(
        out: MutableList<DecodedFieldValue>,
        fleet: Fleet,
        have: Set<String>,
        service: ByteArray,
    ) {
        if (service.size < 2 || "motion" in have) return
        val moving = service[1].toInt() and 0x40 != 0
        out += row(fleet, "motion", "Motion", if (moving) "yes" else "no", 1, 1, if (moving) 1.0 else 0.0)
    }

    private fun addClimate(
        out: MutableList<DecodedFieldValue>,
        fleet: Fleet,
        have: Set<String>,
        decimalByte: Int,
        integerByte: Int,
        humidityByte: Int,
        tempOffset: Int,
        humidityOffset: Int,
    ) {
        if ("temperature" !in have) {
            temperature(decimalByte, integerByte)?.let { celsius ->
                out += row(
                    fleet,
                    "temperature",
                    "Temperature",
                    "${text(celsius)} °C",
                    tempOffset,
                    2,
                    celsius,
                )
            }
        }
        if ("humidity" !in have) {
            val humidity = humidityByte and 0x7F
            if (humidity <= 99) {
                out += row(fleet, "humidity", "Humidity", "$humidity %", humidityOffset, 1, humidity.toDouble())
            }
        }
    }

    /**
     * Bit 7 of the integer byte set means above zero. Clear means below zero.
     * The low four bits of the other byte are tenths, and only 0 through 9 are a reading.
     */
    private fun temperature(decimalByte: Int, integerByte: Int): Double? {
        val tenths = decimalByte and 0x0F
        if (tenths > 9) return null
        val whole = integerByte and 0x7F
        val magnitude = whole + tenths / 10.0
        val signed = if (integerByte and 0x80 != 0) magnitude else -magnitude
        return if (signed == 0.0) 0.0 else signed
    }

    private fun serviceData(device: Sighting): ByteArray? {
        val hex = device.facts.serviceData
            .firstOrNull { uuidKey(it.uuid) == "FD3D" && it.dataHex.isNotBlank() }
            ?.dataHex
            ?: return null
        return hexToBytes(hex)
    }

    private fun manufacturerData(device: Sighting): ByteArray? {
        val records = device.facts.mfgRecords.ifEmpty {
            device.manufacturerId?.let { listOf(MfgRecord(it, device.manufacturerDataHex)) } ?: emptyList()
        }
        val payloads = records
            .filter { it.companyId == COMPANY }
            .mapNotNull { hexToBytes(it.dataHex) }
        return payloads.firstOrNull { it.size >= 11 } ?: payloads.firstOrNull()
    }

    private fun row(
        fleet: Fleet,
        id: String,
        label: String,
        display: String,
        offset: Int,
        length: Int,
        number: Double,
    ) = DecodedFieldValue(
        fleetId = fleet.id,
        fleetName = fleet.name,
        id = id,
        label = label,
        display = display,
        offset = offset,
        length = length,
        number = number,
        live = false,
    )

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
