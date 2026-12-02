package app.fieldwatch.domain

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionHealthTest {
    @Test
    fun refusedWifiScanIsWaitingOnAndroid() {
        val spans = noted(sample(wifiWaitingOnOs = true))
        val wifi = spans.single { it.collector == CollectionHealth.WIFI }
        assertEquals(CollectionHealth.WAITING_ON_ANDROID, wifi.state)
        val text = section(spans)
        assertTrue(text.contains("waiting on Android"))
        assertFalse(text.lowercase().contains("throttl"))
    }

    @Test
    fun normalWifiWaitStaysRunningAndHidesTheSection() {
        val spans = noted(sample())
        assertEquals(CollectionHealth.RUNNING, state(spans, CollectionHealth.WIFI))
        assertEquals(CollectionHealth.RUNNING, state(spans, CollectionHealth.BLE))
        assertEquals(CollectionHealth.NOT_REQUESTED, state(spans, CollectionHealth.GNSS))
        assertNull(CollectionHealth.section(spans, T0, T0 + WINDOW))
    }

    @Test
    fun bluetoothParkedHidesTheSection() {
        val spans = noted(sample(bleRunning = false, bleParked = true))
        assertEquals(CollectionHealth.PARKED, state(spans, CollectionHealth.BLE))
        assertNull(CollectionHealth.section(spans, T0, T0 + WINDOW))
    }

    @Test
    fun locationOffIsBlocked() {
        val spans = noted(sample(locationOn = false))
        assertEquals(CollectionHealth.BLOCKED, state(spans, CollectionHealth.BLE))
        assertEquals(CollectionHealth.LOCATION_OFF, reason(spans, CollectionHealth.WIFI))
        assertTrue(section(spans).contains("Location off"))
    }

    @Test
    fun batteryStopNamesBatteryProtection() {
        val spans = noted(sample(scanning = false, batteryPaused = true, gnssRequested = true))
        assertEquals(CollectionHealth.STOPPED, state(spans, CollectionHealth.BLE))
        assertEquals(CollectionHealth.BATTERY, reason(spans, CollectionHealth.WIFI))
        assertEquals(CollectionHealth.NOT_REQUESTED, state(spans, CollectionHealth.GNSS))
        val text = section(spans)
        assertTrue(text.contains("battery protection"))
        assertFalse(text.contains("no GPS fix"))
    }

    @Test
    fun appStopDoesNotInventAReceiverFailure() {
        val spans = noted(sample(scanning = false, batteryPaused = false, gnssRequested = true))
        assertEquals(CollectionHealth.FIELDWATCH_STOPPED, reason(spans, CollectionHealth.BLE))
        assertEquals(CollectionHealth.NOT_REQUESTED, state(spans, CollectionHealth.GNSS))
        val text = section(spans)
        assertTrue(text.contains("Fieldwatch stopped"))
        assertFalse(text.contains("no GPS fix"))
    }

    @Test
    fun aRestartGapIsUnknownAndAShortGapIsNot() {
        val spans = noted(sample())
        assertEquals(spans, CollectionHealth.resume(spans, T0, T0 + 10_000L))
        val checkpoint = T0 + 60_000L
        val back = CollectionHealth.resume(spans, checkpoint, checkpoint + 30_000L)
        val running = back.filter { it.state == CollectionHealth.RUNNING }
        assertTrue(running.isNotEmpty())
        assertTrue(running.all { it.endAt == checkpoint })
        assertTrue(back.none { it.endAt == 0L && it.state == CollectionHealth.RUNNING })
        val unknown = back.filter { it.state == CollectionHealth.UNKNOWN }
        assertEquals(listOf(CollectionHealth.BLE, CollectionHealth.WIFI), unknown.map { it.collector })
        assertTrue(unknown.all { it.startAt == checkpoint && it.endAt == checkpoint + 30_000L })
        assertTrue(back.none { it.collector == CollectionHealth.GNSS && it.state == CollectionHealth.UNKNOWN })
    }

    @Test
    fun noteDoesNotInventAnUnknownGap() {
        val spans = noted(sample())
        val later = CollectionHealth.note(spans, sample(), T0 + 5 * 60_000L)
        assertEquals(spans, later)
        assertTrue(later.none { it.state == CollectionHealth.UNKNOWN })
    }

    @Test
    fun aRunningGnssCheckBecomesUnknownAfterARestart() {
        val spans = noted(sample(gnssRequested = true, gnssFixAgeMs = 10_000L))
        val checkpoint = T0 + 60_000L
        val back = CollectionHealth.resume(spans, checkpoint, checkpoint + 30_000L)
        assertTrue(back.any { it.collector == CollectionHealth.GNSS && it.state == CollectionHealth.UNKNOWN })
    }

    @Test
    fun aFreshFixIsOrdinaryAndAMissingFixIsNamed() {
        val fresh = noted(sample(gnssRequested = true, gnssFixAgeMs = 120_000L))
        assertEquals(CollectionHealth.RUNNING, state(fresh, CollectionHealth.GNSS))
        assertNull(CollectionHealth.section(fresh, T0, T0 + WINDOW))
        val stale = noted(sample(gnssRequested = true, gnssFixAgeMs = 120_001L))
        assertEquals(CollectionHealth.NO_FIX, reason(stale, CollectionHealth.GNSS))
        val missing = noted(sample(gnssRequested = true, gnssFixAgeMs = null))
        val text = section(missing)
        assertTrue(text.contains("no GPS fix"))
        assertTrue(text.contains("Bluetooth collecting"))
        assertTrue(text.contains("Wi-Fi collecting"))
        assertEquals(CollectionHealth.WAITING, state(missing, CollectionHealth.GNSS))
    }

    @Test
    fun jsonlRowHasNoAddress() {
        val spans = noted(sample(locationOn = false))
        val lines = CollectionHealth.jsonl(spans, T0, T0 + WINDOW).trim().lines()
        assertEquals(2, lines.size)
        for (line in lines) {
            val row = JSONObject(line)
            assertEquals(setOf("radio", "start", "end", "state", "reason"), row.keys().asSequence().toSet())
            assertEquals("blocked", row.getString("state"))
            assertEquals("location_off", row.getString("reason"))
        }
    }

    @Test
    fun aFullWindowNamesTheGapAndASitDoesNotInventOne() {
        val live = CollectionHealth.jsonl(emptyList(), T0, T0 + 15 * 60_000L, full = true)
        val radios = live.trim().lines().map { JSONObject(it).getString("radio") }.toSet()
        assertEquals(setOf("ble", "wifi"), radios)
        assertTrue(live.contains("\"state\":\"unknown\""))
        assertTrue(CollectionHealth.section(emptyList(), T0, T0 + 15 * 60_000L, full = true)!!.contains("no record"))
        val sit = listOf(
            CollectionSpan(CollectionHealth.WIFI, CollectionHealth.WAITING_ON_ANDROID, "", T0 + 30_000L, T0 + 40_000L),
        )
        val file = CollectionHealth.jsonl(sit, T0, T0 + WINDOW, full = false)
        assertFalse(file.contains("unknown"))
        val text = CollectionHealth.section(sit, T0, T0 + WINDOW, full = false)!!
        assertTrue(text.contains("waiting on Android"))
        assertFalse(text.contains("no record"))
    }

    @Test
    fun copyTextKeepsRecentProblems() {
        val spans = noted(sample(locationPermission = false))
        val text = CollectionHealth.copyText(spans, T0 + WINDOW)
        assertTrue(text.startsWith("Collection"))
        assertTrue(text.contains("location permission off"))
        assertTrue(CollectionHealth.copyText(noted(sample()), T0 + WINDOW).isEmpty())
    }

    private fun sample(
        scanning: Boolean = true,
        wifiOn: Boolean = true,
        wifiWaitingOnOs: Boolean = false,
        bleOn: Boolean = true,
        bleRunning: Boolean = true,
        bleParked: Boolean = false,
        bleRetrying: Boolean = false,
        bleStarting: Boolean = false,
        locationOn: Boolean = true,
        locationPermission: Boolean = true,
        batteryPaused: Boolean = false,
        gnssRequested: Boolean = false,
        gnssFixAgeMs: Long? = null,
    ) = CollectionSample(
        scanning = scanning,
        wifiOn = wifiOn,
        wifiWaitingOnOs = wifiWaitingOnOs,
        bleOn = bleOn,
        bleRunning = bleRunning,
        bleParked = bleParked,
        bleRetrying = bleRetrying,
        bleStarting = bleStarting,
        locationOn = locationOn,
        locationPermission = locationPermission,
        batteryPaused = batteryPaused,
        gnssRequested = gnssRequested,
        gnssFixAgeMs = gnssFixAgeMs,
    )

    private fun noted(sample: CollectionSample) = CollectionHealth.note(emptyList(), sample, T0)

    private fun section(spans: List<CollectionSpan>) =
        CollectionHealth.section(spans, T0, T0 + WINDOW)!!

    private fun state(spans: List<CollectionSpan>, collector: String) =
        spans.single { it.collector == collector }.state

    private fun reason(spans: List<CollectionSpan>, collector: String) =
        spans.single { it.collector == collector }.reason

    private companion object {
        const val T0 = 3_600_000L
        const val WINDOW = 120_000L
    }
}
