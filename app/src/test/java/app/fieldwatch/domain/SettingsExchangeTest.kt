package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsExchangeTest {
    @Test
    fun unknownClassIsOtherAndNewerFormatWaits() {
        val pack = SettingsExchange.pack(
            settings = AppSettings(),
            filter = FilterState(),
            presets = emptyList(),
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.1.42",
            exportedAt = "2026-11-08T00:00:00Z",
        )
        val encoded = SettingsExchange.encode(pack)
        val json = encoded.replace("\"classes\": []", "\"classes\": [\"NOT_A_CLASS\"]")
        val parsed = SettingsExchange.parse(json)
        assertEquals(setOf(SignatureClass.OTHER), parsed.filter.classes)
        val newer = encoded.replace("\"formatVersion\": 1", "\"formatVersion\": 2")
        try {
            SettingsExchange.parse(newer)
            throw AssertionError("expected a newer format to wait for an app update")
        } catch (e: CatalogNeedsNewerApp) {
            assertEquals("formatVersion 2", e.token)
        }
    }

    @Test
    fun aSavedSceneViewOpensAsByClass() {
        val settings = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"viewMode":"SCENE"}""",
        )
        assertEquals(ViewMode.BY_CLASS, settings.viewMode)
    }

    @Test
    fun upgradeShowsTheLiveTourOnce() {
        val saved = AppSettings(liveTourDone = true)
        val offered = saved.offerLiveTourOnce()
        assertFalse(offered.liveTourDone)
        assertEquals(LIVE_TOUR_REV, offered.liveTourRev)
        val dismissed = offered.copy(liveTourDone = true)
        assertEquals(dismissed, dismissed.offerLiveTourOnce())
    }

    @Test
    fun importKeepsThisPhonesLiveTour() {
        val local = localConfig(
            settings = AppSettings(
                liveTourDone = true,
                liveTourRev = LIVE_TOUR_REV,
                disclaimerAccepted = true,
                disclaimerRev = DISCLAIMER_REV,
            ),
        )
        val pack = SettingsExchange.pack(
            settings = AppSettings(liveTourDone = false, liveTourRev = 0),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.1.27",
            exportedAt = "2026-10-20T00:00:00Z",
        )
        val (next, _) = SettingsExchange.apply(local, pack)
        assertTrue(next.settings.liveTourDone)
        assertEquals(LIVE_TOUR_REV, next.settings.liveTourRev)
    }

    @Test
    fun importKeepsHearAdvertisementsOnThisPhone() {
        val off = localConfig(settings = AppSettings(bleHearAdvertisement = false))
        val packOn = SettingsExchange.pack(
            settings = AppSettings(bleHearAdvertisement = true),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.2.6",
            exportedAt = "2026-12-15T00:00:00Z",
        )
        assertFalse(SettingsExchange.apply(off, packOn).first.settings.bleHearAdvertisement)
        val on = localConfig(settings = AppSettings(bleHearAdvertisement = true))
        val packOff = SettingsExchange.pack(
            settings = AppSettings(bleHearAdvertisement = false),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.2.6",
            exportedAt = "2026-12-15T00:00:00Z",
        )
        assertTrue(SettingsExchange.apply(on, packOff).first.settings.bleHearAdvertisement)
    }

    @Test
    fun importKeepsThisPhonesAutomationSwitch() {
        val off = localConfig(settings = AppSettings(automationAllowed = false))
        val packOn = SettingsExchange.pack(
            settings = AppSettings(automationAllowed = true),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.2.5",
            exportedAt = "2026-12-07T00:00:00Z",
        )
        assertFalse(SettingsExchange.apply(off, packOn).first.settings.automationAllowed)
        val on = localConfig(settings = AppSettings(automationAllowed = true))
        val packOff = SettingsExchange.pack(
            settings = AppSettings(automationAllowed = false),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.2.5",
            exportedAt = "2026-12-07T00:00:00Z",
        )
        assertTrue(SettingsExchange.apply(on, packOff).first.settings.automationAllowed)
    }

    @Test
    fun savedSettingsWithoutTheSwitchStayOff() {
        val settings = SettingsExchange.json.decodeFromString(AppSettings.serializer(), "{}")
        assertFalse(settings.automationAllowed)
        assertFalse(settings.bleHearAdvertisement)
        assertFalse(settings.exportSitOnEnd)
        assertFalse(settings.scanOnBoot)
        assertFalse(settings.alertSoundMuted)
        assertFalse(settings.alertFeed)
        assertEquals("", settings.alertFeedPackage)
        assertEquals("", settings.alertFeedToken)
        assertTrue(settings.alertFeedWatched)
        assertFalse(settings.alertFeedQuiet)
        assertFalse(settings.alertFeedTracker)
        assertFalse(settings.alertFeedDrone)
        assertFalse(settings.alertFeedSwarm)
        assertFalse(settings.alertFeedEmergency)
        assertFalse(settings.alertFeedGnss)
        assertFalse(settings.alertFeedCell)
        assertFalse(settings.alertFeedTrusted)
        assertFalse(settings.alertFeedCamera)
        assertTrue(settings.alertFeedRssi)
        assertFalse(settings.alertFeedAddress)
        assertFalse(settings.alertFeedPosition)
    }

    @Test
    fun importKeepsThisPhonesAlertFeedAim() {
        val local = localConfig(
            settings = AppSettings(
                alertFeed = false,
                alertFeedPackage = "net.dinglisch.android.taskerm",
                alertFeedToken = "K7M2N4P8",
                alertFeedAddress = false,
                alertFeedPosition = false,
                alertFeedWatched = true,
                alertFeedQuiet = false,
                alertFeedRssi = true,
            ),
        )
        val pack = SettingsExchange.pack(
            settings = AppSettings(
                alertFeed = true,
                alertFeedPackage = "com.arlosoft.macrodroid",
                alertFeedToken = "ZZZZZZZZ",
                alertFeedAddress = true,
                alertFeedPosition = true,
                alertFeedWatched = false,
                alertFeedQuiet = true,
                alertFeedRssi = false,
            ),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.2.5",
            exportedAt = "2026-12-07T00:00:00Z",
        )
        val next = SettingsExchange.apply(local, pack).first.settings
        assertFalse(next.alertFeed)
        assertEquals("net.dinglisch.android.taskerm", next.alertFeedPackage)
        assertEquals("K7M2N4P8", next.alertFeedToken)
        assertFalse(next.alertFeedAddress)
        assertFalse(next.alertFeedPosition)
        assertFalse(next.alertFeedWatched)
        assertTrue(next.alertFeedQuiet)
        assertFalse(next.alertFeedRssi)
    }

    @Test
    fun importCanTurnOnSitSaveAndBootScan() {
        val local = localConfig(
            settings = AppSettings(automationAllowed = true, exportSitOnEnd = false, scanOnBoot = false),
        )
        val pack = SettingsExchange.pack(
            settings = AppSettings(automationAllowed = false, exportSitOnEnd = true, scanOnBoot = true),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.2.5",
            exportedAt = "2026-12-07T00:00:00Z",
        )
        val next = SettingsExchange.apply(local, pack).first.settings
        assertTrue(next.automationAllowed)
        assertTrue(next.exportSitOnEnd)
        assertTrue(next.scanOnBoot)
    }

    @Test
    fun factorySettingsVoiceAndJump() {
        val stock = AppSettings()
        assertTrue(stock.alertVoice)
        assertTrue(stock.gnssVoice)
        assertEquals(AlertVoiceWhat.BOTH, stock.alertVoiceWhat)
        assertTrue(stock.alertVoiceWifiName)
        assertTrue(stock.alertVoiceWifiHidden)
        assertTrue(stock.snapToBeep)
        assertTrue(stock.darkTheme)
        assertTrue(stock.keepScreenOn)
        assertTrue(stock.alertBeep)
        assertFalse(stock.alertSoundMuted)
        assertEquals(ViewMode.BY_CLASS, stock.viewMode)
        assertTrue(stock.showRssiBar)
        assertFalse(stock.showLivePath)
        assertEquals(0.5f, stock.livePathSplit, 0.001f)
        assertTrue(stock.showFleetName)
        assertTrue(stock.showFrequency)
        assertTrue(stock.showSeenTimes)
    }

    private val stockFleets = DefaultCatalog.fleets()
    private val stockPresets = FilterEngine().defaultPresets(stockFleets)

    private fun localConfig(
        settings: AppSettings = AppSettings(
            disclaimerAccepted = true,
            disclaimerRev = DISCLAIMER_REV,
            nightMode = false,
            demoMode = false,
        ),
        filter: FilterState = FilterState(),
        presets: List<FilterPreset> = stockPresets,
        watchlist: List<WatchTarget> = DefaultCatalog.defaultWatchlist(),
        hiddenPresetIds: Set<String> = emptySet(),
        fleets: List<Fleet> = stockFleets,
    ) = PersistedConfig(
        version = 72,
        fleets = fleets,
        filter = filter,
        presets = presets,
        watchlist = watchlist,
        settings = settings,
        arrivalKnownKeys = setOf("BLE:AA:BB:CC:DD:EE:FF"),
        hiddenPresetIds = hiddenPresetIds,
    )

    private fun samplePack() = SettingsExchange.pack(
        settings = AppSettings(
            disclaimerAccepted = false,
            disclaimerRev = 0,
            nightMode = true,
            darkTheme = false,
            demoMode = true,
            keepScreenOn = false,
            takEnabled = true,
            takHost = "192.168.0.9",
        ),
        filter = FilterState(showWifi = false, showBle = true),
        presets = stockPresets + FilterPreset(
            id = "custom-plaza",
            name = "plaza -80",
            filter = FilterState(rssiMin = -80, showWifi = false, showBle = true),
        ),
        watchlist = listOf(
            WatchTarget(
                id = "named-bag",
                deviceKey = "BLE:C3:A6:A9:11:22:33",
                label = "bag tag",
                alert = true,
                observerNotes = "in the bag",
                mine = true,
            ),
            WatchTarget(
                id = "watch-airtag",
                fleetId = "fleet-airtag",
                label = "Apple AirTags",
            ),
        ),
        hiddenPresetIds = setOf("hide-phones"),
        appVersion = "1.0.1",
        exportedAt = "2026-09-16T00:00:00Z",
    )

    @Test
    fun roundTripKeepsNamedRadiosAndPresets() {
        val json = SettingsExchange.encode(samplePack())
        assertTrue(json.contains("\"format\": \"fieldwatch-settings\""))
        assertFalse(json.contains("\"fleets\""))
        val pack = SettingsExchange.parse(json)
        assertEquals(SettingsPack.FORMAT, pack.format)
        assertEquals(1, pack.watchlist.count { it.deviceKey == "BLE:C3:A6:A9:11:22:33" })
        assertEquals("in the bag", pack.watchlist.single { it.deviceKey != null }.observerNotes)
        assertTrue(pack.watchlist.single { it.deviceKey != null }.mine)
        val legacy = SettingsExchange.json.decodeFromString(
            WatchTarget.serializer(),
            """{"id":"n","deviceKey":"BLE:AA:BB:CC:DD:EE:FF","label":"bag","observerNotes":"in the bag"}""",
        )
        assertEquals("in the bag", legacy.observerNotes)
        assertFalse(legacy.mine)
        assertFalse(legacy.alertOnGone)
        val quietOn = SettingsExchange.json.decodeFromString(
            WatchTarget.serializer(),
            """{"id":"q","deviceKey":"BLE:AA:BB:CC:DD:EE:FF","label":"bag","alertOnGone":true}""",
        )
        assertTrue(quietOn.alertOnGone)
        assertFalse(pack.filter.hideMine)
        val oldFilter = SettingsExchange.json.decodeFromString(
            FilterState.serializer(),
            """{"showWifi":false,"showBle":true}""",
        )
        assertFalse(oldFilter.hideMine)
        assertFalse(oldFilter.hideRandomizedBle)
        assertFalse(oldFilter.hideNearOwner)
        assertFalse(oldFilter.hideAwayOwner)
        assertFalse(oldFilter.hideAppleFindMy)
        assertFalse(oldFilter.showWifi)
        assertEquals("plaza -80", pack.presets.last().name)
        assertEquals(setOf("hide-phones"), pack.hiddenPresetIds)
        assertTrue(pack.filter.showBle)
        assertFalse(pack.filter.showWifi)
    }

    @Test
    fun applyReplacesSetupButKeepsCatalogDisclaimerAndSeenKeys() {
        val customFleet = Fleet(
            id = "custom-keep-me",
            name = "Keep me",
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "KeepMe")),
        )
        val local = localConfig(
            fleets = stockFleets + customFleet,
            filter = FilterState(showWifi = true, showBle = true),
            watchlist = DefaultCatalog.defaultWatchlist(),
        )
        val (next, result) = SettingsExchange.apply(local, samplePack())
        assertEquals(null, result.error)
        assertEquals(1, result.namedRadios)
        assertEquals(1, result.signatureWatches)
        assertEquals(stockPresets.size + 1, result.presets)
        assertTrue(result.summary().contains("1 named radio"))
        assertTrue(next.settings.nightMode)
        assertTrue(next.settings.darkTheme)
        assertTrue(next.settings.demoMode)
        assertEquals("192.168.0.9", next.settings.takHost)
        assertTrue(next.settings.disclaimerAccepted)
        assertEquals(DISCLAIMER_REV, next.settings.disclaimerRev)
        assertFalse(next.filter.showWifi)
        assertEquals(setOf("hide-phones"), next.hiddenPresetIds)
        assertTrue(next.presets.any { it.id == "custom-plaza" })
        assertEquals("bag tag", next.watchlist.single { it.deviceKey != null }.label)
        assertTrue(next.watchlist.single { it.deviceKey != null }.mine)
        assertEquals("in the bag", next.watchlist.single { it.deviceKey != null }.observerNotes)
        assertTrue(next.fleets.any { it.id == "custom-keep-me" })
        assertEquals(local.fleets.size, next.fleets.size)
        assertEquals(setOf("BLE:AA:BB:CC:DD:EE:FF"), next.arrivalKnownKeys)
    }

    @Test
    fun importCopiesATypedCallsignAndLeavesTheInstallTag() {
        val local = localConfig(
            settings = AppSettings(takCallsign = "", disclaimerAccepted = true, disclaimerRev = DISCLAIMER_REV),
        ).copy(takInstallTag = "AB23", takLegacySelfRetired = false)
        val named = SettingsExchange.pack(
            settings = AppSettings(takCallsign = "  Scout 1  "),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.1.27",
            exportedAt = "2026-10-19T00:00:00Z",
        )
        val (next, _) = SettingsExchange.apply(local, named)
        assertEquals("AB23", next.takInstallTag)
        assertFalse(next.takLegacySelfRetired)
        assertEquals("Scout 1", next.settings.takCallsign)
        val blank = SettingsExchange.pack(
            settings = AppSettings(takCallsign = "   "),
            filter = FilterState(),
            presets = stockPresets,
            watchlist = emptyList(),
            hiddenPresetIds = emptySet(),
            appVersion = "1.1.27",
            exportedAt = "2026-10-19T00:00:00Z",
        )
        val (cleared, _) = SettingsExchange.apply(next, blank)
        assertEquals("", cleared.settings.takCallsign)
        assertEquals("AB23", cleared.takInstallTag)
        assertEquals("Fieldwatch-AB23", TakInstall.callsign(cleared.settings.takCallsign, cleared.takInstallTag))
    }

    @Test
    fun applyTwiceIsIdempotent() {
        val local = localConfig()
        val (once, _) = SettingsExchange.apply(local, samplePack())
        val (twice, result) = SettingsExchange.apply(once, samplePack())
        assertEquals(once, twice)
        assertEquals(1, result.namedRadios)
    }

    @Test
    fun takImportWarningOnlyWhenFeedOrDestinationChanges() {
        val local = AppSettings(takEnabled = false, takHost = "239.2.3.1", takPort = 10011)
        assertEquals(null, SettingsExchange.takImportWarning(local, local.copy()))
        val sameOn = SettingsExchange.takImportWarning(
            local.copy(takEnabled = true, takHost = "192.168.0.9", takPort = 10011),
            local.copy(takEnabled = true, takHost = "192.168.0.9", takPort = 10011),
        )
        assertEquals(null, sameOn)
        val turnsOn = SettingsExchange.takImportWarning(local, local.copy(takEnabled = true))
        assertTrue(turnsOn!!.contains("turns the TAK / CoT feed on"))
        assertTrue(turnsOn.contains("239.2.3.1:10011"))
        val newHost = SettingsExchange.takImportWarning(local, local.copy(takHost = "10.0.0.8", takPort = 4242))
        assertTrue(newHost!!.contains("10.0.0.8:4242"))
        assertTrue(newHost.contains("stays off"))
        val caseOnly = SettingsExchange.takImportWarning(
            local.copy(takHost = "ata.example"),
            local.copy(takHost = "ATA.example"),
        )
        assertEquals(null, caseOnly)
    }

    @Test
    fun parseRejectsSignaturePackAndEmpty() {
        val signatures = SignatureExchange.encode(
            SignatureExchange.pack(
                fleets = stockFleets.take(1),
                catalogVersion = 1,
                appVersion = "1.0.1",
                exportedAt = "2026-09-16T00:00:00Z",
            ),
        )
        try {
            SettingsExchange.parse(signatures)
            throw AssertionError("expected parse to fail")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("signature pack"))
        }
        try {
            SettingsExchange.parse("")
            throw AssertionError("expected parse to fail")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("empty"))
        }
        try {
            SettingsExchange.parse("{\"version\":68,\"fleets\":[]}")
            throw AssertionError("expected parse to fail")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Not a Fieldwatch settings pack"))
        }
    }

    @Test
    fun gnssSettingsRoundTripAndOldNamesStillLoad() {
        val tuned = AppSettings(
            gnssMonitor = true,
            gnssSensitivity = GnssSensitivity.HIGH,
            gnssAlertFloor = GnssAlertFloor.LOW,
            gnssSpoofChecks = true,
            gnssBeep = false,
            gnssVoice = true,
            gnssShade = true,
            gnssFullTracking = true,
            gnssCorrelation = true,
            gnssInvertAgc = true,
            gnssRawLog = true,
        )
        val encoded = SettingsExchange.encode(
            SettingsExchange.pack(
                settings = tuned,
                filter = FilterState(),
                presets = emptyList(),
                watchlist = emptyList(),
                hiddenPresetIds = emptySet(),
                appVersion = "1.1.22",
                exportedAt = "2026-10-08T00:00:00Z",
            ),
        )
        assertTrue(encoded.contains("\"gnssSensitivity\": \"HIGH\""))
        assertTrue(encoded.contains("\"gnssMonitor\": true"))
        assertTrue(encoded.contains("\"gnssRawLog\": true"))
        val parsed = SettingsExchange.parse(encoded)
        assertEquals(tuned.gnssSettings(), parsed.settings.gnssSettings())
        val (next, _) = SettingsExchange.apply(localConfig(), parsed)
        assertEquals(tuned.gnssSettings(), next.settings.gnssSettings())

        val fromOld = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"gnssSensitivity":"NORMAL","gnssSpoofChecks":true}""",
        )
        assertEquals(GnssSensitivity.MEDIUM, fromOld.gnssSensitivity)
        assertTrue(fromOld.gnssSpoofChecks)
        val fromLess = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"gnssSensitivity":"LESS"}""",
        )
        assertEquals(GnssSensitivity.LOW, fromLess.gnssSensitivity)
        val fromMore = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"gnssSensitivity":"MORE"}""",
        )
        assertEquals(GnssSensitivity.HIGH, fromMore.gnssSensitivity)
        val trackerMissing = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"keepScreenOn":true}""",
        )
        assertEquals(TrackerSensitivity.STANDARD, trackerMissing.trackerSensitivity)
        assertTrue(trackerMissing.keepScreenOn)
        val trackerBad = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"trackerSensitivity":"MEDIUM","keepScreenOn":true}""",
        )
        assertEquals(TrackerSensitivity.STANDARD, trackerBad.trackerSensitivity)
        assertTrue(trackerBad.keepScreenOn)
        val trackerNope = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"trackerSensitivity":"nope","trackerFollow":true}""",
        )
        assertEquals(TrackerSensitivity.STANDARD, trackerNope.trackerSensitivity)
        assertTrue(trackerNope.trackerFollow)
        val trackerNull = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"trackerSensitivity":null,"trackerPlaces":true}""",
        )
        assertEquals(TrackerSensitivity.STANDARD, trackerNull.trackerSensitivity)
        assertTrue(trackerNull.trackerPlaces)
        val trackerLow = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"trackerSensitivity":"low"}""",
        )
        assertEquals(TrackerSensitivity.LOW, trackerLow.trackerSensitivity)
        val trackerHigh = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"trackerSensitivity":"HIGH"}""",
        )
        assertEquals(TrackerSensitivity.HIGH, trackerHigh.trackerSensitivity)
        val tunedTracker = AppSettings(trackerSensitivity = TrackerSensitivity.HIGH, trackerFollow = true)
        val trackerEncoded = SettingsExchange.encode(
            SettingsExchange.pack(
                settings = tunedTracker,
                filter = FilterState(),
                presets = emptyList(),
                watchlist = emptyList(),
                hiddenPresetIds = emptySet(),
                appVersion = "1.2.5",
                exportedAt = "2026-12-07T00:00:00Z",
            ),
        )
        assertTrue(trackerEncoded.contains("\"trackerSensitivity\": \"HIGH\""))
        val trackerBack = SettingsExchange.parse(trackerEncoded)
        val (applied, _) = SettingsExchange.apply(localConfig(), trackerBack)
        assertEquals(TrackerSensitivity.HIGH, applied.settings.trackerSensitivity)
        assertTrue(applied.settings.trackerFollow)
        val missing = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"keepScreenOn":true}""",
        )
        assertFalse(missing.gnssMonitor)
        assertEquals(GnssSensitivity.MEDIUM, missing.gnssSensitivity)
        assertEquals(TakGnssSend.OFF, missing.takGnss)
        assertEquals(TakGnssHold.HOUR, missing.takGnssHold)
        assertEquals(TakGnssHold.HOUR, missing.takRadioHold)
        assertFalse(missing.takLiveList)
        assertTrue(missing.alertVoiceWifiName)
        assertTrue(missing.alertVoiceWifiHidden)
        assertEquals(TakFloodSend.OFF, missing.takFlood)
        assertEquals("", missing.takCallsign)
        assertEquals(GnssAlertFloor.MEDIUM, missing.gnssAlertFloor)
        assertTrue(missing.gnssBeep)
        assertTrue(missing.gnssVoice)
        assertFalse(missing.gnssShade)
        assertFalse(missing.gnssRawLog)
        assertFalse(missing.trustedWatch)
        assertEquals(TrackerSensitivity.STANDARD, missing.trackerSensitivity)
        assertFalse(missing.trackerFollow)
        assertFalse(missing.trackerPassBy)
        assertFalse(missing.trackerPassTrace)
        assertFalse(missing.trackerPlaces)
        assertTrue(missing.trackerBeep)
        assertTrue(missing.trackerVoice)
        assertFalse(missing.trackerShade)
        assertTrue(missing.trustedDowngrade)
        assertTrue(missing.trustedVendor)
        assertTrue(missing.trustedAway)
        assertEquals(1_000, missing.trustedAwayMeters)
        assertEquals(-85, missing.trustedFloorDbm)
        assertTrue(missing.trustedLearn)
        assertEquals(3, missing.trustedLearnDays)
        assertTrue(missing.trustedBeep)
        assertTrue(missing.trustedVoice)
        assertFalse(missing.trustedShade)
        assertEquals(GnssAlertFloor.MEDIUM, missing.trustedAlertFloor)
        assertFalse(missing.trustedTak)
        assertEquals(TakGnssHold.HOUR, missing.trustedTakHold)
        assertEquals(MapBasemap.OSM, missing.mapBasemap)
        assertEquals(MapFooter.OFF, missing.mapFooter)
        assertFalse(missing.mapRotate)
        assertEquals(-1, missing.mapFrame)
        assertEquals(MapCameraMarks.VIEW, missing.mapCameras)
        assertEquals(1f, missing.mapBrightness, 0f)
        assertEquals(1f, missing.mapPictureAlpha(), 0f)
        assertEquals("100%", mapBrightnessText(1f))
        assertEquals("100%", mapBrightnessText(Float.NaN))
        assertEquals("10%", mapBrightnessText(0f))
        assertEquals("10%", mapBrightnessText(0.14f))
        assertEquals("20%", mapBrightnessText(0.16f))
        assertEquals("40%", mapBrightnessText(0.4f))
        assertEquals("100%", mapBrightnessText(2f))
        val dim = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapBrightness":0.4}""",
        )
        assertEquals(0.4f, dim.mapPictureAlpha(), 0.001f)
        val dimBack = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            SettingsExchange.json.encodeToString(AppSettings.serializer(), dim),
        )
        assertEquals(0.4f, dimBack.mapBrightness, 0.001f)
        val tooLow = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapBrightness":0}""",
        )
        assertEquals(0.1f, tooLow.mapPictureAlpha(), 0f)
        val tooHigh = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapBrightness":2}""",
        )
        assertEquals(1f, tooHigh.mapPictureAlpha(), 0f)
        val legacyPath = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapCameras":"PATH"}""",
        )
        assertEquals(MapCameraMarks.VIEW, legacyPath.mapCameras)
        val camerasOff = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapCameras":"OFF"}""",
        )
        assertEquals(MapCameraMarks.OFF, camerasOff.mapCameras)
        assertEquals(MapFrame.NORTH, missing.mapHome)
        assertEquals(MapFrame.NORTH, MapFrame.resolved(missing.mapFrame, missing.mapRotate))
        val turned = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapRotate":true}""",
        )
        assertEquals(MapFrame.TRAVEL, MapFrame.resolved(turned.mapFrame, turned.mapRotate))
        val close = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapFrame":2,"mapHome":1}""",
        )
        assertEquals(MapFrame.CLOSE, close.mapFrame)
        assertEquals(MapFrame.TRAVEL, close.mapHome)
        val closeNorth = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapFrame":3}""",
        )
        assertEquals(MapFrame.CLOSE_NORTH, closeNorth.mapFrame)
        assertEquals(MapFrame.CLOSE_NORTH, MapFrame.resolved(closeNorth.mapFrame, closeNorth.mapRotate))
        val kept = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapBasemap":"USGS_TOPO"}""",
        )
        assertEquals(MapBasemap.USGS_TOPO, kept.mapBasemap)
        assertEquals(MapFooter.OFF, kept.mapFooter)
        val footer = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            """{"mapFooter":"GPS"}""",
        )
        assertEquals(MapFooter.GPS, footer.mapFooter)
        val round = SettingsExchange.json.decodeFromString(
            AppSettings.serializer(),
            SettingsExchange.json.encodeToString(AppSettings.serializer(), footer),
        )
        assertEquals(MapFooter.GPS, round.mapFooter)
    }
}
