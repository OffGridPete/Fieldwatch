package app.fieldwatch.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SitExportTest {
    private val wifi = radio(
        key = "WIFI:AA:BB:CC:DD:EE:01",
        kind = RadioKind.WIFI,
        name = "CafeWiFi",
        rssi = -50,
        channel = 6,
        gps = GpsSample(1_700_000_000_000L, 37.4419, -122.1430, -48),
    )
    private val ble = radio(
        key = "BLE:11:22:33:44:55:66",
        kind = RadioKind.BLE,
        name = "Tag",
        rssi = -70,
    )
    private val extra = setOf(wifi.key)
    private val fleets = listOf(
        Fleet(id = "fleet-flock-cameras", name = "Flock Safety Cameras", attentionNote = "ALPR"),
        Fleet(id = "fleet-ring", name = "Ring"),
    )

    @Test
    fun csvOneRowPerRadioWithCustomNameAndNote() {
        val csv = SitExport.csv(
            listOf(wifi, ble),
            LogExportRadios.BOTH,
            mapOf(wifi.key to "porch AP"),
            mapOf(wifi.key to "lot B"),
            extra,
            fleets,
        )
        assertTrue(csv.startsWith(SitExport.CSV_HEADER))
        assertTrue(csv.contains("porch AP"))
        assertTrue(csv.contains("lot B"))
        assertTrue(csv.contains("37.441900"))
        assertTrue(csv.contains("true"))
        assertTrue(csv.contains("Tag"))
        assertTrue(csv.contains("Flock Safety Cameras; Ring"))
        assertTrue(csv.contains("Flock Safety Cameras"))
        val data = csv.lines().filter { it.isNotBlank() }.drop(1)
        assertEquals(2, data.size)
        val wifiLine = data.first { it.contains("CafeWiFi") }
        assertTrue(wifiLine, wifiLine.contains("Flock Safety Cameras; Ring"))
        val bleLine = data.first { it.contains("Tag") }
        assertTrue(bleLine.endsWith(",false"))
        assertTrue(SitExport.CSV_HEADER.endsWith(",mine"))
        val marked = SitExport.csv(
            listOf(wifi),
            LogExportRadios.BOTH,
            emptyMap(),
            emptyMap(),
            extra,
            fleets,
            mineKeys = setOf(wifi.key),
        )
        assertTrue(marked.lines().first { it.contains("CafeWiFi") }.endsWith(",true"))
    }

    @Test
    fun wifiOnlyDropsBle() {
        val csv = SitExport.csv(listOf(wifi, ble), LogExportRadios.WIFI, emptyMap(), emptyMap(), emptySet())
        assertTrue(csv.contains("CafeWiFi"))
        assertFalse(csv.contains("Tag"))
    }

    @Test
    fun jsonlIncludesNullLatWhenNoGps() {
        val jsonl = SitExport.jsonl(listOf(ble), LogExportRadios.BOTH, emptyMap(), emptyMap(), emptySet())
        assertTrue(jsonl.contains("\"mac\":\"11:22:33:44:55:66\""))
        assertTrue(jsonl.contains("\"lat\":null"))
        assertTrue(jsonl.contains("\"lon\":null"))
        assertTrue(jsonl.contains("\"signatures\":\"\""))
        assertTrue(jsonl.contains("\"extra_attention_families\":\"\""))
    }

    @Test
    fun csvAndJsonlListSignaturesAndAttentionFamilies() {
        val jsonl = SitExport.jsonl(
            listOf(wifi),
            LogExportRadios.BOTH,
            emptyMap(),
            emptyMap(),
            extra,
            fleets,
        )
        assertTrue(jsonl.contains("\"signatures\":\"Flock Safety Cameras; Ring\""))
        assertTrue(jsonl.contains("\"extra_attention_families\":\"Flock Safety Cameras\""))
        assertTrue(jsonl.contains("\"extra_attention\":true"))
    }

    @Test
    fun mapRadiosUseLoudestTrailAndSkipUntagged() {
        val pins = SitExport.mapRadios(listOf(wifi, ble), LogExportRadios.BOTH)
        assertEquals(1, pins.size)
        assertEquals(37.4419, pins.single().latitude!!, 0.00001)
        assertEquals(-122.1430, pins.single().longitude!!, 0.00001)
    }

    @Test
    fun csvPrefixesFormulaTextAndLeavesNumbers() {
        val hostile = wifi.copy(name = "=HYPERLINK(\"http://example\")")
        val negative = wifi.copy(name = "-122.143000")
        val csv = SitExport.csv(
            listOf(hostile, negative),
            LogExportRadios.BOTH,
            mapOf(hostile.key to "+cmd"),
            mapOf(hostile.key to "lot, B"),
            emptySet(),
        )
        assertTrue(csv.contains("\"'=HYPERLINK(\"\"http://example\"\")\""))
        assertTrue(csv.contains("-122.143000"))
        assertFalse(csv.contains("'-122.143000"))
        assertTrue(csv.contains("'+cmd"))
        assertTrue(csv.contains("\"lot, B\""))
        assertTrue(csv.contains("-122.143000,-122.143000") || csv.contains(",-122.143000,"))
    }

    @Test
    fun savedExportFormatFallsBackToCsv() {
        assertEquals(LogExportKind.LOG_CSV, LogExportKind.fromSaved(null, allowSitOnly = true))
        assertEquals(LogExportKind.LOG_CSV, LogExportKind.fromSaved("NOPE", allowSitOnly = true))
        assertEquals(LogExportKind.LOG_JSONL, LogExportKind.fromSaved("LOG_JSONL", allowSitOnly = false))
        assertEquals(LogExportKind.LOG_CSV, LogExportKind.fromSaved("ATAK", allowSitOnly = false))
        assertEquals(LogExportKind.ATAK, LogExportKind.fromSaved("ATAK", allowSitOnly = true))
        assertEquals(LogExportKind.GEOJSON, LogExportKind.fromSaved("GEOJSON", allowSitOnly = true))
        val loaded = Json.decodeFromString<PersistedConfig>("""{"version":1}""")
        assertEquals(LogExportKind.LOG_CSV.name, loaded.logExportKind)
        assertEquals(LogExportKind.LOG_CSV.name, loaded.sitExportKind)
        assertEquals("", loaded.logExportClass)
        assertEquals("", loaded.logExportFleet)
        assertEquals("", loaded.sitExportClass)
        assertEquals("", loaded.sitExportFleet)
        assertFalse(loaded.exportOmitMine)
    }

    @Test
    fun leaveOutMineDropsThatRadioAndKeepsTheRest() {
        val dropped = sitCsv(omitKeys = setOf(wifi.key))
        assertFalse(dropped.contains("CafeWiFi"))
        assertTrue(dropped.contains("Tag"))
        val whole = sitCsv(omitKeys = emptySet())
        assertTrue(whole.contains("CafeWiFi"))
        assertTrue(whole.contains("Tag"))
        val json = sitFile(LogExportKind.LOG_JSONL, setOf(wifi.key)).toString(Charsets.UTF_8)
        assertFalse(json.contains("CafeWiFi"))
        assertTrue(json.contains("Tag"))
    }

    @Test
    fun leaveOutMineRefusesAFileThatWouldOnlyHoldThatRadio() {
        try {
            sitFile(LogExportKind.LOG_CSV, setOf(wifi.key, ble.key))
            fail()
        } catch (err: IllegalStateException) {
            assertEquals(Automation.NONE_OTHER, err.message)
        }
    }

    @Test
    fun leaveOutMineKeepsThePhonePathAndTheOtherRadio() {
        val located = ble.copy(
            gpsTrail = listOf(GpsSample(1_700_000_000_000L, 37.50, -122.20, -60)),
            latitude = 37.50,
            longitude = -122.20,
        )
        val path = listOf(
            GpsSample(1_700_000_000_000L, 37.44, -122.14, -40),
            GpsSample(1_700_000_060_000L, 37.45, -122.15, -40),
        )
        val gpx = AutomationExport.sitBytes(
            kind = LogExportKind.GPX,
            devices = listOf(wifi, located),
            path = path,
            gnss = emptyList(),
            fleets = fleets,
            watchlist = listOf(mineRow()),
            radios = LogExportRadios.BOTH,
            versionName = "1.2.5",
            deviceInfo = "model=test",
            now = 1_700_000_000_000L,
            tag = "AB23",
            callsign = "",
            sitName = "Lot",
            omitKeys = setOf(wifi.key),
        ).toString(Charsets.UTF_8)
        assertFalse(gpx.contains("AA:BB:CC:DD:EE:01"))
        assertTrue(gpx.contains("11:22:33:44:55:66"))
        assertTrue(gpx.contains("37.45"))
    }

    @Test
    fun leaveOutMineIsOffUntilAsked() {
        assertEquals(emptySet<String>(), RadioBookmarks.exportOmitKeys(false, listOf(mineRow())))
        assertEquals(setOf(wifi.key), RadioBookmarks.exportOmitKeys(true, listOf(mineRow())))
        val other = LogRadio(
            kind = RadioKind.BLE,
            mac = ble.mac,
            name = "Tag",
            vendor = null,
            manufacturerId = null,
            manufacturerDataHex = "",
            serviceUuids = emptyList(),
            vendorIeOuis = emptyList(),
            randomized = false,
            hiddenSsid = false,
            rssi = -70,
            firstSeen = 1L,
            lastSeen = 2L,
            hits = 1,
        )
        val mine = other.copy(kind = RadioKind.WIFI, mac = wifi.mac, name = "CafeWiFi")
        assertEquals(listOf(other), AutomationExport.logRadios(listOf(mine, other), setOf(wifi.key)))
        try {
            AutomationExport.logRadios(listOf(mine), setOf(wifi.key))
            fail()
        } catch (err: IllegalStateException) {
            assertEquals(Automation.NONE_OTHER, err.message)
        }
    }

    @Test
    fun suggestedNameSlugsSitTitle() {
        val name = SitExport.suggestedName(LogExportKind.GPX, "Drive through Target!", "20260925-120000")
        assertEquals("fieldwatch-sit-drive-through-target-20260925-120000.gpx", name)
        assertEquals(
            "fieldwatch-sit-drive-through-target-20260925-120000.geojson",
            SitExport.suggestedName(LogExportKind.GEOJSON, "Drive through Target!", "20260925-120000"),
        )
        assertEquals(
            "fieldwatch-sit-drive-through-target-20260925-120000.zip",
            SitExport.suggestedName(LogExportKind.ATAK, "Drive through Target!", "20260925-120000"),
        )
        assertEquals("text/csv", SitExport.mime(LogExportKind.LOG_CSV))
        assertEquals("application/x-ndjson", SitExport.mime(LogExportKind.LOG_JSONL))
        assertEquals("application/gpx+xml", SitExport.mime(LogExportKind.GPX))
        assertEquals("application/vnd.google-earth.kml+xml", SitExport.mime(LogExportKind.KML))
        assertEquals("application/geo+json", SitExport.mime(LogExportKind.GEOJSON))
        assertEquals("text/csv", SitExport.mime(LogExportKind.WIGLE))
        assertEquals("application/zip", SitExport.mime(LogExportKind.ATAK))
        assertEquals(
            "fieldwatch-sit-collection-drive-through-target-20260925-120000.jsonl",
            SitExport.suggestedName(LogExportKind.COLLECTION, "Drive through Target!", "20260925-120000"),
        )
        assertEquals("application/x-ndjson", SitExport.mime(LogExportKind.COLLECTION))
        assertEquals(
            "Fieldwatch sit Drive through Target! (Collection)",
            SitExport.subject(LogExportKind.COLLECTION, "Drive through Target!"),
        )
        assertEquals(
            "fieldwatch-sit-drive-through-target-finder-tags-20260925-120000.gpx",
            SitExport.suggestedName(LogExportKind.GPX, "Drive through Target!", "20260925-120000", "Finder tags"),
        )
        assertEquals(
            "fieldwatch-sit-wigle-lot-ring-20260925-120000.csv",
            SitExport.suggestedName(LogExportKind.WIGLE, "Lot", "20260925-120000", "Ring"),
        )
        assertEquals(
            "fieldwatch-sit-drive-through-target-20260925-120000.gpx",
            SitExport.suggestedName(LogExportKind.GPX, "Drive through Target!", "20260925-120000", "Υπογραφές"),
        )
    }

    @Test
    fun aClassOrSignatureCutsTheFileAndLeavesTheOtherRadios() {
        val camera = Fleet(id = "fleet-flock-cameras", name = "Flock", kind = SignatureClass.CAMERA)
        val home = Fleet(id = "fleet-ring", name = "Ring", kind = SignatureClass.HOME)
        val catalog = listOf(camera, home)
        val ringBle = ble.copy(
            key = "BLE:22:22:22:22:22:22",
            mac = "22:22:22:22:22:22",
            name = "Doorbell",
            fleetIds = setOf(home.id),
        )
        val plain = ble.copy(
            key = "BLE:33:33:33:33:33:33",
            mac = "33:33:33:33:33:33",
            name = "Plain",
            fleetIds = emptySet(),
        )
        val devices = listOf(wifi, ringBle, plain)
        val cameras = SitExport.rows(devices, LogExportRadios.BOTH, ExportPick(fleetIds = setOf(camera.id)), catalog)
        assertEquals(listOf(wifi.key), cameras.map { it.key })
        val ring = SitExport.rows(devices, LogExportRadios.BOTH, ExportPick(fleetIds = setOf(home.id)), catalog)
        assertEquals(setOf(wifi.key, ringBle.key), ring.map { it.key }.toSet())
        val both = SitExport.rows(
            devices,
            LogExportRadios.BOTH,
            ExportPick(fleetIds = setOf(camera.id, home.id)),
            catalog,
        )
        assertEquals(setOf(wifi.key, ringBle.key), both.map { it.key }.toSet())
        val wifiHome = SitExport.rows(devices, LogExportRadios.WIFI, ExportPick(fleetIds = setOf(home.id)), catalog)
        assertEquals(listOf(wifi.key), wifiHome.map { it.key })
        val whole = SitExport.rows(devices, LogExportRadios.BOTH, ExportPick.ALL, catalog)
        assertEquals(3, whole.size)
    }

    private fun sitCsv(omitKeys: Set<String>): String =
        sitFile(LogExportKind.LOG_CSV, omitKeys).toString(Charsets.UTF_8)

    private fun sitFile(
        kind: LogExportKind,
        omitKeys: Set<String>,
        path: List<GpsSample> = emptyList(),
    ): ByteArray = AutomationExport.sitBytes(
        kind = kind,
        devices = listOf(wifi, ble),
        path = path,
        gnss = emptyList(),
        fleets = fleets,
        watchlist = listOf(mineRow()),
        radios = LogExportRadios.BOTH,
        versionName = "1.2.5",
        deviceInfo = "model=test",
        now = 1_700_000_000_000L,
        tag = "AB23",
        callsign = "",
        sitName = "Lot",
        omitKeys = omitKeys,
    )

    private fun mineRow() = WatchTarget(id = "mine", deviceKey = wifi.key, label = "porch", mine = true)

    private fun radio(
        key: String,
        kind: RadioKind,
        name: String,
        rssi: Int,
        channel: Int = 0,
        gps: GpsSample? = null,
    ) = Sighting(
        key = key,
        kind = kind,
        mac = key.substringAfter(':'),
        name = name,
        rssi = rssi,
        rssiMin = rssi,
        rssiMax = rssi,
        channel = channel,
        frequencyMhz = if (kind == RadioKind.WIFI) 2437 else 2402,
        vendor = null,
        randomized = kind == RadioKind.BLE,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1_700_000_000_000L,
        lastSeen = 1_700_000_000_000L,
        hitCount = 4,
        fleetIds = if (key.startsWith("WIFI")) setOf("fleet-ring", "fleet-flock-cameras") else emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
        gpsTrail = listOfNotNull(gps),
    )
}
