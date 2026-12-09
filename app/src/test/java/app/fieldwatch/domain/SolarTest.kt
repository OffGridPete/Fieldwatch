package app.fieldwatch.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SolarTest {
    @Test
    fun summerNoonIsDayAndMidnightIsDark() {
        val noon = Instant.parse("2026-06-21T12:00:00Z").toEpochMilli()
        val midnight = Instant.parse("2026-06-21T00:00:00Z").toEpochMilli()
        assertFalse(Solar.isDark(40.0, 0.0, noon))
        assertTrue(Solar.isDark(40.0, 0.0, midnight))
        assertTrue(Solar.altitudeDegrees(40.0, 0.0, noon) > 70.0)
        assertTrue(Solar.altitudeDegrees(40.0, 0.0, midnight) < -20.0)
    }

    @Test
    fun decemberMorningInFloridaIsDay() {
        val tenAm = Instant.parse("2026-12-08T15:00:00Z").toEpochMilli()
        val sevenPm = Instant.parse("2026-12-09T00:00:00Z").toEpochMilli()
        assertFalse(Solar.isDark(25.76, -80.19, tenAm))
        assertTrue(Solar.isDark(25.76, -80.19, sevenPm))
    }

    @Test
    fun missingPlaceStaysDay() {
        assertFalse(Solar.isDark(Double.NaN, Double.NaN, 0L))
        assertFalse(Solar.isDark(0.0, 0.0, 0L))
    }
}
