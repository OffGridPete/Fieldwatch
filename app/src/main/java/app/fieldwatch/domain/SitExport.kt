package app.fieldwatch.domain

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Share/Save of the selected sit (or last 15 minutes). Not the rotating log. */
object SitExport {
    const val CSV_HEADER =
        "kind,mac,name,custom_name,observer_notes,rssi,rssi_min,rssi_max,channel,frequency_mhz," +
            "randomized,hidden,first_seen,last_seen,hits,lat,lon,extra_attention," +
            "signatures,extra_attention_families,mine"

    fun csv(
        devices: List<Sighting>,
        radios: LogExportRadios,
        customNames: Map<String, String>,
        observerNotes: Map<String, String>,
        extraKeys: Set<String>,
        fleets: List<Fleet> = emptyList(),
        mineKeys: Set<String> = emptySet(),
        pick: ExportPick = ExportPick.ALL,
    ): String = buildString {
        append(CSV_HEADER).append('\n')
        rows(devices, radios, pick, fleets).forEach { d ->
            val pin = hearPoint(d)
            append(
                listOf(
                    csv(d.kind.name),
                    csv(d.mac),
                    csv(d.name),
                    csv(customNames[d.key].orEmpty()),
                    csv(observerNotes[d.key].orEmpty()),
                    d.rssi.toString(),
                    d.rssiMin.toString(),
                    d.rssiMax.toString(),
                    d.channel.toString(),
                    d.frequencyMhz.toString(),
                    d.randomized.toString(),
                    d.hiddenSsid.toString(),
                    iso(d.firstSeen),
                    iso(d.lastSeen),
                    d.hitCount.toString(),
                    pin?.lat?.let { coord(it) }.orEmpty(),
                    pin?.lon?.let { coord(it) }.orEmpty(),
                    (d.key in extraKeys).toString(),
                    csv(joinedNames(d, fleets)),
                    csv(joinedAttention(d, fleets)),
                    (d.key in mineKeys).toString(),
                ).joinToString(","),
            ).append('\n')
        }
    }

    fun jsonl(
        devices: List<Sighting>,
        radios: LogExportRadios,
        customNames: Map<String, String>,
        observerNotes: Map<String, String>,
        extraKeys: Set<String>,
        fleets: List<Fleet> = emptyList(),
        mineKeys: Set<String> = emptySet(),
        pick: ExportPick = ExportPick.ALL,
    ): String = buildString {
        rows(devices, radios, pick, fleets).forEach { d ->
            val pin = hearPoint(d)
            val obj = JSONObject()
            obj.put("kind", d.kind.name)
            obj.put("mac", d.mac)
            obj.put("name", d.name)
            obj.put("custom_name", customNames[d.key].orEmpty())
            obj.put("observer_notes", observerNotes[d.key].orEmpty())
            obj.put("rssi", d.rssi)
            obj.put("rssi_min", d.rssiMin)
            obj.put("rssi_max", d.rssiMax)
            obj.put("channel", d.channel)
            obj.put("frequency_mhz", d.frequencyMhz)
            obj.put("randomized", d.randomized)
            obj.put("hidden", d.hiddenSsid)
            obj.put("first_seen", iso(d.firstSeen))
            obj.put("last_seen", iso(d.lastSeen))
            obj.put("hits", d.hitCount)
            if (pin != null) {
                obj.put("lat", pin.lat)
                obj.put("lon", pin.lon)
            } else {
                obj.put("lat", JSONObject.NULL)
                obj.put("lon", JSONObject.NULL)
            }
            obj.put("extra_attention", d.key in extraKeys)
            obj.put("signatures", joinedNames(d, fleets))
            obj.put("extra_attention_families", joinedAttention(d, fleets))
            obj.put("mine", d.key in mineKeys)
            append(obj.toString()).append('\n')
        }
    }

    fun mapRadios(
        devices: List<Sighting>,
        radios: LogExportRadios,
        pick: ExportPick = ExportPick.ALL,
        fleets: List<Fleet> = emptyList(),
    ): List<LogRadio> = rows(devices, radios, pick, fleets).mapNotNull { d ->
        val pin = hearPoint(d) ?: return@mapNotNull null
        LogRadio(
            kind = d.kind,
            mac = d.mac,
            name = d.name,
            vendor = d.vendor,
            manufacturerId = d.manufacturerId,
            manufacturerDataHex = d.manufacturerDataHex,
            serviceUuids = d.serviceUuids,
            vendorIeOuis = emptyList(),
            randomized = d.randomized,
            hiddenSsid = d.hiddenSsid,
            rssi = d.rssi,
            firstSeen = d.firstSeen,
            lastSeen = d.lastSeen,
            hits = d.hitCount,
            channel = d.channel,
            frequencyMhz = d.frequencyMhz,
            latitude = pin.lat,
            longitude = pin.lon,
        )
    }

    fun rows(
        devices: List<Sighting>,
        radios: LogExportRadios,
        pick: ExportPick = ExportPick.ALL,
        fleets: List<Fleet> = emptyList(),
    ): List<Sighting> {
        val byId = fleets.associateBy { it.id }
        return devices.filter { radios.matches(it.kind) && pick.keeps(it.fleetIds, byId) }
            .sortedWith(compareByDescending<Sighting> { Rssi.rank(it.rssi) }.thenBy { it.mac })
    }

    fun hearPoint(d: Sighting): GpsSample? {
        val loudest = d.gpsTrail.maxByOrNull { sample ->
            val r = sample.rssi
            if (r == 0 || !Rssi.measured(r)) Int.MIN_VALUE else r
        }
        if (loudest != null) return loudest
        val lat = d.latitude
        val lon = d.longitude
        if (lat != null && lon != null) return GpsSample(d.lastSeen, lat, lon, d.rssi)
        return null
    }

    fun suggestedName(
        kind: LogExportKind,
        sitName: String,
        stamp: String,
        pickSlug: String = "",
    ): String {
        val slug = sitName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(24)
            .ifBlank { "sit" }
        val pick = if (kind == LogExportKind.BLE_PCAP) "" else ExportPick.slugOf(pickSlug)
        val body = if (pick.isBlank()) slug else "$slug-$pick"
        val prefix = when (kind) {
            LogExportKind.WIGLE -> "fieldwatch-sit-wigle"
            LogExportKind.COLLECTION -> "fieldwatch-sit-collection"
            else -> "fieldwatch-sit"
        }
        val ext = when (kind) {
            LogExportKind.LOG_CSV, LogExportKind.WIGLE -> "csv"
            LogExportKind.LOG_JSONL, LogExportKind.COLLECTION -> "jsonl"
            LogExportKind.GPX -> "gpx"
            LogExportKind.KML -> "kml"
            LogExportKind.GEOJSON -> "geojson"
            LogExportKind.ATAK -> "zip"
            LogExportKind.BLE_PCAP -> "pcap"
        }
        return "$prefix-$body-$stamp.$ext"
    }

    fun mime(kind: LogExportKind): String = when (kind) {
        LogExportKind.LOG_CSV, LogExportKind.WIGLE -> "text/csv"
        // application/json makes the save dialog append .json, so name.jsonl becomes name.jsonl.json.
        LogExportKind.LOG_JSONL, LogExportKind.COLLECTION -> "application/x-ndjson"
        LogExportKind.GPX, LogExportKind.KML, LogExportKind.GEOJSON -> GeoExport.formatOf(kind)!!.mime
        LogExportKind.ATAK -> "application/zip"
        LogExportKind.BLE_PCAP -> "application/vnd.tcpdump.pcap"
    }

    fun subject(kind: LogExportKind, sitName: String): String = when (kind) {
        LogExportKind.LOG_CSV -> "Fieldwatch sit $sitName (CSV)"
        LogExportKind.LOG_JSONL -> "Fieldwatch sit $sitName (JSON lines)"
        LogExportKind.GPX -> "Fieldwatch sit $sitName (GPX)"
        LogExportKind.KML -> "Fieldwatch sit $sitName (KML)"
        LogExportKind.GEOJSON -> "Fieldwatch sit $sitName (GeoJSON)"
        LogExportKind.WIGLE -> "Fieldwatch sit $sitName (WiGLE CSV)"
        LogExportKind.ATAK -> "Fieldwatch sit $sitName (ATAK)"
        LogExportKind.COLLECTION -> "Fieldwatch sit $sitName (Collection)"
        LogExportKind.BLE_PCAP -> "Fieldwatch sit $sitName (BLE pcap)"
    }

    fun emptyHint(kind: LogExportKind, radios: LogExportRadios): String {
        val which = when (radios) {
            LogExportRadios.BOTH -> "radios"
            LogExportRadios.WIFI -> "Wi-Fi radios"
            LogExportRadios.BLE -> "BLE radios"
        }
        return when (kind) {
            LogExportKind.LOG_CSV, LogExportKind.LOG_JSONL -> "No $which in this sit."
            LogExportKind.ATAK ->
                "Nothing to map in this sit. Tag detections with GPS, or keep a radio that advertised a position."
            LogExportKind.COLLECTION -> "No collection lines in this window."
            LogExportKind.BLE_PCAP -> LanguageText.text("export.ble.pcap.empty")
            else -> "No GPS-tagged $which in this sit. Settings → Tag detections with GPS."
        }
    }

    private fun joinedNames(d: Sighting, fleets: List<Fleet>): String {
        if (d.fleetIds.isEmpty() || fleets.isEmpty()) return ""
        val byId = fleets.associateBy { it.id }
        return d.fleetIds.mapNotNull { byId[it]?.name?.trim()?.takeIf { n -> n.isNotEmpty() } }
            .sorted()
            .joinToString("; ")
    }

    private fun joinedAttention(d: Sighting, fleets: List<Fleet>): String =
        d.attentionNotes(fleets).map { it.first }.joinToString("; ")

    private fun csv(s: String): String = CsvCells.quote(s)

    private fun coord(v: Double): String = String.format(Locale.US, "%.6f", v)

    private val ISO = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun iso(ms: Long): String = ISO.format(Date(ms))
}
