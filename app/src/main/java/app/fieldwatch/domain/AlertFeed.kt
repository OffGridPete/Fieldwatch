package app.fieldwatch.domain

import java.util.Locale

/**
 * One local alert for another app on this phone.
 * The builder decides what may leave. The sender only delivers that map.
 * Nothing is queued, retried, or put on the network.
 */
object AlertFeed {
    const val ACTION = "app.fieldwatch.ALERT"
    const val TEXT_MAX = 180
    const val PACKAGE_MAX = 200
    const val TOKEN_LENGTH = 8
    const val PACKAGE_EXAMPLE = "net.dinglisch.android.taskerm"

    const val KIND_WATCHED = "watched_radio"
    const val KIND_QUIET = "radio_quiet"
    const val KIND_TRACKER = "tracker"
    const val KIND_DRONE = "drone_near"
    const val KIND_SWARM = "drone_swarm"
    const val KIND_EMERGENCY = "remote_id"
    const val KIND_GNSS = "gnss"
    const val KIND_CELL = "cell"
    const val KIND_TRUSTED = "trusted_network"
    const val KIND_CAMERA = "camera"

    /** Extra names the sender will copy. Anything else stays off the broadcast. */
    val EXTRA_KEYS = setOf(
        "kind",
        "time",
        "text",
        "token",
        "class",
        "signature",
        "name",
        "radio",
        "rssi",
        "address",
        "lat",
        "lon",
    )

    /** 32 symbols. 0, O, 1, and I are left out so a token is easy to read. */
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val PACKAGE_RE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    private val MAC_RE = Regex("(?i)\\b[0-9a-f]{2}([:-][0-9a-f]{2}){5}\\b")
    private val CONTROL_RE = Regex("[\\p{Cc}\\p{Zl}\\p{Zp}]+")
    private val SPACE_RE = Regex("[\\s\\p{Z}]+")
    private val BARE = setOf(KIND_GNSS, KIND_CELL, KIND_SWARM, KIND_CAMERA)

    /**
     * What a real alert wants to say. Address is a MAC only when the caller has one.
     * Phone position is not here. The builder adds it from the phone fix, or leaves it off.
     */
    data class Event(
        val kind: String,
        val text: String,
        val timeMs: Long,
        val signatureClass: String = "",
        val signature: String = "",
        val name: String = "",
        val radio: String = "",
        val rssi: Int? = null,
        val address: String = "",
    )

    fun newToken(random: java.util.Random = java.util.Random()): String = buildString(TOKEN_LENGTH) {
        repeat(TOKEN_LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    fun cleanToken(raw: String?): String {
        val text = raw?.trim()?.uppercase(Locale.US).orEmpty()
        if (text.length != TOKEN_LENGTH || text.any { it !in ALPHABET }) return ""
        return text
    }

    /** A loaded phone with no token is an upgrade. A bad token is replaced. */
    fun ensure(settings: AppSettings, random: java.util.Random = java.util.Random()): AppSettings {
        val token = cleanToken(settings.alertFeedToken)
        if (token.isNotEmpty() && token == settings.alertFeedToken) return settings
        return settings.copy(alertFeedToken = token.ifEmpty { newToken(random) })
    }

    /** A shared settings file does not carry this phone's token. */
    fun forExport(settings: AppSettings): AppSettings =
        if (settings.alertFeedToken.isEmpty()) settings else settings.copy(alertFeedToken = "")

    /** Null when the typed name cannot be the only receiver. */
    fun packageName(raw: String): String? {
        val text = raw.trim()
        if (text.length !in 3..PACKAGE_MAX) return null
        if (!PACKAGE_RE.matches(text)) return null
        return text
    }

    /**
     * Warning line. Control characters and MAC-shaped text come out.
     * The result is at most [TEXT_MAX] characters.
     */
    fun line(raw: String): String {
        val cut = if (raw.length > 4_000) raw.take(4_000) else raw
        val opened = SPACE_RE.replace(MAC_RE.replace(CONTROL_RE.replace(cut, " "), " "), " ").trim()
        return clip(opened, TEXT_MAX)
    }

    /** Uppercase colon form, or null when [raw] is not one MAC. */
    fun macExtra(raw: String): String? {
        val hex = raw.filter { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
        if (hex.length != 12) return null
        return hex.chunked(2).joinToString(":") { it.uppercase(Locale.US) }
    }

    fun radioToken(kind: RadioKind): String = when (kind) {
        RadioKind.BLE -> "ble"
        RadioKind.WIFI -> "wifi"
    }

    /**
     * Fleet on the watch row, else the first catalog fleet this radio matches.
     * Catalog order, so the choice stays put.
     */
    fun fleetOf(fleetId: String?, deviceFleetIds: Set<String>, fleets: List<Fleet>): Fleet? {
        if (!fleetId.isNullOrBlank()) {
            fleets.firstOrNull { it.id == fleetId }?.let { return it }
        }
        return fleets.firstOrNull { it.id in deviceFleetIds }
    }

    /** One new watched radio. The text is the custom name, the signature, or the class. */
    fun watched(target: WatchTarget, device: Sighting, fleets: List<Fleet>, timeMs: Long): Event {
        val fleet = fleetOf(target.fleetId, device.fleetIds, fleets)
        val signature = fleet?.name?.trim().orEmpty()
        val klass = fleet?.kind?.label().orEmpty()
        val custom = if (target.deviceKey != null) target.label.trim() else ""
        val name = distinctName(custom, signature)
        val text = name.ifBlank { signature.ifBlank { klass } }
        return Event(
            kind = KIND_WATCHED,
            text = text,
            timeMs = timeMs,
            signatureClass = klass,
            signature = signature,
            name = name,
            radio = radioToken(device.kind),
            rssi = device.rssi.takeIf { Rssi.measured(it) },
            address = device.mac,
        )
    }

    /** One named radio that went quiet. The sentence is the warning. The MAC stays out of it. */
    fun quiet(
        row: WatchTarget,
        edge: QuietEdge,
        device: Sighting?,
        fleets: List<Fleet>,
        cueName: String,
        timeMs: Long,
    ): Event {
        val fleet = fleetOf(row.fleetId, device?.fleetIds ?: emptySet(), fleets)
        val signature = fleet?.name?.trim().orEmpty()
        val klass = fleet?.kind?.label().orEmpty()
        val sentence = LanguageText.text("alert.quiet.voice", mapOf("name" to cueName))
        return Event(
            kind = KIND_QUIET,
            text = sentence,
            timeMs = timeMs,
            signatureClass = klass,
            signature = signature,
            name = distinctName(row.label.trim(), signature),
            radio = radioToken(edge.kind),
            rssi = edge.rssi.takeIf { Rssi.measured(it) },
            address = edge.mac,
        )
    }

    /**
     * A drone, emergency, or tracker row. [custom] is a named-radio label.
     * Pass [radio], [rssi], and [address] when the notice still has them and the live row does not.
     */
    fun radioEvent(
        kind: String,
        text: String,
        timeMs: Long,
        device: Sighting? = null,
        fleets: List<Fleet> = emptyList(),
        fleetId: String? = null,
        custom: String = "",
        radio: String? = null,
        rssi: Int? = null,
        address: String? = null,
    ): Event {
        val fleet = fleetOf(fleetId, device?.fleetIds ?: emptySet(), fleets)
        val signature = fleet?.name?.trim().orEmpty()
        return Event(
            kind = kind,
            text = text,
            timeMs = timeMs,
            signatureClass = fleet?.kind?.label().orEmpty(),
            signature = signature,
            name = distinctName(custom.trim(), signature),
            radio = radio ?: device?.let { radioToken(it.kind) }.orEmpty(),
            rssi = rssi ?: device?.rssi?.takeIf { Rssi.measured(it) },
            address = address ?: device?.mac.orEmpty(),
        )
    }

    /**
     * Null when this alert must not leave the phone.
     * [phoneLat] and [phoneLon] are this phone's GPS fix. A drone position is not accepted here.
     */
    fun extras(
        settings: AppSettings,
        privacy: Boolean,
        event: Event,
        phoneLat: Double? = null,
        phoneLon: Double? = null,
    ): Map<String, String>? {
        if (privacy || !settings.alertFeed) return null
        if (packageName(settings.alertFeedPackage) == null) return null
        val token = cleanToken(settings.alertFeedToken)
        if (token.isEmpty()) return null
        if (!enabled(settings, event.kind)) return null
        if (event.timeMs <= 0L) return null
        val text = line(event.text)
        if (text.isEmpty()) return null
        val out = LinkedHashMap<String, String>(12)
        out["kind"] = event.kind
        out["time"] = event.timeMs.toString()
        out["text"] = text
        out["token"] = token
        val bare = event.kind in BARE
        if (!bare && event.kind != KIND_TRUSTED) {
            put(out, "class", clip(line(event.signatureClass), 48))
            put(out, "signature", clip(line(event.signature), 80))
            put(out, "name", clip(line(event.name), 80))
        }
        if (!bare) {
            val radio = event.radio.trim().lowercase(Locale.US)
            if (radio == "ble" || radio == "wifi") out["radio"] = radio
            val rssi = event.rssi
            if (settings.alertFeedRssi && rssi != null && Rssi.measured(rssi)) {
                out["rssi"] = rssi.toString()
            }
            if (settings.alertFeedAddress) {
                macExtra(event.address)?.let { out["address"] = it }
            }
        }
        if (settings.alertFeedPosition && inRange(phoneLat, phoneLon)) {
            out["lat"] = coord(phoneLat!!)
            out["lon"] = coord(phoneLon!!)
        }
        return out
    }

    private fun enabled(settings: AppSettings, kind: String): Boolean = when (kind) {
        KIND_WATCHED -> settings.alertFeedWatched
        KIND_QUIET -> settings.alertFeedQuiet
        KIND_TRACKER -> settings.alertFeedTracker
        KIND_DRONE -> settings.alertFeedDrone
        KIND_SWARM -> settings.alertFeedSwarm
        KIND_EMERGENCY -> settings.alertFeedEmergency
        KIND_GNSS -> settings.alertFeedGnss
        KIND_CELL -> settings.alertFeedCell
        KIND_TRUSTED -> settings.alertFeedTrusted
        KIND_CAMERA -> settings.alertFeedCamera
        else -> false
    }

    private fun distinctName(custom: String, signature: String): String {
        if (custom.isEmpty() || custom.equals(signature, ignoreCase = true)) return ""
        return custom
    }

    private fun put(out: MutableMap<String, String>, key: String, value: String) {
        if (value.isNotEmpty()) out[key] = value
    }

    private fun inRange(lat: Double?, lon: Double?): Boolean {
        if (lat == null || lon == null) return false
        if (!lat.isFinite() || !lon.isFinite()) return false
        return lat in -90.0..90.0 && lon in -180.0..180.0
    }

    private fun coord(value: Double): String {
        val text = String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        return if (text == "-0") "0" else text
    }

    private fun clip(text: String, max: Int): String {
        val trimmed = text.trim()
        if (trimmed.length <= max) return trimmed
        var end = max
        if (end > 0 && trimmed[end - 1].isHighSurrogate()) end--
        return trimmed.take(end).trimEnd()
    }
}
