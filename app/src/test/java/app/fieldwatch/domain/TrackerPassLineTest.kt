package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerPassLineTest {
    @Test
    fun aLineKeepsTheTailOfTheAddressAndDropsThePlaceInPrivacy() {
        assertEquals("4455", TrackerPassLine.mac4("00:11:22:33:44:55"))
        val line = TrackerPassLine.format(
            at = 1_700_000_000_000L,
            mac = "AA:BB:CC:DD:EE:FF",
            rssi = -68,
            mps = 29.42,
            deg = 182.2,
            lat = 38.123456,
            lon = -77.123456,
            hidePlace = false,
        )
        assertTrue(line.startsWith("2023-11-14T22:13:20Z,EEFF,-68,29.4,182,38.12346,-77.12346\n"))
        val hidden = TrackerPassLine.format(
            at = 1_700_000_000_000L,
            mac = "AA:BB:CC:DD:EE:FF",
            rssi = -68,
            mps = null,
            deg = Double.NaN,
            lat = 38.0,
            lon = -77.0,
            hidePlace = true,
        )
        assertEquals("2023-11-14T22:13:20Z,EEFF,-68,,,,\n", hidden)
        assertFalse(hidden.contains("38."))
    }
}
