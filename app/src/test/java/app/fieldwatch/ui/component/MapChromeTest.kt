package app.fieldwatch.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class MapChromeTest {
    @Test
    fun aShrunkMapKeepsTheCreditInsetAtZero() {
        val plotBottom = 900f - 16f - 44f
        assertEquals(0f, mapEdgeInsetPx(200f - plotBottom, 6f), 0.01f)
        assertEquals(66f, mapEdgeInsetPx(900f - plotBottom, 6f), 0.01f)
        assertEquals(0f, mapEdgeInsetPx(100f - 400f, 6f), 0.01f)
        assertEquals(22f, mapEdgeInsetPx(16f, 6f), 0.01f)
    }
}
