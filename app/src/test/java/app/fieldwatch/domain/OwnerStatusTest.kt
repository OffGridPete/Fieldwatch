package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnerStatusTest {
    private val engine = FilterEngine()

    @Test
    fun findMyLongFormSplitsSeenFromAway() {
        val away = findMy("19", "00" + "11".repeat(24))
        val seen = findMy("19", "44" + "11".repeat(24))
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(away))
        assertEquals(setOf(OwnerClaim.NEAR), OwnerStatus.claims(seen))
        val awayChips = chips(away)
        assertEquals(2, awayChips.size)
        assertEquals("Apple device locating itself", awayChips[0].text)
        assertEquals(
            "An iPhone, iPad or Mac sends this. A home-made tag can send it too.",
            awayChips[0].note,
        )
        assertFalse(awayChips[0].emphasis)
        assertEquals("Owner not seen in the current key window", awayChips[1].text)
        assertFalse(awayChips[1].emphasis)
        val seenChips = chips(seen)
        assertEquals(2, seenChips.size)
        assertEquals("Apple device locating itself", seenChips[0].text)
        assertEquals("Owner seen recently", seenChips[1].text)
        assertFalse(seenChips[1].emphasis)
    }

    @Test
    fun shortFindMyFormIsNearAndUncertain() {
        val short = findMy("02", "0000")
        assertEquals(setOf(OwnerClaim.NEAR), OwnerStatus.claims(short))
        val row = chips(short)
        assertEquals(2, row.size)
        assertEquals("Apple device locating itself", row[0].text)
        assertEquals("Often near owner", row[1].text)
        assertEquals("This is not certain.", row[1].note)
        assertFalse(row[1].emphasis)
    }

    @Test
    fun otherFindMyLengthsUseTheSameStatusBit() {
        val away = findMy("03", "000000")
        val seen = findMy("03", "040000")
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(away))
        assertEquals(setOf(OwnerClaim.NEAR), OwnerStatus.claims(seen))
        val awayChips = chips(away)
        assertEquals(2, awayChips.size)
        assertEquals("Find My, type not read", awayChips[0].text)
        assertEquals("The type bits are missing or do not agree.", awayChips[0].note)
        assertEquals("Owner not seen in the current key window", awayChips[1].text)
        assertTrue(awayChips[1].emphasis)
        val seenChips = chips(seen)
        assertEquals("Find My, type not read", seenChips[0].text)
        assertEquals("Owner seen recently", seenChips[1].text)
        assertFalse(seenChips[1].emphasis)
    }

    @Test
    fun applePhoneFindMyIsNotAnOwnerClaim() {
        val phone = findMy("19", "00" + "11".repeat(24)).copy(fleetIds = setOf("fleet-apple-device"))
        assertTrue(OwnerStatus.claims(phone).isEmpty())
        assertEquals("Apple device locating itself", chips(phone).single().text)
        val named = phone.copy(name = "AirTag")
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(named))
        assertEquals("Owner not seen in the current key window", chips(named)[1].text)
        val accessory = findMy("19", "00" + "11".repeat(24), serviceUuids = listOf("FD44"))
            .copy(fleetIds = setOf("fleet-apple-device"))
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(accessory))
        val continuity = ble().copy(
            facts = RadioFacts(mfgRecords = listOf(MfgRecord(0x004C, "100100" + "1219" + "00" + "11".repeat(24)))),
        )
        assertTrue(OwnerStatus.claims(continuity).isEmpty())
        assertEquals("Apple device locating itself", chips(continuity).single().text)
    }

    @Test
    fun findMyTypeChipReadsBitsFiveAndFour() {
        val cases = listOf(
            "00" to "Apple device locating itself",
            "44" to "Apple device locating itself",
            "10" to "AirTag",
            "50" to "AirTag",
            "90" to "AirTag",
            "D0" to "AirTag",
            "20" to "Find My accessory",
            "24" to "Find My accessory",
            "64" to "Find My accessory",
            "A4" to "Find My accessory",
            "E4" to "Find My accessory",
            "30" to "AirPods",
            "33" to "AirPods",
            "39" to "AirPods",
            "F0" to "AirPods",
        )
        for ((status, label) in cases) {
            val row = chips(findMy("19", status + "11".repeat(24)))
            assertEquals(status, label, row.first().text)
            assertFalse(row.first().emphasis)
        }
        assertEquals(
            "The first-generation AirTag value. A home-made tag can send it too.",
            chips(findMy("19", "10" + "11".repeat(24))).first().note,
        )
        assertEquals(
            "Licensed third-party tags send this. A second-generation AirTag may too. A home-made tag can send it too.",
            chips(findMy("19", "20" + "11".repeat(24))).first().note,
        )
        assertEquals(
            "The AirPods value. A home-made tag can send it too.",
            chips(findMy("19", "30" + "11".repeat(24))).first().note,
        )
        val tagAway = chips(findMy("19", "10" + "11".repeat(24)))
        assertEquals("Owner not seen in the current key window", tagAway[1].text)
        assertTrue(tagAway[1].emphasis)
        assertEquals("Apple device locating itself", chips(findMy("02", "0003")).first().text)
        assertEquals("Often near owner", chips(findMy("02", "0003"))[1].text)
        assertEquals("AirTag", chips(findMy("02", "1000")).first().text)
        assertEquals("Find My accessory", chips(findMy("02", "2003")).first().text)
        assertEquals("Find My, type not read", chips(findMy("03", "100000")).first().text)
        val mixed = ble().copy(
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(
                        0x004C,
                        "12" + "19" + "10" + "11".repeat(24) + "12" + "19" + "00" + "22".repeat(24),
                    ),
                ),
            ),
        )
        assertEquals("Find My, type not read", chips(mixed).first().text)
        val noFrame = ble().copy(
            facts = RadioFacts(mfgRecords = listOf(MfgRecord(0x004C, "100100"))),
        )
        assertTrue(chips(noFrame).isEmpty())
        assertNull(FindMyType.detailLine(byteArrayOf()))
        val status = byteArrayOf(0x10) + ByteArray(24) { 0x11 }
        assertEquals(
            "Find My type: AirTag (status byte 0x10)",
            FindMyType.detailLine(status),
        )
        assertEquals("Find My type: not read", FindMyType.detailLine(byteArrayOf(0x10, 0x00, 0x00)))
    }

    @Test
    fun hideAppleFindMyDropsOnlyTheAppleDeviceValue() {
        val off = FilterState()
        val hide = FilterState(hideAppleFindMy = true)
        val appleAway = findMy("19", "00" + "11".repeat(24))
        val appleSeen = findMy("19", "44" + "11".repeat(24))
        val appleShort = findMy("02", "0000")
        val airtag = findMy("19", "10" + "11".repeat(24))
        val accessory = findMy("19", "20" + "11".repeat(24))
        val airpods = findMy("19", "30" + "11".repeat(24))
        val unread = findMy("03", "000000")
        val wifi = ble().copy(key = "WIFI:AA:BB:CC:DD:EE:01", kind = RadioKind.WIFI)
        val plain = ble()
        for (row in listOf(appleAway, appleSeen, appleShort, airtag, accessory, airpods, unread, wifi, plain)) {
            assertTrue(engine.pass(row, off))
        }
        assertFalse(engine.pass(appleAway, hide))
        assertFalse(engine.pass(appleSeen, hide))
        assertFalse(engine.pass(appleShort, hide))
        assertTrue(engine.pass(airtag, hide))
        assertTrue(engine.pass(accessory, hide))
        assertTrue(engine.pass(airpods, hide))
        assertTrue(engine.pass(unread, hide))
        assertTrue(engine.pass(wifi, hide))
        assertTrue(engine.pass(plain, hide))
        assertFalse(engine.pass(appleAway, FilterState(hideAwayOwner = true)))
        val or = FilterState(hideAppleFindMy = true, logic = FilterLogic.OR, nameQuery = "AirTag")
        assertFalse(engine.pass(appleShort.copy(name = "AirTag"), or))
        assertTrue(engine.pass(ble().copy(name = "AirTag"), or))
    }

    @Test
    fun dultSmartTagAndFindHubUseTheSameClaims() {
        val nearDult = service("FCB2", "0001")
        val awayDult = service("FCB2", "0000")
        val withOwner = service("FD5A", "14010000112233445566778807")
        val separated = service("FD5A", "11010000112233445566778807")
        val normalHub = service("FEAA", "40" + "AB".repeat(20))
        val awayHub = service("FEAA", "41" + "AB".repeat(20))
        assertEquals(setOf(OwnerClaim.NEAR), OwnerStatus.claims(nearDult))
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(awayDult))
        assertEquals(setOf(OwnerClaim.NEAR), OwnerStatus.claims(withOwner))
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(separated))
        assertTrue(OwnerStatus.claims(normalHub).isEmpty())
        assertEquals(setOf(OwnerClaim.AWAY), OwnerStatus.claims(awayHub))
        assertEquals("With owner", withOwner.withLiveDecode(emptyList()).liveDecode.single().text)
    }

    @Test
    fun filtersHideOnlyTheClaimTheyName() {
        val near = FilterState(hideNearOwner = true)
        val away = FilterState(hideAwayOwner = true)
        val both = FilterState(hideNearOwner = true, hideAwayOwner = true)
        val seen = findMy("19", "04" + "11".repeat(24))
        val gone = findMy("19", "00" + "11".repeat(24))
        val short = findMy("02", "0000")
        val hub = service("FEAA", "40" + "AB".repeat(20))
        val phone = findMy("19", "04" + "11".repeat(24)).copy(fleetIds = setOf("fleet-apple-device"))
        val wifi = ble().copy(key = "WIFI:AA:BB:CC:DD:EE:01", kind = RadioKind.WIFI)
        assertFalse(engine.pass(seen, near))
        assertFalse(engine.pass(short, near))
        assertTrue(engine.pass(gone, near))
        assertTrue(engine.pass(hub, near))
        assertTrue(engine.pass(phone, near))
        assertTrue(engine.pass(wifi, near))
        assertFalse(engine.pass(gone, away))
        assertTrue(engine.pass(seen, away))
        assertTrue(engine.pass(short, away))
        assertTrue(engine.pass(hub, away))
        assertFalse(engine.pass(service("FEAA", "41" + "AB".repeat(20)), away))
        val nearDult = service("FCB2", "0201")
        val awayDult = service("FCB2", "0100")
        val fullUuid = service("0000FCB2-0000-1000-8000-00805F9B34FB", "0100")
        assertFalse(engine.pass(nearDult, near))
        assertTrue(engine.pass(awayDult, near))
        assertFalse(engine.pass(awayDult, away))
        assertTrue(engine.pass(nearDult, away))
        assertFalse(engine.pass(fullUuid, away))
        assertTrue(engine.pass(service("FCB2", "01"), both))
        assertFalse(engine.pass(seen, both))
        assertFalse(engine.pass(gone, both))
        assertTrue(engine.pass(hub, both))
        assertTrue(engine.pass(wifi, both))
        assertTrue(engine.pass(ble(), both))
    }

    @Test
    fun hideStaysOnWhenLogicIsOr() {
        val filter = FilterState(hideNearOwner = true, logic = FilterLogic.OR, nameQuery = "AirTag")
        val row = findMy("02", "0000").copy(name = "AirTag")
        assertFalse(engine.pass(row, filter))
        assertTrue(engine.pass(ble().copy(name = "AirTag"), filter))
    }

    private fun chips(device: Sighting) = device.withLiveDecode(emptyList()).liveDecode

    private fun findMy(length: String, payload: String, serviceUuids: List<String> = emptyList()) =
        ble().copy(
            serviceUuids = serviceUuids,
            facts = RadioFacts(mfgRecords = listOf(MfgRecord(0x004C, "12$length$payload"))),
        )

    private fun service(uuid: String, hex: String) =
        ble().copy(facts = RadioFacts(serviceData = listOf(ServiceDataRecord(uuid, hex))))

    private fun ble() = Sighting(
        key = "BLE:AA:BB:CC:DD:EE:FF",
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:FF",
        name = "",
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 0,
        frequencyMhz = 0,
        vendor = null,
        randomized = true,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
    )
}
