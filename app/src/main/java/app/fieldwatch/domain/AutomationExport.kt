package app.fieldwatch.domain

import java.util.UUID

/** Sit and log files for an automation export. Same writers as Reports. */
object AutomationExport {
    fun sitBytes(
        kind: LogExportKind,
        devices: List<Sighting>,
        path: List<GpsSample>,
        gnss: List<GnssMark>,
        fleets: List<Fleet>,
        watchlist: List<WatchTarget>,
        radios: LogExportRadios,
        versionName: String,
        deviceInfo: String,
        now: Long,
        tag: String,
        callsign: String,
        sitName: String,
        collection: List<CollectionSpan> = emptyList(),
        startAt: Long = 0L,
        endAt: Long = now,
        omitKeys: Set<String> = emptySet(),
    ): ByteArray {
        if (kind == LogExportKind.BLE_PCAP) error(Automation.SIT_FORMAT)
        if (kind == LogExportKind.COLLECTION) {
            return CollectionHealth.jsonl(collection, startAt, endAt).toByteArray(Charsets.UTF_8)
        }
        val kept = withoutMine(devices, omitKeys)
        if (kind == LogExportKind.ATAK) {
            val packed = SitTakPackage.pack(
                kept, radios, path, gnss, fleets, watchlist, now, tag, callsign,
            ) ?: error(emptySit(kind, radios, devices, kept))
            return SitTakPackage.zip(packed, UUID.randomUUID().toString(), sitName, now)
        }
        return sitText(
            kind, kept, path, fleets, watchlist, radios, versionName, deviceInfo, sitName,
            emptySit = { emptySit(kind, radios, devices, kept) },
        ).toByteArray(Charsets.UTF_8)
    }

    fun logRadios(pins: List<LogRadio>, omitKeys: Set<String>): List<LogRadio> {
        if (omitKeys.isEmpty()) return pins
        val kept = pins.filter { it.key !in omitKeys }
        if (kept.isEmpty() && pins.isNotEmpty()) error(Automation.NONE_OTHER)
        return kept
    }

    fun logMapText(
        kind: LogExportKind,
        pins: List<LogRadio>,
        versionName: String,
        deviceInfo: String,
    ): String {
        val fmt = GeoExport.formatOf(kind) ?: error(Automation.SIT_FORMAT)
        val located = pins.filter { it.hasPosition }
        if (located.isEmpty()) error(Automation.NO_LOG_GPS)
        return GeoExport.render(fmt, located, emptyMap(), versionName, deviceInfo)
    }

    private fun sitText(
        kind: LogExportKind,
        devices: List<Sighting>,
        path: List<GpsSample>,
        fleets: List<Fleet>,
        watchlist: List<WatchTarget>,
        radios: LogExportRadios,
        versionName: String,
        deviceInfo: String,
        sitName: String,
        emptySit: () -> String,
    ): String {
        val custom = RadioBookmarks.labels(watchlist)
        val notes = RadioBookmarks.notes(watchlist)
        val mine = RadioBookmarks.mineKeys(watchlist)
        val extra = devices.filter { it.attentionNotes(fleets).isNotEmpty() }.map { it.key }.toSet()
        val rows = SitExport.rows(devices, radios)
        if (kind == LogExportKind.LOG_CSV || kind == LogExportKind.LOG_JSONL) {
            if (rows.isEmpty()) error(emptySit())
            return if (kind == LogExportKind.LOG_CSV) {
                SitExport.csv(devices, radios, custom, notes, extra, fleets, mine)
            } else {
                SitExport.jsonl(devices, radios, custom, notes, extra, fleets, mine)
            }
        }
        val pins = SitExport.mapRadios(devices, radios)
        if (pins.isEmpty()) error(emptySit())
        val fmt = GeoExport.formatOf(kind) ?: error(Automation.UNKNOWN_FORMAT)
        return GeoExport.render(
            fmt, pins, emptyMap(), versionName, deviceInfo,
            customNames = custom,
            observerNotes = notes,
            track = path,
            listName = sitName,
        )
    }

    private fun withoutMine(devices: List<Sighting>, omitKeys: Set<String>): List<Sighting> =
        if (omitKeys.isEmpty()) devices else devices.filter { it.key !in omitKeys }

    /** Mine radios were the only rows. Otherwise the format's own empty line. */
    private fun emptySit(
        kind: LogExportKind,
        radios: LogExportRadios,
        before: List<Sighting>,
        kept: List<Sighting>,
    ): String {
        val had = SitExport.rows(before, radios)
        val left = SitExport.rows(kept, radios)
        return if (had.isNotEmpty() && left.isEmpty()) Automation.NONE_OTHER else SitExport.emptyHint(kind, radios)
    }
}
