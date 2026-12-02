package app.fieldwatch.domain

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoExportTest {
    private val cafe = LogRadio(
        kind = RadioKind.WIFI,
        mac = "AA:BB:CC:DD:EE:01",
        name = "CafeWiFi",
        vendor = "Acme",
        manufacturerId = null,
        manufacturerDataHex = "",
        serviceUuids = emptyList(),
        vendorIeOuis = emptyList(),
        randomized = false,
        hiddenSsid = false,
        rssi = -60,
        firstSeen = 1_700_000_000_000L,
        lastSeen = 1_700_000_000_000L,
        hits = 3,
        channel = 6,
        frequencyMhz = 2437,
        latitude = 37.4419,
        longitude = -122.1430,
    )
    private val tag = cafe.copy(
        kind = RadioKind.BLE,
        mac = "11:22:33:44:55:66",
        name = "Tag",
        channel = 0,
        frequencyMhz = 2402,
        latitude = 37.4420,
        longitude = -122.1431,
    )
    private val noGps = cafe.copy(mac = "00:00:00:00:00:99", latitude = null, longitude = null)

    @Test
    fun gpxDropsUntaggedAndMarksPhoneHear() {
        val xml = GeoExport.render(
            GeoExport.Format.GPX,
            listOf(cafe, noGps, tag),
            emptyMap(),
            "1.1.6",
            "",
        )
        assertTrue(xml.contains("<gpx version=\"1.1\""))
        assertTrue(xml.contains("lat=\"37.441900\""))
        assertTrue(xml.contains("lon=\"-122.143000\""))
        assertTrue(xml.contains("<name>CafeWiFi</name>"))
        assertTrue(xml.contains("<metadata>\n    <name>Fieldwatch</name>\n  </metadata>"))
        assertTrue(xml.indexOf("<metadata>") < xml.indexOf("<wpt "))
        assertTrue(xml.contains("Heard at this phone. Not a radio fix."))
        assertFalse(xml.contains("00:00:00:00:00:99"))
        assertEquals(2, xml.split("<wpt ").size - 1)
    }

    @Test
    fun kmlUsesLonLatOrder() {
        val xml = GeoExport.render(
            GeoExport.Format.KML,
            listOf(cafe),
            emptyMap(),
            "1.1.6",
            "",
        )
        assertTrue(xml.contains("<coordinates>-122.143000,37.441900</coordinates>"))
        assertTrue(xml.contains("Heard at this phone"))
    }

    @Test
    fun geoJsonMatchesGpxHearPointsAndPath() {
        val path = listOf(
            GpsSample(1_700_000_000_000L, 37.4400, -122.1400, 0),
            GpsSample(1_700_000_060_000L, 37.4410, -122.1410, 0),
        )
        val json = GeoExport.render(
            GeoExport.Format.GEOJSON,
            listOf(cafe, noGps),
            emptyMap(),
            "1.1.26",
            "",
            track = path,
        )
        val root = JSONObject(json)
        assertEquals("FeatureCollection", root.getString("type"))
        val features = root.getJSONArray("features")
        assertEquals(2, features.length())
        val point = features.getJSONObject(0)
        val coords = point.getJSONObject("geometry").getJSONArray("coordinates")
        assertEquals(-122.143, coords.getDouble(0), 0.000001)
        assertEquals(37.4419, coords.getDouble(1), 0.000001)
        assertEquals("CafeWiFi", point.getJSONObject("properties").getString("name"))
        assertTrue(point.getJSONObject("properties").getString("description").contains("Heard at this phone"))
        assertFalse(json.contains("00:00:00:00:00:99"))
        val line = features.getJSONObject(1)
        assertEquals("LineString", line.getJSONObject("geometry").getString("type"))
        assertEquals("Operator path", line.getJSONObject("properties").getString("name"))
        assertEquals(2, line.getJSONObject("geometry").getJSONArray("coordinates").length())
    }

    @Test
    fun wigleHeaderAndWifiBleTypes() {
        val csv = GeoExport.render(
            GeoExport.Format.WIGLE,
            listOf(cafe, tag),
            emptyMap(),
            "1.1.6",
            "model=A54,release=16",
        )
        val lines = csv.lines().filter { it.isNotBlank() }
        assertTrue(lines[0].startsWith("WigleWifi-1.4,appRelease=Fieldwatch 1.1.6,model=A54"))
        assertTrue(lines[1].startsWith("MAC,SSID,AuthMode,"))
        assertTrue(lines[2].startsWith("AA:BB:CC:DD:EE:01,CafeWiFi,[ESS],"))
        assertTrue(lines[2].endsWith(",WIFI"))
        assertTrue(lines.any { it.startsWith("11:22:33:44:55:66,Tag,,") && it.endsWith(",BLE") })
    }

    @Test
    fun wigleNameGuardsFormulaAndKeepsNumbers() {
        val hostile = cafe.copy(mac = "AA:BB:CC:DD:EE:FF", name = "=cmd|' /c calc'!A0", rssi = -50)
        val numeric = cafe.copy(mac = "AA:BB:CC:DD:EE:10", name = "-50")
        val sum = cafe.copy(mac = "AA:BB:CC:DD:EE:11", name = "-1+1")
        val at = tag.copy(mac = "11:22:33:44:55:77", name = "@SUM(1+1)")
        val spaced = cafe.copy(mac = "AA:BB:CC:DD:EE:12", name = " =HYPERLINK(\"http://evil\")")
        val comma = cafe.copy(mac = "AA:BB:CC:DD:EE:13", name = "Cafe,WiFi")
        val hidden = cafe.copy(mac = "AA:BB:CC:DD:EE:14", name = "=hidden", hiddenSsid = true)
        val csv = GeoExport.render(
            GeoExport.Format.WIGLE,
            listOf(hostile, numeric, sum, at, spaced, comma, hidden),
            emptyMap(),
            "1.1.20",
            "",
        )
        val lines = csv.lines()
        assertTrue(lines[0].startsWith("WigleWifi-1.4,appRelease=Fieldwatch 1.1.20"))
        val formula = lines.first { it.startsWith("AA:BB:CC:DD:EE:FF,") }
        assertTrue(formula.startsWith("AA:BB:CC:DD:EE:FF,'=cmd|' /c calc'!A0,[ESS],"))
        assertFalse(formula.contains(",=cmd|"))
        assertTrue(formula.contains(",-50,"))
        assertTrue(formula.contains(",-122.143000,"))
        assertTrue(lines.first { it.startsWith("AA:BB:CC:DD:EE:10,") }.startsWith("AA:BB:CC:DD:EE:10,-50,[ESS],"))
        assertTrue(lines.first { it.startsWith("AA:BB:CC:DD:EE:11,") }.startsWith("AA:BB:CC:DD:EE:11,'-1+1,[ESS],"))
        assertTrue(lines.first { it.startsWith("11:22:33:44:55:77,") }.startsWith("11:22:33:44:55:77,'@SUM(1+1),,"))
        assertTrue(lines.any { it.startsWith("AA:BB:CC:DD:EE:12,\"' =HYPERLINK(\"\"http://evil\"\")\",[ESS],") })
        assertTrue(lines.any { it.startsWith("AA:BB:CC:DD:EE:13,\"Cafe,WiFi\",[ESS],") })
        assertTrue(lines.first { it.startsWith("AA:BB:CC:DD:EE:14,") }.startsWith("AA:BB:CC:DD:EE:14,,[ESS],"))
    }

    @Test
    fun gpxAndKmlIncludeOperatorTrack() {
        val path = listOf(
            GpsSample(1_700_000_000_000L, 37.4419, -122.1430),
            GpsSample(1_700_000_030_000L, 37.4425, -122.1435),
        )
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(cafe), emptyMap(), "1.1.7", "",
            track = path,
            observerNotes = mapOf(cafe.key to "lot B"),
        )
        assertTrue(gpx.contains("<trk>"))
        assertTrue(gpx.contains("Operator path"))
        assertTrue(gpx.contains("lat=\"37.442500\""))
        assertTrue(gpx.contains("Observer: lot B"))
        val kml = GeoExport.render(
            GeoExport.Format.KML, listOf(cafe), emptyMap(), "1.1.7", "",
            track = path,
        )
        assertTrue(kml.contains("<LineString>"))
        assertTrue(kml.contains("-122.143500,37.442500"))
    }

    @Test
    fun mapFilesDropCharactersAParserRejects() {
        val dirty = cafe.copy(
            name = "Ca\u0000fe\u0003WiFi\uD800\uFFFF",
            vendor = "Ac\u0000me",
        )
        val note = mapOf(dirty.key to "lot\u0003 B")
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(dirty), emptyMap(), "1.1.6", "",
            observerNotes = note,
            listName = "North\u0000 lot",
        )
        assertTrue(gpx.contains("<name>CafeWiFi</name>"))
        assertTrue(gpx.contains("<name>North lot</name>"))
        assertTrue(gpx.contains("Acme"))
        assertTrue(gpx.contains("Observer: lot B"))
        assertTrue(gpx.contains(dirty.mac))
        assertFalse(gpx.contains("\u0000"))
        assertFalse(gpx.contains("\u0003"))
        assertFalse(gpx.contains("\uD800"))
        assertFalse(gpx.contains("\uFFFF"))
        val kml = GeoExport.render(
            GeoExport.Format.KML, listOf(dirty), emptyMap(), "1.1.6", "",
        )
        assertTrue(kml.contains("<name>CafeWiFi</name>"))
        assertFalse(kml.contains("\u0000"))
        val json = GeoExport.render(
            GeoExport.Format.GEOJSON, listOf(dirty), emptyMap(), "1.1.6", "",
            observerNotes = note,
        )
        val name = JSONObject(json).getJSONArray("features").getJSONObject(0)
            .getJSONObject("properties").getString("name")
        assertEquals("CafeWiFi", name)
        assertTrue(json.contains("Observer: lot B"))
        assertFalse(json.contains("\\u0000"))
        val csv = GeoExport.render(
            GeoExport.Format.WIGLE, listOf(dirty), emptyMap(), "1.1.6", "",
        )
        assertTrue(csv.contains("Ca\u0000fe\u0003WiFi"))
    }

    @Test
    fun aKeptCharacterAndAUniqueTitleStay() {
        val named = cafe.copy(name = "Café & Co")
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(named), emptyMap(), "1.1.6", "",
        )
        assertTrue(gpx.contains("<name>Café &amp; Co</name>"))
        assertFalse(gpx.contains("EE01"))
        val emoji = cafe.copy(name = "Cafe\uD83D\uDE00")
        val kept = GeoExport.render(
            GeoExport.Format.GPX, listOf(emoji), emptyMap(), "1.1.6", "",
        )
        assertTrue(kept.contains("<name>Cafe\uD83D\uDE00</name>"))
    }

    @Test
    fun sharedTitlesGainTheEndOfTheAddress() {
        val first = cafe.copy(mac = "AA:BB:CC:DD:EE:01", name = "CafeWiFi")
        val second = cafe.copy(mac = "EE:FF:00:99:11:02", name = "CafeWiFi")
        val third = cafe.copy(mac = "01:02:03:04:05:06", name = "Other")
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(first, second, third), emptyMap(), "1.1.6", "",
        )
        assertTrue(gpx.contains("<name>CafeWiFi EE01</name>"))
        assertTrue(gpx.contains("<name>CafeWiFi 1102</name>"))
        assertTrue(gpx.contains("<name>Other</name>"))
        assertTrue(gpx.contains("AA:BB:CC:DD:EE:01"))
        assertTrue(gpx.contains("EE:FF:00:99:11:02"))
        val kml = GeoExport.render(
            GeoExport.Format.KML, listOf(first, second), emptyMap(), "1.1.6", "",
        )
        assertTrue(kml.contains("<name>CafeWiFi EE01</name>"))
        assertTrue(kml.contains("<name>CafeWiFi 1102</name>"))
        val json = GeoExport.render(
            GeoExport.Format.GEOJSON, listOf(first, second), emptyMap(), "1.1.6", "",
        )
        assertTrue(json.contains("CafeWiFi EE01"))
        assertTrue(json.contains("CafeWiFi 1102"))
    }

    @Test
    fun aSharedTailUsesMoreOfTheAddress() {
        val fourA = cafe.copy(mac = "AA:BB:CC:DD:11:22", name = "Same")
        val fourB = cafe.copy(mac = "EE:FF:00:99:11:22", name = "Same")
        val eight = GeoExport.render(
            GeoExport.Format.GPX, listOf(fourA, fourB), emptyMap(), "1.1.6", "",
        )
        assertTrue(eight.contains("<name>Same CCDD1122</name>"))
        assertTrue(eight.contains("<name>Same 00991122</name>"))
        assertFalse(eight.contains("<name>Same 1122</name>"))
        val fullA = cafe.copy(mac = "AA:BB:CC:DD:EE:FF", name = "Same")
        val fullB = cafe.copy(mac = "11:22:CC:DD:EE:FF", name = "Same")
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(fullA, fullB), emptyMap(), "1.1.6", "",
        )
        assertTrue(gpx.contains("<name>Same AABBCCDDEEFF</name>"))
        assertTrue(gpx.contains("<name>Same 1122CCDDEEFF</name>"))
        assertFalse(gpx.contains("<name>Same EEFF</name>"))
        assertFalse(gpx.contains("<name>Same CCDDEEFF</name>"))
    }

    @Test
    fun theSameAddressOnBothRadiosKeepsTheKind() {
        val wifi = cafe.copy(mac = "AA:BB:CC:DD:EE:01", name = "Shared")
        val ble = tag.copy(mac = "AA:BB:CC:DD:EE:01", name = "Shared")
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(wifi, ble), emptyMap(), "1.1.6", "",
        )
        assertTrue(gpx.contains("<name>Shared AABBCCDDEE01 WIFI</name>"))
        assertTrue(gpx.contains("<name>Shared AABBCCDDEE01 BLE</name>"))
    }

    @Test
    fun aBlankNameUsesTheAddressAndHiddenNamesStayApart() {
        val blank = cafe.copy(mac = "AA:BB:CC:DD:EE:20", name = "\u0000\u0003")
        val hiddenA = cafe.copy(mac = "AA:BB:CC:DD:EE:21", name = "secret", hiddenSsid = true)
        val hiddenB = cafe.copy(mac = "AA:BB:CC:DD:EE:22", name = "secret", hiddenSsid = true)
        val gpx = GeoExport.render(
            GeoExport.Format.GPX, listOf(blank, hiddenA, hiddenB), emptyMap(), "1.1.6", "",
            listName = "\u0000",
        )
        assertTrue(gpx.contains("<name>AA:BB:CC:DD:EE:20</name>"))
        assertTrue(gpx.contains("<name>&lt;hidden&gt; EE21</name>"))
        assertTrue(gpx.contains("<name>&lt;hidden&gt; EE22</name>"))
        assertTrue(gpx.contains("<name>Fieldwatch</name>"))
    }

    @Test
    fun collectionIsNotAMapFile() {
        assertNull(GeoExport.formatOf(LogExportKind.COLLECTION))
        assertNull(GeoExport.formatOf(LogExportKind.ATAK))
        assertNull(GeoExport.formatOf(LogExportKind.LOG_CSV))
        assertNull(GeoExport.formatOf(LogExportKind.LOG_JSONL))
        assertEquals(GeoExport.Format.GPX, GeoExport.formatOf(LogExportKind.GPX))
        assertEquals(GeoExport.Format.KML, GeoExport.formatOf(LogExportKind.KML))
        assertEquals(GeoExport.Format.WIGLE, GeoExport.formatOf(LogExportKind.WIGLE))
        assertEquals(GeoExport.Format.GEOJSON, GeoExport.formatOf(LogExportKind.GEOJSON))
    }
}
