package app.fieldwatch.data

import app.fieldwatch.domain.TrackerPassLine
import java.nio.file.Files
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerPassFileTest {
    @Test
    fun theFileKeepsTheHeaderAndDropsTheOldestLines() {
        val dir = Files.createTempDirectory("tracker-pass").toFile()
        val path = dir.resolve(TrackerPassFile.NAME)
        val log = TrackerPassFile(path, capBytes = 500)
        repeat(40) { i ->
            log.append(
                TrackerPassLine.format(
                    at = 1_700_000_000_000L + i * 1_000L,
                    mac = "00:11:22:33:44:55",
                    rssi = -70,
                    mps = 20.0,
                    deg = 90.0,
                    lat = 38.0,
                    lon = -77.0,
                    hidePlace = false,
                ),
            )
        }
        val text = path.readText()
        assertTrue(text.startsWith(TrackerPassLine.HEADER))
        assertTrue(text.lines().count { it.startsWith("2023-") } < 40)
        assertTrue(log.bytes.value <= 500)
        dir.deleteRecursively()
    }
}
