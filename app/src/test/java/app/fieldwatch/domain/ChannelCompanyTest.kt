package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChannelCompanyTest {
    @Test
    fun otherAccessPointsOnTheSameFrequency() {
        val here = wifi("AA:BB:CC:DD:EE:10", 1, 2412)
        val other = wifi("AA:BB:CC:DD:EE:11", 1, 2412)
        assertEquals(1, ChannelCompany.others(listOf(here, other), here))
        assertEquals(0, ChannelCompany.others(listOf(here), here))
    }

    @Test
    fun channel1On6GhzIsNotTheSameChannel() {
        val here = wifi("AA:BB:CC:DD:EE:10", 1, 2412)
        val six = wifi("AA:BB:CC:DD:EE:11", 1, 5955)
        assertEquals(0, ChannelCompany.others(listOf(here, six), here))
    }

    @Test
    fun aMissingFrequencyDoesNotMatchOnTheChannelNumber() {
        val here = wifi("AA:BB:CC:DD:EE:10", 6, 2437)
        val quiet = wifi("AA:BB:CC:DD:EE:11", 6, 0)
        assertEquals(0, ChannelCompany.others(listOf(here, quiet), here))
        val both = wifi("AA:BB:CC:DD:EE:12", 6, 0)
        assertEquals(1, ChannelCompany.others(listOf(quiet, both), quiet))
    }

    @Test
    fun bleAndThisRadioAreLeftOut() {
        val here = wifi("AA:BB:CC:DD:EE:10", 6, 2437)
        val ble = wifi("AA:BB:CC:DD:EE:11", 6, 2437).copy(
            key = "BLE:AA:BB:CC:DD:EE:11",
            kind = RadioKind.BLE,
        )
        assertEquals(0, ChannelCompany.others(listOf(here, ble), here))
    }

    @Test
    fun noChannelOmitsTheLineAndZeroIsSaid() {
        val blank = wifi("AA:BB:CC:DD:EE:10", 0, 0)
        assertNull(ChannelCompany.others(listOf(blank), blank))
        val here = wifi("AA:BB:CC:DD:EE:10", 6, 2437)
        assertEquals("This phone has heard no other on this channel", ChannelCompany.sentence(0))
        assertEquals("This phone has heard 1 other on this channel", ChannelCompany.sentence(1))
        assertEquals("This phone has heard 2 others on this channel", ChannelCompany.sentence(2))
        assertEquals(0, ChannelCompany.others(listOf(here), here))
    }

    private fun wifi(mac: String, channel: Int, frequency: Int) = Sighting(
        key = "WIFI:$mac",
        kind = RadioKind.WIFI,
        mac = mac,
        name = "Cafe",
        rssi = -40,
        rssiMin = -40,
        rssiMax = -40,
        channel = channel,
        frequencyMhz = frequency,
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
