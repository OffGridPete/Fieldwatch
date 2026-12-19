package app.fieldwatch.radio

import android.net.wifi.ScanResult
import android.os.Build
import app.fieldwatch.domain.ApRadio
import app.fieldwatch.domain.ApRadios
import app.fieldwatch.domain.BssLoad
import app.fieldwatch.domain.FrenchRid
import app.fieldwatch.domain.Interworking
import app.fieldwatch.domain.VendorIeRecord
import app.fieldwatch.domain.Wps
import app.fieldwatch.domain.toHexUpper
import java.util.Locale

object WifiIeParser {
    data class Parsed(
        val rates: String? = null,
        val security: String? = null,
        val vendorIes: List<VendorIeRecord> = emptyList(),
        val channelFromDs: Int? = null,
        val interworking: Interworking? = null,
        val wps: Wps? = null,
        val bssLoad: BssLoad? = null,
        /** Null when this frame named no other radios. An empty list means it named none. */
        val apRadios: List<ApRadio>? = null,
        /** Two-letter country code from element 7. Null when that element was absent or unusable. */
        val country: String? = null,
        /** Cisco AP name from element 133. Null when that element was absent or unusable. */
        val ciscoName: String? = null,
    )

    /** One raw information element: element id + payload bytes. */
    class Ie(val id: Int, val bytes: ByteArray)

    fun parse(result: ScanResult, ssid: String = ""): Parsed {
        if (Build.VERSION.SDK_INT < 30) {
            return Parsed(security = result.capabilities?.ifBlank { null })
        }
        val ies = runCatching { result.informationElements }.getOrNull() ?: return Parsed(
            security = result.capabilities?.ifBlank { null },
        )
        val raw = ies.mapNotNull { ie ->
            val id = runCatching { ie.id }.getOrDefault(-1)
            val bytes = ieBytes(ie) ?: return@mapNotNull null
            Ie(id, bytes)
        }
        return parseIes(raw, result.capabilities, result.BSSID.orEmpty(), ssid)
    }

    /** Pure decode of a captured IE set — unit tests feed frames without a ScanResult. */
    fun parseIes(
        ies: List<Ie>,
        capabilities: String?,
        bssid: String = "",
        ssid: String = "",
    ): Parsed {
        val rates = ArrayList<String>(16)
        val vendor = ArrayList<VendorIeRecord>(4)
        val sec = ArrayList<String>(4)
        var ds: Int? = null
        var interworking: Interworking? = null
        var wps: Wps? = null
        var bssLoad: BssLoad? = null
        var country: String? = null
        var ciscoName: String? = null
        val mbssid = ArrayList<ApRadio>(4)
        val neighbors = ArrayList<ApRadio>(4)
        var namedRadios = false
        ies.forEach { ie ->
            val id = ie.id
            val bytes = ie.bytes
            when (id) {
                1, 50 -> rates += decodeRates(bytes)
                3 -> if (bytes.isNotEmpty()) ds = bytes[0].toInt() and 0xFF
                7 -> countryCode(bytes)?.let { country = it }
                11 -> BssLoad.parse(bytes)?.let { bssLoad = it }
                48 -> rsnSummary(bytes)?.let { sec += it }
                71 -> ApRadios.mbssid(bytes, bssid, ssid)?.let {
                    namedRadios = true
                    mbssid += it
                }
                133 -> ciscoApName(bytes)?.let { ciscoName = it }
                107 -> interworking = Interworking.merge(
                    interworking,
                    runCatching { Interworking.parse(bytes) }.getOrNull(),
                )
                221 -> if (bytes.size >= 3) {
                    val oui = "%02X:%02X:%02X".format(
                        bytes[0].toInt() and 0xFF,
                        bytes[1].toInt() and 0xFF,
                        bytes[2].toInt() and 0xFF,
                    )
                    val type = if (bytes.size > 3) bytes[3].toInt() and 0xFF else 0
                    val payload = if (bytes.size > 4) {
                        bytes.copyOfRange(4, bytes.size.coerceAtMost(4 + 200))
                    } else {
                        ByteArray(0)
                    }
                    vendor += VendorIeRecord(oui, type, payload.toHexUpper())
                    if (oui == "00:50:F2" && type == 1) {
                        wpaSummary(bytes)?.let { sec += it }
                    }
                    if (oui == "00:50:F2" && type == 4 && bytes.size > 4) {
                        val body = bytes.copyOfRange(4, bytes.size.coerceAtMost(4 + 512))
                        wps = Wps.merge(wps, Wps.parse(body))
                    }
                }
                201 -> {
                    namedRadios = true
                    neighbors += ApRadios.rnr(bytes, bssid, ssid)
                }
            }
        }
        val cap = capabilities.orEmpty()
        if (sec.isEmpty() && cap.isNotBlank()) sec += cap
        return Parsed(
            rates = rates.distinct().joinToString(" ").ifBlank { null },
            security = sec.distinct().joinToString(" · ").ifBlank { cap.ifBlank { null } },
            vendorIes = collapseVendorIes(vendor),
            channelFromDs = ds,
            interworking = interworking,
            wps = wps,
            bssLoad = bssLoad,
            apRadios = if (namedRadios) ApRadios.assemble(mbssid, neighbors, bssid) else null,
            country = country,
            ciscoName = ciscoName,
        )
    }

    /** Element 7. The first two octets are the country code. A short or non-letter body is absent. */
    private fun countryCode(bytes: ByteArray): String? {
        if (bytes.size < 2) return null
        val a = bytes[0].toInt() and 0xFF
        val b = bytes[1].toInt() and 0xFF
        if (!letter(a) || !letter(b)) return null
        return "${a.toChar()}${b.toChar()}".uppercase(Locale.US)
    }

    private fun letter(code: Int): Boolean =
        code in 'A'.code..'Z'.code || code in 'a'.code..'z'.code

    /**
     * Element 133. The body is the AP name. A control, a bad decode, or a
     * name over 32 characters is absent, so an earlier name stays.
     */
    private fun ciscoApName(bytes: ByteArray): String? {
        if (bytes.isEmpty() || bytes.size > 32) return null
        if (bytes.any { b ->
                val c = b.toInt() and 0xFF
                c < 0x20 || c == 0x7F
            }
        ) {
            return null
        }
        val raw = String(bytes, Charsets.UTF_8).trim()
        if (raw.isEmpty() || raw.length > 32 || raw.contains('\uFFFD')) return null
        if (raw.any { it.isISOControl() }) return null
        return raw
    }

    /**
     * One slot per OUI and type. The first copy stays, except a French plate:
     * the later element in the same beacon replaces it.
     */
    private fun collapseVendorIes(vendor: List<VendorIeRecord>): List<VendorIeRecord> {
        val out = ArrayList<VendorIeRecord>(minOf(12, vendor.size))
        var frenchAt = -1
        for (ie in vendor) {
            if (FrenchRid.isPlate(ie)) {
                if (frenchAt >= 0) {
                    out[frenchAt] = ie
                } else if (out.size < 12) {
                    frenchAt = out.size
                    out += ie
                }
                continue
            }
            if (out.any { it.oui == ie.oui && it.type == ie.type }) continue
            if (out.size < 12) out += ie
        }
        return out
    }

    fun wifiStandardLabel(result: ScanResult): String? {
        if (Build.VERSION.SDK_INT < 30) return null
        return when (result.wifiStandard) {
            ScanResult.WIFI_STANDARD_UNKNOWN -> null
            ScanResult.WIFI_STANDARD_LEGACY -> "802.11a/b/g"
            ScanResult.WIFI_STANDARD_11N -> "802.11n"
            ScanResult.WIFI_STANDARD_11AC -> "802.11ac"
            ScanResult.WIFI_STANDARD_11AX -> "802.11ax"
            ScanResult.WIFI_STANDARD_11AD -> "802.11ad"
            else -> if (Build.VERSION.SDK_INT >= 33 && result.wifiStandard == ScanResult.WIFI_STANDARD_11BE) {
                "802.11be"
            } else null
        }
    }

    fun channelWidthLabel(result: ScanResult): String? {
        if (Build.VERSION.SDK_INT < 23) return null
        return when (result.channelWidth) {
            ScanResult.CHANNEL_WIDTH_20MHZ -> "20 MHz"
            ScanResult.CHANNEL_WIDTH_40MHZ -> "40 MHz"
            ScanResult.CHANNEL_WIDTH_80MHZ -> "80 MHz"
            ScanResult.CHANNEL_WIDTH_160MHZ -> "160 MHz"
            ScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> "80+80 MHz"
            else -> if (Build.VERSION.SDK_INT >= 33 && result.channelWidth == ScanResult.CHANNEL_WIDTH_320MHZ) {
                "320 MHz"
            } else null
        }
    }

    private fun decodeRates(bytes: ByteArray): List<String> = bytes.map { b ->
        val raw = b.toInt() and 0xFF
        val basic = raw and 0x80 != 0
        val mbps = (raw and 0x7F) / 2.0
        val label = if (mbps == mbps.toInt().toDouble()) "${mbps.toInt()}" else mbps.toString()
        if (basic) "$label*" else label
    }

    private fun rsnSummary(bytes: ByteArray): String? {
        if (bytes.size < 8) return null
        var o = 0
        val ver = u16(bytes, o); o += 2
        if (ver != 1) return "RSN v$ver"
        val group = cipherSuite(bytes, o); o += 4
        if (o + 2 > bytes.size) return "RSN $group"
        val pc = u16(bytes, o); o += 2
        val pairwise = ArrayList<String>(pc)
        repeat(pc) {
            if (o + 4 > bytes.size) return@repeat
            pairwise += cipherSuite(bytes, o); o += 4
        }
        if (o + 2 > bytes.size) return "RSN $group / ${pairwise.joinToString(",")}"
        val ac = u16(bytes, o); o += 2
        val akm = ArrayList<String>(ac)
        repeat(ac) {
            if (o + 4 > bytes.size) return@repeat
            akm += akmSuite(bytes, o); o += 4
        }
        return buildString {
            append("RSN ")
            append(akm.joinToString("/").ifBlank { "AKM?" })
            append(" ")
            append(pairwise.joinToString("/").ifBlank { group })
            if (group.isNotBlank()) append(" (group $group)")
        }
    }

    private fun wpaSummary(bytes: ByteArray): String? {
        if (bytes.size < 10) return "WPA"
        var o = 4
        val ver = u16(bytes, o); o += 2
        if (ver != 1) return "WPA v$ver"
        val group = cipherSuite(bytes, o); o += 4
        if (o + 2 > bytes.size) return "WPA $group"
        val pc = u16(bytes, o); o += 2
        val pairwise = ArrayList<String>(pc)
        repeat(pc) {
            if (o + 4 > bytes.size) return@repeat
            pairwise += cipherSuite(bytes, o); o += 4
        }
        return "WPA ${pairwise.joinToString("/").ifBlank { group }}"
    }

    private fun cipherSuite(bytes: ByteArray, offset: Int): String {
        val (oui, type) = ouiType(bytes, offset) ?: return "?"
        if (oui == "000FAC" || oui == "0050F2") {
            return when (type) {
                0 -> "Group"
                1 -> "WEP-40"
                2 -> "TKIP"
                4 -> "CCMP"
                5 -> "WEP-104"
                6 -> "BIP"
                8 -> "GCMP"
                9 -> "GCMP-256"
                10 -> "CCMP-256"
                else -> "cipher $type"
            }
        }
        return "$oui/$type"
    }

    private fun akmSuite(bytes: ByteArray, offset: Int): String {
        val (oui, type) = ouiType(bytes, offset) ?: return "?"
        if (oui == "000FAC") {
            return when (type) {
                1 -> "802.1X"
                2 -> "PSK"
                3 -> "FT-802.1X"
                4 -> "FT-PSK"
                5 -> "802.1X-SHA256"
                6 -> "PSK-SHA256"
                8 -> "SAE"
                9 -> "FT-SAE"
                11 -> "SUITE-B"
                12 -> "SUITE-B-192"
                18 -> "OWE"
                else -> "AKM $type"
            }
        }
        return "$oui/$type"
    }

    private fun ouiType(bytes: ByteArray, offset: Int): Pair<String, Int>? {
        if (offset + 4 > bytes.size) return null
        val oui = "%02X%02X%02X".format(
            bytes[offset].toInt() and 0xFF,
            bytes[offset + 1].toInt() and 0xFF,
            bytes[offset + 2].toInt() and 0xFF,
        )
        return oui to (bytes[offset + 3].toInt() and 0xFF)
    }

    private fun u16(bytes: ByteArray, offset: Int): Int {
        if (offset + 1 >= bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun ieBytes(ie: ScanResult.InformationElement): ByteArray? {
        val raw = runCatching { ie.bytes }.getOrNull() ?: return null
        val copy = ByteArray(raw.remaining())
        raw.duplicate().get(copy)
        return copy
    }
}
