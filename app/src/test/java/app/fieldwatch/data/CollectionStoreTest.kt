package app.fieldwatch.data

import app.fieldwatch.domain.CollectionHealth
import app.fieldwatch.domain.CollectionSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CollectionStoreTest {
    @Test
    fun fileRoundTripAndARestartGap() {
        val file = tempFile()
        val store = CollectionStore(file)
        store.note(running(), T0)
        val loaded = CollectionStore(file)
        assertEquals(store.spans(), loaded.spans())
        loaded.resume(T0 + 10_000L)
        assertTrue(loaded.spans().none { it.state == CollectionHealth.UNKNOWN })
        loaded.resume(T0 + 30_000L)
        assertTrue(loaded.spans().any { it.collector == CollectionHealth.BLE && it.state == CollectionHealth.UNKNOWN })
        assertTrue(loaded.spans().none { it.collector == CollectionHealth.GNSS && it.state == CollectionHealth.UNKNOWN })
        assertEquals(loaded.spans(), CollectionStore(file).spans())
    }

    @Test
    fun aLongPauseWithoutResumeStaysTheOpenState() {
        val store = CollectionStore(tempFile())
        store.note(running(), T0)
        store.note(running(), T0 + 120_000L)
        assertEquals(1, store.spans().count { it.collector == CollectionHealth.BLE })
        assertTrue(store.spans().none { it.state == CollectionHealth.UNKNOWN })
    }

    @Test
    fun aStateChangeIsWhatTheNextStartReads() {
        val file = tempFile()
        val store = CollectionStore(file)
        store.note(running(), T0)
        store.note(running().copy(locationOn = false), T0 + 5_000L)
        val loaded = CollectionStore(file)
        assertTrue(
            loaded.spans().any {
                it.state == CollectionHealth.BLOCKED && it.reason == CollectionHealth.LOCATION_OFF
            },
        )
    }

    private fun running() = CollectionSample(
        scanning = true,
        wifiOn = true,
        bleOn = true,
        bleRunning = true,
        locationOn = true,
        locationPermission = true,
    )

    private fun tempFile(): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "fieldwatch-collection-${System.nanoTime()}")
        dir.mkdirs()
        return File(dir, "collection-health.json")
    }

    private companion object {
        const val T0 = 5_000_000L
    }
}
