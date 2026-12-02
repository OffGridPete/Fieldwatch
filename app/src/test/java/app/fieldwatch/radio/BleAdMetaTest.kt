package app.fieldwatch.radio

import android.bluetooth.le.ScanResult
import app.fieldwatch.domain.DeviceExplain
import app.fieldwatch.domain.RadioFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BleAdMetaTest {
    @Test
    fun setIdZeroIsKeptAndNotPresentIsAbsent() {
        assertNull(BleAdParser.advertisingSid(ScanResult.SID_NOT_PRESENT))
        assertEquals(0, BleAdParser.advertisingSid(0))
        assertEquals(15, BleAdParser.advertisingSid(15))
    }

    @Test
    fun completeAndCutShortStayDistinct() {
        assertEquals(false, BleAdParser.advertisementCutShort(ScanResult.DATA_COMPLETE))
        assertEquals(true, BleAdParser.advertisementCutShort(ScanResult.DATA_TRUNCATED))
        assertNull(BleAdParser.advertisementCutShort(1))
    }

    @Test
    fun metaLinesOmitUnknownAndShowSetZero() {
        val lines = DeviceExplain.advertisementMeta(
            RadioFacts(
                advertisingSid = 0,
                legacyAdvertising = false,
                advertisementCutShort = true,
            ),
        )
        assertEquals(
            listOf(
                "Advertising set" to "0",
                "Advertising type" to "Extended",
                "Advertisement data" to "Cut short",
            ),
            lines,
        )
        assertEquals(emptyList<Pair<String, String>>(), DeviceExplain.advertisementMeta(RadioFacts()))
        assertEquals(
            emptyList<Pair<String, String>>(),
            DeviceExplain.advertisementMeta(
                RadioFacts(
                    elapsedNs = "1",
                    scanRecordPresent = false,
                    periodicIntervalRaw = 81,
                ),
            ),
        )
    }
}
