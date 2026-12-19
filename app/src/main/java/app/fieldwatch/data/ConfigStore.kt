package app.fieldwatch.data

import android.content.Context
import app.fieldwatch.domain.AlertFeed
import app.fieldwatch.domain.AppSettings
import app.fieldwatch.domain.DefaultCatalog
import app.fieldwatch.domain.DroneNear
import app.fieldwatch.domain.FilterEngine
import app.fieldwatch.domain.LIVE_TOUR_REV
import app.fieldwatch.domain.offerLiveTourOnce
import app.fieldwatch.domain.FilterPreset
import app.fieldwatch.domain.FilterState
import app.fieldwatch.domain.Fleet
import app.fieldwatch.domain.MatchRule
import app.fieldwatch.domain.PersistedConfig
import app.fieldwatch.domain.RadioKind
import app.fieldwatch.domain.RemoteIdSwarm
import app.fieldwatch.domain.RuleKind
import app.fieldwatch.domain.SignatureCandidates
import app.fieldwatch.domain.SignatureClass
import app.fieldwatch.domain.SettingsExchange
import app.fieldwatch.domain.SettingsImportResult
import app.fieldwatch.domain.SettingsPack
import app.fieldwatch.domain.SignatureExchange
import app.fieldwatch.domain.SignatureImportResult
import app.fieldwatch.domain.SignaturePack
import app.fieldwatch.domain.StockCatalogUpdateResult
import app.fieldwatch.domain.TakInstall
import app.fieldwatch.domain.WatchTarget
import app.fieldwatch.domain.withOverlayBasemaps
import app.fieldwatch.domain.withRetiredImageryTopo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ConfigStore(context: Context) {
    private val file = File(context.filesDir, "config.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val _config = MutableStateFlow(seed())
    val config: StateFlow<PersistedConfig> = _config.asStateFlow()

    val fleets: List<Fleet> get() = _config.value.fleets
    val filter: FilterState get() = _config.value.filter
    val settings: AppSettings get() = _config.value.settings
    val takInstallTag: String get() = _config.value.takInstallTag
    val presets: List<FilterPreset> get() = _config.value.presets
    val watchlist: List<WatchTarget> get() = _config.value.watchlist

    suspend fun load() = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!file.exists()) {
                val seeded = seed()
                file.writeText(json.encodeToString(seeded))
                _config.value = seeded
                return@withContext
            }
            runCatching {
                json.decodeFromString<PersistedConfig>(file.readText())
            }.onSuccess { loaded ->
                if (loaded.fleets.isEmpty()) {
                    val seeded = seed()
                    file.writeText(json.encodeToString(seeded))
                    _config.value = seeded
                } else {
                    val patched = TakInstall.ensure(patchBuiltIn(loaded)).let {
                        it.copy(settings = AlertFeed.ensure(
                            it.settings.offerLiveTourOnce().withOverlayBasemaps().withRetiredImageryTopo(),
                        ))
                    }
                    _config.value = patched
                    if (patched != loaded) {
                        file.writeText(json.encodeToString(patched))
                    }
                }
            }.onFailure {
                val seeded = seed()
                file.writeText(json.encodeToString(seeded))
                _config.value = seeded
            }
        }
    }

    suspend fun update(transform: (PersistedConfig) -> PersistedConfig) = mutex.withLock {
        writeConfig(transform(_config.value))
    }

    /** Writes first. A failed write leaves the catalog and settings already on the phone. */
    private suspend fun writeConfig(next: PersistedConfig) {
        withContext(Dispatchers.IO) {
            val tmp = File(file.parentFile, "config.tmp")
            tmp.writeText(json.encodeToString(next))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        }
        _config.value = next
    }

    suspend fun restoreDefaults() {
        val cur = _config.value
        val accepted = cur.settings.disclaimerAccepted
        val rev = cur.settings.disclaimerRev
        val tag = cur.takInstallTag
        val feedToken = AlertFeed.cleanToken(cur.settings.alertFeedToken)
        val retired = cur.takLegacySelfRetired
        val logKind = cur.logExportKind
        val sitKind = cur.sitExportKind
        val logClass = cur.logExportClass
        val logFleet = cur.logExportFleet
        val sitClass = cur.sitExportClass
        val sitFleet = cur.sitExportFleet
        val omitMine = cur.exportOmitMine
        update {
            val fresh = seed()
            fresh.copy(
                settings = fresh.settings.copy(
                    disclaimerAccepted = accepted,
                    disclaimerRev = rev,
                    alertFeedToken = feedToken.ifEmpty { fresh.settings.alertFeedToken },
                ),
                takInstallTag = TakInstall.clean(tag).ifEmpty { fresh.takInstallTag },
                takLegacySelfRetired = retired,
                logExportKind = logKind,
                sitExportKind = sitKind,
                logExportClass = logClass,
                logExportFleet = logFleet,
                sitExportClass = sitClass,
                sitExportFleet = sitFleet,
                exportOmitMine = omitMine,
            )
        }
    }

    suspend fun importFleets(incoming: List<Fleet>): SignatureImportResult = mutex.withLock {
        val (merged, result) = SignatureExchange.merge(_config.value.fleets, incoming)
        if (result.error != null || (result.added == 0 && result.merged == 0)) {
            return@withLock result
        }
        writeConfig(_config.value.copy(fleets = merged))
        result
    }

    suspend fun importSettings(pack: SettingsPack): SettingsImportResult {
        var result = SettingsImportResult()
        update { local ->
            val (next, applied) = SettingsExchange.apply(local, pack)
            result = applied
            if (applied.error != null) local else next
        }
        return result
    }

    suspend fun overlayStockCatalog(pack: SignaturePack): StockCatalogUpdateResult = mutex.withLock {
        if (pack.catalogVersion <= 0) {
            return@withLock StockCatalogUpdateResult(error = "This pack has no catalog version.")
        }
        val local = _config.value
        if (pack.catalogVersion <= local.version) {
            return@withLock StockCatalogUpdateResult(
                alreadyLatest = true,
                catalogVersion = local.version,
            )
        }
        val (fleets, overlay) = SignatureExchange.overlayStock(local.fleets, pack.fleets)
        if (overlay.error != null) {
            return@withLock StockCatalogUpdateResult(error = overlay.error)
        }
        writeConfig(local.copy(fleets = fleets, version = pack.catalogVersion))
        overlay.copy(catalogVersion = pack.catalogVersion)
    }

    private fun patchBuiltIn(cfg: PersistedConfig): PersistedConfig {
        val catalog = DefaultCatalog.fleets().associateBy { it.id }
        val next = cfg.fleets.map { fleet ->
            val stock = catalog[fleet.id] ?: return@map fleet
            if (!fleet.builtIn) return@map fleet
            val have = fleet.rules.map { ruleKey(it) }.toSet()
            val missing = stock.rules.filter { ruleKey(it) !in have }
            val renamed = when {
                fleet.id == "fleet-unknown" && fleet.name == "Unknown Fleet" -> stock.name
                fleet.id == "fleet-seos" && fleet.name == "Seos" -> stock.name
                fleet.id == "fleet-target-atrius" && fleet.name == "Target Atrius basket" -> stock.name
                fleet.id == "fleet-airtag" && fleet.name == "Apple AirTags" -> stock.name
                else -> fleet.name
            }
            val notes = if (
                fleet.id == "fleet-target-atrius" &&
                fleet.notes == "Target shopping-basket tag. Dual-labels with generic iBeacon; this row is the store basket."
            ) {
                stock.notes
            } else if (
                fleet.id == "fleet-pebblebee" &&
                fleet.notes == "Pebblebee or Motorola moto tag item finder. A tag you clip to keys or a bag."
            ) {
                stock.notes
            } else {
                fleet.notes
            }
            if (missing.isEmpty() && renamed == fleet.name && notes == fleet.notes) fleet
            else fleet.copy(name = renamed, notes = notes, rules = fleet.rules + missing)
        }
        var presets = cfg.presets.map { preset ->
            if (preset.id == "named" && preset.name == "Named only") {
                preset.copy(name = "Signatures only")
            } else {
                preset
            }
        }
        var fleets = next
        var version = cfg.version
        var filter = cfg.filter
        val hiddenPresetIds = cfg.hiddenPresetIds
        if (version < CATALOG_V2) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V2.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V2
        }
        if (version < CATALOG_V3) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V3.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V3
        }
        if (version < CATALOG_V4) {
            val s = cfg.settings
            fleets = fleets.map { fleet ->
                if (fleet.id !in POLICY_FLEET_IDS) return@map fleet
                fleet.copy(
                    rules = fleet.rules.map { rule ->
                        val on = when (rule.kind) {
                            RuleKind.NAME_CONTAINS, RuleKind.NAME_GLOB -> s.detectSsidKeywords
                            RuleKind.OUI, RuleKind.MAC_PREFIX -> s.detectKnownOuis
                            RuleKind.VENDOR_IE_OUI -> s.detectVendorIes
                            RuleKind.SERVICE_UUID, RuleKind.SERVICE_DATA, RuleKind.MANUFACTURER_ID, RuleKind.MANUFACTURER_DATA ->
                                if (fleet.id == "fleet-raven") s.detectBleRaven else true
                            else -> true
                        }
                        if (rule.enabled == on) rule else rule.copy(enabled = on)
                    },
                )
            }
            version = CATALOG_V4
        }
        if (version < CATALOG_V5) {
            if (cfg.settings.arrivalsOnly && !filter.arrivalsOnly) {
                filter = filter.copy(arrivalsOnly = true)
            }
            version = CATALOG_V5
        }
        if (version < CATALOG_V6) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V6.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V6
        }
        if (version < CATALOG_V7) {
            fleets = fleets.map { fleet ->
                if (fleet.id == "fleet-hobby-ble" && fleet.builtIn && !fleet.enabled) {
                    fleet.copy(enabled = true)
                } else {
                    fleet
                }
            }
            version = CATALOG_V7
        }
        if (version < CATALOG_V8) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) return@map fleet
                val enable = if (fleet.id == "fleet-axon") true else fleet.enabled
                val note = if (fleet.attentionNote.isBlank() && stock.attentionNote.isNotBlank()) {
                    stock.attentionNote
                } else {
                    fleet.attentionNote
                }
                if (enable == fleet.enabled && note == fleet.attentionNote) fleet
                else fleet.copy(enabled = enable, attentionNote = note)
            }
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V8.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V8
        }
        if (version < CATALOG_V9) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V9.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V9
        }
        if (version < CATALOG_V10) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V10.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V10
        }
        if (version < CATALOG_V11) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) return@map fleet
                if (fleet.colorIndex == stock.colorIndex) fleet
                else fleet.copy(colorIndex = stock.colorIndex)
            }
            version = CATALOG_V11
        }
        if (version < CATALOG_V12) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id]
                when {
                    fleet.id == "fleet-unknown" && fleet.builtIn && stock != null ->
                        fleet.copy(
                            enabled = false,
                            minPeers = 0,
                            clusterByOui = false,
                            sequentialMac = false,
                            notes = stock.notes,
                            rules = stock.rules,
                        )
                    fleet.id == "fleet-airtag" && fleet.builtIn ->
                        fleet.copy(
                            rules = fleet.rules.filterNot {
                                it.kind == RuleKind.MANUFACTURER_DATA &&
                                    it.companyId == 0x004C &&
                                    it.dataPrefixHex.filter { ch -> ch.isLetterOrDigit() }
                                        .equals("07", ignoreCase = true)
                            },
                            notes = stock?.notes ?: fleet.notes,
                        )
                    else -> fleet
                }
            }
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V12.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = fleets + extras
            version = CATALOG_V12
        }
        if (version < CATALOG_V13) {
            fleets = fleets.sortedBy { it.name.lowercase() }
            version = CATALOG_V13
        }
        if (version < CATALOG_V14) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V14.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V14
        }
        if (version < CATALOG_V15) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V15.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V15
        }
        if (version < CATALOG_V16) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V16.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V16
        }
        if (version < CATALOG_V17) {
            fleets = fleets.map { fleet ->
                if (fleet.builtIn && !fleet.enabled) fleet.copy(enabled = true) else fleet
            }
            version = CATALOG_V17
        }
        var watchlist = cfg.watchlist.map { target ->
            if (target.fleetId == "fleet-airtag" && target.label == "Apple AirTags") {
                target.copy(label = catalog.getValue("fleet-airtag").name)
            } else {
                target
            }
        }
        if (version < CATALOG_V18) {
            val have = watchlist.mapNotNull { it.fleetId }.toSet()
            val extras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in have }
            if (extras.isNotEmpty()) watchlist = watchlist + extras
            version = CATALOG_V18
        }
        var settings = cfg.settings
        if (version < CATALOG_V19) {
            if (!settings.tagLocation) settings = settings.copy(tagLocation = true)
            version = CATALOG_V19
        }
        if (version < CATALOG_V20) {
            if (!settings.keepScreenOn || !settings.onlineLookup) {
                settings = settings.copy(keepScreenOn = true, onlineLookup = true)
            }
            version = CATALOG_V20
        }
        if (version < CATALOG_V21) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V21.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V21
        }
        if (version < CATALOG_V22) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V22.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V22
        }
        if (version < CATALOG_V23) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V23.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V23
        }
        if (version < CATALOG_V24) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V24.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V24
        }
        if (version < CATALOG_V25) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V25.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V25
        }
        if (version < CATALOG_V26) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) fleet else fleet.copy(kind = stock.kind)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V26
        }
        if (version < CATALOG_V27) {
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            if (filter.classIncludeActive() && filter.namedOnly) {
                filter = filter.copy(namedOnly = false)
            }
            version = CATALOG_V27
        }
        if (version < CATALOG_V28) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) fleet else fleet.copy(kind = stock.kind)
            }
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V28.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V28
        }
        if (version < CATALOG_V29) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) fleet else fleet.copy(kind = stock.kind)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V29
        }
        if (version < CATALOG_V30) {
            fleets = fleets.map { fleet ->
                if (fleet.enabled) fleet else fleet.copy(enabled = true)
            }
            if (filter.useFleetFilter && !filter.excludeSignatures && filter.fleetIds.isNotEmpty()) {
                filter = filter.copy(
                    includeSignatures = true,
                    includeFleetIds = filter.fleetIds,
                    useFleetFilter = false,
                    fleetIds = emptySet(),
                )
            }
            version = CATALOG_V30
        }
        if (version < CATALOG_V31) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V31.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V31
        }
        if (version < CATALOG_V32) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V32.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V32
        }
        if (version < CATALOG_V33) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V33.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V33
        }
        if (version < CATALOG_V34) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) fleet else fleet.copy(kind = stock.kind)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V34
        }
        if (version < CATALOG_V35) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V35.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V35
        }
        if (version < CATALOG_V36) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V36.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V36
        }
        if (version < CATALOG_V37) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V37.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V37
        }
        if (version < CATALOG_V38) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V38.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) return@map fleet
                val note = if (fleet.attentionNote.isBlank() && stock.attentionNote.isNotBlank()) {
                    stock.attentionNote
                } else {
                    fleet.attentionNote
                }
                if (note == fleet.attentionNote) fleet else fleet.copy(attentionNote = note)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V38
        }
        if (version < CATALOG_V39) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V39.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V39
        }
        if (version < CATALOG_V40) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V40.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val refresh = setOf("fleet-tesla", "fleet-mbux", "fleet-audi-mmi", "fleet-gm-hotspot")
            fleets = fleets.map { fleet ->
                if (fleet.id !in refresh || !fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                val keys = fleet.rules.map { ruleKey(it) }.toSet()
                val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                fleet.copy(rules = fleet.rules + extraRules, notes = stock.notes)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V40
        }
        if (version < CATALOG_V41) {
            fleets = fleets.map { fleet ->
                if (fleet.id != "fleet-tesla" && fleet.id != "fleet-ibeacon") return@map fleet
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                val keys = fleet.rules.map { ruleKey(it) }.toSet()
                val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                fleet.copy(rules = fleet.rules + extraRules, notes = stock.notes)
            }
            version = CATALOG_V41
        }
        if (version < CATALOG_V42) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) return@map fleet
                val color = if (fleet.id == "fleet-gopro") stock.colorIndex else fleet.colorIndex
                fleet.copy(kind = stock.kind, colorIndex = color)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V42
        }
        if (version < CATALOG_V43) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V43.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                if (fleet.id != "fleet-dji" || !fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(notes = stock.notes)
            }
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V43
        }
        if (version < CATALOG_V44) {
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V44
        }
        if (version < CATALOG_V45) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                if (fleet.id != "fleet-airtag" && fleet.id != "fleet-apple-device") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(notes = stock.notes)
            }
            version = CATALOG_V45
        }
        if (version < CATALOG_V46) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                if (fleet.id != "fleet-unifi-ap" && fleet.id != "fleet-unifi") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(kind = stock.kind, colorIndex = stock.colorIndex, notes = stock.notes)
            }
            version = CATALOG_V46
        }
        if (version < CATALOG_V47) {
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val custom = presets.filterNot { it.isBuiltIn() }
            presets = stockPresets + custom
            version = CATALOG_V47
        }
        if (version < CATALOG_V48) {
            val leIds = setOf(
                "fleet-axon",
                "fleet-watchguard",
                "fleet-cradlepoint",
                "fleet-airlink",
                "fleet-compex",
                "fleet-novatel",
                "fleet-utility-inc",
            )
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in leIds) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(kind = stock.kind, colorIndex = stock.colorIndex)
            }
            if (SignatureClass.BODYWORN in filter.classes) {
                filter = filter.copy(classes = filter.classes + SignatureClass.LAW_ENFORCEMENT)
            }
            version = CATALOG_V48
        }
        if (version < CATALOG_V49) {
            val campusApIds = setOf(
                "fleet-meraki",
                "fleet-cisco",
                "fleet-aruba",
                "fleet-ruckus",
                "fleet-fortinet",
                "fleet-mist",
                "fleet-sophos",
                "fleet-extreme",
                "fleet-edgecore",
                "fleet-watchguard-ap",
                "fleet-mojo",
            )
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in campusApIds) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(kind = stock.kind, colorIndex = stock.colorIndex, notes = stock.notes)
            }
            version = CATALOG_V49
        }
        if (version < CATALOG_V50) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V50.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val mergeIds = setOf(
                "fleet-glinet",
                "fleet-toyota",
                "fleet-volkswagen",
                "fleet-porsche",
                "fleet-motive",
                "fleet-hp",
                "fleet-att",
            )
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in mergeIds) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                val keys = fleet.rules.map { ruleKey(it) }.toSet()
                val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                fleet.copy(rules = fleet.rules + extraRules, notes = stock.notes)
            }
            version = CATALOG_V50
        }
        if (version < CATALOG_V51) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V51.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V51
        }
        if (version < CATALOG_V52) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V52.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V52
        }
        if (version < CATALOG_V53) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V53.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V53
        }
        if (version < CATALOG_V54) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V54.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V54
        }
        if (version < CATALOG_V55) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V55.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V55
        }
        if (version < CATALOG_V56) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn) return@map fleet
                if (stock.decode != null && fleet.decode == null) {
                    fleet.copy(decode = stock.decode, notes = stock.notes)
                } else {
                    fleet
                }
            }
            version = CATALOG_V56
        }
        if (version < CATALOG_V57) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                if (!fleet.builtIn || stock.decode == null) return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V57
        }
        if (version < CATALOG_V58) {
            fleets = fleets.map { fleet ->
                if (fleet.kind != SignatureClass.BODYWORN) return@map fleet
                fleet.copy(kind = SignatureClass.WEARABLE)
            }
            fun foldBodyworn(state: FilterState): FilterState {
                if (SignatureClass.BODYWORN !in state.classes) return state
                return state.copy(classes = state.classes - SignatureClass.BODYWORN + SignatureClass.WEARABLE)
            }
            filter = foldBodyworn(filter)
            presets = presets.map { preset ->
                val next = foldBodyworn(preset.filter)
                if (next === preset.filter) preset else preset.copy(filter = next)
            }
            version = CATALOG_V58
        }
        if (version < CATALOG_V59) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V59.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V59
        }
        if (version < CATALOG_V60) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V60.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V60
        }
        if (version < CATALOG_V61) {
            fleets = fleets.map { fleet ->
                if (fleet.id != "fleet-govee" || !fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V61
        }
        if (version < CATALOG_V62) {
            fleets = fleets.map { fleet ->
                if (fleet.id != "fleet-nest-weave" || !fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V62
        }
        if (version < CATALOG_V63) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                if (fleet.id != "fleet-fs-ext-battery" && fleet.id != "fleet-flock-cameras") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                val note = if (fleet.attentionNote.isBlank() && stock.attentionNote.isNotBlank()) {
                    stock.attentionNote
                } else {
                    fleet.attentionNote
                }
                fleet.copy(
                    kind = stock.kind,
                    colorIndex = stock.colorIndex,
                    notes = stock.notes,
                    attentionNote = note,
                )
            }
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V63
        }
        if (version < CATALOG_V64) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                if (stock.attentionNote.isBlank()) return@map fleet
                val note = if (fleet.attentionNote.isBlank()) stock.attentionNote else fleet.attentionNote
                if (note == fleet.attentionNote) fleet else fleet.copy(attentionNote = note)
            }
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V64
        }
        if (version < CATALOG_V65) {
            fleets = fleets.map { fleet ->
                if (fleet.builtIn) return@map fleet
                val rules = fleet.rules.map { rule ->
                    if (!rule.enabled) return@map rule
                    if (rule.kind != RuleKind.NAME_GLOB && rule.kind != RuleKind.NAME_CONTAINS) return@map rule
                    if (SignatureCandidates.isOverbroadCreateName(rule.text)) rule.copy(enabled = false)
                    else rule
                }
                if (rules == fleet.rules) fleet else fleet.copy(rules = rules)
            }
            version = CATALOG_V65
        }
        if (version < CATALOG_V66) {
            fleets = fleets.map { fleet ->
                if (fleet.builtIn) return@map fleet
                val rules = fleet.rules.map { rule ->
                    if (!rule.enabled || rule.kind != RuleKind.SERVICE_UUID) return@map rule
                    val hex = rule.text.filter { it.isLetterOrDigit() }.uppercase()
                    if (hex in GENERIC_GATT_UUIDS) rule.copy(enabled = false) else rule
                }
                if (rules == fleet.rules) fleet else fleet.copy(rules = rules)
            }
            version = CATALOG_V66
        }
        if (version < CATALOG_V67) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                if (stock.notes == fleet.notes) fleet else fleet.copy(notes = stock.notes)
            }
            version = CATALOG_V67
        }
        if (version < CATALOG_V68) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                if (stock.notes == fleet.notes) fleet else fleet.copy(notes = stock.notes)
            }
            version = CATALOG_V68
        }
        if (version < CATALOG_V69) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V69.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V69
        }
        if (version < CATALOG_V70) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V70.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V70
        }
        if (version < CATALOG_V71) {
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V71
        }
        if (version < CATALOG_V72) {
            val accessControl = setOf(
                "fleet-seos", "fleet-salto", "fleet-dormakaba", "fleet-paxton",
            )
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in accessControl) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(kind = stock.kind, colorIndex = stock.colorIndex)
            }
            version = CATALOG_V72
        }
        if (version < CATALOG_V73) {
            fleets = fleets.filterNot { it.builtIn && it.id == "fleet-unknown" }
            watchlist = watchlist.filterNot { it.fleetId == "fleet-unknown" }
            version = CATALOG_V73
        }
        if (version < CATALOG_V74) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V74.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V74
        }
        if (version < CATALOG_V75) {
            val stockPresets = FilterEngine().defaultPresets(fleets)
            val stockNames = stockPresets.map { it.name.lowercase() }.toSet()
            val stockFilters = stockPresets.map { it.filter }.toSet()
            val custom = presets.filterNot { it.isBuiltIn() }.filterNot { saved ->
                saved.name.lowercase() in stockNames || saved.filter in stockFilters
            }
            presets = stockPresets + custom
            version = CATALOG_V75
        }
        if (version < CATALOG_V76) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V76.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in TPMS_V76_REFRESH) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V76
        }
        if (version < CATALOG_V77) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V77.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in CATALOG_V77_REFRESH) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(
                    decode = stock.decode,
                    notes = stock.notes,
                    attentionNote = stock.attentionNote,
                    rules = stock.rules,
                )
            }
            val watched = watchlist.map { it.fleetId }.toSet()
            val watchExtras = DefaultCatalog.defaultWatchlist().filter { it.fleetId !in watched }
            if (watchExtras.isNotEmpty()) watchlist = watchlist + watchExtras
            version = CATALOG_V77
        }
        if (version < CATALOG_V78) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V78.mapNotNull { catalog[it] }.filter { it.id !in have }
            fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V78
        }
        if (version < CATALOG_V79) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-remote-id") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode)
            }
            version = CATALOG_V79
        }
        if (version < CATALOG_V80) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id !in setOf("fleet-raven", "fleet-penguin")) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(rules = stock.rules, notes = stock.notes, attentionNote = stock.attentionNote)
            }
            version = CATALOG_V80
        }
        if (version < CATALOG_V81) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-axon") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(rules = stock.rules)
            }
            version = CATALOG_V81
        }
        if (version < CATALOG_V82) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-flock-cameras") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(
                    rules = stock.rules,
                    notes = stock.notes,
                    attentionNote = stock.attentionNote,
                )
            }
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V82.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V82
        }
        if (version < CATALOG_V83) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-penguin") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V83
        }
        if (version < CATALOG_V84) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V84.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V84
        }
        if (version < CATALOG_V85) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-dult") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V85
        }
        if (version < CATALOG_V86) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-dult") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V86
        }
        if (version < CATALOG_V87) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-find-hub") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V87
        }
        if (version < CATALOG_V88) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-remote-id") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V88
        }
        if (version < CATALOG_V89) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V89.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                when (fleet.id) {
                    "fleet-even-g1" -> {
                        val keys = fleet.rules.map { ruleKey(it) }.toSet()
                        val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                        fleet.copy(
                            rules = if (extraRules.isEmpty()) fleet.rules else fleet.rules + extraRules,
                            notes = stock.notes,
                            attentionNote = stock.attentionNote,
                        )
                    }
                    "fleet-liteon-camera-radio" -> {
                        val keys = fleet.rules.map { ruleKey(it) }.toSet()
                        val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                        if (extraRules.isEmpty()) fleet else fleet.copy(rules = fleet.rules + extraRules)
                    }
                    else -> fleet
                }
            }
            if (watchlist.none { it.fleetId == "fleet-rayneo" }) {
                DefaultCatalog.defaultWatchlist().firstOrNull { it.fleetId == "fleet-rayneo" }?.let {
                    watchlist = watchlist + it
                }
            }
            version = CATALOG_V89
        }
        if (version < CATALOG_V90) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V90.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                when (fleet.id) {
                    "fleet-remote-id", "fleet-parrot" -> {
                        val keys = fleet.rules.map { ruleKey(it) }.toSet()
                        val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                        fleet.copy(
                            rules = if (extraRules.isEmpty()) fleet.rules else fleet.rules + extraRules,
                            notes = stock.notes,
                        )
                    }
                    else -> fleet
                }
            }
            val watched = watchlist.mapNotNull { it.fleetId }.toSet()
            val addWatch = DefaultCatalog.defaultWatchlist().filter {
                it.fleetId in ADDED_IN_V90 && it.fleetId !in watched
            }
            if (addWatch.isNotEmpty()) watchlist = watchlist + addWatch
            version = CATALOG_V90
        }
        if (version < CATALOG_V91) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V91.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                when (fleet.id) {
                    "fleet-dji", "fleet-osmo" -> fleet.copy(decode = stock.decode, notes = stock.notes)
                    else -> fleet
                }
            }
            version = CATALOG_V91
        }
        if (version < CATALOG_V92) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn) return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                when (fleet.id) {
                    "fleet-liteon-camera-radio" -> fleet.copy(
                        rules = fleet.rules.filterNot { rule ->
                            rule.kind == RuleKind.OUI &&
                                (rule.text.equals("48:27:EA", ignoreCase = true) ||
                                    rule.text.equals("82:6B:F2", ignoreCase = true))
                        },
                    )
                    "fleet-meta-glasses" -> {
                        val keys = fleet.rules.map { ruleKey(it) }.toSet()
                        val extraRules = stock.rules.filter { ruleKey(it) !in keys }
                        fleet.copy(
                            rules = if (extraRules.isEmpty()) fleet.rules else fleet.rules + extraRules,
                            notes = stock.notes,
                            attentionNote = stock.attentionNote,
                        )
                    }
                    "fleet-axon" -> fleet.copy(notes = stock.notes, attentionNote = stock.attentionNote)
                    else -> fleet
                }
            }
            version = CATALOG_V92
        }
        if (version < CATALOG_V93) {
            fleets = fleets.map { fleet ->
                val stock = catalog[fleet.id] ?: return@map fleet
                catalog93Fleet(fleet, stock)
            }
            version = CATALOG_V93
        }
        if (version < CATALOG_V94) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V94.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V94
        }
        if (version < CATALOG_V95) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-remote-id") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                fleet.copy(decode = stock.decode, notes = stock.notes)
            }
            version = CATALOG_V95
        }
        if (version < CATALOG_V96) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-chipolo") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                if (fleet.notes != "Chipolo item finder (Find Hub / Find My). A tag you clip to keys or a bag.") {
                    return@map fleet
                }
                fleet.copy(notes = stock.notes)
            }
            version = CATALOG_V96
        }
        if (version < CATALOG_V97) {
            val have = fleets.map { it.id }.toSet()
            val extras = ADDED_IN_V97.mapNotNull { catalog[it] }.filter { it.id !in have }
            if (extras.isNotEmpty()) fleets = (fleets + extras).sortedBy { it.name.lowercase() }
            version = CATALOG_V97
        }
        if (version < CATALOG_V98) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-smarttag") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                catalog98SmartTag(fleet, stock)
            }
            version = CATALOG_V98
        }
        if (version < CATALOG_V99) {
            fleets = fleets.map { fleet ->
                if (!fleet.builtIn || fleet.id != "fleet-dji") return@map fleet
                val stock = catalog[fleet.id] ?: return@map fleet
                catalog99Dji(fleet, stock)
            }
            version = CATALOG_V99
        }
        if (version < CATALOG_V100) {
            val migrated = catalog100Migrate(fleets, watchlist, catalog)
            fleets = migrated.first
            watchlist = migrated.second
            version = CATALOG_V100
        }
        if (version < CATALOG_V101 || catalog101Pending(fleets)) {
            val migrated = catalog101Migrate(fleets, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            if (version < CATALOG_V101) version = CATALOG_V101
        }
        if (version < CATALOG_V102) {
            fleets = catalog102Migrate(fleets, catalog)
            version = CATALOG_V102
        }
        if (version < CATALOG_V103) {
            fleets = catalog103Migrate(fleets, catalog)
            version = CATALOG_V103
        }
        if (version < CATALOG_V104) {
            fleets = catalog104Migrate(fleets, catalog)
            version = CATALOG_V104
        }
        if (version < CATALOG_V105) {
            fleets = catalog105Migrate(fleets, catalog)
            version = CATALOG_V105
        }
        if (version < CATALOG_V106) {
            fleets = catalog106Migrate(fleets, catalog)
            version = CATALOG_V106
        }
        if (version < CATALOG_V107) {
            fleets = catalog107Migrate(fleets, catalog)
            version = CATALOG_V107
        }
        if (version < CATALOG_V108) {
            fleets = catalog108Migrate(fleets, catalog)
            version = CATALOG_V108
        }
        if (version < CATALOG_V109) {
            fleets = catalog109Migrate(fleets, catalog)
            version = CATALOG_V109
        }
        if (version < CATALOG_V110) {
            fleets = catalog110Migrate(fleets, catalog)
            version = CATALOG_V110
        }
        if (version < CATALOG_V111) {
            fleets = catalog111Migrate(fleets, catalog)
            version = CATALOG_V111
        }
        if (version < CATALOG_V112) {
            fleets = catalog112Migrate(fleets, catalog)
            version = CATALOG_V112
        }
        if (version < CATALOG_V113) {
            fleets = catalog113Migrate(fleets, catalog)
            version = CATALOG_V113
        }
        if (version < CATALOG_V114 || catalog114Pending(fleets, catalog)) {
            val migrated = catalog114Migrate(fleets, catalog, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            if (version < CATALOG_V114) version = CATALOG_V114
        }
        if (version < CATALOG_V115 || catalog115Pending(fleets, catalog)) {
            fleets = catalog115Migrate(fleets, catalog)
            if (version < CATALOG_V115) version = CATALOG_V115
        }
        if (version < CATALOG_V116) {
            fleets = catalog116Migrate(fleets, catalog)
            version = CATALOG_V116
        }
        if (version < CATALOG_V117) {
            fleets = catalog117Migrate(fleets, catalog)
            version = CATALOG_V117
        }
        if (version < CATALOG_V118) {
            fleets = catalog118Migrate(fleets, catalog)
            version = CATALOG_V118
        }
        if (version < CATALOG_V119) {
            fleets = catalog119Migrate(fleets, catalog)
            version = CATALOG_V119
        }
        if (version < CATALOG_V120) {
            fleets = catalog120Migrate(fleets, catalog)
            version = CATALOG_V120
        }
        if (version < CATALOG_V121) {
            fleets = catalog121Migrate(fleets, catalog)
            version = CATALOG_V121
        }
        if (version < CATALOG_V122) {
            fleets = catalog122Migrate(fleets, catalog)
            version = CATALOG_V122
        }
        if (version < CATALOG_V123) {
            fleets = catalog123Migrate(fleets, catalog)
            version = CATALOG_V123
        }
        if (version < CATALOG_V124) {
            fleets = catalog124Migrate(fleets, catalog)
            version = CATALOG_V124
        }
        if (version < CATALOG_V125) {
            fleets = catalog125Migrate(fleets, catalog)
            version = CATALOG_V125
        }
        if (version < CATALOG_V126) {
            fleets = catalog126Migrate(fleets, catalog)
            version = CATALOG_V126
        }
        if (version < CATALOG_V127) {
            fleets = catalog127Migrate(fleets, catalog)
            version = CATALOG_V127
        }
        if (version < CATALOG_V128) {
            fleets = catalog128Migrate(fleets, catalog)
            version = CATALOG_V128
        }
        if (version < CATALOG_V129) {
            fleets = catalog129Migrate(fleets, catalog)
            version = CATALOG_V129
        }
        if (version < CATALOG_V130) {
            val migrated = catalog130Migrate(fleets, catalog, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            version = CATALOG_V130
        }
        if (version < CATALOG_V131) {
            fleets = catalog131Migrate(fleets, catalog)
            version = CATALOG_V131
        }
        if (version < CATALOG_V132) {
            val migrated = catalog132Migrate(fleets, catalog, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            version = CATALOG_V132
        }
        if (version < CATALOG_V133) {
            fleets = catalog133Migrate(fleets, catalog)
            version = CATALOG_V133
        }
        if (version < CATALOG_V134) {
            fleets = catalog134Migrate(fleets, catalog)
            version = CATALOG_V134
        }
        if (version < CATALOG_V135) {
            fleets = catalog135Migrate(fleets, catalog)
            version = CATALOG_V135
        }
        if (version < CATALOG_V136) {
            val migrated = catalog136Migrate(fleets, catalog, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            version = CATALOG_V136
        }
        if (version < CATALOG_V137) {
            fleets = catalog137Migrate(fleets, catalog)
            version = CATALOG_V137
        }
        if (version < CATALOG_V138) {
            val migrated = catalog138Migrate(fleets, catalog, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            version = CATALOG_V138
        }
        if (version < CATALOG_V139) {
            fleets = catalog139Migrate(fleets, catalog)
            version = CATALOG_V139
        }
        if (version < CATALOG_V140) {
            fleets = catalog140Migrate(fleets, catalog)
            version = CATALOG_V140
        }
        if (version < CATALOG_V141) {
            fleets = catalog141Migrate(fleets, catalog)
            settings = catalog141Settings(settings)
            version = CATALOG_V141
        }
        if (version < CATALOG_V142) {
            fleets = catalog142Migrate(fleets, catalog)
            version = CATALOG_V142
        }
        if (version < CATALOG_V143) {
            fleets = catalog143Migrate(fleets, catalog)
            version = CATALOG_V143
        }
        if (version < CATALOG_V144) {
            fleets = catalog144Migrate(fleets, catalog)
            version = CATALOG_V144
        }
        if (version < CATALOG_V145) {
            fleets = catalog145Migrate(fleets, catalog)
            if (fleets.none { it.id == "fleet-scentair" }) {
                watchlist = watchlist.filterNot { it.fleetId == "fleet-scentair" }
            }
            version = CATALOG_V145
        }
        if (version < CATALOG_V146) {
            fleets = catalog146Migrate(fleets, catalog)
            version = CATALOG_V146
        }
        if (version < CATALOG_V147) {
            fleets = catalog147Migrate(fleets, catalog)
            version = CATALOG_V147
        }
        if (version < CATALOG_V148) {
            fleets = catalog148Migrate(fleets, catalog)
            version = CATALOG_V148
        }
        if (version < CATALOG_V149) {
            fleets = catalog149Migrate(fleets, catalog)
            version = CATALOG_V149
        }
        if (version < CATALOG_V150) {
            fleets = catalog150Migrate(fleets, catalog)
            version = CATALOG_V150
        }
        if (version < CATALOG_V151) {
            fleets = catalog151Migrate(fleets, catalog)
            version = CATALOG_V151
        }
        if (version < CATALOG_V152) {
            fleets = catalog152Migrate(fleets, catalog)
            version = CATALOG_V152
        }
        if (version < CATALOG_V153) {
            fleets = catalog153Migrate(fleets, catalog)
            version = CATALOG_V153
        }
        if (version < CATALOG_V154) {
            fleets = catalog154Migrate(fleets, catalog)
            version = CATALOG_V154
        }
        if (version < CATALOG_V155) {
            val migrated = catalog155Migrate(fleets, catalog, watchlist)
            fleets = migrated.first
            watchlist = migrated.second
            version = CATALOG_V155
        }
        if (version < CATALOG_V156) {
            fleets = catalog156Migrate(fleets, catalog)
            version = CATALOG_V156
        }
        if (version < CATALOG_V157) {
            fleets = catalog157Migrate(fleets, catalog)
            version = CATALOG_V157
        }
        if (version < CATALOG_V158) {
            fleets = catalog158Migrate(fleets, catalog)
            version = CATALOG_V158
        }
        if (version < CATALOG_V159) {
            fleets = catalog159Migrate(fleets, catalog)
            version = CATALOG_V159
        }
        if (version < CATALOG_V160) {
            fleets = catalog160Migrate(fleets, catalog)
            version = CATALOG_V160
        }
        if (version < CATALOG_V161) {
            fleets = catalog161Migrate(fleets, catalog)
            version = CATALOG_V161
        }
        if (version < CATALOG_V162) {
            fleets = catalog162Migrate(fleets, catalog)
            version = CATALOG_V162
        }
        if (version < CATALOG_V163) {
            fleets = catalog163Migrate(fleets, catalog)
            version = CATALOG_V163
        }
        if (version < CATALOG_V164) {
            fleets = catalog164Migrate(fleets, catalog)
            version = CATALOG_V164
        }
        if (version < CATALOG_V165) {
            fleets = catalog165Migrate(fleets, catalog)
            version = CATALOG_V165
        }
        if (version < CATALOG_V166) {
            fleets = catalog166Migrate(fleets, catalog)
            version = CATALOG_V166
        }
        if (version < CATALOG_V167) {
            fleets = catalog167Migrate(fleets, catalog)
            version = CATALOG_V167
        }
        if (version < CATALOG_V168) {
            fleets = catalog168Migrate(fleets, catalog)
            version = CATALOG_V168
        }
        if (version < CATALOG_V169) {
            fleets = catalog169Migrate(fleets, catalog)
            version = CATALOG_V169
        }
        if (version < CATALOG_V170) {
            fleets = catalog170Migrate(fleets, catalog)
            version = CATALOG_V170
        }
        if (!settings.darkTheme) settings = settings.copy(darkTheme = true)
        if (settings.scanControlsExpanded) settings = settings.copy(scanControlsExpanded = false)
        settings = DroneNear.clamp(RemoteIdSwarm.clamp(settings))
        presets = presets.filterNot { it.isBuiltIn() && it.id in hiddenPresetIds }
            .distinctBy { it.id }
        val fleetsChanged = fleets != cfg.fleets
        val presetsChanged = presets != cfg.presets
        val versionChanged = version != cfg.version
        val filterChanged = filter != cfg.filter
        val watchChanged = watchlist != cfg.watchlist
        val settingsChanged = settings != cfg.settings
        val hiddenChanged = hiddenPresetIds != cfg.hiddenPresetIds
        return when {
            !fleetsChanged && !presetsChanged && !versionChanged && !filterChanged &&
                !watchChanged && !settingsChanged && !hiddenChanged -> cfg
            else -> cfg.copy(
                version = version,
                fleets = fleets,
                presets = presets,
                filter = filter,
                watchlist = watchlist,
                settings = settings,
                hiddenPresetIds = hiddenPresetIds,
            )
        }
    }

    private fun ruleKey(rule: MatchRule): String =
        listOf(rule.kind.name, rule.text.uppercase(), rule.companyId, rule.dataPrefixHex.uppercase(), rule.radio?.name.orEmpty())
            .joinToString("|")

    private fun seed(): PersistedConfig {
        val fleets = DefaultCatalog.fleets()
        return PersistedConfig(
            version = CATALOG_VERSION,
            fleets = fleets,
            filter = FilterState(),
            presets = FilterEngine().defaultPresets(fleets),
            watchlist = DefaultCatalog.defaultWatchlist(),
            settings = AlertFeed.ensure(AppSettings(liveTourRev = LIVE_TOUR_REV)),
            takInstallTag = TakInstall.newTag(),
            takLegacySelfRetired = true,
        )
    }

    companion object {
        /** Stock catalog generation. Settings footer and the GitHub pack use this. */
        const val CATALOG_VERSION = 170
        private const val CATALOG_V2 = 2
        private const val CATALOG_V3 = 3
        private const val CATALOG_V4 = 4
        private const val CATALOG_V5 = 5
        private const val CATALOG_V6 = 6
        private const val CATALOG_V7 = 7
        private const val CATALOG_V8 = 8
        private const val CATALOG_V9 = 9
        private const val CATALOG_V10 = 10
        private const val CATALOG_V11 = 11
        private const val CATALOG_V12 = 12
        private const val CATALOG_V13 = 13
        private const val CATALOG_V14 = 14
        private const val CATALOG_V15 = 15
        private const val CATALOG_V16 = 16
        private const val CATALOG_V17 = 17
        private const val CATALOG_V18 = 18
        private const val CATALOG_V19 = 19
        private const val CATALOG_V20 = 20
        private const val CATALOG_V21 = 21
        private const val CATALOG_V22 = 22
        private const val CATALOG_V23 = 23
        private const val CATALOG_V24 = 24
        private const val CATALOG_V25 = 25
        private const val CATALOG_V26 = 26
        private const val CATALOG_V27 = 27
        private const val CATALOG_V28 = 28
        private const val CATALOG_V29 = 29
        private const val CATALOG_V30 = 30
        private const val CATALOG_V31 = 31
        private const val CATALOG_V32 = 32
        private const val CATALOG_V33 = 33
        private const val CATALOG_V34 = 34
        private const val CATALOG_V35 = 35
        private const val CATALOG_V36 = 36
        private const val CATALOG_V37 = 37
        private const val CATALOG_V38 = 38
        private const val CATALOG_V39 = 39
        private const val CATALOG_V40 = 40
        private const val CATALOG_V41 = 41
        private const val CATALOG_V42 = 42
        private const val CATALOG_V43 = 43
        private const val CATALOG_V44 = 44
        private const val CATALOG_V45 = 45
        private const val CATALOG_V46 = 46
        private const val CATALOG_V47 = 47
        private const val CATALOG_V48 = 48
        private const val CATALOG_V49 = 49
        private const val CATALOG_V50 = 50
        private const val CATALOG_V51 = 51
        private const val CATALOG_V52 = 52
        private const val CATALOG_V53 = 53
        private const val CATALOG_V54 = 54
        private const val CATALOG_V55 = 55
        private const val CATALOG_V56 = 56
        private const val CATALOG_V57 = 57
        private const val CATALOG_V58 = 58
        private const val CATALOG_V59 = 59
        private const val CATALOG_V60 = 60
        private const val CATALOG_V61 = 61
        private const val CATALOG_V62 = 62
        private const val CATALOG_V63 = 63
        private const val CATALOG_V64 = 64
        private const val CATALOG_V65 = 65
        private const val CATALOG_V66 = 66
        private const val CATALOG_V67 = 67
        private const val CATALOG_V68 = 68
        private const val CATALOG_V69 = 69
        private const val CATALOG_V70 = 70
        private const val CATALOG_V71 = 71
        private const val CATALOG_V72 = 72
        private const val CATALOG_V73 = 73
        private const val CATALOG_V74 = 74
        private const val CATALOG_V75 = 75
        private const val CATALOG_V76 = 76
        private const val CATALOG_V77 = 77
        private const val CATALOG_V78 = 78
        private const val CATALOG_V79 = 79
        private const val CATALOG_V80 = 80
        private const val CATALOG_V81 = 81
        private const val CATALOG_V82 = 82
        private const val CATALOG_V83 = 83
        private const val CATALOG_V84 = 84
        private const val CATALOG_V85 = 85
        private const val CATALOG_V86 = 86
        private const val CATALOG_V87 = 87
        private const val CATALOG_V88 = 88
        private const val CATALOG_V89 = 89
        private const val CATALOG_V90 = 90
        private const val CATALOG_V91 = 91
        private const val CATALOG_V92 = 92
        private const val CATALOG_V93 = 93
        private const val CATALOG_V94 = 94
        private const val CATALOG_V95 = 95
        private const val CATALOG_V96 = 96
        private const val CATALOG_V97 = 97
        private const val CATALOG_V98 = 98
        private const val CATALOG_V99 = 99
        private const val CATALOG_V100 = 100
        private const val CATALOG_V101 = 101
        private const val CATALOG_V102 = 102
        private const val CATALOG_V103 = 103
        private const val CATALOG_V104 = 104
        private const val CATALOG_V105 = 105
        private const val CATALOG_V106 = 106
        private const val CATALOG_V107 = 107
        private const val CATALOG_V108 = 108
        private const val CATALOG_V109 = 109
        private const val CATALOG_V110 = 110
        private const val CATALOG_V111 = 111
        private const val CATALOG_V112 = 112
        private const val CATALOG_V113 = 113
        private const val CATALOG_V114 = 114
        private const val CATALOG_V115 = 115
        private const val CATALOG_V116 = 116
        private const val CATALOG_V117 = 117
        private const val CATALOG_V118 = 118
        private const val CATALOG_V119 = 119
        private const val CATALOG_V120 = 120
        private const val CATALOG_V121 = 121
        private const val CATALOG_V122 = 122
        private const val CATALOG_V123 = 123
        private const val CATALOG_V124 = 124
        private const val CATALOG_V125 = 125
        private const val CATALOG_V126 = 126
        private const val CATALOG_V127 = 127
        private const val CATALOG_V128 = 128
        private const val CATALOG_V129 = 129
        private const val CATALOG_V130 = 130
        private const val CATALOG_V131 = 131
        private const val CATALOG_V132 = 132
        private const val CATALOG_V133 = 133
        private const val CATALOG_V134 = 134
        private const val CATALOG_V135 = 135
        private const val CATALOG_V136 = 136
        private const val CATALOG_V137 = 137
        private const val CATALOG_V138 = 138
        private const val CATALOG_V139 = 139
        private const val CATALOG_V140 = 140
        private const val CATALOG_V141 = 141
        private const val CATALOG_V142 = 142
        private const val CATALOG_V143 = 143
        private const val CATALOG_V144 = 144
        private const val CATALOG_V145 = 145
        private const val CATALOG_V146 = 146
        private const val CATALOG_V147 = 147
        private const val CATALOG_V148 = 148
        private const val CATALOG_V149 = 149
        private const val CATALOG_V150 = 150
        private const val CATALOG_V151 = 151
        private const val CATALOG_V152 = 152
        private const val CATALOG_V153 = 153
        private const val CATALOG_V154 = 154
        private const val CATALOG_V155 = 155
        private const val CATALOG_V156 = 156
        private const val CATALOG_V157 = 157
        private const val CATALOG_V158 = 158
        private const val CATALOG_V159 = 159
        private const val CATALOG_V160 = 160
        private const val CATALOG_V161 = 161
        private const val CATALOG_V162 = 162
        private const val CATALOG_V163 = 163
        private const val CATALOG_V164 = 164
        private const val CATALOG_V165 = 165
        private const val CATALOG_V166 = 166
        private const val CATALOG_V167 = 167
        private const val CATALOG_V168 = 168
        private const val CATALOG_V169 = 169
        private const val CATALOG_V170 = CATALOG_VERSION
        private val GENERIC_GATT_UUIDS = setOf("180A", "180D", "180F")
        private val POLICY_FLEET_IDS = setOf(
            "fleet-flock-cameras",
            "fleet-liteon-camera-radio",
            "fleet-raven",
            "fleet-fs-ext-battery",
            "fleet-penguin",
            "fleet-pigvision",
        )
        private val ADDED_IN_V2 = listOf(
            "fleet-chipolo",
            "fleet-pebblebee",
            "fleet-verkada",
            "fleet-vigilant",
            "fleet-eufy",
            "fleet-wyze",
            "fleet-ring",
            "fleet-arlo",
            "fleet-nest",
            "fleet-tapo",
            "fleet-reolink",
            "fleet-hikvision",
            "fleet-dahua",
        )
        private val ADDED_IN_V3 = listOf(
            "fleet-meshtastic",
            "fleet-helium",
            "fleet-genetec",
            "fleet-rekor",
            "fleet-axon",
            "fleet-avigilon",
            "fleet-axis",
            "fleet-unifi",
        )
        private val ADDED_IN_V6 = listOf(
            "fleet-hobby-ble",
        )
        private val ADDED_IN_V8 = listOf(
            "fleet-watchguard",
            "fleet-meta-glasses",
            "fleet-snap-spectacles",
        )
        private val ADDED_IN_V9 = listOf(
            "fleet-hak5-pineapple",
            "fleet-flipper",
            "fleet-pwnagotchi",
            "fleet-marauder",
        )
        private val ADDED_IN_V10 = listOf(
            "fleet-porkchop",
        )
        private val ADDED_IN_V12 = listOf(
            "fleet-apple-device",
            "fleet-apple-audio",
            "fleet-microsoft",
        )
        private val ADDED_IN_V14 = listOf(
            "fleet-tesla",
            "fleet-google",
            "fleet-sony",
            "fleet-bose",
            "fleet-garmin",
            "fleet-amazon",
            "fleet-fitbit",
            "fleet-oura",
            "fleet-logitech",
            "fleet-jbl",
            "fleet-sonos",
            "fleet-gopro",
            "fleet-dji",
        )
        private val ADDED_IN_V15 = listOf(
            "fleet-netgear",
            "fleet-tplink",
            "fleet-asus",
            "fleet-linksys",
            "fleet-eero",
            "fleet-google-wifi",
            "fleet-dlink",
            "fleet-belkin",
            "fleet-xfinity",
            "fleet-spectrum",
            "fleet-att",
            "fleet-verizon",
            "fleet-starlink",
            "fleet-meraki",
            "fleet-glinet",
        )
        private val ADDED_IN_V16 = listOf(
            "fleet-unifi-ap",
        )
        private val ADDED_IN_V21 = listOf(
            "fleet-nest-thermostat",
            "fleet-ecobee",
            "fleet-sensi",
            "fleet-honeywell-home",
        )
        private val ADDED_IN_V22 = listOf(
            "fleet-nest-weave",
        )
        private val ADDED_IN_V23 = listOf(
            "fleet-haiku",
            "fleet-tuya",
            "fleet-seos",
            "fleet-myq",
            "fleet-chevrolet",
            "fleet-rivian",
            "fleet-govee",
            "fleet-hp",
            "fleet-mbux",
            "fleet-motive",
        )
        private val ADDED_IN_V24 = listOf(
            "fleet-august",
            "fleet-schlage",
            "fleet-nuki",
            "fleet-salto",
            "fleet-dormakaba",
            "fleet-lockly",
            "fleet-kevo",
            "fleet-master-lock",
            "fleet-igloohome",
            "fleet-tedee",
            "fleet-paxton",
            "fleet-kwikset",
        )
        private val ADDED_IN_V25 = listOf(
            "fleet-ibeacon",
            "fleet-minew",
            "fleet-estimote",
            "fleet-kontakt",
        )
        private val ADDED_IN_V28 = listOf(
            "fleet-goodyear",
            "fleet-schrader",
            "fleet-pacific-tpms",
            "fleet-huf",
            "fleet-fobo",
            "fleet-ruuvi",
            "fleet-bluemaestro",
            "fleet-sensorpush",
            "fleet-samsara",
        )
        private val ADDED_IN_V31 = listOf(
            "fleet-pokemon-go-plus",
            "fleet-hatch",
            "fleet-bhyve",
            "fleet-fieldy",
            "fleet-plaud",
            "fleet-retail-led-sign",
            "fleet-esl",
        )
        private val ADDED_IN_V32 = listOf(
            "fleet-unifi-protect",
            "fleet-tesla-tstpms",
            "fleet-radiacode",
            "fleet-lg-webos",
            "fleet-nespresso",
            "fleet-epson",
            "fleet-shokz",
        )
        private val ADDED_IN_V33 = listOf(
            "fleet-remote-id",
            "fleet-skydio",
            "fleet-autel",
            "fleet-parrot",
            "fleet-hoverair",
            "fleet-cradlepoint",
            "fleet-airlink",
        )
        private val ADDED_IN_V35 = listOf(
            "fleet-cisco",
            "fleet-aruba",
            "fleet-ruckus",
            "fleet-fortinet",
            "fleet-mikrotik",
            "fleet-engenius",
            "fleet-zyxel",
            "fleet-peplink",
            "fleet-openwrt",
            "fleet-arris",
        )
        private val ADDED_IN_V36 = listOf(
            "fleet-mist",
            "fleet-tmobile",
            "fleet-humax",
            "fleet-sagemcom",
            "fleet-arcadyan",
            "fleet-askey",
            "fleet-calix",
            "fleet-nokia",
            "fleet-airties",
            "fleet-tenda",
            "fleet-sercomm",
            "fleet-luxul",
            "fleet-sophos",
            "fleet-aumovio",
            "fleet-centurylink",
            "fleet-gm-hotspot",
            "fleet-audi-mmi",
        )
        private val ADDED_IN_V37 = listOf(
            "fleet-extreme",
            "fleet-adtran",
            "fleet-cambium",
            "fleet-trendnet",
            "fleet-cudy",
            "fleet-snapav",
            "fleet-vantiva",
            "fleet-hitron",
            "fleet-actiontec",
            "fleet-buffalo",
            "fleet-grandstream",
            "fleet-edgecore",
            "fleet-watchguard-ap",
            "fleet-mojo",
            "fleet-winegard",
            "fleet-inseego",
            "fleet-synology",
        )
        private val ADDED_IN_V38 = listOf(
            "fleet-compex",
            "fleet-novatel",
            "fleet-utility-inc",
        )
        private val ADDED_IN_V39 = listOf(
            "fleet-fast-pair",
        )
        private val ADDED_IN_V40 = listOf(
            "fleet-ford",
            "fleet-honda",
            "fleet-hyundai",
            "fleet-toyota",
            "fleet-nissan",
            "fleet-subaru",
            "fleet-bmw",
            "fleet-volkswagen",
            "fleet-porsche",
            "fleet-jlr",
            "fleet-byd",
        )
        private val ADDED_IN_V43 = listOf(
            "fleet-osmo",
            "fleet-insta360",
        )
        private val ADDED_IN_V50 = listOf(
            "fleet-ruijie",
            "fleet-dwnet",
            "fleet-wavlink",
            "fleet-peoplenet",
            "fleet-uconnect",
            "fleet-carplay",
        )
        private val ADDED_IN_V51 = listOf(
            "fleet-roku",
        )
        private val ADDED_IN_V52 = listOf(
            "fleet-franklin",
        )
        private val ADDED_IN_V53 = listOf(
            "fleet-samsung-appliance",
            "fleet-ecowater",
        )
        private val ADDED_IN_V54 = listOf(
            "fleet-carlink",
        )
        private val ADDED_IN_V55 = listOf(
            "fleet-target-atrius",
        )
        private val ADDED_IN_V59 = listOf(
            "fleet-phone-hotspot",
            "fleet-huawei",
            "fleet-plume",
        )
        private val ADDED_IN_V60 = listOf(
            "fleet-honeywell-xenon-hc",
            "fleet-omron",
            "fleet-withings",
            "fleet-dexcom",
        )
        private val ADDED_IN_V69 = listOf(
            "fleet-bluetoad",
        )
        private val ADDED_IN_V70 = listOf(
            "fleet-bliptrack",
            "fleet-hanwha-wisenet",
            "fleet-uniview",
            "fleet-rhombus",
            "fleet-meshcore",
            "fleet-gotenna",
            "fleet-sensecap",
            "fleet-rak-wisgate",
            "fleet-ghostesp",
            "fleet-bruce",
        )
        private val ADDED_IN_V74 = listOf(
            "fleet-digital-ally",
            "fleet-reveal-media",
            "fleet-wolfcom",
            "fleet-panasonic-ipro",
            "fleet-limitless",
            "fleet-bee",
            "fleet-omi",
            "fleet-friend-pendant",
            "fleet-brilliant-frame",
            "fleet-even-g1",
            "fleet-hayden-ai",
            "fleet-miovision",
            "fleet-tattile",
            "fleet-lvt",
        )
        private val ADDED_IN_V76 = listOf(
            "fleet-tpms-ble",
            "fleet-sytpms",
            "fleet-tirecheck",
            "fleet-tpms-service",
        )
        private val TPMS_V76_REFRESH = setOf(
            "fleet-goodyear",
            "fleet-schrader",
            "fleet-pacific-tpms",
            "fleet-huf",
            "fleet-fobo",
            "fleet-tesla-tstpms",
        )
        private val ADDED_IN_V77 = listOf(
            "fleet-vuzix",
        )
        private val CATALOG_V77_REFRESH = setOf(
            "fleet-flock-cameras",
            "fleet-fs-ext-battery",
            "fleet-penguin",
            "fleet-raven",
            "fleet-remote-id",
            "fleet-meta-glasses",
            "fleet-snap-spectacles",
            "fleet-axon",
        )
        private val ADDED_IN_V82 = listOf(
            "fleet-liteon-camera-radio",
        )
        private val ADDED_IN_V78 = listOf(
            "fleet-find-hub",
        )
        private val ADDED_IN_V84 = listOf(
            "fleet-dult",
        )
        private val ADDED_IN_V89 = listOf(
            "fleet-rayneo",
        )
        private val ADDED_IN_V90 = listOf(
            "fleet-tello",
            "fleet-potensic",
            "fleet-holystone",
            "fleet-hubsan",
            "fleet-yuneec",
            "fleet-swellpro",
            "fleet-crazyflie",
        )
        private val ADDED_IN_V91 = listOf(
            "fleet-dji-power",
        )
        private val ADDED_IN_V94 = listOf(
            "fleet-polar",
        )
        private val ADDED_IN_V97 = listOf(
            "fleet-bitchat",
        )
    }
}

/**
 * Catalog 93 drops loose Flock and Penguin names, Silicon Labs prefixes on
 * FS Ext Battery, and the unassigned LiteOn prefix. A rule the operator added
 * with different text stays. Stock notes are copied so the editor matches.
 */
internal fun catalog93Fleet(fleet: Fleet, stock: Fleet): Fleet {
    if (!fleet.builtIn || fleet.id != stock.id) return fleet
    val rules = fleet.rules.filterNot { rule ->
        when (fleet.id) {
            "fleet-flock-cameras" ->
                (rule.kind == RuleKind.NAME_CONTAINS && rule.text.uppercase() in FLOCK_LOOSE_NAMES) ||
                    (rule.kind == RuleKind.NAME_GLOB && rule.text == "Flock-??????")
            "fleet-penguin" ->
                rule.kind == RuleKind.NAME_CONTAINS && rule.text.equals("Penguin", true) ||
                    rule.kind == RuleKind.NAME_GLOB && rule.text.equals("Penguin*", true)
            "fleet-fs-ext-battery" ->
                (rule.kind == RuleKind.OUI && rule.text.uppercase() in FS_EXT_SILABS_OUIS) ||
                    (rule.kind == RuleKind.NAME_GLOB && rule.text.equals("FS_*", true))
            "fleet-liteon-camera-radio" ->
                rule.kind == RuleKind.OUI && rule.text.equals("B8:35:32", true)
            else -> false
        }
    }
    return when (fleet.id) {
        "fleet-flock-cameras", "fleet-penguin", "fleet-fs-ext-battery", "fleet-liteon-camera-radio" ->
            fleet.copy(
                rules = rules,
                notes = stock.notes,
                attentionNote = stock.attentionNote,
            )
        else -> fleet
    }
}

private val FS_EXT_SILABS_OUIS = setOf(
    "04:0D:84", "1C:34:F1", "38:5B:44", "94:34:69", "B4:E3:F9", "F0:82:C0",
)

private val FLOCK_LOOSE_NAMES = setOf("FLOCK", "FLCK", "CONDOR", "FALCON", "SPARROW")

private const val SMARTTAG_NOTES_BEFORE_V98 =
    "Samsung SmartTag / SmartTag+ item finder. Addresses often rotate."

private const val DJI_NOTES_BEFORE_V99 =
    "DJI aircraft, controller, or setup Wi-Fi. Handheld Osmo cameras are the Osmo row. " +
        "Power stations named Power2000 are the DJI Power row. " +
        "In-flight digital license plate is the Remote ID row."

internal val ADDED_IN_V100 = listOf(
    "fleet-elrs",
    "fleet-xiaomi-mihome",
    "fleet-ezviz",
)

/**
 * Catalog 100 adds ExpressLRS, Xiaomi Mi Home, and EZVIZ when those ids are
 * missing. A custom row with the same id stays. ExpressLRS is a drone, so it
 * is bookmarked once. Xiaomi and EZVIZ are not.
 */
internal fun catalog100Migrate(
    fleets: List<Fleet>,
    watchlist: List<WatchTarget>,
    stock: Map<String, Fleet>,
): Pair<List<Fleet>, List<WatchTarget>> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V100.mapNotNull { stock[it] }.filter { it.id !in have }
    val nextFleets = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    val watched = watchlist.mapNotNull { it.fleetId }.toSet()
    val addWatch = DefaultCatalog.defaultWatchlist().filter {
        it.fleetId in ADDED_IN_V100 && it.fleetId !in watched
    }
    val nextWatch = if (addWatch.isEmpty()) watchlist else watchlist + addWatch
    return nextFleets to nextWatch
}

/**
 * True when a built-in Novatel or Hatch row still has the catalog 101 address,
 * or the built-in Novatel row has no rules left. Update stock catalog on an
 * older app can save catalog 101 and leave those rows in place.
 */
internal fun catalog101Pending(fleets: List<Fleet>): Boolean =
    fleets.any { fleet ->
        if (!fleet.builtIn) return@any false
        when (fleet.id) {
            "fleet-novatel" -> fleet.rules.isEmpty() || fleet.rules.any { rule ->
                rule.kind == RuleKind.OUI && rule.text.equals("28:80:A2", true)
            }
            "fleet-hatch" -> fleet.rules.any { rule ->
                rule.kind == RuleKind.OUI && rule.text.equals("C8:FA:9C", true)
            }
            else -> false
        }
    }

/**
 * Catalog 101 drops address 28:80:A2 from the built-in Novatel row. That
 * address stays on Inseego. A Novatel row with no rules left is removed, and
 * its watch goes with it. A rule the operator added stays, and a custom copy
 * that is not built-in stays. Hatch drops address C8:FA:9C. The company ID
 * and the Hatch names stay. [catalog101Pending] runs this again when the
 * saved catalog number is already 101 and the old rows are still there.
 */
internal fun catalog101Migrate(
    fleets: List<Fleet>,
    watchlist: List<WatchTarget>,
): Pair<List<Fleet>, List<WatchTarget>> {
    val next = fleets.mapNotNull { fleet ->
        if (!fleet.builtIn) return@mapNotNull fleet
        when (fleet.id) {
            "fleet-novatel" -> {
                val rules = fleet.rules.filterNot { rule ->
                    rule.kind == RuleKind.OUI && rule.text.equals("28:80:A2", true)
                }
                if (rules.isEmpty()) null else fleet.copy(rules = rules)
            }
            "fleet-hatch" -> fleet.copy(
                rules = fleet.rules.filterNot { rule ->
                    rule.kind == RuleKind.OUI && rule.text.equals("C8:FA:9C", true)
                },
            )
            else -> fleet
        }
    }
    val removedNovatel = fleets.any { it.builtIn && it.id == "fleet-novatel" } &&
        next.none { it.id == "fleet-novatel" }
    val watch = if (removedNovatel) {
        watchlist.filterNot { it.fleetId == "fleet-novatel" }
    } else {
        watchlist
    }
    return next to watch
}

internal val ADDED_IN_V102 = listOf(
    "fleet-icom-id52",
    "fleet-icom-vs3",
    "fleet-yaesu-ssm-bt10",
    "fleet-yaesu-ssm-bt20",
    "fleet-kenwood-khs-55bt",
    "fleet-kenwood-khs-56bt",
    "fleet-vgc-bhm-88",
    "fleet-benshi-radio",
    "fleet-ble-ptt-button",
)

/**
 * Catalog 102 adds Icom ID-52, the wireless microphones, the Benshi radios,
 * and the BLE push-to-talk buttons when those ids are missing. A custom row
 * with the same id stays. The rows are not bookmarked.
 */
internal fun catalog102Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V102.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

private const val META_GLASSES_NOTES_BEFORE_V103 =
    "Ray-Ban Meta, Oakley Meta, or Meta Display smart glasses, or a Quest / other Meta wearable."

internal val ADDED_IN_V103 = listOf(
    "fleet-meta-quest",
)

private const val FIND_HUB_NOTES_BEFORE_V104 =
    "Google Find Hub / Find My Device network tag (Chipolo, Pebblebee, moto tag, and other partners). " +
        "Nearby vs separated frames. Separated mode can hold a MAC about a day. " +
        "Addresses otherwise rotate. Pattern match, not that bag."

private const val REMOTE_ID_NOTES_BEFORE_V106 =
    "In-flight drone digital license plate (ASTM / FAA Remote ID). Decoded fields can show ID, position, " +
        "heading, and operator location (takeoff, live GPS, or a fixed point). EU class shows only when the " +
        "plate says EU. The French Direct Remote ID vendor IE labels this row too. That plate does not fill " +
        "position or the operator pin. Pattern match, not a tail number. Wi-Fi Remote ID often misses on stock Android."

internal val ADDED_IN_V107 = listOf(
    "fleet-homekit",
)

internal val ADDED_IN_V108 = listOf(
    "fleet-matter",
)

internal const val AMAZON_NOTES_BEFORE_V109 =
    "Amazon Echo, Fire, or Kindle when it advertises. Not every AmazonBasics gadget."

internal val ADDED_IN_V109 = listOf(
    "fleet-sidewalk",
)

internal val ADDED_IN_V110 = listOf(
    "fleet-bthome",
)

internal val ADDED_IN_V111 = listOf(
    "fleet-exposure-notification",
)

/**
 * Catalog 111 adds Exposure Notification when that id is missing. A custom
 * row with the same id stays. The row is not bookmarked.
 */
internal fun catalog111Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V111.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V112 = listOf(
    "fleet-70mai",
    "fleet-blackvue",
    "fleet-chb",
    "fleet-escort",
    "fleet-galaxy-buds",
    "fleet-galaxy-watch",
    "fleet-gard-pro",
    "fleet-google-cast",
    "fleet-gt201",
    "fleet-harpbt",
    "fleet-hume",
    "fleet-jlab",
    "fleet-levoit",
    "fleet-melk",
    "fleet-midea",
    "fleet-neewer",
    "fleet-owlet",
    "fleet-platco",
    "fleet-samsung-tv",
    "fleet-sleeptracker",
    "fleet-soundcore",
    "fleet-tandem",
    "fleet-vizio",
    "fleet-whoop",
    "fleet-zebra",
)

internal const val SAMSUNG_APPLIANCE_NOTES_BEFORE_V112 =
    "Samsung Family Hub fridge, range, or oven setup Wi-Fi. Not a SmartTag."

internal const val OSMO_NOTES_BEFORE_V112 =
    "DJI Osmo handheld / action camera (Action, Pocket, 360, Nano). Not a flying DJI aircraft."

internal const val UNIFI_NOTES_BEFORE_V112 =
    "UniFi / Ubiquiti name on Wi-Fi or BLE. Prefer UniFi AP for BSSID hits. Instant cameras stay on UniFi Protect."

/**
 * Catalog 112 adds the sit families when those ids are missing. A custom row
 * with the same id stays. The rows are not bookmarked. The Samsung appliance,
 * Osmo, and UniFi notes update only while they still have the previous sentence.
 */
internal fun catalog112Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V112.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-samsung-appliance" -> SAMSUNG_APPLIANCE_NOTES_BEFORE_V112
            "fleet-osmo" -> OSMO_NOTES_BEFORE_V112
            "fleet-unifi" -> UNIFI_NOTES_BEFORE_V112
            else -> return@map fleet
        }
        val fresh = stock[fleet.id] ?: return@map fleet
        if (fleet.notes != previous) fleet else fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V113 = listOf(
    "fleet-aina-smart-button",
    "fleet-ble-kiss-tnc",
    "fleet-coda-ptt-button",
    "fleet-icom-ic705",
    "fleet-icom-id5200",
    "fleet-icom-ut137",
    "fleet-tidradio-td-h9",
    "fleet-wireless-cps-radio",
)

/**
 * Catalog 113 adds the two-way rows when those ids are missing. A custom row
 * with the same id stays. The rows are not bookmarked.
 */
internal fun catalog113Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V113.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V114 = listOf(
    "fleet-acuity",
    "fleet-cardo",
    "fleet-cobra",
    "fleet-elk-led",
    "fleet-gli-open",
    "fleet-gm-peps",
    "fleet-gree",
    "fleet-hikmicro-optics",
    "fleet-iosix",
    "fleet-irobot",
    "fleet-jlg-clearsky",
    "fleet-lg-appliance",
    "fleet-mazda",
    "fleet-mentra-live",
    "fleet-phillips-connect",
    "fleet-pulsar-optics",
    "fleet-rnode",
    "fleet-rove",
    "fleet-steiner-burris-thermal",
    "fleet-steiner-lrf",
    "fleet-tbs-crossfire",
    "fleet-tozo",
)

internal const val BMW_NOTES_BEFORE_V114 =
    "BMW phone-as-key or in-car hotspot. Factory BMW_ Wi-Fi is the car, not a dealer showroom."

internal const val GM_HOTSPOT_NOTES_BEFORE_V114 =
    "GM in-car hotspot (Cadillac, GMC, Buick). myChevrolet has its own row. BSSID is often randomized."

internal const val MBUX_NOTES_BEFORE_V114 =
    "Mercedes MBUX in-car hotspot. Factory name from the car."

internal const val NISSAN_NOTES_BEFORE_V114 =
    "Nissan or Infiniti phone-as-key / infotainment."

internal const val HP_NOTES_BEFORE_V114 =
    "HP home/office printer (ENVY, HP-Print). Office noise. Not HPE Aruba campus Wi-Fi."

internal const val SAMSUNG_TV_NOTES_BEFORE_V114 =
    "Samsung TV or soundbar from the setup name. The name starts with [TV] or [AV], or it says QLED, The Frame, Crystal UHD, CU7000, or CU8000. Phones, watches, and buds share Samsung's company id, so this row uses the name."

internal const val CARLINK_NOTES_BEFORE_V114 =
    "Aftermarket CarPlay / Android Auto adapter hotspot (CARLINK-). Head-unit dongle, not the car\u2019s own modem."

internal const val BRILLIANT_NAME_BEFORE_V114 = "Brilliant Frame"

internal const val BRILLIANT_NOTES_BEFORE_V114 = "Brilliant Labs Frame AR glasses."

internal const val BRILLIANT_ATTENTION_BEFORE_V114 =
    "Brilliant Labs Frame AR glasses. BLE service 7A230001. Not proof someone is recording. A miss is not a clean bill (off, or a different brand). Look with your eyes."

internal val BRILLIANT_RULES_BEFORE_V114 = listOf(
    MatchRule(RuleKind.SERVICE_UUID, text = "7A230001-5475-A6A4-654C-576174636800"),
    MatchRule(RuleKind.NAME_CONTAINS, text = "Brilliant Frame", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "Brilliant Frame*", radio = RadioKind.BLE),
)

internal const val EVEN_NAME_BEFORE_V114 = "Even G1"

internal const val EVEN_NOTES_BEFORE_V114 =
    "Even Realities G1 glasses. The Even Realities company id or an Even G1 name. Nordic UART is too common to use as a rule."

internal const val EVEN_ATTENTION_BEFORE_V114 =
    "Even Realities G1 glasses. The Even Realities company id or an Even G1 name. Not proof of recording. A miss is not a clean bill (off, renamed, or paired and quiet). Look with your eyes."

internal val EVEN_RULES_BEFORE_V114 = listOf(
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x10F9),
    MatchRule(RuleKind.NAME_CONTAINS, text = "Even G1", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "Even G1*", radio = RadioKind.BLE),
)

/**
 * True when a phone already stored catalog 114 and still lacks a catalog 114
 * id, or still has the old Brilliant or Even rules. Running the migration
 * again does not bookmark a row the operator already removed once those rows
 * are in place.
 */
internal fun catalog114Pending(fleets: List<Fleet>, stock: Map<String, Fleet>): Boolean {
    val ids = fleets.map { it.id }.toSet()
    if (ADDED_IN_V114.any { it !in ids }) return true
    val brilliant = fleets.find { it.builtIn && it.id == "fleet-brilliant-frame" }
    val brilliantStock = stock["fleet-brilliant-frame"]
    if (brilliant != null && brilliantStock != null && builtInTextNeedsRefresh(
            brilliant,
            brilliantStock,
            BRILLIANT_RULES_BEFORE_V114,
            BRILLIANT_NAME_BEFORE_V114,
            BRILLIANT_NOTES_BEFORE_V114,
            BRILLIANT_ATTENTION_BEFORE_V114,
        )
    ) {
        return true
    }
    val even = fleets.find { it.builtIn && it.id == "fleet-even-g1" }
    val evenStock = stock["fleet-even-g1"]
    return even != null && evenStock != null && builtInTextNeedsRefresh(
        even,
        evenStock,
        EVEN_RULES_BEFORE_V114,
        EVEN_NAME_BEFORE_V114,
        EVEN_NOTES_BEFORE_V114,
        EVEN_ATTENTION_BEFORE_V114,
    )
}

/**
 * Catalog 114 adds the November sit families and the glasses, RNode, Crossfire,
 * and optic rows when those ids are missing. A custom row with the same id stays.
 * Sit rows are not bookmarked. Mentra Live and TBS Crossfire are, because a fresh
 * install beeps for them. Notes and the Brilliant and Even text update only while
 * each field is still the previous sentence. Brilliant and Even rules are replaced
 * only while they are still the previous rules, including the form left after a
 * missing stock rule was appended.
 */
internal fun catalog114Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
    watchlist: List<WatchTarget> = emptyList(),
): Pair<List<Fleet>, List<WatchTarget>> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V114.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    val refreshed = next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        val noted = when (fleet.id) {
            "fleet-bmw" -> BMW_NOTES_BEFORE_V114
            "fleet-gm-hotspot" -> GM_HOTSPOT_NOTES_BEFORE_V114
            "fleet-mbux" -> MBUX_NOTES_BEFORE_V114
            "fleet-nissan" -> NISSAN_NOTES_BEFORE_V114
            "fleet-hp" -> HP_NOTES_BEFORE_V114
            "fleet-samsung-tv" -> SAMSUNG_TV_NOTES_BEFORE_V114
            "fleet-carlink" -> CARLINK_NOTES_BEFORE_V114
            else -> null
        }
        val withNote = if (noted != null && fleet.notes == noted) fleet.copy(notes = fresh.notes) else fleet
        when (fleet.id) {
            "fleet-brilliant-frame" -> refreshBuiltIn(
                withNote,
                fresh,
                BRILLIANT_RULES_BEFORE_V114,
                BRILLIANT_NAME_BEFORE_V114,
                BRILLIANT_NOTES_BEFORE_V114,
                BRILLIANT_ATTENTION_BEFORE_V114,
            )
            "fleet-even-g1" -> refreshBuiltIn(
                withNote,
                fresh,
                EVEN_RULES_BEFORE_V114,
                EVEN_NAME_BEFORE_V114,
                EVEN_NOTES_BEFORE_V114,
                EVEN_ATTENTION_BEFORE_V114,
            )
            else -> withNote
        }
    }
    val renamed = watchlist.map { target ->
        when {
            target.fleetId == "fleet-brilliant-frame" && target.label == BRILLIANT_NAME_BEFORE_V114 ->
                target.copy(label = stock.getValue("fleet-brilliant-frame").name)
            target.fleetId == "fleet-even-g1" && target.label == EVEN_NAME_BEFORE_V114 ->
                target.copy(label = stock.getValue("fleet-even-g1").name)
            else -> target
        }
    }
    val watched = renamed.mapNotNull { it.fleetId }.toSet()
    val addWatch = DefaultCatalog.defaultWatchlist().filter {
        it.fleetId in ADDED_IN_V114 && it.fleetId !in watched
    }
    val nextWatch = if (addWatch.isEmpty()) renamed else renamed + addWatch
    return refreshed to nextWatch
}

internal val PORKCHOP_RULES_BEFORE_V115 = listOf(
    MatchRule(RuleKind.NAME_CONTAINS, text = "PORKCHOP"),
    MatchRule(RuleKind.NAME_GLOB, text = "PORKCHOP*"),
    MatchRule(RuleKind.NAME_GLOB, text = "M5PORKCHOP*"),
    MatchRule(RuleKind.VENDOR_IE_OUI, text = "50:52:4B"),
)

/**
 * True when a built-in Porkchop row still has the catalog 114 name rules.
 * An edited row and a custom copy stay as they are.
 */
internal fun catalog115Pending(fleets: List<Fleet>, stock: Map<String, Fleet>): Boolean {
    val pork = fleets.find { it.builtIn && it.id == "fleet-porkchop" } ?: return false
    val fresh = stock["fleet-porkchop"] ?: return false
    return rulesStillPrevious(pork.rules, PORKCHOP_RULES_BEFORE_V115, fresh.rules)
}

internal val ADDED_IN_V116 = listOf(
    "fleet-ez-lynk",
    "fleet-lednetwf",
    "fleet-oontz",
    "fleet-trackunit",
)

/**
 * Catalog 116 adds LEDnetWF, EZ Lynk, Trackunit, and OontZ when those ids
 * are missing. A custom row with the same id stays. The rows are not bookmarked.
 */
internal fun catalog116Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V116.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V117 = listOf(
    "fleet-itag",
    "fleet-ufo-drone",
    "fleet-viofo",
)

/**
 * Catalog 117 adds iTAG, the UFO toy drone, and VIOFO when those ids are
 * missing. A custom row with the same id stays. The rows are not bookmarked
 * except the drone, which is watched because it is a drone.
 */
internal fun catalog117Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V117.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal const val TUYA_NOTES_BEFORE_V118 =
    "Tuya plug, light, camera, or sensor. Dense in some apartments. Decoded fields can show whether it is bound."

internal const val UNIFI_NOTES_BEFORE_V118 =
    "UniFi / Ubiquiti name on Wi-Fi or BLE, including a U6- or UXG model name. Prefer UniFi AP for BSSID hits. Instant cameras stay on UniFi Protect."

internal const val MIDEA_NOTES_BEFORE_V118 =
    "Midea air conditioner. The company id is Midea's. The advertisement name is often just net, and that word is not the rule."

internal const val MOTIVE_NOTES_BEFORE_V118 =
    "Motive (KeepTruckin) electronic logging device / fleet Wi-Fi in a truck."

internal val ADDED_IN_V118 = listOf(
    "fleet-air-lift",
    "fleet-blueparrott",
    "fleet-danlaw",
    "fleet-directed",
    "fleet-dreo",
    "fleet-gn-hearing",
    "fleet-grundfos",
    "fleet-hughesnet",
    "fleet-ifit",
    "fleet-kia",
    "fleet-kuna",
    "fleet-lighthouse",
    "fleet-lippert",
    "fleet-optimum",
    "fleet-otodata",
    "fleet-prepwizard",
    "fleet-procon",
    "fleet-pura",
    "fleet-redtiger",
    "fleet-resmed",
    "fleet-rinnai",
    "fleet-sennheiser",
    "fleet-sonicwall",
    "fleet-soundstream",
    "fleet-toast",
    "fleet-turtle-beach",
    "fleet-ubee",
    "fleet-victron",
    "fleet-vivint",
)

/**
 * Catalog 118 adds the product-name rows when those ids are missing, and
 * copies the Tuya, UniFi, Midea, and Motive notes only while they still have
 * the previous sentence. A custom row and an edited note stay. The setup-name
 * rules on those four rows merge through the missing stock-rule path.
 */
internal fun catalog118Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V118.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-tuya" -> TUYA_NOTES_BEFORE_V118
            "fleet-unifi" -> UNIFI_NOTES_BEFORE_V118
            "fleet-midea" -> MIDEA_NOTES_BEFORE_V118
            "fleet-motive" -> MOTIVE_NOTES_BEFORE_V118
            else -> return@map fleet
        }
        val fresh = stock[fleet.id] ?: return@map fleet
        if (fleet.notes != previous) fleet else fleet.copy(notes = fresh.notes)
    }
}

internal const val UNIFI_NOTES_BEFORE_V119 =
    "UniFi / Ubiquiti name on Wi-Fi or BLE, including a U6- or UXG model name. A setup Wi-Fi name that starts with UDM Setup is a Dream Machine. Prefer UniFi AP for BSSID hits. Instant cameras stay on UniFi Protect."

internal const val SAMSUNG_APPLIANCE_NOTES_BEFORE_V119 =
    "Samsung Family Hub fridge, range, or oven. Wi-Fi setup, or a Bluetooth name that starts with [oven]. Not a SmartTag."

internal const val LEVOIT_NOTES_BEFORE_V119 =
    "Levoit air purifier. The name starts with LAP- or Core300. Espressif's company id is shared, so this row uses the name."

internal const val ELK_NOTES_BEFORE_V119 =
    "ELK RGB light-strip controller. The name starts with ELK-BLEDO. The HID and Battery services are shared, and the manufacturer field is not a Bluetooth company id, so this row uses the name. MELK lamps stay on MELK."

internal const val GLI_NOTES_BEFORE_V119 =
    "Open LED sign. The name starts with GLI1050. The Nordic UART service is shared, so this row uses the name."

internal const val IOSIX_NOTES_BEFORE_V119 =
    "IOSiX electronic logging device in a truck. The name starts with IOSiX ELD."

internal const val GRUNDFOS_NOTES_BEFORE_V119 =
    "Grundfos pump. The Bluetooth name starts with ALPHA HWR."

/**
 * Catalog 119 copies the notes on seven existing rows only while they still
 * have the previous sentence. A custom row and an edited note stay. The eight
 * new name rules merge through the missing stock-rule path. Govee notes stay.
 */
internal fun catalog119Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn) return@map fleet
    val previous = when (fleet.id) {
        "fleet-unifi" -> UNIFI_NOTES_BEFORE_V119
        "fleet-samsung-appliance" -> SAMSUNG_APPLIANCE_NOTES_BEFORE_V119
        "fleet-levoit" -> LEVOIT_NOTES_BEFORE_V119
        "fleet-elk-led" -> ELK_NOTES_BEFORE_V119
        "fleet-gli-open" -> GLI_NOTES_BEFORE_V119
        "fleet-iosix" -> IOSIX_NOTES_BEFORE_V119
        "fleet-grundfos" -> GRUNDFOS_NOTES_BEFORE_V119
        else -> return@map fleet
    }
    val fresh = stock[fleet.id] ?: return@map fleet
    if (fleet.notes != previous) fleet else fleet.copy(notes = fresh.notes)
}

internal val ADDED_IN_V120 = listOf(
    "fleet-air-weigh",
    "fleet-amazfit",
    "fleet-calamp",
    "fleet-coros",
    "fleet-dual-iplug",
    "fleet-ecolab",
    "fleet-eufy-lock",
    "fleet-invue",
    "fleet-oxxo",
    "fleet-scenxus",
    "fleet-simplisafe",
    "fleet-skullcandy",
    "fleet-smart-wave",
    "fleet-star-micronics",
    "fleet-trimble",
    "fleet-type-s-led",
    "fleet-vantrue",
    "fleet-wq-scooter",
)

/**
 * Catalog 120 adds the eighteen product rows when those ids are missing.
 * A custom row with the same id stays. None of the rows are bookmarked.
 */
internal fun catalog120Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V120.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal const val VIZIO_NOTES_BEFORE_V121 =
    "Vizio TV or the Vizio app. The company id is Vizio's."

internal const val WYZE_NOTES_BEFORE_V121 =
    "Wyze home camera. Very common consumer gear, not a roadside pole."

internal const val FRANKLIN_NOTES_BEFORE_V121 =
    "Franklin 5G / LTE home-internet gateway (often carrier-issued). Guest SSIDs still hit."

internal const val WQ_SCOOTER_NOTES_BEFORE_V121 =
    "Electric scooter dashboard. The Bluetooth name starts with WQ-87X. The cycling speed service and the Espressif address are shared, so this row uses the name."

internal const val FITBIT_NOTES_BEFORE_V121 =
    "Fitbit watch or tracker. Advertisements are identity-only; step counts are not in the broadcast."

internal const val WQ_SCOOTER_NAME_BEFORE_V121 = "WQ-87X scooter"

internal val ADDED_IN_V121 = listOf(
    "fleet-clickshare",
    "fleet-driveri",
    "fleet-marquardt",
    "fleet-peztio",
    "fleet-triones",
    "fleet-type-s-dvr",
)

/**
 * Catalog 121 adds six rows when those ids are missing, and copies the notes
 * on five existing rows only while they still have the previous sentence. The
 * scooter display name updates only while it is still WQ-87X scooter. A custom
 * row and an edited note stay. The new name rules on those rows merge through
 * the missing stock-rule path. None of the new rows are bookmarked.
 */
internal fun catalog121Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val noted = fleets.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        val notes = when (fleet.id) {
            "fleet-vizio" -> VIZIO_NOTES_BEFORE_V121
            "fleet-wyze" -> WYZE_NOTES_BEFORE_V121
            "fleet-franklin" -> FRANKLIN_NOTES_BEFORE_V121
            "fleet-wq-scooter" -> WQ_SCOOTER_NOTES_BEFORE_V121
            "fleet-fitbit" -> FITBIT_NOTES_BEFORE_V121
            else -> null
        }
        val withNotes = if (notes != null && fleet.notes == notes) fleet.copy(notes = fresh.notes) else fleet
        if (withNotes.id == "fleet-wq-scooter" && withNotes.name == WQ_SCOOTER_NAME_BEFORE_V121) {
            withNotes.copy(name = fresh.name)
        } else {
            withNotes
        }
    }
    val have = noted.map { it.id }.toSet()
    val extras = ADDED_IN_V121.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) noted else (noted + extras).sortedBy { it.name.lowercase() }
}

internal const val IBEACON_NOTES_BEFORE_V122 =
    "Generic proximity beacon. Stores, baskets, TVs, and cars can all send this Apple layout. Mute in a dense mall."

internal const val LEVOIT_NOTES_BEFORE_V122 =
    "Levoit air purifier. The name starts with LAP-, Core300, or Core200. Espressif's company id is shared, so this row uses the name."

internal const val EPSON_NOTES_BEFORE_V122 =
    "Epson EcoTank or WorkForce printer (Wi-Fi Direct or BLE)."

internal const val VERIZON_NOTES_BEFORE_V122 =
    "Verizon or Fios hotspot / gateway name. Many FiOS boxes are Actiontec OEM."

internal const val CARPLAY_NOTES_BEFORE_V122 =
    "In-car CarPlay / Alpine head-unit hotspot. Factory name from the dash, not an ISP."

internal const val UNIFI_NOTES_BEFORE_V122 =
    "UniFi / Ubiquiti name on Wi-Fi or BLE, including a U6- or UXG model name. A setup Wi-Fi name that starts with UDM Setup is a Dream Machine. A Bluetooth name that starts with AP-UBWAPM- is a Wave AP Micro. Prefer UniFi AP for BSSID hits. Instant cameras stay on UniFi Protect."

internal const val LG_APPLIANCE_NOTES_BEFORE_V122 =
    "LG oven, microwave, fridge, washer, air conditioner, or soundbar from the setup name. LG's company id is shared, so this row uses the name. webOS TVs stay on LG webOS TV."

/**
 * Catalog 122 copies the notes on seven existing rows only while they still
 * have the previous sentence. A custom row and an edited note stay. The new
 * name rules merge through the missing stock-rule path.
 */
internal fun catalog122Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn) return@map fleet
    val previous = when (fleet.id) {
        "fleet-ibeacon" -> IBEACON_NOTES_BEFORE_V122
        "fleet-levoit" -> LEVOIT_NOTES_BEFORE_V122
        "fleet-epson" -> EPSON_NOTES_BEFORE_V122
        "fleet-verizon" -> VERIZON_NOTES_BEFORE_V122
        "fleet-carplay" -> CARPLAY_NOTES_BEFORE_V122
        "fleet-unifi" -> UNIFI_NOTES_BEFORE_V122
        "fleet-lg-appliance" -> LG_APPLIANCE_NOTES_BEFORE_V122
        else -> return@map fleet
    }
    val fresh = stock[fleet.id] ?: return@map fleet
    if (fleet.notes != previous) fleet else fleet.copy(notes = fresh.notes)
}

internal val ADDED_IN_V123 = listOf(
    "fleet-concept2",
    "fleet-keiser",
)

/**
 * Catalog 123 adds Concept2 and Keiser when those ids are missing.
 * A custom row with the same id stays. Neither row is bookmarked.
 */
internal fun catalog123Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V123.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V124 = listOf(
    "fleet-life-fitness",
)

/**
 * Catalog 124 adds Life Fitness when that id is missing.
 * A custom row with the same id stays. The row is not bookmarked.
 */
internal fun catalog124Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V124.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal const val SAMSUNG_TV_NOTES_BEFORE_V125 =
    "Samsung TV or soundbar from the setup name. The name starts with [TV] or [AV], or it says QLED, The Frame, Crystal UHD, CU7000, CU8000, or Business TV. Phones, watches, and buds share Samsung's company id, so this row uses the name."

internal val ADDED_IN_V125 = listOf(
    "fleet-rain-bird",
)

/**
 * Catalog 125 adds Rain Bird when that id is missing, and copies the Samsung
 * TV note only while it still has the previous sentence. A custom row and an
 * edited note stay. The new Sony and Samsung name rules merge through the
 * missing stock-rule path. Rain Bird is not bookmarked.
 */
internal fun catalog125Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val noted = fleets.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-samsung-tv") return@map fleet
        if (fleet.notes != SAMSUNG_TV_NOTES_BEFORE_V125) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
    val have = noted.map { it.id }.toSet()
    val extras = ADDED_IN_V125.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) noted else (noted + extras).sortedBy { it.name.lowercase() }
}

internal const val SAMSUNG_TV_NOTES_BEFORE_V126 =
    "Samsung TV, soundbar, or Smart Monitor from the setup name. The name starts with [TV] or [AV], or it says QLED, The Frame, Crystal UHD, CU7000, CU8000, Business TV, or Smart Monitor. Phones, watches, and buds share Samsung's company id, so this row uses the name."

internal const val EPSON_NOTES_BEFORE_V126 =
    "Epson EcoTank or WorkForce printer (Wi-Fi Direct or BLE). A Wi-Fi Direct name can contain EPSON-EP-."

internal val ADDED_IN_V126 = listOf(
    "fleet-rockford-fosgate",
    "fleet-veepeak",
)

/**
 * Catalog 126 adds Rockford Fosgate and Veepeak when those ids are missing,
 * and copies the Samsung TV and Epson notes only while each still has the
 * previous sentence. A custom row and an edited note stay. The new Sony,
 * Samsung, and Epson name rules merge through the missing stock-rule path.
 * Neither new row is bookmarked.
 */
internal fun catalog126Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val noted = fleets.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-samsung-tv" -> SAMSUNG_TV_NOTES_BEFORE_V126
            "fleet-epson" -> EPSON_NOTES_BEFORE_V126
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
    val have = noted.map { it.id }.toSet()
    val extras = ADDED_IN_V126.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) noted else (noted + extras).sortedBy { it.name.lowercase() }
}

internal const val FORD_NOTES_BEFORE_V127 =
    "Ford or Lincoln phone-as-key / infotainment. Not a dealer Wi-Fi name."

internal const val GARMIN_NOTES_BEFORE_V127 =
    "Garmin watch, bike computer, or inReach messenger."

internal const val HONEYWELL_HOME_NOTES_BEFORE_V127 =
    "Honeywell Home / Lyric / Resideo thermostat (including Amazon Smart Thermostat). Not Honeywell industrial or smoke gear. T9/T10 room sensors are 900 MHz, not BLE."

internal const val MOTIVE_NOTES_BEFORE_V127 =
    "Motive (KeepTruckin) electronic logging device / fleet Wi-Fi in a truck. A Bluetooth name that starts with AABL is a Vehicle Gateway serial. That name is only seen while the gateway advertises it."

internal const val SAMSUNG_APPLIANCE_NOTES_BEFORE_V127 =
    "Samsung Family Hub fridge, range, or oven. Wi-Fi setup, or a Bluetooth name that starts with [oven] or Samsung Range. Not a SmartTag."

internal const val CALIX_NOTES_BEFORE_V127 =
    "Calix fiber gateway (GigaSpire class). After rename, the board vendor still hits."

internal const val DEXCOM_NOTES_BEFORE_V127 =
    "Dexcom continuous glucose monitor (G6 / G7). Pattern match, not a patient."

internal const val LG_APPLIANCE_NOTES_BEFORE_V127 =
    "LG oven, microwave, fridge, washer, air conditioner, soundbar, or speaker from the setup name. A Bluetooth name can start with LG S70TR, LG SH4, LG SPM2, LG CK43, LG CK99, LG CKM4, or LG CL98. LG's company id is shared, so this row uses the name. webOS TVs stay on LG webOS TV."

internal const val VICTRON_NOTES_BEFORE_V127 =
    "Victron solar controller, shunt, or GX monitor, common on an RV or a boat. The company id is Victron's, or the Bluetooth name starts with SmartSolar, SmartShunt, or Cerbo GX."

internal val ADDED_IN_V127 = listOf(
    "fleet-altec",
    "fleet-anker-solix",
    "fleet-banks",
    "fleet-blink",
    "fleet-brother",
    "fleet-caterpillar",
    "fleet-ceretone",
    "fleet-cfmoto",
    "fleet-cycliq",
    "fleet-dbit",
    "fleet-ecoflow",
    "fleet-enphase",
    "fleet-equipmentshare",
    "fleet-exfo",
    "fleet-fi",
    "fleet-fixd",
    "fleet-furrion",
    "fleet-ingenico",
    "fleet-ion-audio",
    "fleet-isotunes",
    "fleet-kenwood-dashcam",
    "fleet-kodak-instant",
    "fleet-komatsu",
    "fleet-modern-forms",
    "fleet-night-owl",
    "fleet-omnipod",
    "fleet-onset",
    "fleet-openpath",
    "fleet-philips-hue",
    "fleet-pit-boss",
    "fleet-quietcool",
    "fleet-razer",
    "fleet-ryoko",
    "fleet-scansnap",
    "fleet-sleep-number",
    "fleet-stripe",
    "fleet-teltonika",
    "fleet-thermopro",
    "fleet-widex",
    "fleet-winix",
    "fleet-yamaha-av",
)

/**
 * Catalog 127 adds the new rows when those ids are missing, and copies the
 * Ford, Garmin, Honeywell Home, Motive, Samsung appliance, Calix, Dexcom,
 * LG appliance, and Victron notes only while each still has the previous
 * sentence. A custom row and an edited note stay. The new name and id rules
 * on rows already in the catalog merge through the missing stock-rule path.
 * None of the new rows are bookmarked.
 */
internal fun catalog127Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val noted = fleets.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-ford" -> FORD_NOTES_BEFORE_V127
            "fleet-garmin" -> GARMIN_NOTES_BEFORE_V127
            "fleet-honeywell-home" -> HONEYWELL_HOME_NOTES_BEFORE_V127
            "fleet-motive" -> MOTIVE_NOTES_BEFORE_V127
            "fleet-samsung-appliance" -> SAMSUNG_APPLIANCE_NOTES_BEFORE_V127
            "fleet-calix" -> CALIX_NOTES_BEFORE_V127
            "fleet-dexcom" -> DEXCOM_NOTES_BEFORE_V127
            "fleet-lg-appliance" -> LG_APPLIANCE_NOTES_BEFORE_V127
            "fleet-victron" -> VICTRON_NOTES_BEFORE_V127
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
    val have = noted.map { it.id }.toSet()
    val extras = ADDED_IN_V127.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) noted else (noted + extras).sortedBy { it.name.lowercase() }
}

internal const val SAMSUNG_TV_NOTES_BEFORE_V128 =
    "Samsung TV, soundbar, or Smart Monitor from the setup name. The name starts with [TV] or [AV], or it says QLED, The Frame, Crystal UHD, CU7000, CU8000, Business TV, Hotel TV, or Smart Monitor. Phones, watches, and buds share Samsung's company id, so this row uses the name."

internal const val SKULLCANDY_NOTES_BEFORE_V128 =
    "Skullcandy speaker or earbuds. The Bluetooth name starts with Skullcandy, or with SKDY followed by a space."

internal const val INSEEGO_NOTES_BEFORE_V128 =
    "Inseego 5G / MiFi hotspot."

internal val ADDED_IN_V128 = listOf(
    "fleet-canon",
    "fleet-guardian",
    "fleet-mini-atmosphere",
    "fleet-square",
    "fleet-uber-beacon",
)

/**
 * Catalog 128 adds the new rows when those ids are missing, and copies the
 * Samsung TV, Skullcandy, and Inseego notes only while each still has the
 * previous sentence. A custom row and an edited note stay. The new name
 * rules on rows already in the catalog merge through the missing stock-rule
 * path. None of the new rows are bookmarked.
 */
internal fun catalog128Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val noted = fleets.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-samsung-tv" -> SAMSUNG_TV_NOTES_BEFORE_V128
            "fleet-skullcandy" -> SKULLCANDY_NOTES_BEFORE_V128
            "fleet-inseego" -> INSEEGO_NOTES_BEFORE_V128
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
    val have = noted.map { it.id }.toSet()
    val extras = ADDED_IN_V128.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) noted else (noted + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V129 = listOf(
    "fleet-amcrest",
    "fleet-cloudedge",
    "fleet-fosbaby",
    "fleet-kasa-cam",
    "fleet-ycc365",
)

/**
 * Catalog 129 adds the camera setup names when those ids are missing.
 * A custom row with the same id stays. None of the new rows are bookmarked.
 */
internal fun catalog129Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V129.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal const val HIKVISION_NOTES_BEFORE_V130 =
    "Hikvision camera. Common on commercial CCTV and some public poles."

internal const val HIKVISION_ATTENTION_BEFORE_V130 =
    "Hikvision cameras. Common on commercial CCTV and some public poles. Name-only. Pattern match, not that camera. Look with your eyes."

internal val ADDED_IN_V130 = listOf("fleet-vigi")

/**
 * Catalog 130 adds VIGI when that id is missing, and copies the Hikvision
 * note and Extra attention only while each is still the previous sentence.
 * A custom row and an edited note stay. The HAP_ rule on Hikvision merges
 * through the missing stock-rule path. VIGI is bookmarked once, when the
 * row is added. Removing that bookmark later keeps it off.
 */
internal fun catalog130Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
    watchlist: List<WatchTarget> = emptyList(),
): Pair<List<Fleet>, List<WatchTarget>> {
    val noted = fleets.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-hikvision") return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        var next = fleet
        if (fleet.notes == HIKVISION_NOTES_BEFORE_V130) next = next.copy(notes = fresh.notes)
        if (fleet.attentionNote == HIKVISION_ATTENTION_BEFORE_V130) {
            next = next.copy(attentionNote = fresh.attentionNote)
        }
        next
    }
    val have = noted.map { it.id }.toSet()
    val extras = ADDED_IN_V130.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) noted else (noted + extras).sortedBy { it.name.lowercase() }
    val watched = watchlist.mapNotNull { it.fleetId }.toSet()
    val addWatch = if (extras.isNotEmpty()) {
        DefaultCatalog.defaultWatchlist().filter { it.fleetId in ADDED_IN_V130 && it.fleetId !in watched }
    } else {
        emptyList()
    }
    return next to if (addWatch.isEmpty()) watchlist else watchlist + addWatch
}

internal val ADDED_IN_V131 = listOf("fleet-yamaha-ccu")

/**
 * Catalog 131 adds Yamaha CCU when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog131Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V131.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V132 = listOf("fleet-contixo-f22")

/**
 * Catalog 132 adds Contixo F22 when that id is missing.
 * A custom row with the same id stays. The new row is bookmarked once,
 * because it is a drone. Removing the bookmark later keeps it off.
 */
internal fun catalog132Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
    watchlist: List<WatchTarget> = emptyList(),
): Pair<List<Fleet>, List<WatchTarget>> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V132.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    val watched = watchlist.mapNotNull { it.fleetId }.toSet()
    val addWatch = if (extras.isNotEmpty()) {
        DefaultCatalog.defaultWatchlist().filter { it.fleetId in ADDED_IN_V132 && it.fleetId !in watched }
    } else {
        emptyList()
    }
    return next to if (addWatch.isEmpty()) watchlist else watchlist + addWatch
}

internal const val LINKSYS_NOTES_BEFORE_V133 =
    "Linksys or Velop home mesh. Some Velop units use Belkin boards."

/**
 * Catalog 133 copies the Linksys note only while it still has the previous
 * sentence. A custom row and an edited note stay. The Bluetooth name rules
 * merge through the missing stock-rule path. Linksys is not bookmarked.
 */
internal fun catalog133Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-linksys") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    if (fleet.notes == LINKSYS_NOTES_BEFORE_V133) fleet.copy(notes = fresh.notes) else fleet
}

internal val ADDED_IN_V134 = listOf("fleet-starkey")

/**
 * Catalog 134 adds Starkey when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog134Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V134.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V135 = listOf("fleet-hearing-aid")

/**
 * Catalog 135 adds Hearing aid when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog135Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V135.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal const val AIRTAG_NAME_BEFORE_V136 = "Find My (AirTag or other Apple)"

/**
 * Catalog 136 shortens the Find My signature name only while it is still
 * Find My (AirTag or other Apple). A custom row and an edited name stay.
 * A bookmark that still uses that name is renamed with it.
 */
internal fun catalog136Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
    watchlist: List<WatchTarget> = emptyList(),
): Pair<List<Fleet>, List<WatchTarget>> {
    val fresh = stock["fleet-airtag"]
    val next = fleets.map { fleet ->
        if (
            fresh != null &&
            fleet.builtIn &&
            fleet.id == "fleet-airtag" &&
            fleet.name == AIRTAG_NAME_BEFORE_V136
        ) {
            fleet.copy(name = fresh.name)
        } else {
            fleet
        }
    }
    val renamed = watchlist.map { target ->
        if (fresh != null && target.fleetId == "fleet-airtag" && target.label == AIRTAG_NAME_BEFORE_V136) {
            target.copy(label = fresh.name)
        } else {
            target
        }
    }
    return next to renamed
}

internal val ADDED_IN_V137 = listOf("fleet-phonak")

/**
 * Catalog 137 adds Phonak when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog137Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V137.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V138 = listOf("fleet-mxt144")

/**
 * Catalog 138 adds Maxtrack MXT-144 when that id is missing.
 * A custom row with the same id stays. The new row is bookmarked once,
 * because Extra attention is filled in. Removing the bookmark later keeps it off.
 */
internal fun catalog138Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
    watchlist: List<WatchTarget> = emptyList(),
): Pair<List<Fleet>, List<WatchTarget>> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V138.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    val watched = watchlist.mapNotNull { it.fleetId }.toSet()
    val addWatch = if (extras.isNotEmpty()) {
        DefaultCatalog.defaultWatchlist().filter { it.fleetId in ADDED_IN_V138 && it.fleetId !in watched }
    } else {
        emptyList()
    }
    return next to if (addWatch.isEmpty()) watchlist else watchlist + addWatch
}

internal const val MESHTASTIC_NOTES_BEFORE_V139 =
    "Meshtastic LoRa mesh node. Off-grid text/location radios, not cellular."

internal val NOTES_BEFORE_V140 = mapOf(
    "fleet-estimote" to "Store or venue location beacon / sticker. Decoded fields can show Nearable vs telemetry.",
    "fleet-govee" to "Govee light or hygrometer. Lights usually only send a name; hygrometers can decode temp / humidity / battery below.",
    "fleet-samsara" to "Samsara fleet tracker or vehicle Wi-Fi. Truck / van telematics, adjacent to Motive.",
    "fleet-unifi" to "UniFi / Ubiquiti name on Wi-Fi or BLE, including a U6- or UXG model name. A setup Wi-Fi name that starts with UDM Setup is a Dream Machine. The exact Bluetooth name UDM is a Dream Machine. A Bluetooth name that starts with AP-UBWAPM- is a Wave AP Micro. Prefer UniFi AP for BSSID hits. Instant cameras stay on UniFi Protect.",
    "fleet-dual-iplug" to "Dual Electronics car stereo. The Bluetooth name starts with Dual iPlug.",
    "fleet-skullcandy" to "Skullcandy speaker or earbuds. The Bluetooth name starts with Skullcandy, or with SKDY followed by a space, or it is Crusher Evo or SMOKIN' BUDS 360-BLE. A Crusher Evo that also advertises a Tile service stays on Tile too.",
    "fleet-brother" to "Brother printer. The Wi-Fi name is DIRECT-, two characters, then MFC-.",
    "fleet-ion-audio" to "ION Audio speaker. The Bluetooth name starts with Total PA and a space.",
)

internal val ADDED_IN_V140 = listOf(
    "fleet-polara",
    "fleet-johnson-controls",
    "fleet-gentex",
    "fleet-monster",
    "fleet-tribit",
    "fleet-martinlogan",
    "fleet-segway-ninebot",
)

internal val ADDED_IN_V141 = listOf("fleet-pacific-track")

internal const val EPSON_NOTES_BEFORE_V142 =
    "Epson EcoTank, Expression, or WorkForce printer (Wi-Fi Direct or BLE). A Wi-Fi Direct name can contain EPSON-EP-. An Expression Bluetooth name starts with XP- and ends with Series."

/**
 * Catalog 142 copies the Epson note only while it is still the previous sentence.
 * The L3250 Series and L6270 Series names arrive through the missing stock-rule path.
 * A custom row and an edited note stay.
 */
internal fun catalog142Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-epson") return@map fleet
    if (fleet.notes != EPSON_NOTES_BEFORE_V142) return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    fleet.copy(notes = fresh.notes)
}

internal val ADDED_IN_V143 = listOf(
    "fleet-bluedriver",
    "fleet-furbo",
    "fleet-marshall",
    "fleet-mocreo",
    "fleet-oral-b",
)

internal const val JLAB_NOTES_BEFORE_V143 =
    "JLab earbuds. The company id is JLab's. A model can leave the JLab name off."

internal const val SONY_NOTES_BEFORE_V143 =
    "Sony headphones, TV, or camera. Bravia TVs also send a generic iBeacon for Cast — Fieldwatch keeps Sony."

private val NOTES_BEFORE_V143 = mapOf(
    "fleet-jlab" to JLAB_NOTES_BEFORE_V143,
    "fleet-sony" to SONY_NOTES_BEFORE_V143,
)

/**
 * Catalog 143 adds Marshall, BlueDriver, Oral-B, Furbo, and MOCREO when those ids are missing.
 * A custom row with the same id stays. None are bookmarked.
 * JLab and Sony notes update only while they are still the previous sentence.
 * The new name rules arrive through the missing stock-rule path. An edited note stays.
 */
internal fun catalog143Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V143.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = NOTES_BEFORE_V143[fleet.id] ?: return@map fleet
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V144 = listOf(
    "fleet-huami",
    "fleet-movesense",
    "fleet-windows-pc",
)

internal const val SAMSUNG_TV_NOTES_BEFORE_V144 =
    "Samsung TV, soundbar, or Smart Monitor from the setup name. The name starts with [TV], [AV], or [Monitor] Samsung, or it says QLED, The Frame, Crystal UHD, CU7000, CU8000, Business TV, Hotel TV, or Smart Monitor. Phones, watches, and buds share Samsung's company id, so this row uses the name."

internal const val AMAZON_NOTES_BEFORE_V144 =
    "Amazon Echo, Fire, or Kindle when it advertises. Not every AmazonBasics gadget. Amazon Sidewalk (UUID 03FE plus this company ID) is the Sidewalk row, not this one."

private val NOTES_BEFORE_V144 = mapOf(
    "fleet-samsung-tv" to SAMSUNG_TV_NOTES_BEFORE_V144,
    "fleet-amazon" to AMAZON_NOTES_BEFORE_V144,
)

internal val TILE_RULES_BEFORE_V144 = listOf(
    MatchRule(RuleKind.NAME_CONTAINS, text = "Tile"),
    MatchRule(RuleKind.SERVICE_UUID, text = "FEED"),
    MatchRule(RuleKind.SERVICE_UUID, text = "FEEC"),
    MatchRule(RuleKind.SERVICE_UUID, text = "FEDD"),
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x00C7),
)

internal val SIDEWALK_RULES_BEFORE_V144 = listOf(
    MatchRule(RuleKind.SERVICE_UUID, text = "03FE", radio = RadioKind.BLE),
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0171, radio = RadioKind.BLE),
)

/**
 * Catalog 144 adds Huami, Movesense, and Windows PC when those ids are missing.
 * A custom row with the same id stays. None are bookmarked.
 * Samsung TV and Amazon notes update only while they are still the previous sentence.
 * Tile drops FEDD and company id 0x00C7, and Sidewalk's UUID becomes FE03, only while
 * those built-in rules are still the previous list, including the form left after a
 * new rule was appended. A custom row and an edited rule list stay.
 * The Samsung TV prefix arrives through the missing stock-rule path.
 */
internal fun catalog144Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V144.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val fresh = stock[fleet.id]
        var updated = fleet
        if (fresh != null && fleet.id == "fleet-tile" &&
            rulesStillPrevious(fleet.rules, TILE_RULES_BEFORE_V144, fresh.rules)
        ) {
            updated = updated.copy(rules = fresh.rules)
        }
        if (fresh != null && fleet.id == "fleet-sidewalk" &&
            rulesStillPrevious(fleet.rules, SIDEWALK_RULES_BEFORE_V144, fresh.rules)
        ) {
            updated = updated.copy(rules = fresh.rules)
        }
        val previous = NOTES_BEFORE_V144[fleet.id] ?: return@map updated
        if (fleet.notes != previous) return@map updated
        updated.copy(notes = fresh?.notes ?: fleet.notes)
    }
}

internal val ADDED_IN_V145 = listOf(
    "fleet-switchbot",
    "fleet-shelly-blu",
    "fleet-hilink-ld2410",
    "fleet-aranet",
    "fleet-airthings",
    "fleet-teltonika-eye",
)

internal const val JLAB_NOTES_BEFORE_V145 =
    "JLab earbuds. The company id is JLab's. A model can leave the JLab name off. A Bluetooth name that contains JLab is this row."

internal val JLAB_RULES_BEFORE_V145 = listOf(
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x05D6, radio = RadioKind.BLE),
)

internal val SCENTAIR_RULES_BEFORE_V145 = listOf(
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x02E5, radio = RadioKind.BLE),
)

/**
 * Catalog 145 adds SwitchBot, Shelly BLU, Hi-Link LD2410, Aranet, Airthings, and
 * Teltonika EYE when those ids are missing. A custom row with the same id stays.
 * None are bookmarked.
 * JLab drops the shared chip company id only while that built-in rule is still the
 * previous list, including the form left after the name rule was appended.
 * The JLab note updates only while it is still the previous sentence.
 * ScentAir leaves only while the built-in row is still the shared chip company id.
 * A custom row and an edited rule list stay.
 */
internal fun catalog145Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V145.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.mapNotNull { fleet ->
        if (!fleet.builtIn) return@mapNotNull fleet
        val fresh = stock[fleet.id]
        var updated = fleet
        if (fresh != null && fleet.id == "fleet-jlab" &&
            rulesStillPrevious(fleet.rules, JLAB_RULES_BEFORE_V145, fresh.rules)
        ) {
            updated = updated.copy(rules = fresh.rules)
        }
        if (fleet.id == "fleet-scentair" &&
            rulesStillPrevious(fleet.rules, SCENTAIR_RULES_BEFORE_V145, emptyList())
        ) {
            return@mapNotNull null
        }
        if (fresh != null && fleet.id == "fleet-jlab" && fleet.notes == JLAB_NOTES_BEFORE_V145) {
            updated = updated.copy(notes = fresh.notes)
        }
        updated
    }
}

internal val ADDED_IN_V146 = listOf("fleet-alliance-bt")

/**
 * Catalog 146 adds Alliance bt when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog146Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V146.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V147 = listOf("fleet-sonnet-3")

/**
 * Catalog 147 adds SONNET 3 when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog147Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V147.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V148 = listOf(
    "fleet-qingping",
    "fleet-mikrotik-tag",
    "fleet-hormann",
    "fleet-sensirion",
    "fleet-tilt",
    "fleet-ble-scale",
    "fleet-chefiq",
    "fleet-ela",
)

/**
 * Catalog 148 adds the eight home and beacon rows when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 */
internal fun catalog148Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V148.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V149 = listOf(
    "fleet-pebble",
    "fleet-sesame",
    "fleet-hubble",
    "fleet-zwift",
    "fleet-feniex",
    "fleet-vgate",
    "fleet-canon-printer",
)

internal val GOPRO_RULES_BEFORE_V149 = listOf(
    MatchRule(RuleKind.SERVICE_UUID, text = "FEA5"),
    MatchRule(RuleKind.SERVICE_UUID, text = "FEA6"),
    MatchRule(RuleKind.NAME_CONTAINS, text = "GoPro", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "GoPro*", radio = RadioKind.BLE),
)

internal const val GOPRO_NOTES_BEFORE_V149 =
    "GoPro action camera. Decoded fields can show whether it is awake, in Wi-Fi AP mode, or pairing. A Polar strap that also advertises a GoPro heart-rate service stays on Polar."

internal val KONTAKT_RULES_BEFORE_V149 = listOf(
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x01FD),
    MatchRule(RuleKind.NAME_CONTAINS, text = "Kontakt", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "Kontakt*", radio = RadioKind.BLE),
)

internal const val KONTAKT_NOTES_BEFORE_V149 =
    "Store or venue location beacon. Decoded fields can show battery, TX, and whether it is moving."

/**
 * Catalog 149 adds Pebble, Sesame, Hubble, Zwift controller, Feniex 4200,
 * Vgate iCar, and Canon printer when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * GoPro gains its company id, and the decode company id is corrected, only
 * while the built-in row is still the previous rules, note, or swapped decode.
 * Kontakt.io gains service FE6A only while the built-in rules and note are
 * still the previous ones. An edited rule list and an edited note stay.
 */
internal fun catalog149Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V149.mapNotNull { stock[it] }.filter { it.id !in have }
    val added = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return added.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        var next = fleet
        if (fleet.id == "fleet-gopro") {
            if (fleet.decode?.companyId == 0xF202) next = next.copy(decode = fresh.decode)
            if (rulesStillPrevious(fleet.rules, GOPRO_RULES_BEFORE_V149, fresh.rules)) {
                next = next.copy(rules = fresh.rules)
            }
            if (fleet.notes == GOPRO_NOTES_BEFORE_V149) next = next.copy(notes = fresh.notes)
        }
        if (fleet.id == "fleet-kontakt") {
            if (rulesStillPrevious(fleet.rules, KONTAKT_RULES_BEFORE_V149, fresh.rules)) {
                next = next.copy(rules = fresh.rules)
            }
            if (fleet.notes == KONTAKT_NOTES_BEFORE_V149) next = next.copy(notes = fresh.notes)
        }
        next
    }
}

internal val ADDED_IN_V150 = listOf(
    "fleet-specialized-turbo",
    "fleet-bm6",
    "fleet-husqvarna",
    "fleet-medcom-inspector",
    "fleet-improv",
    "fleet-eq3",
    "fleet-pinecil",
    "fleet-eufy-scale",
)

internal val TPMS_RULES_BEFORE_V150 = listOf(
    MatchRule(RuleKind.NAME_GLOB, text = "TPMS*", radio = RadioKind.BLE),
    MatchRule(RuleKind.SERVICE_UUID, text = "FBB0"),
    MatchRule(RuleKind.MANUFACTURER_DATA, companyId = 0x0001, dataPrefixHex = "80"),
    MatchRule(RuleKind.MANUFACTURER_DATA, companyId = 0x0001, dataPrefixHex = "81"),
    MatchRule(RuleKind.MANUFACTURER_DATA, companyId = 0x0001, dataPrefixHex = "82"),
    MatchRule(RuleKind.MANUFACTURER_DATA, companyId = 0x0001, dataPrefixHex = "83"),
)

internal const val TPMS_NOTES_BEFORE_V150 =
    "Aftermarket BLE valve-cap tire sensor (TPMS1 / FBB0 family). Decoded fields can show wheel, pressure, temperature, battery, and alarm. Pattern match, not that vehicle."

internal val VICTRON_RULES_BEFORE_V150 = listOf(
    MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x02E1, radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "SmartSolar *", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "SmartShunt *", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "Cerbo GX *", radio = RadioKind.BLE),
    MatchRule(RuleKind.NAME_GLOB, text = "venus-HQ*", radio = RadioKind.WIFI),
)

internal const val VICTRON_NOTES_BEFORE_V150 =
    "Victron solar controller, shunt, or GX monitor, common on an RV or a boat. The company id is Victron's, the Bluetooth name starts with SmartSolar, SmartShunt, or Cerbo GX, or the Wi-Fi name starts with venus-HQ."

internal val ECOFLOW_RULES_BEFORE_V150 = listOf(
    MatchRule(RuleKind.NAME_GLOB, text = "EF-R3*", radio = RadioKind.BLE),
)

internal const val ECOFLOW_NOTES_BEFORE_V150 =
    "EcoFlow power station. The Bluetooth name starts with EF-R3."

/**
 * Catalog 150 adds Specialized Turbo, BM6, Husqvarna, Inspector BLE, Improv Wi-Fi,
 * eQ-3, Pinecil, and eufy Smart Scale when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * Aftermarket TPMS, Victron, and EcoFlow update only while the built-in row
 * still has the previous rules or note. TPMS decode moves to TomTom's company
 * id only while it is still the old company id. EcoFlow gains a decode only
 * while the built-in row has none. An edited rule list and an edited note stay.
 */
internal fun catalog150Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V150.mapNotNull { stock[it] }.filter { it.id !in have }
    val added = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return added.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        var next = fleet
        if (fleet.id == "fleet-tpms-ble") {
            if (fleet.decode?.companyId == 0x0001) next = next.copy(decode = fresh.decode)
            if (rulesStillPrevious(fleet.rules, TPMS_RULES_BEFORE_V150, fresh.rules)) {
                next = next.copy(rules = fresh.rules)
            }
            if (fleet.notes == TPMS_NOTES_BEFORE_V150) next = next.copy(notes = fresh.notes)
        }
        if (fleet.id == "fleet-victron") {
            if (rulesStillPrevious(fleet.rules, VICTRON_RULES_BEFORE_V150, fresh.rules)) {
                next = next.copy(rules = fresh.rules)
            }
            if (fleet.notes == VICTRON_NOTES_BEFORE_V150) next = next.copy(notes = fresh.notes)
        }
        if (fleet.id == "fleet-ecoflow") {
            if (fleet.decode == null) next = next.copy(decode = fresh.decode)
            if (rulesStillPrevious(fleet.rules, ECOFLOW_RULES_BEFORE_V150, fresh.rules)) {
                next = next.copy(rules = fresh.rules)
            }
            if (fleet.notes == ECOFLOW_NOTES_BEFORE_V150) next = next.copy(notes = fresh.notes)
        }
        next
    }
}

internal val HEARING_AID_RULES_BEFORE_V151 = listOf(
    MatchRule(RuleKind.APPEARANCE, text = "0A40", radio = RadioKind.BLE),
    MatchRule(RuleKind.SERVICE_UUID, text = "1854", radio = RadioKind.BLE),
)

internal const val HEARING_AID_NOTES_BEFORE_V151 =
    "Hearing aid. The appearance value says hearing aid. The Hearing Access service counts too. Pattern match, not a person."

/**
 * Catalog 151 adds Apple's hearing aid service and Android's streaming service
 * to Hearing aid. Rules update only while they are still the previous two,
 * including the form left after the new services were appended. The note
 * updates only while it is still the previous sentence. The side and fit
 * decode is copied only while the built-in row has none. A custom row and an
 * edited rule list stay.
 */
internal fun catalog151Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-hearing-aid") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    var next = fleet
    if (fleet.decode == null) next = next.copy(decode = fresh.decode)
    if (rulesStillPrevious(fleet.rules, HEARING_AID_RULES_BEFORE_V151, fresh.rules)) {
        next = next.copy(rules = fresh.rules)
    }
    if (fleet.notes == HEARING_AID_NOTES_BEFORE_V151) next = next.copy(notes = fresh.notes)
    next
}

internal val ADDED_IN_V152 = listOf(
    "fleet-playerdata",
    "fleet-blink-charging",
    "fleet-rachio",
    "fleet-pwrview",
    "fleet-lg-sc9s",
)

/**
 * Catalog 152 adds PlayerData, Blink charger, Rachio, PWRview, and LG SC9S
 * when those ids are missing. A custom row with the same id stays.
 * The new rows are not bookmarked.
 */
internal fun catalog152Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V152.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V153 = listOf(
    "fleet-flightwall",
    "fleet-trane",
    "fleet-narwal",
)

internal const val GOVEE_NOTES_BEFORE_V153 =
    "Govee light or hygrometer. Lights usually only send a name; hygrometers can decode temp / humidity / battery below. A Bluetooth name that starts with GV5111 is a hygrometer."

internal const val LEVOIT_NOTES_BEFORE_V153 =
    "Levoit air purifier or humidifier. The name starts with LAP-, Core300, Core200, or LUH-. Espressif's company id is shared, so this row uses the name."

/**
 * Catalog 153 adds FlightWall, Trane, and Narwal when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * Notes on Govee and Levoit update only while they are still the previous sentence.
 * The Core400 and GVH7126 name rules arrive through the missing stock-rule path.
 * An edited note stays.
 */
internal fun catalog153Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V153.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-govee" -> GOVEE_NOTES_BEFORE_V153
            "fleet-levoit" -> LEVOIT_NOTES_BEFORE_V153
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V154 = listOf(
    "fleet-dash-cam",
    "fleet-v100-dashcam",
)

internal const val MOTIVE_NOTES_BEFORE_V154 =
    "Motive (KeepTruckin) electronic logging device / fleet Wi-Fi in a truck. A Bluetooth name that starts with AABL or ADBV32 is a Vehicle Gateway serial. That name is only seen while the gateway advertises it."

/**
 * Catalog 154 adds Dash cam and V100 dashcam when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * Motive notes update only while they are still the previous sentence.
 * The ADBV52JG name rule arrives through the missing stock-rule path.
 * An edited note stays. Service FC70 and a wider ADBV52 prefix stay off.
 */
internal fun catalog154Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V154.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-motive") return@map fleet
        if (fleet.notes != MOTIVE_NOTES_BEFORE_V154) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V155 = listOf("fleet-pocket")

internal const val BEE_NOTES_BEFORE_V155 =
    "Bee Pioneer wearable recorder (now Amazon). Always-on audio capture."

internal const val BEE_ATTENTION_BEFORE_V155 =
    "Bee Pioneer wearable recorder (Amazon). BLE service 03d5d5c4. It records conversations. Not proof someone is recording you. A miss is not a clean bill (off, or a different brand). Look with your eyes."

/**
 * Catalog 155 adds Pocket when that id is missing.
 * A custom row with the same id stays. Pocket is bookmarked once,
 * because Extra attention is filled in. Removing the bookmark later keeps it off.
 * Bee notes and Extra attention update only while each is still the previous sentence.
 * The advertised service d5c4 arrives through the missing stock-rule path.
 * An edited note stays. The Bee company id and the bare name Bee stay off.
 */
internal fun catalog155Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
    watchlist: List<WatchTarget> = emptyList(),
): Pair<List<Fleet>, List<WatchTarget>> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V155.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    val noted = next.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-bee") return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        var updated = fleet
        if (fleet.notes == BEE_NOTES_BEFORE_V155) updated = updated.copy(notes = fresh.notes)
        if (fleet.attentionNote == BEE_ATTENTION_BEFORE_V155) {
            updated = updated.copy(attentionNote = fresh.attentionNote)
        }
        updated
    }
    val watched = watchlist.mapNotNull { it.fleetId }.toSet()
    val addWatch = if (extras.isNotEmpty()) {
        DefaultCatalog.defaultWatchlist().filter { it.fleetId in ADDED_IN_V155 && it.fleetId !in watched }
    } else {
        emptyList()
    }
    return noted to if (addWatch.isEmpty()) watchlist else watchlist + addWatch
}

internal val ADDED_IN_V156 = listOf(
    "fleet-lime",
    "fleet-miofive",
    "fleet-powerdrive",
)

internal const val LOGITECH_NOTES_BEFORE_V156 =
    "Logitech mouse, keyboard, or webcam. Office noise."

internal const val SENNHEISER_NOTES_BEFORE_V156 =
    "Sennheiser headphones or an AMBEO soundbar. The company id is Sennheiser's, or the Bluetooth name is Sennheiser or AMBEO Soundbar."

internal const val MARSHALL_NOTES_BEFORE_V156 =
    "Marshall speaker. The Bluetooth name is STANMORE II, STANMORE III [LE], or ACTON III [LE]."

/**
 * Catalog 156 adds Lime, Miofive, and PowerDrive when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * Logitech, Sennheiser, and Marshall notes update only while each is still
 * the previous sentence. The new name rules arrive through the missing
 * stock-rule path. An edited note stays. Motive service FC70 and a wider
 * ADBV52 prefix stay off.
 */
internal fun catalog156Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V156.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-logitech" -> LOGITECH_NOTES_BEFORE_V156
            "fleet-sennheiser" -> SENNHEISER_NOTES_BEFORE_V156
            "fleet-marshall" -> MARSHALL_NOTES_BEFORE_V156
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal const val GOODYEAR_NOTES_BEFORE_V157 =
    "Goodyear intelligent-tire BLE, not the 315/433 MHz valve-stem TPMS in most cars. Pattern match, not that car."

/**
 * Catalog 157 adds the Goodyear temperature and pressure decode only while
 * the built-in row has none. The note updates only while it is still the
 * previous sentence. A custom row and an edited note stay.
 */
internal fun catalog157Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-goodyear") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    var next = fleet
    if (fleet.decode == null) next = next.copy(decode = fresh.decode)
    if (fleet.notes == GOODYEAR_NOTES_BEFORE_V157) next = next.copy(notes = fresh.notes)
    next
}

internal const val SWITCHBOT_NOTES_BEFORE_V158 =
    "SwitchBot button, meter, curtain, or other home device. The company id is SwitchBot's. The type is in the scan response. A newer model can leave that type blank."

internal const val TPMS_SERVICE_NOTES_BEFORE_V158 =
    "Bluetooth SIG Tire Pressure Monitoring System service. Any sensor that advertises that standard service."

/**
 * Catalog 158 updates the SwitchBot and TPMS service notes only while each
 * is still the previous sentence. The meter readings and the tire readings
 * are in the app, not in the saved decode. A custom row and an edited note stay.
 * An existing SwitchBot decode stays.
 */
internal fun catalog158Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn) return@map fleet
    val previous = when (fleet.id) {
        "fleet-switchbot" -> SWITCHBOT_NOTES_BEFORE_V158
        "fleet-tpms-service" -> TPMS_SERVICE_NOTES_BEFORE_V158
        else -> return@map fleet
    }
    if (fleet.notes != previous) return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    fleet.copy(notes = fresh.notes)
}

internal const val VICTRON_NOTES_BEFORE_V159 =
    "Victron solar controller, shunt, or GX monitor, common on an RV or a boat. The company id matches when the manufacturer data starts with 10. The Bluetooth name starts with SmartSolar, SmartShunt, or Cerbo GX, or the Wi-Fi name starts with venus-HQ."

internal const val XIAOMI_NOTES_BEFORE_V159 =
    "Service FE95 is used by sensors, locks, lights, scooters, and bands in that family, including some Qingping sensors. It does not name the model, and it is not a phone."

/**
 * Catalog 159 updates the Victron and Xiaomi notes only while each is still
 * the previous sentence. The model names are in the app, not in a saved decode.
 * A custom row and an edited note stay.
 */
internal fun catalog159Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn) return@map fleet
    val previous = when (fleet.id) {
        "fleet-victron" -> VICTRON_NOTES_BEFORE_V159
        "fleet-xiaomi-mihome" -> XIAOMI_NOTES_BEFORE_V159
        else -> return@map fleet
    }
    if (fleet.notes != previous) return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    fleet.copy(notes = fresh.notes)
}

internal val ADDED_IN_V160 = listOf(
    "fleet-aura-s4t",
    "fleet-go-power",
    "fleet-coolled",
    "fleet-raycon",
    "fleet-sp110e",
    "fleet-apple-pencil",
)

internal const val POWERDRIVE_NOTES_BEFORE_V160 =
    "PowerDrive Bluetooth power inverter. The Bluetooth name starts with POWERDRIVER-."

internal const val ANKER_SOLIX_NOTES_BEFORE_V160 =
    "Anker SOLIX power station. The Bluetooth name starts with SOLIX and a space."

/**
 * Catalog 160 adds Aura S4T Pro, Go Power, CoolLED, Raycon, SP110E, and
 * Apple Pencil when those ids are missing. A custom row with the same id stays.
 * The new rows are not bookmarked. PowerDrive and Anker SOLIX notes update
 * only while each is still the previous sentence. The new name rules arrive
 * through the missing stock-rule path. An edited note stays.
 */
internal fun catalog160Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V160.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-powerdrive" -> POWERDRIVE_NOTES_BEFORE_V160
            "fleet-anker-solix" -> ANKER_SOLIX_NOTES_BEFORE_V160
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V161 = listOf(
    "fleet-nanoleaf",
    "fleet-hunter-douglas",
    "fleet-nexar",
    "fleet-thinkware",
)

internal const val SCANSNAP_NOTES_BEFORE_V161 =
    "ScanSnap scanner. The Wi-Fi name starts with iX500-."

internal const val SLEEPTRACKER_NOTES_BEFORE_V161 =
    "Fullpower SleepTracker. Pattern match, not a patient."

internal const val NISSAN_NOTES_BEFORE_V161 =
    "Nissan or Infiniti phone-as-key / infotainment, or a MY ROGUE hotspot."

/**
 * Catalog 161 adds Nanoleaf, Hunter Douglas, Nexar, and Thinkware when those
 * ids are missing. A custom row with the same id stays. The new rows are not
 * bookmarked. ScanSnap, SleepTracker, and Nissan notes update only while each
 * is still the previous sentence. The new name rules arrive through the
 * missing stock-rule path. An edited note stays.
 */
internal fun catalog161Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V161.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-scansnap" -> SCANSNAP_NOTES_BEFORE_V161
            "fleet-sleeptracker" -> SLEEPTRACKER_NOTES_BEFORE_V161
            "fleet-nissan" -> NISSAN_NOTES_BEFORE_V161
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V162 = listOf(
    "fleet-sp548e",
    "fleet-speedcheck",
    "fleet-ecovacs",
)

internal const val TRIONES_NOTES_BEFORE_V162 =
    "Triones light controller. The Bluetooth name starts with Triones-. The light services are shared, so this row uses the name."

internal const val SENNHEISER_NOTES_BEFORE_V162 =
    "Sennheiser headphones or an AMBEO soundbar. The company id is Sennheiser's, or the Bluetooth name is Sennheiser, MOMENTUM TW 4, or AMBEO Soundbar."

/**
 * Catalog 162 adds SP548E, SpeedCheck, and Ecovacs when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * Triones and Sennheiser notes update only while each is still the previous
 * sentence. The new name rules arrive through the missing stock-rule path.
 * An edited note stays.
 */
internal fun catalog162Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V162.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-triones" -> TRIONES_NOTES_BEFORE_V162
            "fleet-sennheiser" -> SENNHEISER_NOTES_BEFORE_V162
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V163 = listOf(
    "fleet-aquanta",
    "fleet-ring-chime",
    "fleet-ekg",
)

internal const val BROTHER_NOTES_BEFORE_V163 =
    "Brother printer. The Wi-Fi name is DIRECT-, two characters, then MFC-. A Bluetooth name that starts with RJ-4230B_ is a RuggedJet printer."

/**
 * Catalog 163 adds Aquanta, Ring Chime, and EKG when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * The Brother note updates only while it is still the previous sentence.
 * The new Wi-Fi rule arrives through the missing stock-rule path.
 * An edited note stays.
 */
internal fun catalog163Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V163.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        if (fleet.id != "fleet-brother") return@map fleet
        if (fleet.notes != BROTHER_NOTES_BEFORE_V163) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V164 = listOf(
    "fleet-botslab",
    "fleet-glocalme",
    "fleet-ancel",
    "fleet-bond",
    "fleet-smartbox",
    "fleet-earfun",
)

internal const val GOOGLE_NOTES_BEFORE_V164 =
    "Pixel phone or Chromecast. Fast Pair accessories are the Fast Pair row."

internal const val VIZIO_NOTES_BEFORE_V164 =
    "Vizio TV or the Vizio app. The company id is Vizio's. A Wi-Fi name that starts with VIZIOCastDisplay is a Vizio TV."

internal val ADDED_IN_V165 = listOf(
    "fleet-jabra",
    "fleet-soundpeats",
    "fleet-twinkly",
    "fleet-fellow",
    "fleet-onn",
    "fleet-havit",
)

internal const val JBL_NOTES_BEFORE_V165 =
    "JBL, Harman Kardon, or some car-audio BLE. Headphones, speakers, or a head unit."

internal const val CANON_PRINTER_NOTES_BEFORE_V165 =
    "Canon inkjet printer during wireless setup. The Wi-Fi name starts with Canon_ij_. That network is temporary. A camera stays on the Canon row. Bluetooth does not match."

internal const val GLINET_NOTES_BEFORE_V165 =
    "GL.iNet travel router. Chip-module boards without a GL name miss."

internal const val HP_NOTES_BEFORE_V165 =
    "HP home/office printer (ENVY, HP-Print, DIRECT-HP). Office noise. Not HPE Aruba campus Wi-Fi."

/**
 * Catalog 164 adds Botslab, GlocalMe, ANCEL, Bond, SmartBox, and EarFun when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * The Google and Vizio notes update only while each is still the previous sentence.
 * The new Wi-Fi rules arrive through the missing stock-rule path.
 * An edited note stays. An edited rule list stays.
 */
internal fun catalog164Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V164.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-google" -> GOOGLE_NOTES_BEFORE_V164
            "fleet-vizio" -> VIZIO_NOTES_BEFORE_V164
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

/**
 * Catalog 165 adds Jabra, SOUNDPEATS, Twinkly, Fellow Aiden, onn., and HAVIT when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * The JBL, Canon printer, GL.iNet, and HP notes update only while each is still the previous sentence.
 * The new name rules arrive through the missing stock-rule path.
 * An edited note stays. An edited rule list stays.
 */
internal fun catalog165Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V165.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = when (fleet.id) {
            "fleet-jbl" -> JBL_NOTES_BEFORE_V165
            "fleet-canon-printer" -> CANON_PRINTER_NOTES_BEFORE_V165
            "fleet-glinet" -> GLINET_NOTES_BEFORE_V165
            "fleet-hp" -> HP_NOTES_BEFORE_V165
            else -> return@map fleet
        }
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V166 = listOf(
    "fleet-cmf",
    "fleet-rt270",
    "fleet-shelly-plus",
    "fleet-ddpai",
    "fleet-sump-alarm",
)

internal const val JBL_NOTES_BEFORE_V166 =
    "JBL, Harman Kardon, or some car-audio BLE. Headphones, speakers, or a head unit. The Bluetooth name HK Onyx Studio 4 is that speaker. A longer name does not match."

/**
 * Catalog 166 adds CMF, RT270, Shelly Plus 1, DDPAI, and Sump Alarm when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 * The JBL note updates only while it is still the previous sentence.
 * The Onyx Studio 9 rule arrives through the missing stock-rule path.
 * An edited note stays. An edited rule list stays.
 */
internal fun catalog166Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V166.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        if (fleet.id != "fleet-jbl" || fleet.notes != JBL_NOTES_BEFORE_V166) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

internal val ADDED_IN_V167 = listOf(
    "fleet-heavys",
    "fleet-seaconnect",
)

/**
 * Catalog 167 adds Heavys and SeaConnect 370 when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 */
internal fun catalog167Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V167.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V168 = listOf(
    "fleet-cync",
    "fleet-easystart",
    "fleet-hptuners",
    "fleet-sitesage",
    "fleet-taramps",
    "fleet-ufi",
    "fleet-vm207",
)

/**
 * Catalog 168 adds Cync, EasyStart, HP Tuners, SiteSage, TARAMPS, uFi, and VM-207
 * when those ids are missing. A custom row with the same id stays. The new rows are not bookmarked.
 */
internal fun catalog168Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V168.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V169 = listOf(
    "fleet-shelly-1pm-mini",
    "fleet-wiz",
)

/**
 * Catalog 169 adds Shelly 1PM Mini Gen4 and WiZ when those ids are missing.
 * A custom row with the same id stays. The new rows are not bookmarked.
 */
internal fun catalog169Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V169.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

internal val ADDED_IN_V170 = listOf(
    "fleet-sram",
    "fleet-powerstep",
    "fleet-carback",
)

internal const val NISSAN_NOTES_BEFORE_V170 =
    "Nissan or Infiniti phone-as-key / infotainment, a MY ROGUE hotspot, or a Wi-Fi name that starts with NISSAN_HotSpot_."

/**
 * Catalog 170 adds SRAM, PowerStep, and Trek CarBack when those ids are
 * missing. A custom row with the same id stays. The new rows are not
 * bookmarked. Nissan notes update only while they are still the previous
 * sentence. The new Wi-Fi rule arrives through the missing stock-rule path.
 * An edited note stays.
 */
internal fun catalog170Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V170.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-nissan") return@map fleet
        if (fleet.notes != NISSAN_NOTES_BEFORE_V170) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

/**
 * Catalog 141 turns the two Wi-Fi voice switches on once.
 * A phone that reaches 141 and then turns one off keeps that choice.
 */
internal fun catalog141Settings(settings: AppSettings): AppSettings =
    if (settings.alertVoiceWifiName && settings.alertVoiceWifiHidden) {
        settings
    } else {
        settings.copy(alertVoiceWifiName = true, alertVoiceWifiHidden = true)
    }

/**
 * Catalog 141 adds Pacific Track when that id is missing.
 * A custom row with the same id stays. The new row is not bookmarked.
 */
internal fun catalog141Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V141.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

/**
 * Catalog 140 adds the Round 5 rows when those ids are missing.
 * A custom row with the same id stays. None are bookmarked.
 * Notes on the eight existing rows update only while they are still the previous sentence.
 * New rules arrive through the missing stock-rule path. An edited note stays.
 */
internal fun catalog140Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V140.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn) return@map fleet
        val previous = NOTES_BEFORE_V140[fleet.id] ?: return@map fleet
        if (fleet.notes != previous) return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        fleet.copy(notes = fresh.notes)
    }
}

/**
 * Catalog 139 replaces the Meshtastic service UUID only while that built-in
 * rule is still 6ba1b218. The name rules stay. A custom row and an edited
 * rule list stay. The note updates only while it is still the previous sentence.
 */
internal fun catalog139Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-meshtastic") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    val previous = fresh.rules.map { rule ->
        if (rule.kind == RuleKind.SERVICE_UUID) rule.copy(text = "6ba1b218") else rule
    }
    var next = fleet
    if (rulesStillPrevious(fleet.rules, previous, fresh.rules)) next = next.copy(rules = fresh.rules)
    if (fleet.notes == MESHTASTIC_NOTES_BEFORE_V139) next = next.copy(notes = fresh.notes)
    next
}

/**
 * Catalog 115 tightens Porkchop to the exact name PORKCHOP. The M5PORKCHOP
 * prefix and vendor IE 50:52:4B stay. Rules are replaced only while they are
 * still the previous four, including the form left after the new exact name
 * was appended. A custom row and an edited rule list stay.
 */
internal fun catalog115Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-porkchop") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    if (rulesStillPrevious(fleet.rules, PORKCHOP_RULES_BEFORE_V115, fresh.rules)) {
        fleet.copy(rules = fresh.rules)
    } else {
        fleet
    }
}

private fun rulesStillPrevious(
    rules: List<MatchRule>,
    previous: List<MatchRule>,
    stockRules: List<MatchRule>,
): Boolean {
    if (rules == stockRules) return false
    if (rules == previous) return true
    val patched = previous + stockRules.filter { it !in previous }
    return rules == patched
}

private fun builtInTextNeedsRefresh(
    fleet: Fleet,
    stock: Fleet,
    previousRules: List<MatchRule>,
    previousName: String,
    previousNotes: String,
    previousAttention: String,
): Boolean = rulesStillPrevious(fleet.rules, previousRules, stock.rules) ||
    fleet.name == previousName ||
    fleet.notes == previousNotes ||
    fleet.attentionNote == previousAttention

private fun refreshBuiltIn(
    fleet: Fleet,
    fresh: Fleet,
    previousRules: List<MatchRule>,
    previousName: String,
    previousNotes: String,
    previousAttention: String,
): Fleet {
    var next = fleet
    if (rulesStillPrevious(fleet.rules, previousRules, fresh.rules)) next = next.copy(rules = fresh.rules)
    if (fleet.name == previousName) next = next.copy(name = fresh.name)
    if (fleet.notes == previousNotes) next = next.copy(notes = fresh.notes)
    if (fleet.attentionNote == previousAttention) next = next.copy(attentionNote = fresh.attentionNote)
    return next
}

/**
 * Catalog 110 adds BTHome when that id is missing. A custom row with the
 * same id stays. The row is not bookmarked.
 */
internal fun catalog110Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V110.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

/**
 * Catalog 109 adds Sidewalk when that id is missing. A custom row with the
 * same id stays. The row is not bookmarked. The Amazon note gains one sentence
 * when the built-in row still has the catalog 108 sentence. An edited note stays.
 */
internal fun catalog109Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V109.mapNotNull { stock[it] }.filter { it.id !in have }
    val next = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return next.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-amazon") return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        if (fleet.notes != AMAZON_NOTES_BEFORE_V109) fleet else fleet.copy(notes = fresh.notes)
    }
}

/**
 * Catalog 108 adds Matter when that id is missing. A custom row with the
 * same id stays. The row is not bookmarked.
 */
internal fun catalog108Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V108.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

/**
 * Catalog 107 adds HomeKit when that id is missing. A custom row with the
 * same id stays. The row is not bookmarked.
 */
internal fun catalog107Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V107.mapNotNull { stock[it] }.filter { it.id !in have }
    return if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
}

/**
 * Catalog 106 copies the Remote ID note when the built-in row still says the
 * French plate does not fill a position. An edited note stays. A custom copy
 * that is not built-in is left alone.
 */
internal fun catalog106Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-remote-id") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    if (fleet.notes != REMOTE_ID_NOTES_BEFORE_V106) fleet else fleet.copy(notes = fresh.notes)
}

/**
 * Catalog 105 copies the Find Hub decode onto the built-in row. The ephemeral
 * id is 20 or 32 bytes, from the payload length. The hashed flags line says
 * whether that byte is present. A custom copy that is not built-in is left alone.
 */
internal fun catalog105Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-find-hub") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    fleet.copy(decode = fresh.decode)
}

/**
 * Catalog 104 copies the Find Hub decode onto the built-in row. Frame 0x40 is
 * normal mode. The stock note is copied only when the row still has the catalog
 * 103 sentence. An edited note stays. A custom copy that is not built-in is left alone.
 */
internal fun catalog104Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> = fleets.map { fleet ->
    if (!fleet.builtIn || fleet.id != "fleet-find-hub") return@map fleet
    val fresh = stock[fleet.id] ?: return@map fleet
    val notes = if (fleet.notes == FIND_HUB_NOTES_BEFORE_V104) fresh.notes else fleet.notes
    fleet.copy(decode = fresh.decode, notes = notes)
}

/**
 * Catalog 103 adds Meta Quest when that id is missing. A custom row with the
 * same id stays. The row is not bookmarked. The glasses note is copied only
 * when the built-in row still has the catalog 102 sentence. An edited note stays.
 */
internal fun catalog103Migrate(
    fleets: List<Fleet>,
    stock: Map<String, Fleet>,
): List<Fleet> {
    val have = fleets.map { it.id }.toSet()
    val extras = ADDED_IN_V103.mapNotNull { stock[it] }.filter { it.id !in have }
    val added = if (extras.isEmpty()) fleets else (fleets + extras).sortedBy { it.name.lowercase() }
    return added.map { fleet ->
        if (!fleet.builtIn || fleet.id != "fleet-meta-glasses") return@map fleet
        val fresh = stock[fleet.id] ?: return@map fleet
        if (fleet.notes != META_GLASSES_NOTES_BEFORE_V103) fleet else fleet.copy(notes = fresh.notes)
    }
}

/**
 * Catalog 99 copies the DJI note when the built-in row still has the catalog 98
 * sentence. The older DroneID vendor IE is added by the stock-rule merge. A custom
 * copy that is not built-in is left alone. An edited note stays.
 */
internal fun catalog99Dji(fleet: Fleet, stock: Fleet): Fleet {
    if (!fleet.builtIn || fleet.id != "fleet-dji" || fleet.id != stock.id) return fleet
    val notes = if (fleet.notes == DJI_NOTES_BEFORE_V99) stock.notes else fleet.notes
    return fleet.copy(notes = notes)
}

/**
 * Catalog 98 drops Samsung company ID 0x0075 from the built-in SmartTag row.
 * That ID is Samsung Electronics generally. A rule the operator added with a
 * different company ID stays. A custom copy that is not built-in is left alone.
 * The stock note is copied only when the row still has the catalog 97 sentence.
 */
internal fun catalog98SmartTag(fleet: Fleet, stock: Fleet): Fleet {
    if (!fleet.builtIn || fleet.id != "fleet-smarttag" || fleet.id != stock.id) return fleet
    val rules = fleet.rules.filterNot { rule ->
        rule.kind == RuleKind.MANUFACTURER_ID && rule.companyId == 0x0075
    }
    val notes = if (fleet.notes == SMARTTAG_NOTES_BEFORE_V98) stock.notes else fleet.notes
    return fleet.copy(rules = rules, notes = notes)
}
