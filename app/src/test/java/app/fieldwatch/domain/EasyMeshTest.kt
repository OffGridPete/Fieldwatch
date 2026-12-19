package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EasyMeshTest {
    @Test
    fun backhaulBitSaysBackhaul() {
        val line = EasyMesh.line(listOf(ie("060140")))
        assertEquals("EasyMesh", line!!.first)
        assertEquals("Backhaul", line.second)
    }

    @Test
    fun bothBitsSayBoth() {
        assertEquals("Backhaul and fronthaul", EasyMesh.line(listOf(ie("060160")))!!.second)
    }

    @Test
    fun fronthaulAloneStaysOff() {
        assertNull(EasyMesh.line(listOf(ie("060120"))))
    }

    @Test
    fun backhaulStationBitStaysOff() {
        assertNull(EasyMesh.line(listOf(ie("060180"))))
    }

    @Test
    fun aLaterElementReplacesTheRole() {
        val hidden = EasyMesh.line(listOf(ie("060140"), ie("060120")))
        assertNull(hidden)
        val shown = EasyMesh.line(listOf(ie("060120"), ie("060140")))
        assertEquals("Backhaul", shown!!.second)
    }

    @Test
    fun profileSubelementDoesNotHideTheRole() {
        assertEquals("Backhaul", EasyMesh.line(listOf(ie("070101060140")))!!.second)
    }

    @Test
    fun aCutOffSubelementStaysOff() {
        assertNull(EasyMesh.line(listOf(ie("0605"))))
        assertNull(EasyMesh.line(listOf(ie(""))))
    }

    @Test
    fun anotherOuiStaysOff() {
        assertNull(EasyMesh.line(listOf(VendorIeRecord("00:50:F2", 0x1B, "060140"))))
        assertNull(EasyMesh.line(listOf(VendorIeRecord("50:6F:9A", 0x16, "060140"))))
    }

    private fun ie(dataHex: String) = VendorIeRecord("50:6F:9A", 0x1B, dataHex)
}
