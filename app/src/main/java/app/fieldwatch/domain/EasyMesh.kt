package app.fieldwatch.domain

/**
 * EasyMesh role from the Multi-AP element (OUI 50:6F:9A, type 0x1B).
 * The line is shown only when subelement 0x06 sets the backhaul bit.
 * A fronthaul bit on that same byte is included. Any other beacon stays quiet.
 * The role names stay the English words from the specification.
 */
object EasyMesh {
    private const val TYPE = 0x1B
    private const val EXTENSION = 0x06
    private const val FRONTHAUL = 0x20
    private const val BACKHAUL = 0x40

    /** Null when this beacon did not set the backhaul bit. The last such element wins. */
    fun line(vendorIes: List<VendorIeRecord>): Pair<String, String>? {
        var bits: Int? = null
        for (ie in vendorIes) {
            if (!isMultiAp(ie)) continue
            extension(ie.dataHex)?.let { bits = it }
        }
        val role = bits ?: return null
        if (role and BACKHAUL == 0) return null
        val value = if (role and FRONTHAUL != 0) {
            LanguageText.text("ui.easymesh.both")
        } else {
            LanguageText.text("ui.easymesh.backhaul")
        }
        return LanguageText.text("ui.easymesh") to value
    }

    private fun isMultiAp(ie: VendorIeRecord): Boolean {
        if (ie.type != TYPE) return false
        val oui = ie.oui.filter { it.isLetterOrDigit() }.uppercase()
        return oui == "506F9A"
    }

    /** First flag byte of the last well-formed extension subelement. */
    private fun extension(hex: String): Int? {
        val raw = hex.filter { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' }
        if (raw.length < 6 || raw.length % 2 != 0) return null
        val bytes = ByteArray(raw.length / 2)
        for (i in bytes.indices) {
            bytes[i] = raw.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        var index = 0
        var found: Int? = null
        while (index + 2 <= bytes.size) {
            val id = bytes[index].toInt() and 0xFF
            val len = bytes[index + 1].toInt() and 0xFF
            index += 2
            if (len > bytes.size - index) break
            if (id == EXTENSION && len >= 1) found = bytes[index].toInt() and 0xFF
            index += len
        }
        return found
    }
}
