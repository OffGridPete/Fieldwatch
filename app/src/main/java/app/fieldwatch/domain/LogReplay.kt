package app.fieldwatch.domain

/**
 * One unique radio collapsed from many log rows. Re-match with the current
 * catalog — do not trust the write-time fleets column.
 */
data class LogRadio(
    val kind: RadioKind,
    val mac: String,
    val name: String,
    val vendor: String?,
    val manufacturerId: Int?,
    val manufacturerDataHex: String,
    val serviceUuids: List<String>,
    val vendorIeOuis: List<String>,
    val randomized: Boolean,
    val hiddenSsid: Boolean,
    val rssi: Int,
    val firstSeen: Long,
    val lastSeen: Long,
    val hits: Int,
    val channel: Int = 0,
    val frequencyMhz: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val key: String get() = "${kind.name}:$mac"
    val hasPosition: Boolean get() = latitude != null && longitude != null

    /** Enough for a catalog re-match. The log has no raw advertisement and no stored fleet ids. */
    fun toSighting(): Sighting = Sighting(
        key = key,
        kind = kind,
        mac = mac,
        name = name,
        rssi = rssi,
        rssiMin = rssi,
        rssiMax = rssi,
        channel = channel,
        frequencyMhz = frequencyMhz,
        vendor = vendor,
        randomized = randomized,
        hiddenSsid = hiddenSsid,
        serviceUuids = serviceUuids,
        manufacturerId = manufacturerId,
        manufacturerDataHex = manufacturerDataHex,
        rawHex = "",
        extras = "",
        firstSeen = firstSeen,
        lastSeen = lastSeen,
        hitCount = hits,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
        latitude = latitude,
        longitude = longitude,
        vendorIeOuis = vendorIeOuis,
    )
}

/** Parse rotating / exported Fieldwatch logs into unique radios. */
object LogReplay {
    /** Hex characters kept from the advertisement. Matches the copy already on the phone. */
    internal const val ADVERTISEMENT_HEX_MAX = 1024

    /** Hex characters kept from the manufacturer payload. Matches the copy already on the phone. */
    internal const val MANUFACTURER_HEX_MAX = 512

    /**
     * Log field `raw`. The advertisement when the phone has one. Older rows stored the
     * manufacturer payload here and cut it at 160 hex characters.
     */
    fun advertisementField(rawHex: String, manufacturerDataHex: String): String =
        rawHex.take(ADVERTISEMENT_HEX_MAX).ifBlank { manufacturerDataHex.take(MANUFACTURER_HEX_MAX) }

    /** Log field `mfg_hex`. Empty when the packet had no manufacturer data. */
    fun manufacturerField(manufacturerDataHex: String): String =
        manufacturerDataHex.take(MANUFACTURER_HEX_MAX)

    /**
     * Bluetooth channel and frequency are not measured. Android does not report
     * the advertising channel. JSON null keeps a blank cell from coming back as 0.
     */
    fun channelField(kind: RadioKind, channel: Int): Any =
        if (kind == RadioKind.BLE) org.json.JSONObject.NULL else channel

    fun freqField(kind: RadioKind, frequencyMhz: Int): Any =
        if (kind == RadioKind.BLE) org.json.JSONObject.NULL else frequencyMhz

    fun csvChannel(kind: RadioKind, channel: Int): String =
        if (kind == RadioKind.BLE) "" else channel.toString()

    fun csvFreq(kind: RadioKind, frequencyMhz: Int): String =
        if (kind == RadioKind.BLE) "" else frequencyMhz.toString()

    private fun loggedIntOrNull(raw: String): Any {
        val text = raw.trim()
        if (text.isEmpty()) return org.json.JSONObject.NULL
        return text.toIntOrNull() ?: 0
    }

    private fun loggedIntCell(obj: org.json.JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        return obj.optInt(key, 0).toString()
    }

    private fun manufacturerFromLog(hasMfgHex: Boolean, mfgHex: String, raw: String): String =
        if (hasMfgHex) mfgHex else raw

    fun parse(text: String): List<LogRadio> {
        val acc = LinkedHashMap<String, LogRadio>()
        val trimmed = text.replace("\u0000", "")
        val json = trimmed.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            ?.startsWith("{") == true
        ingest(trimmed.lineSequence(), json, acc)
        return acc.values.toList()
    }

    fun ingest(
        lines: Sequence<String>,
        json: Boolean,
        acc: MutableMap<String, LogRadio>,
    ) {
        var header: List<String>? = null
        lines.forEach { raw ->
            val line = raw.replace("\u0000", "").trimEnd('\r')
            if (line.isBlank()) return@forEach
            if (json) {
                if (!line.startsWith("{")) return@forEach
                ingestJson(line, acc)
                return@forEach
            }
            if (header == null) {
                if (line.startsWith("timestamp")) {
                    header = line.split(',')
                    return@forEach
                }
                header = DEFAULT_CSV_HEADER
            }
            ingestCsv(line, header!!, acc)
        }
    }

    private fun ingestCsv(line: String, header: List<String>, acc: MutableMap<String, LogRadio>) {
        val cols = line.split(',')
        fun col(name: String): String {
            val i = header.indexOf(name)
            if (i < 0 || i >= cols.size) return ""
            return cols[i]
        }
        val kind = runCatching { RadioKind.valueOf(col("kind").trim()) }.getOrNull() ?: return
        val mac = MacUtil.normalize(col("mac"))
        if (mac.isBlank()) return
        val flags = col("flags").uppercase()
        val uuids = col("uuids").split('|', ',').map { it.trim() }.filter { it.isNotEmpty() }
        val ies = col("vendor_ie").split('|').map { it.trim() }.filter { it.isNotEmpty() }
            .map { MacUtil.normalize(it) }
        val mfgRaw = col("mfg").trim()
        val mfg = mfgRaw.toIntOrNull(16) ?: mfgRaw.toIntOrNull()
        val ts = col("timestamp").toLongOrNull() ?: 0L
        val mfgHexIndex = header.indexOf("mfg_hex")
        val raw = col("raw").trim()
        merge(
            acc,
            LogRadio(
                kind = kind,
                mac = mac,
                name = col("name").trim(),
                vendor = col("vendor").trim().ifBlank { null },
                manufacturerId = mfg,
                manufacturerDataHex = manufacturerFromLog(
                    hasMfgHex = mfgHexIndex >= 0 && mfgHexIndex < cols.size,
                    mfgHex = col("mfg_hex").trim(),
                    raw = raw,
                ),
                serviceUuids = uuids,
                vendorIeOuis = ies,
                randomized = flags.contains("RAND") || MacUtil.isRandomized(mac),
                hiddenSsid = flags.contains("HIDDEN"),
                rssi = col("rssi").toIntOrNull() ?: -100,
                firstSeen = ts,
                lastSeen = ts,
                hits = 1,
                channel = col("channel").toIntOrNull() ?: 0,
                frequencyMhz = col("freq").toIntOrNull() ?: 0,
                latitude = col("lat").toDoubleOrNull(),
                longitude = col("lon").toDoubleOrNull(),
            ),
        )
    }

    private fun ingestJson(line: String, acc: MutableMap<String, LogRadio>) {
        val obj = runCatching { org.json.JSONObject(line) }.getOrNull() ?: return
        fun str(key: String) = obj.optString(key, "")
        val kind = runCatching { RadioKind.valueOf(str("kind")) }.getOrNull() ?: return
        val mac = MacUtil.normalize(str("mac"))
        if (mac.isBlank()) return
        val uuids = str("uuids").split(',', '|').map { it.trim() }.filter { it.isNotEmpty() }
        val ies = str("vendor_ie").split('|').map { it.trim() }.filter { it.isNotEmpty() }
            .map { MacUtil.normalize(it) }
        val mfg = when {
            !obj.has("mfg") || obj.isNull("mfg") -> null
            else -> {
                val n = obj.optInt("mfg", Int.MIN_VALUE)
                if (n != Int.MIN_VALUE) n else str("mfg").toIntOrNull(16)
            }
        }
        val ts = obj.optLong("ts", 0L)
        val rand = obj.optBoolean("rand", MacUtil.isRandomized(mac))
        val raw = str("raw")
        merge(
            acc,
            LogRadio(
                kind = kind,
                mac = mac,
                name = str("name"),
                vendor = str("vendor").ifBlank { null },
                manufacturerId = mfg,
                manufacturerDataHex = manufacturerFromLog(
                    hasMfgHex = obj.has("mfg_hex") && !obj.isNull("mfg_hex"),
                    mfgHex = str("mfg_hex"),
                    raw = raw,
                ),
                serviceUuids = uuids,
                vendorIeOuis = ies,
                randomized = rand,
                hiddenSsid = obj.optBoolean("hidden", false),
                rssi = obj.optInt("rssi", -100),
                firstSeen = ts,
                lastSeen = ts,
                hits = 1,
                channel = obj.optInt("channel", 0),
                frequencyMhz = obj.optInt("freq", 0),
                latitude = obj.optDouble("lat").takeIf { obj.has("lat") && !obj.isNull("lat") },
                longitude = obj.optDouble("lon").takeIf { obj.has("lon") && !obj.isNull("lon") },
            ),
        )
    }

    private fun merge(acc: MutableMap<String, LogRadio>, row: LogRadio) {
        val prev = acc[row.key]
        if (prev == null) {
            acc[row.key] = row
            return
        }
        acc[row.key] = prev.copy(
            name = row.name.ifBlank { prev.name },
            vendor = row.vendor ?: prev.vendor,
            manufacturerId = row.manufacturerId ?: prev.manufacturerId,
            manufacturerDataHex = row.manufacturerDataHex.ifBlank { prev.manufacturerDataHex },
            serviceUuids = (prev.serviceUuids + row.serviceUuids).distinct(),
            vendorIeOuis = (prev.vendorIeOuis + row.vendorIeOuis).distinct(),
            randomized = prev.randomized || row.randomized,
            hiddenSsid = prev.hiddenSsid || row.hiddenSsid,
            rssi = row.rssi,
            firstSeen = if (prev.firstSeen == 0L) row.firstSeen else minOf(prev.firstSeen, row.firstSeen),
            lastSeen = maxOf(prev.lastSeen, row.lastSeen),
            hits = prev.hits + row.hits,
            channel = if (row.channel != 0) row.channel else prev.channel,
            frequencyMhz = if (row.frequencyMhz != 0) row.frequencyMhz else prev.frequencyMhz,
            latitude = row.latitude ?: prev.latitude,
            longitude = row.longitude ?: prev.longitude,
        )
    }

    internal val DEFAULT_CSV_HEADER = listOf(
        "timestamp", "iso", "kind", "mac", "name", "rssi", "channel", "freq",
        "oui", "vendor", "fleets", "mfg", "uuids", "flags", "raw", "lat", "lon", "vendor_ie",
    )

    fun lineKind(line: String, json: Boolean, header: List<String> = DEFAULT_CSV_HEADER): RadioKind? {
        if (json) {
            val obj = runCatching { org.json.JSONObject(line) }.getOrNull() ?: return null
            return runCatching { RadioKind.valueOf(obj.optString("kind")) }.getOrNull()
        }
        val cols = line.split(',')
        val i = header.indexOf("kind")
        if (i < 0 || i >= cols.size) return null
        return runCatching { RadioKind.valueOf(cols[i].trim()) }.getOrNull()
    }

    /** KIND:MAC, using the same address form as [LogRadio.key]. Null when the line has no radio. */
    fun lineKey(line: String, json: Boolean, header: List<String> = DEFAULT_CSV_HEADER): String? {
        if (json) {
            val obj = runCatching { org.json.JSONObject(line) }.getOrNull() ?: return null
            val kind = runCatching { RadioKind.valueOf(obj.optString("kind")) }.getOrNull() ?: return null
            val mac = MacUtil.normalize(obj.optString("mac"))
            if (mac.isBlank()) return null
            return "${kind.name}:$mac"
        }
        val cols = line.split(',')
        val kindI = header.indexOf("kind")
        val macI = header.indexOf("mac")
        if (kindI < 0 || macI < 0 || kindI >= cols.size || macI >= cols.size) return null
        val kind = runCatching { RadioKind.valueOf(cols[kindI].trim()) }.getOrNull() ?: return null
        val mac = MacUtil.normalize(cols[macI])
        if (mac.isBlank()) return null
        return "${kind.name}:$mac"
    }

    /** One CSV data line → JSONL object (no trailing newline). */
    fun csvRowToJson(line: String, header: List<String> = DEFAULT_CSV_HEADER): String? {
        val cols = line.split(',')
        if (cols.size < 5) return null
        fun col(name: String): String {
            val i = header.indexOf(name)
            if (i < 0 || i >= cols.size) return ""
            return cols[i]
        }
        val kind = col("kind").trim()
        if (kind != "WIFI" && kind != "BLE") return null
        val flags = col("flags").uppercase()
        val obj = org.json.JSONObject()
            .put("ts", col("timestamp").toLongOrNull() ?: 0L)
            .put("iso", col("iso"))
            .put("kind", kind)
            .put("mac", col("mac"))
            .put("name", col("name"))
            .put("rssi", col("rssi").toIntOrNull() ?: -100)
            .put("channel", loggedIntOrNull(col("channel")))
            .put("freq", loggedIntOrNull(col("freq")))
            .put("oui", col("oui"))
            .put("vendor", col("vendor").ifBlank { org.json.JSONObject.NULL })
            .put("fleets", col("fleets"))
        val mfgRaw = col("mfg").trim()
        val mfg = mfgRaw.toIntOrNull(16) ?: mfgRaw.toIntOrNull()
        if (mfg != null) obj.put("mfg", mfg) else obj.put("mfg", org.json.JSONObject.NULL)
        obj.put("uuids", col("uuids").replace('|', ','))
            .put("raw", col("raw"))
            .put("vendor_ie", col("vendor_ie"))
            .put("rand", flags.contains("RAND"))
            .put("hidden", flags.contains("HIDDEN"))
        val mfgHexIndex = header.indexOf("mfg_hex")
        if (mfgHexIndex >= 0 && mfgHexIndex < cols.size) obj.put("mfg_hex", col("mfg_hex"))
        putAdvertisementFromCsv(obj, ::col, header, cols.size)
        val lat = col("lat").trim()
        val lon = col("lon").trim()
        if (lat.isNotEmpty()) obj.put("lat", lat.toDoubleOrNull() ?: lat) else obj.put("lat", org.json.JSONObject.NULL)
        if (lon.isNotEmpty()) obj.put("lon", lon.toDoubleOrNull() ?: lon) else obj.put("lon", org.json.JSONObject.NULL)
        return obj.toString()
    }

    /** One JSONL object → CSV data line (no trailing newline). */
    fun jsonRowToCsv(line: String): String? {
        val obj = runCatching { org.json.JSONObject(line) }.getOrNull() ?: return null
        val kind = obj.optString("kind").trim()
        if (kind != "WIFI" && kind != "BLE") return null
        fun str(key: String) = obj.optString(key, "")
        val flags = buildString {
            if (obj.optBoolean("rand", false)) append("RAND ")
            if (obj.optBoolean("hidden", false)) append("HIDDEN ")
        }.trim()
        val mfg = when {
            !obj.has("mfg") || obj.isNull("mfg") -> ""
            else -> {
                val n = obj.optInt("mfg", Int.MIN_VALUE)
                if (n != Int.MIN_VALUE) n.toString(16).uppercase() else str("mfg")
            }
        }
        fun coord(key: String): String {
            if (!obj.has(key) || obj.isNull(key)) return ""
            val d = obj.optDouble(key, Double.NaN)
            return if (d.isNaN()) str(key) else String.format(java.util.Locale.US, "%.6f", d)
        }
        val uuids = str("uuids").replace(',', '|')
        val raw = str("raw")
        val mfgHex = if (obj.has("mfg_hex") && !obj.isNull("mfg_hex")) str("mfg_hex") else raw
        return (listOf(
            obj.optLong("ts", 0L).toString(),
            str("iso"),
            kind,
            str("mac"),
            CsvCells.plain(str("name")),
            obj.optInt("rssi", -100).toString(),
            loggedIntCell(obj, "channel"),
            loggedIntCell(obj, "freq"),
            str("oui"),
            CsvCells.plain(str("vendor")),
            CsvCells.plain(str("fleets")),
            mfg,
            uuids,
            flags,
            raw,
            coord("lat"),
            coord("lon"),
            str("vendor_ie"),
            mfgHex,
        ) + advertisementCsvCells(obj)).joinToString(",")
    }

    /**
     * This advertisement, not the session merge. A missing value is left out.
     * 0 is a real advertising set and a real transmit power.
     * Unused secondary PHY is written. A blank PHY means Android did not say.
     * Elapsed time is decimal text. 0 nanoseconds is a real time.
     */
    fun putAdvertisement(obj: org.json.JSONObject, facts: RadioFacts) {
        facts.advertisingSid?.let { obj.put("adv_sid", it) }
        facts.legacyAdvertising?.let { obj.put("adv_legacy", it) }
        facts.advertisementCutShort?.let { obj.put("adv_truncated", it) }
        facts.primaryPhy?.let { obj.put("adv_phy", it) }
        facts.secondaryPhy?.let { obj.put("adv_phy2", it) }
        facts.connectable?.let { obj.put("adv_connectable", it) }
        facts.scanTxPowerDbm?.let { obj.put("adv_tx", it) }
        facts.periodicIntervalMs?.let { obj.put("adv_periodic", it) }
        facts.elapsedNs?.let { obj.put("adv_elapsed_ns", it) }
        facts.scanRecordPresent?.let { obj.put("adv_record", it) }
        facts.periodicIntervalRaw?.let { obj.put("adv_periodic_raw", it) }
    }

    /** CSV cells for [putAdvertisement]. Empty when that advertisement did not say. */
    fun advertisementCsvCells(obj: org.json.JSONObject): List<String> = listOf(
        advertisementSidCell(obj),
        advertisementTypeCell(obj),
        advertisementDataCell(obj),
        advertisementTextCell(obj, "adv_phy"),
        advertisementTextCell(obj, "adv_phy2"),
        advertisementConnectableCell(obj),
        advertisementTxCell(obj),
        advertisementPeriodicCell(obj),
        advertisementElapsedCell(obj),
        advertisementRecordCell(obj),
        advertisementPeriodicRawCell(obj),
    )

    fun advertisementCsvCells(facts: RadioFacts): List<String> {
        val obj = org.json.JSONObject()
        putAdvertisement(obj, facts)
        return advertisementCsvCells(obj)
    }

    private fun advertisementSidCell(obj: org.json.JSONObject): String {
        if (!obj.has("adv_sid") || obj.isNull("adv_sid")) return ""
        return obj.optInt("adv_sid", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }?.toString()
            ?: obj.optString("adv_sid", "")
    }

    private fun advertisementTypeCell(obj: org.json.JSONObject): String = when {
        !obj.has("adv_legacy") || obj.isNull("adv_legacy") -> ""
        obj.optBoolean("adv_legacy", false) -> "legacy"
        else -> "extended"
    }

    private fun advertisementDataCell(obj: org.json.JSONObject): String = when {
        !obj.has("adv_truncated") || obj.isNull("adv_truncated") -> ""
        obj.optBoolean("adv_truncated", false) -> "cut short"
        else -> "complete"
    }

    /** Restore JSON booleans from a CSV row. Omitted columns stay omitted. */
    fun putAdvertisementFromCsv(
        obj: org.json.JSONObject,
        col: (String) -> String,
        header: List<String>,
        width: Int,
    ) {
        fun present(name: String) = header.indexOf(name).let { it >= 0 && it < width }
        if (present("adv_sid")) {
            val sid = col("adv_sid").trim()
            sid.toIntOrNull()?.let { obj.put("adv_sid", it) }
        }
        if (present("adv_type")) {
            when (col("adv_type").trim()) {
                "legacy" -> obj.put("adv_legacy", true)
                "extended" -> obj.put("adv_legacy", false)
            }
        }
        if (present("adv_data")) {
            when (col("adv_data").trim()) {
                "cut short" -> obj.put("adv_truncated", true)
                "complete" -> obj.put("adv_truncated", false)
            }
        }
        if (present("adv_phy")) {
            val phy = col("adv_phy").trim()
            if (phy.isNotEmpty()) obj.put("adv_phy", phy)
        }
        if (present("adv_phy2")) {
            val phy = col("adv_phy2").trim()
            if (phy.isNotEmpty()) obj.put("adv_phy2", phy)
        }
        if (present("adv_connectable")) {
            when (col("adv_connectable").trim()) {
                "yes" -> obj.put("adv_connectable", true)
                "no" -> obj.put("adv_connectable", false)
            }
        }
        if (present("adv_tx")) {
            col("adv_tx").trim().toIntOrNull()?.let { obj.put("adv_tx", it) }
        }
        if (present("adv_periodic")) {
            col("adv_periodic").trim().toDoubleOrNull()?.let { obj.put("adv_periodic", it) }
        }
        if (present("adv_elapsed_ns")) {
            val elapsed = col("adv_elapsed_ns").trim()
            if (elapsed.isNotEmpty()) obj.put("adv_elapsed_ns", elapsed)
        }
        if (present("adv_record")) {
            when (col("adv_record").trim()) {
                "yes" -> obj.put("adv_record", true)
                "no" -> obj.put("adv_record", false)
            }
        }
        if (present("adv_periodic_raw")) {
            col("adv_periodic_raw").trim().toIntOrNull()?.let { obj.put("adv_periodic_raw", it) }
        }
    }

    private fun advertisementTextCell(obj: org.json.JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        return obj.optString(key, "")
    }

    private fun advertisementConnectableCell(obj: org.json.JSONObject): String = when {
        !obj.has("adv_connectable") || obj.isNull("adv_connectable") -> ""
        obj.optBoolean("adv_connectable", false) -> "yes"
        else -> "no"
    }

    private fun advertisementTxCell(obj: org.json.JSONObject): String {
        if (!obj.has("adv_tx") || obj.isNull("adv_tx")) return ""
        val n = obj.optInt("adv_tx", Int.MIN_VALUE)
        return if (n != Int.MIN_VALUE) n.toString() else obj.optString("adv_tx", "")
    }

    private fun advertisementPeriodicCell(obj: org.json.JSONObject): String {
        if (!obj.has("adv_periodic") || obj.isNull("adv_periodic")) return ""
        val n = obj.optDouble("adv_periodic", Double.NaN)
        if (n.isNaN()) return obj.optString("adv_periodic", "")
        val text = String.format(java.util.Locale.US, "%.2f", n)
        return text.trimEnd('0').trimEnd('.')
    }

    private fun advertisementElapsedCell(obj: org.json.JSONObject): String {
        if (!obj.has("adv_elapsed_ns") || obj.isNull("adv_elapsed_ns")) return ""
        return obj.optString("adv_elapsed_ns", "")
    }

    private fun advertisementRecordCell(obj: org.json.JSONObject): String = when {
        !obj.has("adv_record") || obj.isNull("adv_record") -> ""
        obj.optBoolean("adv_record", false) -> "yes"
        else -> "no"
    }

    private fun advertisementPeriodicRawCell(obj: org.json.JSONObject): String {
        if (!obj.has("adv_periodic_raw") || obj.isNull("adv_periodic_raw")) return ""
        val n = obj.optInt("adv_periodic_raw", Int.MIN_VALUE)
        return if (n != Int.MIN_VALUE) n.toString() else obj.optString("adv_periodic_raw", "")
    }
}
