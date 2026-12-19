package app.fieldwatch.domain

/**
 * Another address named by this access point's beacon.
 * A Multiple BSSID profile is another BSS on this radio.
 * A Reduced Neighbor Report entry is listed only when BSS Parameters bit 6
 * (co-located) is set and a BSSID is present. Bit 4 is a different flag and
 * does not mean this neighbor is our other radio.
 */
data class ApRadio(
    val mac: String,
    val name: String? = null,
    val sameName: Boolean = false,
    val nameHidden: Boolean = false,
    val channel: Int? = null,
    val band: String? = null,
    /** Another network on this radio, from a Multiple BSSID profile. */
    val onThisRadio: Boolean = false,
    /** The beacon says this address is in the same box. */
    val sameBox: Boolean = false,
) {
    /**
     * What the beacon supports, then the name, band, and channel.
     * Another network on this radio is the stronger fact when both are known.
     * Empty when the beacon gave an address and nothing else.
     */
    fun detail(): String {
        val parts = ArrayList<String>(4)
        when {
            onThisRadio -> parts += LanguageText.text("ui.ap.radio.onradio")
            sameBox -> parts += LanguageText.text("ui.ap.radio.samebox")
        }
        when {
            !name.isNullOrBlank() -> parts += name
            sameName -> parts += LanguageText.text("ui.ap.radio.same")
            nameHidden -> parts += LanguageText.text("ui.ap.radio.hidden")
        }
        band?.let { parts += it }
        channel?.takeIf { it > 0 }?.let {
            parts += LanguageText.text("device.channel", mapOf("n" to it.toString()))
        }
        return parts.joinToString(" · ")
    }
}

object ApRadios {
    private const val CAP = 32
    private const val COLOCATED = 0x40
    private const val SAME_SSID = 0x02

    /**
     * Profiles from one Multiple BSSID element, ordered by BSSID index.
     * Null when the element cannot be read. An empty list means it named none.
     * A profile split across elements is not reassembled.
     */
    fun mbssid(body: ByteArray, transmitted: String, ssid: String): List<ApRadio>? {
        if (body.isEmpty()) return null
        val bits = body[0].toInt() and 0xFF
        if (bits !in 1..8) return null
        val self = MacUtil.normalize(transmitted)
        val found = ArrayList<Pair<Int, ApRadio>>(4)
        var index = 1
        while (index + 2 <= body.size) {
            val id = body[index].toInt() and 0xFF
            val len = body[index + 1].toInt() and 0xFF
            index += 2
            if (len > body.size - index) break
            if (id == 0) profile(body, index, len, bits, self, ssid)?.let { found += it }
            index += len
        }
        return found.sortedBy { it.first }.map { it.second }
    }

    /**
     * Co-located neighbors from one Reduced Neighbor Report element.
     * A field whose length runs past the element stops the walk.
     */
    fun rnr(body: ByteArray, transmitted: String, ssid: String): List<ApRadio> {
        val self = MacUtil.normalize(transmitted)
        val out = ArrayList<ApRadio>(4)
        var index = 0
        while (index + 4 <= body.size) {
            val header = body[index].toInt() and 0xFF
            val length = body[index + 1].toInt() and 0xFF
            val type = header and 0x03
            val count = (header shr 4) + 1
            val operatingClass = body[index + 2].toInt() and 0xFF
            val channel = body[index + 3].toInt() and 0xFF
            index += 4
            val bytes = count * length
            if (bytes > body.size - index) break
            if (type == 0 && length > 0) {
                var field = 0
                while (field < count) {
                    neighbor(body, index + field * length, length, operatingClass, channel, self, ssid)
                        ?.let { out += it }
                    field++
                }
            }
            index += bytes
        }
        return out
    }

    /** Multiple BSSID profiles first, then new neighbor entries. At most 32. */
    fun assemble(mbssid: List<ApRadio>, neighbors: List<ApRadio>, transmitted: String): List<ApRadio> {
        val self = MacUtil.normalize(transmitted)
        val out = LinkedHashMap<String, ApRadio>(minOf(CAP, mbssid.size + neighbors.size))
        fun add(radio: ApRadio) {
            if (radio.mac.isBlank() || radio.mac == self) return
            val prev = out[radio.mac]
            if (prev == null) {
                if (out.size < CAP) out[radio.mac] = radio
            } else {
                out[radio.mac] = prefer(prev, radio)
            }
        }
        mbssid.forEach(::add)
        neighbors.forEach(::add)
        return out.values.toList()
    }

    private fun profile(
        body: ByteArray,
        start: Int,
        len: Int,
        bits: Int,
        self: String,
        ssid: String,
    ): Pair<Int, ApRadio>? {
        if (len < 2) return null
        val end = start + len
        var cursor = start + 2
        var bssidIndex: Int? = null
        var sawSsid = false
        var ssidBytes: ByteArray? = null
        while (cursor + 2 <= end) {
            val id = body[cursor].toInt() and 0xFF
            val size = body[cursor + 1].toInt() and 0xFF
            cursor += 2
            if (size > end - cursor) return null
            if (id == 0 && !sawSsid) {
                sawSsid = true
                ssidBytes = body.copyOfRange(cursor, cursor + size)
            }
            if (id == 85 && bssidIndex == null && size >= 1) {
                bssidIndex = body[cursor].toInt() and 0xFF
            }
            cursor += size
        }
        val which = bssidIndex ?: return null
        val mac = derived(self, bits, which) ?: return null
        if (mac == self) return null
        val named = ssidOf(ssidBytes, sawSsid, ssid)
        return which to ApRadio(
            mac = mac,
            name = named.name,
            sameName = named.sameName,
            nameHidden = named.nameHidden,
            onThisRadio = true,
        )
    }

    private fun neighbor(
        body: ByteArray,
        start: Int,
        length: Int,
        operatingClass: Int,
        channel: Int,
        self: String,
        ssid: String,
    ): ApRadio? {
        if (length < 7) return null
        val paramsAt = when (length) {
            8, 9 -> 7
            in 12..255 -> 11
            else -> return null
        }
        if (paramsAt >= length) return null
        val params = body[start + paramsAt].toInt() and 0xFF
        if (params and COLOCATED == 0) return null
        val mac = macAt(body, start + 1) ?: return null
        if (mac == self) return null
        return ApRadio(
            mac = mac,
            sameName = params and SAME_SSID != 0 && ssid.isNotBlank(),
            channel = channel.takeIf { it > 0 },
            band = bandOf(operatingClass),
            sameBox = true,
        )
    }

    /** n least-significant bits of the transmitted address, plus the index, mod 2^n. */
    private fun derived(transmitted: String, bits: Int, index: Int): String? {
        if (bits !in 1..8 || index <= 0) return null
        val span = 1 shl bits
        if (index >= span) return null
        val hex = transmitted.replace(":", "")
        if (hex.length != 12) return null
        val mac = hex.toLongOrNull(16) ?: return null
        val mask = (span - 1).toLong()
        val low = (mac and mask) + index
        val next = (mac and mask.inv() and 0xFFFFFFFFFFFFL) or (low and mask)
        return macAt(next)
    }

    private fun macAt(body: ByteArray, offset: Int): String? {
        if (offset + 6 > body.size) return null
        val first = body[offset].toInt() and 0xFF
        if (first and 0x01 != 0) return null
        var value = 0L
        for (i in 0 until 6) {
            value = (value shl 8) or (body[offset + i].toInt() and 0xFF).toLong()
        }
        if (value == 0L || value == 0xFFFFFFFFFFFFL) return null
        return macAt(value)
    }

    private fun macAt(value: Long): String {
        val hex = "%012X".format(value and 0xFFFFFFFFFFFFL)
        return hex.chunked(2).joinToString(":")
    }

    private data class Named(val name: String?, val sameName: Boolean, val nameHidden: Boolean)

    private fun ssidOf(bytes: ByteArray?, saw: Boolean, transmitted: String): Named {
        if (!saw) return Named(null, false, false)
        if (bytes == null || bytes.isEmpty()) return Named(null, false, true)
        val text = ssidText(bytes) ?: return Named(null, false, false)
        if (transmitted.isNotBlank() && text == transmitted) return Named(null, true, false)
        return Named(text, false, false)
    }

    private fun ssidText(bytes: ByteArray): String? {
        if (bytes.size > 32) return null
        if (bytes.any { b ->
                val c = b.toInt() and 0xFF
                c < 0x20 || c == 0x7F
            }
        ) {
            return null
        }
        val text = String(bytes, Charsets.UTF_8)
        if (text.isEmpty() || text.contains('\uFFFD')) return null
        return text
    }

    /** Operating class bands stay the English labels. Channel 0 is omitted by the caller. */
    private fun bandOf(operatingClass: Int): String? = when (operatingClass) {
        in 81..84 -> "2.4 GHz"
        in 115..130 -> "5 GHz"
        in 131..136 -> "6 GHz"
        else -> null
    }

    private fun prefer(kept: ApRadio, extra: ApRadio): ApRadio {
        val named = if (rank(extra) > rank(kept)) extra else kept
        val channel = kept.channel ?: extra.channel
        val band = when {
            kept.channel != null -> kept.band
            extra.channel != null -> extra.band
            else -> kept.band ?: extra.band
        }
        return ApRadio(
            mac = kept.mac,
            name = named.name,
            sameName = named.sameName,
            nameHidden = named.nameHidden,
            channel = channel,
            band = band,
            onThisRadio = kept.onThisRadio || extra.onThisRadio,
            sameBox = kept.sameBox || extra.sameBox,
        )
    }

    private fun rank(radio: ApRadio): Int = when {
        !radio.name.isNullOrBlank() -> 3
        radio.sameName -> 2
        radio.nameHidden -> 1
        else -> 0
    }
}
