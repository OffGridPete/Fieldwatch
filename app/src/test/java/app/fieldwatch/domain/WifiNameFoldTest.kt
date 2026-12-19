package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiNameFoldTest {
    @Test
    fun sameNameFoldsAtTheFirstRadioAndKeepsTheOthersInOrder() {
        val loud = wifi("a", "Cafe", -40)
        val phone = ble("phone", "Cafe")
        val quiet = wifi("b", "cafe", -80)
        val other = wifi("c", "Shop", -50)
        val rows = WifiNameFold.lay(listOf(loud, phone, quiet, other), emptySet())
        assertEquals(3, rows.size)
        val head = rows[0] as WifiNameFold.Row.Head
        assertEquals("Cafe", head.bundle.name)
        assertEquals(listOf("a", "b"), head.bundle.members.map { it.key })
        assertEquals(-40, head.bundle.strongest)
        assertFalse(head.bundle.mixed)
        assertTrue(rows[1] is WifiNameFold.Row.Single && (rows[1] as WifiNameFold.Row.Single).device.key == "phone")
        assertTrue(rows[2] is WifiNameFold.Row.Single && (rows[2] as WifiNameFold.Row.Single).device.key == "c")
        assertEquals("cafe", WifiNameFold.groupKey(listOf(loud, quiet), "b"))
    }

    @Test
    fun membersStayInTheOrderTheyArrived() {
        val quiet = wifi("a", "Cafe", -80)
        val loud = wifi("b", "Cafe", -40)
        val rows = WifiNameFold.lay(listOf(quiet, loud), setOf("cafe"))
        assertEquals("a", (rows[1] as WifiNameFold.Row.Member).device.key)
        assertEquals("b", (rows[2] as WifiNameFold.Row.Member).device.key)
    }

    @Test
    fun anOpenGroupShowsTheMembersUnderTheHeader() {
        val loud = wifi("a", "Cafe", -40, security = "[WPA2-PSK-CCMP][ESS]")
        val open = wifi("b", "Cafe", -70, security = "[ESS]")
        val rows = WifiNameFold.lay(listOf(loud, open), setOf("cafe"))
        assertTrue(rows[0] is WifiNameFold.Row.Head)
        assertTrue((rows[0] as WifiNameFold.Row.Head).bundle.mixed)
        assertEquals("a", (rows[1] as WifiNameFold.Row.Member).device.key)
        assertEquals("b", (rows[2] as WifiNameFold.Row.Member).device.key)
        assertEquals(2, WifiNameFold.rowIndex(rows, "b"))
    }

    @Test
    fun theRadioPageListsTheOtherAccessPointsInListOrder() {
        val loud = wifi("a", "Cafe", -40)
        val phone = ble("phone", "Cafe")
        val quiet = wifi("b", "cafe", -80)
        val shop = wifi("c", "Shop", -50)
        val hidden = wifi("h", "Cafe", -30, hidden = true)
        val listed = listOf(loud, phone, quiet, shop, hidden)
        assertEquals(listOf("b"), WifiNameFold.others(listed, loud).map { it.key })
        assertEquals(listOf("a"), WifiNameFold.others(listed, quiet).map { it.key })
        assertTrue(WifiNameFold.others(listed, shop).isEmpty())
        assertTrue(WifiNameFold.others(listed, hidden).isEmpty())
        assertTrue(WifiNameFold.others(listed, phone).isEmpty())
        val blank = wifi("blank", "  ", -40)
        val twin = wifi("twin", "Cafe", -60)
        assertTrue(WifiNameFold.others(listOf(blank, twin), blank).isEmpty())
        val mac = "AA:BB:CC:DD:EE:01"
        val macName = wifi("mac", mac, -40, mac = mac)
        val macTwin = wifi("mac2", mac.lowercase(), -50, mac = mac)
        assertTrue(WifiNameFold.others(listOf(macName, macTwin), macName).isEmpty())
    }

    @Test
    fun hiddenBlankAndALoneNameStayRows() {
        val hidden = wifi("h", "Cafe", -40, hidden = true)
        val blank = wifi("blank", "  ", -40)
        val macName = wifi("mac", "AA:BB:CC:DD:EE:01", -40, mac = "AA:BB:CC:DD:EE:01")
        val lone = wifi("lone", "Shop", -40)
        val rows = WifiNameFold.lay(listOf(hidden, blank, macName, lone), emptySet())
        assertEquals(4, rows.size)
        assertTrue(rows.all { it is WifiNameFold.Row.Single })
        assertNull(WifiNameFold.groupKey(listOf(hidden, lone), "h"))
    }

    @Test
    fun unknownSecurityDoesNotMakeAGroupMixed() {
        val protected = wifi("a", "Cafe", -40, security = "[WPA2-PSK-CCMP][ESS]")
        val unknown = wifi("b", "Cafe", -50, security = null)
        val open = wifi("c", "Cafe", -60, security = "[ESS]")
        val withUnknown = WifiNameFold.lay(listOf(protected, unknown), emptySet()).single() as WifiNameFold.Row.Head
        val openUnknown = WifiNameFold.lay(listOf(open, unknown), emptySet()).single() as WifiNameFold.Row.Head
        assertFalse(withUnknown.bundle.mixed)
        assertFalse(openUnknown.bundle.mixed)
    }

    @Test
    fun twoProtectedRadiosAreNotMixed() {
        val a = wifi("a", "Cafe", -40, security = "[WPA2-PSK-CCMP][ESS]")
        val b = wifi("b", "Cafe", -50, security = "[WPA3-SAE-CCMP][ESS]")
        val head = WifiNameFold.lay(listOf(a, b), emptySet()).single() as WifiNameFold.Row.Head
        assertFalse(head.bundle.mixed)
    }

    private fun wifi(
        key: String,
        name: String,
        rssi: Int,
        security: String? = null,
        hidden: Boolean = false,
        mac: String = "AA:BB:CC:DD:EE:10",
    ) = Sighting(
        key = key,
        kind = RadioKind.WIFI,
        mac = mac,
        name = name,
        rssi = rssi,
        rssiMin = rssi,
        rssiMax = rssi,
        channel = 6,
        frequencyMhz = 2437,
        vendor = null,
        randomized = false,
        hiddenSsid = hidden,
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
        facts = RadioFacts(security = security),
    )

    private fun ble(key: String, name: String) = Sighting(
        key = key,
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:20",
        name = name,
        rssi = -55,
        rssiMin = -55,
        rssiMax = -55,
        channel = 0,
        frequencyMhz = 2402,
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
