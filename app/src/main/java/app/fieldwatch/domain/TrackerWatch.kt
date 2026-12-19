package app.fieldwatch.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive

/**
 * How soon a tracker warning can appear. Standard is the original warning.
 * A missing or unknown saved value stays Standard. The choice does not turn a warning on.
 */
@Serializable(with = TrackerSensitivitySerializer::class)
enum class TrackerSensitivity {
    LOW, STANDARD, HIGH;

    fun bar(): TrackerWatch.Bar = when (this) {
        LOW -> TrackerWatch.Bar.LOW
        STANDARD -> TrackerWatch.Bar.STANDARD
        HIGH -> TrackerWatch.Bar.HIGH
    }

    fun labelKey(): String = when (this) {
        LOW -> "tracker.sensitivity.low"
        STANDARD -> "tracker.sensitivity.standard"
        HIGH -> "tracker.sensitivity.high"
    }
}

/**
 * Unknown text, including a blank or a null, becomes Standard.
 * A bad value must not reject the rest of the settings file.
 */
object TrackerSensitivitySerializer : KSerializer<TrackerSensitivity> {
    override val descriptor = PrimitiveSerialDescriptor("TrackerSensitivity", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: TrackerSensitivity) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): TrackerSensitivity {
        val raw = when (decoder) {
            is JsonDecoder -> {
                val element = decoder.decodeJsonElement()
                val primitive = element as? JsonPrimitive
                if (primitive == null || !primitive.isString) return TrackerSensitivity.STANDARD
                primitive.content
            }
            else -> decoder.decodeString()
        }
        return TrackerSensitivity.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: TrackerSensitivity.STANDARD
    }
}

/**
 * Two quiet warnings. A separated tag that stays with this phone, and a finder
 * heard at enough stops. Neither uses Moving with you. Mine stays out.
 *
 * The separated clock is this phone's GPS, about 100 m from the last place,
 * with no quiet gap. Places uses the stop list that already exists.
 * [TrackerSensitivity.STANDARD] is the original clock.
 */
object TrackerWatch {
    const val FOLLOW_MS = 30 * 60_000L
    const val GAP_MS = 20 * 60_000L
    const val FOLLOW_PLACES = 3
    const val APART_M = 100.0

    /**
     * Starting values for a fast drive. A separated hear fills at most [CREDIT_MS]
     * of the gap before it. The share and the recent hole get set from a drive.
     */
    const val CREDIT_MS = 60_000L
    const val COVER_MIN_MS = 15 * 60_000L
    const val RECENT_MS = 15 * 60_000L
    const val RECENT_GAP_MS = 5 * 60_000L

    /**
     * One sensitivity. The credit floor and the recent window are half the heard-for time.
     * The hole is one sixth of that heard-for time. Standard matches the constants above.
     * Apart stays [APART_M]. The repeat wait does not change.
     */
    data class Bar(
        val sensitivity: TrackerSensitivity,
        val heardMs: Long,
        val gapMs: Long,
        val places: Int,
        val stops: Int,
    ) {
        val coverMinMs: Long get() = heardMs / 2
        val recentMs: Long get() = heardMs / 2
        val recentGapMs: Long get() = heardMs / 6
        val heardMinutes: Int get() = (heardMs / 60_000L).toInt()
        val gapMinutes: Int get() = (gapMs / 60_000L).toInt()

        companion object {
            val STANDARD = Bar(TrackerSensitivity.STANDARD, FOLLOW_MS, GAP_MS, FOLLOW_PLACES, 2)
            val LOW = Bar(TrackerSensitivity.LOW, 60 * 60_000L, GAP_MS, 4, 3)
            val HIGH = Bar(TrackerSensitivity.HIGH, 15 * 60_000L, 10 * 60_000L, 2, 2)
        }
    }

    enum class Kind { FOLLOW, PLACES }

    data class Spot(val lat: Double, val lon: Double)

    data class Notice(
        val id: String,
        val kind: Kind,
        val deviceKey: String,
        val name: String,
        val mac: String,
        val rssi: Int,
        val minutes: Int = 0,
        val places: Int = 0,
        val alsoPlaces: Int = 0,
        val stops: List<Spot> = emptyList(),
        /** The bar that raised this warning. An older notice is Standard. */
        val sensitivity: TrackerSensitivity = TrackerSensitivity.STANDARD,
        /** Find My chip text. Blank when that hear did not name a type. */
        val findMyType: String = "",
    )

    data class Episode(
        val id: String,
        val deviceKey: String,
        val name: String,
        val mac: String,
        val rssi: Int,
        val startedAt: Long,
        val lastHeard: Long,
        val spots: List<Spot> = emptyList(),
        val seen: Boolean = false,
        val raised: Boolean = false,
        /** Time credited from separated hears. A hear fills at most [CREDIT_MS]. */
        val coveredMs: Long = 0,
        /** When the last separated hear was credited. Independent of [lastHeard]. */
        val lastCreditAt: Long = 0,
        /** Separated hears collapsed into runs. Used for the recent hole. */
        val runs: List<HearRun> = emptyList(),
        /** Chip text from the latest separated Find My hear. Blank when that hear did not name a type. */
        val findMyType: String = "",
    )

    data class HearRun(val start: Long, val end: Long)

    /**
     * Extra gate on the separated popup. Off, or without a High performance scan
     * and a fresh speed, leaves the chosen heard-for time and places.
     */
    data class PassRule(
        val on: Boolean = false,
        val performance: Boolean = false,
        val speedKnown: Boolean = false,
        val highway: Boolean = false,
    ) {
        val active: Boolean get() = on && performance && speedKnown
    }

    data class SeparatedHit(val mac: String, val rssi: Int)

    data class Hear(
        val device: Sighting,
        val packet: RadioFacts,
        val fleetNames: List<String> = emptyList(),
        val custom: String? = null,
    )

    data class FollowResult(
        val episodes: List<Episode>,
        val ready: List<Notice>,
    )

    /**
     * Move a separated clock from the earlier Find My address onto the new one.
     * The old address is [fromMac]. Samsung stays on its privacy id and is not listed here.
     */
    data class AddressCarry(
        val fromKey: String,
        val fromMac: String,
        val toKey: String,
        val toMac: String,
    )

    data class PlaceRow(
        val id: String,
        val deviceKey: String,
        val name: String,
        val mac: String,
        val rssi: Int,
        val count: Int,
        val stops: List<Spot> = emptyList(),
        /** Chip text from the radio stored now. Blank when the type was not read. */
        val findMyType: String = "",
    )

    data class PlaceResult(
        val seen: Set<String>,
        val fresh: List<Notice>,
    )

    fun follow(
        episodes: List<Episode>,
        hears: List<Hear>,
        mine: Set<String>,
        lat: Double?,
        lon: Double?,
        now: Long,
        enabled: Boolean,
        pass: PassRule = PassRule(),
        bar: Bar = Bar.STANDARD,
        carries: List<AddressCarry> = emptyList(),
    ): FollowResult {
        if (!enabled) return FollowResult(emptyList(), emptyList())
        val open = episodes.filter { now - it.lastHeard <= bar.gapMs }.associateBy { it.id }.toMutableMap()
        applyCarries(open, carries)
        for (hear in hears) {
            if (hear.device.kind != RadioKind.BLE) continue
            if (hear.device.key in mine) {
                val mac = hear.device.mac
                open.entries.removeAll { it.value.deviceKey == hear.device.key || it.value.mac == mac }
                continue
            }
            val read = read(hear)
            when (read?.state) {
                Sep.NEAR -> open.remove(read.id)
                Sep.SEPARATED -> {
                    val prev = open[read.id]
                    val credit = if (prev == null) {
                        0L
                    } else {
                        (now - prev.lastCreditAt).coerceAtLeast(0L).coerceAtMost(CREDIT_MS)
                    }
                    open[read.id] = Episode(
                        id = read.id,
                        deviceKey = hear.device.key,
                        name = label(hear),
                        mac = hear.device.mac,
                        rssi = hear.device.rssi,
                        startedAt = prev?.startedAt ?: now,
                        lastHeard = now,
                        spots = addSpot(prev?.spots.orEmpty(), lat, lon),
                        seen = prev?.seen == true,
                        raised = prev?.raised == true,
                        coveredMs = (prev?.coveredMs ?: 0L) + credit,
                        lastCreditAt = now,
                        runs = noteRun(prev?.runs.orEmpty(), now),
                        findMyType = findMyLabel(hear),
                    )
                }
                else -> {
                    val mac = hear.device.mac
                    for ((id, episode) in open) {
                        if (episode.mac != mac && episode.deviceKey != hear.device.key) continue
                        open[id] = episode.copy(
                            deviceKey = hear.device.key,
                            name = label(hear).ifBlank { episode.name },
                            rssi = hear.device.rssi,
                            lastHeard = now,
                        )
                    }
                }
            }
        }
        val ready = ArrayList<Notice>()
        val strict = pass.active
        val next = open.values.map { episode ->
            val spotsOk = if (strict && pass.highway) {
                true
            } else {
                episode.spots.size >= bar.places
            }
            val heardOk = !strict || timeCovered(episode, now, bar)
            val due = !episode.seen && !episode.raised &&
                now - episode.startedAt >= bar.heardMs &&
                spotsOk &&
                heardOk
            if (!due) {
                episode
            } else {
                ready += Notice(
                    id = episode.id,
                    kind = Kind.FOLLOW,
                    deviceKey = episode.deviceKey,
                    name = episode.name,
                    mac = episode.mac,
                    rssi = episode.rssi,
                    minutes = ((now - episode.startedAt) / 60_000L).toInt().coerceAtLeast(bar.heardMinutes),
                    places = episode.spots.size,
                    stops = episode.spots,
                    sensitivity = bar.sensitivity,
                    findMyType = episode.findMyType,
                )
                episode.copy(raised = true)
            }
        }
        return FollowResult(next, ready)
    }

    /**
     * The clock already running on the earlier address keeps its start.
     * No clock there means this does not open one. A young clock on the new
     * address is folded in. It does not start a second warning.
     */
    private fun applyCarries(open: MutableMap<String, Episode>, carries: List<AddressCarry>) {
        for (carry in carries) {
            val fromId = "ble:${carry.fromMac}"
            val toId = "ble:${carry.toMac}"
            val old = open.remove(fromId) ?: continue
            val young = open[toId]
            open[toId] = if (young == null) {
                old.copy(id = toId, deviceKey = carry.toKey, mac = carry.toMac)
            } else {
                var spots = old.spots
                for (spot in young.spots) spots = addSpot(spots, spot.lat, spot.lon)
                Episode(
                    id = toId,
                    deviceKey = carry.toKey,
                    name = young.name.ifBlank { old.name },
                    mac = carry.toMac,
                    rssi = young.rssi,
                    startedAt = old.startedAt,
                    lastHeard = maxOf(old.lastHeard, young.lastHeard),
                    spots = spots,
                    seen = old.seen || young.seen,
                    raised = old.raised || young.raised,
                    coveredMs = old.coveredMs + young.coveredMs,
                    lastCreditAt = maxOf(old.lastCreditAt, young.lastCreditAt),
                    runs = (old.runs + young.runs).sortedBy { it.start },
                    findMyType = young.findMyType.ifBlank { old.findMyType },
                )
            }
        }
    }

    /** Separated reads in this batch. Mine stays out. Near-owner stays out. */
    fun separatedHits(hears: List<Hear>, mine: Set<String>): List<SeparatedHit> {
        val out = ArrayList<SeparatedHit>()
        for (hear in hears) {
            if (hear.device.kind != RadioKind.BLE) continue
            if (hear.device.key in mine) continue
            val read = read(hear) ?: continue
            if (read.state != Sep.SEPARATED) continue
            out += SeparatedHit(hear.device.mac, hear.device.rssi)
        }
        return out
    }

    /**
     * [armed] false records every finder already at [stops] and raises nothing.
     * A later crossing, after the count drops below that, can raise again.
     * [stops] is only this warning. The Places report stays at [PlaceMemory.MIN_PLACES].
     */
    fun places(
        seen: Set<String>,
        rows: List<PlaceRow>,
        armed: Boolean,
        stops: Int = PlaceMemory.MIN_PLACES,
        sensitivity: TrackerSensitivity = TrackerSensitivity.STANDARD,
    ): PlaceResult {
        val qualified = rows.filter { it.id.startsWith("ble:") && it.count >= stops }
        val ids = qualified.map { it.id }.toSet()
        if (!armed) return PlaceResult(ids, emptyList())
        val fresh = qualified.filter { it.id !in seen }.map { row ->
            Notice(
                id = "places:${row.id}",
                kind = Kind.PLACES,
                deviceKey = row.deviceKey,
                name = row.name,
                mac = row.mac,
                rssi = row.rssi,
                places = row.count,
                stops = row.stops,
                sensitivity = sensitivity,
                findMyType = row.findMyType,
            )
        }
        return PlaceResult(ids, fresh)
    }

    /** One warning per radio. The separated sentence wins, and keeps the place count. */
    fun merge(followReady: List<Notice>, placeFresh: List<Notice>): List<Notice> {
        val byDevice = placeFresh.associateBy { it.deviceKey }
        val followKeys = followReady.map { it.deviceKey }.toSet()
        val follow = followReady.map { notice ->
            val extra = byDevice[notice.deviceKey] ?: return@map notice
            notice.copy(alsoPlaces = extra.places)
        }
        return follow + placeFresh.filter { it.deviceKey !in followKeys }
    }

    private enum class Sep { SEPARATED, NEAR }

    private data class Read(val id: String, val state: Sep)

    private fun read(hear: Hear): Read? {
        val device = hear.device
        val smart = smartRead(hear.packet)
        if (smart != null) {
            val state = when {
                smart.separated -> Sep.SEPARATED
                smart.state != null -> Sep.NEAR
                else -> return null
            }
            return Read("smarttag:${smart.privacyId}", state)
        }
        var near = false
        var separated = false
        when (dult(hear.packet)) {
            Sep.NEAR -> near = true
            Sep.SEPARATED -> separated = true
            null -> Unit
        }
        when (findHub(hear.packet)) {
            Sep.NEAR -> near = true
            Sep.SEPARATED -> separated = true
            null -> Unit
        }
        when (findMy(device, hear.packet)) {
            Sep.NEAR -> near = true
            Sep.SEPARATED -> separated = true
            null -> Unit
        }
        val state = when {
            near -> Sep.NEAR
            separated -> Sep.SEPARATED
            else -> return null
        }
        return Read("ble:${device.mac}", state)
    }

    /** Blank unless this hear is a separated Find My frame with a readable type. */
    private fun findMyLabel(hear: Hear): String {
        if (findMy(hear.device, hear.packet) != Sep.SEPARATED) return ""
        return FindMyType.warningLabel(hear.packet.mfgRecords)
    }

    private fun label(hear: Hear): String {
        val custom = hear.custom?.trim().orEmpty()
        if (custom.isNotEmpty() && !custom.equals(hear.device.mac, ignoreCase = true)) return custom
        val advertised = hear.device.name.trim()
        if (advertised.isNotEmpty() && !advertised.equals(hear.device.mac, ignoreCase = true)) {
            return advertised
        }
        return hear.fleetNames.firstOrNull { it.isNotBlank() }.orEmpty()
    }

    /**
     * Keep the longest recent window, which is Low. Trimming to the bar in use
     * would drop hears when the choice later moves to Low.
     */
    private fun noteRun(runs: List<HearRun>, at: Long): List<HearRun> {
        val cut = at - Bar.LOW.recentMs
        val kept = runs.filter { it.end >= cut }
        val last = kept.lastOrNull()
        return if (last != null && at >= last.end && at - last.end <= CREDIT_MS) {
            kept.dropLast(1) + last.copy(end = at)
        } else {
            kept + HearRun(at, at)
        }
    }

    /** Half the episode, and at least the bar's credit floor, with no long hole near the end. */
    private fun timeCovered(episode: Episode, now: Long, bar: Bar): Boolean {
        val span = episode.lastHeard - episode.startedAt
        if (span <= 0L || episode.coveredMs < bar.coverMinMs) return false
        if (episode.coveredMs * 2 < span) return false
        return recentGapOk(episode.runs, now, episode.startedAt, bar)
    }

    /** A hole equal to the limit still passes. */
    private fun recentGapOk(runs: List<HearRun>, now: Long, startedAt: Long, bar: Bar): Boolean {
        val windowStart = maxOf(startedAt, now - bar.recentMs)
        val ordered = runs
            .filter { it.end >= windowStart && it.start <= now }
            .sortedBy { it.start }
        if (ordered.isEmpty()) return now - windowStart <= bar.recentGapMs
        var cursor = windowStart
        for (run in ordered) {
            val start = if (run.start < windowStart) windowStart else run.start
            if (start - cursor > bar.recentGapMs) return false
            if (run.end > cursor) cursor = run.end
        }
        return now - cursor <= bar.recentGapMs
    }

    private fun addSpot(spots: List<Spot>, lat: Double?, lon: Double?): List<Spot> {
        if (lat == null || lon == null) return spots
        if (spots.any { Geo.meters(it.lat, it.lon, lat, lon) < APART_M }) return spots
        return spots + Spot(lat, lon)
    }

    private fun smartRead(packet: RadioFacts): SmartTag.Read? {
        for (rec in packet.serviceData) {
            if (!SmartTag.isService(rec.uuid)) continue
            SmartTag.parse(rec.dataHex)?.let { return it }
        }
        return null
    }

    private fun dult(packet: RadioFacts): Sep? {
        for (rec in packet.serviceData) {
            if (uuidShort(rec.uuid) != "FCB2") continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            if (bytes.size < 2) continue
            return if (bytes[1].toInt() and 0x01 == 0) Sep.SEPARATED else Sep.NEAR
        }
        return null
    }

    private fun findHub(packet: RadioFacts): Sep? {
        for (rec in packet.serviceData) {
            if (uuidShort(rec.uuid) != "FEAA") continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            if (bytes.isEmpty()) continue
            return when (bytes[0].toInt() and 0xFF) {
                0x41 -> Sep.SEPARATED
                0x40 -> Sep.NEAR
                else -> null
            }
        }
        return null
    }

    /**
     * Same lengths as the live chip. Any length except the short form uses the
     * recent-owner bit. Set stops the clock. Clear starts it. The short form
     * stops the clock and does not start it. A phone stays out.
     */
    private fun findMy(device: Sighting, packet: RadioFacts): Sep? {
        if (applePhone(device, packet)) return null
        var near = false
        var separated = false
        for (rec in packet.mfgRecords) {
            if (rec.companyId != 0x004C) continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            for (tlv in appleTlvs(bytes)) {
                if (tlv.type != 0x12) continue
                val data = tlv.data
                if (data.isEmpty()) continue
                when {
                    data.size == 0x02 -> near = true
                    data[0].toInt() and 0x04 != 0 -> near = true
                    else -> separated = true
                }
            }
        }
        return when {
            near -> Sep.NEAR
            separated -> Sep.SEPARATED
            else -> null
        }
    }

    private fun applePhone(device: Sighting, packet: RadioFacts): Boolean {
        if (device.name.contains("AirTag", ignoreCase = true)) return false
        if (hasFd44(device) || hasFd44(packet)) return false
        if ("fleet-apple-device" in device.fleetIds || "fleet-apple-audio" in device.fleetIds) return true
        for (rec in packet.mfgRecords) {
            if (rec.companyId != 0x004C) continue
            val bytes = hexBytes(rec.dataHex) ?: continue
            if (appleTlvs(bytes).any { it.type in CONTINUITY }) return true
        }
        return false
    }

    private fun hasFd44(device: Sighting): Boolean =
        device.serviceUuids.any { uuidShort(it) == "FD44" } ||
            device.facts.serviceData.any { uuidShort(it.uuid) == "FD44" }

    private fun hasFd44(packet: RadioFacts): Boolean =
        packet.serviceData.any { uuidShort(it.uuid) == "FD44" }

    private data class Tlv(val type: Int, val data: ByteArray)

    private fun appleTlvs(bytes: ByteArray): List<Tlv> {
        val out = ArrayList<Tlv>(3)
        var i = 0
        while (i + 2 <= bytes.size) {
            val type = bytes[i].toInt() and 0xFF
            val len = bytes[i + 1].toInt() and 0xFF
            if (len <= 0 || i + 2 + len > bytes.size) break
            out += Tlv(type, bytes.copyOfRange(i + 2, i + 2 + len))
            i += 2 + len
        }
        return out
    }

    private fun uuidShort(uuid: String): String {
        val hex = uuid.filter { it.isLetterOrDigit() }.uppercase()
        return when {
            hex.length == 4 -> hex
            hex.length == 32 && hex.startsWith("0000") -> hex.substring(4, 8)
            else -> hex
        }
    }

    private fun hexBytes(hex: String): ByteArray? {
        val clean = hex.filter { it.isLetterOrDigit() }
        if (clean.isEmpty() || clean.length % 2 != 0) return null
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private val CONTINUITY = setOf(
        0x05, 0x07, 0x08, 0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F, 0x10,
    )
}
