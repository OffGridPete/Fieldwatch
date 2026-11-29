package app.fieldwatch.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedHoldTest {
    @Test
    fun aMinuteAtHighwaySpeedCountsAndADipOrAHoleDoesNot() {
        val hold = SpeedHold()
        val start = 1_700_000_000_000L
        for (sec in 0..60) hold.note(start + sec * 1_000L, 25.0)
        val now = start + 60_000L
        assertTrue(hold.known(now))
        assertTrue(hold.highway(now))
        assertFalse(hold.highway(start + 50_000L))

        val dipped = SpeedHold()
        for (sec in 0..60) {
            val speed = if (sec == 30) 12.0 else 25.0
            dipped.note(start + sec * 1_000L, speed)
        }
        assertFalse(dipped.highway(now))
        assertTrue(dipped.known(now))

        val gappy = SpeedHold()
        gappy.note(start, 25.0)
        gappy.note(start + 60_000L, 25.0)
        assertFalse(gappy.highway(now))
        assertFalse(hold.known(now + SpeedHold.STALE_MS + 1))
    }
}
