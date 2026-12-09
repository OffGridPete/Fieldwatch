package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationTest {
    @Test
    fun actionsMatchThePublicNames() {
        assertEquals(Automation.Action.CLOSE, Automation.action(Automation.CLOSE))
        assertNull(Automation.action(Automation.OPEN))
        assertEquals(Automation.Action.START_SCAN, Automation.action(Automation.START_SCAN))
        assertEquals(Automation.Action.STOP_SCAN, Automation.action(Automation.STOP_SCAN))
        assertEquals(Automation.Action.SCAN_STATUS, Automation.action(Automation.SCAN_STATUS))
        assertEquals(Automation.Action.START_SIT, Automation.action(Automation.START_SIT))
        assertEquals(Automation.Action.STOP_SIT, Automation.action(Automation.STOP_SIT))
        assertEquals(Automation.Action.EXPORT_SIT, Automation.action(Automation.EXPORT_SIT))
        assertEquals(Automation.Action.EXPORT_LOG, Automation.action(Automation.EXPORT_LOG))
        assertNull(Automation.action("app.fieldwatch.INCLUDE_LOCATION"))
        assertEquals("app.fieldwatch.STOP_SCAN", Automation.STOP_SCAN)
    }

    @Test
    fun otherAppsStayOffUntilTheSwitchIsOn() {
        assertFalse(AppSettings().automationAllowed)
        val actions = listOf(
            Automation.CLOSE,
            Automation.START_SCAN,
            Automation.STOP_SCAN,
            Automation.SCAN_STATUS,
            Automation.START_SIT,
            Automation.STOP_SIT,
            Automation.EXPORT_SIT,
            Automation.EXPORT_LOG,
        )
        for (name in actions) {
            assertEquals(name, Automation.NOT_ALLOWED, Automation.refusal(false, name))
            assertNull(name, Automation.refusal(true, name))
        }
        assertEquals(Automation.UNKNOWN_ACTION, Automation.refusal(false, Automation.OPEN))
        assertEquals(Automation.UNKNOWN_ACTION, Automation.refusal(true, Automation.OPEN))
        assertEquals(Automation.UNKNOWN_ACTION, Automation.refusal(true, "app.fieldwatch.NOPE"))
    }

    @Test
    fun blankFormatIsCsvAndUnknownIsRejected() {
        assertEquals(LogExportKind.LOG_CSV, Automation.format(null))
        assertEquals(LogExportKind.LOG_CSV, Automation.format("  "))
        assertEquals(LogExportKind.LOG_JSONL, Automation.format("JSON lines"))
        assertEquals(LogExportKind.ATAK, Automation.format("atak"))
        assertEquals(LogExportKind.COLLECTION, Automation.format("collection"))
        assertNull(Automation.format("pdf"))
        assertTrue(Automation.allowsLog(LogExportKind.GPX))
        assertTrue(!Automation.allowsLog(LogExportKind.GEOJSON))
        assertTrue(!Automation.allowsLog(LogExportKind.ATAK))
        assertTrue(!Automation.allowsLog(LogExportKind.COLLECTION))
    }

    @Test
    fun collectionExportSucceedsWithNoRadiosAndNoAddress() {
        val bytes = AutomationExport.sitBytes(
            kind = LogExportKind.COLLECTION,
            devices = emptyList(),
            path = emptyList(),
            gnss = emptyList(),
            fleets = emptyList(),
            watchlist = emptyList(),
            radios = LogExportRadios.BOTH,
            versionName = "1.2.3",
            deviceInfo = "",
            now = 60_000L,
            tag = "",
            callsign = "",
            sitName = "lot",
            collection = listOf(
                CollectionSpan(CollectionHealth.WIFI, CollectionHealth.WAITING_ON_ANDROID, "", 1_000L, 0L),
            ),
            startAt = 0L,
            endAt = 60_000L,
        )
        val row = org.json.JSONObject(bytes.toString(Charsets.UTF_8).trim())
        assertEquals(setOf("radio", "start", "end", "state", "reason"), row.keys().asSequence().toSet())
        assertEquals("wifi", row.getString("radio"))
        assertEquals("waiting_on_android", row.getString("state"))
        assertEquals("", row.getString("reason"))
    }

    @Test
    fun radiosDefaultToBoth() {
        assertEquals(LogExportRadios.BOTH, Automation.radios(null))
        assertEquals(LogExportRadios.WIFI, Automation.radios("Wi-Fi"))
        assertEquals(LogExportRadios.BLE, Automation.radios("bluetooth"))
    }

    @Test
    fun newestSavedIsTheOneStoppedLast() {
        val older = sit("a", "Morning", start = 10L, end = 20L)
        val laterStart = sit("b", "Noon", start = 50L, end = 60L)
        val stoppedLast = sit("c", "Earlier start", start = 5L, end = 90L)
        val open = sit("d", "Open", start = 100L, end = null)
        val picked = Automation.newestSaved(listOf(laterStart, older, open, stoppedLast))
        assertEquals("c", picked?.id)
        assertNull(Automation.newestSaved(listOf(open)))
    }

    @Test
    fun statusStaysOneLinePerField() {
        val text = Automation.status(
            Automation.Status(
                ok = true,
                action = Automation.EXPORT_SIT,
                scanning = false,
                sit = "",
                saved = "Lot A",
                file = "/tmp/sit.csv",
                format = "csv",
                error = "",
            ),
        )
        assertTrue(text.contains("ok=true"))
        assertTrue(text.contains("saved=Lot A"))
        assertTrue(text.contains("file=/tmp/sit.csv"))
        assertTrue(text.contains("watching=none"))
        assertTrue(text.indexOf("watching=") < text.indexOf("error="))
        assertTrue(text.endsWith("error=\n"))
    }

    @Test
    fun watchedNamesOrNone() {
        val fleets = listOf(Fleet("a", "Zebra"), Fleet("b", "alpha"), Fleet("c", "Other"))
        val watch = listOf(
            WatchTarget("1", fleetId = "a", label = "Zebra"),
            WatchTarget("2", fleetId = "b", label = "alpha"),
            WatchTarget("3", fleetId = "c", label = "Other"),
            WatchTarget("4", deviceKey = "BLE:AA", label = "Mine"),
        )
        assertEquals("none", Automation.watchedOnAir(emptyList(), watch, fleets))
        val here = listOf(
            heard("1", setOf("b", "a")),
            heard("2", setOf("a")),
            heard("3", setOf("c"), gone = true),
            heard("4", setOf("missing")),
        )
        assertEquals("alpha, Zebra", Automation.watchedOnAir(here, watch, fleets))
        val named = listOf(WatchTarget("9", deviceKey = "BLE:AA", fleetId = "a", label = "Mine"))
        assertEquals("none", Automation.watchedOnAir(listOf(heard("5", setOf("a"))), named, fleets))
    }

    @Test
    fun sitExportOnCloseUsesTheLastSitFormat() {
        assertNull(Automation.sitExportOnClose(false, LogExportKind.ATAK.name))
        assertEquals(LogExportKind.LOG_CSV, Automation.sitExportOnClose(true, null))
        assertEquals(LogExportKind.LOG_CSV, Automation.sitExportOnClose(true, "nope"))
        assertEquals(LogExportKind.ATAK, Automation.sitExportOnClose(true, LogExportKind.ATAK.name))
        assertEquals(LogExportKind.COLLECTION, Automation.sitExportOnClose(true, LogExportKind.COLLECTION.name))
    }

    @Test
    fun scanAfterBootNeedsTheSwitchAndPermissions() {
        assertFalse(Automation.scanAfterBoot(false, true))
        assertFalse(Automation.scanAfterBoot(true, false))
        assertTrue(Automation.scanAfterBoot(true, true))
    }

    @Test
    fun sitSaveAndBootStayOffUntilChosen() {
        val stock = AppSettings()
        assertFalse(stock.exportSitOnEnd)
        assertFalse(stock.scanOnBoot)
    }

    private fun heard(key: String, fleetIds: Set<String>, gone: Boolean = false) = Sighting(
        key = key,
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:99",
        name = "",
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 0,
        frequencyMhz = 0,
        vendor = null,
        randomized = false,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = fleetIds,
        rssiHistory = emptyList(),
        presence = emptyList(),
        gone = gone,
    )

    private fun sit(id: String, name: String, start: Long, end: Long?) = SitSummary(
        id = id,
        name = name,
        startAt = start,
        endAt = end,
    )
}
