package app.fieldwatch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.fieldwatch.domain.AppSettings
import app.fieldwatch.domain.nightAppearance
import app.fieldwatch.domain.nightLookChoice
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightColorTest {
    @Test
    fun nightModeDefaultsOff() {
        assertFalse(AppSettings().nightMode)
        assertFalse(AppSettings().nightFollowPhone)
        assertEquals(2, AppSettings().nightLookChoice())
    }

    @Test
    fun oldSettingsJsonWithoutNightModeStaysOff() {
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(AppSettings.serializer(), "{}")
        assertFalse(decoded.nightMode)
        assertFalse(decoded.nightFollowPhone)
        assertEquals(2, decoded.nightLookChoice())
        assertEquals(1, decoded.copy(nightLook = 1).nightLookChoice())
        assertEquals(2, decoded.copy(nightLook = 0).nightLookChoice())
    }

    @Test
    fun autoNightFollowsDuskNotTheManualSwitch() {
        val manual = AppSettings(nightMode = true)
        assertTrue(manual.nightAppearance(darkOut = false))
        assertTrue(manual.nightAppearance(darkOut = true))
        val follow = manual.copy(nightFollowPhone = true)
        assertFalse(follow.nightAppearance(darkOut = false))
        assertTrue(follow.nightAppearance(darkOut = true))
        val scheduled = AppSettings(nightFollowPhone = true)
        assertFalse(scheduled.nightAppearance(darkOut = false))
        assertTrue(scheduled.nightAppearance(darkOut = true))
        val json = Json { ignoreUnknownKeys = true }
        val kept = json.decodeFromString(AppSettings.serializer(), """{"nightMode":true}""")
        assertTrue(kept.nightMode)
        assertFalse(kept.nightFollowPhone)
        assertTrue(kept.nightAppearance(darkOut = false))
    }

    @Test
    fun phosphorConstantsUnchanged() {
        assertEquals(0xFF3DFF9A.toInt(), Phosphor.toArgb())
        assertEquals(0xFF35D683.toInt(), PhosphorActive.toArgb())
        assertEquals(0xFFFFB020.toInt(), Amber.toArgb())
    }

    @Test
    fun nightIfFalseIsIdentity() {
        assertEquals(Phosphor, Phosphor.nightIf(false))
        assertEquals(PhosphorActive, PhosphorActive.nightIf(false))
        assertEquals(Amber, Amber.nightIf(false))
        val chip = Color(0xFF5BA3D9)
        assertEquals(chip, chip.nightIf(false))
        assertEquals(0xFF3DFF9A.toInt(), Color(0xFF3DFF9A).nightIf(false).toArgb())
    }

    @Test
    fun phosphorGreenBecomesRedDominant() {
        val out = nightForegroundArgb(0xFF3DFF9A.toInt())
        val r = (out shr 16) and 0xFF
        val g = (out shr 8) and 0xFF
        val b = out and 0xFF
        assertTrue(r > g)
        assertTrue(r > b)
    }

    @Test
    fun alreadyRedStaysRedDominant() {
        val out = nightForegroundArgb(0xFFFF3D5A.toInt())
        val r = (out shr 16) and 0xFF
        val g = (out shr 8) and 0xFF
        assertTrue(r > g)
    }

    @Test
    fun alphaPreserved() {
        val out = nightForegroundArgb(0x803DFF9A.toInt())
        assertEquals(0x80, (out ushr 24) and 0xFF)
    }

    @Test
    fun nightMapKeepsContrastInRed() {
        val matrix = nightMapMatrix()
        assertEquals(20, matrix.size)
        val black = (applyNightMap(matrix, 0xFF000000.toInt()) shr 16) and 0xFF
        val gray = applyNightMap(matrix, 0xFF808080.toInt())
        val grayRed = (gray shr 16) and 0xFF
        val white = applyNightMap(matrix, 0xFFFFFFFF.toInt())
        val whiteRed = (white shr 16) and 0xFF
        val whiteGreen = (white shr 8) and 0xFF
        val whiteBlue = white and 0xFF
        val land = (applyNightMap(matrix, 0xFFF2EFE9.toInt()) shr 16) and 0xFF
        val ink = (applyNightMap(matrix, 0xFF222222.toInt()) shr 16) and 0xFF
        val park = applyNightMap(matrix, 0xFF3C8C4A.toInt())
        val water = applyNightMap(matrix, 0xFF7EB6D9.toInt())
        val building = (applyNightMap(matrix, 0xFFD9D4CC.toInt()) shr 16) and 0xFF
        val parkRed = (park shr 16) and 0xFF
        assertTrue(black in 10..30)
        assertTrue(ink in 30..70)
        assertTrue(land - ink > 160)
        assertTrue(whiteRed > 240)
        assertTrue(whiteRed - land >= 8)
        assertTrue(land - building > 15)
        assertTrue(grayRed - black > 80)
        assertTrue(whiteRed - grayRed > 80)
        assertTrue(whiteRed - whiteGreen > 180)
        assertTrue(whiteGreen in 30..55)
        assertTrue(whiteBlue < 20)
        assertTrue(parkRed > ((park shr 8) and 0xFF))
        assertTrue(((water shr 16) and 0xFF) > (water and 0xFF))
        assertEquals(0x80, (applyNightMap(matrix, 0x80FFFFFF.toInt()) ushr 24) and 0xFF)
    }

    @Test
    fun nightMode1MapKeepsColorUnderARedCast() {
        val soft = nightMapSoftMatrix()
        val full = nightMapMatrix()
        assertEquals(20, soft.size)
        val park = applyNightMap(soft, 0xFF3C8C4A.toInt())
        val water = applyNightMap(soft, 0xFF7EB6D9.toInt())
        val land = applyNightMap(soft, 0xFFF2EFE9.toInt())
        val ink = applyNightMap(soft, 0xFF222222.toInt())
        val white = applyNightMap(soft, 0xFFFFFFFF.toInt())
        val fullPark = applyNightMap(full, 0xFF3C8C4A.toInt())
        assertTrue(channel(park, 1) > channel(park, 0))
        assertTrue(channel(water, 2) > channel(water, 0))
        assertTrue(channel(land, 0) - channel(land, 1) > 40)
        assertTrue(channel(park, 1) > channel(fullPark, 1) + 40)
        assertTrue(channel(white, 0) > 240)
        assertTrue(channel(white, 1) > 160)
        assertTrue(channel(land, 0) - channel(ink, 0) > 160)
        assertEquals(0x80, (applyNightMap(soft, 0x80FFFFFF.toInt()) ushr 24) and 0xFF)
    }

    @Test
    fun nightMode2RouteIsBlack() {
        val blue = Color(0xFF3E78F0)
        val green = PhosphorActive.copy(alpha = 0.9f)
        assertEquals(Color.Black, nightRouteInk(true, blue))
        assertEquals(Color.Black, nightRouteInk(true, green))
        assertEquals(blue, nightRouteInk(false, blue))
        assertEquals(green, nightRouteInk(false, green))
    }

    @Test
    fun nightMode2RingsSplitTheEnds() {
        assertEquals(Color(0xFFFF3B30), nightStartRing(true))
        assertEquals(Color.Black, nightYouRing(true))
        assertEquals(Color.White, nightStartRing(false))
        assertEquals(Color.White, nightYouRing(false))
    }

    private fun channel(argb: Int, index: Int): Int = (argb shr (16 - 8 * index)) and 0xFF

    private fun applyNightMap(matrix: FloatArray, argb: Int): Int {
        val red = ((argb shr 16) and 0xFF) / 255f
        val green = ((argb shr 8) and 0xFF) / 255f
        val blue = (argb and 0xFF) / 255f
        fun channel(row: Int): Int {
            val i = row * 5
            val v = matrix[i] * red + matrix[i + 1] * green + matrix[i + 2] * blue + matrix[i + 4]
            return (v.coerceIn(0f, 1f) * 255f).toInt()
        }
        val a = (argb ushr 24) and 0xFF
        return (a shl 24) or (channel(0) shl 16) or (channel(1) shl 8) or channel(2)
    }
}
