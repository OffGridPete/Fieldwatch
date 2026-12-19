package app.fieldwatch.radio

import android.Manifest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioPermissionsTest {
    @Test
    fun offerAlwaysOnlyWhenAClosedScreenStartIsOnAndFineIsAlreadyGranted() {
        assertFalse(RadioPermissions.offerAlways(false, false, true, false))
        assertFalse(RadioPermissions.offerAlways(true, false, false, false))
        assertFalse(RadioPermissions.offerAlways(false, true, false, false))
        assertFalse(RadioPermissions.offerAlways(true, true, true, true))
        assertTrue(RadioPermissions.offerAlways(true, false, true, false))
        assertTrue(RadioPermissions.offerAlways(false, true, true, false))
        assertFalse(RadioPermissions.required().contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
        assertFalse(RadioPermissions.request().contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
    }
}
