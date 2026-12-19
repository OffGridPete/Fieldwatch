package app.fieldwatch.data

import app.fieldwatch.domain.Observation
import app.fieldwatch.domain.OuiLookup
import app.fieldwatch.domain.PresenceSpan
import app.fieldwatch.domain.RssiSample
import app.fieldwatch.domain.ScanStats
import app.fieldwatch.domain.Sighting
import app.fieldwatch.domain.SignatureEngine
import app.fieldwatch.domain.MacUtil
import app.fieldwatch.domain.DetectionPolicy
import app.fieldwatch.domain.FastPair
import app.fieldwatch.domain.Fleet
import app.fieldwatch.domain.HeardFix
import app.fieldwatch.domain.PayloadLocation
import app.fieldwatch.domain.PayloadWindow
import app.fieldwatch.domain.QuietAlert
import app.fieldwatch.domain.QuietEdge
import app.fieldwatch.domain.RadioKind
import app.fieldwatch.domain.Rssi
import app.fieldwatch.domain.withLiveDecode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

class DeviceStore(
    private val engine: SignatureEngine = SignatureEngine(),
) {
    private val live = ConcurrentHashMap<String, Sighting>()
    private val _devices = MutableStateFlow<List<Sighting>>(emptyList())
    val devices: StateFlow<List<Sighting>> = _devices.asStateFlow()

    private val _stats = MutableStateFlow(ScanStats())
    val stats: StateFlow<ScanStats> = _stats.asStateFlow()

    private val historyLimit = 40
    private val evictAfterMs = 15 * 60 * 1000L
    private val evictAnonMs = 3 * 60 * 1000L
    /** Steady-state list size. Fresh radios inside brief hold/stale may exceed this. */
    private val maxLive = 400
    /** Absolute ceiling so a plaza of rotating BLE MACs cannot grow without bound. */
    private val hardLive = 900
    @Volatile private var lastWifiBatchAt = 0L
    @Volatile private var wifiHold = false
    @Volatile private var bleHold = false
    /** Tests freeze this. Live code uses the wall clock. */
    internal var wallClock: () -> Long = { System.currentTimeMillis() }
    /** False after Stop, swipe-away, or process death. A true tick does not reset the latch. */
    @Volatile private var scanLive = false
    private var bleQuietHealthy = false
    private var wifiQuietHealthy = false
    private var bleQuietLive = false
    private var wifiQuietLive = false
    private val pendingQuiet = ArrayList<QuietEdge>()
    private val lock = Any()
    /**
     * Last labeled sighting.
     * The same instance skips the refresh. A stable rule prefix keeps the signature.
     * Chip bytes still follow the full advertisement.
     */
    private val matchStamp = HashMap<String, LabelStamp>(512)
    private var catalogRef: List<Fleet>? = null

    private data class LabelStamp(
        val sighting: Sighting,
        val matchKey: String,
        val decodeKey: String,
    )

    fun keyOf(kind: app.fieldwatch.domain.RadioKind, mac: String) =
        "${kind.name}:${MacUtil.normalize(mac)}"

    fun ingest(observation: Observation, fleets: List<Fleet>, staleSec: Int): Sighting =
        ingestBatch(listOf(observation), fleets, staleSec).first()

    fun ingestBatch(
        observations: List<Observation>,
        fleets: List<Fleet>,
        staleSec: Int,
    ): List<Sighting> = synchronized(lock) {
        if (observations.isEmpty()) return emptyList()
        val out = ArrayList<Sighting>(observations.size)
        val heard = HashMap<String, HeardFix>(observations.size)
        for (observation in observations) {
            val row = upsert(observation)
            out += row
            heard[row.key] = HeardFix(
                facts = observation.facts,
                phoneLat = observation.latitude,
                phoneLon = observation.longitude,
            )
        }
        relabel(out, fleets, heard)
        for (i in out.indices) {
            out[i] = live[out[i].key] ?: out[i]
        }
        out
    }

    private fun upsert(observation: Observation): Sighting {
        val mac = MacUtil.normalize(observation.mac)
        val key = keyOf(observation.kind, mac)
        val now = if (observation.at > 0L) observation.at else wallClock()
        val existing = live[key]
        if (observation.kind == app.fieldwatch.domain.RadioKind.WIFI && !observation.fresh && existing != null) {
            val next = existing.copy(
                name = observation.name.ifBlank { existing.name },
                rssi = if (Rssi.measured(observation.rssi)) observation.rssi else existing.rssi,
                vendorIeOuis = mergeIes(existing.vendorIeOuis, observation.vendorIeOuis),
                facts = existing.facts.merge(observation.facts),
                fastPairPairing = existing.fastPairPairing || FastPair.pairingAdvertised(observation.facts),
            )
            live[key] = next
            return next
        }
        val measured = Rssi.measured(observation.rssi)
        val sample = if (measured) RssiSample(now, observation.rssi) else null
        val merged = if (existing == null) {
            Sighting(
                key = key,
                kind = observation.kind,
                mac = mac,
                name = observation.name,
                rssi = observation.rssi,
                rssiMin = observation.rssi,
                rssiMax = observation.rssi,
                channel = observation.channel,
                frequencyMhz = observation.frequencyMhz,
                vendor = OuiLookup.vendor(mac),
                randomized = MacUtil.isRandomized(mac),
                hiddenSsid = observation.hiddenSsid,
                serviceUuids = observation.serviceUuids,
                manufacturerId = observation.manufacturerId,
                manufacturerDataHex = observation.manufacturerDataHex.take(512),
                rawHex = observation.rawHex.take(1024),
                extras = observation.extras.take(160),
                firstSeen = now,
                lastSeen = now,
                hitCount = 1,
                fleetIds = emptySet(),
                rssiHistory = if (sample != null) listOf(sample) else emptyList(),
                presence = listOf(PresenceSpan(now, null)),
                latitude = observation.latitude,
                longitude = observation.longitude,
                vendorIeOuis = observation.vendorIeOuis,
                facts = observation.facts,
                gpsTrail = gpsStart(observation),
                fastPairPairing = FastPair.pairingAdvertised(observation.facts),
            )
        } else {
            val history = if (sample == null) {
                existing.rssiHistory
            } else if (existing.rssiHistory.size >= historyLimit) {
                existing.rssiHistory.drop(existing.rssiHistory.size - historyLimit + 1) + sample
            } else {
                existing.rssiHistory + sample
            }
            val last = existing.presence.lastOrNull()
            val presence = if (last == null || last.end != null) {
                existing.presence + PresenceSpan(now, null)
            } else {
                existing.presence
            }
            val uuids = if (observation.serviceUuids.isEmpty()) {
                existing.serviceUuids
            } else {
                (existing.serviceUuids + observation.serviceUuids).distinct()
            }
            existing.copy(
                name = observation.name.ifBlank { existing.name },
                rssi = if (measured) observation.rssi else existing.rssi,
                vendor = existing.vendor ?: OuiLookup.vendor(mac),
                rssiMin = if (measured) {
                    if (Rssi.measured(existing.rssiMin)) minOf(existing.rssiMin, observation.rssi)
                    else observation.rssi
                } else existing.rssiMin,
                rssiMax = if (measured) {
                    if (Rssi.measured(existing.rssiMax)) maxOf(existing.rssiMax, observation.rssi)
                    else observation.rssi
                } else existing.rssiMax,
                channel = if (observation.channel != 0) observation.channel else existing.channel,
                frequencyMhz = if (observation.frequencyMhz != 0) observation.frequencyMhz else existing.frequencyMhz,
                hiddenSsid = existing.hiddenSsid || observation.hiddenSsid,
                serviceUuids = uuids,
                manufacturerId = existing.manufacturerId ?: observation.manufacturerId,
                manufacturerDataHex = mergeMfgHex(
                    existing.manufacturerDataHex,
                    observation.manufacturerDataHex,
                ),
                rawHex = when {
                    observation.rawHex.length >= existing.rawHex.length -> observation.rawHex.take(1024)
                    else -> existing.rawHex
                },
                lastSeen = now,
                hitCount = existing.hitCount + 1,
                rssiHistory = history,
                presence = presence,
                latitude = observation.latitude ?: existing.latitude,
                longitude = observation.longitude ?: existing.longitude,
                gpsTrail = gpsAppend(existing.gpsTrail, observation),
                gone = false,
                vendorIeOuis = mergeIes(existing.vendorIeOuis, observation.vendorIeOuis),
                facts = existing.facts.merge(observation.facts),
                fastPairPairing = existing.fastPairPairing || FastPair.pairingAdvertised(observation.facts),
            )
        }
        live[key] = merged
        if (observation.kind == app.fieldwatch.domain.RadioKind.WIFI && observation.fresh) {
            lastWifiBatchAt = wallClock()
        }
        return merged
    }

    private fun relabel(
        touched: Collection<Sighting>,
        fleets: List<Fleet>,
        heard: Map<String, HeardFix> = emptyMap(),
    ) {
        if (fleets !== catalogRef) {
            catalogRef = fleets
            matchStamp.clear()
        }
        // A peer set can relabel a radio that did not advertise again.
        val cluster = fleets.any { it.minPeers > 0 || it.clusterByOui || it.sequentialMac }
        if (cluster || matchStamp.isEmpty()) {
            val pool = ArrayList(live.values)
            if (pool.isEmpty()) return
            val matches = engine.match(pool, fleets)
            val window = engine.payloadWindow(fleets)
            for (d in pool) {
                val cur = live[d.key] ?: continue
                applyLabel(cur, matches[cur.key] ?: emptySet(), fleets, heard[cur.key], window)
            }
            return
        }
        val window = engine.payloadWindow(fleets)
        val needMatch = ArrayList<Sighting>(touched.size)
        for (d in touched) {
            val cur = live[d.key] ?: continue
            val stamp = matchStamp[cur.key]
            if (stamp != null && stamp.sighting === cur) continue
            val mk = matchKeyOf(cur, window)
            val dk = matchIdentity(cur)
            if (stamp != null && stamp.matchKey == mk && stamp.decodeKey == dk) {
                matchStamp[cur.key] = LabelStamp(cur, mk, dk)
                continue
            }
            if (stamp != null && stamp.matchKey == mk) {
                applyLabel(cur, cur.fleetIds, fleets, heard[cur.key], window, mk, dk)
            } else {
                needMatch += cur
            }
        }
        if (needMatch.isEmpty()) return
        val matches = engine.match(needMatch, fleets)
        for (d in needMatch) {
            val cur = live[d.key] ?: continue
            applyLabel(cur, matches[cur.key] ?: emptySet(), fleets, heard[cur.key], window)
        }
    }

    private fun applyLabel(
        cur: Sighting,
        ids: Set<String>,
        fleets: List<Fleet>,
        fix: HeardFix?,
        window: PayloadWindow,
        knownMatch: String? = null,
        knownDecode: String? = null,
    ) {
        val labeled = if (ids == cur.fleetIds) cur else cur.copy(fleetIds = ids)
        val next = PayloadLocation.applySticky(labeled, fleets, fix).withLiveDecode(fleets)
        if (next !== cur) live[cur.key] = next
        matchStamp[next.key] = LabelStamp(
            next,
            knownMatch ?: matchKeyOf(next, window),
            knownDecode ?: matchIdentity(next),
        )
    }

    /**
     * Name, vendor IEs, UUIDs, company ids, and the rule prefix of each payload.
     * The length is included so a longer advertisement still rematches.
     * Not RSSI, GPS, or gone.
     */
    private fun matchKeyOf(device: Sighting, window: PayloadWindow): String {
        val ies = device.vendorIeOuis
        val uuids = device.serviceUuids
        val mfg = device.facts.mfgRecords
        val sd = device.facts.serviceData
        return buildString(64 + device.name.length + ies.size * 10) {
            append(device.name)
            append('\u0001')
            append(if (device.hiddenSsid) 'H' else '-')
            append('\u0001')
            ies.forEach { append(it); append(',') }
            append('\u0001')
            uuids.forEach { append(it); append(',') }
            append('\u0001')
            append(device.manufacturerId ?: -1)
            append('\u0001')
            append(window.clip(device.manufacturerDataHex, manufacturer = true))
            append('\u0001')
            mfg.forEach {
                append(it.companyId)
                append('=')
                append(window.clip(it.dataHex, manufacturer = true))
                append(',')
            }
            append('\u0001')
            sd.forEach {
                append(it.uuid)
                append('=')
                append(window.clip(it.dataHex, manufacturer = false))
                append(',')
            }
        }
    }

    /** Full payloads, for chip refresh. Not RSSI, GPS, or gone. */
    private fun matchIdentity(device: Sighting): String {
        val ies = device.vendorIeOuis
        val uuids = device.serviceUuids
        val mfg = device.facts.mfgRecords
        val sd = device.facts.serviceData
        return buildString(64 + device.name.length + ies.size * 10) {
            append(device.name)
            append('\u0001')
            append(if (device.hiddenSsid) 'H' else '-')
            append('\u0001')
            ies.forEach { append(it); append(',') }
            append('\u0001')
            uuids.forEach { append(it); append(',') }
            append('\u0001')
            append(device.manufacturerId ?: -1)
            append('\u0001')
            append(device.manufacturerDataHex)
            append('\u0001')
            mfg.forEach { append(it.companyId); append('='); append(it.dataHex); append(',') }
            append('\u0001')
            sd.forEach { append(it.uuid); append('='); append(it.dataHex); append(',') }
        }
    }

    /** GPS-trailed radios still being heard stay through a plaza flood. */
    private fun crowdPinned(device: Sighting, now: Long, lingerMs: Long): Boolean =
        now - device.lastSeen <= lingerMs && device.gpsTrail.size >= 2

    /** Drop unnamed past linger first. Fresh hold-window radios stay until [hardLive]. */
    private fun evictOverflow(now: Long, lingerMs: Long) {
        if (live.size <= maxLive) return
        fun drop(rows: List<Sighting>, count: Int) {
            if (count <= 0) return
            rows.take(count).forEach {
                live.remove(it.key)
                matchStamp.remove(it.key)
            }
        }
        val unnamed = live.values.filter { it.fleetIds.isEmpty() }
        val expired = unnamed.filter { now - it.lastSeen > lingerMs }.sortedBy { it.lastSeen }
        drop(expired, live.size - maxLive)
        if (live.size <= maxLive) return
        if (live.size <= hardLive) return
        val stillUnnamed = live.values.filter {
            it.fleetIds.isEmpty() && !crowdPinned(it, now, lingerMs)
        }.sortedBy { it.lastSeen }
        drop(stillUnnamed, live.size - hardLive)
        if (live.size <= hardLive) return
        val unpinned = live.values.filter { !crowdPinned(it, now, lingerMs) }.sortedBy { it.lastSeen }
        drop(unpinned, live.size - hardLive)
        if (live.size <= hardLive) return
        drop(live.values.sortedBy { it.lastSeen }, live.size - hardLive)
    }

    fun refresh(
        fleets: List<Fleet>,
        staleSec: Int,
        tick: Observation? = null,
        policy: DetectionPolicy = DetectionPolicy(),
        decaySec: Int = 0,
    ) {
        synchronized(lock) { refreshLocked(fleets, staleSec, tick, policy, decaySec) }
    }

    private fun refreshLocked(
        fleets: List<Fleet>,
        staleSec: Int,
        tick: Observation? = null,
        policy: DetectionPolicy = DetectionPolicy(),
        decaySec: Int = 0,
    ) {
        val now = wallClock()
        val staleMs = staleSec.coerceAtLeast(15) * 1000L
        val lingerMs = maxOf(staleMs, decaySec.coerceAtLeast(0) * 1000L)
        val wifiScanFresh = lastWifiBatchAt != 0L && now - lastWifiBatchAt <= lingerMs
        // The first healthy pass after a hold, a start, or a location quiet drops edges.
        val bleWasLive = scanLive && bleQuietLive && bleQuietHealthy
        val wifiWasLive = scanLive && wifiQuietLive && wifiQuietHealthy
        live.replaceAll { _, device ->
            val wasGone = device.gone
            val gone = !stillHeard(
                kind = device.kind,
                lastSeen = device.lastSeen,
                alreadyGone = wasGone,
                now = now,
                lingerMs = lingerMs,
                wifiScanFresh = wifiScanFresh,
                wifiHold = wifiHold,
                bleHold = bleHold,
            )
            val last = device.presence.lastOrNull()
            val spanStart = if (last != null && last.end == null) last.start else null
            // Copy the span so a row already on screen keeps its open end.
            val presence = when {
                gone && last != null && last.end == null ->
                    device.presence.dropLast(1) + last.copy(end = device.lastSeen)
                !gone && last != null && last.end != null ->
                    device.presence.dropLast(1) + last.copy(end = null)
                else -> device.presence
            }
            val kindLive = when (device.kind) {
                RadioKind.BLE -> bleWasLive
                RadioKind.WIFI -> wifiWasLive
            }
            if (!wasGone && gone && spanStart != null && kindLive &&
                QuietAlert.heardLongEnough(spanStart, device.lastSeen) &&
                QuietAlert.onTime(device.kind, device.lastSeen, now, lingerMs)
            ) {
                pendingQuiet += QuietEdge(
                    key = device.key,
                    kind = device.kind,
                    mac = device.mac,
                    name = device.displayName,
                    rssi = device.rssi,
                    lastSeen = device.lastSeen,
                    spanStart = spanStart,
                )
            }
            if (device.gone == gone && presence === device.presence) {
                device
            } else {
                device.copy(gone = gone, presence = presence)
            }
        }
        bleQuietLive = bleQuietHealthy
        wifiQuietLive = wifiQuietHealthy
        relabel(live.values, fleets)
        live.values.filter { device ->
            val cut = if (device.fleetIds.isEmpty()) evictAnonMs else evictAfterMs
            device.lastSeen < now - cut
        }.forEach {
            live.remove(it.key)
            matchStamp.remove(it.key)
        }
        evictOverflow(now, lingerMs)
        val published = live.values.toList()
        _devices.value = published
        _stats.update { prev ->
            prev.copy(
                wifiFrames = prev.wifiFrames + if (tick?.kind == app.fieldwatch.domain.RadioKind.WIFI) 1 else 0,
                bleAdvs = prev.bleAdvs + if (tick?.kind == app.fieldwatch.domain.RadioKind.BLE) 1 else 0,
                devicesSeen = published.size,
                namedNow = published.count { !it.gone && it.fleetIds.isNotEmpty() },
                wifiNow = published.count {
                    it.kind == app.fieldwatch.domain.RadioKind.WIFI &&
                        (now - it.lastSeen <= staleMs || !wifiScanFresh || wifiHold)
                },
                bleNow = published.count {
                    it.kind == app.fieldwatch.domain.RadioKind.BLE && (!it.gone || bleHold)
                },
                lastWifiScanAt = when {
                    lastWifiBatchAt > 0L -> lastWifiBatchAt
                    tick?.kind == app.fieldwatch.domain.RadioKind.WIFI && tick.fresh -> now
                    else -> prev.lastWifiScanAt
                },
            )
        }
    }

    fun setScanning(on: Boolean, throttleHint: String = "") {
        if (on) {
            scanLive = true
        } else {
            synchronized(lock) {
                scanLive = false
                bleQuietHealthy = false
                wifiQuietHealthy = false
                bleQuietLive = false
                wifiQuietLive = false
                pendingQuiet.clear()
            }
        }
        _stats.update {
            it.copy(
                scanning = on,
                throttleHint = throttleHint,
                hearing = if (on) it.hearing else true,
            )
        }
    }

    /** The scan is up, and Android is or is not delivering radio results. */
    fun setHearing(on: Boolean) {
        _stats.update { it.copy(hearing = on) }
    }

    fun setScanRadio(
        wifiOn: Boolean,
        wifiWaiting: Boolean,
        bleOn: Boolean,
        bleRunning: Boolean,
        bleParked: Boolean,
        bleRetrying: Boolean,
        bleStarting: Boolean,
        bleHitsLastMin: Int,
    ) {
        _stats.update {
            it.copy(
                wifiRadioOn = wifiOn,
                wifiWaitingOnOs = wifiWaiting,
                bleRadioOn = bleOn,
                bleRunning = bleRunning,
                bleParked = bleParked,
                bleRetrying = bleRetrying,
                bleStarting = bleStarting,
                bleHitsLastMin = bleHitsLastMin,
            )
        }
    }

    fun setRadioHold(wifi: Boolean = wifiHold, ble: Boolean = bleHold) {
        val enterWifi = wifi && !wifiHold
        val enterBle = ble && !bleHold
        wifiHold = wifi
        bleHold = ble
        if (!enterWifi && !enterBle) return
        synchronized(lock) {
            if (enterWifi) disarmQuiet(RadioKind.WIFI)
            if (enterBle) disarmQuiet(RadioKind.BLE)
        }
    }

    /**
     * Healthy means this scanner is reporting. True does not arm the latch.
     * The next refresh drops the backlog, then later refreshes can cue.
     */
    fun noteQuietScan(bleHealthy: Boolean, wifiHealthy: Boolean) {
        synchronized(lock) {
            if (bleHealthy) {
                bleQuietHealthy = true
            } else {
                disarmQuiet(RadioKind.BLE)
            }
            if (wifiHealthy) {
                wifiQuietHealthy = true
            } else {
                disarmQuiet(RadioKind.WIFI)
            }
        }
    }

    fun isScanLive(): Boolean = scanLive

    /** Live scan loop only. Empty after Stop, and the pending edges are dropped. */
    fun takeQuietEdges(): List<QuietEdge> = synchronized(lock) {
        if (!scanLive) {
            pendingQuiet.clear()
            return emptyList()
        }
        val out = pendingQuiet.toList()
        pendingQuiet.clear()
        out
    }

    private fun disarmQuiet(kind: RadioKind) {
        when (kind) {
            RadioKind.BLE -> {
                bleQuietHealthy = false
                bleQuietLive = false
            }
            RadioKind.WIFI -> {
                wifiQuietHealthy = false
                wifiQuietLive = false
            }
        }
        pendingQuiet.removeAll { it.kind == kind }
    }

    fun bumpLogs(lines: Long) {
        _stats.update { it.copy(logLines = lines) }
    }

    fun clearGpsTrails() = synchronized(lock) {
        live.replaceAll { _, device ->
            if (device.gpsTrail.isEmpty() && device.latitude == null && device.longitude == null) {
                device
            } else {
                device.copy(gpsTrail = emptyList(), latitude = null, longitude = null)
            }
        }
        _devices.value = live.values.toList()
    }

    fun find(key: String): Sighting? = live[key]

    private fun gpsStart(observation: Observation): List<app.fieldwatch.domain.GpsSample> {
        val lat = observation.latitude ?: return emptyList()
        val lon = observation.longitude ?: return emptyList()
        val rssi = if (Rssi.measured(observation.rssi)) observation.rssi else 0
        return listOf(app.fieldwatch.domain.GpsSample(observation.at, lat, lon, rssi))
    }

    private fun gpsAppend(
        trail: List<app.fieldwatch.domain.GpsSample>,
        observation: Observation,
    ): List<app.fieldwatch.domain.GpsSample> {
        val lat = observation.latitude ?: return trail
        val lon = observation.longitude ?: return trail
        val rssi = if (Rssi.measured(observation.rssi)) observation.rssi else 0
        return app.fieldwatch.domain.Geo.append(trail, observation.at, lat, lon, rssi)
    }

    private fun mergeMfgHex(old: String, extra: String): String {
        if (extra.isBlank()) return old
        if (old.isBlank()) return extra.take(512)
        if (extra.take(2).equals(old.take(2), ignoreCase = true) && extra.length >= old.length) {
            return extra.take(512)
        }
        return old
    }

    private fun mergeIes(old: List<String>, extra: List<String>): List<String> {
        if (extra.isEmpty()) return old
        if (old.isEmpty()) return extra
        return (old + extra).distinct()
    }

    companion object {
        /**
         * A late Wi-Fi scan or a BLE restart must not un-gone radios that already
         * aged out. Hold only keeps currently-live rows from flipping gone.
         */
        fun stillHeard(
            kind: app.fieldwatch.domain.RadioKind,
            lastSeen: Long,
            alreadyGone: Boolean,
            now: Long,
            lingerMs: Long,
            wifiScanFresh: Boolean,
            wifiHold: Boolean,
            bleHold: Boolean,
        ): Boolean {
            if (now - lastSeen <= lingerMs) return true
            return when (kind) {
                app.fieldwatch.domain.RadioKind.WIFI ->
                    if (wifiHold || !wifiScanFresh) !alreadyGone else false
                app.fieldwatch.domain.RadioKind.BLE ->
                    if (bleHold) !alreadyGone else false
            }
        }
    }
}
