package app.fieldwatch.domain

data class MfgRecord(
    val companyId: Int,
    val dataHex: String,
)

data class VendorIeRecord(
    val oui: String,
    val type: Int,
    val dataHex: String,
)

data class ServiceDataRecord(
    val uuid: String,
    val dataHex: String,
)

data class RadioFacts(
    val txPowerDbm: Int? = null,
    /**
     * Transmit power from this scan result, in dBm.
     * 0 is a real value. Null means Android reported none.
     * The power byte inside the advertisement stays on [txPowerDbm] when this is null.
     */
    val scanTxPowerDbm: Int? = null,
    val advFlags: Int? = null,
    val appearance: Int? = null,
    val addressType: String? = null,
    val advertisingIntervalMs: Double? = null,
    val periodicIntervalMs: Double? = null,
    /**
     * Periodic interval in Android's 1.25 ms units, for this advertisement.
     * Null when Android reported none. [periodicIntervalMs] is this times 1.25.
     * This stays on the logged hear. The session merge does not keep it.
     */
    val periodicIntervalRaw: Int? = null,
    /**
     * Nanoseconds since boot for this scan result, as decimal text.
     * Null on Wi-Fi. This stays on the logged hear. The session merge does not keep it.
     */
    val elapsedNs: String? = null,
    /**
     * True when this scan result included a scan record.
     * False when Android gave the result and no record. Null on Wi-Fi.
     * This stays on the logged hear. The session merge does not keep it.
     */
    val scanRecordPresent: Boolean? = null,
    val connectable: Boolean? = null,
    val primaryPhy: String? = null,
    val secondaryPhy: String? = null,
    /** Android advertising set. 0 is a real set. Null means Android reported none. */
    val advertisingSid: Int? = null,
    /** True for a legacy advertisement, false for extended. Null when Android did not say. */
    val legacyAdvertising: Boolean? = null,
    /**
     * True once any advertisement this session was cut short.
     * False means the advertisements reported so far were complete.
     */
    val advertisementCutShort: Boolean? = null,
    val deviceClass: Int? = null,
    val wifiStandard: String? = null,
    val channelWidth: String? = null,
    val centerFreq0: Int? = null,
    val centerFreq1: Int? = null,
    val capabilities: String? = null,
    val supportedRates: String? = null,
    val security: String? = null,
    val mfgRecords: List<MfgRecord> = emptyList(),
    val vendorIes: List<VendorIeRecord> = emptyList(),
    val serviceData: List<ServiceDataRecord> = emptyList(),
    val interworking: Interworking? = null,
    /** Maker, model, and device name from WPS. A later beacon fills a blank. */
    val wps: Wps? = null,
    /** From the packet just heard. A later successful decode replaces this whole object. */
    val homekit: HomekitFacts? = null,
    /** From the packet just heard. A later parsed FFF6 payload replaces this whole object. */
    val matter: MatterFacts? = null,
    /** From the packet just heard. A later two-byte Sidewalk beacon replaces this whole object. */
    val sidewalk: SidewalkFacts? = null,
    /**
     * Newest FCD2 header. An object ID stays until a later packet sends that ID.
     * An encrypted or non-v2 packet keeps the objects and hides them.
     */
    val bthome: BthomeFacts? = null,
    /**
     * Station count and channel utilization from the latest beacon that carried them.
     * Null means that beacon omitted the element, so the last reading stays.
     */
    val bssLoad: BssLoad? = null,
    /**
     * Other addresses named by the latest beacon that carried Multiple BSSID or a
     * Reduced Neighbor Report. Null keeps the last list. An empty list clears it.
     */
    val apRadios: List<ApRadio>? = null,
    /**
     * Country code from the latest beacon that carried a usable element 7.
     * Null means that beacon omitted it, so the last code stays.
     */
    val country: String? = null,
    /**
     * Cisco AP name from the latest beacon that carried a usable element 133.
     * Null means that beacon omitted it, so the last name stays.
     */
    val ciscoName: String? = null,
) {
    fun merge(newer: RadioFacts): RadioFacts = copy(
        txPowerDbm = newer.txPowerDbm ?: txPowerDbm,
        scanTxPowerDbm = newer.scanTxPowerDbm ?: scanTxPowerDbm,
        advFlags = newer.advFlags ?: advFlags,
        appearance = newer.appearance ?: appearance,
        addressType = newer.addressType ?: addressType,
        advertisingIntervalMs = newer.advertisingIntervalMs ?: advertisingIntervalMs,
        periodicIntervalMs = newer.periodicIntervalMs ?: periodicIntervalMs,
        periodicIntervalRaw = null,
        elapsedNs = null,
        scanRecordPresent = null,
        // Scan responses report not connectable; keep Yes once any ad was.
        connectable = when {
            connectable == true || newer.connectable == true -> true
            else -> newer.connectable ?: connectable
        },
        // Unused is a real answer on that hear. It does not clear a PHY already seen.
        primaryPhy = newer.primaryPhy?.takeUnless { it == PHY_UNUSED } ?: primaryPhy,
        secondaryPhy = newer.secondaryPhy?.takeUnless { it == PHY_UNUSED } ?: secondaryPhy,
        advertisingSid = newer.advertisingSid ?: advertisingSid,
        legacyAdvertising = newer.legacyAdvertising ?: legacyAdvertising,
        // A later complete advertisement does not restore bytes Android already cut.
        advertisementCutShort = when {
            advertisementCutShort == true || newer.advertisementCutShort == true -> true
            else -> newer.advertisementCutShort ?: advertisementCutShort
        },
        deviceClass = newer.deviceClass ?: deviceClass,
        wifiStandard = newer.wifiStandard ?: wifiStandard,
        channelWidth = newer.channelWidth ?: channelWidth,
        centerFreq0 = newer.centerFreq0 ?: centerFreq0,
        centerFreq1 = newer.centerFreq1 ?: centerFreq1,
        capabilities = newer.capabilities?.ifBlank { null } ?: capabilities,
        supportedRates = newer.supportedRates?.ifBlank { null } ?: supportedRates,
        security = newer.security?.ifBlank { null } ?: security,
        mfgRecords = mergeMfg(mfgRecords, newer.mfgRecords),
        vendorIes = mergeVendorIes(vendorIes, newer.vendorIes),
        serviceData = mergeServiceData(serviceData, newer.serviceData),
        interworking = Interworking.merge(interworking, newer.interworking),
        wps = Wps.merge(wps, newer.wps),
        homekit = newer.homekit ?: homekit,
        matter = newer.matter ?: matter,
        sidewalk = newer.sidewalk ?: sidewalk,
        bthome = when {
            newer.bthome == null -> bthome
            bthome == null -> newer.bthome
            else -> bthome.merge(newer.bthome)
        },
        bssLoad = newer.bssLoad ?: bssLoad,
        apRadios = newer.apRadios ?: apRadios,
        country = newer.country ?: country,
        ciscoName = newer.ciscoName ?: ciscoName,
    )

    companion object {
        val Empty = RadioFacts()

        /** Element 107, WPS, then an EasyMesh backhaul role. Empty when the beacon said none. */
        fun claims(ssid: String, demo: Boolean, facts: RadioFacts): List<Pair<String, String>> {
            val rows = ArrayList<Pair<String, String>>(8)
            facts.interworking?.lines(demo)?.let { rows.addAll(it) }
            facts.wps?.lines(ssid)?.let { rows.addAll(it) }
            EasyMesh.line(facts.vendorIes)?.let { rows.add(it) }
            facts.bssLoad?.lines()?.let { rows.addAll(it) }
            facts.country?.let { rows += LanguageText.text("ui.ap.country") to it }
            facts.ciscoName?.let { rows += LanguageText.text("ui.ap.name") to it }
            return rows
        }

        /** Secondary PHY when Android reports none. A blank PHY means Android did not say. */
        const val PHY_UNUSED = "unused"
    }
}

private fun mergeMfg(old: List<MfgRecord>, extra: List<MfgRecord>): List<MfgRecord> {
    if (extra.isEmpty()) return old
    if (old.isEmpty()) return extra
    val out = ArrayList<MfgRecord>(old.size + extra.size)
    out += old
    for (next in extra) {
        val prefix = next.dataHex.take(2).uppercase()
        val idx = out.indexOfFirst {
            it.companyId == next.companyId && it.dataHex.take(2).uppercase() == prefix
        }
        if (idx < 0) {
            out += next
        } else if (next.dataHex.length >= out[idx].dataHex.length) {
            out[idx] = next
        }
    }
    return if (out.size <= 8) out else out.take(8)
}

/**
 * Other vendor IEs keep the first copy whose OUI, type, and first 16 hex
 * characters match. A French plate's position sits past that prefix, so the
 * newest 6A:5C:35 type 1 replaces the stored one.
 */
private fun mergeVendorIes(old: List<VendorIeRecord>, extra: List<VendorIeRecord>): List<VendorIeRecord> {
    if (extra.isEmpty()) return old
    val out = ArrayList<VendorIeRecord>(12)
    val seen = HashSet<Triple<String, Int, String>>(12)
    var frenchAt = -1
    for (ie in old + extra) {
        if (FrenchRid.isPlate(ie)) {
            if (frenchAt >= 0) {
                out[frenchAt] = ie
            } else if (out.size < 12) {
                frenchAt = out.size
                out += ie
            }
            continue
        }
        if (!seen.add(Triple(ie.oui, ie.type, ie.dataHex.take(16)))) continue
        if (out.size < 12) out += ie
    }
    return out
}

private fun mergeServiceData(old: List<ServiceDataRecord>, extra: List<ServiceDataRecord>): List<ServiceDataRecord> {
    if (extra.isEmpty()) return old
    val by = LinkedHashMap<String, ServiceDataRecord>()
    old.forEach { by[serviceDataMergeKey(it)] = it }
    extra.forEach { rec ->
        val key = serviceDataMergeKey(rec)
        val prev = by[key]
        if (prev == null || rec.dataHex.length >= prev.dataHex.length) by[key] = rec
    }
    return by.values.toList()
}

/** Eddystone FEAA rotates UID / URL / TLM; keep one slot per frame type. */
private fun serviceDataMergeKey(rec: ServiceDataRecord): String {
    val uuidHex = rec.uuid.filter { it.isLetterOrDigit() }.uppercase()
    val short = when {
        uuidHex.length == 4 -> uuidHex
        uuidHex.length == 32 && uuidHex.startsWith("0000") -> uuidHex.substring(4, 8)
        else -> uuidHex
    }
    if (short == "FEAA") {
        val frame = rec.dataHex.filter { it.isLetterOrDigit() }.uppercase().take(2)
        if (frame.length == 2) return "FEAA:$frame"
    }
    return uuidHex.ifBlank { rec.uuid }
}

fun ByteArray.toHexUpper(): String = joinToString("") { "%02X".format(it) }

fun String.hexSpaced(): String = chunked(2).joinToString(" ")

/**
 * Privacy mode shows this instead of raw advertisement hex.
 * A coordinate uses the same word. The byte count stays when the row label does not already have it.
 */
fun maskedRawBytes(hex: String, withByteCount: Boolean): String {
    if (!withByteCount) return "masked"
    return "${hex.length / 2} bytes, masked"
}
