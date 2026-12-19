package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressLinkTest {
    @Test
    fun sameAdvertisementNamesTheEarlierAddressAfterItStaysQuiet() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", payload(1), -61, 2_000)
        assertTrue(link.snapshot().isEmpty())
        link.settle(2_000 + AddressLink.SETTLE_MS)
        val note = link.snapshot().getValue("new").single()
        assertEquals("old", note.otherKey)
        assertEquals("AA:BB:CC:DD:EE:01", note.otherMac)
        assertEquals(AddressLink.Reason.EARLIER, note.reason)
        assertTrue(link.snapshot()["old"].isNullOrEmpty())
    }

    @Test
    fun flagsAndTransmitPowerDoNotSplitAMatch() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1, tx = 0), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", payload(1, tx = 8), -60, 2_000)
        link.settle(32_000)
        assertEquals(AddressLink.Reason.EARLIER, link.snapshot().getValue("new").single().reason)
    }

    @Test
    fun aShortAdvertisementDoesNotLink() {
        val link = AddressLink()
        val flags = record(0x01, 0x06)
        link.hear("old", "AA:BB:CC:DD:EE:01", flags, -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", flags, -60, 2_000)
        link.settle(40_000)
        assertTrue(link.snapshot().isEmpty())
    }

    @Test
    fun aGapLongerThanFifteenSecondsDoesNotLink() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", payload(1), -60, 1_000 + 16_000)
        link.settle(1_000 + 16_000 + AddressLink.SETTLE_MS)
        assertTrue(link.snapshot().isEmpty())
    }

    @Test
    fun theOldAddressComingBackDropsTheLink() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", payload(1), -60, 2_000)
        link.settle(32_000)
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 33_000)
        assertTrue(link.snapshot()["new"].isNullOrEmpty())
    }

    @Test
    fun twoSimilarSignalsStayUnlinked() {
        val link = AddressLink()
        link.hear("a", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("b", "AA:BB:CC:DD:EE:02", payload(1), -62, 1_100)
        link.hear("new", "AA:BB:CC:DD:EE:03", payload(1), -61, 2_000)
        link.settle(40_000)
        assertTrue(link.snapshot().isEmpty())
    }

    @Test
    fun theCloserSignalLinksWhenItIsClearlyNearer() {
        val link = AddressLink()
        link.hear("near", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("far", "AA:BB:CC:DD:EE:02", payload(1), -80, 1_100)
        link.hear("new", "AA:BB:CC:DD:EE:03", payload(1), -61, 2_000)
        link.settle(40_000)
        val note = link.snapshot().getValue("new").single()
        assertEquals("near", note.otherKey)
        assertEquals(AddressLink.Reason.SIGNAL, note.reason)
    }

    @Test
    fun findMyIgnoresTheKeyAndRefusesTwoThatChangeTogether() {
        val link = AddressLink()
        link.hear("a", "AA:BB:CC:DD:EE:01", findMy(1), -60, 1_000)
        link.hear("b", "AA:BB:CC:DD:EE:02", findMy(2), -61, 1_200)
        link.hear("new", "AA:BB:CC:DD:EE:03", findMy(3), -60, 2_000)
        link.settle(40_000)
        assertTrue(link.snapshot().isEmpty())
    }

    @Test
    fun oneFindMyDeviceLinksAcrossTheKeyChange() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", findMy(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", findMy(9), -60, 2_000)
        link.settle(40_000)
        assertEquals("old", link.snapshot().getValue("new").single().otherKey)
    }

    @Test
    fun handoffCounterContinuesFromTheQuietAddress() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", handoff(10), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", handoff(12), -60, 2_000)
        link.settle(2_000 + AddressLink.CONCURRENT_HOLD_MS)
        val note = link.snapshot().getValue("new").single()
        assertEquals("old", note.otherKey)
        assertEquals(AddressLink.Reason.HANDOFF, note.reason)
    }

    @Test
    fun aCounterMoreThanFourAheadDoesNotLink() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", handoff(10), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", handoff(15), -60, 2_000)
        link.settle(20_000)
        assertTrue(link.snapshot().isEmpty())
    }

    @Test
    fun aLaterHandoffContinuesFromTheLatestAddress() {
        val link = AddressLink()
        link.hear("a", "AA:BB:CC:DD:EE:01", handoff(10), -60, 1_000)
        link.hear("b", "AA:BB:CC:DD:EE:02", handoff(11), -60, 1_100)
        link.hear("new", "AA:BB:CC:DD:EE:03", handoff(13), -60, 2_000)
        link.settle(20_000)
        assertEquals("a", link.snapshot().getValue("b").single().otherKey)
        assertEquals(AddressLink.Reason.HANDOFF, link.snapshot().getValue("b").single().reason)
        assertEquals("b", link.snapshot().getValue("new").single().otherKey)
        assertEquals(AddressLink.Reason.HANDOFF, link.snapshot().getValue("new").single().reason)
    }

    @Test
    fun theSameHandoffCounterOnTwoLiveAddressesLinksBoth() {
        val link = AddressLink()
        link.hear("a", "AA:BB:CC:DD:EE:01", handoff(40), -60, 1_000)
        link.hear("b", "AA:BB:CC:DD:EE:02", handoff(40), -62, 1_200)
        link.hear("a", "AA:BB:CC:DD:EE:01", handoff(40), -60, 7_000)
        link.hear("b", "AA:BB:CC:DD:EE:02", handoff(40), -62, 7_100)
        link.settle(7_100)
        assertEquals(AddressLink.Reason.SAME_HANDOFF, link.snapshot().getValue("a").single().reason)
        assertEquals("a", link.snapshot().getValue("b").single().otherKey)
    }

    @Test
    fun aRotatingSetLinksAfterTheNextRotationEnds() {
        val link = AddressLink()
        hearSet(link, "a", 1, 0L, 10_000L)
        hearSet(link, "b", 2, 10_400L, 20_000L)
        link.settle(12_000)
        assertTrue(link.snapshot().isEmpty())
        link.settle(21_000)
        val note = link.snapshot().getValue("b1").first()
        assertEquals(AddressLink.Reason.ROTATED, note.reason)
        assertTrue(link.snapshot().getValue("a1").any { it.reason == AddressLink.Reason.ROTATED })
    }

    @Test
    fun theFirstRotationIsNotEnoughWhenTheNewSetKeepsAdvertising() {
        val link = AddressLink()
        hearSet(link, "a", 1, 0L, 10_000L)
        hearSet(link, "b", 2, 10_400L, 30_000L)
        link.settle(12_000)
        assertTrue(link.snapshot().isEmpty())
    }

    @Test
    fun aUniqueAdvertisementIsAReportAndNotAClockCarry() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", payload(1), -61, 2_000)
        link.settle(32_000)
        val settled = link.takeSettled().single()
        assertEquals("new", settled.key)
        assertEquals("old", settled.otherKey)
        assertEquals(AddressLink.Reason.EARLIER, settled.reason)
        assertTrue(settled.report)
        assertFalse(settled.carry)
        assertTrue(link.takeSettled().isEmpty())
    }

    @Test
    fun oneFindMyDeviceCarriesTheClockAndStaysOffTheReport() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", findMy(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", findMy(9), -60, 2_000)
        link.settle(40_000)
        val settled = link.takeSettled().single()
        assertEquals("new", settled.key)
        assertEquals("AA:BB:CC:DD:EE:01", settled.otherMac)
        assertTrue(settled.carry)
        assertFalse(settled.report)
        assertEquals("old", link.snapshot().getValue("new").single().otherKey)
    }

    @Test
    fun aSecondFindMyBlocksTheCarryAndLeavesTheLine() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", findMy(1), -60, 1_000)
        link.hear("other", "AA:BB:CC:DD:EE:09", findMyStatus(0x00, 2), -70, 1_100)
        link.hear("new", "AA:BB:CC:DD:EE:02", findMy(9), -60, 2_000)
        link.settle(40_000)
        assertEquals("old", link.snapshot().getValue("new").single().otherKey)
        assertTrue(link.takeSettled().isEmpty())
    }

    @Test
    fun aCloserSignalIsNeitherAReportNorACarry() {
        val link = AddressLink()
        link.hear("near", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("far", "AA:BB:CC:DD:EE:02", payload(1), -80, 1_100)
        link.hear("new", "AA:BB:CC:DD:EE:03", payload(1), -61, 2_000)
        link.settle(40_000)
        assertEquals(AddressLink.Reason.SIGNAL, link.snapshot().getValue("new").single().reason)
        assertTrue(link.takeSettled().isEmpty())
    }

    @Test
    fun aHandoffIsAReportAndNotACarry() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", handoff(10), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", handoff(12), -60, 2_000)
        link.settle(2_000 + AddressLink.CONCURRENT_HOLD_MS)
        val settled = link.takeSettled().single()
        assertEquals(AddressLink.Reason.HANDOFF, settled.reason)
        assertTrue(settled.report)
        assertFalse(settled.carry)
    }

    @Test
    fun theOldAddressComingBackBeforeTheTakeDropsTheReport() {
        val link = AddressLink()
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 1_000)
        link.hear("new", "AA:BB:CC:DD:EE:02", payload(1), -60, 2_000)
        link.settle(32_000)
        link.hear("old", "AA:BB:CC:DD:EE:01", payload(1), -60, 33_000)
        assertTrue(link.takeSettled().isEmpty())
    }

    @Test
    fun primaryPrefersTheEarlierAddress() {
        val earlier = AddressLink.Note("old", "AA:BB:CC:DD:EE:01", AddressLink.Reason.EARLIER)
        val rotated = AddressLink.Note("other", "AA:BB:CC:DD:EE:09", AddressLink.Reason.ROTATED)
        assertEquals(earlier, AddressLink.primary(listOf(rotated, earlier)))
        assertNull(AddressLink.primary(emptyList()))
    }

    private fun hearSet(link: AddressLink, prefix: String, mark: Int, from: Long, until: Long) {
        var t = from
        while (t <= until) {
            link.hear("${prefix}1", "AA:BB:CC:DD:E${prefix}:01", shaped(mark, 1), -60, t)
            link.hear("${prefix}2", "AA:BB:CC:DD:E${prefix}:02", shaped(mark, 2), -61, t)
            t += 1_000
        }
    }

    private fun payload(mark: Int, tx: Int = 0): ByteArray =
        record(0x01, 0x06) + record(0x0A, tx) + record(0xFF, 0x11, 0x22, mark, 0x10, 0x20, 0x30, 0x40, 0x50)

    private fun findMy(key: Int): ByteArray = findMyStatus(0x01, key)

    private fun findMyStatus(status: Int, key: Int): ByteArray {
        val body = IntArray(22) { key + it }
        return record(0xFF, 0x4C, 0x00, 0x12, 0x17, status, *body)
    }

    private fun handoff(seq: Int): ByteArray =
        record(0xFF, 0x4C, 0x00, 0x0C, 0x08, 0x01, seq and 0xFF, (seq shr 8) and 0xFF, 0xAA, 0xBB, 0xCC, 0xDD, 0xEE)

    /** Same company and length, different bytes, so the shape matches and the payload does not. */
    private fun shaped(mark: Int, who: Int): ByteArray =
        record(0xFF, 0x11, 0x22, mark, who, 0x30, 0x40, 0x50, 0x60)

    private fun record(vararg bytes: Int): ByteArray {
        val out = ByteArray(bytes.size + 1)
        out[0] = bytes.size.toByte()
        for (i in bytes.indices) out[i + 1] = bytes[i].toByte()
        return out
    }
}
