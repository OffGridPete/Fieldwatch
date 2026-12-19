package app.fieldwatch.data

import android.app.ActivityManager
import android.content.Context
import app.fieldwatch.domain.AddressChange
import app.fieldwatch.domain.Automation
import app.fieldwatch.domain.BatteryMark
import app.fieldwatch.domain.DroneNearMark
import app.fieldwatch.domain.CellMark
import app.fieldwatch.domain.CollectionSpan
import app.fieldwatch.domain.Fleet
import app.fieldwatch.domain.FlockCamera
import app.fieldwatch.domain.FloodBurst
import app.fieldwatch.domain.GnssMark
import app.fieldwatch.domain.GpsSample
import app.fieldwatch.domain.PathCameras
import app.fieldwatch.domain.OpenLivePath
import app.fieldwatch.domain.PlaceMemory
import app.fieldwatch.domain.QuietMark
import app.fieldwatch.domain.RadioBookmarks
import app.fieldwatch.domain.Sit
import app.fieldwatch.domain.SwarmBurst
import app.fieldwatch.domain.SitDebrief
import app.fieldwatch.domain.SitDiff
import app.fieldwatch.domain.SitFile
import app.fieldwatch.domain.SitSession
import app.fieldwatch.domain.SitSummary
import app.fieldwatch.domain.SitUi
import app.fieldwatch.domain.Sighting
import app.fieldwatch.domain.WatchTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class SitStore(
    context: Context,
    private val scope: CoroutineScope,
    private val onSitStarted: (String, Long) -> Unit = { _, _ -> },
    private val onSitEnded: (String) -> Unit = {},
    private val onSitDeleted: (List<String>) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val dir = File(context.filesDir, "sits").apply { mkdirs() }
    private var memoryTight = false
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val lock = Any()
    private var open: SitSession? = null
    private var closed: List<SitSummary> = emptyList()
    private var selectedId: String? = null
    private var compareId: String? = null
    private val _ui = MutableStateFlow(SitUi())
    val ui: StateFlow<SitUi> = _ui.asStateFlow()
    /** Null until the camera files have been read. A miss does not move the saved step. */
    private var cameraLookup: (() -> ((Double, Double, Double) -> List<FlockCamera>)?)? = null
    private var cameraJob: Job? = null
    private var cameraPending = false

    fun startFlusher() {
        scope.launch(Dispatchers.Default) {
            while (true) {
                delay(Sit.FLUSH_MS)
                runCatching { flushOpen() }
            }
        }
    }

    suspend fun load() = mutex.withLock {
        withContext(Dispatchers.IO) {
            val files = sitFiles()
            val opened = ArrayList<SitFile>()
            val closedAcc = ArrayList<SitSummary>()
            for (file in files) {
                val parsed = runCatching {
                    json.decodeFromString<SitFile>(file.readText())
                }.getOrNull() ?: continue
                if (parsed.format != Sit.FORMAT && parsed.format.isNotBlank()) continue
                if (parsed.summary.open) opened += parsed
                else closedAcc += parsed.summary
            }
            val keepOpen = opened.maxByOrNull { it.summary.startAt }
            val extraIds = ArrayList<String>()
            for (extra in opened.filter { it.summary.id != keepOpen?.summary?.id }) {
                runCatching { File(dir, "${extra.summary.id}.json").delete() }
                extraIds += extra.summary.id
            }
            if (extraIds.isNotEmpty()) onSitDeleted(extraIds)
            open = keepOpen?.let {
                SitSession(
                    it.summary, it.radios, it.operatorPath, it.floods, it.gnss, it.cells,
                    it.pathCameras, it.cameraKept, it.swarms, it.battery, it.droneNear, it.quiet,
                    it.collection, it.addressChanges,
                    heard = it.heardCount,
                )
            }
            closed = closedAcc.sortedByDescending { it.startAt }
            pruneClosedLocked()
            compareId = SitDiff.defaultSecondSitId(closed, SitDiff.thisSavedId(open?.summary, selectedId))
            publishLocked()
            catchUpCameras()
        }
    }

    /** Both camera files, the same ones the sit report reads. Called off the sit lock. */
    fun watchPathCameras(lookup: () -> ((Double, Double, Double) -> List<FlockCamera>)?) {
        cameraLookup = lookup
    }

    fun ingest(seen: List<Sighting>, fleets: List<Fleet>, watchlist: List<WatchTarget>) {
        if (seen.isEmpty()) return
        val session = synchronized(lock) { open } ?: return
        val watchKeys = RadioBookmarks.radios(watchlist).mapNotNull { it.deviceKey }.toSet()
        val watchedFleets = RadioBookmarks.watchedFleetIds(watchlist)
        val tight = memoryTight()
        synchronized(lock) {
            if (open !== session) return
            memoryTight = tight
            for (device in seen) {
                session.ingest(device, fleets, watchKeys, watchedFleets, tight = tight)
            }
            publishLocked()
        }
    }

    fun noteFloods(incoming: List<FloodBurst>) {
        if (incoming.isEmpty()) return
        synchronized(lock) {
            open?.noteFloods(incoming)
        }
    }

    /** Strong links that just settled. No open sit leaves the file alone. */
    fun noteAddressChanges(incoming: List<AddressChange>) {
        if (incoming.isEmpty()) return
        synchronized(lock) {
            open?.noteAddressChanges(incoming)
        }
    }

    /** No open sit keeps the warning on screen and leaves the file alone. */
    fun noteSwarms(incoming: List<SwarmBurst>) {
        if (incoming.isEmpty()) return
        synchronized(lock) {
            open?.noteSwarms(incoming)
        }
    }

    fun noteCollection(spans: List<CollectionSpan>) {
        synchronized(lock) {
            open?.replaceCollection(spans)
        }
    }

    /** Start of the open sit. Null when none is open. */
    fun openStartAt(): Long? = synchronized(lock) {
        open?.takeIf { it.open }?.summary?.startAt
    }

    fun noteGnss(incoming: List<GnssMark>) {
        if (incoming.isEmpty()) return
        synchronized(lock) {
            open?.noteGnss(incoming)
        }
    }

    /** No open sit keeps the warning and leaves the file alone. */
    fun noteNear(incoming: List<DroneNearMark>) {
        if (incoming.isEmpty()) return
        synchronized(lock) {
            open?.noteNear(incoming)
        }
    }

    fun noteBattery(mark: BatteryMark) {
        synchronized(lock) {
            open?.noteBattery(mark)
        }
    }

    /** No open sit leaves the file alone. */
    fun noteQuiet(mark: QuietMark) {
        synchronized(lock) {
            open?.noteQuiet(mark)
        }
    }

    fun noteCell(incoming: List<CellMark>) {
        if (incoming.isEmpty()) return
        synchronized(lock) {
            open?.noteCell(incoming)
        }
    }

    fun recordPath(lat: Double, lon: Double, at: Long) {
        val accepted = synchronized(lock) { open?.recordPath(lat, lon, at) == true }
        if (accepted) catchUpCameras()
    }

    suspend fun start(
        name: String,
        heard: List<Sighting>,
        fleets: List<Fleet>,
        watchlist: List<WatchTarget>,
        now: Long = System.currentTimeMillis(),
    ): SitSummary? {
        mutex.withLock {
            if (synchronized(lock) { open } != null) return null
            val watchKeys = RadioBookmarks.radios(watchlist).mapNotNull { it.deviceKey }.toSet()
            val watchedFleets = RadioBookmarks.watchedFleetIds(watchlist)
            val session = SitSession.start(
                name = name,
                now = now,
                heard = heard,
                fleets = fleets,
                watchDeviceKeys = watchKeys,
                watchedFleetIds = watchedFleets,
            )
            synchronized(lock) {
                open = session
                selectedId = null
                publishLocked()
            }
            writeSession(session, fleets)
            onSitStarted(session.summary.id, session.summary.startAt)
            return session.summary
        }
    }

    suspend fun end(
        fleets: List<Fleet>,
        now: Long = System.currentTimeMillis(),
    ): SitSummary? {
        mutex.withLock {
            val session = synchronized(lock) { open } ?: return null
            val file = session.end(now, fleets)
            writeFile(file)
            val dropped = synchronized(lock) {
                open = null
                closed = (listOf(file.summary) + closed).sortedByDescending { it.startAt }
                selectedId = file.summary.id
                pruneClosedLocked()
            }
            val notice = dropped?.let { "Dropped oldest sit “$it” (keep ${Sit.CLOSED_CAP})." }
            publishLocked(notice)
            onSitEnded(file.summary.id)
            return file.summary
        }
    }

    suspend fun rename(id: String, raw: String): Boolean {
        mutex.withLock {
            val next = Sit.clipName(raw)
            if (next.isEmpty()) return false
            val session = synchronized(lock) { open }
            if (session != null && session.summary.id == id) {
                if (!session.rename(raw)) return false
                writeSession(session, emptyList())
                synchronized(lock) { publishLocked() }
                return true
            }
            val row = closed.firstOrNull { it.id == id } ?: return false
            if (row.name == next) return false
            val file = readFile(id) ?: return false
            val updated = file.copy(summary = file.summary.copy(name = next))
            writeFile(updated)
            synchronized(lock) {
                closed = closed.map { if (it.id == id) it.copy(name = next) else it }
                publishLocked()
            }
            return true
        }
    }

    suspend fun delete(id: String) {
        mutex.withLock {
            val session = synchronized(lock) { open }
            if (session != null && session.summary.id == id) return
            withContext(Dispatchers.IO) {
                File(dir, "$id.json").delete()
            }
            onSitDeleted(listOf(id))
            synchronized(lock) {
                closed = closed.filterNot { it.id == id }
                if (selectedId == id) selectedId = null
                publishLocked()
            }
        }
    }

    suspend fun deleteAllClosed() {
        mutex.withLock {
            val ids = synchronized(lock) { closed.map { it.id } }
            withContext(Dispatchers.IO) {
                ids.forEach { File(dir, "$it.json").delete() }
            }
            if (ids.isNotEmpty()) onSitDeleted(ids)
            synchronized(lock) {
                closed = emptyList()
                if (selectedId != null && open?.summary?.id != selectedId) selectedId = null
                publishLocked()
            }
        }
    }

    fun select(id: String?) {
        synchronized(lock) {
            selectedId = when {
                id == null -> null
                open?.summary?.id == id -> id
                closed.any { it.id == id } -> id
                else -> null
            }
            publishLocked()
        }
    }

    fun selectCompare(id: String?) {
        synchronized(lock) {
            val thisSaved = SitDiff.thisSavedId(open?.summary, selectedId)
            val choices = SitDiff.secondSitChoices(closed, thisSaved)
            compareId = id?.takeIf { picked -> choices.any { it.id == picked } }
            publishLocked()
        }
    }

    fun sitFile(id: String): SitFile? = readFileBlocking(id)

    /** The sit that was stopped most recently. An open sit is not saved yet. */
    fun newestSavedFile(): SitFile? {
        val picked = Automation.newestSaved(synchronized(lock) { closed }) ?: return null
        return sitFile(picked.id)
    }

    fun consumeNotice() {
        synchronized(lock) { publishLocked(notice = null) }
    }

    fun openSitId(): String? = synchronized(lock) { open?.summary?.id }

    /** Open sit, or the selected closed sit. Null when Reports has no sit to export. */
    fun debriefSitId(): String? = synchronized(lock) { open?.summary?.id ?: selectedId }

    /** A radio still held by the open sit. Closed sits stay on disk. */
    fun sighting(deviceKey: String): Sighting? = synchronized(lock) {
        open?.radio(deviceKey)?.toSighting()
    }

    /** Sit name while that sit's path is still one place. A drive leaves the name off. */
    fun clusterLabel(): String? = synchronized(lock) {
        open?.onePlaceLabel(PlaceMemory.SEPARATION_M)
    }

    /** The open sit only. A selected closed sit stays on Reports and does not drive the live map. */
    fun openLivePath(
        alertKeys: Set<String>,
        watchedFleetIds: Set<String>,
        hiddenKeys: Set<String>,
    ): OpenLivePath? = synchronized(lock) {
        val session = open ?: return null
        val since = session.summary.startAt
        OpenLivePath(
            startAt = since,
            samples = session.operatorPath,
            radios = session.alertsSince(since, alertKeys, watchedFleetIds, hiddenKeys),
            cameras = session.camerasAlongPath(),
        )
    }

    /** Open sit, or the selected closed file's size and time. Does not read the file body. */
    fun pictureStamp(): String = synchronized(lock) {
        val session = open
        if (session != null) return "open:" + session.pictureStamp()
        val id = selectedId ?: return "none"
        val file = File(dir, "$id.json")
        if (!file.exists()) return "missing:$id"
        "closed:$id:${file.length()}:${file.lastModified()}"
    }

    fun debriefSource(now: Long = System.currentTimeMillis()): SitDebrief? {
        synchronized(lock) {
            val session = open
            if (session != null) {
                val snap = session.snapshot()
                return SitDebrief(
                    name = snap.summary.name,
                    startAt = snap.summary.startAt,
                    endAt = now,
                    devices = snap.radios.map { it.toSighting() },
                    operatorPath = snap.operatorPath,
                    floods = snap.floods,
                    gnss = snap.gnss,
                    cells = snap.cells,
                    pathCameras = snap.cameraKept?.let { snap.pathCameras },
                    swarms = snap.swarms,
                    battery = snap.battery,
                    droneNear = snap.droneNear,
                    quiet = snap.quiet,
                    collection = snap.collection,
                    addressChanges = snap.addressChanges,
                )
            }
        }
        val id = synchronized(lock) { selectedId } ?: return null
        val file = readFileBlocking(id) ?: return null
        val end = file.summary.endAt ?: now
        return SitDebrief(
            name = file.summary.name,
            startAt = file.summary.startAt,
            endAt = end,
            devices = file.radios.map { it.toSighting() },
            operatorPath = file.operatorPath,
            floods = file.floods,
            gnss = file.gnss,
            cells = file.cells,
            pathCameras = file.cameraKept?.let { file.pathCameras },
            swarms = file.swarms,
            battery = file.battery,
            droneNear = file.droneNear,
            quiet = file.quiet,
            collection = file.collection,
            addressChanges = file.addressChanges,
        )
    }

    private fun catchUpCameras() {
        val lookup = cameraLookup ?: return
        synchronized(lock) { startCatchUpLocked(lookup) }
    }

    private fun startCatchUpLocked(
        lookup: () -> ((Double, Double, Double) -> List<FlockCamera>)?,
    ) {
        if (open == null) return
        if (cameraJob?.isActive == true) {
            cameraPending = true
            return
        }
        cameraPending = false
        cameraJob = scope.launch(Dispatchers.Default) {
            catchUpLoop(lookup)
        }
    }

    private fun catchUpLoop(
        lookup: () -> ((Double, Double, Double) -> List<FlockCamera>)?,
    ) {
        try {
            while (true) {
                val near = lookup()
                if (near == null) {
                    synchronized(lock) { cameraJob = null }
                    return
                }
                val slice = synchronized(lock) { open?.cameraSlice() }
                if (slice == null) {
                    synchronized(lock) { cameraJob = null }
                    return
                }
                val fold = PathCameras.extend(slice.anchor, slice.points, slice.committed, near)
                val again = synchronized(lock) {
                    open?.applyCameraFold(fold)
                    if (cameraPending) {
                        cameraPending = false
                        true
                    } else {
                        cameraJob = null
                        false
                    }
                }
                if (!again) return
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            synchronized(lock) { cameraJob = null }
        }
    }

    suspend fun flushOpen() {
        mutex.withLock {
            val session = synchronized(lock) { open } ?: return
            if (!session.dirty) return
            writeSession(session, emptyList())
        }
    }

    private suspend fun writeSession(session: SitSession, fleets: List<Fleet>) {
        val file = synchronized(lock) { session.snapshot(fleets) }
        writeFile(file)
        synchronized(lock) { session.markClean() }
    }

    private suspend fun writeFile(file: SitFile) = withContext(Dispatchers.IO) {
        val dest = File(dir, "${file.summary.id}.json")
        dest.writeText(json.encodeToString(file))
    }

    private suspend fun readFile(id: String): SitFile? = withContext(Dispatchers.IO) {
        readFileBlocking(id)
    }

    private fun readFileBlocking(id: String): SitFile? {
        val dest = File(dir, "$id.json")
        if (!dest.exists()) return null
        return runCatching { json.decodeFromString<SitFile>(dest.readText()) }.getOrNull()
    }

    private fun sitFiles(): List<File> =
        dir.listFiles()?.filter { it.isFile && it.name.endsWith(".json") }.orEmpty()

    private fun pruneClosedLocked(): String? {
        if (closed.size <= Sit.CLOSED_CAP) return null
        val drop = closed.drop(Sit.CLOSED_CAP)
        closed = closed.take(Sit.CLOSED_CAP)
        val ids = ArrayList<String>(drop.size)
        drop.forEach { row ->
            runCatching { File(dir, "${row.id}.json").delete() }
            if (selectedId == row.id) selectedId = null
            ids += row.id
        }
        if (ids.isNotEmpty()) onSitDeleted(ids)
        return drop.lastOrNull()?.name
    }

    private fun publishLocked(notice: String? = _ui.value.notice) {
        val session = open
        val thisSaved = SitDiff.thisSavedId(session?.summary, selectedId)
        val choices = SitDiff.secondSitChoices(closed, thisSaved)
        if (compareId == null || choices.none { it.id == compareId }) {
            compareId = SitDiff.defaultSecondSitId(closed, thisSaved)
        }
        _ui.value = SitUi(
            open = session?.summary,
            radioCount = session?.radioCount ?: 0,
            heardCount = session?.heardCount ?: 0,
            atCap = session?.atCap ?: false,
            memoryTight = memoryTight,
            closed = closed,
            selectedId = selectedId,
            compareId = compareId,
            notice = notice,
        )
    }

    private fun memoryTight(): Boolean {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return false
        val info = ActivityManager.MemoryInfo()
        return runCatching {
            am.getMemoryInfo(info)
            info.lowMemory || info.availMem < info.threshold
        }.getOrDefault(false)
    }
}
