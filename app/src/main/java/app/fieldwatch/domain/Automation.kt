package app.fieldwatch.domain

import java.util.Locale

/**
 * Actions another app can send. Export sit writes the newest saved sit,
 * the one most recently stopped. An open sit and the last 15 minutes stay out.
 * Open is sent to MainActivity. The other actions go to AutomationService,
 * which writes automation/status.txt. Close leaves the scan running.
 */
object Automation {
    const val OPEN = "app.fieldwatch.OPEN"
    const val CLOSE = "app.fieldwatch.CLOSE"
    const val START_SCAN = "app.fieldwatch.START_SCAN"
    const val STOP_SCAN = "app.fieldwatch.STOP_SCAN"
    const val SCAN_STATUS = "app.fieldwatch.SCAN_STATUS"
    const val START_SIT = "app.fieldwatch.START_SIT"
    const val STOP_SIT = "app.fieldwatch.STOP_SIT"
    const val EXPORT_SIT = "app.fieldwatch.EXPORT_SIT"
    const val EXPORT_LOG = "app.fieldwatch.EXPORT_LOG"

    const val EXTRA_FORMAT = "app.fieldwatch.extra.FORMAT"
    const val EXTRA_NAME = "app.fieldwatch.extra.NAME"
    const val EXTRA_RADIOS = "app.fieldwatch.extra.RADIOS"

    const val ALREADY_OPEN = "A sit is already open."
    const val NONE_OPEN = "No sit is open."
    const val NONE_SAVED = "No saved sit."
    const val UNKNOWN_ACTION = "Unknown action."
    const val NOT_ALLOWED = "Other apps are not allowed. Turn on Let other apps control Fieldwatch in Settings."
    const val UNKNOWN_FORMAT = "Unknown format."
    const val SIT_FORMAT = "That format is for a sit."
    const val NO_LOG_GPS = "No GPS-tagged radios in the log."
    const val NONE_OTHER = "No other radios in this file."
    const val SCREEN_STAYED = "The screen stayed open."

    enum class Action {
        CLOSE,
        START_SCAN,
        STOP_SCAN,
        SCAN_STATUS,
        START_SIT,
        STOP_SIT,
        EXPORT_SIT,
        EXPORT_LOG,
    }

    /**
     * Error for a service action, or null when it may run.
     * Open is not a service action.
     */
    fun refusal(allowed: Boolean, raw: String?): String? {
        if (action(raw) == null) return UNKNOWN_ACTION
        if (!allowed) return NOT_ALLOWED
        return null
    }

    fun action(raw: String?): Action? = when (raw) {
        CLOSE -> Action.CLOSE
        START_SCAN -> Action.START_SCAN
        STOP_SCAN -> Action.STOP_SCAN
        SCAN_STATUS -> Action.SCAN_STATUS
        START_SIT -> Action.START_SIT
        STOP_SIT -> Action.STOP_SIT
        EXPORT_SIT -> Action.EXPORT_SIT
        EXPORT_LOG -> Action.EXPORT_LOG
        else -> null
    }

    /** Blank means CSV. Unknown text is null. */
    fun format(raw: String?): LogExportKind? {
        val key = raw?.trim()?.lowercase(Locale.US).orEmpty()
        if (key.isEmpty()) return LogExportKind.LOG_CSV
        return when (key) {
            "csv" -> LogExportKind.LOG_CSV
            "jsonl", "json", "json lines" -> LogExportKind.LOG_JSONL
            "gpx" -> LogExportKind.GPX
            "kml" -> LogExportKind.KML
            "geojson" -> LogExportKind.GEOJSON
            "wigle" -> LogExportKind.WIGLE
            "atak" -> LogExportKind.ATAK
            "collection" -> LogExportKind.COLLECTION
            "pcap", "ble-pcap" -> LogExportKind.BLE_PCAP
            else -> null
        }
    }

    fun allowsLog(kind: LogExportKind): Boolean =
        kind != LogExportKind.GEOJSON && kind != LogExportKind.ATAK && kind != LogExportKind.COLLECTION

    fun radios(raw: String?): LogExportRadios = when (raw?.trim()?.lowercase(Locale.US)) {
        "wifi", "wi-fi" -> LogExportRadios.WIFI
        "ble", "bluetooth" -> LogExportRadios.BLE
        else -> LogExportRadios.BOTH
    }

    /** Newest closed sit. An open row is not saved yet. */
    fun newestSaved(closed: List<SitSummary>): SitSummary? =
        closed.filter { !it.open }.maxWithOrNull(
            compareBy<SitSummary> { it.endAt ?: Long.MIN_VALUE }.thenBy { it.startAt },
        )

    fun status(fields: Status): String = buildString {
        append("ok=").append(fields.ok).append('\n')
        append("action=").append(fields.action).append('\n')
        append("scanning=").append(fields.scanning).append('\n')
        append("sit=").append(oneLine(fields.sit)).append('\n')
        append("saved=").append(oneLine(fields.saved)).append('\n')
        append("file=").append(oneLine(fields.file)).append('\n')
        append("format=").append(oneLine(fields.format)).append('\n')
        append("watching=").append(oneLine(fields.watching)).append('\n')
        append("error=").append(oneLine(fields.error)).append('\n')
    }

    /** Watched signature names on the air, or none. A radio marked gone stays out. A named radio is not a signature. */
    fun watchedOnAir(devices: List<Sighting>, watchlist: List<WatchTarget>, fleets: List<Fleet>): String {
        val watched = RadioBookmarks.watchedFleetIds(watchlist)
        val nameOf = fleets.associate { it.id to it.name }
        val names = devices.asSequence()
            .filter { !it.gone }
            .flatMap { it.fleetIds.asSequence() }
            .filter { it in watched }
            .mapNotNull { nameOf[it] }
            .distinct()
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
            .toList()
        return if (names.isEmpty()) "none" else names.joinToString(", ")
    }

    /** Null keeps the sit on disk only. Otherwise the format last used for a sit, CSV when that save is blank. */
    fun sitExportOnClose(enabled: Boolean, savedKind: String?): LogExportKind? =
        if (!enabled) null else LogExportKind.fromSaved(savedKind, allowSitOnly = true)

    /** The scan starts after boot only when the switch is on and the radio permissions are already granted. */
    fun scanAfterBoot(enabled: Boolean, permissionsGranted: Boolean): Boolean =
        enabled && permissionsGranted

    fun formatName(kind: LogExportKind): String = when (kind) {
        LogExportKind.LOG_CSV -> "csv"
        LogExportKind.LOG_JSONL -> "jsonl"
        LogExportKind.GPX -> "gpx"
        LogExportKind.KML -> "kml"
        LogExportKind.GEOJSON -> "geojson"
        LogExportKind.WIGLE -> "wigle"
        LogExportKind.ATAK -> "atak"
        LogExportKind.COLLECTION -> "collection"
        LogExportKind.BLE_PCAP -> "pcap"
    }

    private fun oneLine(raw: String): String = raw.replace('\n', ' ').replace('\r', ' ')

    data class Status(
        val ok: Boolean,
        val action: String,
        val scanning: Boolean,
        val sit: String = "",
        val saved: String = "",
        val file: String = "",
        val format: String = "",
        val watching: String = "none",
        val error: String = "",
    )

    data class ClosedSit(
        val ended: Boolean,
        val file: String = "",
        val format: String = "",
    )
}
