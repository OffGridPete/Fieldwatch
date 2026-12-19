package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApRadioTest {
    private val self = "AA:BB:CC:DD:EE:10"

    @Test
    fun profileDerivesTheAddressAndShowsADifferentName() {
        val radios = ApRadios.mbssid(guest(index = 1), self, "Cafe")!!
        val radio = radios.single()
        assertEquals("AA:BB:CC:DD:EE:11", radio.mac)
        assertEquals("Guest", radio.name)
        assertEquals("Another network on this radio · Guest", radio.detail())
    }

    @Test
    fun theSameProfileNameDoesNotRepeatTheSsid() {
        val radio = ApRadios.mbssid(guest(index = 1), self, "Guest")!!.single()
        assertNull(radio.name)
        assertTrue(radio.sameName)
        assertEquals("Another network on this radio · Same name", radio.detail())
    }

    @Test
    fun anEmptySsidIsHiddenAndAMissingSsidMakesNoNameClaim() {
        val hidden = ApRadios.mbssid(hiddenProfile(), self, "Cafe")!!.single()
        assertTrue(hidden.nameHidden)
        assertEquals("Another network on this radio · Name hidden", hidden.detail())
        assertEquals(emptyList<ApRadio>(), ApRadios.mbssid(ssidWithoutIndex(), self, "Cafe"))
    }

    @Test
    fun indexZeroAndAnIndexPastTheIndicatorAreSkipped() {
        assertEquals(emptyList<ApRadio>(), ApRadios.mbssid(guest(index = 0), self, "Cafe"))
        assertEquals(emptyList<ApRadio>(), ApRadios.mbssid(guest(index = 16), self, "Cafe"))
    }

    @Test
    fun theLowBitsWrap() {
        val radio = ApRadios.mbssid(guest(index = 1), "AA:BB:CC:DD:EE:1F", "Cafe")!!.single()
        assertEquals("AA:BB:CC:DD:EE:10", radio.mac)
    }

    @Test
    fun aSplitProfileIsNotReassembled() {
        val body = byteArrayOf(4, 0, 4, 0, 0, 0, 8)
        assertEquals(emptyList<ApRadio>(), ApRadios.mbssid(body, self, "Cafe"))
    }

    @Test
    fun anUnreadableIndicatorIsAbsent() {
        assertNull(ApRadios.mbssid(byteArrayOf(0), self, "Cafe"))
        assertNull(ApRadios.mbssid(ByteArray(0), self, "Cafe"))
    }

    @Test
    fun aCoLocatedNeighborWithABssidIsListed() {
        val radio = ApRadios.rnr(neighbor(params = 0x40), self, "Cafe").single()
        assertEquals("AA:BB:CC:DD:EE:22", radio.mac)
        assertEquals("The beacon says this is in the same box · 5 GHz · channel 36", radio.detail())
        assertFalse(radio.sameName)
    }

    @Test
    fun theSameSsidBitNeedsATransmittedName() {
        val named = ApRadios.rnr(neighbor(params = 0x42), self, "Cafe").single()
        assertEquals(
            "The beacon says this is in the same box · Same name · 5 GHz · channel 36",
            named.detail(),
        )
        val blank = ApRadios.rnr(neighbor(params = 0x42), self, "").single()
        assertFalse(blank.sameName)
        assertEquals("The beacon says this is in the same box · 5 GHz · channel 36", blank.detail())
    }

    @Test
    fun bit4AndAMissingBssidAreNotThisRadio() {
        assertEquals(emptyList<ApRadio>(), ApRadios.rnr(neighbor(params = 0x10), self, "Cafe"))
        assertEquals(emptyList<ApRadio>(), ApRadios.rnr(neighbor(params = 0x00), self, "Cafe"))
        assertEquals(emptyList<ApRadio>(), ApRadios.rnr(neighbor(length = 7, params = 0), self, "Cafe"))
        assertEquals(emptyList<ApRadio>(), ApRadios.rnr(neighbor(length = 2, params = 0x40), self, "Cafe"))
        val both = ApRadios.rnr(neighbor(params = 0x50), self, "Cafe").single()
        assertEquals("AA:BB:CC:DD:EE:22", both.mac)
    }

    @Test
    fun theTransmittedAddressIsNotListedAgain() {
        assertEquals(emptyList<ApRadio>(), ApRadios.rnr(neighbor(mac = self, params = 0x40), self, "Cafe"))
    }

    @Test
    fun aShortFieldStopsTheWalk() {
        val good = neighbor(params = 0x40)
        val cut = byteArrayOf(0x10, 0x08, 115, 40, 0, 1, 2, 3)
        val radios = ApRadios.rnr(good + cut, self, "Cafe")
        assertEquals(listOf("AA:BB:CC:DD:EE:22"), radios.map { it.mac })
        assertEquals(emptyList<ApRadio>(), ApRadios.rnr(cut, self, "Cafe"))
    }

    @Test
    fun aNeighborKeepsTheProfileNameAndAddsTheChannel() {
        val profile = ApRadios.mbssid(guest(index = 1), self, "Cafe")!!
        val neighbor = ApRadios.rnr(neighbor(mac = "AA:BB:CC:DD:EE:11", params = 0x42), self, "Cafe")
        val radio = ApRadios.assemble(profile, neighbor, self).single()
        assertEquals("Guest", radio.name)
        assertEquals(36, radio.channel)
        assertEquals("5 GHz", radio.band)
        assertTrue(radio.onThisRadio)
        assertTrue(radio.sameBox)
        assertEquals("Another network on this radio · Guest · 5 GHz · channel 36", radio.detail())
    }

    @Test
    fun profilesComeBeforeNewNeighborsAndTheListStopsAt32() {
        val profiles = listOf(
            ApRadio("AA:BB:CC:DD:EE:11", name = "Guest"),
            ApRadio("AA:BB:CC:DD:EE:12", nameHidden = true),
        )
        val neighbors = listOf(ApRadio("AA:BB:CC:DD:EE:22", channel = 36, band = "5 GHz"))
        assertEquals(
            listOf("AA:BB:CC:DD:EE:11", "AA:BB:CC:DD:EE:12", "AA:BB:CC:DD:EE:22"),
            ApRadios.assemble(profiles, neighbors, self).map { it.mac },
        )
        val many = (1..33).map { ApRadio("AA:BB:CC:DD:EE:%02X".format(0x20 + it)) }
        assertEquals(32, ApRadios.assemble(many, emptyList(), self).size)
    }

    @Test
    fun shareTextIncludesTheLoadTheCountAndTheNamedAddress() {
        val device = wifi().copy(
            facts = RadioFacts(
                bssLoad = BssLoad(0, 0),
                apRadios = listOf(
                    ApRadio(
                        "AA:BB:CC:DD:EE:22",
                        sameName = true,
                        channel = 36,
                        band = "5 GHz",
                        sameBox = true,
                    ),
                ),
            ),
        )
        val text = DeviceDetailText.build(
            device,
            emptyList(),
            now = 1L,
            channelOthers = 0,
            namedHeard = setOf("AA:BB:CC:DD:EE:22"),
        )
        assertTrue(text.contains("Devices it reports: 0"))
        assertTrue(text.contains("Channel busy: 0%"))
        assertTrue(text.contains("This phone has heard no other on this channel"))
        assertTrue(text.contains("Named in the beacon"))
        assertTrue(text.contains("AA:BB:CC:DD:EE:22"))
        assertTrue(text.contains("The beacon says this is in the same box · Same name · 5 GHz · channel 36"))
        assertTrue(text.contains("This phone has heard it"))
        val masked = MacUtil.redactPrivateText(
            text,
            listOf(device.mac, "AA:BB:CC:DD:EE:22"),
            emptyList(),
            true,
        )
        assertFalse(masked.contains("EE:22"))
        assertTrue(masked.contains("**:**:**"))
    }

    private fun guest(index: Int): ByteArray = byteArrayOf(
        4, 0, 12, 0, 0,
        0, 5, 'G'.code.toByte(), 'u'.code.toByte(), 'e'.code.toByte(), 's'.code.toByte(), 't'.code.toByte(),
        85, 1, index.toByte(),
    )

    private fun hiddenProfile(): ByteArray = byteArrayOf(4, 0, 7, 0, 0, 0, 0, 85, 1, 1)

    private fun ssidWithoutIndex(): ByteArray = byteArrayOf(
        4, 0, 9, 0, 0,
        0, 5, 'G'.code.toByte(), 'u'.code.toByte(), 'e'.code.toByte(), 's'.code.toByte(), 't'.code.toByte(),
    )

    private fun neighbor(length: Int = 8, params: Int = 0x40, mac: String = "AA:BB:CC:DD:EE:22"): ByteArray {
        val field = ByteArray(length)
        val parts = mac.split(":")
        if (length >= 7) {
            for (i in 0 until 6) field[1 + i] = parts[i].toInt(16).toByte()
        }
        val paramsAt = when (length) {
            2 -> 1
            8, 9 -> 7
            else -> -1
        }
        if (paramsAt in field.indices) field[paramsAt] = params.toByte()
        return byteArrayOf(0x00, length.toByte(), 115, 36) + field
    }

    private fun wifi() = Sighting(
        key = "WIFI:$self",
        kind = RadioKind.WIFI,
        mac = self,
        name = "Cafe",
        rssi = -40,
        rssiMin = -40,
        rssiMax = -40,
        channel = 6,
        frequencyMhz = 2437,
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
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
    )
}
