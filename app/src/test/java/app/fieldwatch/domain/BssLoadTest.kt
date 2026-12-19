package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BssLoadTest {
    @Test
    fun stationCountAndNearestPercent() {
        val load = BssLoad.parse(byteArrayOf(0x0E, 0x00, 0x80.toByte(), 0x00, 0x00))!!
        assertEquals(14, load.stations)
        assertEquals(50, load.busyPercent)
        assertEquals(
            listOf("Devices it reports" to "14", "Channel busy" to "50%"),
            load.lines(),
        )
    }

    @Test
    fun fullAndEmptyUtilizationStayReal() {
        val full = BssLoad.parse(byteArrayOf(0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()))!!
        val empty = BssLoad.parse(byteArrayOf(0x00, 0x00, 0x00, 0x11, 0x22))!!
        assertEquals(100, full.busyPercent)
        assertEquals(0, full.stations)
        assertEquals(0, empty.busyPercent)
        assertEquals("0%", empty.lines()[1].second)
    }

    @Test
    fun aShortBodyIsAbsent() {
        assertNull(BssLoad.parse(byteArrayOf(0x0E, 0x00, 0x80.toByte(), 0x00)))
        assertNull(BssLoad.parse(ByteArray(0)))
    }
}
