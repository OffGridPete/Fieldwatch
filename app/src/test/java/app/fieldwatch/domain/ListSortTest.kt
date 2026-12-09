package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ListSortTest {
    @Test
    fun newestAlertPutsMostRecentFirstAndNeverAlertedLast() {
        val alerts = mapOf("a" to 10L, "b" to 30L, "c" to 20L)
        val keys = listOf("a", "never", "c", "b")
        val sorted = keys.sortedWith(
            compareByDescending<String> { alerts[it] ?: 0L }.thenBy { it },
        )
        assertEquals(listOf("b", "c", "a", "never"), sorted)
    }

    @Test
    fun longestHeardRanksBySpanThenLastPacket() {
        val longNewer = heard("long-newer", first = 100L, last = 5_100L)
        val longOlder = heard("long-older", first = 0L, last = 5_000L)
        val brief = heard("brief", first = 1_000L, last = 2_000L)
        val once = heard("once", first = 8_000L, last = 8_000L)
        val backwards = heard("backwards", first = 9_000L, last = 1_000L)
        val sorted = listOf(brief, once, backwards, longOlder, longNewer).sortedWith(
            compareByDescending<Sighting> { it.heardForMs() }.thenByDescending { it.lastSeen },
        )
        assertEquals(0L, once.heardForMs())
        assertEquals(0L, backwards.heardForMs())
        assertEquals(5_000L, longOlder.heardForMs())
        assertEquals(
            listOf("long-newer", "long-older", "brief", "once", "backwards"),
            sorted.map { it.key },
        )
    }

    private fun heard(key: String, first: Long, last: Long) = Sighting(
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
        firstSeen = first,
        lastSeen = last,
        hitCount = 1,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
    )
}
