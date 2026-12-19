package app.fieldwatch.domain

import app.fieldwatch.data.BleAdvertStore
import app.fieldwatch.data.ConfigStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Parses the advertisement pcap in this process. Wireshark is not launched.
 */
class BlePcapTest {
    @Test
    fun anOpenSitKeepsEveryCallbackAndDropsTheFileWithTheSit() {
        val dir = tempDir()
        val ring = store(dir) { 10_000L }
        ring.sitStarted("sit-1", 1_000L)
        ring.record(ad(at = 1_100L, bytes = byteArrayOf(0x01), rssi = -40))
        ring.record(ad(at = 1_200L, bytes = byteArrayOf(0x02), rssi = -50))
        ring.record(ad(at = 1_300L, bytes = byteArrayOf(0x02), rssi = -60))
        ring.record(ad(at = 1_400L, mac = MAC, bytes = ByteArray(0), rssi = -70))
        ring.record(ad(at = 1_500L, mac = "  "))
        ring.sitEnded("sit-1")
        assertTrue(ring.sitFileExists("sit-1"))
        val decoded = BleAdvertFile.decodeSit(File(dir, "sits/sit-1.bin").readBytes())!!
        assertEquals(4, decoded.first.size)
        assertFalse(decoded.second)
        val ready = ready(ring.exportSit("sit-1", privacyOn = false))
        val rows = packets(ready.bytes)
        assertEquals(4, rows.size)
        assertEquals(listOf(1_100L, 1_200L, 1_300L, 1_400L), rows.map { it.sec * 1000L + it.usec / 1000L })
        assertEquals(listOf(-40, -50, -60, -70), rows.map { it.rssi })
        assertTrue(rows[0].adv.contentEquals(byteArrayOf(0x01)))
        assertTrue(rows[1].adv.contentEquals(byteArrayOf(0x02)))
        assertTrue(rows[2].adv.contentEquals(byteArrayOf(0x02)))
        assertEquals(0, rows[3].adv.size)
        ring.sitDeleted(listOf("sit-1"))
        assertFalse(ring.sitFileExists("sit-1"))
        assertEquals(BlePcap.EMPTY, refused(ring.exportSit("sit-1", privacyOn = false)))
    }

    @Test
    fun aLegacyFixtureIsLinkType256AndAnExtendedOneKeepsTheSameData() {
        val at = 1_700_000_000_123L
        val legacy = ad(at = at, legacy = true, connectable = true, primaryPhy = 1, addressType = "Public")
        val written = BlePcap.write(listOf(legacy))
        assertEquals(1, written.packets)
        assertFalse(written.truncated)
        val row = packets(written.bytes).single()
        assertEquals(at / 1000L, row.sec)
        assertEquals((at % 1000L) * 1000L, row.usec)
        assertEquals(0, row.channel)
        assertEquals(-67, row.rssi)
        assertEquals(0, row.flags and 0x0400)
        assertEquals(0, row.flags and 0x0800)
        assertEquals(0x0001, row.flags and 0x0001)
        assertEquals(0x0002, row.flags and 0x0002)
        assertEquals(0, row.flags and 0xC000)
        assertEquals(0, row.pdu0 and 0x40)
        assertEquals(0, row.pdu0 and 0x0F)
        assertTrue(row.addr.contentEquals(ON_AIR))
        assertTrue(row.adv.contentEquals(FIXTURE))
        assertEquals(0x004C, company(row.adv))
        assertEquals(0xFEAA, uuid16(row.adv))
        assertEquals(0, row.body[row.body.size - 1].toInt())
        assertEquals(0, row.body[row.body.size - 2].toInt())
        assertEquals(0, row.body[row.body.size - 3].toInt())

        val random = packets(BlePcap.write(listOf(legacy.copy(addressType = "Random"))).bytes).single()
        assertEquals(0x40, random.pdu0 and 0x40)
        val publicLocal = packets(
            BlePcap.write(listOf(legacy.copy(addressType = "Public", localBit = true))).bytes,
        ).single()
        assertEquals(0, publicLocal.pdu0 and 0x40)
        val missing = packets(BlePcap.write(listOf(legacy.copy(addressType = null, localBit = true))).bytes).single()
        assertEquals(0x40, missing.pdu0 and 0x40)
        val missingPublic = packets(
            BlePcap.write(listOf(ad(at = at, mac = PUBLIC, addressType = null))).bytes,
        ).single()
        assertEquals(0, missingPublic.pdu0 and 0x40)
        for (type in listOf("Unknown", "Anonymous", "Type 3")) {
            val followed = packets(
                BlePcap.write(listOf(legacy.copy(addressType = type, localBit = true))).bytes,
            ).single()
            assertEquals(type, 0x40, followed.pdu0 and 0x40)
        }
        val nonconn = packets(BlePcap.write(listOf(legacy.copy(connectable = false))).bytes).single()
        assertEquals(2, nonconn.pdu0 and 0x0F)
        val le2m = packets(BlePcap.write(listOf(legacy.copy(primaryPhy = 2, secondaryPhy = 3))).bytes).single()
        assertEquals(0x4000, le2m.flags and 0xC000)
        val coded = packets(BlePcap.write(listOf(legacy.copy(primaryPhy = 3))).bytes).single()
        assertEquals(0x8000, coded.flags and 0xC000)

        val longBytes = FIXTURE + ByteArray(20) { 0x11 }
        assertTrue(longBytes.size > 31)
        val extended = packets(
            BlePcap.write(
                listOf(legacy.copy(legacy = true, bytes = longBytes, secondaryPhy = 2, connectable = true)),
            ).bytes,
        ).single()
        assertEquals(0x0080, extended.flags and 0x0380)
        assertEquals(0, extended.flags and 0x3000)
        assertEquals(0x4000, extended.flags and 0xC000)
        assertEquals(0x07, extended.pdu0 and 0x0F)
        assertEquals(0x47, extended.body[16].toInt() and 0xFF)
        assertEquals(0x01, extended.body[17].toInt() and 0xFF)
        assertTrue(extended.adv.contentEquals(longBytes))
        assertEquals(0x004C, company(extended.adv))
        assertEquals(0xFEAA, uuid16(extended.adv))

        val aux = packets(
            BlePcap.write(listOf(legacy.copy(legacy = false, connectable = false))).bytes,
        ).single()
        assertEquals(0x0080, aux.flags and 0x0380)
        assertTrue(aux.adv.contentEquals(FIXTURE))
        assertEquals(0x07, aux.body[16].toInt() and 0xFF)

        val fat = ByteArray(300) { 0x22 }
        val saturated = packets(BlePcap.write(listOf(legacy.copy(legacy = false, bytes = fat))).bytes).single()
        assertEquals(255, saturated.body[15].toInt() and 0xFF)
        assertTrue(saturated.adv.contentEquals(fat))
        assertTrue(saturated.body.size < 1024)

        val loud = packets(BlePcap.write(listOf(legacy.copy(rssi = 200))).bytes).single()
        assertEquals(127, loud.rssi)
        val quiet = packets(BlePcap.write(listOf(legacy.copy(rssi = -200))).bytes).single()
        assertEquals(-128, quiet.rssi)
        val skipped = BlePcap.write(listOf(legacy.copy(mac = "AA:BB")))
        assertEquals(0, skipped.packets)
        assertEquals(24, skipped.bytes.size)
    }

    @Test
    fun privacyModeStillWritesTheFullAdvertisement() {
        val dir = tempDir()
        val ring = store(dir) { T }
        ring.sitStarted("sit-1", T - 1_000L)
        ring.record(ad(at = T))
        val openOn = ready(ring.exportSit("sit-1", privacyOn = true))
        val openOff = ready(ring.exportSit("sit-1", privacyOn = false))
        assertTrue(openOn.bytes.contentEquals(openOff.bytes))
        assertEquals(0x004C, company(packets(openOn.bytes).single().adv))
        ring.sitEnded("sit-1")
        val sitOn = ready(ring.exportSit("sit-1", privacyOn = true))
        assertTrue(sitOn.bytes.contentEquals(openOff.bytes))
        val logOn = ready(ring.exportLog(BlePcapWindow.LAST_15, T, privacyOn = true))
        val logOff = ready(ring.exportLog(BlePcapWindow.LAST_15, T, privacyOn = false))
        assertTrue(logOn.bytes.contentEquals(logOff.bytes))
        assertEquals(0xFEAA, uuid16(packets(logOn.bytes).single().adv))
        val direct = BlePcap.write(listOf(ad(at = T)), privacyOn = true)
        val plain = BlePcap.write(listOf(ad(at = T)), privacyOn = false)
        assertTrue(direct.bytes.contentEquals(plain.bytes))
    }

    @Test
    fun anEmptySitRefusesAndWiFiOnlyHidesTheFormat() {
        val dir = tempDir()
        val ring = store(dir) { T }
        ring.sitStarted("sit-empty", T)
        ring.sitEnded("sit-empty")
        val file = File(dir, "sits/sit-empty.bin")
        assertTrue(file.readBytes().contentEquals(byteArrayOf(1, 0)))
        assertEquals(BlePcap.EMPTY, refused(ring.exportSit("sit-empty", privacyOn = false)))
        assertEquals(BlePcap.EMPTY, refused(ring.exportSit("never", privacyOn = true)))
        assertFalse(LogExportKind.forExport(includeSitOnly = true, radios = LogExportRadios.WIFI).contains(LogExportKind.BLE_PCAP))
        assertTrue(LogExportKind.forExport(includeSitOnly = true, radios = LogExportRadios.BOTH).contains(LogExportKind.BLE_PCAP))
        assertTrue(LogExportKind.forExport(includeSitOnly = true, radios = LogExportRadios.BLE).contains(LogExportKind.BLE_PCAP))
        assertTrue(LogExportKind.forExport(includeSitOnly = false, radios = LogExportRadios.BOTH).contains(LogExportKind.BLE_PCAP))
        assertFalse(LogExportKind.forExport(includeSitOnly = false, radios = LogExportRadios.BOTH).contains(LogExportKind.COLLECTION))
        assertEquals(LogExportKind.LOG_CSV, LogExportKind.forRadios(LogExportKind.BLE_PCAP, LogExportRadios.WIFI))
        assertEquals(LogExportKind.BLE_PCAP, LogExportKind.forRadios(LogExportKind.BLE_PCAP, LogExportRadios.BOTH))
        assertEquals(LogExportKind.BLE_PCAP, Automation.format("pcap"))
        assertEquals(LogExportKind.BLE_PCAP, Automation.format("ble-pcap"))
        assertTrue(Automation.allowsLog(LogExportKind.BLE_PCAP))
        assertEquals("pcap", Automation.formatName(LogExportKind.BLE_PCAP))
        assertEquals(
            "fieldwatch-sit-north-20261213-120000.pcap",
            SitExport.suggestedName(LogExportKind.BLE_PCAP, "North", "20261213-120000", "cameras"),
        )
        assertEquals("fieldwatch-log-ble-20261213-120000.pcap", BlePcap.logName("20261213-120000"))
        assertEquals("application/vnd.tcpdump.pcap", SitExport.mime(LogExportKind.BLE_PCAP))
        assertEquals("Fieldwatch sit North (BLE pcap)", SitExport.subject(LogExportKind.BLE_PCAP, "North"))
        assertEquals(
            "This sit has no Bluetooth advertisements.",
            SitExport.emptyHint(LogExportKind.BLE_PCAP, LogExportRadios.BOTH),
        )
        assertNull(GeoExport.formatOf(LogExportKind.BLE_PCAP))
        assertEquals(32L * 1024 * 1024, BlePcap.BYTE_CAP)
        assertEquals(60L * 60 * 1000L, BlePcap.RING_AGE_MS)
        assertEquals(BlePcap.BYTE_CAP, BlePcap.EXPORT_CAP)
        assertEquals(T - DebriefPrompt.WINDOW_MS, BlePcap.windowStart(BlePcapWindow.LAST_15, T, null))
        assertNull(BlePcap.windowStart(BlePcapWindow.SESSION, T, null))
    }

    @Test
    fun theLogWindowKeepsTheRequestedTimeAndSaysWhenTheFileWasCut() {
        val dir = tempDir()
        val ring = store(dir) { T }
        val older = T - 20 * MIN
        val inside = T - 5 * MIN
        ring.record(ad(at = older, bytes = byteArrayOf(0x01)))
        ring.record(ad(at = inside, bytes = byteArrayOf(0x02)))
        val recent = ready(ring.exportLog(BlePcapWindow.LAST_15, T, privacyOn = false))
        assertFalse(recent.ringShort)
        assertFalse(recent.truncated)
        val rows = packets(recent.bytes)
        assertEquals(1, rows.size)
        assertEquals(inside / 1000L, rows[0].sec)
        assertTrue(rows[0].adv.contentEquals(byteArrayOf(0x02)))

        val hourDir = tempDir()
        val hour = store(hourDir) { T }
        val only = T - 10 * MIN
        hour.record(ad(at = only))
        val short = ready(hour.exportLog(BlePcapWindow.LAST_HOUR, T, privacyOn = false))
        assertTrue(short.ringShort)
        assertFalse(short.sitTrimmed)
        assertEquals(1, packets(short.bytes).size)
        assertTrue(BlePcap.notice(short)!!.contains("do not cover"))
        assertEquals(BlePcap.MARK_SHORT, hour.diag().lastExportMarks)

        val gapFolder = tempDir()
        val gap = store(gapFolder) { T }
        gap.record(ad(at = older))
        assertEquals(BlePcap.RING_SHORT, refused(gap.exportLog(BlePcapWindow.LAST_15, T, privacyOn = false)))
        assertFalse(File(gapFolder, "export.txt").exists())
        assertEquals(BlePcap.RING_SHORT, refused(gap.exportLog(BlePcapWindow.SESSION, T, privacyOn = false)))
        val bare = store(tempDir()) { T }
        assertEquals(BlePcap.EMPTY, refused(bare.exportLog(BlePcapWindow.SESSION, T, privacyOn = false)))

        val session = store(tempDir()) { T }
        session.noteSession(T - 30 * MIN)
        session.record(ad(at = T - 40 * MIN, bytes = byteArrayOf(0x01)))
        session.record(ad(at = T - 10 * MIN, bytes = byteArrayOf(0x03)))
        val heard = packets(ready(session.exportLog(BlePcapWindow.SESSION, T, privacyOn = true)).bytes)
        assertEquals(1, heard.size)
        assertTrue(heard[0].adv.contentEquals(byteArrayOf(0x03)))

        val edge = T - DebriefPrompt.WINDOW_MS
        val edged = store(tempDir()) { T }
        edged.record(ad(at = edge, bytes = FIXTURE))
        assertEquals(1, packets(ready(edged.exportLog(BlePcapWindow.LAST_15, T, privacyOn = false)).bytes).size)

        val cutDir = tempDir()
        val cut = store(cutDir) { T }
        cut.record(ad(at = edge, rssi = -40))
        cut.record(ad(at = inside, rssi = -40))
        cut.record(ad(at = inside + 1_000L, rssi = -41))
        val one = BlePcap.write(listOf(ad(at = inside, rssi = -40))).bytes.size
        val two = BlePcap.write(listOf(ad(at = inside, rssi = -40), ad(at = inside + 1_000L, rssi = -41))).bytes.size
        assertTrue(one < two)
        val truncated = ready(cut.exportLog(BlePcapWindow.LAST_15, T, privacyOn = false, limitBytes = one.toLong()))
        assertTrue(truncated.truncated)
        assertFalse(truncated.sitTrimmed)
        assertEquals(1, packets(truncated.bytes).size)
        assertEquals(truncated.bytes.size, one)
        assertTrue(BlePcap.notice(truncated)!!.contains("size limit"))
        assertEquals(BlePcap.MARK_TRUNCATED, cut.diag().lastExportMarks)
    }

    @Test
    fun exportDoesNotChangeTheCatalogOrBookmarks() {
        val bookmarks = listOf(
            WatchTarget(id = "b1", deviceKey = "BLE:$MAC", label = "tag", mine = true),
        )
        val omit = RadioBookmarks.exportOmitKeys(true, bookmarks)
        val fleets = DefaultCatalog.fleets().size
        BlePcap.write(listOf(ad(at = T)), privacyOn = true)
        assertEquals(170, ConfigStore.CATALOG_VERSION)
        assertEquals(fleets, DefaultCatalog.fleets().size)
        assertEquals(omit, RadioBookmarks.exportOmitKeys(true, bookmarks))
        assertEquals(setOf("BLE:$MAC"), omit)
    }

    @Test
    fun theSitCapDropsTheOldestAndSaysTheStartWasLeftOut() {
        val sample = ad(at = T, bytes = byteArrayOf(0x01))
        val size = BleAdvertFile.size(sample).toLong()
        val dir = tempDir()
        val ring = store(dir, sitCapBytes = size * 2) { T }
        ring.sitStarted("sit-1", T - 1_000L)
        ring.record(ad(at = T, bytes = byteArrayOf(0x01)))
        ring.record(ad(at = T + 1, bytes = byteArrayOf(0x02)))
        ring.record(ad(at = T + 2, bytes = byteArrayOf(0x03)))
        assertTrue(ring.diag().openTrimmed)
        assertEquals(2, ring.diag().openCount)
        val ready = ready(ring.exportSit("sit-1", privacyOn = false))
        assertTrue(ready.sitTrimmed)
        val rows = packets(ready.bytes)
        assertEquals(2, rows.size)
        assertTrue(rows[0].adv.contentEquals(byteArrayOf(0x02)))
        assertTrue(rows[1].adv.contentEquals(byteArrayOf(0x03)))
        assertTrue(BlePcap.notice(ready)!!.contains("left out"))
        assertEquals(BlePcap.MARK_TRIMMED, ring.diag().lastExportMarks)

        val empty = ad(at = T, bytes = ByteArray(0))
        val emptySize = BleAdvertFile.size(empty).toLong()
        val kept = store(tempDir(), sitCapBytes = emptySize) { T }
        kept.sitStarted("sit-2", T)
        kept.record(empty)
        assertEquals(1, kept.diag().openCount)

        val dropped = store(tempDir(), sitCapBytes = emptySize - 1) { T }
        dropped.sitStarted("sit-3", T)
        dropped.record(empty)
        assertEquals(0, dropped.diag().openCount)
        assertTrue(dropped.diag().openTrimmed)
        assertEquals(BlePcap.EMPTY, refused(dropped.exportSit("sit-3", privacyOn = false)))

        val capFolder = tempDir()
        val capped = store(capFolder) { T }
        capped.sitStarted("sit-4", T)
        capped.record(ad(at = T, bytes = ByteArray(600) { 9 }))
        capped.sitEnded("sit-4")
        val stored = BleAdvertFile.decodeSit(File(capFolder, "sits/sit-4.bin").readBytes())!!.first.single()
        assertEquals(BlePcap.MAX_AD_BYTES, stored.bytes.size)
        assertEquals(9, stored.bytes[0].toInt())
    }

    @Test
    fun theFileCodecRoundTripsAndDropsATornTail() {
        val sample = ad(at = T, rssi = -67, addressType = "Random", connectable = false, legacy = false, primaryPhy = 2, secondaryPhy = 3)
        val encoded = BleAdvertFile.encode(sample)
        assertEquals(BleAdvertFile.size(sample), encoded.size)
        val back = BleAdvertFile.decodeAll(encoded).single()
        assertEquals(sample.at, back.at)
        assertEquals(-67, back.rssi)
        assertEquals("Random", back.addressType)
        assertFalse(back.connectable)
        assertFalse(back.legacy)
        assertEquals(2, back.primaryPhy)
        assertEquals(3, back.secondaryPhy)
        assertTrue(back.localBit)
        assertTrue(back.bytes.contentEquals(sample.bytes))
        assertEquals(1, BleAdvertFile.decodeAll(encoded + byteArrayOf(0x01, 0x02, 0x03)).size)
        assertNull(BleAdvertFile.decodeSit(byteArrayOf(2, 0)))
        assertNull(BleAdvertFile.decodeSit(byteArrayOf(1)))
        val sit = BleAdvertFile.encodeSit(listOf(sample), trimmed = true)
        val decoded = BleAdvertFile.decodeSit(sit)!!
        assertTrue(decoded.second)
        assertEquals(-67, decoded.first.single().rssi)
    }

    @Test
    fun theRingKeepsAnAdvertisementOnTheAgeBoundary() {
        val ring = store(tempDir()) { T }
        val cutoff = T - BlePcap.RING_AGE_MS
        ring.record(ad(at = cutoff - 1, bytes = byteArrayOf(0x01)))
        ring.record(ad(at = cutoff, bytes = byteArrayOf(0x02)))
        assertEquals(1, ring.diag().ringCount)
        assertEquals(cutoff, ring.diag().oldestAt)
    }

    @Test
    fun aLongSitSurvivesTheRingAgeAndACompactDoesNotRestoreDrops() {
        val dir = tempDir()
        val clock = longArrayOf(T)
        val ring = store(dir) { clock[0] }
        val oldAt = T - 100 * MIN
        val start = T - 90 * MIN
        val keptAt = T - 80 * MIN
        clock[0] = T - 50 * MIN
        ring.record(ad(at = oldAt, bytes = byteArrayOf(0x01)))
        clock[0] = T
        ring.sitStarted("sit-1", start)
        ring.record(ad(at = keptAt, bytes = byteArrayOf(0x02)))
        ring.flush()
        val onDisk = BleAdvertFile.decodeAll(File(dir, "ring.bin").readBytes())
        assertEquals(listOf(oldAt, keptAt), onDisk.map { it.at })
        val again = store(dir) { T }
        again.load("sit-1", start)
        assertEquals(0, again.diag().ringCount)
        assertEquals(1, again.diag().openCount)
        val kept = packets(ready(again.exportSit("sit-1", privacyOn = false)).bytes).single()
        assertEquals(keptAt / 1000L, kept.sec)
        assertTrue(kept.adv.contentEquals(byteArrayOf(0x02)))

        val sample = ad(at = T, bytes = byteArrayOf(0x01))
        val size = BleAdvertFile.size(sample).toLong()
        val compactDir = tempDir()
        val compact = store(compactDir, ringCapBytes = size * 2) { T }
        compact.record(ad(at = T, bytes = byteArrayOf(0x01)))
        compact.record(ad(at = T + 1, bytes = byteArrayOf(0x02)))
        compact.record(ad(at = T + 2, bytes = byteArrayOf(0x03)))
        compact.compactNow()
        val raw = File(compactDir, "ring.bin").readBytes()
        assertEquals(listOf(T + 1, T + 2), BleAdvertFile.decodeAll(raw).map { it.at })
        assertEquals(size * 2, raw.size.toLong())
        val reloaded = store(compactDir, ringCapBytes = size * 2) { T }
        reloaded.load(null, null)
        assertEquals(2, reloaded.diag().ringCount)
        assertEquals(T + 1, reloaded.diag().oldestAt)
    }

    @Test
    fun diagnosticsNameTheRingTheOpenSitAndTheLimits() {
        val now = 10_000_000L
        val rows = BlePcap.diagRows(
            BlePcap.Diag(ringCount = 12, ringBytes = 48L * 1024, oldestAt = now - 3 * MIN),
            sdk = 34,
            now = now,
        )
        assertEquals("12 · 48 KB · 3 min ago", rows.rows[0].second)
        assertEquals("No open sit", rows.rows[1].second)
        assertEquals("No file yet", rows.rows[2].second)
        assertEquals(6, rows.notes.size)
        assertTrue(rows.notes[0].contains("not every packet"))
        assertTrue(rows.notes.any { it.contains("local bit") })
        val newer = BlePcap.diagRows(BlePcap.Diag(), sdk = 35, now = now)
        assertEquals(5, newer.notes.size)
        assertTrue(newer.notes.none { it.contains("local bit") })
        val small = BlePcap.diagRows(
            BlePcap.Diag(ringCount = 1, ringBytes = 12, oldestAt = now - 3_000L),
            sdk = 35,
            now = now,
        )
        assertEquals("1 · 12 B · 3s ago", small.rows[0].second)
        val open = BlePcap.diagRows(
            BlePcap.Diag(open = true, openCount = 2, openBytes = 100, openTrimmed = true),
            sdk = 35,
            now = now,
        )
        assertTrue(open.rows[1].second.contains("left out"))
        val last = BlePcap.diagRows(
            BlePcap.Diag(
                lastExportAt = now - 5_000L,
                lastExportMarks = BlePcap.MARK_TRUNCATED or BlePcap.MARK_SHORT,
            ),
            sdk = 35,
            now = now,
        )
        assertTrue(last.rows[2].second.contains("size limit"))
        assertTrue(last.rows[2].second.contains("do not cover"))
    }

    private fun ad(
        at: Long,
        mac: String = MAC,
        rssi: Int = -67,
        connectable: Boolean = true,
        legacy: Boolean = true,
        primaryPhy: Int = 1,
        secondaryPhy: Int = 0,
        addressType: String? = null,
        bytes: ByteArray = FIXTURE,
    ): BleAdvert = BleAdvert(
        at = at,
        mac = mac,
        rssi = rssi,
        connectable = connectable,
        legacy = legacy,
        primaryPhy = primaryPhy,
        secondaryPhy = secondaryPhy,
        addressType = addressType,
        localBit = BlePcap.localBit(mac),
        bytes = bytes,
    )

    private fun store(
        dir: File,
        ringCapBytes: Long = BlePcap.BYTE_CAP,
        ringAgeMs: Long = BlePcap.RING_AGE_MS,
        sitCapBytes: Long = BlePcap.BYTE_CAP,
        clock: () -> Long = { T },
    ): BleAdvertStore = BleAdvertStore(
        dir = dir,
        now = clock,
        ringCapBytes = ringCapBytes,
        ringAgeMs = ringAgeMs,
        sitCapBytes = sitCapBytes,
        inlineCompact = true,
    )

    private fun ready(outcome: BlePcapOutcome): BlePcapOutcome.Ready {
        assertTrue(outcome.javaClass.simpleName, outcome is BlePcapOutcome.Ready)
        return outcome as BlePcapOutcome.Ready
    }

    private fun refused(outcome: BlePcapOutcome): String {
        assertTrue(outcome.javaClass.simpleName, outcome is BlePcapOutcome.Refused)
        return (outcome as BlePcapOutcome.Refused).why
    }

    private fun packets(pcap: ByteArray): List<Packet> {
        assertHeader(pcap)
        val out = ArrayList<Packet>()
        var i = 24
        while (i < pcap.size) {
            assertTrue(i + 16 <= pcap.size)
            val sec = u32(pcap, i)
            val usec = u32(pcap, i + 4)
            val incl = u32(pcap, i + 8).toInt()
            val orig = u32(pcap, i + 12).toInt()
            assertEquals(incl, orig)
            assertTrue(incl > 0)
            assertTrue(i + 16 + incl <= pcap.size)
            out += Packet(sec, usec, pcap.copyOfRange(i + 16, i + 16 + incl))
            i += 16 + incl
        }
        assertEquals(pcap.size, i)
        return out
    }

    private fun assertHeader(pcap: ByteArray) {
        assertTrue(pcap.size >= 24)
        val expect = byteArrayOf(
            0xD4.toByte(), 0xC3.toByte(), 0xB2.toByte(), 0xA1.toByte(),
            0x02, 0x00, 0x04, 0x00,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0x00, 0x04, 0x00, 0x00,
            0x00, 0x01, 0x00, 0x00,
        )
        assertTrue(pcap.copyOfRange(0, 24).contentEquals(expect))
    }

    private fun u32(raw: ByteArray, i: Int): Long =
        (raw[i].toLong() and 0xFF) or
            ((raw[i + 1].toLong() and 0xFF) shl 8) or
            ((raw[i + 2].toLong() and 0xFF) shl 16) or
            ((raw[i + 3].toLong() and 0xFF) shl 24)

    private fun tlvs(adv: ByteArray): List<Pair<Int, ByteArray>> {
        val out = ArrayList<Pair<Int, ByteArray>>()
        var i = 0
        while (i < adv.size) {
            val len = adv[i].toInt() and 0xFF
            if (len == 0 || i + 1 + len > adv.size) break
            val type = adv[i + 1].toInt() and 0xFF
            out += type to adv.copyOfRange(i + 2, i + 1 + len)
            i += 1 + len
        }
        return out
    }

    private fun company(adv: ByteArray): Int? {
        for ((type, data) in tlvs(adv)) {
            if (type == 0xFF && data.size >= 2) {
                return (data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)
            }
        }
        return null
    }

    private fun uuid16(adv: ByteArray): Int? {
        for ((type, data) in tlvs(adv)) {
            if (type == 0x03 && data.size >= 2) {
                return (data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)
            }
        }
        return null
    }

    private class Packet(val sec: Long, val usec: Long, val body: ByteArray) {
        val channel: Int get() = body[0].toInt() and 0xFF
        val rssi: Int get() = body[1].toInt()
        val flags: Int get() = (body[8].toInt() and 0xFF) or ((body[9].toInt() and 0xFF) shl 8)
        val pdu0: Int get() = body[14].toInt() and 0xFF
        val extended: Boolean get() = flags and 0x0080 != 0
        val adv: ByteArray
            get() {
                val start = if (extended) 24 else 22
                return body.copyOfRange(start, body.size - 3)
            }
        val addr: ByteArray
            get() {
                val start = if (extended) 18 else 16
                return body.copyOfRange(start, start + 6)
            }
    }

    private fun tempDir(): File = File("build/tmp/ble-pcap-${System.nanoTime()}").apply { mkdirs() }

    private companion object {
        const val T = 1_700_000_000_000L
        const val MIN = 60_000L
        const val MAC = "AA:BB:CC:DD:EE:FF"
        const val PUBLIC = "00:11:22:33:44:55"
        val FIXTURE = byteArrayOf(
            0x02, 0x01, 0x06,
            0x03, 0x03, 0xAA.toByte(), 0xFE.toByte(),
            0x05, 0xFF.toByte(), 0x4C, 0x00, 0x01, 0x02,
        )
        val ON_AIR = byteArrayOf(
            0xFF.toByte(), 0xEE.toByte(), 0xDD.toByte(), 0xCC.toByte(), 0xBB.toByte(), 0xAA.toByte(),
        )
    }
}
