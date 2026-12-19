package app.fieldwatch.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.fieldwatch.BuildConfig
import app.fieldwatch.FieldwatchApp
import app.fieldwatch.domain.AppUpdate
import app.fieldwatch.domain.AppUpdateDecision
import app.fieldwatch.domain.AppUpdateNote
import app.fieldwatch.domain.AppUpdatePrompt
import app.fieldwatch.domain.AppUpdateSkip
import app.fieldwatch.domain.AircraftTrail
import app.fieldwatch.domain.AlertFeed
import app.fieldwatch.domain.AppSettings
import app.fieldwatch.domain.MapBasemap
import app.fieldwatch.domain.MapOverlay
import app.fieldwatch.domain.MapCameraMarks
import app.fieldwatch.domain.MapFrame
import app.fieldwatch.domain.MapLookAhead
import app.fieldwatch.domain.MapKey
import app.fieldwatch.domain.MapKeyNotice
import app.fieldwatch.domain.MapKeyProblem
import app.fieldwatch.domain.anySensorAlert
import app.fieldwatch.domain.knownCameraAlertsOn
import app.fieldwatch.domain.knownCameraAlertsSet
import app.fieldwatch.domain.attentionNotes
import app.fieldwatch.domain.signatureNotes
import app.fieldwatch.domain.detectionPolicy
import app.fieldwatch.domain.gnssSettings
import app.fieldwatch.data.AppUpdateClient
import app.fieldwatch.data.AppUpdateInstall
import app.fieldwatch.data.CatalogRemote
import app.fieldwatch.data.DebriefPdf
import app.fieldwatch.data.FlockFiles
import app.fieldwatch.data.ImportFileException
import app.fieldwatch.data.ImportFiles
import app.fieldwatch.data.SensorList
import app.fieldwatch.data.OfflineImport
import app.fieldwatch.data.OfflineMapEntry
import app.fieldwatch.data.PathTiles
import app.fieldwatch.data.PlaceLookup
import app.fieldwatch.domain.OfflineMapDraw
import app.fieldwatch.domain.OfflineMapRefusal
import app.fieldwatch.domain.OfflineMapRules
import app.fieldwatch.domain.DeviceDetailPrompt
import app.fieldwatch.domain.DeviceDetailText
import app.fieldwatch.domain.DebriefDoc
import app.fieldwatch.domain.DebriefPlaces
import app.fieldwatch.domain.TrackerWatch
import app.fieldwatch.domain.DebriefPrompt
import app.fieldwatch.domain.CollectionHealth
import app.fieldwatch.domain.CollectionSpan
import app.fieldwatch.domain.DebriefReport
import app.fieldwatch.domain.DefaultCatalog
import app.fieldwatch.domain.DISCLAIMER_REV
import app.fieldwatch.domain.disclaimerOk
import app.fieldwatch.domain.FilterEngine
import app.fieldwatch.domain.FlockCamera
import app.fieldwatch.domain.FlockIndex
import app.fieldwatch.domain.PathCameras
import app.fieldwatch.domain.Geo
import app.fieldwatch.domain.GeoExport
import app.fieldwatch.domain.GpsSample
import app.fieldwatch.domain.livePathOnScreen
import app.fieldwatch.domain.ExportPick
import app.fieldwatch.domain.BlePcap
import app.fieldwatch.domain.BlePcapOutcome
import app.fieldwatch.domain.BlePcapWindow
import app.fieldwatch.domain.LogExportKind
import app.fieldwatch.domain.LogExportRadios
import app.fieldwatch.domain.ScanRadioFacts
import app.fieldwatch.domain.ScanStatus
import app.fieldwatch.domain.GnssMark
import app.fieldwatch.domain.SitExport
import app.fieldwatch.domain.SitTakPackage
import app.fieldwatch.domain.CatalogRequest
import app.fieldwatch.domain.ChannelCompany
import app.fieldwatch.domain.ClassOutline
import app.fieldwatch.domain.CoTravel
import app.fieldwatch.domain.FilterPreset
import app.fieldwatch.domain.FilterState
import app.fieldwatch.domain.Fleet
import app.fieldwatch.domain.Hunt
import app.fieldwatch.domain.HuntCue
import app.fieldwatch.domain.HuntHeat
import app.fieldwatch.domain.HuntPlain
import app.fieldwatch.domain.FamilyVerdict
import app.fieldwatch.domain.LogRadio
import app.fieldwatch.domain.RadioBookmarks
import app.fieldwatch.domain.SpokenNames
import app.fieldwatch.domain.RadioKind
import app.fieldwatch.domain.Rssi
import app.fieldwatch.domain.RssiSample
import app.fieldwatch.domain.Sighting
import app.fieldwatch.domain.Solar
import app.fieldwatch.domain.SignatureCandidate
import app.fieldwatch.domain.SignatureCandidates
import app.fieldwatch.domain.SignatureFamilyHint
import app.fieldwatch.domain.CandidateExport
import app.fieldwatch.domain.CandidateReport

import app.fieldwatch.domain.CatalogNeedsNewerApp
import app.fieldwatch.domain.SignatureClass
import app.fieldwatch.domain.SignatureEngine
import app.fieldwatch.domain.SignatureListSort
import app.fieldwatch.domain.SettingsExchange
import app.fieldwatch.domain.SettingsPack
import app.fieldwatch.domain.CellBook
import app.fieldwatch.domain.TrustedBook
import app.fieldwatch.domain.TrustedNets
import app.fieldwatch.domain.TwinHear
import app.fieldwatch.domain.SignatureExchange
import app.fieldwatch.domain.SignatureFieldDecoder
import app.fieldwatch.domain.TakFeedStatus
import app.fieldwatch.domain.TakInstall
import app.fieldwatch.domain.LanguageExportCopy
import app.fieldwatch.domain.LanguageReportCopy
import app.fieldwatch.domain.LanguagePack
import app.fieldwatch.domain.LanguageParse
import app.fieldwatch.domain.LanguageText
import app.fieldwatch.domain.ListLine
import app.fieldwatch.domain.MacUtil
import app.fieldwatch.domain.PairingFlood
import app.fieldwatch.domain.AircraftHistory
import app.fieldwatch.domain.PlaceMemory
import app.fieldwatch.domain.AddressLink
import app.fieldwatch.domain.PlaceReport
import app.fieldwatch.domain.ListSort
import app.fieldwatch.domain.heardForMs
import app.fieldwatch.domain.StrengthSort
import app.fieldwatch.domain.ViewMode
import app.fieldwatch.domain.WatchTarget
import app.fieldwatch.domain.DebriefWindow
import app.fieldwatch.domain.ShareFailure
import app.fieldwatch.domain.Sit
import app.fieldwatch.domain.SitDebrief
import app.fieldwatch.domain.SitDiff
import app.fieldwatch.domain.SitDiffPrompt
import app.fieldwatch.domain.SitPathPlot
import app.fieldwatch.domain.SitUi
import app.fieldwatch.radio.RadioPermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs
import kotlin.math.roundToInt
import java.io.File
import java.util.LinkedHashMap
import java.util.UUID

data class CandidatesUi(
    val loading: Boolean = false,
    val progress: Float = 0f,
    val message: String = "",
    val report: CandidateReport? = null,
    val error: String? = null,
)

private data class FamilyLogSnap(
    val radios: List<LogRadio> = emptyList(),
    val loaded: Boolean = false,
)

data class PendingSettingsImport(
    val pack: SettingsPack,
    val message: String,
)

data class LanguageUiState(
    val snap: app.fieldwatch.data.LanguageSnapshot = app.fieldwatch.data.LanguageSnapshot(),
    val pending: app.fieldwatch.domain.LanguagePreview? = null,
    val errorKey: String? = null,
)

data class ExportUi(
    val active: Boolean = false,
    val progress: Float = 0f,
    /**
     * True: a moving wait and no percent. Catalog update only.
     * Compare and Debrief keep the percent on screen. A quiet step creeps it.
     */
    val spinner: Boolean = false,
    val message: String = "",
    val share: Intent? = null,
    val shareTitle: String = LanguageText.text("ui.export.fieldwatch.logs"),
    val error: String? = null,
    val errorTitle: String? = null,
    val cleared: Boolean = false,
    val saved: Boolean = false,
    val noticeTitle: String? = null,
    val noticeMessage: String? = null,
    /** Shown after the user dismisses [noticeTitle]. Catalog import skip-decode only. */
    val followUpTitle: String? = null,
    val followUpMessage: String? = null,
    /** This file needs a newer Fieldwatch. The dialog offers the app-update check. */
    val updateApp: Boolean = false,
)

data class AircraftMapTiles(
    val tiles: List<app.fieldwatch.data.PathTiles.Tile> = emptyList(),
    val zoomIn: Boolean = false,
    val uncovered: Boolean = false,
)

data class FlockLayerUi(
    val busy: Boolean = false,
    val percent: Int = 0,
    val processing: Boolean = false,
    val savedAt: Long = 0L,
    val noticeKey: String? = null,
    /** Digits for a server status, when [noticeKey] has {code}. */
    val noticeCode: String = "",
    /** The next line says the saved copy is unchanged. */
    val noticeKeep: Boolean = false,
    val confirm: Boolean = false,
    val confirmUpdate: Boolean = false,
    /** False when the saved file is the older Flock-only list. */
    val fullList: Boolean = true,
    /** False when the saved file has no per-camera edit date. */
    val dated: Boolean = true,
    /** Newest map edit in the saved file, in milliseconds. 0 means the file has none. */
    val newestEditedMs: Long = 0L,
)

data class FieldwatchUi(
    val devices: List<Sighting> = emptyList(),
    val filtered: List<Sighting> = emptyList(),
    val fleets: List<Fleet> = emptyList(),
    val filter: FilterState = FilterState(),
    val presets: List<FilterPreset> = emptyList(),
    val watchlist: List<WatchTarget> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val selected: Sighting? = null,
    val draftFleet: Fleet? = null,
    val permissionsOk: Boolean = false,
    val scanning: Boolean = false,
    val wifiNow: Int = 0,
    val bleNow: Int = 0,
    val namedNow: Int = 0,
    val logLines: Long = 0,
    val throttleHint: String = "",
    val scanRadio: ScanRadioFacts = ScanRadioFacts(),
    val scanBlocked: Boolean = false,
    /** System Location services. Live uses this for the banner, separate from a blocked scan. */
    val locationOn: Boolean = true,
    val hiddenKnown: Int = 0,
    val arrivalsLearning: Boolean = false,
    val displayPaused: Boolean = false,
    val operatorSpanM: Double = 0.0,
    val takStatus: TakFeedStatus = TakFeedStatus(),
    /** This install's TAK tag. Not part of the settings pack. */
    val takInstallTag: String = "",
    val sit: SitUi = SitUi(),
    val catalogVersion: Int = 0,
    /** Phone GPS while Show live path is on this view. Empty when the band is off. Windowed. */
    val operatorPath: List<GpsSample> = emptyList(),
    /** Start of the live-map window. Sit start, or the later of switch-on and 15 minutes ago. */
    val livePathSince: Long = Long.MIN_VALUE,
    /** Watchlist alerts drawn on the live map. Not the filtered list. */
    val livePathRadios: List<Sighting> = emptyList(),
    /** This phone now. Null when the latest fix is older than 30 seconds. */
    val phoneLat: Double? = null,
    val phoneLon: Double? = null,
    /** True from dusk until dawn at the last phone fix good enough for the sun. */
    val darkOut: Boolean = false,
    /** Degrees clockwise from north. NaN until GPS has shown a direction. */
    val travelDeg: Double = Double.NaN,
    /** Earlier address and the other radios linked to this one. Empty while the switch is off. */
    val related: Map<String, List<AddressLink.Note>> = emptyMap(),
)

class FieldwatchViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FieldwatchApp
    val mapKeyRevision: StateFlow<Int> = app.mapKeys.revision
    val flockIndex: FlockIndex get() = app.flockIndex
    val flockRevision: StateFlow<Int> = app.flockRevision
    private val _flockLayer = MutableStateFlow(FlockLayerUi())
    val flockLayerUi: StateFlow<FlockLayerUi> = _flockLayer.asStateFlow()
    private val _sensorLayer = MutableStateFlow(FlockLayerUi())
    val sensorLayerUi: StateFlow<FlockLayerUi> = _sensorLayer.asStateFlow()
    private val _mapNotice = MutableStateFlow<MapKeyNotice?>(null)
    val mapNotice: StateFlow<MapKeyNotice?> = _mapNotice
    private var silencedMapNotice: MapKeyNotice? = null
    private val _offlineNotice = MutableStateFlow<OfflineMapRefusal?>(null)
    val offlineNotice: StateFlow<OfflineMapRefusal?> = _offlineNotice.asStateFlow()
    /** Copy progress. Null is hidden. -1 is unknown length. 0 to 1 is the fraction copied. */
    private val _offlineProgress = MutableStateFlow<Float?>(null)
    val offlineProgress: StateFlow<Float?> = _offlineProgress.asStateFlow()
    private val _offlineMaps = MutableStateFlow<List<OfflineMapEntry>>(emptyList())
    val offlineMaps: StateFlow<List<OfflineMapEntry>> = _offlineMaps.asStateFlow()
    private val _offlineRevision = MutableStateFlow(0)
    val offlineRevision: StateFlow<Int> = _offlineRevision.asStateFlow()
    private var offlineImportJob: Job? = null
    /** One open-failure popup per file, until that file is chosen again. */
    private val offlineTold = HashSet<String>()
    private val filters = FilterEngine()
    private val signatures = SignatureEngine()
    private val selectedKey = MutableStateFlow<String?>(null)
    private val draft = MutableStateFlow<Fleet?>(null)
    private var draftFromCandidates = false
    private val _export = MutableStateFlow(ExportUi())
    /** Latest counted fraction. The pump may show a little ahead while a step is quiet. */
    @Volatile private var exportReal = 0f
    @Volatile private var exportShown = 0f
    @Volatile private var exportNote = ""
    @Volatile private var exportPaintNs = 0L
    private var exportPump: Job? = null
    private val _placeStreets = MutableStateFlow<Map<String, String>>(emptyMap())
    val placeStreetNames: StateFlow<Map<String, String>> = _placeStreets
    private val _aircraftOpen = MutableStateFlow<String?>(null)
    val aircraftOpen: StateFlow<String?> = _aircraftOpen
    private val _aircraftMapTiles = MutableStateFlow<List<AircraftMapTiles>>(emptyList())
    val aircraftMapTiles: StateFlow<List<AircraftMapTiles>> = _aircraftMapTiles.asStateFlow()
    @Volatile private var aircraftPathGen = 0
    val export: StateFlow<ExportUi> = _export
    private val _pendingSettingsImport = MutableStateFlow<PendingSettingsImport?>(null)
    val pendingSettingsImport: StateFlow<PendingSettingsImport?> = _pendingSettingsImport
    private val _language = MutableStateFlow(LanguageUiState())
    val language: StateFlow<LanguageUiState> = _language.asStateFlow()
    private val _candidates = MutableStateFlow(CandidatesUi())
    val candidates: StateFlow<CandidatesUi> = _candidates
    private val _logExportKind = MutableStateFlow(
        LogExportKind.fromSaved(app.config.config.value.logExportKind, allowSitOnly = false),
    )
    val logExportKind: StateFlow<LogExportKind> = _logExportKind
    private val _logExportRadios = MutableStateFlow(LogExportRadios.BOTH)
    val logExportRadios: StateFlow<LogExportRadios> = _logExportRadios
    private val _blePcapWindow = MutableStateFlow(BlePcapWindow.LAST_15)
    val blePcapWindow: StateFlow<BlePcapWindow> = _blePcapWindow
    private var pcapNotice: String? = null
    private val _sitExportKind = MutableStateFlow(
        LogExportKind.fromSaved(app.config.config.value.sitExportKind, allowSitOnly = true),
    )
    val sitExportKind: StateFlow<LogExportKind> = _sitExportKind
    private val _sitExportRadios = MutableStateFlow(LogExportRadios.BOTH)
    val sitExportRadios: StateFlow<LogExportRadios> = _sitExportRadios
    private val _logExportPick = MutableStateFlow(
        ExportPick.fromSaved(
            app.config.config.value.logExportClass,
            app.config.config.value.logExportFleet,
        ),
    )
    val logExportPick: StateFlow<ExportPick> = _logExportPick
    private val _sitExportPick = MutableStateFlow(
        ExportPick.fromSaved(
            app.config.config.value.sitExportClass,
            app.config.config.value.sitExportFleet,
        ),
    )
    val sitExportPick: StateFlow<ExportPick> = _sitExportPick
    private val _exportOmitMine = MutableStateFlow(app.config.config.value.exportOmitMine)
    val exportOmitMine: StateFlow<Boolean> = _exportOmitMine
    private val _sitPath = MutableStateFlow<SitPathPlot.Model?>(null)
    val sitPath: StateFlow<SitPathPlot.Model?> = _sitPath
    private val _pathTiles = MutableStateFlow<List<PathTiles.Tile>>(emptyList())
    val pathTiles: StateFlow<List<PathTiles.Tile>> = _pathTiles
    private val _pathZoomIn = MutableStateFlow(false)
    val pathZoomIn: StateFlow<Boolean> = _pathZoomIn
    private val _pathUncovered = MutableStateFlow(false)
    val pathUncovered: StateFlow<Boolean> = _pathUncovered
    private val _livePathTiles = MutableStateFlow<List<PathTiles.Tile>>(emptyList())
    val livePathTiles: StateFlow<List<PathTiles.Tile>> = _livePathTiles
    /** Zoom or compass tap. Shown at once. The settings file catches up after. */
    private val _shownMapFrame = MutableStateFlow<Int?>(null)
    val shownMapFrame: StateFlow<Int?> = _shownMapFrame.asStateFlow()
    /** Last zoomed view this session. The whole path is not stored. */
    private var lastMapZoom: Int? = null
    private val _shownMapCameras = MutableStateFlow<MapCameraMarks?>(null)
    val shownMapCameras: StateFlow<MapCameraMarks?> = _shownMapCameras.asStateFlow()
    private val _shownCameraAlerts = MutableStateFlow<Boolean?>(null)
    val shownCameraAlerts: StateFlow<Boolean?> = _shownCameraAlerts.asStateFlow()
    private val _shownAlertSoundMuted = MutableStateFlow<Boolean?>(null)
    val shownAlertSoundMuted: StateFlow<Boolean?> = _shownAlertSoundMuted.asStateFlow()
    private val _livePathZoomIn = MutableStateFlow(false)
    val livePathZoomIn: StateFlow<Boolean> = _livePathZoomIn
    private val _livePathUncovered = MutableStateFlow(false)
    val livePathUncovered: StateFlow<Boolean> = _livePathUncovered
    private val liveFlight = MapFlight()
    private val _huntTiles = MutableStateFlow<List<PathTiles.Tile>>(emptyList())
    val huntTiles: StateFlow<List<PathTiles.Tile>> = _huntTiles
    private val _huntZoomIn = MutableStateFlow(false)
    val huntZoomIn: StateFlow<Boolean> = _huntZoomIn
    private val _huntUncovered = MutableStateFlow(false)
    val huntUncovered: StateFlow<Boolean> = _huntUncovered
    private val huntFlight = MapFlight()
    private val pathFlight = MapFlight()
    /** A finger is holding Reports → Path. The fitted tile load must not replace that picture. */
    @Volatile private var sitPathHeld = false
    /** Finger is down on Reports → Path. The fitted tile load waits until it lifts. */
    @Volatile private var sitPathDragging = false
    @Volatile private var sitPathTicket = 0
    @Volatile private var sitGeometryStamp = ""
    @Volatile private var sitMapStamp = ""
    private var livePrefetchJob: Job? = null
    private var livePrefetchKey: String? = null
    private var livePrefetchCourse = Double.NaN
    private var huntPrefetchJob: Job? = null
    private var huntPrefetchKey: String? = null
    private var huntPrefetchCourse = Double.NaN
    private var pathPrefetchJob: Job? = null
    private var pathPrefetchKey: String? = null
    /** Next course save. It waits until the one already running finishes. */
    private var liveAhead: AheadSave? = null
    private var huntAhead: AheadSave? = null
    @Volatile private var livePrefetchGen = 0
    @Volatile private var huntPrefetchGen = 0
    /** Neighbors of the fitted Reports path. A finger drag cancels this. */
    private var pathFitMargin: Job? = null
    private val _pathAircraftTiles = MutableStateFlow<List<List<PathTiles.Tile>>>(emptyList())
    val pathAircraftTiles: StateFlow<List<List<PathTiles.Tile>>> = _pathAircraftTiles
    @Volatile private var pathRadios: List<Sighting> = emptyList()
    private val _liveFocus = MutableStateFlow(0)
    val liveFocus: StateFlow<Int> = _liveFocus
    private val flashUntil = HashMap<String, Long>()
    private val _flashKeys = MutableStateFlow<Set<String>>(emptySet())
    val flashKeys: StateFlow<Set<String>> = _flashKeys
    private val _beepSnap = MutableStateFlow(BeepSnap())
    val beepSnap: StateFlow<BeepSnap> = _beepSnap
    private val lastAlertAt = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val _alertedKeys = MutableStateFlow<Set<String>>(emptySet())
    val alertedKeys: StateFlow<Set<String>> = _alertedKeys
    private val clock = MutableStateFlow(System.currentTimeMillis())

    /** When Show live path last turned on, or when the last sit ended while the switch stayed on. */
    @Volatile
    private var livePathArmedAt: Long = System.currentTimeMillis()

    /**
     * Where the blue dot was at [livePathArmedAt]. The stored line only moves its
     * tip until the next bend, so the window needs this point to draw a stroke.
     */
    @Volatile
    private var livePathMark: GpsSample? = null
    private var openSitId: String? = null
    private var sawSitUi = false
    private val locationEpoch = MutableStateFlow(0)
    private val locationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            locationEpoch.value = locationEpoch.value + 1
        }
    }
    private val displayPaused = MutableStateFlow(false)
    private val heldSelected = MutableStateFlow<Sighting?>(null)
    private val familyLog = MutableStateFlow(FamilyLogSnap())
    val familyHint: StateFlow<SignatureFamilyHint?> = combine(
        selectedKey,
        heldSelected,
        app.devices.devices,
        familyLog,
        app.config.config,
    ) { key, held, live, log, config ->
        if (key == null) return@combine null
        val device = live.firstOrNull { it.key == key } ?: held?.takeIf { it.key == key }
            ?: return@combine null
        val hint = SignatureCandidates.assessFamily(device, live, log.radios, config.fleets)
        if (!log.loaded && hint.verdict == FamilyVerdict.SINGLE) return@combine null
        hint
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val huntKey = MutableStateFlow<String?>(null)
    private val huntStartedAt = MutableStateFlow(0L)
    private val huntPeakRssi = MutableStateFlow(-127)
    private val huntSamples = MutableStateFlow<List<RssiSample>>(emptyList())
    private val huntTrail = MutableStateFlow<List<GpsSample>>(emptyList())
    /** Radio for the hunt that is open. Cleared on leave, so the next Hunt click starts over. */
    private var carriedHuntKey: String? = null
    /** Cloud already on the map when this session opened. New hears append after it. */
    private var huntBase = emptyList<GpsSample>()
    /** Kept only while a hunt is open. Leave clears it. */
    private var huntPlain: HuntPlain? = null
    private val _outlineOpenClasses = MutableStateFlow<Set<String>>(emptySet())
    val outlineOpenClasses: StateFlow<Set<String>> = _outlineOpenClasses
    private val _outlineOpenSigs = MutableStateFlow<Set<String>>(emptySet())
    val outlineOpenSigs: StateFlow<Set<String>> = _outlineOpenSigs
    private val _catalogOpenClasses = MutableStateFlow<Set<String>>(emptySet())
    val catalogOpenClasses: StateFlow<Set<String>> = _catalogOpenClasses
    @Volatile private var frozenUi: FieldwatchUi? = null

    val gnssNotice: StateFlow<app.fieldwatch.domain.GnssNotice?> = app.gnss.reading
        .map { it.notice }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val gnssStatus: StateFlow<String> = app.gnss.reading
        .map { it.statusLine }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    fun dismissGnss() {
        app.gnss.dismiss()
        app.announceCell()
    }

    /** Send this cell warning to TAK. The popup stays up. */
    fun sendCellToTak(episodeId: Long) {
        val settings = app.config.settings
        val book = app.cells.bookFlow.value
        val episode = book.episodes.find { it.id == episodeId } ?: return
        val place = book.places.find { it.id == episode.placeId } ?: return
        val tag = app.config.config.value.takInstallTag
        viewModelScope.launch(Dispatchers.IO) {
            app.tak.sendCellNow(settings, episode, place.lat, place.lon, tag)
        }
    }

    val trustedNotice = app.trusted.notice
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val trustedBook = app.trusted.bookFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, TrustedBook())
    val trustedImportProblem = app.trusted.importProblem
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun dismissTrusted(ssid: String, bssid: String) {
        app.trusted.dismiss(ssid, bssid, System.currentTimeMillis())
        app.alerter.clearTrustedNote()
        app.announceCell()
    }

    fun learnTrusted(ssid: String, bssid: String) {
        app.trusted.learnAp(ssid, bssid, System.currentTimeMillis())
        app.alerter.clearTrustedNote()
        app.announceCell()
    }

    fun ignoreTrusted(ssid: String, bssid: String) {
        app.trusted.ignore(ssid, bssid)
        app.alerter.clearTrustedNote()
        app.announceCell()
    }

    fun rememberTrusted(ssid: String, bssid: String) {
        app.trusted.remember(ssid, bssid, System.currentTimeMillis())
        app.alerter.clearTrustedNote()
        app.announceCell()
    }

    val cellBook = app.cells.bookFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CellBook())

    fun learnCell(episodeId: Long) {
        app.cells.learn(episodeId, System.currentTimeMillis())
        app.announceCell()
    }

    fun dismissCell(episodeId: Long) {
        app.cells.dismiss(episodeId, System.currentTimeMillis())
        app.announceCell()
    }

    val trackerNotice = app.tracker.notice
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Set when Open radio or that warning's shade tap should show the radio page. */
    private val _radioPage = MutableStateFlow<String?>(null)
    val radioPage: StateFlow<String?> = _radioPage.asStateFlow()

    fun consumeRadioPage() {
        _radioPage.value = null
    }

    fun dismissTracker() {
        app.syncTrackerShade(app.tracker.dismissCurrent())
    }

    /**
     * Opens that radio and keeps this warning down while the same condition continues.
     * The shell reads [radioPage] and shows the radio page.
     */
    fun openTracker(notice: TrackerWatch.Notice) {
        showRadio(notice.deviceKey)
        app.syncTrackerShade(app.tracker.seenDevice(notice.deviceKey))
    }

    /**
     * A tracker notification tap. A different radio, including a watchlist tap on
     * the same extra, leaves the warning up and stays on the current page.
     */
    fun seenTracker(deviceKey: String) {
        val before = app.tracker.notice.value
        val next = app.tracker.seenDevice(deviceKey)
        if (before?.deviceKey != deviceKey) return
        app.syncTrackerShade(next)
        showRadio(deviceKey)
    }

    /** Selects the live radio, or the sit copy if it has already left the list. */
    private fun showRadio(deviceKey: String) {
        val live = app.devices.devices.value.firstOrNull { it.key == deviceKey }
        when {
            live != null -> select(live)
            else -> {
                val held = app.sits.sighting(deviceKey)
                if (held != null) select(if (held.gone) held else held.copy(gone = true))
                else select(deviceKey)
            }
        }
        _radioPage.value = deviceKey
    }

    fun removeCell(placeId: String, key: String) = app.cells.removeCell(placeId, key)

    fun forgetCellPlace(placeId: String) {
        app.cells.forget(placeId, System.currentTimeMillis())
        app.announceCell()
    }

    private var cellNamesJob: Job? = null

    /** Street names for cell places. One pass while the list is open. A saved name is kept. */
    fun refreshCellPlaceNames() {
        if (cellNamesJob?.isActive == true) return
        cellNamesJob = viewModelScope.launch {
            val tried = HashSet<String>()
            while (isActive) {
                val settings = app.config.settings
                if (!settings.onlineLookup || settings.demoMode) return@launch
                if (!PlaceLookup.online(app)) return@launch
                val missing = app.cells.bookFlow.value.places
                    .filter { it.name.isBlank() && Geo.cellKey(it.lat, it.lon) !in tried }
                    .distinctBy { Geo.cellKey(it.lat, it.lon) }
                    .take(8)
                if (missing.isEmpty()) return@launch
                val found = PlaceLookup.namesAt(app, missing.map { it.lat to it.lon })
                missing.forEach { tried += Geo.cellKey(it.lat, it.lon) }
                if (found.isNotEmpty()) app.cells.applyNames(found)
            }
        }
    }

    fun trustNetwork(ssid: String, picks: List<TwinHear>) {
        if (!TrustedNets.canTrust(ssid, false) || picks.isEmpty()) return
        app.trusted.trust(ssid, picks, System.currentTimeMillis())
    }

    fun forgetTrusted(ssid: String) {
        app.trusted.forget(ssid)
        app.alerter.clearTrustedNote()
        app.announceCell()
    }

    fun renameTrusted(ssid: String, label: String) = app.trusted.rename(ssid, label)

    fun setTrustedPaused(ssid: String, paused: Boolean) = app.trusted.setPaused(ssid, paused)

    fun setTrustedTravels(ssid: String, travels: Boolean) = app.trusted.setTravels(ssid, travels)

    fun removeTrustedAp(ssid: String, bssid: String) = app.trusted.removeAp(ssid, bssid)

    fun removeTrustedPlace(ssid: String, index: Int) = app.trusted.removePlace(ssid, index)

    fun stopTrustedIgnore(ssid: String, bssid: String) = app.trusted.stopIgnore(ssid, bssid)

    fun clearTrustedImportFailed() = app.trusted.clearImportFailed()

    fun exportTrustedToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = app.trusted.exportText()
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error(LanguageText.text("ui.could.not.write.location"))
                }
            }.onSuccess {
                _export.value = ExportUi(
                    noticeTitle = LanguageText.text("trusted.export"),
                    noticeMessage = LanguageText.text("trusted.export.places"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.write.location"),
                    errorTitle = LanguageText.text("trusted.export"),
                )
            }
        }
    }

    fun importTrustedFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) { readImportText(uri, ImportFiles.TRUSTED_MAX) }
                app.trusted.importText(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportFileException) {
                app.trusted.noteImportProblem(e.key)
            } catch (_: Exception) {
                app.trusted.noteImportProblem("ui.could.not.read.file")
            }
        }
    }

    val gnssProfile = app.gnssProfile.profile
    val gnssCalibration = app.gnss.calibration

    fun startGnssCalibration() = app.gnss.startCalibration()

    fun stopGnssCalibration() = app.gnss.stopCalibration()

    val gnssRecordings = app.gnssRaw.recordings

    val trackerPassBytes = app.trackerPass.bytes

    fun shareTrackerPass() {
        val file = app.trackerPass.shareFile() ?: return
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            clipData = ClipData.newRawUri("separated", uri)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, LanguageText.text("tracker.trace"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        _export.value = ExportUi(share = intent, shareTitle = LanguageText.text("tracker.trace"))
    }

    fun shareGnssRecording(name: String) {
        val file = app.gnssRaw.file(name) ?: return
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            clipData = ClipData.newRawUri("gnss", uri)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, LanguageText.text("ui.fieldwatch.gnss.recording"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        _export.value = ExportUi(share = intent, shareTitle = LanguageText.text("ui.gnss.recording"))
    }

    val swarmNotice = app.remoteIdSwarm.notice
    val emergencyNotice = app.remoteIdEmergency.notice
    val droneNearChips = app.droneNear.chips

    fun dismissSwarm() {
        app.remoteIdSwarm.dismiss()
    }

    fun dismissEmergency() {
        app.remoteIdEmergency.dismiss()
    }

    fun swarmMemberLine(uasId: String?): String? = app.remoteIdSwarm.memberLine(uasId)

    /** The switch stops the warning on this pass. The three trigger values wait for the next one. */
    fun setRemoteIdSwarm(on: Boolean) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(settings = cfg.settings.copy(remoteIdSwarm = on))
            }
            app.announceSwarm(app.passRemoteIdSwarm(System.currentTimeMillis()))
        }
    }

    /** Off closes the dialog. On does not speak for a declaration already open. */
    fun setRemoteIdEmergency(on: Boolean) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(settings = cfg.settings.copy(remoteIdEmergency = on))
            }
            app.announceEmergency(app.passRemoteIdEmergency())
        }
    }

    val floodNotice: StateFlow<PairingFlood.Notice?> = combine(
        app.pairingFlood.notice,
        app.wifiFlood.notice,
    ) { ble, wifi -> ble ?: wifi }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val floodHide: StateFlow<PairingFlood.FloodHide> = combine(
        app.pairingFlood.hide,
        app.wifiFlood.hide,
    ) { ble, wifi ->
        PairingFlood.FloodHide(
            episodeOn = ble.episodeOn || wifi.episodeOn,
            keys = if (wifi.keys.isEmpty()) ble.keys else if (ble.keys.isEmpty()) wifi.keys else ble.keys + wifi.keys,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PairingFlood.FloodHide())

    private val liveUi: StateFlow<FieldwatchUi> = combine(
        combine(app.devices.devices, app.devices.stats, app.config.config) { devices, stats, config ->
            Triple(devices, stats, config)
        },
        combine(selectedKey, draft, app.arrivals, clock, locationEpoch) { sel, fleetDraft, arr, now, _ ->
            arrayOf(sel, fleetDraft, arr, now)
        },
        lastAlertAt,
        app.tak.status,
        floodHide,
    ) { tripleA, quad, alerts, takStatus, hide ->
        val (devices, stats, config) = tripleA
        val sel = quad[0] as String?
        val fleetDraft = quad[1] as Fleet?
        val arr = quad[2] as app.fieldwatch.ArrivalsState
        val now = quad[3] as Long
        val labeled = devices
        val fleetNames = config.fleets.associate { it.id to it.name }
        val watchNames = config.watchlist.mapNotNull { row ->
            val key = row.deviceKey ?: return@mapNotNull null
            val label = row.label.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            key to label
        }.toMap()
        val windowMs = config.settings.averageWindowSec.coerceIn(10, 180) * 1000L
        val persistMs = maxOf(
            config.settings.staleSec.coerceAtLeast(15) * 1000L,
            config.settings.decaySec.coerceAtLeast(0) * 1000L,
        )
        val arrivalsOn = config.filter.arrivalsOnly && arr.active
        val learning = arrivalsOn && now <= arr.learningUntil
        var hiddenKnown = 0
        val moveCtx = if (config.filter.movingWithYou) {
            CoTravel.Ctx.of(app.operatorPathCopy())
        } else {
            CoTravel.Ctx.None
        }
        val classById = config.fleets.associate { it.id to it.kind }
        val hiddenFlood = hide.keys
        val mineKeys = RadioBookmarks.mineKeys(config.watchlist)
        val placeKeys = if (config.filter.seenAtPlaces && config.settings.placeWatch) {
            app.places.multiPlaceKeys(now, mineKeys)
        } else {
            emptySet()
        }
        val filtered = labeled.filter { device ->
            if (hiddenFlood.isNotEmpty() && device.key in hiddenFlood) return@filter false
            if (!filters.pass(
                    device,
                    config.filter,
                    moveCtx,
                    now,
                    classById,
                    watchNames.keys,
                    RadioBookmarks.watchedFleetIds(config.watchlist),
                    RadioBookmarks.alertDeviceKeys(config.watchlist),
                    mineKeys,
                    placeKeys,
                )
            ) {
                return@filter false
            }
            val heardAgo = now - device.lastSeen
            val inWindow = when (config.settings.viewMode) {
                ViewMode.TIMELINE -> heardAgo <= 15 * 60_000L
                else -> heardAgo <= persistMs || !device.gone
            }
            if (!inWindow) return@filter false
            if (!arrivalsOn) return@filter true
            val absorbed = device.key in arr.knownKeys ||
                (learning && device.kind == RadioKind.WIFI)
            if (absorbed) {
                hiddenKnown++
                return@filter false
            }
            heardAgo <= persistMs || !device.gone
        }.sortedWith(
            when (config.settings.listSort) {
                ListSort.STRENGTH ->
                    compareByDescending { it.sortRssi(config.settings.strengthSort, windowMs, now) }
                ListSort.NEWEST ->
                    compareByDescending<Sighting> { it.lastSeen }
                        .thenByDescending { it.sortRssi(config.settings.strengthSort, windowMs, now) }
                ListSort.LONGEST ->
                    compareByDescending<Sighting> { it.heardForMs() }
                        .thenByDescending { it.lastSeen }
                ListSort.NEWEST_ALERT ->
                    compareByDescending<Sighting> { alerts[it.key] ?: 0L }
                        .thenByDescending { it.lastSeen }
                ListSort.FIRST_SEEN ->
                    compareByDescending<Sighting> { it.firstSeen }
                        .thenByDescending { it.lastSeen }
                ListSort.ARRIVAL ->
                    compareBy<Sighting> { it.firstSeen }.thenBy { it.mac }
                ListSort.NAME ->
                    compareBy<Sighting> { d ->
                        val names = d.fleetIds.map { fleetNames[it] ?: it }
                        d.listLineText(config.settings.listTitleLine, names, watchNames[d.key]).lowercase()
                    }.thenBy { it.mac }
                ListSort.SIGNATURES ->
                    compareByDescending<Sighting> { it.fleetIds.isNotEmpty() }
                        .thenByDescending { it.sortRssi(config.settings.strengthSort, windowMs, now) }
            },
        )
        val scanRadio = ScanRadioFacts(
            scanning = stats.scanning,
            wifiOn = stats.wifiRadioOn,
            wifiWaitingOnOs = stats.wifiWaitingOnOs,
            lastWifiScanAt = stats.lastWifiScanAt,
            bleOn = stats.bleRadioOn,
            bleRunning = stats.bleRunning,
            bleParked = stats.bleParked,
            bleRetrying = stats.bleRetrying,
            bleStarting = stats.bleStarting,
            bleHitsLastMin = stats.bleHitsLastMin,
            hearing = stats.hearing,
        )
        val pathOn = config.settings.livePathOnScreen()
        val alertKeys = if (pathOn) RadioBookmarks.alertDeviceKeys(config.watchlist) else emptySet()
        val watchedFleets = if (pathOn) RadioBookmarks.watchedFleetIds(config.watchlist) else emptySet()
        val openPath = if (pathOn) {
            app.sits.openLivePath(alertKeys, watchedFleets, hiddenFlood)
        } else {
            null
        }
        val pathSince = if (pathOn) {
            SitPathPlot.livePathSince(now, livePathArmedAt, openPath?.startAt)
        } else {
            Long.MIN_VALUE
        }
        val pathSamples = when {
            !pathOn -> emptyList()
            openPath != null -> openPath.samples
            else -> SitPathPlot.livePathSamples(app.operatorPathCopy(), pathSince, livePathMark)
        }
        val pathRadios = when {
            !pathOn -> emptyList()
            openPath != null -> openPath.radios
            else -> SitPathPlot.livePathRadios(labeled, pathSince, alertKeys, watchedFleets, hiddenFlood)
        }
        val phone = app.currentFix()
        val related = if (config.settings.linkEarlierAddress) {
            app.addressLink.settle(now)
            app.addressLink.snapshot()
        } else {
            if (app.addressLink.hasState()) app.addressLink.clear()
            emptyMap()
        }
        FieldwatchUi(
            devices = labeled,
            filtered = filtered,
            fleets = config.fleets,
            filter = config.filter,
            presets = config.presets,
            watchlist = config.watchlist,
            settings = config.settings,
            selected = labeled.firstOrNull { it.key == sel },
            draftFleet = fleetDraft,
            permissionsOk = RadioPermissions.granted(app),
            scanning = stats.scanning,
            wifiNow = stats.wifiNow,
            bleNow = stats.bleNow,
            namedNow = stats.namedNow,
            logLines = stats.logLines,
            throttleHint = stats.throttleHint,
            scanRadio = scanRadio,
            scanBlocked = ScanStatus.isBlocked(scanRadio, app.systemLocationOn(), app.hasFineLocation()),
            locationOn = app.systemLocationOn(),
            hiddenKnown = hiddenKnown,
            arrivalsLearning = learning,
            operatorSpanM = if (moveCtx.ready || config.filter.movingWithYou) {
                moveCtx.pathLengthM
            } else {
                app.operatorPathLengthM()
            },
            takStatus = takStatus,
            takInstallTag = config.takInstallTag,
            catalogVersion = config.version,
            operatorPath = pathSamples,
            livePathSince = pathSince,
            livePathRadios = pathRadios,
            phoneLat = phone?.first,
            phoneLon = phone?.second,
            darkOut = Solar.isDark(app.nightLat, app.nightLon, now),
            travelDeg = app.travelDeg,
            related = related,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            FieldwatchUi(
                settings = app.config.settings,
                takInstallTag = app.config.takInstallTag,
                catalogVersion = app.config.config.value.version,
            ),
        )

    val ui: StateFlow<FieldwatchUi> = combine(liveUi, displayPaused, selectedKey, heldSelected, app.sits.ui) { live, paused, selKey, held, sit ->
        if (!paused) {
            frozenUi = null
            val selected = live.selected ?: held?.takeIf { selKey != null && it.key == selKey }?.let { snap ->
                if (snap.gone) snap else snap.copy(gone = true)
            }
            live.copy(displayPaused = false, selected = selected, sit = sit)
        } else {
            val hold = frozenUi ?: live
            frozenUi = hold
            val selected = held?.takeIf { selKey == null || it.key == selKey }
                ?: selKey?.let { key ->
                    hold.filtered.firstOrNull { it.key == key }
                        ?: hold.devices.firstOrNull { it.key == key }
                }
            live.copy(
                displayPaused = true,
                devices = hold.devices,
                filtered = hold.filtered,
                related = hold.related,
                selected = selected,
                sit = sit,
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        FieldwatchUi(settings = app.config.settings, takInstallTag = app.config.takInstallTag),
    )

    val hunt: StateFlow<HuntUi> = combine(
        combine(huntKey, huntStartedAt, huntPeakRssi, huntSamples, app.huntCloud) { key, started, peak, samples, cloud ->
            arrayOf(key, started, peak, samples, cloud)
        },
        app.devices.devices,
        clock,
        app.huntPose,
    ) { bits, devices, now, pose ->
        val key = bits[0] as String?
        val started = bits[1] as Long
        val peak = bits[2] as Int
        @Suppress("UNCHECKED_CAST")
        val samples = bits[3] as List<RssiSample>
        @Suppress("UNCHECKED_CAST")
        val cloud = bits[4] as List<GpsSample>
        if (key == null) return@combine HuntUi()
        val device = devices.firstOrNull { it.key == key }
        val fix = pose?.let { it.lat to it.lon } ?: app.huntFix(now)
        val shown = HuntHeat.shown(huntBase, cloud)
        HuntUi(
            active = true,
            device = device,
            title = device?.listTitle() ?: "Hunt",
            cue = Hunt.cue(samples, now, device?.lastSeen, device == null && started > 0L),
            peakRssi = peak,
            samples = samples,
            lastSeen = device?.lastSeen ?: 0L,
            trail = shown,
            hereLat = fix?.first,
            hereLon = fix?.second,
            onGlobe = pose?.onGlobe == true,
            uncertaintyM = pose?.uncertaintyM ?: 0.0,
            holdFlat = pose?.holdFlat == true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HuntUi())

    private val _appUpdate = MutableStateFlow<AppUpdatePrompt?>(null)
    val appUpdate: StateFlow<AppUpdatePrompt?> = _appUpdate.asStateFlow()
    private val _appUpdateIntent = MutableStateFlow<Intent?>(null)
    val appUpdateIntent: StateFlow<Intent?> = _appUpdateIntent.asStateFlow()
    private val appUpdateLock = Mutex()
    private var offeredUpdate: AppUpdateNote? = null
    private var downloadedApk: File? = null
    private var appUpdateJob: Job? = null
    private var appUpdateToken = 0

    /** Re-read system Location. Live calls this when the screen resumes. */
    fun refreshLocation() {
        locationEpoch.value = locationEpoch.value + 1
    }

    override fun onCleared() {
        runCatching { app.unregisterReceiver(locationReceiver) }
        super.onCleared()
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val prompt = lookForAppUpdate(fromSettings = false)
                if (prompt is AppUpdatePrompt.Offer && _appUpdate.value == null) {
                    offeredUpdate = prompt.note
                    _appUpdate.value = prompt
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // No answer from GitHub. The app still opens.
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val header = FlockFiles.peek(app.filesDir, SensorList.PLATES)
                if (header != null) {
                    _flockLayer.update {
                        it.copy(
                            savedAt = header.savedAt,
                            fullList = header.version >= FlockFiles.ALL_PLATES,
                            dated = header.version >= FlockFiles.FORMAT,
                            newestEditedMs = header.newestEditedSec * 1000L,
                        )
                    }
                }
                val other = FlockFiles.peek(app.filesDir, SensorList.OTHER)
                if (other != null) {
                    _sensorLayer.update {
                        it.copy(
                            savedAt = other.savedAt,
                            fullList = true,
                            dated = other.version >= FlockFiles.FORMAT,
                            newestEditedMs = other.newestEditedSec * 1000L,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The saved date can wait. Startup still opens.
            }
        }
        armLivePath()
        viewModelScope.launch(Dispatchers.IO) {
            publishOfflineMaps()
            noteMissingMapFile()
        }
        app.loadedLanguage()?.let { store ->
            _language.value = LanguageUiState(store.current())
        }
        ContextCompat.registerReceiver(
            app,
            locationReceiver,
            IntentFilter(LocationManager.MODE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        viewModelScope.launch {
            while (true) {
                delay(1_000)
                val now = System.currentTimeMillis()
                clock.value = now
                val liveKeys = app.devices.devices.value.mapTo(HashSet()) { it.key }
                app.pairingFlood.tick(now, app.floodSpeed(now))
                app.pairingFlood.prune(liveKeys)
                app.wifiFlood.prune(liveKeys)
                app.sits.noteFloods(app.pairingFlood.bursts())
                app.sits.noteFloods(app.wifiFlood.bursts())
                app.announceSwarm(app.passRemoteIdSwarm(now))
                app.sits.noteGnss(app.gnss.marks())
            }
        }
        viewModelScope.launch {
            combine(selectedKey, app.devices.devices) { key, devices ->
                key to key?.let { k -> devices.firstOrNull { it.key == k } }
            }.collect { (key, device) ->
                when {
                    key == null -> heldSelected.value = null
                    device != null -> heldSelected.value = device
                }
            }
        }
        viewModelScope.launch {
            app.sits.ui.collect { sit ->
                val id = sit.open?.id
                if (sawSitUi && openSitId != null && id == null) {
                    armLivePath()
                }
                sawSitUi = true
                openSitId = id
                val open = id != null
                app.pairingFlood.setSitOpen(open)
                app.wifiFlood.setSitOpen(open)
                refreshSitPath()
            }
        }
        viewModelScope.launch {
            selectedKey.collect { key ->
                if (key == null) return@collect
                runCatching { app.logs.readRadios() }
                    .onSuccess { radios -> familyLog.value = FamilyLogSnap(radios, loaded = true) }
                    .onFailure { familyLog.value = familyLog.value.copy(loaded = true) }
            }
        }
        viewModelScope.launch {
            combine(app.devices.devices, huntKey) { devices, key ->
                key to devices.firstOrNull { it.key == key }
            }.collect { (key, device) ->
                if (key == null || device == null) return@collect
                val rssi = Rssi.lastMeasured(device.rssi, device.rssiHistory) ?: return@collect
                val now = System.currentTimeMillis()
                // Remember the strength for the next place. Do not repaint a spot already saved.
                if (now - device.lastSeen <= Hunt.QUIET_MS) app.armHuntRssi(rssi, now)
                val last = huntSamples.value.lastOrNull()
                if (last != null && device.lastSeen <= last.at) return@collect
                val sample = RssiSample(device.lastSeen, rssi)
                huntSamples.update { (it + sample).takeLast(120) }
                if (rssi > huntPeakRssi.value) huntPeakRssi.value = rssi
            }
        }
        viewModelScope.launch {
            app.alerter.flashes.collect { key ->
                revealOutlineFor(key)
                lastAlertAt.update { it + (key to System.currentTimeMillis()) }
                _alertedKeys.update { it + key }
                val end = System.currentTimeMillis() + FLASH_MS
                flashUntil[key] = end
                _flashKeys.value = flashUntil.keys.toSet()
                if (app.config.settings.snapToBeep) {
                    _beepSnap.update { it.copy(seq = it.seq + 1, key = key) }
                }
                launch {
                    delay(FLASH_MS)
                    if (flashUntil[key] == end) {
                        flashUntil.remove(key)
                        _flashKeys.value = flashUntil.keys.toSet()
                    }
                }
            }
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch { app.config.update { it } }
    }

    fun startScan() {
        if (!app.config.settings.disclaimerOk()) return
        if (RadioPermissions.granted(app)) app.startScanning()
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            app.config.update {
                it.copy(
                    settings = it.settings.copy(
                        disclaimerAccepted = true,
                        disclaimerRev = DISCLAIMER_REV,
                    ),
                )
            }
            startScan()
        }
    }

    fun dismissPairingFlood() {
        if (app.pairingFlood.notice.value != null) app.pairingFlood.dismiss()
        else app.wifiFlood.dismiss()
    }

    fun setHideBurst(on: Boolean) {
        if (app.pairingFlood.notice.value != null) app.pairingFlood.setHideBurst(on)
        else app.wifiFlood.setHideBurst(on)
    }

    fun hidePairingFlood() {
        if (app.pairingFlood.notice.value != null) {
            app.pairingFlood.setHideBurst(true)
            app.pairingFlood.dismiss()
        } else {
            app.wifiFlood.setHideBurst(true)
            app.wifiFlood.dismiss()
        }
    }

    fun clearHiddenFlood() {
        app.pairingFlood.clearHidden()
        app.wifiFlood.clearHidden()
    }

    fun dismissLiveTour() {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(liveTourDone = true))
            }
        }
    }

    /** Ends the tour and opens the Live display panel in one save. */
    fun openTuneFromTour() {
        viewModelScope.launch {
            app.config.update {
                it.copy(
                    settings = it.settings.copy(
                        liveTourDone = true,
                        scanControlsExpanded = true,
                    ),
                )
            }
        }
    }

    fun showLiveTour(then: () -> Unit = {}) {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(liveTourDone = false))
            }
            then()
        }
    }

    fun stopScan() = app.stopScanning()

    fun select(key: String?) {
        selectedKey.value = key
        if (key == null) heldSelected.value = null
    }

    fun select(device: Sighting) {
        heldSelected.value = device
        selectedKey.value = device.key
    }

    fun startHunt(device: Sighting, fresh: Boolean = false) {
        val now = System.currentTimeMillis()
        val resume = HuntHeat.resumes(carriedHuntKey, device.key, fresh)
        val plain = if (resume) huntPlain else null
        if (!resume) huntPlain = null
        val kept = huntTrail.value
        val seed = if (resume && plain == null) {
            app.huntFix() ?: kept.lastOrNull()?.let { it.lat to it.lon }
        } else {
            null
        }
        huntBase = if (resume && plain == null) kept else emptyList()
        app.beginHuntMotion(seed, plain, if (plain != null) kept else emptyList())
        if (resume) {
            if (HuntHeat.level(device.rssi) != null && device.rssi > huntPeakRssi.value) {
                huntPeakRssi.value = device.rssi
            }
            val last = huntSamples.value.lastOrNull()
            if (last == null || device.lastSeen > last.at) {
                huntSamples.value = (huntSamples.value + RssiSample(device.lastSeen, device.rssi)).takeLast(120)
            }
            huntKey.value = device.key
            carriedHuntKey = device.key
            return
        }
        huntStartedAt.value = now
        val rssi = Rssi.lastMeasured(device.rssi, device.rssiHistory) ?: device.rssi
        huntPeakRssi.value = rssi
        huntSamples.value = listOf(RssiSample(now, rssi))
        huntTrail.value = emptyList()
        app.noteHunt(rssi, now)
        huntKey.value = device.key
        carriedHuntKey = device.key
        huntFlight.pending = null
        huntFlight.from = null
        huntFlight.held = false
        huntFlight.job?.cancel()
        huntFlight.job = null
        huntFlight.key = null
        _huntTiles.value = emptyList()
        _huntZoomIn.value = false
        _huntUncovered.value = false
    }

    fun resetHunt() {
        val key = huntKey.value ?: return
        val live = app.devices.devices.value.firstOrNull { it.key == key } ?: return
        startHunt(live, fresh = true)
    }

    /** The step sensor is on this phone, and Hunt does not have permission for it yet. */
    fun huntNeedsStepPermission(): Boolean = app.huntNeedsStepPermission()

    /** Permission just arrived. Follow the step sensor and leave the walk where it is. */
    fun useHardwareSteps() = app.useHardwareSteps()

    /** Sensors stop. The next Hunt on a radio detail starts a new walk. */
    fun stopHunt() {
        app.endHuntMotion()
        huntKey.value = null
        carriedHuntKey = null
        huntPlain = null
        huntTrail.value = emptyList()
        huntBase = emptyList()
        huntFlight.pending = null
        huntFlight.job?.cancel()
        huntFlight.job = null
    }

    fun huntTick(beepOn: Boolean, vibrateOn: Boolean) {
        if (!beepOn && !vibrateOn) return
        app.alerter.huntTick(beepOn, vibrateOn)
    }

    fun setViewMode(mode: ViewMode) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(viewMode = mode)) }
        }
    }

    fun toggleOutlineClass(id: String) {
        val open = _outlineOpenClasses.value
        _outlineOpenClasses.value = if (id in open) {
            _outlineOpenSigs.value = _outlineOpenSigs.value.filterNot { it.startsWith("$id/") }.toSet()
            open - id
        } else {
            open + id
        }
    }

    fun toggleOutlineSignature(id: String) {
        val open = _outlineOpenSigs.value
        _outlineOpenSigs.value = if (id in open) open - id else open + id
    }

    fun toggleCatalogClass(id: String) {
        val open = _catalogOpenClasses.value
        _catalogOpenClasses.value = if (id in open) open - id else open + id
    }

    private fun revealOutlineFor(deviceKey: String) {
        val devices = app.devices.devices.value
        val device = devices.firstOrNull { it.key == deviceKey } ?: return
        val classBy = app.config.fleets.associate { it.id to it.kind }
        val reveal = ClassOutline.reveal(device, classBy)
        _outlineOpenClasses.update { it + reveal.classIds }
        _outlineOpenSigs.update { it + reveal.sigKeys }
        if (app.config.settings.groupAccessPoints) {
            val group = ClassOutline.wifiGroupKey(ClassOutline.of(devices, classBy), deviceKey)
            if (group != null) revealWifiName(group)
        }
    }

    fun setStrengthSort(sort: StrengthSort, windowSec: Int? = null) {
        viewModelScope.launch {
            app.config.update {
                it.copy(
                    settings = it.settings.copy(
                        listSort = ListSort.STRENGTH,
                        strengthSort = sort,
                        averageWindowSec = windowSec ?: it.settings.averageWindowSec,
                    ),
                )
            }
        }
    }

    fun setListSort(sort: ListSort) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(listSort = sort)) }
        }
    }

    fun setSignatureListSort(sort: SignatureListSort) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(signatureListSort = sort)) }
        }
    }

    fun setDecaySec(sec: Int) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(decaySec = sec.coerceIn(0, 60))) }
        }
    }

    fun setShowRssiBar(show: Boolean) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(showRssiBar = show)) }
        }
    }

    fun toggleRssiBar() {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(showRssiBar = !it.settings.showRssiBar))
            }
        }
    }

    fun toggleGroupAccessPoints() {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(groupAccessPoints = !it.settings.groupAccessPoints))
            }
        }
    }

    fun toggleLinkEarlierAddress() {
        viewModelScope.launch {
            app.config.update {
                val on = !it.settings.linkEarlierAddress
                if (!on) app.addressLink.clear()
                it.copy(settings = it.settings.copy(linkEarlierAddress = on))
            }
        }
    }

    private val _wifiNameOpen = MutableStateFlow<Set<String>>(emptySet())
    val wifiNameOpen: StateFlow<Set<String>> = _wifiNameOpen

    fun toggleWifiName(key: String) {
        _wifiNameOpen.update { if (key in it) it - key else it + key }
    }

    fun revealWifiName(key: String) {
        _wifiNameOpen.update { it + key }
    }

    private fun armLivePath(at: Long = System.currentTimeMillis()) {
        livePathArmedAt = at
        val tip = app.operatorPathCopy().lastOrNull()
        livePathMark = tip?.let { GpsSample(at, it.lat, it.lon) }
    }

    fun toggleLivePath() {
        viewModelScope.launch {
            app.config.update { config ->
                val on = !config.settings.showLivePath
                if (on) armLivePath()
                config.copy(settings = config.settings.copy(showLivePath = on))
            }
        }
    }

    /** Camera control under the compass. On, then off. */
    fun cycleMapCameras() {
        val settings = app.config.settings
        val current = _shownMapCameras.value ?: settings.mapCameras
        val next = current.next()
        _shownMapCameras.value = next
        viewModelScope.launch {
            app.config.update { config ->
                config.copy(settings = config.settings.copy(mapCameras = next))
            }
        }
    }

    /** Live-map choice. Every known-camera voice on, or off when any is already on. */
    fun toggleKnownCameraAlerts() {
        val settings = app.config.settings
        val current = _shownCameraAlerts.value ?: settings.knownCameraAlertsOn()
        val next = !current
        _shownCameraAlerts.value = next
        updateSettings { it.knownCameraAlertsSet(next) }
    }

    /** Live-map choice and the watchlist page. Covers beep and voice. Flash and jump stay. */
    fun toggleAlertSoundMuted() {
        val settings = app.config.settings
        val current = _shownAlertSoundMuted.value ?: settings.alertSoundMuted
        setAlertSoundMuted(!current)
    }

    fun setAlertSoundMuted(on: Boolean) {
        _shownAlertSoundMuted.value = on
        updateSettings { it.copy(alertSoundMuted = on) }
    }

    /** Compass button. North-up or direction of travel. Zoom stays. No Settings row. */
    fun cycleMapFrame() {
        val settings = app.config.settings
        val current = _shownMapFrame.value ?: MapFrame.resolved(settings.mapFrame, settings.mapRotate)
        showMapFrame(MapFrame.bearingToggled(current))
    }

    /** Double-tap. Whole path or the last zoomed view. Bearing stays. The close view is the start. */
    fun toggleMapClose() {
        val settings = app.config.settings
        val current = _shownMapFrame.value ?: MapFrame.resolved(settings.mapFrame, settings.mapRotate)
        if (MapFrame.zoomed(current)) lastMapZoom = MapFrame.zoomLevel(current)
        val next = MapFrame.zoomToggled(current, lastMapZoom)
        if (MapFrame.zoomed(next)) lastMapZoom = MapFrame.zoomLevel(next)
        showMapFrame(next)
    }

    /** Slide-out zoom row. Bearing stays. A zoomed choice is the one a double-tap returns to. */
    fun pickMapZoom(zoom: Int) {
        val settings = app.config.settings
        val current = _shownMapFrame.value ?: MapFrame.resolved(settings.mapFrame, settings.mapRotate)
        if (zoom == MapFrame.ZOOM_NEAR || zoom == MapFrame.ZOOM_CLOSE) {
            lastMapZoom = zoom
        } else if (MapFrame.zoomed(current)) {
            lastMapZoom = MapFrame.zoomLevel(current)
        }
        showMapFrame(MapFrame.withZoom(current, zoom))
    }

    /** The picture changes on this call. Saving the frame does not hold the map. */
    private fun showMapFrame(next: Int) {
        _shownMapFrame.value = next
        viewModelScope.launch {
            app.config.update { config ->
                config.copy(
                    settings = config.settings.copy(
                        mapFrame = next,
                        mapRotate = MapFrame.turns(next),
                    ),
                )
            }
        }
    }

    /** Persist the divider after the finger lifts. Skip a write that did not really move. */
    fun setLivePathSplit(fraction: Float) {
        val next = fraction.coerceIn(0.22f, 0.78f)
        viewModelScope.launch {
            app.config.update {
                val current = it.settings.livePathSplit
                if (abs(current - next) < 0.01f) it
                else it.copy(settings = it.settings.copy(livePathSplit = next))
            }
        }
    }

    /**
     * Street tiles for the live path only. Reports keep [pathTiles].
     * One fix is enough to show the neighborhood. The line still needs a second point.
     * A coarse key skips a fetch while the walk has barely moved.
     */
    fun refreshLivePathTiles(
        samples: List<GpsSample>,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
    ) {
        val offline = chosenFile()
        if (offline == null && (!online || samples.isEmpty()) || samples.isEmpty()) {
            cancelFlight(liveFlight, live = true)
            if (_livePathTiles.value.isNotEmpty()) _livePathTiles.value = emptyList()
            _livePathZoomIn.value = false
            _livePathUncovered.value = false
            return
        }
        if (offline?.missing == true) {
            cancelFlight(liveFlight, live = true)
            _livePathTiles.value = emptyList()
            _livePathZoomIn.value = false
            _livePathUncovered.value = false
            noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
            return
        }
        if (offline == null && missingMapKey(basemap)) {
            cancelFlight(liveFlight, live = true)
            liveFlight.key = "missing:${basemap.name}:${app.mapKeys.revision.value}"
            _livePathTiles.value = emptyList()
            _livePathZoomIn.value = false
            _livePathUncovered.value = false
            noteMapTiles(basemap, MapKeyProblem.MISSING)
            return
        }
        val layers = drawnOverlays(offline, overlays)
        val end = samples.last()
        val key = tileRequestKey(
            basemap,
            layers,
            "${samples.size / 4}:${(end.lat * 1000.0).roundToInt()}:${(end.lon * 1000.0).roundToInt()}",
            offline,
        )
        if (key == liveFlight.key) return
        liveFlight.pending = null
        liveFlight.from = null
        liveFlight.held = false
        liveFlight.key = key
        liveFlight.job?.cancel()
        liveFlight.job = viewModelScope.launch(Dispatchers.Default) {
            val batch = try {
                PathTiles.load(
                    app, samples,
                    onlineLookup = online,
                    basemap = basemap,
                    mapKey = if (offline == null) keyFor(basemap) else null,
                    overlays = layers,
                    margin = offline == null,
                    offline = offline,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                PathTiles.Batch(problem = if (offline == null && basemap.needsKey) MapKeyProblem.FAILED else MapKeyProblem.NONE)
            }
            if (isActive && liveFlight.key == key) {
                showBatch(basemap, offline, batch, _livePathTiles, _livePathZoomIn, _livePathUncovered)
            }
        }
    }

    /**
     * Tiles for the area the user is looking at. Pictures already on screen stay.
     * A finger move does not cancel the load that is already running.
     */
    fun refreshLivePathViewport(
        view: SitPathPlot.Viewport,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
        held: Boolean = false,
    ) {
        val bounds = view.coveredBounds()
        refreshLivePathArea(
            bounds[0], bounds[1], bounds[2], bounds[3], online, basemap, overlays, held,
        )
    }

    /**
     * Tiles for a south, north, west, east window. Each picture is shown as it arrives.
     * Tiles that still meet the window, plus one screen around it, stay so a scroll back
     * is not black. The tiles that touch this picture start with it and do not hold up
     * the next screen. [held] draws the ground under the finger while this picture is still loading.
     */
    fun refreshLivePathArea(
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
        held: Boolean = false,
    ) {
        refreshArea(
            liveFlight, _livePathTiles, _livePathZoomIn, _livePathUncovered, live = true,
            south, north, west, east, online, basemap, overlays, held,
        )
    }

    /** Street tiles under the Hunt cloud. A held view uses [refreshHuntViewport]. */
    fun refreshHuntTiles(
        samples: List<GpsSample>,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
    ) {
        val offline = chosenFile()
        if (offline == null && (!online || samples.isEmpty()) || samples.isEmpty()) {
            cancelFlight(huntFlight, live = false)
            if (_huntTiles.value.isNotEmpty()) _huntTiles.value = emptyList()
            _huntZoomIn.value = false
            _huntUncovered.value = false
            return
        }
        if (offline?.missing == true) {
            cancelFlight(huntFlight, live = false)
            _huntTiles.value = emptyList()
            _huntZoomIn.value = false
            _huntUncovered.value = false
            noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
            return
        }
        if (offline == null && missingMapKey(basemap)) {
            cancelFlight(huntFlight, live = false)
            huntFlight.key = "missing:${basemap.name}:${app.mapKeys.revision.value}"
            _huntTiles.value = emptyList()
            _huntZoomIn.value = false
            _huntUncovered.value = false
            noteMapTiles(basemap, MapKeyProblem.MISSING)
            return
        }
        val layers = drawnOverlays(offline, overlays)
        val end = samples.last()
        val key = tileRequestKey(
            basemap,
            layers,
            "${samples.size / 4}:${(end.lat * 1000.0).roundToInt()}:${(end.lon * 1000.0).roundToInt()}",
            offline,
        )
        if (key == huntFlight.key) return
        huntFlight.pending = null
        huntFlight.from = null
        huntFlight.held = false
        huntFlight.key = key
        huntFlight.job?.cancel()
        huntFlight.job = viewModelScope.launch(Dispatchers.Default) {
            val batch = try {
                PathTiles.load(
                    app, samples,
                    onlineLookup = online,
                    basemap = basemap,
                    mapKey = if (offline == null) keyFor(basemap) else null,
                    overlays = layers,
                    margin = offline == null,
                    offline = offline,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                PathTiles.Batch(problem = if (offline == null && basemap.needsKey) MapKeyProblem.FAILED else MapKeyProblem.NONE)
            }
            if (isActive && huntFlight.key == key) {
                showBatch(basemap, offline, batch, _huntTiles, _huntZoomIn, _huntUncovered)
            }
        }
    }

    fun refreshHuntViewport(
        view: SitPathPlot.Viewport,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
        held: Boolean = false,
    ) {
        val bounds = view.coveredBounds()
        refreshHuntArea(
            bounds[0], bounds[1], bounds[2], bounds[3], online, basemap, overlays, held,
        )
    }

    /** Tiles for the hunt picture, including corners that appear when the map turns. */
    fun refreshHuntArea(
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
        held: Boolean = false,
    ) {
        refreshArea(
            huntFlight, _huntTiles, _huntZoomIn, _huntUncovered, live = false,
            south, north, west, east, online, basemap, overlays, held,
        )
    }

    private class MapFlight {
        var job: Job? = null
        /** Tiles that touch the picture. Not part of [job], so the next screen can start. */
        var margin: Job? = null
        /** The window [margin] is fetching. A scroll that stays on those tiles leaves it running. */
        var ring: AreaTicket? = null
        /** The window on screen now. When [margin] finishes, its neighbors are next. */
        var shown: AreaTicket? = null
        var key: String? = null
        var pending: AreaTicket? = null
        var from: DoubleArray? = null
        var held: Boolean = false
    }

    /** One screen ahead of a following map. Saved, then drawn when that ground is asked for. */
    private data class AheadSave(
        val key: String,
        val boxes: List<DoubleArray>,
        val basemap: MapBasemap,
        val overlays: Set<MapOverlay>,
        val mapKey: String?,
    )

    private data class AreaTicket(
        val south: Double,
        val north: Double,
        val west: Double,
        val east: Double,
        val basemap: MapBasemap,
        val overlays: Set<MapOverlay>,
        val key: String,
        val held: Boolean,
        val sourceKey: String = "",
        val offline: OfflineMapDraw? = null,
    )

    /**
     * Drop a screen load and anything waiting behind it. Does not recycle bitmaps.
     * [prefetch] false leaves the look-ahead alone. [forPath] is Reports → Path,
     * so a drag there does not cancel a hunt look-ahead.
     */
    private fun cancelFlight(
        flight: MapFlight,
        live: Boolean,
        prefetch: Boolean = true,
        forPath: Boolean = false,
    ) {
        flight.pending = null
        flight.from = null
        flight.held = false
        flight.shown = null
        flight.ring = null
        flight.margin?.cancel()
        flight.margin = null
        flight.job?.cancel()
        flight.job = null
        flight.key = null
        if (prefetch) stopSlot(live, forPath)
    }

    /** Live, hunt, and the sit path each keep their own next-screen save. */
    private fun stopSlot(live: Boolean, forPath: Boolean) {
        when {
            forPath -> stopPathPrefetch()
            live -> stopLivePrefetch()
            else -> stopHuntPrefetch()
        }
    }

    /**
     * One screen load at a time. A newer window waits, and only the latest wait is kept.
     * Pictures already shown stay until a tile for that ground replaces them.
     */
    private fun refreshArea(
        flight: MapFlight,
        tiles: MutableStateFlow<List<PathTiles.Tile>>,
        zoomIn: MutableStateFlow<Boolean>,
        uncovered: MutableStateFlow<Boolean>,
        live: Boolean,
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay>,
        held: Boolean,
        prefetch: Boolean = true,
        forPath: Boolean = false,
    ) {
        val offline = chosenFile()
        if (offline == null && !online) {
            cancelFlight(flight, live, prefetch, forPath)
            tiles.value = emptyList()
            zoomIn.value = false
            uncovered.value = false
            return
        }
        if (offline?.missing == true) {
            cancelFlight(flight, live, prefetch, forPath)
            tiles.value = emptyList()
            zoomIn.value = false
            uncovered.value = false
            noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
            return
        }
        val layers = drawnOverlays(offline, overlays)
        if (offline == null && missingMapKey(basemap)) {
            cancelFlight(flight, live, prefetch, forPath)
            flight.key = "missing:${basemap.name}:${app.mapKeys.revision.value}"
            tiles.value = emptyList()
            zoomIn.value = false
            uncovered.value = false
            noteMapTiles(basemap, MapKeyProblem.MISSING)
            return
        }
        val coverage = PathTiles.coverageKey(south, north, west, east, basemap, offline)
        val key = tileRequestKey(basemap, layers, "v:$coverage", offline)
        if (coverage == "zoom") {
            cancelFlight(flight, live, prefetch, forPath)
            flight.key = key
            tiles.value = emptyList()
            zoomIn.value = true
            uncovered.value = false
            return
        }
        if (coverage == "gap") {
            cancelFlight(flight, live, prefetch, forPath)
            flight.key = key
            tiles.value = emptyList()
            zoomIn.value = false
            uncovered.value = true
            return
        }
        if (coverage == "off") return
        val ticket = AreaTicket(
            south, north, west, east, basemap, layers, key, held,
            sourceKey = fileSource(offline),
            offline = offline,
        )
        // Pictures already shown at this zoom, including the sections around it, come back now.
        restoreSeenTiles(tiles, ticket)
        if (key == flight.key) {
            flight.pending = null
            // A sit-path load already running can still save the next screen after the finger lifts.
            if (!(forPath && flight.held && !held)) flight.held = held
            if (prefetch && flight.held && flight.job?.isActive != true) {
                val to = doubleArrayOf(south, north, west, east)
                val pan = MapLookAhead.panCourse(flight.from, to)
                if (pan != null) {
                    flight.from = to
                    prefetchPan(live, ticket, pan, forPath)
                }
            }
            return
        }
        if (flight.job?.isActive == true && flight.key?.contains(":v:") == true) {
            // The picture already loading keeps going. Draw the ground under the finger now.
            // Neighbors of the picture on screen keep loading. They are the next scroll.
            flight.pending = ticket
            flight.shown = ticket
            ensureRing(flight, tiles, ticket)
            if (prefetch && held) {
                paintBounds(
                    live, forPath,
                    south, north, west, east,
                    ticket.basemap, ticket.overlays,
                    unionWindow(ticket, flight.from),
                    ticket.offline,
                )
            }
            return
        }
        if (flight.job?.isActive == true) {
            flight.job?.cancel()
            flight.job = null
        }
        beginArea(flight, tiles, zoomIn, uncovered, live, ticket, prefetch, forPath)
    }

    private fun beginArea(
        flight: MapFlight,
        tiles: MutableStateFlow<List<PathTiles.Tile>>,
        zoomIn: MutableStateFlow<Boolean>,
        uncovered: MutableStateFlow<Boolean>,
        live: Boolean,
        ticket: AreaTicket,
        prefetch: Boolean = true,
        forPath: Boolean = false,
    ) {
        // Neighbors start with this picture. A ring that already touches it keeps going.
        flight.key = ticket.key
        flight.held = ticket.held
        flight.shown = ticket
        ensureRing(flight, tiles, ticket)
        flight.job = viewModelScope.launch(Dispatchers.Default) {
            val batch = try {
                PathTiles.loadBounds(
                    app,
                    south = ticket.south,
                    north = ticket.north,
                    west = ticket.west,
                    east = ticket.east,
                    onlineLookup = ticket.offline == null,
                    basemap = ticket.basemap,
                    mapKey = if (ticket.offline == null) keyFor(ticket.basemap) else null,
                    overlays = ticket.overlays,
                    margin = false,
                    offline = ticket.offline,
                    onTile = { tile ->
                        withContext(Dispatchers.Main.immediate) {
                            if (flight.key != ticket.key) return@withContext
                            zoomIn.value = false
                            uncovered.value = false
                            tiles.value = mergeShown(tiles.value, ticket, listOf(tile))
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                PathTiles.Batch(
                    problem = if (ticket.offline == null && ticket.basemap.needsKey) {
                        MapKeyProblem.FAILED
                    } else {
                        MapKeyProblem.NONE
                    },
                )
            }
            if (!isActive || flight.key != ticket.key) return@launch
            withContext(Dispatchers.Main.immediate) {
                if (!isActive || flight.key != ticket.key) return@withContext
                if (ticket.offline != null) {
                    noteFileTrouble(ticket.offline, batch)
                    uncovered.value = batch.uncovered
                    zoomIn.value = batch.zoomIn
                    if (batch.zoomIn || batch.uncovered || batch.unreadable) {
                        tiles.value = emptyList()
                    } else if (
                        batch.tiles.isNotEmpty() ||
                        tiles.value.firstOrNull()?.sourceKey != ticket.sourceKey
                    ) {
                        tiles.value = mergeShown(tiles.value, ticket, batch.tiles)
                    }
                } else {
                    noteMapTiles(ticket.basemap, batch.problem)
                    uncovered.value = false
                    zoomIn.value = batch.zoomIn
                    if (batch.zoomIn) {
                        tiles.value = emptyList()
                    } else if (batch.tiles.isNotEmpty() || tiles.value.firstOrNull()?.basemap != ticket.basemap) {
                        tiles.value = mergeShown(tiles.value, ticket, batch.tiles)
                    }
                }
                val next = flight.pending
                flight.pending = null
                val to = doubleArrayOf(ticket.south, ticket.north, ticket.west, ticket.east)
                val pan = if (next == null && flight.held && ticket.offline == null) {
                    MapLookAhead.panCourse(flight.from, to)
                } else {
                    null
                }
                flight.from = to
                if (next != null) {
                    beginArea(flight, tiles, zoomIn, uncovered, live, next, prefetch, forPath)
                    return@withContext
                }
                if (prefetch && pan != null) prefetchPan(live, ticket, pan, forPath)
            }
        }
    }

    /**
     * Tiles that touch [ticket]. They start with the picture and keep drawing if the
     * finger scrolls into them. A jump past that ring replaces this load.
     */
    private fun ensureRing(
        flight: MapFlight,
        tiles: MutableStateFlow<List<PathTiles.Tile>>,
        ticket: AreaTicket,
    ) {
        if (ticket.offline != null) {
            flight.margin?.cancel()
            flight.margin = null
            flight.ring = null
            return
        }
        val running = flight.ring
        if (flight.margin?.isActive == true && running != null &&
            running.basemap == ticket.basemap &&
            running.overlays == ticket.overlays &&
            running.sourceKey == ticket.sourceKey &&
            PathTiles.neighborhoodCovers(
                running.south, running.north, running.west, running.east,
                ticket.south, ticket.north, ticket.west, ticket.east,
                ticket.basemap,
            )
        ) {
            return
        }
        flight.margin?.cancel()
        flight.ring = ticket
        flight.margin = viewModelScope.launch(Dispatchers.Default) {
            paintTouching(flight, tiles, ticket)
        }
    }

    /** Tiles that touch [ticket], drawn into the picture already on screen. */
    private suspend fun paintTouching(
        flight: MapFlight,
        tiles: MutableStateFlow<List<PathTiles.Tile>>,
        ticket: AreaTicket,
    ) {
        val mine = coroutineContext[Job]
        val ring = try {
            PathTiles.loadTouching(
                app,
                south = ticket.south,
                north = ticket.north,
                west = ticket.west,
                east = ticket.east,
                onlineLookup = true,
                basemap = ticket.basemap,
                mapKey = keyFor(ticket.basemap),
                overlays = ticket.overlays,
                onTile = { tile ->
                    withContext(Dispatchers.Main.immediate) {
                        if (flight.margin != mine) return@withContext
                        tiles.value = mergeShown(tiles.value, ticket, listOf(tile))
                    }
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        if (flight.margin != mine) return
        withContext(Dispatchers.Main.immediate) {
            if (flight.margin != mine) return@withContext
            if (ring.tiles.isNotEmpty()) {
                tiles.value = mergeShown(tiles.value, ticket, ring.tiles)
            }
            val latest = flight.shown
            if (latest == null || latest.key == ticket.key) return@withContext
            flight.margin = null
            flight.ring = null
            ensureRing(flight, tiles, latest)
        }
    }

    /** [extra] stays in the keep pad, so painting a neighbor does not drop the picture on screen. */
    private fun unionWindow(anchor: AreaTicket, extra: DoubleArray?): AreaTicket {
        if (extra == null || extra.size < 4) return anchor
        return anchor.copy(
            south = minOf(anchor.south, extra[0]),
            north = maxOf(anchor.north, extra[1]),
            west = minOf(anchor.west, extra[2]),
            east = maxOf(anchor.east, extra[3]),
        )
    }

    /**
     * Keep tiles that still meet this window plus one screen around it.
     * The new picture replaces the same ground. Another map's pictures drop.
     * A closer zoom that sits inside a wider new picture drops too, so the two
     * do not stack. One older zoom can remain in the gaps.
     * Bitmaps are not recycled. The canvas may still be drawing the previous list.
     */
    private fun mergeShown(
        shown: List<PathTiles.Tile>,
        window: AreaTicket,
        incoming: List<PathTiles.Tile>,
    ): List<PathTiles.Tile> {
        if (incoming.isEmpty()) {
            val shownTile = shown.firstOrNull()
            val different = shownTile != null &&
                (shownTile.basemap != window.basemap || shownTile.sourceKey != window.sourceKey)
            return if (different) emptyList() else shown
        }
        val latSpan = (window.north - window.south).coerceAtLeast(0.0)
        val lonSpan = (window.east - window.west).coerceAtLeast(0.0)
        val keepSouth = window.south - latSpan
        val keepNorth = window.north + latSpan
        val keepWest = window.west - lonSpan
        val keepEast = window.east + lonSpan
        val fresh = incoming.first()
        val frontSpan = fresh.east - fresh.west
        var underlaySpan = Double.NaN
        for (old in shown.asReversed()) {
            val span = old.east - old.west
            if (!PathTiles.sameTileZoom(span, frontSpan)) {
                underlaySpan = span
                break
            }
        }
        val kept = ArrayList<PathTiles.Tile>(shown.size + incoming.size)
        for (old in shown) {
            if (old.basemap != fresh.basemap || old.overlays != fresh.overlays || old.sourceKey != fresh.sourceKey) continue
            val inPad = old.north > keepSouth && old.south < keepNorth &&
                old.east > keepWest && old.west < keepEast
            val covered = incoming.any { covers(it, old) }
            if (PathTiles.keepShownPicture(
                    oldWest = old.west,
                    oldEast = old.east,
                    frontSpan = frontSpan,
                    underlaySpan = underlaySpan,
                    inPad = inPad,
                    replaced = incoming.any { sameGround(it, old) },
                    coveredByWider = covered,
                )
            ) {
                kept += old
            }
        }
        kept += incoming
        rememberTiles(kept)
        return kept
    }

    /**
     * Sections the map has already drawn. Leaving a zoom drops them from the picture
     * so two zooms do not stack. They stay here, and the zoom puts them back.
     */
    private val seenTiles = object : LinkedHashMap<String, PathTiles.Tile>(160, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PathTiles.Tile>?): Boolean {
            return size > 120
        }
    }

    private fun rememberTiles(list: List<PathTiles.Tile>) {
        for (tile in list) {
            val overlays = MapOverlay.key(tile.overlays)
            seenTiles["${tile.sourceKey}:${tile.basemap.name}:$overlays:${tile.west}:${tile.south}:${tile.east}:${tile.north}"] = tile
        }
    }

    /** Put this zoom's picture, and one view around it, back on screen before the network. */
    private fun restoreSeenTiles(
        tiles: MutableStateFlow<List<PathTiles.Tile>>,
        ticket: AreaTicket,
    ) {
        if (seenTiles.isEmpty()) return
        val span = PathTiles.longitudeSpan(
            ticket.south, ticket.north, ticket.west, ticket.east, ticket.basemap, ticket.offline,
        ) ?: return
        val overlays = MapOverlay.key(ticket.overlays)
        val around = ArrayList<PathTiles.Tile>()
        for (tile in seenTiles.values) {
            if (tile.basemap != ticket.basemap || tile.sourceKey != ticket.sourceKey) continue
            if (MapOverlay.key(tile.overlays) != overlays) continue
            if (PathTiles.inShownNeighborhood(
                    tile.west, tile.east, tile.south, tile.north,
                    ticket.south, ticket.north, ticket.west, ticket.east,
                    span,
                )
            ) {
                around += tile
            }
        }
        if (around.isEmpty()) return
        tiles.value = mergeShown(tiles.value, ticket, around)
    }

    /** [outer] contains [inner], edges included. */
    private fun covers(outer: PathTiles.Tile, inner: PathTiles.Tile): Boolean {
        return outer.south <= inner.south && outer.north >= inner.north &&
            outer.west <= inner.west && outer.east >= inner.east
    }

    private fun sameGround(a: PathTiles.Tile, b: PathTiles.Tile): Boolean {
        return a.north == b.north && a.south == b.south && a.west == b.west && a.east == b.east
    }

    /** Draw one screen along a finger drag. This does not move the travel-ahead course. */
    private fun prefetchPan(live: Boolean, ticket: AreaTicket, courseDeg: Double, forPath: Boolean = false) {
        val box = MapLookAhead.boxes(
            ticket.south, ticket.north, ticket.west, ticket.east, courseDeg, 0.0,
        ).firstOrNull() ?: return
        paintBounds(
            live, forPath,
            box[0], box[1], box[2], box[3],
            ticket.basemap, ticket.overlays,
            unionWindow(ticket, box),
        )
    }

    /**
     * Draw [south]/[north]/[west]/[east] into the map already on screen.
     * [keep] is wide enough that this does not drop that picture.
     * A newer request replaces this one. Tiles already drawn stay.
     */
    private fun paintBounds(
        live: Boolean,
        forPath: Boolean,
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        basemap: MapBasemap,
        overlays: Set<MapOverlay>,
        keep: AreaTicket,
        offline: OfflineMapDraw? = null,
    ) {
        val file = offline ?: keep.offline
        val coverage = PathTiles.coverageKey(south, north, west, east, basemap, file)
        if (coverage == "zoom" || coverage == "off" || coverage == "gap") return
        val key = tileRequestKey(basemap, overlays, "pan:$coverage", file)
        val currentKey = when {
            forPath -> pathPrefetchKey
            live -> livePrefetchKey
            else -> huntPrefetchKey
        }
        val currentJob = when {
            forPath -> pathPrefetchJob
            live -> livePrefetchJob
            else -> huntPrefetchJob
        }
        if (key == currentKey && currentJob?.isActive == true) return
        when {
            forPath -> {
                pathPrefetchKey = key
                pathPrefetchJob?.cancel()
            }
            live -> {
                liveAhead = null
                livePrefetchGen++
                livePrefetchKey = key
                livePrefetchJob?.cancel()
            }
            else -> {
                huntAhead = null
                huntPrefetchGen++
                huntPrefetchKey = key
                huntPrefetchJob?.cancel()
            }
        }
        val tiles = shownTiles(live, forPath)
        val job = viewModelScope.launch(Dispatchers.Default) {
            try {
                PathTiles.loadBounds(
                    app,
                    south = south,
                    north = north,
                    west = west,
                    east = east,
                    onlineLookup = file == null,
                    basemap = basemap,
                    mapKey = if (file == null) keyFor(basemap) else null,
                    overlays = overlays,
                    margin = false,
                    offline = file,
                    onTile = { tile ->
                        withContext(Dispatchers.Main.immediate) {
                            val still = when {
                                forPath -> pathPrefetchKey == key
                                live -> livePrefetchKey == key
                                else -> huntPrefetchKey == key
                            }
                            if (!still) return@withContext
                            tiles.value = mergeShown(tiles.value, keep, listOf(tile))
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        when {
            forPath -> pathPrefetchJob = job
            live -> livePrefetchJob = job
            else -> huntPrefetchJob = job
        }
    }

    private fun shownTiles(live: Boolean, forPath: Boolean): MutableStateFlow<List<PathTiles.Tile>> = when {
        forPath -> _pathTiles
        live -> _livePathTiles
        else -> _huntTiles
    }

    /** Save the next screen along the course. A held view does not call this. */
    fun prefetchLivePath(
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        courseDeg: Double,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
    ) {
        prefetchFollow(
            live = true,
            south = south,
            north = north,
            west = west,
            east = east,
            courseDeg = courseDeg,
            online = online,
            basemap = basemap,
            overlays = overlays,
        )
    }

    /** Save the next screen under a following Hunt map. A held view does not call this. */
    fun prefetchHunt(
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        courseDeg: Double,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay> = emptySet(),
    ) {
        prefetchFollow(
            live = false,
            south = south,
            north = north,
            west = west,
            east = east,
            courseDeg = courseDeg,
            online = online,
            basemap = basemap,
            overlays = overlays,
        )
    }

    fun stopLivePrefetch() {
        liveAhead = null
        livePrefetchGen++
        livePrefetchJob?.cancel()
        livePrefetchJob = null
        livePrefetchKey = null
    }

    fun stopHuntPrefetch() {
        huntAhead = null
        huntPrefetchGen++
        huntPrefetchJob?.cancel()
        huntPrefetchJob = null
        huntPrefetchKey = null
    }

    private fun stopPathPrefetch() {
        pathPrefetchJob?.cancel()
        pathPrefetchJob = null
        pathPrefetchKey = null
    }

    private fun prefetchFollow(
        live: Boolean,
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        courseDeg: Double,
        online: Boolean,
        basemap: MapBasemap,
        overlays: Set<MapOverlay>,
    ) {
        if (chosenFile() != null || !online || !courseDeg.isFinite() || missingMapKey(basemap)) {
            if (live) stopLivePrefetch() else stopHuntPrefetch()
            return
        }
        val prior = if (live) livePrefetchCourse else huntPrefetchCourse
        val turn = MapLookAhead.turnDegrees(prior, courseDeg)
        // Keep the earlier course while a turn is still small, so a slow swing can add up.
        if (!prior.isFinite() || turn <= -MapLookAhead.TURN_DEG || turn >= MapLookAhead.TURN_DEG) {
            if (live) livePrefetchCourse = courseDeg else huntPrefetchCourse = courseDeg
        }
        val boxes = MapLookAhead.boxes(south, north, west, east, courseDeg, turn).filter { box ->
            val coverage = PathTiles.coverageKey(box[0], box[1], box[2], box[3], basemap)
            coverage != "zoom" && coverage != "off"
        }
        if (boxes.isEmpty()) return
        val key = boxes.joinToString("|") { box ->
            PathTiles.coverageKey(box[0], box[1], box[2], box[3], basemap)
        }.let { tileRequestKey(basemap, overlays, "ahead:$it") }
        val current = if (live) livePrefetchKey else huntPrefetchKey
        if (key == current) return
        val save = AheadSave(key, boxes, basemap, overlays, keyFor(basemap))
        val running = if (live) livePrefetchJob else huntPrefetchJob
        if (running?.isActive == true) {
            // Finish the screen already being saved. It is the one this view is about to enter.
            if (live) {
                liveAhead = save
                livePrefetchKey = key
            } else {
                huntAhead = save
                huntPrefetchKey = key
            }
            return
        }
        startAhead(live, save)
    }

    /** Save [save]. A queued newer course starts when this one finishes. */
    private fun startAhead(live: Boolean, save: AheadSave) {
        val gen = if (live) {
            if (liveAhead?.key == save.key) liveAhead = null
            livePrefetchKey = save.key
            livePrefetchGen
        } else {
            if (huntAhead?.key == save.key) huntAhead = null
            huntPrefetchKey = save.key
            huntPrefetchGen
        }
        val job = viewModelScope.launch(Dispatchers.Default) {
            for (box in save.boxes) {
                if (!isActive) return@launch
                val genNow = if (live) livePrefetchGen else huntPrefetchGen
                if (genNow != gen) return@launch
                try {
                    PathTiles.prefetch(
                        app,
                        south = box[0],
                        north = box[1],
                        west = box[2],
                        east = box[3],
                        onlineLookup = true,
                        basemap = save.basemap,
                        mapKey = save.mapKey,
                        overlays = save.overlays,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
        job.invokeOnCompletion { cause ->
            if (cause != null) return@invokeOnCompletion
            viewModelScope.launch(Dispatchers.Main.immediate) {
                val genNow = if (live) livePrefetchGen else huntPrefetchGen
                if (genNow != gen) return@launch
                val next = if (live) liveAhead else huntAhead
                val keyNow = if (live) livePrefetchKey else huntPrefetchKey
                if (next == null || keyNow != next.key) return@launch
                startAhead(live, next)
            }
        }
        if (live) livePrefetchJob = job else huntPrefetchJob = job
    }

    fun mapKey(basemap: MapBasemap): String {
        val service = basemap.service ?: return ""
        return app.mapKeys.read(service).orEmpty()
    }

    /** Picks an online map and leaves any loaded file. A keyed map with nothing saved asks for the key. */
    fun selectMap(choice: MapBasemap) {
        viewModelScope.launch {
            app.config.update {
                it.copy(
                    settings = it.settings.copy(
                        mapBasemap = choice,
                        offlineMapId = "",
                        offlineMapName = "",
                    ),
                )
            }
            silencedMapNotice = null
            _mapNotice.value = null
            _offlineNotice.value = null
            if (missingMapKey(choice)) noteMapTiles(choice, MapKeyProblem.MISSING)
        }
    }

    /** The loaded files. Null when none is chosen. [OfflineMapDraw.missing] when the copy is gone. */
    fun offlineDraw(): OfflineMapDraw? = chosenFile()

    /** Picks a file already on this phone. The online map stays for when the file is removed. */
    fun selectOfflineMap(id: String) {
        val entry = app.offlineMaps.get(id) ?: return
        viewModelScope.launch {
            app.config.update {
                it.copy(
                    settings = it.settings.copy(
                        offlineMapId = entry.id,
                        offlineMapName = entry.label,
                    ),
                )
            }
            silencedMapNotice = null
            _mapNotice.value = null
            _offlineNotice.value = null
        }
    }

    /** Copies a file the user picked. A failure names the reason and keeps the current map. */
    fun loadOfflineMap(uri: Uri) {
        offlineImportJob?.cancel()
        offlineImportJob = viewModelScope.launch(Dispatchers.IO) {
            _offlineProgress.value = -1f
            try {
                when (val result = app.offlineMaps.import(app, uri) { copied, total ->
                    _offlineProgress.value = if (total > 0L) {
                        (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    } else {
                        -1f
                    }
                }) {
                    is OfflineImport.Kept -> {
                        app.config.update {
                            it.copy(
                                settings = it.settings.copy(
                                    offlineMapId = result.entry.id,
                                    offlineMapName = result.entry.label,
                                ),
                            )
                        }
                        publishOfflineMaps()
                        _offlineNotice.value = null
                    }
                    is OfflineImport.Refused -> _offlineNotice.value = result.reason
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _offlineProgress.value = null
            }
        }
    }

    /** Stops a copy. The partial file is deleted. This is not an error. */
    fun cancelOfflineImport() {
        offlineImportJob?.cancel()
        offlineImportJob = null
        _offlineProgress.value = null
    }

    fun dismissOfflineNotice() {
        _offlineNotice.value = null
    }

    /** XYZ rows, for a file that draws in the wrong place. */
    fun setOfflineRowsFlipped(id: String, flipped: Boolean) {
        if (!OfflineMapRules.validId(id)) return
        app.offlineMaps.setRowsFlipped(id, flipped)
        publishOfflineMaps()
    }

    /** Deletes the copy Fieldwatch made. The file the user loaded it from stays. */
    fun removeOfflineMap(id: String) {
        if (!OfflineMapRules.validId(id)) return
        viewModelScope.launch(Dispatchers.IO) {
            app.offlineMaps.remove(id)
            if (app.config.settings.offlineMapId == id) {
                app.config.update {
                    it.copy(settings = it.settings.copy(offlineMapId = "", offlineMapName = ""))
                }
            }
            offlineTold.removeAll { it.startsWith("$id:") }
            publishOfflineMaps()
        }
    }

    /** Deletes saved map pictures. Plate readers and other sensors stay. */
    fun clearSavedMaps() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { PathTiles.clearSaved(app) }
        }
    }

    /**
     * Writes a finished key, or says why it was not kept.
     * A short draft does not replace a key that is already stored.
     */
    fun finishMapKey(basemap: MapBasemap, raw: String) {
        val service = basemap.service ?: return
        when (MapKey.verdict(raw)) {
            MapKey.Verdict.OK -> {
                if (app.mapKeys.save(service, raw)) {
                    if (silencedMapNotice?.basemap?.service == service) silencedMapNotice = null
                    if (_mapNotice.value?.basemap?.service == service) _mapNotice.value = null
                } else {
                    noteMapTiles(basemap, MapKeyProblem.DENIED)
                }
            }
            MapKey.Verdict.EMPTY -> {
                app.mapKeys.clear(service)
                noteMapTiles(basemap, MapKeyProblem.MISSING)
            }
            MapKey.Verdict.SHORT, MapKey.Verdict.DENIED -> noteMapTiles(basemap, MapKeyProblem.DENIED)
        }
    }

    fun dismissMapNotice() {
        silencedMapNotice = _mapNotice.value
        _mapNotice.value = null
    }

    private fun keyFor(basemap: MapBasemap): String? {
        val service = basemap.service ?: return null
        return MapKey.accept(app.mapKeys.read(service))
    }

    private fun missingMapKey(basemap: MapBasemap): Boolean = basemap.needsKey && keyFor(basemap) == null

    private fun tileRequestKey(
        basemap: MapBasemap,
        overlays: Set<MapOverlay>,
        body: String,
        offline: OfflineMapDraw? = null,
    ): String {
        val file = fileSource(offline)
        return "${app.mapKeys.revision.value}:$file:${basemap.name}:${MapOverlay.key(overlays)}:$body"
    }

    /**
     * A chosen file, or null when an online map is in use.
     * Online place names and maps off leaves this null, so a loaded file stays blank too.
     */
    private fun chosenFile(): OfflineMapDraw? {
        if (!app.config.settings.onlineLookup) return null
        return app.offlineMaps.draw(app.config.settings.offlineMapId)
    }

    private fun fileSource(offline: OfflineMapDraw?): String {
        if (offline == null || offline.missing) return ""
        return "${offline.id}:${offline.rowsFlipped}"
    }

    private fun drawnOverlays(offline: OfflineMapDraw?, overlays: Set<MapOverlay>): Set<MapOverlay> {
        if (offline != null && !offline.missing) return emptySet()
        return overlays
    }

    private fun publishOfflineMaps() {
        _offlineMaps.value = app.offlineMaps.list()
        _offlineRevision.value = _offlineRevision.value + 1
    }

    private fun noteMissingMapFile() {
        val draw = chosenFile() ?: return
        if (draw.missing) noteOfflineOnce(draw.id, OfflineMapRefusal.MISSING)
    }

    private fun noteOfflineOnce(id: String, reason: OfflineMapRefusal) {
        if (!offlineTold.add("$id:$reason")) return
        _offlineNotice.value = reason
    }

    private fun noteFileTrouble(offline: OfflineMapDraw, batch: PathTiles.Batch) {
        if (offline.missing) noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
        else if (batch.unreadable) noteOfflineOnce(offline.id, OfflineMapRefusal.OPEN)
    }

    private fun showBatch(
        basemap: MapBasemap,
        offline: OfflineMapDraw?,
        batch: PathTiles.Batch,
        tiles: MutableStateFlow<List<PathTiles.Tile>>,
        zoomIn: MutableStateFlow<Boolean>,
        uncovered: MutableStateFlow<Boolean>,
    ) {
        if (offline != null) {
            noteFileTrouble(offline, batch)
            zoomIn.value = batch.zoomIn
            uncovered.value = batch.uncovered && !offline.missing
            tiles.value = if (batch.zoomIn || batch.uncovered || batch.unreadable || offline.missing) {
                emptyList()
            } else {
                batch.tiles
            }
            return
        }
        noteMapTiles(basemap, batch.problem)
        zoomIn.value = batch.zoomIn
        uncovered.value = false
        tiles.value = if (batch.zoomIn) emptyList() else batch.tiles
    }

    private fun noteMapTiles(basemap: MapBasemap, problem: MapKeyProblem) {
        if (problem == MapKeyProblem.NONE || !basemap.needsKey) return
        val notice = MapKeyNotice(basemap, problem)
        if (notice == silencedMapNotice || _mapNotice.value == notice) return
        _mapNotice.value = notice
    }

    fun toggleFleetName() {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(showFleetName = !it.settings.showFleetName))
            }
        }
    }

    fun toggleFrequency() {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(showFrequency = !it.settings.showFrequency))
            }
        }
    }

    fun toggleSeenTimes() {
        viewModelScope.launch {
            app.config.update {
                it.copy(settings = it.settings.copy(showSeenTimes = !it.settings.showSeenTimes))
            }
        }
    }

    fun setListTitleLine(line: ListLine) {
        if (line == ListLine.NONE) return
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(listTitleLine = line)) }
        }
    }

    fun setListSubtitleLine(line: ListLine) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(listSubtitleLine = line)) }
        }
    }

    fun markArrivalsSeen() {
        val keys = if (displayPaused.value) frozenUi?.filtered?.map { it.key } else null
        app.markArrivalsSeen(keys)
    }

    fun resetArrivalsSeen() {
        app.resetSeenBuffer()
    }

    fun resetFollowSession() {
        app.resetFollowSession()
    }

    fun setScanControlsExpanded(expanded: Boolean) {
        viewModelScope.launch {
            app.config.update { it.copy(settings = it.settings.copy(scanControlsExpanded = expanded)) }
        }
    }

    fun focusLiveList() {
        _liveFocus.value = _liveFocus.value + 1
    }

    fun toggleLiveDisplay() {
        displayPaused.value = !displayPaused.value
    }

    fun defaultSitName(): String = Sit.defaultName(System.currentTimeMillis(), LanguageText.dateLocale())

    fun startSit(name: String) {
        viewModelScope.launch {
            app.startNamedSit(name)
            publishSitNotice()
        }
    }

    fun endSit() {
        viewModelScope.launch {
            app.endOpenSit()
            publishSitNotice()
        }
    }

    fun renameSit(id: String, name: String) {
        viewModelScope.launch { app.sits.rename(id, name) }
    }

    fun deleteSit(id: String) {
        viewModelScope.launch { app.sits.delete(id) }
    }

    fun deleteAllSits() {
        viewModelScope.launch { app.sits.deleteAllClosed() }
    }

    fun selectSit(id: String?) {
        app.sits.select(id)
    }

    fun selectCompareSit(id: String?) {
        app.sits.selectCompare(id)
    }

    fun startSitCompare() {
        if (_export.value.active) return
        viewModelScope.launch {
            val writing = LanguageText.text("ui.writing.sit.compare")
            runCatching {
                val doc = sitCompareDoc(0.30f, writing)
                val dir = File(app.cacheDir, "debrief")
                val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                    .format(java.util.Date())
                val file = File(dir, "fieldwatch-sit-compare-$stamp.txt")
                withContext(Dispatchers.IO) {
                    dir.mkdirs()
                    doc.writePlainText(file) { frac ->
                        if (!isActive) throw CancellationException()
                        kotlinx.coroutines.runBlocking {
                            publishExport(0.32f + 0.66f * frac, writing)
                        }
                    }
                }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    clipData = ClipData.newRawUri("sit-compare", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, compareSubject(doc))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = LanguageText.text("ui.sit.compare.2"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = exportError(err, "ui.could.not.write.sit"))
            }
        }
    }

    fun startSitComparePdf() {
        if (_export.value.active) return
        viewModelScope.launch {
            val writing = LanguageText.text("ui.writing.sit.compare.pdf")
            val laying = LanguageText.text("ui.laying.out.sit.compare")
            runCatching {
                val doc = sitCompareDoc(0.28f, writing)
                publishExport(0.30f, LanguageText.text("ui.loading.map.tiles"))
                val dir = File(app.cacheDir, "debrief").apply { mkdirs() }
                val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                    .format(java.util.Date())
                val file = File(dir, "fieldwatch-sit-compare-$stamp.pdf")
                val tiles = pathTilesForFigure(doc.pathFigure)
                val extraTiles = doc.extraFigures.map { pathTilesForFigure(it) }
                publishExport(0.38f, laying)
                withContext(Dispatchers.Default) {
                    DebriefPdf.write(doc, file, tiles, extraTiles, reportPdf(0.38f, 0.60f, laying, writing))
                }
                val uri: Uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    clipData = ClipData.newRawUri("sit-compare", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, compareSubject(doc))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = LanguageText.text("ui.sit.compare.pdf"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = exportError(err, "ui.could.not.write.sit.2"))
            }
        }
    }

    private fun compareSubject(doc: DebriefDoc): String =
        if (doc.windowLine.isNotBlank()) "Fieldwatch sit compare — ${doc.windowLine}"
        else LanguageText.text("ui.fieldwatch.sit.compare")

    fun startSitCompareAiExport() {
        if (_export.value.active) return
        viewModelScope.launch {
            val building = LanguageText.text("ui.building.compare.ai.export")
            runCatching {
                val (thisSide, second) = compareSides(0.34f, building)
                val demo = app.config.settings.demoMode
                val text = withContext(Dispatchers.Default) {
                    SitDiffPrompt.build(thisSide, second, demo) { frac ->
                        if (!isActive) throw CancellationException()
                        kotlinx.coroutines.runBlocking {
                            publishExport(0.36f + 0.60f * frac, building)
                        }
                    }
                }
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        "Fieldwatch sit compare AI export — ${thisSide.name} vs ${second.name}",
                    )
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = LanguageText.text("ui.sit.compare.ai.export"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = err.message ?: LanguageText.text("ui.could.not.write.compare"))
            }
        }
    }

    /**
     * [roof] is how far reading the sits and building the compare may move the bar.
     * The text file or the PDF after this owns the rest, because that is the long part.
     */
    private suspend fun sitCompareDoc(roof: Float, work: String): DebriefDoc {
        val (thisSide, second) = compareSides(roof * 0.62f, work)
        val watched = RadioBookmarks.watchedFleetIds(app.config.watchlist)
        val showAll = app.config.settings.debriefShowAllRadios
        val demo = app.config.settings.demoMode
        val from = roof * 0.64f
        publishExport(from, work)
        return withContext(Dispatchers.Default) {
            var last = from
            val doc = SitDiff.document(
                thisSide,
                second,
                watched,
                showAllRadios = showAll,
                onProgress = tick@{ fraction ->
                    if (!isActive) throw CancellationException()
                    val p = from + (roof - from) * fraction.coerceIn(0f, 1f)
                    if (p < last + 0.01f && fraction < 0.999f) return@tick
                    last = p
                    kotlinx.coroutines.runBlocking { publishExport(p, work) }
                },
            )
            val radios = thisSide.radios + second.radios
            doc.withDemoMacs(radios.map { it.mac }, demo, radios.map { it.payloadUasId })
        }
    }

    private suspend fun compareSides(roof: Float, work: String): Pair<SitDiff.Side, SitDiff.Side> {
        val sit = app.sits.ui.value
        val otherId = sit.compareId ?: error(LanguageText.text("ui.pick.second.sit"))
        publishExport(0.04f, work)
        val otherFile = withContext(Dispatchers.IO) { app.sits.sitFile(otherId) }
            ?: error(LanguageText.text("ui.could.not.read.sit"))
        val fleets = app.config.fleets
        val customNames = RadioBookmarks.labels(app.config.watchlist)
        val observerNotes = RadioBookmarks.notes(app.config.watchlist)
        val bookmarkedKeys = RadioBookmarks.alertDeviceKeys(app.config.watchlist)
        val mineKeys = RadioBookmarks.mineKeys(app.config.watchlist)
        val start = 0.06f.coerceAtMost(roof)
        val mid = start + (roof - start) * 0.5f
        val secondRadios = mapRadios(otherFile.radios, start, mid, work) {
            SitDiff.fromSitRadio(it, fleets, customNames, observerNotes, bookmarkedKeys, mineKeys)
        }
        val second = SitDiff.Side(
            name = otherFile.summary.name,
            ram = false,
            radios = secondRadios,
            path = otherFile.operatorPath,
            floods = otherFile.floods,
            gnss = otherFile.gnss,
            swarms = otherFile.swarms,
        )
        val thisSide = compareThisSide(
            sit, fleets, customNames, observerNotes, bookmarkedKeys, mineKeys,
            from = mid, to = roof, work = work,
        )
        return thisSide to second
    }

    private suspend fun compareThisSide(
        sit: SitUi,
        fleets: List<Fleet>,
        customNames: Map<String, String>,
        observerNotes: Map<String, String>,
        bookmarkedKeys: Set<String>,
        mineKeys: Set<String>,
        from: Float,
        to: Float,
        work: String,
    ): SitDiff.Side {
        val open = sit.open
        if (open != null) {
            val source = app.sits.debriefSource()
            val radios = mapRadios(source?.devices.orEmpty(), from, to, work) {
                SitDiff.fromSighting(it, fleets, customNames, observerNotes, bookmarkedKeys, mineKeys)
            }
            return SitDiff.Side(
                name = open.name,
                ram = false,
                radios = radios,
                path = source?.operatorPath.orEmpty(),
                floods = source?.floods.orEmpty(),
                gnss = source?.gnss.orEmpty(),
                swarms = source?.swarms.orEmpty(),
            )
        }
        val selected = sit.closed.firstOrNull { it.id == sit.selectedId }
        if (selected != null) {
            publishExport(from, work)
            val file = withContext(Dispatchers.IO) { app.sits.sitFile(selected.id) }
                ?: error(LanguageText.text("ui.could.not.read.this.sit"))
            val radios = mapRadios(file.radios, from, to, work) {
                SitDiff.fromSitRadio(it, fleets, customNames, observerNotes, bookmarkedKeys, mineKeys)
            }
            return SitDiff.Side(
                name = selected.name,
                ram = false,
                radios = radios,
                path = file.operatorPath,
                floods = file.floods,
                gnss = file.gnss,
                swarms = file.swarms,
            )
        }
        val now = System.currentTimeMillis()
        val since = now - DebriefPrompt.WINDOW_MS
        val radios = mapRadios(app.devices.devices.value, from, to, work) {
            SitDiff.fromSighting(it, fleets, customNames, observerNotes, bookmarkedKeys, mineKeys)
        }
        return SitDiff.Side(
            name = LanguageText.text("ui.last.15.minutes"),
            ram = true,
            radios = radios,
            path = app.operatorPathCopy().filter { it.at >= since },
            floods = app.floodBursts().filter { it.at >= since },
            gnss = app.gnss.marks().filter { it.at >= since || it.endedAt >= since },
            swarms = app.remoteIdSwarm.bursts().filter { it.at >= since },
        )
    }

    private fun publishSitNotice() {
        val notice = app.sits.ui.value.notice ?: return
        _export.value = ExportUi(noticeTitle = "Sits", noticeMessage = notice)
        app.sits.consumeNotice()
    }

    fun updateFilter(transform: (FilterState) -> FilterState) {
        viewModelScope.launch {
            var nextOn = app.config.filter.arrivalsOnly
            app.config.update {
                val next = transform(it.filter)
                nextOn = next.arrivalsOnly
                it.copy(filter = next)
            }
            app.syncArrivals(nextOn)
        }
    }

    fun applyPreset(preset: FilterPreset) {
        viewModelScope.launch {
            app.config.update { it.copy(filter = preset.filter) }
            app.syncArrivals(preset.filter.arrivalsOnly)
        }
    }

    fun savePreset(name: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                val preset = FilterPreset(UUID.randomUUID().toString(), name, cfg.filter)
                cfg.copy(presets = cfg.presets + preset)
            }
        }
    }

    fun deletePreset(id: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                val removing = cfg.presets.firstOrNull { it.id == id }
                val hidden = if (removing?.isBuiltIn() == true) cfg.hiddenPresetIds + id else cfg.hiddenPresetIds
                cfg.copy(
                    presets = cfg.presets.filterNot { it.id == id },
                    hiddenPresetIds = hidden,
                )
            }
        }
    }

    fun upsertFleet(fleet: Fleet, after: (() -> Unit)? = null) {
        viewModelScope.launch {
            app.config.update { cfg ->
                val existing = cfg.fleets.indexOfFirst { it.id == fleet.id }
                val next = cfg.fleets.toMutableList()
                if (existing >= 0) next[existing] = fleet else next += fleet
                cfg.copy(fleets = next)
            }
            draft.value = null
            app.devices.refresh(
                app.config.fleets,
                app.config.settings.staleSec,
                policy = app.config.settings.detectionPolicy(),
                decaySec = app.config.settings.decaySec,
            )
            after?.invoke()
        }
    }

    fun deleteFleet(id: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(
                    fleets = cfg.fleets.filterNot { it.id == id },
                    watchlist = cfg.watchlist.filterNot { it.fleetId == id },
                    filter = cfg.filter.copy(
                        fleetIds = cfg.filter.fleetIds - id,
                        includeFleetIds = cfg.filter.includeFleetIds - id,
                    ),
                )
            }
            draft.value = null
            app.devices.refresh(
                app.config.fleets,
                app.config.settings.staleSec,
                policy = app.config.settings.detectionPolicy(),
                decaySec = app.config.settings.decaySec,
            )
        }
    }

    fun beginCreateFrom(device: Sighting) {
        draftFromCandidates = false
        draft.value = signatures.suggestFleet(device)
    }

    fun beginCreateFromCandidate(candidate: SignatureCandidate) {
        draftFromCandidates = true
        draft.value = SignatureCandidates.suggestFleet(candidate)
    }

    fun takeDraftFromCandidates(): Boolean {
        val hit = draftFromCandidates
        draftFromCandidates = false
        return hit
    }

    fun startSignatureCandidates() {
        if (_candidates.value.loading) return
        viewModelScope.launch {
            _candidates.value = CandidatesUi(
                loading = true,
                progress = 0f,
                message = LanguageText.text("ui.reading.log"),
            )
            yield()
            runCatching {
                val radios = app.logs.readRadios { copied, total ->
                    val fraction = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    publishCandidates(
                        fraction * 0.9f,
                        "Reading the log · ${copied / 1024} KB of ${total / 1024} KB",
                    )
                }
                publishCandidates(0.92f, LanguageText.text("ui.matching.catalog"))
                withContext(Dispatchers.Default) {
                    SignatureCandidates.analyze(radios, app.config.fleets)
                }
            }.onSuccess { report ->
                _candidates.value = CandidatesUi(report = report)
            }.onFailure { err ->
                _candidates.value = CandidatesUi(error = err.message ?: LanguageText.text("ui.could.not.read.log"))
            }
        }
    }

    /** Family id for the open save dialog. Null means the whole list. */
    private var candidateSaveId: String? = null
    private var candidateSaveReady: Boolean = false

    fun suggestedSignatureCandidateName(id: String?): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val stem = if (id == null) "fieldwatch-signature-candidates" else "fieldwatch-signature-candidate"
        return "$stem-$stamp.json"
    }

    fun shareSignatureCandidates(id: String?) {
        val report = candidateReportFor(id) ?: return
        viewModelScope.launch {
            runCatching {
                val json = signatureCandidateJson(report, id)
                val dir = File(app.cacheDir, "export").apply { mkdirs() }
                val file = File(dir, suggestedSignatureCandidateName(id))
                withContext(Dispatchers.IO) { file.writeText(json) }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                val subject = LanguageText.text("candidates.export.subject")
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    clipData = ClipData.newRawUri(subject, uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    share = intent,
                    shareTitle = LanguageText.text("candidates.export.subject"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.export"),
                    errorTitle = LanguageText.text("ui.could.not.export"),
                )
            }
        }
    }

    /** Call before the system save dialog. [id] null is the whole list. */
    fun armSignatureCandidateSave(id: String?) {
        candidateSaveId = id
        candidateSaveReady = true
    }

    fun saveSignatureCandidatesToUri(uri: Uri) {
        if (!candidateSaveReady) return
        val id = candidateSaveId
        candidateSaveReady = false
        val report = candidateReportFor(id)
        if (report == null) {
            _export.value = ExportUi(
                error = LanguageText.text("ui.could.not.export"),
                errorTitle = LanguageText.text("ui.could.not.export"),
            )
            return
        }
        viewModelScope.launch {
            runCatching {
                val json = signatureCandidateJson(report, id)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error(LanguageText.text("ui.could.not.write.location"))
                }
            }.onSuccess {
                _export.value = ExportUi(
                    noticeTitle = LanguageText.text("ui.saved.label"),
                    noticeMessage = LanguageText.text("ui.file.was.written.folder"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.export"),
                    errorTitle = LanguageText.text("ui.could.not.export"),
                )
            }
        }
    }

    private fun candidateReportFor(id: String?): CandidateReport? {
        val report = _candidates.value.report ?: return null
        if (report.families.isEmpty()) return null
        if (id != null && report.families.none { it.id == id }) return null
        return report
    }

    private suspend fun signatureCandidateJson(report: CandidateReport, id: String?): String =
        withContext(Dispatchers.Default) {
            CandidateExport.json(
                report = report,
                onlyId = id,
                appVersion = BuildConfig.VERSION_NAME,
                exportedAt = java.time.Instant.now().toString(),
            )
        }

    private suspend fun publishCandidates(progress: Float, message: String) {
        withContext(Dispatchers.Main.immediate) {
            val cur = _candidates.value
            if (!cur.loading) return@withContext
            _candidates.value = cur.copy(progress = progress.coerceIn(0f, 1f), message = message)
        }
        yield()
    }

    fun beginNewFleet() {
        draftFromCandidates = false
        draft.value = DefaultCatalog.newBlankFleet()
    }

    fun editFleet(fleet: Fleet) {
        draftFromCandidates = false
        draft.value = fleet
    }

    fun saveFleetKeepDraft(fleet: Fleet) {
        viewModelScope.launch {
            app.config.update { cfg ->
                val existing = cfg.fleets.indexOfFirst { it.id == fleet.id }
                val next = cfg.fleets.toMutableList()
                if (existing >= 0) next[existing] = fleet else next += fleet
                cfg.copy(fleets = next)
            }
            draft.value = fleet
        }
    }

    fun cancelDraft() {
        draft.value = null
    }

    private fun scanRestart(prev: AppSettings, next: AppSettings): Boolean =
        prev.intensity != next.intensity || prev.bleHearAdvertisement != next.bleHearAdvertisement

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val prev = app.config.settings
            app.config.update { cfg ->
                var nextSettings = transform(cfg.settings)
                if (app.gnssProfile.profile.value == null) {
                    nextSettings = nextSettings.copy(gnssMonitor = false)
                }
                cfg.copy(settings = nextSettings)
            }
            val next = app.config.settings
            app.logs.configure(next.logFormat, next.logRotateKb, next.loggingEnabled)
            if (prev.tagLocation != next.tagLocation) app.syncLocationUpdates()
            if (prev.gnssSettings() != next.gnssSettings() || prev.tagLocation != next.tagLocation) {
                app.syncGnss()
            }
            if (scanRestart(prev, next) && app.devices.stats.value.scanning) {
                app.startScanning()
            }
            if (prev.detectionPolicy() != next.detectionPolicy()) {
                app.devices.refresh(
                    app.config.fleets,
                    next.staleSec,
                    policy = next.detectionPolicy(),
                    decaySec = next.decaySec,
                )
            }
            if (next.alertVoice || next.gnssVoice || next.trustedVoice || next.cellVoice || next.swarmVoice || next.trackerVoice || next.anySensorAlert()) {
                app.alerter.prepareVoice()
            }
            if (prev.trackerShade != next.trackerShade) {
                app.syncTrackerShade(app.tracker.notice.value)
            }
            app.announceCell()
            if (layerAlertsChanged(prev, next)) {
                app.syncFlock(force = prev.flockLayer != next.flockLayer || prev.sensorLayer != next.sensorLayer)
            }
        }
    }

    fun setFlockLayer(on: Boolean) = setSensorList(SensorList.PLATES, on)

    fun setSensorLayer(on: Boolean) = setSensorList(SensorList.OTHER, on)

    fun updateFlockLayer() = updateSensorList(SensorList.PLATES)

    fun updateSensorLayer() = updateSensorList(SensorList.OTHER)

    fun confirmFlockDownload() = confirmSensorDownload(SensorList.PLATES)

    fun confirmSensorDownload() = confirmSensorDownload(SensorList.OTHER)

    fun dismissFlockDownload() = dismissSensorDownload(SensorList.PLATES)

    fun dismissSensorDownload() = dismissSensorDownload(SensorList.OTHER)

    private fun layerFlow(list: SensorList): MutableStateFlow<FlockLayerUi> =
        if (list == SensorList.PLATES) _flockLayer else _sensorLayer

    private fun setSensorList(list: SensorList, on: Boolean) {
        val flow = layerFlow(list)
        if (flow.value.busy) return
        if (!on) {
            flow.update { it.note(null) }
            updateSettings { if (list == SensorList.PLATES) it.copy(flockLayer = false) else it.copy(sensorLayer = false) }
            return
        }
        val saved = runCatching { FlockFiles.peek(app.filesDir, list) }.getOrNull()
        if (saved != null || flow.value.savedAt > 0L) {
            flow.update { it.note(null) }
            updateSettings { if (list == SensorList.PLATES) it.copy(flockLayer = true) else it.copy(sensorLayer = true) }
            return
        }
        if (!PlaceLookup.online(app)) {
            flow.update { it.note("settings.layer.needs.network") }
            return
        }
        flow.update { it.note(null, confirm = true) }
    }

    private fun updateSensorList(list: SensorList) {
        val flow = layerFlow(list)
        val enabled = if (list == SensorList.PLATES) app.config.settings.flockLayer else app.config.settings.sensorLayer
        if (flow.value.busy || !enabled) return
        viewModelScope.launch {
            try {
                if (!PlaceLookup.online(app)) {
                    flow.update { it.note("settings.layer.needs.network") }
                    return@launch
                }
                val header = withContext(Dispatchers.IO) { FlockFiles.peek(app.filesDir, list) }
                if (header != null && header.version < FlockFiles.FORMAT) {
                    flow.update { it.note(null, confirm = true, confirmUpdate = true) }
                    return@launch
                }
                when (val probe = withContext(Dispatchers.IO) { FlockFiles.probe(app.filesDir, list) }) {
                    FlockFiles.Probe.Same ->
                        flow.update { it.note("settings.layer.current") }
                    FlockFiles.Probe.Changed ->
                        flow.update { it.note(null, confirm = true, confirmUpdate = true) }
                    is FlockFiles.Probe.Failed ->
                        flow.update { it.fail(probe.reason, probe.code, keep = true) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                flow.update { it.fail(FlockFiles.failReason(error), keep = true) }
            }
        }
    }

    private fun confirmSensorDownload(list: SensorList) {
        val flow = layerFlow(list)
        if (flow.value.busy) return
        flow.update {
            it.note(null).copy(busy = true, percent = 0, processing = false)
        }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    FlockFiles.download(app.filesDir, list) { pct ->
                        flow.update { row ->
                            if (pct >= 100) row.copy(processing = true) else row.copy(percent = pct)
                        }
                    }
                }
                when (result) {
                    is FlockFiles.Fetch.Saved -> {
                        val newestMs = withContext(Dispatchers.IO) {
                            (FlockFiles.peek(app.filesDir, list)?.newestEditedSec ?: 0L) * 1000L
                        }
                        flow.update {
                            it.note(null).copy(
                                busy = false,
                                processing = false,
                                percent = 100,
                                savedAt = result.savedAt,
                                fullList = true,
                                dated = true,
                                newestEditedMs = newestMs,
                            )
                        }
                        val already = if (list == SensorList.PLATES) {
                            app.config.settings.flockLayer
                        } else {
                            app.config.settings.sensorLayer
                        }
                        if (already) app.syncFlock(force = true)
                        else updateSettings {
                            if (list == SensorList.PLATES) it.copy(flockLayer = true) else it.copy(sensorLayer = true)
                        }
                    }
                    FlockFiles.Fetch.Current -> {
                        val had = runCatching { FlockFiles.peek(app.filesDir, list) != null }.getOrDefault(false)
                        flow.update {
                            it.note(if (had) "settings.layer.current" else "settings.layer.failed.first")
                                .copy(busy = false, processing = false)
                        }
                    }
                    is FlockFiles.Fetch.Failed -> sensorDownloadFailed(list, result.reason, result.code)
                }
            } catch (e: CancellationException) {
                flow.update { it.copy(busy = false, processing = false) }
                throw e
            } catch (error: Exception) {
                sensorDownloadFailed(list, FlockFiles.failReason(error), 0)
            }
        }
    }

    /** A failed download names the reason and leaves the row usable. A saved copy stays. */
    private fun sensorDownloadFailed(list: SensorList, reason: FlockFiles.Reason, code: Int) {
        val had = runCatching { FlockFiles.peek(app.filesDir, list) != null }.getOrDefault(false)
        layerFlow(list).update {
            it.fail(reason, code, keep = had).copy(busy = false, processing = false)
        }
    }

    private fun FlockLayerUi.note(
        key: String?,
        code: String = "",
        keep: Boolean = false,
        confirm: Boolean = false,
        confirmUpdate: Boolean = false,
    ) = copy(
        noticeKey = key,
        noticeCode = code,
        noticeKeep = keep,
        confirm = confirm,
        confirmUpdate = confirmUpdate,
    )

    private fun FlockLayerUi.fail(reason: FlockFiles.Reason, code: Int = 0, keep: Boolean) = note(
        layerFailKey(reason, code),
        code = if (reason == FlockFiles.Reason.SERVER && code > 0) code.toString() else "",
        keep = keep,
    )

    private fun layerFailKey(reason: FlockFiles.Reason, code: Int): String = when (reason) {
        FlockFiles.Reason.REACH -> "settings.layer.failed.reach"
        FlockFiles.Reason.TRUST -> "settings.layer.failed.trust"
        FlockFiles.Reason.SERVER ->
            if (code > 0) "settings.layer.failed.server.code" else "settings.layer.failed.server"
        FlockFiles.Reason.SPACE -> "settings.layer.failed.space"
        FlockFiles.Reason.LARGE -> "settings.layer.failed.large"
        FlockFiles.Reason.EMPTY -> "settings.layer.failed.empty"
        FlockFiles.Reason.READ -> "settings.layer.failed.read"
        FlockFiles.Reason.SAVE -> "settings.layer.failed.save"
        FlockFiles.Reason.OTHER -> "settings.layer.failed.first"
    }

    private fun dismissSensorDownload(list: SensorList) {
        layerFlow(list).update { it.copy(confirm = false) }
    }

    private fun layerAlertsChanged(prev: AppSettings, next: AppSettings): Boolean {
        return prev.flockLayer != next.flockLayer ||
            prev.sensorLayer != next.sensorLayer ||
            prev.flockAlert != next.flockAlert ||
            prev.speedAlert != next.speedAlert ||
            prev.redAlert != next.redAlert ||
            prev.gunshotAlert != next.gunshotAlert ||
            prev.cameraAlert != next.cameraAlert
    }

    /** New install tag. A typed callsign stays. Blank keeps meaning Fieldwatch- plus the tag. */
    fun regenerateTakTag() {
        viewModelScope.launch {
            val cur = app.config.config.value
            val oldTag = cur.takInstallTag
            val settings = cur.settings
            if (settings.takEnabled && !settings.demoMode) {
                app.tak.retireTag(
                    oldTag,
                    TakInstall.callsign(settings.takCallsign, oldTag),
                    settings,
                )
            }
            var next = TakInstall.newTag()
            if (next == TakInstall.clean(oldTag)) next = TakInstall.newTag()
            app.config.update { cfg -> cfg.copy(takInstallTag = next) }
        }
    }

    fun toggleWatchDevice(device: Sighting) {
        viewModelScope.launch {
            app.config.update { cfg ->
                val names = device.fleetIds.mapNotNull { id -> cfg.fleets.firstOrNull { it.id == id }?.name }
                cfg.copy(
                    watchlist = RadioBookmarks.toggleAlert(
                        cfg.watchlist,
                        device.key,
                        RadioBookmarks.suggestLabel(device, names),
                    ),
                )
            }
        }
    }

    fun saveRadioName(device: Sighting, name: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.upsertName(cfg.watchlist, device.key, name))
            }
        }
    }

    fun setRadioAlert(id: String, on: Boolean) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setAlert(cfg.watchlist, id, on))
            }
        }
    }

    fun isMine(deviceKey: String): Boolean =
        app.config.watchlist.any { it.deviceKey == deviceKey && it.mine }

    fun isMute(deviceKey: String): Boolean =
        app.config.watchlist.any { it.deviceKey == deviceKey && it.mute }

    fun isQuiet(deviceKey: String): Boolean =
        app.config.watchlist.any { it.deviceKey == deviceKey && it.alertOnGone }

    /** Place lines for this radio. Empty when Places is off or the address cannot be kept. */
    fun placeLines(device: Sighting, streets: Map<String, String> = emptyMap()): List<String> {
        val settings = app.config.settings
        if (!settings.placeWatch) return emptyList()
        val named = if (settings.demoMode || !settings.onlineLookup) emptyMap() else streets
        return app.places.linesFor(
            device,
            app.config.fleets,
            RadioBookmarks.mineKeys(app.config.watchlist),
            System.currentTimeMillis(),
            demo = settings.demoMode,
            streets = named,
        )
    }

    /** Fill street names for this radio's places when Online place names is on. */
    fun refreshPlaceStreets(device: Sighting) {
        viewModelScope.launch { streetsForDevice(device) }
    }

    fun aircraftRows(): StateFlow<List<AircraftHistory.Record>> = app.aircraft.records

    fun showAircraft(id: String) {
        _aircraftOpen.value = id
    }

    /** Street names for Remote ID passes. Coordinates stay on the pass when a street is not ready. */
    fun refreshAircraftStreets() {
        viewModelScope.launch {
            val settings = app.config.settings
            if (!settings.onlineLookup || settings.demoMode) return@launch
            val points = app.aircraft.records.value.flatMap { record ->
                record.passes.mapNotNull { pass ->
                    val lat = pass.lat ?: return@mapNotNull null
                    val lon = pass.lon ?: return@mapNotNull null
                    lat to lon
                }
            }
            if (points.isEmpty()) return@launch
            val missing = points.filter { (lat, lon) -> Geo.cellKey(lat, lon) !in _placeStreets.value }
            if (missing.isEmpty()) return@launch
            val found = PlaceLookup.namesAt(app, missing)
            if (found.isNotEmpty()) _placeStreets.update { it + found }
        }
    }

    /** Map pictures for one aircraft. Privacy mode keeps the picture. Tiles wait on Online place names. */
    fun refreshAircraftPath(record: AircraftHistory.Record) {
        val gen = ++aircraftPathGen
        viewModelScope.launch(Dispatchers.Default) {
            val settings = app.config.settings
            val pictures = AircraftHistory.pictures(record.passes)
            val offline = chosenFile()
            if ((offline == null && !settings.onlineLookup) || pictures.isEmpty()) {
                if (gen == aircraftPathGen) _aircraftMapTiles.value = emptyList()
                return@launch
            }
            if (offline?.missing == true) {
                noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
                if (gen == aircraftPathGen) _aircraftMapTiles.value = emptyList()
                return@launch
            }
            val layers = drawnOverlays(offline, settings.mapOverlays)
            val loaded = pictures.map { picture ->
                val samples = picture.model.frameSamples.ifEmpty {
                    picture.model.craft.flatMap { it.samples }
                }
                val batch = runCatching {
                    PathTiles.load(
                        app, samples,
                        onlineLookup = settings.onlineLookup,
                        basemap = settings.mapBasemap,
                        mapKey = if (offline == null) keyFor(settings.mapBasemap) else null,
                        overlays = layers,
                        offline = offline,
                    )
                }.getOrDefault(PathTiles.Batch())
                if (offline != null) noteFileTrouble(offline, batch) else noteMapTiles(settings.mapBasemap, batch.problem)
                AircraftMapTiles(
                    tiles = if (batch.zoomIn || batch.uncovered || batch.unreadable) emptyList() else batch.tiles,
                    zoomIn = batch.zoomIn,
                    uncovered = batch.uncovered,
                )
            }
            if (gen == aircraftPathGen) _aircraftMapTiles.value = loaded
        }
    }

    /** Place records for Reports. Empty when Places is off, so the page does not list a hidden file. */
    fun placeRecords(): List<PlaceMemory.Record> {
        if (!app.config.settings.placeWatch) return emptyList()
        return app.places.snapshot()
    }

    /**
     * Street names for the places report. The geocoder names up to eight stops per pass.
     * Coordinates stay on the row when a street is not ready.
     */
    fun refreshPlaceReportStreets() {
        viewModelScope.launch {
            val settings = app.config.settings
            if (!settings.placeWatch || !settings.onlineLookup || settings.demoMode) return@launch
            val now = System.currentTimeMillis()
            val points = placeLookupFixes(app.places.snapshot(), now).map { it.lat to it.lon }
            if (points.isEmpty()) return@launch
            val missing = points.filter { (lat, lon) -> Geo.cellKey(lat, lon) !in _placeStreets.value }
            if (missing.isEmpty()) return@launch
            val found = PlaceLookup.namesAt(app, missing)
            if (found.isNotEmpty()) _placeStreets.update { it + found }
        }
    }

    private suspend fun streetsForDevice(device: Sighting): Map<String, String> {
        val settings = app.config.settings
        if (!settings.placeWatch || !settings.onlineLookup || settings.demoMode) return emptyMap()
        val points = app.places.placePoints(
            device,
            app.config.fleets,
            RadioBookmarks.mineKeys(app.config.watchlist),
            System.currentTimeMillis(),
        )
        if (points.isEmpty()) return _placeStreets.value
        val missing = points.filter { (lat, lon) -> Geo.cellKey(lat, lon) !in _placeStreets.value }
        if (missing.isEmpty()) return _placeStreets.value
        val found = PlaceLookup.namesAt(app, missing)
        if (found.isNotEmpty()) _placeStreets.update { it + found }
        return _placeStreets.value
    }

    private fun placeLookupFixes(records: List<PlaceMemory.Record>, now: Long): List<PlaceLookup.Fix> {
        val out = ArrayList<PlaceLookup.Fix>()
        val ranked = records.sortedByDescending { PlaceMemory.placeCount(it, now) }
        for (record in ranked) {
            val places = PlaceMemory.placesInWindow(record, now)
            if (places.size < PlaceMemory.MIN_PLACES) continue
            for (place in places) {
                out += PlaceLookup.Fix("Place", place.lat, place.lon, namedOnly = true)
            }
        }
        return out
    }

    fun setRadioMine(device: Sighting, on: Boolean) {
        viewModelScope.launch {
            val suggest = RadioBookmarks.suggestLabel(device, device.fleetIds.map { fleetName(it) })
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setMine(cfg.watchlist, device.key, on, suggest))
            }
        }
    }

    fun setNamedRadioMine(id: String, on: Boolean) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setMineOnRow(cfg.watchlist, id, on))
            }
        }
    }

    fun setRadioMute(device: Sighting, on: Boolean) {
        viewModelScope.launch {
            val suggest = RadioBookmarks.suggestLabel(device, device.fleetIds.map { fleetName(it) })
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setMute(cfg.watchlist, device.key, on, suggest))
            }
        }
    }

    fun setNamedRadioMute(id: String, on: Boolean) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setMuteOnRow(cfg.watchlist, id, on))
            }
        }
    }

    fun setRadioQuiet(device: Sighting, on: Boolean) {
        viewModelScope.launch {
            val suggest = RadioBookmarks.suggestLabel(device, device.fleetIds.map { fleetName(it) })
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setQuiet(cfg.watchlist, device.key, on, suggest))
            }
        }
    }

    fun setNamedRadioQuiet(id: String, on: Boolean) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.setQuietOnRow(cfg.watchlist, id, on))
            }
        }
    }

    fun renameRadioBookmark(id: String, name: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.rename(cfg.watchlist, id, name))
            }
        }
    }

    fun updateNamedRadio(id: String, name: String, notes: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.updateNamedRadio(cfg.watchlist, id, name, notes))
            }
        }
    }

    fun removeRadioBookmark(id: String) {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.remove(cfg.watchlist, id))
            }
        }
    }

    fun clearRadioBookmarks() {
        viewModelScope.launch {
            app.config.update { cfg ->
                cfg.copy(watchlist = RadioBookmarks.withoutRadios(cfg.watchlist))
            }
        }
    }

    fun watchLabelFor(deviceKey: String): String? =
        app.config.watchlist.firstOrNull { it.deviceKey == deviceKey }?.label?.trim()?.takeIf { it.isNotEmpty() }

    fun watchObserverNoteFor(deviceKey: String): String? =
        app.config.watchlist.firstOrNull { it.deviceKey == deviceKey }?.observerNotes?.trim()?.takeIf { it.isNotEmpty() }

    fun saveRadioNotes(device: Sighting, notes: String) {
        viewModelScope.launch {
            val suggest = RadioBookmarks.suggestLabel(device, device.fleetIds.map { fleetName(it) })
            app.config.update { cfg ->
                cfg.copy(
                    watchlist = RadioBookmarks.upsertNotes(cfg.watchlist, device.key, notes, suggest),
                )
            }
        }
    }

    fun toggleWatchFleet(fleet: Fleet) {
        viewModelScope.launch {
            app.config.update { cfg ->
                val exists = cfg.watchlist.any { it.fleetId == fleet.id }
                val next = if (exists) {
                    cfg.watchlist.filterNot { it.fleetId == fleet.id }
                } else {
                    cfg.watchlist + WatchTarget(
                        id = UUID.randomUUID().toString(),
                        fleetId = fleet.id,
                        label = fleet.name,
                    )
                }
                cfg.copy(watchlist = next)
            }
        }
    }

    fun restoreDefaults() {
        viewModelScope.launch {
            app.config.restoreDefaults()
            app.syncFlock()
            app.syncLocationUpdates()
            app.syncArrivals(false)
            app.devices.refresh(
                app.config.fleets,
                app.config.settings.staleSec,
                policy = app.config.settings.detectionPolicy(),
                decaySec = app.config.settings.decaySec,
            )
        }
    }

    fun suggestedSignaturesName(): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date())
        return "fieldwatch-signatures-$stamp.rsi"
    }

    private fun signaturePackJson(): String {
        val cfg = app.config.config.value
        return SignatureExchange.encode(
            SignatureExchange.exportPack(
                fleets = cfg.fleets,
                catalogVersion = cfg.version,
                appVersion = BuildConfig.VERSION_NAME,
                exportedAt = java.time.Instant.now().toString(),
            ),
        )
    }

    fun startSignatureShare() {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.Default) { signaturePackJson() }
                val dir = File(app.cacheDir, "signatures").apply { mkdirs() }
                val file = File(dir, suggestedSignaturesName())
                withContext(Dispatchers.IO) { file.writeText(json) }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    clipData = ClipData.newRawUri("signatures", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, LanguageText.text("ui.fieldwatch.signatures"))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(share = intent, shareTitle = LanguageText.text("ui.fieldwatch.signatures"))
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.export.signatures"),
                    errorTitle = LanguageText.text("ui.could.not.export.signatures"),
                )
            }
        }
    }

    fun saveSignaturesToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.Default) { signaturePackJson() }
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error(LanguageText.text("ui.could.not.write.location"))
                }
            }.onSuccess {
                _export.value = ExportUi(
                    noticeTitle = LanguageText.text("ui.signatures.saved"),
                    noticeMessage = LanguageText.text("ui.pack.was.written.folder"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.save.signatures"),
                    errorTitle = LanguageText.text("ui.could.not.save.signatures"),
                )
            }
        }
    }

    fun updateStockCatalogFromGitHub() {
        if (_export.value.active) return
        viewModelScope.launch {
            if (!PlaceLookup.online(app)) {
                _export.value = ExportUi(
                    errorTitle = LanguageText.text("ui.no.internet"),
                    error = LanguageText.text("ui.no.internet.use.import"),
                )
                return@launch
            }
            _export.value = ExportUi(
                active = true,
                spinner = true,
                message = LanguageText.text("ui.updating.stock.catalog"),
            )
            try {
                val fetched = withContext(Dispatchers.IO) {
                    CatalogRemote.fetch(userAgent = "Fieldwatch/${BuildConfig.VERSION_NAME}")
                }
                if (fetched is CatalogRemote.Fetch.Failed) {
                    _export.value = catalogFetchFailure(fetched)
                    return@launch
                }
                val parsed = try {
                    SignatureExchange.parsePack((fetched as CatalogRemote.Fetch.Ok).text)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: CatalogNeedsNewerApp) {
                    showCatalogNeedsApp()
                    return@launch
                } catch (_: Exception) {
                    showImportProblem(
                        "ui.could.not.import.catalog",
                        LanguageText.text("catalog.failed.read"),
                        kept = true,
                    )
                    return@launch
                }
                val result = app.config.overlayStockCatalog(parsed.pack)
                    .copy(skippedDecode = parsed.skippedDecode)
                if (result.error != null) {
                    showImportProblem("ui.could.not.import.catalog", result.error, kept = true)
                    return@launch
                }
                if (!result.alreadyLatest) refreshDevicesAfterImport()
                _export.value = if (result.alreadyLatest) {
                    ExportUi(
                        noticeTitle = LanguageText.text("ui.already.latest.catalog"),
                        noticeMessage = newerNote(
                            parsed.newer,
                            "Already on catalog ${result.catalogVersion}. Nothing to update.",
                        ),
                    )
                } else {
                    val bits = mutableListOf<String>()
                    if (result.updated > 0) bits += "updated ${result.updated}"
                    if (result.added > 0) bits += "added ${result.added}"
                    val change = if (bits.isEmpty()) LanguageText.text("ui.no.stock.rows.changed")
                    else bits.joinToString(" · ").replaceFirstChar { it.uppercase() } + "."
                    val skip = result.skippedDecode > 0
                    ExportUi(
                        noticeTitle = LanguageText.text("ui.catalog.updated"),
                        noticeMessage = newerNote(
                            parsed.newer,
                            "Stock catalog is now ${result.catalogVersion}. $change " +
                                LanguageText.text("ui.bookmarks.settings.were.not"),
                        ),
                        followUpTitle = if (skip) LanguageText.text("ui.signature.decoding.skipped") else null,
                        followUpMessage = if (skip) {
                            (LanguageText.text("ui.some.signature.field.maps") + " ") +
                                LanguageText.text("ui.signatures.still.match.install")
                        } else {
                            null
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showImportProblem(
                    "ui.could.not.import.catalog",
                    LanguageText.text("import.failed.save"),
                    kept = false,
                )
            }
        }
    }

    fun checkForAppUpdate() {
        if (appUpdateJob?.isActive == true) return
        val token = ++appUpdateToken
        appUpdateJob = viewModelScope.launch {
            _appUpdate.value = AppUpdatePrompt.Checking
            val prompt = try {
                lookForAppUpdate(fromSettings = true) ?: AppUpdatePrompt.Unreachable
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AppUpdatePrompt.Unreachable
            }
            if (token != appUpdateToken) return@launch
            if (_appUpdate.value !is AppUpdatePrompt.Checking) return@launch
            if (prompt is AppUpdatePrompt.Offer) offeredUpdate = prompt.note
            _appUpdate.value = prompt
        }
    }

    fun installOfferedUpdate() {
        val note = (_appUpdate.value as? AppUpdatePrompt.Offer)?.note ?: offeredUpdate ?: return
        if (_appUpdate.value is AppUpdatePrompt.Downloading) return
        offeredUpdate = note
        val token = ++appUpdateToken
        appUpdateJob = viewModelScope.launch {
            val cached = try {
                withContext(Dispatchers.IO) {
                    downloadedApk?.takeIf {
                        AppUpdateInstall.trusted(app, it, note.versionCode, note.versionName)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (token != appUpdateToken) return@launch
            if (cached != null) {
                presentDownloadedUpdate(cached)
                return@launch
            }
            _appUpdate.value = AppUpdatePrompt.Downloading
            val file = try {
                withContext(Dispatchers.IO) {
                    val got = AppUpdateClient.downloadApk(
                        app.cacheDir,
                        userAgent = updateUserAgent(),
                    ) { token == appUpdateToken }
                    if (token != appUpdateToken) return@withContext null
                    if (got == null || !AppUpdateInstall.trusted(app, got, note.versionCode, note.versionName)) {
                        got?.delete()
                        null
                    } else {
                        got
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (token != appUpdateToken) return@launch
            if (file == null) {
                _appUpdate.value = AppUpdatePrompt.Failed
                return@launch
            }
            presentDownloadedUpdate(file)
        }
    }

    private fun presentDownloadedUpdate(file: File) {
        downloadedApk = file
        if (!AppUpdateInstall.allowed(app)) {
            _appUpdate.value = AppUpdatePrompt.Allow
            return
        }
        _appUpdateIntent.value = AppUpdateInstall.viewIntent(app, file)
        _appUpdate.value = null
    }

    fun laterAppUpdate() {
        val code = (_appUpdate.value as? AppUpdatePrompt.Offer)?.note?.versionCode ?: offeredUpdate?.versionCode
        appUpdateToken++
        appUpdateJob?.cancel()
        appUpdateJob = null
        offeredUpdate = null
        _appUpdate.value = null
        if (code != null) {
            viewModelScope.launch(Dispatchers.IO) { AppUpdateSkip.write(app.filesDir, code) }
        }
    }

    fun dismissAppUpdate() {
        when (_appUpdate.value) {
            is AppUpdatePrompt.Offer -> laterAppUpdate()
            is AppUpdatePrompt.Checking, is AppUpdatePrompt.Downloading -> {
                appUpdateToken++
                appUpdateJob?.cancel()
                appUpdateJob = null
                _appUpdate.value = null
            }
            else -> _appUpdate.value = null
        }
    }

    fun openUnknownInstallSettings() {
        if (_appUpdate.value !is AppUpdatePrompt.Allow) return
        _appUpdateIntent.value = AppUpdateInstall.settingsIntent(app)
    }

    /** After the unknown-apps screen, the notes come back so Update now can be tapped again. */
    fun onAppUpdateResume() {
        val note = offeredUpdate ?: return
        if (_appUpdate.value !is AppUpdatePrompt.Allow) return
        if (AppUpdateInstall.allowed(app)) _appUpdate.value = AppUpdatePrompt.Offer(note)
    }

    fun consumeAppUpdateIntent() {
        _appUpdateIntent.value = null
    }

    fun appUpdateIntentFailed() {
        _appUpdateIntent.value = null
        _appUpdate.value = AppUpdatePrompt.Failed
    }

    private suspend fun lookForAppUpdate(fromSettings: Boolean): AppUpdatePrompt? = withContext(Dispatchers.IO) {
        appUpdateLock.withLock {
            if (!PlaceLookup.online(app)) {
                return@withLock if (fromSettings) AppUpdatePrompt.Unreachable else null
            }
            val text = AppUpdateClient.fetchNote(userAgent = updateUserAgent())
            val note = text?.let(AppUpdate::parse)
            if (note == null) return@withLock if (fromSettings) AppUpdatePrompt.Unreachable else null
            val skipped = if (fromSettings) null else AppUpdateSkip.read(app.filesDir)
            when (val decision = AppUpdate.decide(BuildConfig.VERSION_CODE, note, skipped)) {
                is AppUpdateDecision.Newer -> AppUpdatePrompt.Offer(decision.note)
                AppUpdateDecision.Quiet -> if (fromSettings) AppUpdatePrompt.Current(note.versionName) else null
            }
        }
    }

    private fun updateUserAgent(): String = "Fieldwatch/${BuildConfig.VERSION_NAME}"

    private fun newerNote(newer: Boolean, message: String): String {
        if (!newer) return message
        val note = "This file is newer than this app. Signatures this app understands were kept."
        return if (message.isBlank()) note else "$message $note"
    }

    fun importSignaturesFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    val text = readImportText(uri, ImportFiles.SIGNATURE_MAX)
                    val parsed = SignatureExchange.parsePack(text)
                    val result = app.config.importFleets(parsed.pack.fleets)
                    if (result.error != null) error(result.error)
                    newerNote(parsed.newer, result.summary())
                }
                refreshDevicesAfterImport()
                _export.value = ExportUi(
                    noticeTitle = LanguageText.text("ui.signatures.imported"),
                    noticeMessage = summary,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: CatalogNeedsNewerApp) {
                showCatalogNeedsApp()
            } catch (e: ImportFileException) {
                showImportProblem("ui.could.not.import.signatures", LanguageText.text(e.key), kept = true)
            } catch (e: IllegalArgumentException) {
                showImportProblem(
                    "ui.could.not.import.signatures",
                    e.message ?: LanguageText.text("ui.could.not.import.signatures"),
                    kept = true,
                )
            } catch (e: IllegalStateException) {
                showImportProblem(
                    "ui.could.not.import.signatures",
                    e.message ?: LanguageText.text("ui.could.not.import.signatures"),
                    kept = true,
                )
            } catch (_: Exception) {
                showImportProblem(
                    "ui.could.not.import.signatures",
                    LanguageText.text("import.failed.save"),
                    kept = false,
                )
            }
        }
    }

    fun suggestedSettingsName(): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date())
        return "fieldwatch-settings-$stamp.json"
    }

    private fun settingsPackJson(): String {
        val cfg = app.config.config.value
        return SettingsExchange.encode(
            SettingsExchange.pack(
                settings = AlertFeed.forExport(cfg.settings),
                filter = cfg.filter,
                presets = cfg.presets,
                watchlist = cfg.watchlist,
                hiddenPresetIds = cfg.hiddenPresetIds,
                appVersion = BuildConfig.VERSION_NAME,
                exportedAt = java.time.Instant.now().toString(),
            ),
        )
    }

    fun startSettingsShare() {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.Default) { settingsPackJson() }
                val dir = File(app.cacheDir, "settings").apply { mkdirs() }
                val file = File(dir, suggestedSettingsName())
                withContext(Dispatchers.IO) { file.writeText(json) }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    clipData = ClipData.newRawUri("settings", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, LanguageText.text("ui.fieldwatch.settings"))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(share = intent, shareTitle = LanguageText.text("ui.fieldwatch.settings"))
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.export.settings"),
                    errorTitle = LanguageText.text("ui.could.not.export.settings"),
                )
            }
        }
    }

    fun saveSettingsToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.Default) { settingsPackJson() }
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error(LanguageText.text("ui.could.not.write.location"))
                }
            }.onSuccess {
                _export.value = ExportUi(
                    noticeTitle = LanguageText.text("ui.settings.saved"),
                    noticeMessage = LanguageText.text("ui.pack.was.written.folder.2"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageText.text("ui.could.not.save.settings"),
                    errorTitle = LanguageText.text("ui.could.not.save.settings"),
                )
            }
        }
    }

    fun importSettingsFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) { readImportText(uri, ImportFiles.SETTINGS_MAX) }
                val pack = SettingsExchange.parse(text)
                val warning = SettingsExchange.takImportWarning(app.config.settings, pack.settings)
                if (warning != null) {
                    _pendingSettingsImport.value = PendingSettingsImport(pack, warning)
                } else {
                    finishSettingsImport(pack)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: CatalogNeedsNewerApp) {
                showCatalogNeedsApp()
            } catch (e: ImportFileException) {
                showImportProblem("ui.could.not.import.settings", LanguageText.text(e.key), kept = true)
            } catch (e: IllegalArgumentException) {
                showImportProblem(
                    "ui.could.not.import.settings",
                    e.message ?: LanguageText.text("ui.could.not.import.settings"),
                    kept = true,
                )
            } catch (e: IllegalStateException) {
                showImportProblem(
                    "ui.could.not.import.settings",
                    e.message ?: LanguageText.text("ui.could.not.import.settings"),
                    kept = true,
                )
            } catch (_: Exception) {
                showImportProblem(
                    "ui.could.not.import.settings",
                    LanguageText.text("import.failed.save"),
                    kept = false,
                )
            }
        }
    }

    fun confirmPendingSettingsImport() {
        val pending = _pendingSettingsImport.value ?: return
        _pendingSettingsImport.value = null
        viewModelScope.launch {
            try {
                finishSettingsImport(pending.pack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                showImportProblem(
                    "ui.could.not.import.settings",
                    e.message ?: LanguageText.text("ui.could.not.import.settings"),
                    kept = true,
                )
            } catch (_: Exception) {
                showImportProblem(
                    "ui.could.not.import.settings",
                    LanguageText.text("import.failed.save"),
                    kept = false,
                )
            }
        }
    }

    fun dismissPendingSettingsImport() {
        _pendingSettingsImport.value = null
    }

    fun chooseLanguage(choice: String) {
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                app.language.choose(choice, java.util.Locale.getDefault())
            }
            publishLanguage(snap)
        }
    }

    fun importLanguageFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    readImportBytes(uri, LanguagePack.MAX_BYTES)
                }
                when (val parsed = LanguagePack.parse(bytes)) {
                    is LanguageParse.Reject ->
                        _language.value = _language.value.copy(pending = null, errorKey = parsed.messageKey)
                    is LanguageParse.Ok ->
                        _language.value = _language.value.copy(pending = parsed.preview, errorKey = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportFileException) {
                _language.value = _language.value.copy(pending = null, errorKey = e.key)
            } catch (_: Exception) {
                _language.value = _language.value.copy(pending = null, errorKey = "ui.could.not.read.file")
            }
        }
    }

    fun confirmLanguageImport() {
        val pending = _language.value.pending ?: return
        viewModelScope.launch {
            try {
                val snap = withContext(Dispatchers.IO) {
                    app.language.confirm(pending, java.util.Locale.getDefault())
                }
                publishLanguage(snap)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _language.value = _language.value.copy(pending = null, errorKey = "import.failed.save")
            }
        }
    }

    fun cancelLanguageImport() {
        _language.value = _language.value.copy(pending = null)
    }

    fun startLanguageReportShare() {
        val pending = _language.value.pending ?: return
        viewModelScope.launch {
            runCatching {
                val text = withContext(Dispatchers.Default) {
                    LanguagePack.report(pending, BuildConfig.VERSION_NAME)
                }
                val dir = java.io.File(app.cacheDir, "language").apply { mkdirs() }
                val file = java.io.File(dir, LanguageReportCopy.FILE)
                withContext(Dispatchers.IO) { file.writeText(text) }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    clipData = ClipData.newRawUri("language-report", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, LanguageReportCopy.SHARE)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(share = intent, shareTitle = LanguageReportCopy.SHARE)
            }.onFailure {
                _language.value = _language.value.copy(errorKey = "language.report.failed")
            }
        }
    }

    fun dismissLanguageError() {
        _language.value = _language.value.copy(errorKey = null)
    }

    fun removeLanguagePack() {
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                app.language.remove(java.util.Locale.getDefault())
            }
            publishLanguage(snap)
        }
    }

    fun dismissLanguageDoor() {
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                app.language.dismissDoor(java.util.Locale.getDefault())
            }
            publishLanguage(snap, _language.value.pending, _language.value.errorKey)
        }
    }

    fun dismissLanguageAi() {
        val tag = _language.value.snap.activeTag ?: return
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                app.language.markAiSeen(tag, java.util.Locale.getDefault())
            }
            publishLanguage(snap, _language.value.pending, _language.value.errorKey)
        }
    }

    fun startLanguageTemplateShare() {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.Default) {
                    LanguagePack.template(BuildConfig.VERSION_NAME)
                }
                val dir = java.io.File(app.cacheDir, "language").apply { mkdirs() }
                val file = java.io.File(dir, "fieldwatch-language-en.json")
                withContext(Dispatchers.IO) { file.writeText(json) }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    clipData = ClipData.newRawUri("language", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, LanguageExportCopy.SHARE)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(share = intent, shareTitle = LanguageExportCopy.SHARE)
            }.onFailure { err ->
                _export.value = ExportUi(
                    error = err.message ?: LanguageExportCopy.FAILED,
                    errorTitle = LanguageExportCopy.FAILED,
                )
            }
        }
    }

    private fun publishLanguage(
        snap: app.fieldwatch.data.LanguageSnapshot,
        pending: app.fieldwatch.domain.LanguagePreview? = null,
        errorKey: String? = null,
    ) {
        LanguageText.apply(snap.overlay, snap.activeTag)
        _language.value = LanguageUiState(snap, pending, errorKey)
    }

    private fun readImportBytes(uri: Uri, maxBytes: Int): ByteArray {
        try {
            val stream = app.contentResolver.openInputStream(uri)
                ?: throw ImportFileException("ui.could.not.read.file")
            return stream.use { ImportFiles.read(it, maxBytes) }
        } catch (e: ImportFileException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw ImportFileException("ui.could.not.read.file")
        }
    }

    private fun readImportText(uri: Uri, maxBytes: Int): String =
        readImportBytes(uri, maxBytes).toString(Charsets.UTF_8)

    /** The pack named a class, a rule, or a radio this app does not know. Nothing was saved. */
    private fun showCatalogNeedsApp() {
        _export.value = ExportUi(
            errorTitle = LanguageText.text("catalog.needs.app.title"),
            error = LanguageText.text("catalog.needs.app.body").trim() +
                " " + LanguageText.text("import.failed.kept"),
            updateApp = true,
        )
    }

    /** Closes the catalog notice and opens the app-update check. */
    fun updateAppFromCatalogNotice() {
        consumeExportNotice()
        checkForAppUpdate()
    }

    /** A failed import names the reason. [kept] adds that this phone was not changed. */
    private fun showImportProblem(titleKey: String, body: String, kept: Boolean) {
        val text = if (kept) body.trim() + " " + LanguageText.text("import.failed.kept") else body
        _export.value = ExportUi(
            errorTitle = LanguageText.text(titleKey),
            error = text,
        )
    }

    private fun catalogFetchFailure(failed: CatalogRemote.Fetch.Failed): ExportUi {
        val reason = failed.reason
        val code = failed.code
        val titleKey = if (reason == CatalogRemote.Reason.REACH) {
            "ui.could.not.reach.github"
        } else {
            "ui.could.not.import.catalog"
        }
        val bodyKey = when (reason) {
            CatalogRemote.Reason.REACH -> "ui.could.not.reach.catalog"
            CatalogRemote.Reason.TRUST -> "settings.layer.failed.trust"
            CatalogRemote.Reason.SERVER ->
                if (code > 0) "catalog.failed.server.code" else "catalog.failed.server"
            CatalogRemote.Reason.LARGE -> "language.err.large"
            CatalogRemote.Reason.EMPTY -> "catalog.failed.empty"
            CatalogRemote.Reason.OTHER -> "ui.could.not.import.catalog.2"
        }
        val body = if (reason == CatalogRemote.Reason.SERVER && code > 0) {
            LanguageText.text(bodyKey, mapOf("code" to code.toString()))
        } else {
            LanguageText.text(bodyKey)
        }
        val text = body.trim() + " " + LanguageText.text("import.failed.kept")
        return ExportUi(errorTitle = LanguageText.text(titleKey), error = text)
    }

    /** The pack is already saved. A refresh failure must not look like a bad file. */
    private suspend fun refreshDevicesAfterImport() {
        try {
            app.devices.refresh(
                app.config.fleets,
                app.config.settings.staleSec,
                policy = app.config.settings.detectionPolicy(),
                decaySec = app.config.settings.decaySec,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The live list catches up on the next hear.
        }
    }

    private suspend fun finishSettingsImport(pack: SettingsPack) {
        val prev = app.config.settings
        val result = app.config.importSettings(pack)
        if (result.error != null) error(result.error)
        if (app.gnssProfile.profile.value == null && app.config.settings.gnssMonitor) {
            app.config.update { it.copy(settings = it.settings.copy(gnssMonitor = false)) }
        }
        val next = app.config.settings
        app.logs.configure(next.logFormat, next.logRotateKb, next.loggingEnabled)
        if (prev.tagLocation != next.tagLocation) app.syncLocationUpdates()
        if (prev.gnssSettings() != next.gnssSettings() || prev.tagLocation != next.tagLocation) {
            app.syncGnss()
        }
        if (scanRestart(prev, next) && app.devices.stats.value.scanning) {
            app.startScanning()
        }
        app.devices.refresh(
            app.config.fleets,
            next.staleSec,
            policy = next.detectionPolicy(),
            decaySec = next.decaySec,
        )
        if (next.alertVoice || next.gnssVoice || next.trustedVoice || next.cellVoice || next.swarmVoice || next.trackerVoice || next.anySensorAlert()) {
            app.alerter.prepareVoice()
        }
        if (prev.trackerShade != next.trackerShade) {
            app.syncTrackerShade(app.tracker.notice.value)
        }
        app.announceCell()
        val restored = next.offlineMapId
        if (restored.isNotBlank()) {
            offlineTold.removeAll { it.startsWith("$restored:") }
            noteMissingMapFile()
        }
        if (layerAlertsChanged(prev, next)) {
            app.syncFlock(force = prev.flockLayer != next.flockLayer || prev.sensorLayer != next.sensorLayer)
        }
        _export.value = ExportUi(
            noticeTitle = LanguageText.text("ui.settings.imported"),
            noticeMessage = result.summary(),
        )
    }

    fun setLogExportKind(kind: LogExportKind) {
        if (kind.sitOnly || _logExportKind.value == kind) return
        _logExportKind.value = kind
        viewModelScope.launch {
            app.config.update { it.copy(logExportKind = kind.name) }
        }
    }

    fun setLogExportRadios(radios: LogExportRadios) {
        _logExportRadios.value = radios
        val next = LogExportKind.forRadios(_logExportKind.value, radios)
        if (next != _logExportKind.value) setLogExportKind(next)
    }

    fun setBlePcapWindow(window: BlePcapWindow) {
        _blePcapWindow.value = window
    }

    fun setSitExportKind(kind: LogExportKind) {
        if (_sitExportKind.value == kind) return
        _sitExportKind.value = kind
        viewModelScope.launch {
            app.config.update { it.copy(sitExportKind = kind.name) }
        }
    }

    fun setSitExportRadios(radios: LogExportRadios) {
        _sitExportRadios.value = radios
        val next = LogExportKind.forRadios(_sitExportKind.value, radios)
        if (next != _sitExportKind.value) setSitExportKind(next)
    }

    fun setLogExportPick(pick: ExportPick) {
        val fleets = app.config.fleets
        val next = pick.resolved(fleets)
        if (_logExportPick.value.resolved(fleets).fleetIds == next.fleetIds) return
        _logExportPick.value = next
        viewModelScope.launch {
            app.config.update { it.copy(logExportClass = "", logExportFleet = next.savedField()) }
        }
    }

    fun setSitExportPick(pick: ExportPick) {
        val fleets = app.config.fleets
        val next = pick.resolved(fleets)
        if (_sitExportPick.value.resolved(fleets).fleetIds == next.fleetIds) return
        _sitExportPick.value = next
        viewModelScope.launch {
            app.config.update { it.copy(sitExportClass = "", sitExportFleet = next.savedField()) }
        }
    }

    fun setExportOmitMine(on: Boolean) {
        if (_exportOmitMine.value == on) return
        _exportOmitMine.value = on
        viewModelScope.launch {
            app.config.update { it.copy(exportOmitMine = on) }
        }
    }

    private suspend fun pathTilesForFigure(figure: SitPathPlot.Figure?): List<PathTiles.Tile> {
        if (figure == null || !figure.drawable) return emptyList()
        val phone = figure.tracks.filter { !it.aircraft }.flatMap { it.samples }
        val craft = figure.tracks.filter { it.aircraft }.flatMap { it.samples }
        val samples = Geo.despikePath(phone).let { if (it.size >= 2) it else phone } + craft
        if (samples.isEmpty()) return emptyList()
        val settings = app.config.settings
        val offline = chosenFile()
        if (offline == null && !settings.onlineLookup) return emptyList()
        if (offline?.missing == true) {
            noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
            return emptyList()
        }
        val batch = PathTiles.load(
            app, samples,
            onlineLookup = settings.onlineLookup,
            forPrint = true,
            basemap = settings.mapBasemap,
            mapKey = if (offline == null) keyFor(settings.mapBasemap) else null,
            overlays = drawnOverlays(offline, settings.mapOverlays),
            offline = offline,
        )
        if (offline != null) noteFileTrouble(offline, batch) else noteMapTiles(settings.mapBasemap, batch.problem)
        if (batch.zoomIn || batch.uncovered || batch.unreadable) return emptyList()
        return batch.tiles
    }

    /** Pinch or drag on Reports → Path. Letting go of a fitted picture reloads that picture. */
    fun noteSitPathHold(held: Boolean) {
        val was = sitPathHeld
        sitPathHeld = held
        if (was && !held) {
            pathFlight.pending = null
            pathFlight.from = null
            pathFlight.held = false
            pathFlight.margin?.cancel()
            pathFlight.margin = null
            pathFlight.ring = null
            pathFlight.shown = null
            pathFlight.job?.cancel()
            pathFlight.job = null
            pathFlight.key = null
            stopPathPrefetch()
            refreshSitPath(forceTiles = true)
        }
    }

    /** True while a finger is moving Reports → Path. The fitted picture waits. */
    fun noteSitPathDrag(dragging: Boolean) {
        sitPathDragging = dragging
        if (dragging) {
            pathFitMargin?.cancel()
            pathFitMargin = null
        }
    }

    /**
     * Tiles for the part of Reports → Path the finger is looking at.
     * Neighbors follow the picture and do not hold up the next section.
     * [dragging] draws the ground under the finger before this picture finishes.
     */
    fun refreshSitPathWindow(
        south: Double,
        north: Double,
        west: Double,
        east: Double,
        dragging: Boolean = false,
    ) {
        if (!sitPathHeld && !dragging && !sitPathDragging) return
        val settings = app.config.settings
        refreshArea(
            pathFlight, _pathTiles, _pathZoomIn, _pathUncovered, live = false,
            south, north, west, east,
            settings.onlineLookup, settings.mapBasemap, settings.mapOverlays,
            held = dragging,
            prefetch = dragging,
            forPath = true,
        )
    }

    fun refreshSitPath(forceTiles: Boolean = false) {
        val ticket = ++sitPathTicket
        viewModelScope.launch(Dispatchers.Default) {
            val geometry = geometryStamp()
            val map = mapStamp()
            val sameGeometry = sitGeometryStamp.isNotEmpty() && geometry == sitGeometryStamp
            val sameMap = sitMapStamp.isNotEmpty() && map == sitMapStamp
            if (sameGeometry && sameMap && !forceTiles) return@launch
            pathFitMargin?.cancel()
            pathFitMargin = null
            if (ticket != sitPathTicket) return@launch
            val heldModel = _sitPath.value
            val model = if (sameGeometry && heldModel != null) {
                heldModel
            } else {
                val built = try {
                    buildSitPath()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    return@launch
                }
                if (ticket != sitPathTicket) return@launch
                sitGeometryStamp = geometry
                _sitPath.value = built
                built
            }
            try {
                val settings = app.config.settings
                val offline = chosenFile()
                if (offline == null && !settings.onlineLookup) {
                    _pathTiles.value = emptyList()
                    _pathAircraftTiles.value = emptyList()
                    _pathZoomIn.value = false
                    _pathUncovered.value = false
                    if (ticket == sitPathTicket) sitMapStamp = map
                    return@launch
                }
                if (offline?.missing == true) {
                    _pathTiles.value = emptyList()
                    _pathAircraftTiles.value = emptyList()
                    _pathZoomIn.value = false
                    _pathUncovered.value = false
                    noteOfflineOnce(offline.id, OfflineMapRefusal.MISSING)
                    if (ticket == sitPathTicket) sitMapStamp = map
                    return@launch
                }
                val layers = drawnOverlays(offline, settings.mapOverlays)
                var tilesOk = true
                val phone = Geo.despikePath(model.samples).let { if (it.size >= 2) it else model.samples }
                val walk = phone + model.craft.flatMap { it.samples }
                if (walk.isEmpty()) {
                    if (!sitPathHeld && !sitPathDragging) {
                        _pathTiles.value = emptyList()
                        _pathZoomIn.value = false
                        _pathUncovered.value = false
                    }
                } else if (!sitPathHeld && !sitPathDragging) {
                    val batch = runCatching {
                        PathTiles.load(
                            app, walk,
                            onlineLookup = settings.onlineLookup,
                            basemap = settings.mapBasemap,
                            mapKey = if (offline == null) keyFor(settings.mapBasemap) else null,
                            overlays = layers,
                            margin = false,
                            offline = offline,
                            onTile = { tile ->
                                withContext(Dispatchers.Main.immediate) {
                                    if (ticket != sitPathTicket || sitPathHeld || sitPathDragging) return@withContext
                                    if (_pathTiles.value.none { sameGround(it, tile) }) {
                                        _pathTiles.value = _pathTiles.value + tile
                                    }
                                }
                            },
                        )
                    }.getOrDefault(
                        PathTiles.Batch(
                            problem = if (offline == null && settings.mapBasemap.needsKey) {
                                MapKeyProblem.FAILED
                            } else {
                                MapKeyProblem.NONE
                            },
                        ),
                    )
                    if (offline != null) noteFileTrouble(offline, batch) else noteMapTiles(settings.mapBasemap, batch.problem)
                    if (batch.problem == MapKeyProblem.FAILED) tilesOk = false
                    // A finger can take the map while this picture is still loading.
                    if (!sitPathHeld && !sitPathDragging) {
                        _pathZoomIn.value = batch.zoomIn
                        _pathUncovered.value = batch.uncovered
                        _pathTiles.value = if (batch.zoomIn || batch.uncovered || batch.unreadable) {
                            emptyList()
                        } else {
                            batch.tiles
                        }
                        if (offline == null && !batch.zoomIn && batch.tiles.isNotEmpty()) {
                            val box = PathTiles.expandToPlot(
                                walk.minOf { it.lat },
                                walk.maxOf { it.lat },
                                walk.minOf { it.lon },
                                walk.maxOf { it.lon },
                            )
                            val mapKey = keyFor(settings.mapBasemap)
                            pathFitMargin = viewModelScope.launch(Dispatchers.Default) {
                                runCatching {
                                    PathTiles.loadTouching(
                                        app,
                                        south = box[0],
                                        north = box[1],
                                        west = box[2],
                                        east = box[3],
                                        onlineLookup = settings.onlineLookup,
                                        basemap = settings.mapBasemap,
                                        mapKey = mapKey,
                                        overlays = layers,
                                        onTile = { tile ->
                                            withContext(Dispatchers.Main.immediate) {
                                                if (ticket != sitPathTicket || sitPathHeld || sitPathDragging) {
                                                    return@withContext
                                                }
                                                if (_pathTiles.value.none { sameGround(it, tile) }) {
                                                    _pathTiles.value = _pathTiles.value + tile
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                _pathAircraftTiles.value = model.aircraftCards.map { card ->
                    val samples = card.craft.flatMap { it.samples }
                    if (samples.isEmpty()) {
                        emptyList()
                    } else {
                        val batch = runCatching {
                            PathTiles.load(
                                app, samples,
                                onlineLookup = settings.onlineLookup,
                                basemap = settings.mapBasemap,
                                mapKey = if (offline == null) keyFor(settings.mapBasemap) else null,
                                overlays = layers,
                                offline = offline,
                            )
                        }.getOrDefault(PathTiles.Batch())
                        if (offline != null) noteFileTrouble(offline, batch) else noteMapTiles(settings.mapBasemap, batch.problem)
                        if (batch.problem == MapKeyProblem.FAILED) tilesOk = false
                        if (batch.zoomIn || batch.uncovered || batch.unreadable) emptyList() else batch.tiles
                    }
                }
                if (tilesOk && ticket == sitPathTicket) sitMapStamp = map
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The path is already on screen. Map pictures can wait.
            }
        }
    }

    /** Path, radios, watchlist, and catalog. A louder hear does not change it. */
    private fun geometryStamp(): String {
        var watch = 1
        for (row in app.config.watchlist) {
            watch = 31 * watch + (row.deviceKey?.hashCode() ?: 0)
            watch = 31 * watch + (row.fleetId?.hashCode() ?: 0)
            watch = 31 * watch + row.label.hashCode()
            watch = 31 * watch + row.alert.hashCode()
            watch = 31 * watch + row.observerNotes.hashCode()
            watch = 31 * watch + row.mine.hashCode()
        }
        var fleets = app.config.config.value.version
        for (fleet in app.config.fleets) {
            fleets = 31 * fleets + fleet.id.hashCode()
            fleets = 31 * fleets + fleet.name.hashCode()
            fleets = 31 * fleets + fleet.kind.hashCode()
            fleets = 31 * fleets + fleet.colorIndex
            fleets = 31 * fleets + fleet.enabled.hashCode()
            fleets = 31 * fleets + fleet.attentionNote.hashCode()
        }
        return app.sits.pictureStamp() + ":" + app.config.settings.tagLocation + ":" + watch + ":" + fleets
    }

    private fun mapStamp(): String {
        val settings = app.config.settings
        val key = keyFor(settings.mapBasemap)?.hashCode() ?: 0
        val file = fileSource(chosenFile())
        return "${settings.onlineLookup}|${settings.offlineMapId}|$file|${settings.mapBasemap}|${settings.mapOverlays.hashCode()}|$key"
    }

    private fun buildSitPath(): SitPathPlot.Model {
        val now = System.currentTimeMillis()
        val source = app.sits.debriefSource(now)
        val customNames = RadioBookmarks.labels(app.config.watchlist)
        val namedKeys = customNames.keys
        val bookmarkedKeys = RadioBookmarks.alertDeviceKeys(app.config.watchlist)
        val watchedFleets = RadioBookmarks.watchedFleetIds(app.config.watchlist)
        val fleets = app.config.fleets
        val tagging = app.config.settings.tagLocation
        if (source != null) {
            val raw = source.operatorPath
            val samples = Geo.despikePath(raw)
            val plot = SitPathPlot.dotsFrom(
                source.devices, fleets, namedKeys, customNames = customNames,
                observerNotes = RadioBookmarks.notes(app.config.watchlist),
                bookmarkedKeys = bookmarkedKeys,
                watchedFleetIds = watchedFleets,
                alertsOnly = true,
                mineKeys = RadioBookmarks.mineKeys(app.config.watchlist),
            )
            val empty = when {
                !tagging -> LanguageText.text("ui.turn.tag.detections.gps.2")
                samples.isEmpty() -> LanguageText.text("ui.walk.path.needs.gps")
                else -> null
            }
            pathRadios = source.devices
            val tally = pathCameraTally(source.pathCameras, raw)
            val pictures = AircraftTrail.pictures(
                source.devices.mapNotNull { device ->
                    AircraftTrail.source(
                        device,
                        device.payloadUasId?.trim().orEmpty().ifBlank { device.reportName(customNames) },
                    )
                },
                if (empty == null) raw else emptyList(),
            )
            return AircraftTrail.overlay(
                SitPathPlot.Model(
                    samples = samples,
                    dots = if (samples.isNotEmpty()) plot.points else emptyList(),
                    lengthM = Geo.pathLengthM(samples),
                    spanM = Geo.reachM(samples),
                    title = source.name,
                    emptyHint = empty,
                    live = app.sits.ui.value.open != null,
                    gnss = if (samples.isNotEmpty()) SitPathPlot.gnssPins(source.gnss, samples) else emptyList(),
                    pathCameras = tally.cameras,
                    pathCameraTally = tally,
                ),
                pictures,
            )
        }
        val start = now - DebriefPrompt.WINDOW_MS
        val samples = Geo.despikePath(app.operatorPathCopy().filter { it.at >= start })
        val devices = app.devices.devices.value.filter { it.lastSeen >= start || it.firstSeen >= start }
        val empty = when {
            !tagging -> LanguageText.text("ui.turn.tag.detections.gps.2")
            samples.isEmpty() -> LanguageText.text("ui.last.15.minutes.walk")
            else -> null
        }
        pathRadios = devices
        val plot = if (samples.isNotEmpty()) {
            SitPathPlot.dotsFrom(
                devices, fleets, namedKeys, customNames = customNames,
                observerNotes = RadioBookmarks.notes(app.config.watchlist),
                bookmarkedKeys = bookmarkedKeys,
                watchedFleetIds = watchedFleets,
                alertsOnly = true,
                mineKeys = RadioBookmarks.mineKeys(app.config.watchlist),
            )
        } else {
            SitPathPlot.PlotRadios(emptyList())
        }
        val windowPath = app.operatorPathCopy().filter { it.at >= start }
        val tally = pathCameraTally(null, windowPath)
        val gnssMarks = app.gnss.marks().filter { it.at >= start || (it.endedAt > 0L && it.endedAt >= start) }
        return AircraftTrail.overlay(
            SitPathPlot.Model(
                samples = samples,
                dots = plot.points,
                lengthM = Geo.pathLengthM(samples),
                spanM = Geo.reachM(samples),
                title = LanguageText.text("ui.last.15.minutes"),
                emptyHint = empty,
                live = true,
                gnss = if (samples.isNotEmpty()) SitPathPlot.gnssPins(gnssMarks, samples) else emptyList(),
                pathCameras = tally.cameras,
                pathCameraTally = tally,
            ),
            AircraftTrail.pictures(
                devices.mapNotNull { device ->
                    AircraftTrail.source(
                        device,
                        device.payloadUasId?.trim().orEmpty().ifBlank { device.reportName(customNames) },
                    )
                },
                if (empty == null) windowPath else emptyList(),
            ),
        )
    }

    fun openPathRadio(key: String): Boolean {
        val device = pathRadios.firstOrNull { it.key == key } ?: return false
        select(device)
        return true
    }

    /** Opens a places-report radio. A radio that has left the live list still opens. */
    fun openPlaceRadio(deviceKey: String): Boolean {
        val live = app.devices.devices.value.firstOrNull { it.key == deviceKey }
        if (live != null) {
            select(live)
            return true
        }
        val held = app.sits.sighting(deviceKey)
        if (held != null) {
            select(if (held.gone) held else held.copy(gone = true))
            return true
        }
        val record = app.places.snapshot().firstOrNull { it.deviceKey == deviceKey } ?: return false
        val remembered = PlaceReport.remembered(record) ?: return false
        select(remembered)
        return true
    }

    fun suggestedExportName(): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val slug = exportPickSlug(_logExportPick.value)
        return when (val kind = _logExportKind.value) {
            LogExportKind.LOG_CSV -> app.logs.suggestedExportName(asJsonl = false, pickSlug = slug)
            LogExportKind.LOG_JSONL -> app.logs.suggestedExportName(asJsonl = true, pickSlug = slug)
            LogExportKind.GPX, LogExportKind.KML, LogExportKind.WIGLE ->
                GeoExport.suggestedName(GeoExport.formatOf(kind)!!, stamp, slug)
            LogExportKind.BLE_PCAP -> BlePcap.logName(stamp)
            LogExportKind.GEOJSON, LogExportKind.ATAK, LogExportKind.COLLECTION ->
                error(LanguageText.text("ui.format.sit.export"))
        }
    }

    fun exportMime(kind: LogExportKind = _logExportKind.value): String = when (kind) {
        LogExportKind.LOG_CSV -> app.logs.exportMime(asJsonl = false)
        LogExportKind.LOG_JSONL -> app.logs.exportMime(asJsonl = true)
        LogExportKind.GPX, LogExportKind.KML, LogExportKind.WIGLE ->
            GeoExport.formatOf(kind)!!.mime
        LogExportKind.BLE_PCAP -> "application/vnd.tcpdump.pcap"
        LogExportKind.GEOJSON, LogExportKind.ATAK, LogExportKind.COLLECTION ->
            error(LanguageText.text("ui.format.sit.export"))
    }

    fun startFieldDebriefPdf() {
        if (_export.value.active) return
        viewModelScope.launch {
            val writing = LanguageText.text("ui.writing.debrief.pdf")
            val laying = LanguageText.text("ui.laying.out.debrief.pdf")
            runCatching {
                val doc = fieldDebriefDoc(0.28f)
                publishExport(0.30f, LanguageText.text("ui.loading.map.tiles"))
                val dir = File(app.cacheDir, "debrief").apply { mkdirs() }
                val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                    .format(java.util.Date())
                val file = File(dir, "fieldwatch-debrief-$stamp.pdf")
                val tiles = pathTilesForFigure(doc.pathFigure)
                val extraTiles = doc.extraFigures.map { pathTilesForFigure(it) }
                publishExport(0.38f, laying)
                withContext(Dispatchers.Default) {
                    DebriefPdf.write(doc, file, tiles, extraTiles, reportPdf(0.38f, 0.60f, laying, writing))
                }
                val uri: Uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    clipData = ClipData.newRawUri("debrief", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, debriefSubject(doc))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = LanguageText.text("ui.debrief.pdf"),
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = exportError(err, "ui.could.not.write.debrief"))
            }
        }
    }

    fun startFieldDebrief() {
        if (_export.value.active) return
        viewModelScope.launch {
            val writing = LanguageText.text("ui.writing.debrief")
            runCatching {
                val doc = fieldDebriefDoc(0.46f)
                val dir = File(app.cacheDir, "debrief")
                val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                    .format(java.util.Date())
                val file = File(dir, "fieldwatch-debrief-$stamp.txt")
                withContext(Dispatchers.IO) {
                    dir.mkdirs()
                    doc.writePlainText(file) { frac ->
                        if (!isActive) throw CancellationException()
                        kotlinx.coroutines.runBlocking {
                            publishExport(0.48f + 0.50f * frac, writing)
                        }
                    }
                }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    clipData = ClipData.newRawUri("debrief", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, debriefSubject(doc))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = "Debrief",
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = exportError(err, "ui.could.not.write.debrief.2"))
            }
        }
    }

    /**
     * Cameras for the path screen. A sit that already saved the on-path list
     * does not search the files again. An older sit still counts once.
     */
    private fun pathCameraTally(saved: List<FlockCamera>?, path: List<GpsSample>): PathCameras.Tally {
        if (saved != null) {
            val (plates, others) = app.cameraListsOnDisk()
            return PathCameras.fromSaved(saved, plates, others, path.isNotEmpty())
        }
        val report = app.cameraReport()
            ?: return PathCameras.fromSaved(emptyList(), plates = false, others = false, path.isNotEmpty())
        return PathCameras.tally(path, report.plates, report.others, report.near)
    }

    /** File flags for a sit that already saved its cameras, or the searchable lists. */
    private fun debriefCameras(saved: List<FlockCamera>?): PathCameras.Report {
        if (saved != null) {
            val (plates, others) = app.cameraListsOnDisk()
            return PathCameras.Report(plates, others) { _, _, _ -> emptyList() }
        }
        return app.cameraReport()
            ?: PathCameras.Report(plates = false, others = false) { _, _, _ -> emptyList() }
    }

    /** A saved sit stores only the noteworthy stretches. Last 15 minutes uses the full history. */
    private fun collectionFor(source: SitDebrief?): Pair<List<CollectionSpan>, Boolean> =
        if (source != null) source.collection to false else app.collection.spans() to true

    private fun debriefSubject(doc: DebriefDoc): String =
        if (doc.heading.startsWith("FIELDWATCH SIT")) doc.heading else LanguageText.text("ui.fieldwatch.field.debrief.last")

    /** [roof] leaves room for the text file or the PDF that follows this build. */
    private suspend fun fieldDebriefDoc(roof: Float): DebriefDoc {
        val building = LanguageText.text("ui.building.debrief")
        publishExport(0.04f.coerceAtMost(roof), LanguageText.text("ui.gathering.sit"))
        val settings = app.config.settings
        val fleets = app.config.fleets
        val now = System.currentTimeMillis()
        val source = app.sits.debriefSource(now)
        val devices = source?.devices ?: app.devices.devices.value
        val path = source?.operatorPath ?: app.operatorPathCopy()
        val window = source?.let { DebriefWindow(it.startAt, it.endAt, it.name) }
        val places = if (settings.demoMode) {
            DebriefPlaces.Off
        } else if (settings.onlineLookup) {
            val lookupAt = 0.10f.coerceAtMost(roof)
            publishExport(lookupAt, LanguageText.text("ui.looking.up.place.names"))
            val found = PlaceLookup.lookup(
                app, path, devices, now,
                extra = placeLookupFixes(
                    if (settings.placeWatch) app.places.snapshot() else emptyList(),
                    window?.endAt ?: now,
                ),
                onProgress = { msg ->
                    kotlinx.coroutines.runBlocking { publishExport(lookupAt, msg) }
                },
            )
            found
        } else {
            DebriefPlaces.Off
        }
        val buildAt = (roof * 0.45f).coerceAtLeast(0.12f).coerceAtMost(roof)
        publishExport(buildAt, building)
        val savedCameras = source?.pathCameras
        val cameras = withContext(Dispatchers.IO) { debriefCameras(savedCameras) }
        val trustedLines = app.trusted.linesIn(
            window?.startAt ?: (now - 15 * 60_000L),
            window?.endAt ?: now,
        )
        val collected = collectionFor(source)
        val doc = withContext(Dispatchers.Default) {
            DebriefReport.document(
                devices = devices,
                fleets = fleets,
                settings = settings,
                operatorPath = path,
                now = now,
                places = places,
                window = window,
                customNames = RadioBookmarks.labels(app.config.watchlist),
                observerNotes = RadioBookmarks.notes(app.config.watchlist),
                bookmarkedKeys = RadioBookmarks.alertDeviceKeys(app.config.watchlist),
                watchedFleetIds = RadioBookmarks.watchedFleetIds(app.config.watchlist),
                mineKeys = RadioBookmarks.mineKeys(app.config.watchlist),
                floods = source?.floods ?: app.floodBursts(),
                gnss = source?.gnss ?: app.gnss.marks(),
                placeRecords = if (settings.placeWatch) app.places.snapshot() else emptyList(),
                cameras = cameras,
                trusted = trustedLines,
                cells = source?.cells ?: app.cells.marks(),
                savedCameras = savedCameras,
                swarms = source?.swarms ?: app.remoteIdSwarm.bursts(),
                battery = source?.battery.orEmpty(),
                droneNear = source?.droneNear ?: app.droneNearMarks(),
                quiet = source?.quiet ?: emptyList(),
                collection = collected.first,
                collectionFull = collected.second,
                addressChanges = source?.addressChanges.orEmpty(),
            ).withDemoMacs(
                devices.map { it.mac } + trustedLines.map { it.bssid } +
                    source?.addressChanges.orEmpty().flatMap { listOf(it.mac, it.otherMac) },
                settings.demoMode,
                devices.mapNotNull { it.payloadUasId },
            )
        }
        publishExport(roof, building)
        return doc
    }

    fun startAiExport() {
        if (_export.value.active) return
        viewModelScope.launch {
            val building = LanguageText.text("ui.building.ai.export.prompt")
            publishExport(0.04f, building)
            runCatching {
                val settings = app.config.settings
                val fleets = app.config.fleets
                val now = System.currentTimeMillis()
                val source = app.sits.debriefSource(now)
                val devices = source?.devices ?: app.devices.devices.value
                val path = source?.operatorPath ?: app.operatorPathCopy()
                val window = source?.let { DebriefWindow(it.startAt, it.endAt, it.name) }
                val places = if (settings.demoMode) {
                    DebriefPlaces.Off
                } else if (settings.onlineLookup) {
                    publishExport(0.10f, LanguageText.text("ui.looking.up.place.names"))
                    val found = PlaceLookup.lookup(
                        app, path, devices, now,
                        extra = placeLookupFixes(
                            if (settings.placeWatch) app.places.snapshot() else emptyList(),
                            window?.endAt ?: now,
                        ),
                    ) { msg ->
                        kotlinx.coroutines.runBlocking { publishExport(0.10f, msg) }
                    }
                    publishExport(0.22f, building)
                    found
                } else {
                    DebriefPlaces.Off
                }
                publishExport(0.30f, building)
                val savedCameras = source?.pathCameras
                val cameras = withContext(Dispatchers.IO) { debriefCameras(savedCameras) }
                val trustedLines = app.trusted.linesIn(
                    window?.startAt ?: (now - 15 * 60_000L),
                    window?.endAt ?: now,
                )
                val collected = collectionFor(source)
                val text = withContext(Dispatchers.Default) {
                    val raw = DebriefPrompt.build(
                        devices = devices,
                        fleets = fleets,
                        settings = settings,
                        now = now,
                        operatorPath = path,
                        places = places,
                        window = window,
                        customNames = RadioBookmarks.labels(app.config.watchlist),
                        observerNotes = RadioBookmarks.notes(app.config.watchlist),
                        bookmarkedKeys = RadioBookmarks.alertDeviceKeys(app.config.watchlist),
                        mineKeys = RadioBookmarks.mineKeys(app.config.watchlist),
                        floods = source?.floods ?: app.floodBursts(),
                        gnss = source?.gnss ?: app.gnss.marks(),
                        placeRecords = if (settings.placeWatch) app.places.snapshot() else emptyList(),
                        cameras = cameras,
                        trusted = trustedLines,
                        cells = source?.cells ?: app.cells.marks(),
                        savedCameras = savedCameras,
                        swarms = source?.swarms ?: app.remoteIdSwarm.bursts(),
                        battery = source?.battery.orEmpty(),
                        droneNear = source?.droneNear ?: app.droneNearMarks(),
                        quiet = source?.quiet ?: emptyList(),
                        collection = collected.first,
                        collectionFull = collected.second,
                        addressChanges = source?.addressChanges.orEmpty(),
                    )
                    val masked = MacUtil.redactPrivateText(
                        raw,
                        devices.map { it.mac } + trustedLines.map { it.bssid } +
                            source?.addressChanges.orEmpty().flatMap { listOf(it.mac, it.otherMac) },
                        devices.mapNotNull { it.payloadUasId },
                        settings.demoMode,
                    )
                    if (settings.demoMode) {
                        "Privacy mode: MAC tails are **:**:**. UAS ids and GPS coordinates are masked. Logs on the phone are unchanged.\n\n$masked"
                    } else {
                        masked
                    }
                }
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        if (window != null) "Fieldwatch AI export — sit ${window.sitName}"
                        else LanguageText.text("ui.fieldwatch.ai.export.last"),
                    )
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = "AI Export",
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = err.message ?: LanguageText.text("ui.could.not.build.ai"))
            }
        }
    }

    fun startDeviceDetailAiExport(device: Sighting) {
        if (_export.value.active) return
        viewModelScope.launch {
            publishExport(0.08f, LanguageText.text("ui.building.ai.export.prompt"))
            runCatching {
                val settings = app.config.settings
                val names = device.fleetIds.map { fleetName(it) }
                val attention = attentionNotesFor(device)
                val notes = signatureNotesFor(device)
                val places = if (settings.demoMode) {
                    DebriefPlaces.Off
                } else if (settings.onlineLookup && (settings.tagLocation || device.latitude != null || settings.placeWatch)) {
                    publishExport(0.15f, LanguageText.text("ui.looking.up.place.names"))
                    val found = PlaceLookup.lookup(
                        app,
                        app.operatorPathCopy(),
                        listOf(device),
                        System.currentTimeMillis(),
                        extra = placeLookupFixes(
                            if (settings.placeWatch) app.places.snapshot() else emptyList(),
                            System.currentTimeMillis(),
                        ),
                    ) { msg ->
                        kotlinx.coroutines.runBlocking { publishExport(0.2f, msg) }
                    }
                    if (found.namesByCell.isNotEmpty()) _placeStreets.update { it + found.namesByCell }
                    publishExport(0.4f, LanguageText.text("ui.building.ai.export.prompt"))
                    found
                } else {
                    DebriefPlaces.Off
                }
                publishExport(0.45f, LanguageText.text("ui.building.ai.export.prompt"))
                val text = withContext(Dispatchers.Default) {
                    val phone = app.currentFix()
                    val raw = DeviceDetailPrompt.build(
                        device, names, settings, places, attentionNotes = attention,
                        signatureNotes = notes,
                        fleets = app.config.fleets,
                        mine = isMine(device.key),
                        placeLines = placeLines(device, places.namesByCell),
                        demo = settings.demoMode,
                        phoneLat = phone?.first,
                        phoneLon = phone?.second,
                        channelOthers = ChannelCompany.others(app.devices.devices.value, device),
                        namedHeard = ChannelCompany.heardWifi(app.devices.devices.value),
                    )
                    val masked = MacUtil.redactPrivateText(
                        raw,
                        detailMacs(device),
                        listOfNotNull(device.payloadUasId),
                        settings.demoMode,
                    )
                    if (settings.demoMode) {
                        "Privacy mode: MAC tails are **:**:**. UAS ids, GPS coordinates, and raw advertisement bytes are masked. Logs on the phone are unchanged.\n\n$masked"
                    } else {
                        masked
                    }
                }
                val title = MacUtil.redactPrivateText(
                    device.listTitle(names),
                    listOf(device.mac),
                    listOfNotNull(device.payloadUasId),
                    settings.demoMode,
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Fieldwatch AI export — $title")
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = "AI Export",
                )
            }.onFailure { err ->
                _export.value = ExportUi(error = err.message ?: LanguageText.text("ui.could.not.build.ai"))
            }
        }
    }

    /** Local check only. Reads radios already in memory and the network flag. */
    fun catalogRequestVisible(device: Sighting): Boolean {
        if (!CatalogRequest.eligible(device, app.devices.devices.value)) return false
        return PlaceLookup.online(getApplication())
    }

    fun openCatalogRequest(device: Sighting) {
        val url = CatalogRequest.issueUrl(device, app.devices.devices.value) ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    private fun detailMacs(device: Sighting): List<String> = buildList {
        if (device.mac.isNotBlank()) add(device.mac)
        device.facts.interworking?.hessid?.takeIf { it.isNotBlank() }?.let { add(it) }
        device.facts.apRadios?.forEach { if (it.mac.isNotBlank()) add(it.mac) }
    }

    fun startDeviceDetailShare(device: Sighting) {
        if (_export.value.active) return
        viewModelScope.launch {
            runCatching {
                val settings = app.config.settings
                val names = device.fleetIds.map { fleetName(it) }
                val attention = attentionNotesFor(device)
                val notes = signatureNotesFor(device)
                val streets = streetsForDevice(device)
                val text = withContext(Dispatchers.Default) {
                    val phone = app.currentFix()
                    val raw = DeviceDetailText.build(
                        device, names, attentionNotes = attention, signatureNotes = notes,
                        fleets = app.config.fleets,
                        mine = isMine(device.key),
                        placeLines = placeLines(device, streets),
                        demo = settings.demoMode,
                        phoneLat = phone?.first,
                        phoneLon = phone?.second,
                        channelOthers = ChannelCompany.others(app.devices.devices.value, device),
                        namedHeard = ChannelCompany.heardWifi(app.devices.devices.value),
                    )
                    val masked = MacUtil.redactPrivateText(
                        raw,
                        detailMacs(device),
                        listOfNotNull(device.payloadUasId),
                        settings.demoMode,
                    )
                    if (settings.demoMode) {
                        "Privacy mode: MAC tails are **:**:**. UAS ids, GPS coordinates, and raw advertisement bytes are masked. Logs on the phone are unchanged.\n\n$masked"
                    } else {
                        masked
                    }
                }
                val title = MacUtil.redactPrivateText(
                    device.listTitle(names),
                    listOf(device.mac),
                    listOfNotNull(device.payloadUasId),
                    settings.demoMode,
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Fieldwatch device detail — $title")
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            }.onSuccess { intent ->
                _export.value = ExportUi(share = intent, shareTitle = LanguageText.text("ui.device.detail"))
            }.onFailure { err ->
                _export.value = ExportUi(error = err.message ?: LanguageText.text("ui.could.not.share.device"))
            }
        }
    }

    fun suggestedSitExportName(): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        return SitExport.suggestedName(
            _sitExportKind.value,
            sitExportWindow().name,
            stamp,
            exportPickSlug(_sitExportPick.value),
        )
    }

    fun sitExportMime(kind: LogExportKind = _sitExportKind.value): String = SitExport.mime(kind)

    fun startSitExport() {
        if (_export.value.active) return
        viewModelScope.launch {
            runExport(LanguageText.text("ui.preparing.sit.export")) {
                val kind = _sitExportKind.value
                val (file, sitName) = writeSitExport(kind)
                val uri: Uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = SitExport.mime(kind)
                    clipData = ClipData.newRawUri("sit-export", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, SitExport.subject(kind, sitName))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                val note = pcapNotice
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    shareTitle = LanguageText.text("reports.sit.export"),
                    noticeTitle = note?.let { _sitExportKind.value.label() },
                    noticeMessage = note,
                )
            }
        }
    }

    fun startSitSaveToUri(uri: Uri) {
        if (_export.value.active) return
        viewModelScope.launch {
            runExport(LanguageText.text("ui.saving.sit.export")) {
                val kind = _sitExportKind.value
                val bytes = sitExportBytes(kind)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: error(LanguageText.text("ui.could.not.open.location"))
                }
            }.onSuccess {
                val note = pcapNotice
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    saved = true,
                    noticeTitle = note?.let { _sitExportKind.value.label() },
                    noticeMessage = note,
                )
            }
        }
    }

    private data class SitExportWindow(
        val name: String,
        val devices: List<Sighting>,
        val path: List<GpsSample>,
        val gnss: List<GnssMark>,
    )

    private fun sitExportWindow(now: Long = System.currentTimeMillis()): SitExportWindow {
        val source = app.sits.debriefSource(now)
        if (source != null) {
            return SitExportWindow(source.name, source.devices, source.operatorPath, source.gnss)
        }
        val start = now - DebriefPrompt.WINDOW_MS
        val marks = app.gnss.marks().filter { it.at >= start || (it.endedAt > 0L && it.endedAt >= start) }
        return SitExportWindow(
            LanguageText.text("ui.last.15.minutes"),
            app.devices.devices.value.filter { it.lastSeen >= start || it.firstSeen >= start },
            app.operatorPathCopy().filter { it.at >= start },
            marks,
        )
    }

    private suspend fun writeSitExport(kind: LogExportKind): Pair<File, String> {
        val bytes = sitExportBytes(kind)
        val win = sitExportWindow()
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val dir = File(app.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, SitExport.suggestedName(kind, win.name, stamp, exportPickSlug(_sitExportPick.value)))
        withContext(Dispatchers.IO) {
            file.writeBytes(bytes)
        }
        return file to win.name
    }

    private suspend fun sitExportBytes(kind: LogExportKind): ByteArray {
        if (kind == LogExportKind.BLE_PCAP) return sitPcapBytes()
        pcapNotice = null
        if (kind != LogExportKind.ATAK) return sitExportText(kind).toByteArray(Charsets.UTF_8)
        publishExport(0.08f, LanguageText.text("ui.gathering.sit"))
        val win = sitExportWindow()
        val radios = _sitExportRadios.value
        val now = System.currentTimeMillis()
        publishExport(0.4f, LanguageText.text("ui.writing.what", mapOf("what" to kind.label())))
        val fleets = app.config.fleets
        val pick = _sitExportPick.value
        val devices = sitDevices(win.devices)
        val rows = SitExport.rows(devices, radios, pick, fleets)
        val packed = withContext(Dispatchers.Default) {
            SitTakPackage.pack(
                devices,
                radios,
                win.path,
                win.gnss,
                fleets,
                app.config.watchlist,
                now,
                tag = app.config.takInstallTag,
                callsign = app.config.settings.takCallsign,
                pick = pick,
            )
        } ?: error(sitExportEmpty(kind, radios, pick, fleets, rows.isEmpty(), win.devices))
        return withContext(Dispatchers.Default) {
            SitTakPackage.zip(packed, java.util.UUID.randomUUID().toString(), win.name, now)
        }
    }

    private suspend fun sitExportText(kind: LogExportKind): String {
        publishExport(0.08f, LanguageText.text("ui.gathering.sit"))
        if (kind == LogExportKind.COLLECTION) {
            val now = System.currentTimeMillis()
            val source = app.sits.debriefSource(now)
            val start = source?.startAt ?: (now - DebriefPrompt.WINDOW_MS)
            val end = source?.endAt ?: now
            val collected = collectionFor(source)
            publishExport(0.4f, LanguageText.text("ui.writing.what", mapOf("what" to kind.label())))
            return CollectionHealth.jsonl(collected.first, start, end, full = collected.second)
        }
        val win = sitExportWindow()
        val radios = _sitExportRadios.value
        val custom = RadioBookmarks.labels(app.config.watchlist)
        val notes = RadioBookmarks.notes(app.config.watchlist)
        val mine = RadioBookmarks.mineKeys(app.config.watchlist)
        val fleets = app.config.fleets
        val pick = _sitExportPick.value
        val devices = sitDevices(win.devices)
        val extra = devices.filter { it.attentionNotes(fleets).isNotEmpty() }.map { it.key }.toSet()
        val rows = SitExport.rows(devices, radios, pick, fleets)
        if (kind == LogExportKind.LOG_CSV || kind == LogExportKind.LOG_JSONL) {
            if (rows.isEmpty()) error(sitExportEmpty(kind, radios, pick, fleets, rowsEmpty = true, win.devices))
            publishExport(
                0.4f,
                LanguageText.text(
                    "ui.writing.radios",
                    mapOf("what" to kind.label(), "n" to rows.size.toString()),
                ),
            )
            return withContext(Dispatchers.Default) {
                if (kind == LogExportKind.LOG_CSV) {
                    SitExport.csv(devices, radios, custom, notes, extra, fleets, mine, pick)
                } else {
                    SitExport.jsonl(devices, radios, custom, notes, extra, fleets, mine, pick)
                }
            }
        }
        val pins = SitExport.mapRadios(devices, radios, pick, fleets)
        if (pins.isEmpty()) error(sitExportEmpty(kind, radios, pick, fleets, rows.isEmpty(), win.devices))
        val fmt = GeoExport.formatOf(kind) ?: error(LanguageText.text("ui.pick.map.format"))
        val info = listOf(
            "model=${android.os.Build.MODEL}",
            "release=${android.os.Build.VERSION.RELEASE}",
            "device=${android.os.Build.DEVICE}",
        ).joinToString(",")
        publishExport(
            0.45f,
            LanguageText.text(
                "ui.writing.pins",
                mapOf("what" to kind.label(), "n" to pins.size.toString()),
            ),
        )
        return withContext(Dispatchers.Default) {
            GeoExport.render(
                fmt, pins, emptyMap(), BuildConfig.VERSION_NAME, info,
                customNames = custom,
                observerNotes = notes,
                track = win.path,
                listName = exportListName(pick, win.name),
                onProgress = { done, total ->
                    if (total <= 0) return@render
                    if (done == total || done % 250 == 0) {
                        val pct = 0.50f + 0.45f * done.toFloat() / total.toFloat()
                        kotlinx.coroutines.runBlocking {
                            publishExport(
                            pct,
                            LanguageText.text(
                                "ui.writing.progress",
                                mapOf(
                                    "what" to kind.label(),
                                    "done" to done.toString(),
                                    "total" to total.toString(),
                                ),
                            ),
                        )
                        }
                    }
                },
            )
        }
    }

    fun startExport() {
        if (_export.value.active) return
        val kindNow = _logExportKind.value
        val preparing = if (kindNow == LogExportKind.BLE_PCAP) {
            LanguageText.text("ui.writing.what", mapOf("what" to kindNow.label()))
        } else {
            LanguageText.text("ui.logging.paused.preparing.file")
        }
        viewModelScope.launch {
            pcapNotice = null
            runExport(preparing) {
                val kind = _logExportKind.value
                val radios = _logExportRadios.value
                val pick = _logExportPick.value
                val file = when (kind) {
                    LogExportKind.LOG_CSV -> {
                        val keys = logKeptKeys(radios, pick)
                        app.logs.exportBundle(
                            asJsonl = false,
                            radios = radios,
                            onProgress = logWriteProgress(keys != null),
                            keys = keys,
                        )
                    }
                    LogExportKind.LOG_JSONL -> {
                        val keys = logKeptKeys(radios, pick)
                        app.logs.exportBundle(
                            asJsonl = true,
                            radios = radios,
                            onProgress = logWriteProgress(keys != null),
                            keys = keys,
                        )
                    }
                    LogExportKind.GPX, LogExportKind.KML, LogExportKind.WIGLE -> writeMapExport(kind, radios, pick)
                    LogExportKind.BLE_PCAP -> writeBleLogFile()
                    LogExportKind.GEOJSON, LogExportKind.ATAK, LogExportKind.COLLECTION ->
                        error(LanguageText.text("ui.format.sit.export"))
                }
                val uri: Uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = exportMime()
                    clipData = ClipData.newRawUri("log-export", uri)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, exportSubject(kind))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.onSuccess { intent ->
                val note = pcapNotice
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    share = intent,
                    noticeTitle = note?.let { _logExportKind.value.label() },
                    noticeMessage = note,
                )
            }
        }
    }

    fun startSaveToUri(uri: Uri) {
        if (_export.value.active) return
        val kindNow = _logExportKind.value
        val preparing = if (kindNow == LogExportKind.BLE_PCAP) {
            LanguageText.text("ui.writing.what", mapOf("what" to kindNow.label()))
        } else {
            LanguageText.text("ui.logging.paused.saving.location")
        }
        viewModelScope.launch {
            pcapNotice = null
            runExport(preparing) {
                val kind = _logExportKind.value
                val radios = _logExportRadios.value
                val pick = _logExportPick.value
                when (kind) {
                    LogExportKind.LOG_CSV -> {
                        val keys = logKeptKeys(radios, pick)
                        app.logs.exportToUri(
                            app.contentResolver,
                            uri,
                            asJsonl = false,
                            radios = radios,
                            onProgress = logWriteProgress(keys != null),
                            keys = keys,
                        )
                    }
                    LogExportKind.LOG_JSONL -> {
                        val keys = logKeptKeys(radios, pick)
                        app.logs.exportToUri(
                            app.contentResolver,
                            uri,
                            asJsonl = true,
                            radios = radios,
                            onProgress = logWriteProgress(keys != null),
                            keys = keys,
                        )
                    }
                    LogExportKind.GPX, LogExportKind.KML, LogExportKind.WIGLE -> {
                        val text = mapExportText(kind, radios, pick)
                        withContext(Dispatchers.IO) {
                            app.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                                ?: error(LanguageText.text("ui.could.not.open.location"))
                        }
                    }
                    LogExportKind.BLE_PCAP -> {
                        val bytes = bleLogBytes()
                        withContext(Dispatchers.IO) {
                            app.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                                ?: error(LanguageText.text("ui.could.not.open.location"))
                        }
                    }
                    LogExportKind.GEOJSON, LogExportKind.ATAK, LogExportKind.COLLECTION ->
                        error(LanguageText.text("ui.format.sit.export"))
                }
            }.onSuccess {
                val note = pcapNotice
                _export.value = ExportUi(
                    active = false,
                    progress = 1f,
                    saved = true,
                    noticeTitle = note?.let { _logExportKind.value.label() },
                    noticeMessage = note,
                )
            }
        }
    }

    private fun exportSubject(kind: LogExportKind): String = when (kind) {
        LogExportKind.LOG_CSV -> LanguageText.text("ui.fieldwatch.log.csv")
        LogExportKind.LOG_JSONL -> LanguageText.text("ui.fieldwatch.log.json.lines")
        LogExportKind.GPX -> LanguageText.text("ui.fieldwatch.gpx")
        LogExportKind.KML -> LanguageText.text("ui.fieldwatch.kml")
        LogExportKind.WIGLE -> LanguageText.text("ui.fieldwatch.wigle.csv")
        LogExportKind.BLE_PCAP -> LanguageText.text("export.ble.pcap")
        LogExportKind.GEOJSON, LogExportKind.ATAK, LogExportKind.COLLECTION ->
            error(LanguageText.text("ui.format.sit.export"))
    }

    private suspend fun sitPcapBytes(): ByteArray {
        val id = app.sits.debriefSitId() ?: error(LanguageText.text(BlePcap.NEED_SIT))
        publishExport(0.4f, LanguageText.text("ui.writing.what", mapOf("what" to LogExportKind.BLE_PCAP.label())))
        val outcome = withContext(Dispatchers.IO) {
            app.adverts.exportSit(id, app.config.settings.demoMode)
        }
        return when (outcome) {
            is BlePcapOutcome.Refused -> error(LanguageText.text(outcome.why))
            is BlePcapOutcome.Ready -> {
                pcapNotice = BlePcap.notice(outcome)
                outcome.bytes
            }
        }
    }

    private suspend fun bleLogBytes(): ByteArray {
        val now = System.currentTimeMillis()
        publishExport(0.4f, LanguageText.text("ui.writing.what", mapOf("what" to LogExportKind.BLE_PCAP.label())))
        val outcome = withContext(Dispatchers.IO) {
            app.adverts.exportLog(_blePcapWindow.value, now, app.config.settings.demoMode)
        }
        return when (outcome) {
            is BlePcapOutcome.Refused -> error(LanguageText.text(outcome.why))
            is BlePcapOutcome.Ready -> {
                pcapNotice = BlePcap.notice(outcome)
                outcome.bytes
            }
        }
    }

    private suspend fun writeBleLogFile(): File {
        val bytes = bleLogBytes()
        val dir = File(app.cacheDir, "export").apply { mkdirs() }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val file = File(dir, BlePcap.logName(stamp))
        withContext(Dispatchers.IO) { file.writeBytes(bytes) }
        return file
    }

    private suspend fun writeMapExport(
        kind: LogExportKind,
        radios: LogExportRadios,
        pick: ExportPick,
    ): File {
        val text = mapExportText(kind, radios, pick)
        val fmt = GeoExport.formatOf(kind) ?: error(LanguageText.text("ui.pick.map.format"))
        val dir = File(app.cacheDir, "export").apply { mkdirs() }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val file = File(dir, GeoExport.suggestedName(fmt, stamp, exportPickSlug(pick)))
        withContext(Dispatchers.IO) {
            file.writeText(text)
        }
        return file
    }

    private suspend fun mapExportText(
        kind: LogExportKind,
        radios: LogExportRadios,
        pick: ExportPick,
    ): String {
        val fmt = GeoExport.formatOf(kind) ?: error(LanguageText.text("ui.pick.map.format"))
        val heard = readLogRadios()
        val fleets = app.config.fleets
        val resolved = pick.resolved(fleets)
        val matched = keptLogRadios(heard, radios, resolved, fleets)
        if (!resolved.isAll() && matched.isEmpty()) error(exportNoneNamed(resolved, fleets))
        val kept = withoutMine(matched)
        val pins = kept.filter { it.hasPosition }
        if (pins.isEmpty()) {
            val which = when (radios) {
                LogExportRadios.BOTH -> "ui.no.gps.tagged.radios"
                LogExportRadios.WIFI -> "ui.no.gps.tagged.wifi"
                LogExportRadios.BLE -> "ui.no.gps.tagged.ble"
            }
            error(LanguageText.text(which))
        }
        val info = listOf(
            "model=${android.os.Build.MODEL}",
            "release=${android.os.Build.VERSION.RELEASE}",
            "device=${android.os.Build.DEVICE}",
            "display=${android.os.Build.DISPLAY}",
            "board=${android.os.Build.BOARD}",
            "brand=${android.os.Build.BRAND}",
        ).joinToString(",")
        publishExport(
            0.48f,
            LanguageText.text(
                "ui.writing.pins",
                mapOf("what" to kind.label(), "n" to pins.size.toString()),
            ),
        )
        return withContext(Dispatchers.Default) {
            GeoExport.render(
                fmt, pins, emptyMap(), BuildConfig.VERSION_NAME, info,
                customNames = RadioBookmarks.labels(app.config.watchlist),
                listName = exportListName(pick, "Fieldwatch"),
                onProgress = { done, total ->
                    if (total <= 0) return@render
                    if (done == total || done % 250 == 0) {
                        val pct = 0.50f + 0.45f * done.toFloat() / total.toFloat()
                        kotlinx.coroutines.runBlocking {
                            publishExport(
                            pct,
                            LanguageText.text(
                                "ui.writing.progress",
                                mapOf(
                                    "what" to kind.label(),
                                    "done" to done.toString(),
                                    "total" to total.toString(),
                                ),
                            ),
                        )
                        }
                    }
                },
            )
        }
    }

    private fun exportPickSlug(pick: ExportPick): String {
        val fleets = app.config.fleets
        val resolved = pick.resolved(fleets)
        return if (resolved.isAll()) "" else resolved.slug(fleets)
    }

    private fun exportListName(pick: ExportPick, fallback: String): String {
        val fleets = app.config.fleets
        val resolved = pick.resolved(fleets)
        if (resolved.isAll()) return fallback
        return resolved.label(fleets).ifBlank { fallback }
    }

    private fun exportNoneNamed(pick: ExportPick, fleets: List<Fleet>): String {
        val name = pick.resolved(fleets).label(fleets).ifBlank {
            LanguageText.text("export.signatures.all")
        }
        return LanguageText.text("export.none.named", mapOf("name" to name))
    }

    private fun sitExportEmpty(
        kind: LogExportKind,
        radios: LogExportRadios,
        pick: ExportPick,
        fleets: List<Fleet>,
        rowsEmpty: Boolean,
        before: List<Sighting>,
    ): String {
        val resolved = pick.resolved(fleets)
        val had = if (rowsEmpty) SitExport.rows(before, radios, pick, fleets) else emptyList()
        return when {
            !resolved.isAll() && rowsEmpty && had.isEmpty() -> exportNoneNamed(resolved, fleets)
            rowsEmpty && had.isNotEmpty() -> LanguageText.text("export.omit.mine.empty")
            else -> SitExport.emptyHint(kind, radios)
        }
    }

    private fun sitDevices(devices: List<Sighting>): List<Sighting> {
        val omit = exportOmitKeys()
        return if (omit.isEmpty()) devices else devices.filter { it.key !in omit }
    }

    private fun exportOmitKeys(): Set<String> =
        RadioBookmarks.exportOmitKeys(_exportOmitMine.value, app.config.watchlist)

    /** Null is All signatures and Mine stays in the file. An empty set is refused before this returns. */
    private suspend fun logKeptKeys(radios: LogExportRadios, pick: ExportPick): Set<String>? {
        val omit = exportOmitKeys()
        val fleets = app.config.fleets
        val resolved = pick.resolved(fleets)
        if (resolved.isAll() && omit.isEmpty()) return null
        val matched = keptLogRadios(readLogRadios(), radios, resolved, fleets)
        if (!resolved.isAll() && matched.isEmpty()) error(exportNoneNamed(resolved, fleets))
        return withoutMine(matched).map { it.key }.toSet()
    }

    private fun withoutMine(matched: List<LogRadio>): List<LogRadio> {
        val omit = exportOmitKeys()
        if (omit.isEmpty()) return matched
        val kept = matched.filter { it.key !in omit }
        if (kept.isEmpty() && matched.isNotEmpty()) error(LanguageText.text("export.omit.mine.empty"))
        return kept
    }

    private suspend fun readLogRadios(): List<LogRadio> {
        publishExport(0.02f, LanguageText.text("ui.reading.log.2"))
        return app.logs.readRadios { copied, total ->
            val pct = 0.05f + 0.40f * copied.toFloat() / total.toFloat().coerceAtLeast(1f)
            publishExport(
                pct,
                LanguageText.text(
                    "ui.reading.kb",
                    mapOf(
                        "done" to (copied / 1024).toString(),
                        "total" to (total / 1024).toString(),
                    ),
                ),
            )
        }
    }

    private suspend fun keptLogRadios(
        heard: List<LogRadio>,
        radios: LogExportRadios,
        pick: ExportPick,
        fleets: List<Fleet>,
    ): List<LogRadio> {
        val resolved = pick.resolved(fleets)
        if (resolved.isAll()) return heard.filter { radios.matches(it.kind) }
        val byId = fleets.associateBy { it.id }
        val now = heard.maxOfOrNull { it.lastSeen } ?: System.currentTimeMillis()
        val hits = withContext(Dispatchers.Default) {
            signatures.match(heard.map { it.toSighting() }, fleets, now)
        }
        return heard.filter { radio ->
            radios.matches(radio.kind) && resolved.keeps(hits[radio.key].orEmpty(), byId)
        }
    }

    private fun logWriteProgress(afterMatch: Boolean): suspend (Long, Long) -> Unit = { copied, total ->
        val frac = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val pct = if (afterMatch) 0.45f + 0.55f * frac else frac
        publishExport(
            pct,
            LanguageText.text(
                "ui.writing.kb",
                mapOf(
                    "done" to (copied / 1024).toString(),
                    "total" to (total / 1024).toString(),
                ),
            ),
        )
    }

    fun clearLogs() {
        if (_export.value.active) return
        viewModelScope.launch {
            _export.value = ExportUi(active = true, progress = 0f, message = LanguageText.text("ui.clearing.log"))
            runCatching { app.logs.clear() }
                .onSuccess { count ->
                    app.devices.bumpLogs(count)
                    _export.value = ExportUi(cleared = true, message = LanguageText.text("ui.log.cleared"))
                }
                .onFailure { err ->
                    _export.value = ExportUi(error = err.message ?: LanguageText.text("ui.could.not.clear.log"))
                }
        }
    }

    fun consumeShare() {
        _export.value = _export.value.copy(share = null)
    }

    fun failShare(error: Throwable) {
        _export.value = ExportUi(
            error = ShareFailure.explain(error) ?: LanguageText.text("ui.could.not.open.share"),
        )
    }

    private fun exportError(error: Throwable, fallbackKey: String): String =
        ShareFailure.explain(error) ?: (error.message ?: LanguageText.text(fallbackKey))

    fun consumeExportNotice() {
        val cur = _export.value
        _export.value = if (cur.followUpTitle != null) {
            ExportUi(
                noticeTitle = cur.followUpTitle,
                noticeMessage = cur.followUpMessage,
            )
        } else {
            ExportUi()
        }
    }

    private suspend fun reportCopy(copied: Long, total: Long) {
        val pct = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        publishExport(
            pct,
            LanguageText.text(
                "ui.writing.kb",
                mapOf(
                    "done" to (copied / 1024).toString(),
                    "total" to (total / 1024).toString(),
                ),
            ),
        )
    }

    /**
     * Keeps the percent moving about twice a second while an export is active.
     * Counted work updates [exportReal]. If the integer on screen did not change,
     * the pump adds one point, at most 12 ahead of the real fraction and never
     * past 96. The file write is what carries the bar. The creep only covers a
     * short gap so that gap does not look frozen.
     */
    private fun ensureExportPump() {
        if (exportPump?.isActive == true) return
        exportPump = viewModelScope.launch {
            while (isActive) {
                delay(400)
                val cur = _export.value
                if (!cur.active || cur.spinner) continue
                val real = exportReal
                var shown = maxOf(exportShown, real, cur.progress)
                val cap = minOf(0.96f, real + 0.12f)
                val curPct = (cur.progress * 100f).toInt()
                if ((shown * 100f).toInt() <= curPct && curPct < (cap * 100f).toInt()) {
                    shown = (curPct + 1) / 100f
                }
                exportShown = shown
                val note = exportNote.ifBlank { cur.message }
                if ((shown * 100f).toInt() == curPct && note == cur.message) continue
                _export.value = cur.copy(progress = shown, spinner = false, message = note)
            }
        }
    }

    private suspend fun publishExport(
        progress: Float,
        message: String,
        spinner: Boolean = false,
    ) {
        val next = progress.coerceIn(0f, 1f)
        val fresh = !_export.value.active || next + 0.05f < exportReal
        if (fresh) {
            exportReal = 0f
            exportShown = 0f
            exportPaintNs = 0L
        }
        val noteChanged = message != exportNote
        exportNote = message
        if (next > exportReal) exportReal = next
        ensureExportPump()
        if (spinner) {
            paintExport(maxOf(exportReal, next), message, spinner = true)
            return
        }
        val now = System.nanoTime()
        val due = fresh ||
            next >= 0.999f ||
            (next >= exportShown + 0.01f && now - exportPaintNs >= 80_000_000L) ||
            (noteChanged && now - exportPaintNs >= 80_000_000L)
        if (!due) return
        exportPaintNs = now
        paintExport(maxOf(exportReal, next), message, spinner = false)
    }

    private suspend fun paintExport(progress: Float, message: String, spinner: Boolean) {
        withContext(Dispatchers.Main.immediate) {
            val cur = _export.value
            val shown = if (cur.active) maxOf(cur.progress, progress) else progress
            exportShown = maxOf(exportShown, shown)
            _export.value = ExportUi(
                active = true,
                progress = shown,
                spinner = spinner,
                message = message,
            )
        }
    }

    /** Map a counted list off the main thread and move the bar with it. */
    private suspend fun <T, R> mapRadios(
        items: List<T>,
        from: Float,
        to: Float,
        message: String,
        transform: (T) -> R,
    ): List<R> {
        val n = items.size
        val end = to.coerceIn(0f, 1f)
        val start = from.coerceIn(0f, end)
        if (n == 0) {
            publishExport(end, message)
            return emptyList()
        }
        return withContext(Dispatchers.Default) {
            val out = ArrayList<R>(n)
            val stride = (n / 32).coerceAtLeast(1)
            for (i in items.indices) {
                out += transform(items[i])
                val done = i + 1
                if (done == n || done % stride == 0) {
                    if (!isActive) throw CancellationException()
                    publishExport(start + (end - start) * done / n, message)
                }
            }
            out
        }
    }

    /** PDF layout and pages already report 0..1. Keep that moving, and never backwards. */
    private fun reportPdf(start: Float, span: Float, laying: String, writing: String): (Float) -> Unit {
        var last = start
        return report@{ fraction ->
            val p = fraction.coerceIn(0f, 1f)
            val shown = start + span * p
            if (shown < last + 0.004f && p < 0.999f) return@report
            last = shown
            val msg = if (p < 0.70f) laying else writing
            kotlinx.coroutines.runBlocking { publishExport(shown, msg) }
        }
    }

    private suspend fun <T> runExport(startMessage: String, block: suspend () -> T): Result<T> {
        _export.value = ExportUi(active = true, progress = 0f, message = startMessage)
        return runCatching { block() }.onFailure { err ->
            _export.value = ExportUi(active = false, error = err.message ?: LanguageText.text("ui.export.failed"))
        }
    }

    fun logBytes(): Long = app.logs.totalBytes()

    fun fleetName(id: String): String = app.config.fleets.firstOrNull { it.id == id }?.name ?: id

    fun fleetKind(id: String): SignatureClass? = app.config.fleets.firstOrNull { it.id == id }?.kind

    fun fleetColor(id: String): Int =
        app.config.fleets.firstOrNull { it.id == id }?.colorIndex ?: 0

    fun fleetAttentionNote(id: String): String =
        app.config.fleets.firstOrNull { it.id == id }?.attentionNote.orEmpty()

    fun hasAttention(device: Sighting): Boolean =
        device.fleetIds.any { fleetAttentionNote(it).isNotBlank() }

    fun hasObserverNote(device: Sighting): Boolean =
        watchObserverNoteFor(device.key) != null

    fun fleetHasDecode(id: String): Boolean {
        val fleet = app.config.fleets.firstOrNull { it.id == id } ?: return false
        return SignatureFieldDecoder.marksLiveDecode(fleet)
    }

    fun attentionNotesFor(device: Sighting): List<Pair<String, String>> =
        device.attentionNotes(app.config.fleets)

    fun signatureNotesFor(device: Sighting): List<Pair<String, String>> =
        device.signatureNotes(app.config.fleets)

    fun isWatched(deviceKey: String): Boolean =
        app.config.watchlist.any { it.deviceKey == deviceKey && it.alert }
    fun isFleetWatched(id: String): Boolean = app.config.watchlist.any { it.fleetId == id }

    fun saveSpokenName(fleetId: String, networkName: String, label: String) {
        updateSettings { current ->
            current.copy(spokenNames = SpokenNames.save(current.spokenNames, fleetId, networkName, label))
        }
    }

    fun removeSpokenName(fleetId: String, networkName: String) {
        updateSettings { current ->
            current.copy(spokenNames = SpokenNames.remove(current.spokenNames, fleetId, networkName))
        }
    }

    fun updateSpokenName(id: String, networkName: String, label: String) {
        updateSettings { current ->
            val row = current.spokenNames.firstOrNull { it.id == id } ?: return@updateSettings current
            current.copy(
                spokenNames = SpokenNames.save(current.spokenNames, row.fleetId, networkName, label, id),
            )
        }
    }

    fun deleteSpokenName(id: String) {
        updateSettings { current ->
            current.copy(spokenNames = SpokenNames.delete(current.spokenNames, id))
        }
    }

    fun testWatchBeep() {
        val settings = app.config.settings
        app.alerter.playTestBeep(
            beepOn = settings.alertBeep,
            speakClass = settings.alertVoice,
            voiceWhat = settings.alertVoiceWhat,
            sayWifiName = settings.alertVoiceWifiName,
            sayWifiHidden = settings.alertVoiceWifiHidden,
        )
    }

    companion object {
        private const val FLASH_MS = 1_000L
    }
}

data class BeepSnap(
    val seq: Int = 0,
    val key: String = "",
)

data class HuntUi(
    val active: Boolean = false,
    val device: Sighting? = null,
    val title: String = "",
    val cue: HuntCue = HuntCue.WAITING,
    val peakRssi: Int = -127,
    val samples: List<RssiSample> = emptyList(),
    val lastSeen: Long = 0L,
    /** Where this phone heard the radio during this hunt. */
    val trail: List<GpsSample> = emptyList(),
    /** Where the dot is. A local picture until the walk is placed on a fix. */
    val hereLat: Double? = null,
    val hereLon: Double? = null,
    /** False while the dot is still a local picture. Streets, tiles, and the place corner stay off. */
    val onGlobe: Boolean = false,
    /** Meters. The circle on the dot. Zero hides it. */
    val uncertaintyM: Double = 0.0,
    /** The phone has been tilted. Steps are paused. */
    val holdFlat: Boolean = false,
)
