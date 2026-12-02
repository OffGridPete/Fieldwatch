package app.fieldwatch.domain

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * One stretch of Bluetooth, Wi-Fi, or GNSS collection.
 * [endAt] is 0 while the stretch is still open.
 * No radio address, network name, or GPS fix is stored here.
 */
@Serializable
data class CollectionSpan(
    val collector: String,
    val state: String,
    val reason: String = "",
    val startAt: Long,
    val endAt: Long = 0L,
)

/** What the scan loop knows right now. No names and no coordinates. */
data class CollectionSample(
    val scanning: Boolean = false,
    val wifiOn: Boolean = false,
    val wifiWaitingOnOs: Boolean = false,
    val bleOn: Boolean = false,
    val bleRunning: Boolean = false,
    val bleParked: Boolean = false,
    val bleRetrying: Boolean = false,
    val bleStarting: Boolean = false,
    val locationOn: Boolean = true,
    val locationPermission: Boolean = true,
    val batteryPaused: Boolean = false,
    val gnssRequested: Boolean = false,
    val gnssFixAgeMs: Long? = null,
)

/**
 * History of whether collection was running.
 * A scheduled pause between Wi-Fi scans stays running.
 * Waiting on Android is a refused scan. A planned Bluetooth rest stays parked.
 * A gap after the last saved checkpoint is unknown, not filled in as scanning.
 */
object CollectionHealth {
    const val BLE = "ble"
    const val WIFI = "wifi"
    const val GNSS = "gnss"

    const val RUNNING = "running"
    const val WAITING = "waiting"
    const val WAITING_ON_ANDROID = "waiting_on_android"
    const val PARKED = "parked"
    const val RETRYING = "retrying"
    const val BLOCKED = "blocked"
    const val STOPPED = "stopped"
    const val UNKNOWN = "unknown"
    const val NOT_REQUESTED = "not_requested"

    const val RADIO_OFF = "radio_off"
    const val LOCATION_OFF = "location_off"
    const val PERMISSION = "permission"
    const val BATTERY = "battery"
    const val FIELDWATCH_STOPPED = "stopped"
    const val NO_FIX = "no_fix"

    /** Longer than one scan-loop pass. A dead process leaves the rest unknown. */
    const val GAP_MS = 20_000L
    private const val GNSS_FRESH_MS = 120_000L
    private const val KEEP_MS = 24L * 60L * 60L * 1000L
    private const val KEEP_MAX = 400

    fun ordinary(span: CollectionSpan): Boolean = when (span.state) {
        RUNNING, PARKED, NOT_REQUESTED -> true
        // A brief Bluetooth start is ordinary. A missing GPS fix is not.
        WAITING -> span.reason != NO_FIX
        else -> false
    }

    fun classify(sample: CollectionSample): List<CollectionSpan> {
        val at = 0L
        return listOf(
            span(BLE, ble(sample), at),
            span(WIFI, wifi(sample), at),
            span(GNSS, gnss(sample), at),
        )
    }

    /**
     * Advance [spans] to [sample] at [now].
     * Call [resume] first after a process start. This does not invent an unknown gap.
     */
    fun note(spans: List<CollectionSpan>, sample: CollectionSample, now: Long): List<CollectionSpan> {
        val next = classify(sample)
        val out = ArrayList<CollectionSpan>(spans.size + next.size)
        out += spans
        for (want in next) {
            val open = out.indexOfLast { it.collector == want.collector && it.endAt == 0L }
            if (open >= 0) {
                val current = out[open]
                if (current.state == want.state && current.reason == want.reason) continue
                out[open] = current.copy(endAt = now)
            }
            out += want.copy(startAt = now)
        }
        return trim(out, now)
    }

    /** Close whatever was open at [checkpoint] and mark the dead stretch unknown. */
    fun resume(spans: List<CollectionSpan>, checkpoint: Long, now: Long): List<CollectionSpan> {
        if (checkpoint <= 0L || now - checkpoint <= GAP_MS) return spans
        val out = ArrayList<CollectionSpan>(spans.size + 3)
        for (span in spans) {
            if (span.endAt == 0L) out += span.copy(endAt = checkpoint) else out += span
        }
        for (collector in listOf(BLE, WIFI)) {
            out += CollectionSpan(collector, UNKNOWN, "", checkpoint, now)
        }
        val gnssOpen = spans.lastOrNull { it.collector == GNSS && it.endAt == 0L }
        if (gnssOpen != null && gnssOpen.state != NOT_REQUESTED) {
            out += CollectionSpan(GNSS, UNKNOWN, "", checkpoint, now)
        }
        return trim(out, now)
    }

    /** Spans that overlap [start, end] and are not ordinary collecting. Open spans stay open. */
    fun noteworthy(spans: List<CollectionSpan>, start: Long, end: Long): List<CollectionSpan> {
        val out = ArrayList<CollectionSpan>()
        for (span in spans) {
            val clipped = clip(span, start, end) ?: continue
            if (!ordinary(clipped)) out += clipped
        }
        return out
    }

    /**
     * Report block. Null when Bluetooth and Wi-Fi were collecting the whole window.
     * [full] is the rolling history, so a stretch with no saved line is unknown.
     * A sit stores only the noteworthy stretches, and the rest of that window was ordinary.
     */
    fun section(spans: List<CollectionSpan>, start: Long, end: Long, full: Boolean = false): String? {
        val window = spans.mapNotNull { clip(it, start, end, closeOpen = true) }
        val spanMs = (end - start).coerceAtLeast(1L)
        val gaps = if (full) mapOf(BLE to gapMs(spans, BLE, start, end), WIFI to gapMs(spans, WIFI, start, end)) else emptyMap()
        if (window.none { !ordinary(it) } && gaps.values.all { it <= 0L }) return null
        return buildString {
            appendLine(LanguageText.text("collection.not.observed"))
            for (collector in listOf(BLE, WIFI)) {
                val rows = window.filter { it.collector == collector }
                rows.filter { !ordinary(it) }.forEach { row ->
                    appendLine(line(row, end))
                }
                appendLine(coverage(collector, rows, spanMs, gaps[collector] ?: 0L))
            }
            window.filter { it.collector == GNSS && !ordinary(it) }.forEach { row ->
                appendLine(line(row, end))
            }
        }.trimEnd()
    }

    /** Recent problem stretches for Diagnostics, newest last. */
    fun recent(spans: List<CollectionSpan>, now: Long, limit: Int = 8): List<CollectionSpan> =
        spans.filter { !ordinary(it) }.takeLast(limit).map { span ->
            if (span.endAt == 0L) span.copy(endAt = now) else span
        }

    fun copyText(spans: List<CollectionSpan>, now: Long): String {
        val rows = recent(spans, now)
        if (rows.isEmpty()) return ""
        return buildString {
            appendLine(LanguageText.text("collection.section"))
            rows.forEach { appendLine(line(it, now)) }
        }.trimEnd()
    }

    /**
     * One JSON object per noteworthy stretch. No address and no coordinates.
     * [full] also writes a stretch that has no saved line, as unknown.
     */
    fun jsonl(spans: List<CollectionSpan>, start: Long, end: Long, full: Boolean = false): String {
        val rows = ArrayList<CollectionSpan>()
        rows += noteworthy(spans, start, end)
        if (full) {
            rows += gapRows(spans, BLE, start, end)
            rows += gapRows(spans, WIFI, start, end)
        }
        if (rows.isEmpty()) return ""
        rows.sortWith(compareBy({ it.startAt }, { it.collector }))
        return buildString {
            for (row in rows) {
                val stop = if (row.endAt == 0L) end else row.endAt
                append("{\"radio\":")
                append(jsonString(row.collector))
                append(",\"start\":")
                append(row.startAt)
                append(",\"end\":")
                append(stop)
                append(",\"state\":")
                append(jsonString(row.state))
                append(",\"reason\":")
                append(jsonString(row.reason))
                append("}\n")
            }
        }
    }

    private fun ble(sample: CollectionSample): Pair<String, String> = when {
        !sample.scanning && sample.batteryPaused -> STOPPED to BATTERY
        !sample.scanning -> STOPPED to FIELDWATCH_STOPPED
        !sample.locationPermission -> BLOCKED to PERMISSION
        !sample.locationOn -> BLOCKED to LOCATION_OFF
        !sample.bleOn -> BLOCKED to RADIO_OFF
        sample.bleRetrying -> RETRYING to ""
        sample.bleParked -> PARKED to ""
        sample.bleStarting && !sample.bleRunning -> WAITING to ""
        sample.bleRunning -> RUNNING to ""
        else -> RETRYING to ""
    }

    private fun wifi(sample: CollectionSample): Pair<String, String> = when {
        !sample.scanning && sample.batteryPaused -> STOPPED to BATTERY
        !sample.scanning -> STOPPED to FIELDWATCH_STOPPED
        !sample.locationPermission -> BLOCKED to PERMISSION
        !sample.locationOn -> BLOCKED to LOCATION_OFF
        !sample.wifiOn -> BLOCKED to RADIO_OFF
        sample.wifiWaitingOnOs -> WAITING_ON_ANDROID to ""
        else -> RUNNING to ""
    }

    private fun gnss(sample: CollectionSample): Pair<String, String> = when {
        !sample.scanning || !sample.gnssRequested -> NOT_REQUESTED to ""
        sample.gnssFixAgeMs != null && sample.gnssFixAgeMs in 0..GNSS_FRESH_MS -> RUNNING to ""
        else -> WAITING to NO_FIX
    }

    private fun span(collector: String, state: Pair<String, String>, at: Long) =
        CollectionSpan(collector, state.first, state.second, at, 0L)

    private fun clip(span: CollectionSpan, start: Long, end: Long, closeOpen: Boolean = false): CollectionSpan? {
        val stop = if (span.endAt == 0L) end else span.endAt
        if (stop <= start || span.startAt >= end) return null
        val from = maxOf(span.startAt, start)
        val to = when {
            span.endAt == 0L && !closeOpen -> 0L
            else -> minOf(stop, end)
        }
        return span.copy(startAt = from, endAt = to)
    }

    private fun trim(spans: List<CollectionSpan>, now: Long): List<CollectionSpan> {
        val floor = now - KEEP_MS
        val kept = spans.filter { it.endAt == 0L || it.endAt >= floor }
        return if (kept.size <= KEEP_MAX) kept else kept.takeLast(KEEP_MAX)
    }

    private fun line(span: CollectionSpan, now: Long): String {
        val stop = if (span.endAt == 0L) now else span.endAt
        val reason = reasonText(span.reason)
        return LanguageText.text(
            "collection.span",
            mapOf(
                "radio" to radioText(span.collector),
                "state" to stateText(span.state),
                "start" to clock(span.startAt),
                "end" to clock(stop),
                "reason" to reason,
            ),
        ).trim()
    }

    private fun coverage(collector: String, rows: List<CollectionSpan>, spanMs: Long, extraUnknown: Long): String {
        var problem = 0L
        var unknown = extraUnknown
        for (row in rows) {
            if (row.collector != collector || ordinary(row)) continue
            val stop = if (row.endAt == 0L) row.startAt else row.endAt
            val held = (stop - row.startAt).coerceAtLeast(0L)
            problem += held
            if (row.state == UNKNOWN) unknown += held
        }
        val running = (spanMs - problem - extraUnknown).coerceAtLeast(0L)
        val body = LanguageText.text(
            "collection.coverage",
            mapOf(
                "radio" to radioText(collector),
                "got" to duration(running),
                "span" to duration(spanMs),
            ),
        )
        if (unknown <= 0L) return body
        return body + " " + LanguageText.text(
            "collection.unknown.span",
            mapOf("span" to duration(unknown)),
        )
    }

    /** A hole shorter than one missed checkpoint stays with the neighbouring stretch. */
    private fun gapMs(spans: List<CollectionSpan>, collector: String, start: Long, end: Long): Long =
        gapRows(spans, collector, start, end).sumOf { (it.endAt - it.startAt).coerceAtLeast(0L) }

    private fun gapRows(spans: List<CollectionSpan>, collector: String, start: Long, end: Long): List<CollectionSpan> {
        val rows = spans.filter { it.collector == collector }
            .mapNotNull { clip(it, start, end, closeOpen = true) }
            .sortedBy { it.startAt }
        val out = ArrayList<CollectionSpan>()
        var cursor = start
        for (row in rows) {
            if (row.startAt - cursor >= GAP_MS) {
                out += CollectionSpan(collector, UNKNOWN, "", cursor, row.startAt)
            }
            val stop = if (row.endAt == 0L) end else row.endAt
            if (stop > cursor) cursor = stop
        }
        if (end - cursor >= GAP_MS) out += CollectionSpan(collector, UNKNOWN, "", cursor, end)
        return out
    }

    private fun duration(ms: Long): String {
        if (ms <= 0L) return LanguageText.text("collection.minutes", mapOf("n" to "0"))
        if (ms < 45_000L) return LanguageText.text("collection.under.minute")
        val minutes = ((ms + 30_000L) / 60_000L).toInt()
        return LanguageText.text("collection.minutes", mapOf("n" to minutes.toString()))
    }

    private fun jsonString(value: String): String {
        val out = StringBuilder(value.length + 2)
        out.append('"')
        for (ch in value) {
            if (ch == '\\' || ch == '"') out.append('\\')
            out.append(ch)
        }
        out.append('"')
        return out.toString()
    }

    private fun radioText(collector: String): String = when (collector) {
        BLE -> LanguageText.text("collection.bluetooth")
        WIFI -> LanguageText.text("collection.wifi")
        else -> LanguageText.text("collection.gnss")
    }

    private fun stateText(state: String): String = when (state) {
        RUNNING -> LanguageText.text("collection.running")
        WAITING -> LanguageText.text("collection.waiting")
        WAITING_ON_ANDROID -> LanguageText.text("collection.waiting.android")
        PARKED -> LanguageText.text("collection.parked")
        RETRYING -> LanguageText.text("collection.retrying")
        BLOCKED -> LanguageText.text("collection.blocked")
        STOPPED -> LanguageText.text("collection.stopped")
        NOT_REQUESTED -> LanguageText.text("collection.not.requested")
        else -> LanguageText.text("collection.unknown")
    }

    private fun reasonText(reason: String): String = when (reason) {
        RADIO_OFF -> LanguageText.text("collection.reason.radio.off")
        LOCATION_OFF -> LanguageText.text("collection.reason.location.off")
        PERMISSION -> LanguageText.text("collection.reason.permission")
        BATTERY -> LanguageText.text("collection.reason.battery")
        FIELDWATCH_STOPPED -> LanguageText.text("collection.reason.stopped")
        NO_FIX -> LanguageText.text("collection.reason.no.fix")
        else -> ""
    }

    private fun clock(ms: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(ms))
    }
}
