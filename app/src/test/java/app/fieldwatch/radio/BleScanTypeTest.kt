package app.fieldwatch.radio

import app.fieldwatch.domain.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BleScanTypeTest {
    @Test
    fun hearAdvertisementsStartsOff() {
        assertFalse(AppSettings().bleHearAdvertisement)
    }

    @Test
    fun thisSdkLeavesTheScanAsItIs() {
        assertFalse(BleScanType.offered())
    }

    @Test
    fun theTypeIsSetOnlyWhenThePhoneOffersItAndTheSwitchIsOn() {
        assertNull(BleHear.typeToSet(hearAdvertisement = false, offered = true, type = BleHear.TYPE))
        assertNull(BleHear.typeToSet(hearAdvertisement = true, offered = false, type = BleHear.TYPE))
        assertNull(BleHear.typeToSet(hearAdvertisement = true, offered = true, type = null))
        assertEquals(BleHear.TYPE, BleHear.typeToSet(hearAdvertisement = true, offered = true, type = BleHear.TYPE))
        var seen: Int? = null
        assertFalse(
            BleHear.setType(hearAdvertisement = true, offered = true, type = BleHear.TYPE) {
                throw IllegalArgumentException("rejected")
            },
        )
        assertTrue(BleHear.setType(hearAdvertisement = true, offered = true, type = BleHear.TYPE) { seen = it })
        assertEquals(BleHear.TYPE, seen)
        seen = null
        assertFalse(BleHear.setType(hearAdvertisement = false, offered = true, type = BleHear.TYPE) { seen = it })
        assertNull(seen)
    }
}
