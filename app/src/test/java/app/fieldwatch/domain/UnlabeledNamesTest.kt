package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlabeledNamesTest {
    @Test
    fun aMatchedNameStaysOffTheList() {
        val rows = UnlabeledNames.of(
            listOf(
                hear("WIFI:aa", "AA:BB:CC:DD:EE:01", RadioKind.WIFI, "FrontDesk", hits = 4),
                hear("WIFI:bb", "AA:BB:CC:DD:EE:02", RadioKind.WIFI, "FrontDesk", hits = 2, fleets = setOf("fleet-desk")),
                hear("BLE:cc", "AA:BB:CC:DD:EE:03", RadioKind.BLE, "Meter-4", hits = 9),
            ),
        ).rows
        assertEquals(listOf("Meter-4"), rows.map { it.name })
        assertEquals(RadioKind.BLE, rows.single().kind)
        assertEquals(9, rows.single().hits)
    }

    @Test
    fun theSameNameAddsTheHitsAndKeepsOneSpelling() {
        val rows = UnlabeledNames.of(
            listOf(
                hear("WIFI:aa", "AA:BB:CC:DD:EE:01", RadioKind.WIFI, "Aquanta-2", hits = 3),
                hear("WIFI:bb", "AA:BB:CC:DD:EE:02", RadioKind.WIFI, "aquanta-2", hits = 8),
                hear("BLE:cc", "AA:BB:CC:DD:EE:03", RadioKind.BLE, "Aquanta-2", hits = 1),
            ),
        ).rows
        assertEquals(2, rows.size)
        assertEquals("aquanta-2", rows[0].name)
        assertEquals(11, rows[0].hits)
        assertEquals(RadioKind.WIFI, rows[0].kind)
        assertEquals(RadioKind.BLE, rows[1].kind)
        assertEquals(1, rows[1].hits)
    }

    @Test
    fun anAddressAHiddenNameAndABlankStayOut() {
        assertNull(UnlabeledNames.advertised(hear("WIFI:aa", "AA:BB:CC:DD:EE:01", RadioKind.WIFI, "AA:BB:CC:DD:EE:01")))
        assertNull(UnlabeledNames.advertised(hear("WIFI:bb", "AA:BB:CC:DD:EE:02", RadioKind.WIFI, "<hidden>")))
        assertNull(UnlabeledNames.advertised(hear("WIFI:cc", "AA:BB:CC:DD:EE:03", RadioKind.WIFI, "  ")))
        assertNull(UnlabeledNames.advertised(hear("BLE:dd", "AA:BB:CC:DD:EE:04", RadioKind.BLE, "tag AA:BB:CC:DD:EE:04")))
        val rows = UnlabeledNames.of(
            listOf(
                hear("WIFI:aa", "AA:BB:CC:DD:EE:01", RadioKind.WIFI, "AA:BB:CC:DD:EE:01"),
                hear("WIFI:ee", "AA:BB:CC:DD:EE:05", RadioKind.WIFI, "Chime-A1", hits = 2),
            ),
        ).rows
        assertEquals("Chime-A1", rows.single().name)
    }

    @Test
    fun theReportLineIsTheNameTheKindAndTheCount() {
        val now = 1_700_000_000_000L
        val doc = DebriefReport.document(
            devices = listOf(
                hear("WIFI:aa", "AA:BB:CC:DD:EE:10", RadioKind.WIFI, "Chime-A1", hits = 6, at = now),
                hear(
                    "BLE:bb",
                    "AA:BB:CC:DD:EE:11",
                    RadioKind.BLE,
                    "Known",
                    hits = 4,
                    at = now,
                    fleets = setOf("fleet-axon"),
                    lat = 38.9072,
                    lon = -77.0369,
                ),
            ),
            fleets = listOf(Fleet(id = "fleet-axon", name = "Axon", kind = SignatureClass.LAW_ENFORCEMENT)),
            settings = AppSettings(tagLocation = false),
            operatorPath = emptyList(),
            now = now,
        )
        val section = doc.sections.single { it.title == "Unlabeled names" }
        assertTrue(section.body.contains("Chime-A1"))
        assertTrue(section.body.contains("Wi-Fi"))
        assertTrue(section.body.contains("6"))
        assertFalse(section.body.contains("AA:BB:CC:DD:EE:10"))
        assertFalse(section.body.contains("Known"))
        assertFalse(section.body.contains("38.9072"))
        assertFalse(section.body.contains("77.0369"))
        assertFalse(section.body.contains("fleet-axon"))
    }

    @Test
    fun namesPastTheCapAreACount() {
        val devices = (0 until UnlabeledNames.MAX_NAMES + 3).map { i ->
            hear("WIFI:%02x".format(i), "02:00:00:00:%02X:%02X".format(i / 256, i % 256), RadioKind.WIFI, "Name-$i", hits = i + 1)
        }
        val list = UnlabeledNames.of(devices)
        assertEquals(UnlabeledNames.MAX_NAMES, list.rows.size)
        assertEquals(3, list.more)
        assertEquals("Name-${UnlabeledNames.MAX_NAMES + 2}", list.rows.first().name)
        assertFalse(list.rows.any { it.name == "Name-0" })
    }

    private fun hear(
        key: String,
        mac: String,
        kind: RadioKind,
        name: String,
        hits: Int = 1,
        fleets: Set<String> = emptySet(),
        at: Long = 1L,
        lat: Double? = null,
        lon: Double? = null,
    ) = Sighting(
        key = key,
        kind = kind,
        mac = mac,
        name = name,
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 6,
        frequencyMhz = 2437,
        vendor = null,
        randomized = false,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "0A0B",
        extras = "",
        firstSeen = at,
        lastSeen = at,
        hitCount = hits,
        fleetIds = fleets,
        rssiHistory = emptyList(),
        presence = emptyList(),
        latitude = lat,
        longitude = lon,
    )
}
