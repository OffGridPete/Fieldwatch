package app.fieldwatch.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiIeParserTest {
    private fun ie(id: Int, vararg data: Int) =
        WifiIeParser.Ie(id, data.map { it.toByte() }.toByteArray())

    private val wpa2CcmpPsk = ie(
        48,
        0x01, 0x00, // version 1
        0x00, 0x0F, 0xAC, 0x04, // group CCMP
        0x01, 0x00, // 1 pairwise
        0x00, 0x0F, 0xAC, 0x04, // CCMP
        0x01, 0x00, // 1 AKM
        0x00, 0x0F, 0xAC, 0x02, // PSK
    )

    @Test
    fun rsnWpa2PskCcmp() {
        val p = WifiIeParser.parseIes(listOf(wpa2CcmpPsk), "[WPA2-PSK-CCMP][ESS]")
        assertEquals("RSN PSK CCMP (group CCMP)", p.security)
    }

    @Test
    fun rsnWpa3Sae() {
        val ie = ie(
            48,
            0x01, 0x00,
            0x00, 0x0F, 0xAC, 0x04,
            0x01, 0x00,
            0x00, 0x0F, 0xAC, 0x04,
            0x01, 0x00,
            0x00, 0x0F, 0xAC, 0x08, // SAE
        )
        assertEquals("RSN SAE CCMP (group CCMP)", WifiIeParser.parseIes(listOf(ie), "").security)
    }

    @Test
    fun rsnTransitionModeListsBothAkms() {
        val ie = ie(
            48,
            0x01, 0x00,
            0x00, 0x0F, 0xAC, 0x04,
            0x01, 0x00,
            0x00, 0x0F, 0xAC, 0x04,
            0x02, 0x00,
            0x00, 0x0F, 0xAC, 0x02, // PSK
            0x00, 0x0F, 0xAC, 0x08, // SAE
        )
        assertEquals("RSN PSK/SAE CCMP (group CCMP)", WifiIeParser.parseIes(listOf(ie), "").security)
    }

    @Test
    fun wpa1VendorIeSummaryAndOui() {
        val wpa = ie(
            221,
            0x00, 0x50, 0xF2, 0x01, // Microsoft OUI, WPA type
            0x01, 0x00,
            0x00, 0x50, 0xF2, 0x02, // group TKIP
            0x01, 0x00,
            0x00, 0x50, 0xF2, 0x02, // pairwise TKIP
            0x01, 0x00,
            0x00, 0x50, 0xF2, 0x02, // akm
        )
        val p = WifiIeParser.parseIes(listOf(wpa), "")
        assertEquals("WPA TKIP", p.security)
        assertTrue(p.vendorIes.any { it.oui == "00:50:F2" && it.type == 1 })
    }

    @Test
    fun wpsNamesTheMakerAndLeavesTheSerialOutOfTheRecord() {
        val maker = byteArrayOf(0x10, 0x21, 0x00, 0x04, 0x41, 0x53, 0x55, 0x53)
        val serial = byteArrayOf(0x10, 0x42, 0x00, 0x04, 0x39, 0x39, 0x39, 0x39)
        val ie = ie(221, 0x00, 0x50, 0xF2, 0x04, *(maker + serial).map { it.toInt() and 0xFF }.toIntArray())
        val p = WifiIeParser.parseIes(listOf(ie), "")
        assertEquals("ASUS", p.wps!!.maker)
        assertEquals("00:50:F2", p.vendorIes.single().oui)
        assertEquals(4, p.vendorIes.single().type)
        assertFalse(p.wps!!.lines("").any { it.second == "9999" })
    }

    @Test
    fun easyMeshBackhaulBitStaysInTheVendorRecord() {
        val ie = ie(221, 0x50, 0x6F, 0x9A, 0x1B, 0x06, 0x01, 0x40)
        val p = WifiIeParser.parseIes(listOf(ie), "")
        assertEquals("50:6F:9A", p.vendorIes.single().oui)
        assertEquals(0x1B, p.vendorIes.single().type)
        assertEquals("Backhaul", app.fieldwatch.domain.EasyMesh.line(p.vendorIes)!!.second)
    }

    @Test
    fun vendorIeExtractsOuiTypeAndPayload() {
        val p = WifiIeParser.parseIes(
            listOf(ie(221, 0x00, 0x17, 0xF2, 0x0A, 0x01, 0x02)),
            "",
        )
        assertEquals(1, p.vendorIes.size)
        assertEquals("00:17:F2", p.vendorIes[0].oui)
        assertEquals(0x0A, p.vendorIes[0].type)
        assertEquals("0102", p.vendorIes[0].dataHex)
    }

    @Test
    fun ratesDecodeBasicFlagAndHalfMbps() {
        val p = WifiIeParser.parseIes(
            listOf(ie(1, 0x82, 0x84, 0x8B, 0x96, 0x0C, 0x12, 0x18, 0x24)),
            "",
        )
        assertEquals("1* 2* 5.5* 11* 6 9 12 18", p.rates)
    }

    @Test
    fun dsParameterSetsChannel() {
        val p = WifiIeParser.parseIes(listOf(ie(3, 0x06)), "")
        assertEquals(6, p.channelFromDs)
    }

    @Test
    fun capabilitiesFallbackWhenNoSecurityIe() {
        assertEquals(
            "[WPA2-PSK-CCMP][ESS]",
            WifiIeParser.parseIes(emptyList(), "[WPA2-PSK-CCMP][ESS]").security,
        )
        // A truncated RSN body must not shadow the capability string.
        val short = ie(48, 0x01, 0x00, 0x00, 0x0F)
        assertEquals(
            "[WPA2-PSK-CCMP][ESS]",
            WifiIeParser.parseIes(listOf(short), "[WPA2-PSK-CCMP][ESS]").security,
        )
    }

    @Test
    fun frenchPlateKeepsTheLaterElementInOneBeacon() {
        val first = ie(221, 0x6A, 0x5C, 0x35, 0x01, 0x04, 0x04, 0x00, 0x01, 0x00, 0x00)
        val second = ie(221, 0x6A, 0x5C, 0x35, 0x01, 0x04, 0x04, 0x00, 0x02, 0x00, 0x00)
        val wpa = ie(221, 0x00, 0x50, 0xF2, 0x01, 0x11)
        val wpaLater = ie(221, 0x00, 0x50, 0xF2, 0x01, 0x22)
        val p = WifiIeParser.parseIes(listOf(first, wpa, second, wpaLater), "")
        val french = p.vendorIes.filter { it.oui == "6A:5C:35" }
        assertEquals(1, french.size)
        assertEquals("040400020000", french.single().dataHex)
        val wpas = p.vendorIes.filter { it.oui == "00:50:F2" }
        assertEquals(1, wpas.size)
        assertEquals("11", wpas.single().dataHex)
        assertEquals(0, p.vendorIes.indexOf(french.single()))
    }

    @Test
    fun vendorIeKeepsOpenDroneIdSizedPayload() {
        val body = IntArray(30) { it }
        val ie = ie(221, 0xFA, 0x0B, 0xBC, 0x0D, *body)
        val p = WifiIeParser.parseIes(listOf(ie), "")
        assertEquals("FA:0B:BC", p.vendorIes.single().oui)
        assertEquals(0x0D, p.vendorIes.single().type)
        assertEquals(60, p.vendorIes.single().dataHex.length)
    }

    @Test
    fun noIesNoCapabilitiesGivesNullSecurity() {
        assertNull(WifiIeParser.parseIes(emptyList(), null).security)
        assertNull(WifiIeParser.parseIes(emptyList(), "").security)
    }

    @Test
    fun interworkingAcceptsTheFourBodyLengths() {
        val police = WifiIeParser.parseIes(listOf(ie(107, 0x02, 0x02, 0x04)), "").interworking!!
        assertEquals("Business · Police Station", police.lines(false).first { it.first == "Venue" }.second)
        val vehicle = WifiIeParser.parseIes(
            listOf(ie(107, 0x13, 0x0A, 0x01, 0x02, 0x00, 0x00, 0x00, 0x00, 0x01)),
            "",
        ).interworking!!
        assertEquals("02:00:00:00:00:01", vehicle.hessid)
        assertEquals("Free public network", WifiIeParser.parseIes(listOf(ie(107, 0x03)), "").interworking!!.lines(false)[0].second)
        val emergency = WifiIeParser.parseIes(listOf(ie(107, 0x45)), "").interworking!!
        assertEquals("Yes", emergency.lines(false).first { it.first == "Can reach emergency services" }.second)
    }

    @Test
    fun shortInterworkingBodyDoesNotThrowOrWipeARicherOne() {
        assertNull(WifiIeParser.parseIes(listOf(ie(107, 0x02, 0x04)), "").interworking)
        val both = WifiIeParser.parseIes(
            listOf(
                ie(107, 0x13, 0x0A, 0x01, 0x02, 0x00, 0x00, 0x00, 0x00, 0x01),
                ie(107, 0x03),
            ),
            "",
        ).interworking!!
        assertEquals(10, both.venueGroup)
        assertEquals("02:00:00:00:00:01", both.hessid)
        assertFalse(both.internet)
    }

    @Test
    fun loadAndNamedRadiosSurviveTheParse() {
        val load = ie(11, 0x0E, 0x00, 0x80, 0x00, 0x00)
        val profile = ie(
            71,
            4, 0, 12, 0, 0,
            0, 5, 'G'.code, 'u'.code, 'e'.code, 's'.code, 't'.code,
            85, 1, 1,
        )
        val neighbor = ie(
            201,
            0x00, 0x08, 115, 36,
            0x00, 0xAA, 0xBB, 0xCC, 0xDD, 0xEE, 0x22, 0x40,
        )
        val parsed = WifiIeParser.parseIes(
            listOf(neighbor, load, profile),
            "",
            "AA:BB:CC:DD:EE:10",
            "Cafe",
        )
        assertEquals(14, parsed.bssLoad!!.stations)
        assertEquals(50, parsed.bssLoad!!.busyPercent)
        assertEquals(listOf("AA:BB:CC:DD:EE:11", "AA:BB:CC:DD:EE:22"), parsed.apRadios!!.map { it.mac })
        assertEquals("Guest", parsed.apRadios!![0].name)
    }

    @Test
    fun aBeaconWithoutThoseElementsLeavesThemUnset() {
        val parsed = WifiIeParser.parseIes(listOf(ie(3, 0x06)), "")
        assertNull(parsed.bssLoad)
        assertNull(parsed.apRadios)
        val namedNone = WifiIeParser.parseIes(listOf(ie(71, 4)), "", "AA:BB:CC:DD:EE:10", "Cafe")
        assertEquals(emptyList<app.fieldwatch.domain.ApRadio>(), namedNone.apRadios)
        assertNull(WifiIeParser.parseIes(listOf(ie(71, 0)), "").apRadios)
        assertNull(WifiIeParser.parseIes(listOf(ie(11, 1, 2, 3, 4)), "").bssLoad)
    }

    @Test
    fun countryAndCiscoNameKeepTheLastUsableElement() {
        val parsed = WifiIeParser.parseIes(
            listOf(
                ie(7, 'u'.code, 's'.code, ' '.code),
                ie(7, 'x'.code),
                ie(7, 'd'.code, 'e'.code, 'I'.code),
            ),
            "",
        )
        assertEquals("DE", parsed.country)
        assertNull(parsed.interworking)
        assertNull(WifiIeParser.parseIes(listOf(ie(7, 'U'.code)), "").country)
        assertNull(WifiIeParser.parseIes(listOf(ie(7, '1'.code, '2'.code)), "").country)

        fun name(vararg data: Int) = ie(133, *data)
        val lobby = "Lobby".map { it.code }
        val hall = "Hall".map { it.code }
        val named = WifiIeParser.parseIes(
            listOf(name(*lobby.toIntArray()), name(0x01), name(*hall.toIntArray())),
            "",
        )
        assertEquals("Hall", named.ciscoName)
        assertNull(WifiIeParser.parseIes(listOf(name(0x0A)), "").ciscoName)
        assertNull(WifiIeParser.parseIes(listOf(name(0xFF)), "").ciscoName)
        assertNull(WifiIeParser.parseIes(listOf(name(*IntArray(33) { 'A'.code })), "").ciscoName)
        val mac = "00:11:22:33:44:55".map { it.code }
        assertEquals(
            "00:11:22:33:44:55",
            WifiIeParser.parseIes(listOf(name(*mac.toIntArray())), "").ciscoName,
        )
    }

    @Test
    fun channel14IsReadFrom2484() {
        assertEquals(1, WifiRadio.channelOf(2412))
        assertEquals(6, WifiRadio.channelOf(2437))
        assertEquals(13, WifiRadio.channelOf(2472))
        assertEquals(14, WifiRadio.channelOf(2484))
        assertEquals(0, WifiRadio.channelOf(2477))
        assertEquals(36, WifiRadio.channelOf(5180))
        assertEquals(1, WifiRadio.channelOf(5955))
    }
}
