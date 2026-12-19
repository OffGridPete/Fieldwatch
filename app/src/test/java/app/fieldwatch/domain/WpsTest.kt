package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WpsTest {
    @Test
    fun readsMakerModelAndKindAndSkipsTheSerial() {
        val body = attr(0x1042, "UNIT-999".toByteArray()) +
            attr(0x1021, "ASUS".toByteArray()) +
            attr(0x1023, "RT-AX86U".toByteArray()) +
            attr(0x1024, "RT-AX86U".toByteArray()) +
            attr(0x1011, "Office".toByteArray()) +
            attr(
                0x1054,
                byteArrayOf(0x00, 0x06, 0x00, 0x50, 0xF2.toByte(), 0x04, 0x00, 0x02),
            )
        val wps = Wps.parse(body)!!
        assertEquals("ASUS", wps.maker)
        assertEquals("RT-AX86U", wps.model)
        assertEquals("RT-AX86U", wps.modelNumber)
        assertEquals("Office", wps.deviceName)
        assertEquals("Network infrastructure · Router", wps.kind)
        val lines = wps.lines("Cafe")
        assertTrue(lines.any { it.second == "ASUS" })
        assertTrue(lines.any { it.second == "RT-AX86U" })
        assertEquals(1, lines.count { it.second == "RT-AX86U" })
        assertTrue(lines.any { it.second == "Office" })
        assertFalse(lines.any { it.second.contains("UNIT-999") })
        assertFalse(wps.lines("Office").any { it.second == "Office" })
    }

    @Test
    fun dropsPlaceholdersAndAMac() {
        val body = attr(0x1021, "Wireless Router".toByteArray()) +
            attr(0x1023, "0000".toByteArray()) +
            attr(0x1011, "AA:BB:CC:DD:EE:FF".toByteArray())
        assertNull(Wps.parse(body))
    }

    @Test
    fun aCutOffAttributeKeepsTheMaker() {
        val whole = attr(0x1021, "Netgear".toByteArray()) + byteArrayOf(0x10, 0x23, 0x00, 0x08, 0x41)
        val wps = Wps.parse(whole)!!
        assertEquals("Netgear", wps.maker)
        assertNull(wps.model)
    }

    @Test
    fun aLaterBeaconFillsABlank() {
        val older = Wps(maker = "ASUS")
        val newer = Wps(model = "RT-AX86U")
        val kept = Wps.merge(older, Wps.merge(null, newer))
        assertEquals("ASUS", Wps.merge(older, null)!!.maker)
        assertEquals("ASUS", kept!!.maker)
        assertEquals("RT-AX86U", kept.model)
    }

    private fun attr(id: Int, value: ByteArray): ByteArray {
        val out = ByteArray(4 + value.size)
        out[0] = (id shr 8).toByte()
        out[1] = id.toByte()
        out[2] = (value.size shr 8).toByte()
        out[3] = value.size.toByte()
        value.copyInto(out, 4)
        return out
    }
}
