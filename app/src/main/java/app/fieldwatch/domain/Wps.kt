package app.fieldwatch.domain

/**
 * Maker, model, and device name from a WPS element (OUI 00:50:F2, type 4).
 * The access point writes these. A serial number, UUID, and MAC in the same
 * element name one unit, so they are not kept.
 */
data class Wps(
    val maker: String? = null,
    val model: String? = null,
    val modelNumber: String? = null,
    val deviceName: String? = null,
    val kind: String? = null,
) {
    /** [ssid] hides a device name that only repeats the network name. */
    fun lines(ssid: String): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>(5)
        maker?.let { out += LanguageText.text("ui.wps.maker") to it }
        model?.let { out += LanguageText.text("ui.wps.model") to it }
        modelNumber?.takeUnless { it.equals(model, ignoreCase = true) }?.let {
            out += LanguageText.text("ui.wps.model.number") to it
        }
        deviceName?.takeUnless { it.equals(ssid.trim(), ignoreCase = true) }?.let {
            out += LanguageText.text("ui.wps.device") to it
        }
        kind?.let { out += LanguageText.text("ui.wps.kind") to it }
        return out
    }

    companion object {
        private const val DEVICE_NAME = 0x1011
        private const val MANUFACTURER = 0x1021
        private const val MODEL_NAME = 0x1023
        private const val MODEL_NUMBER = 0x1024
        private const val PRIMARY_DEVICE_TYPE = 0x1054

        fun parse(body: ByteArray): Wps? {
            if (body.size < 5) return null
            var maker: String? = null
            var model: String? = null
            var modelNumber: String? = null
            var deviceName: String? = null
            var kind: String? = null
            var offset = 0
            while (offset + 4 <= body.size) {
                val id = u16(body, offset)
                val len = u16(body, offset + 2)
                offset += 4
                if (len > body.size - offset) break
                val value = body.copyOfRange(offset, offset + len)
                offset += len
                when (id) {
                    MANUFACTURER -> maker = maker ?: text(value)
                    MODEL_NAME -> model = model ?: text(value)
                    MODEL_NUMBER -> modelNumber = modelNumber ?: text(value)
                    DEVICE_NAME -> deviceName = deviceName ?: text(value)
                    PRIMARY_DEVICE_TYPE -> kind = kind ?: kindOf(value)
                }
            }
            val parsed = Wps(maker, model, modelNumber, deviceName, kind)
            return parsed.takeUnless {
                it.maker == null && it.model == null && it.modelNumber == null &&
                    it.deviceName == null && it.kind == null
            }
        }

        /** A later beacon fills a blank. It does not clear a name already heard. */
        fun merge(older: Wps?, newer: Wps?): Wps? {
            if (newer == null) return older
            if (older == null) return newer
            return Wps(
                maker = newer.maker ?: older.maker,
                model = newer.model ?: older.model,
                modelNumber = newer.modelNumber ?: older.modelNumber,
                deviceName = newer.deviceName ?: older.deviceName,
                kind = newer.kind ?: older.kind,
            )
        }

        private fun text(value: ByteArray): String? {
            if (value.isEmpty() || value.size > 64) return null
            if (value.any { b ->
                    val c = b.toInt() and 0xFF
                    c < 0x20 || c == 0x7F
                }
            ) {
                return null
            }
            val raw = String(value, Charsets.UTF_8).trim().replace(Regex("\\s+"), " ")
            if (raw.isEmpty() || raw.contains('\uFFFD')) return null
            if (raw.any { it.isISOControl() }) return null
            val key = raw.lowercase()
            if (key in PLACEHOLDERS) return null
            if (raw.all { it == '0' }) return null
            if (MAC.matches(raw)) return null
            return raw
        }

        private fun kindOf(value: ByteArray): String? {
            if (value.size < 8) return null
            val category = u16(value, 0)
            val sub = u16(value, 6)
            val wfa = value[2] == 0.toByte() && value[3] == 0x50.toByte() &&
                value[4] == 0xF2.toByte() && value[5] == 0x04.toByte()
            val name = CATEGORY[category] ?: return null
            val detail = if (wfa) SUB[category]?.get(sub) else null
            return if (detail == null) name else "$name · $detail"
        }

        private fun u16(bytes: ByteArray, offset: Int): Int =
            ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

        private val MAC = Regex("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}")

        private val PLACEHOLDERS = setOf(
            "wireless router",
            "wlan",
            "wifi",
            "wi-fi",
            "n/a",
            "na",
            "none",
            "unknown",
            "null",
            "default",
        )

        private val CATEGORY = mapOf(
            1 to "Computer",
            2 to "Input device",
            3 to "Printer or scanner",
            4 to "Camera",
            5 to "Storage",
            6 to "Network infrastructure",
            7 to "Display",
            8 to "Multimedia",
            9 to "Gaming",
            10 to "Telephone",
            11 to "Audio",
            12 to "Docking device",
        )

        private val SUB = mapOf(
            4 to mapOf(
                1 to "Still camera",
                2 to "Video camera",
                3 to "Web camera",
            ),
            6 to mapOf(
                1 to "Access point",
                2 to "Router",
                3 to "Switch",
                4 to "Gateway",
            ),
        )
    }
}
