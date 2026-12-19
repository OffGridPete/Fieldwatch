package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SignatureFieldDecoderTest {
    @Test
    fun ruuviRawV2TemperatureHumidity() {
        // Data Format 5 after company ID 0x0499. Example from Ruuvi docs.
        val payload = "0512FC5394C37C0004FFFC040CAC364200CDCBB8334C884F"
        val fleet = Fleet(
            id = "fleet-ruuvi",
            name = "Ruuvi",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                companyId = 0x0499,
                fields = listOf(
                    DecodeField(
                        id = "format",
                        label = "Format",
                        offset = 0,
                        type = DecodeType.U8,
                        gate = DecodeWhen(offset = 0, op = DecodeWhenOp.EQ, valueHex = "05"),
                    ),
                    DecodeField(
                        id = "temperature",
                        label = "Temperature",
                        offset = 1,
                        type = DecodeType.I16,
                        endian = DecodeEndian.BE,
                        scale = 0.005,
                        unit = "°C",
                    ),
                    DecodeField(
                        id = "humidity",
                        label = "Humidity",
                        offset = 3,
                        type = DecodeType.U16,
                        endian = DecodeEndian.BE,
                        scale = 0.0025,
                        unit = "%",
                    ),
                ),
            ),
        )
        val device = ble(0x0499, payload, fleet.id)
        val rows = SignatureFieldDecoder.decodeSighting(device, listOf(fleet))
        assertEquals("Format", "5", rows.first { it.id == "format" }.display)
        assertEquals("Temperature", "24.3 °C", rows.first { it.id == "temperature" }.display)
        assertEquals("Humidity", "53.49 %", rows.first { it.id == "humidity" }.display)
    }

    @Test
    fun scaleThenOffsetAdd() {
        val fleet = Fleet(
            id = "f",
            name = "P",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(
                    DecodeField(
                        id = "pressure",
                        label = "Pressure",
                        offset = 0,
                        type = DecodeType.U16,
                        endian = DecodeEndian.BE,
                        scale = 1.0,
                        offsetAdd = 50000.0,
                        unit = "Pa",
                    ),
                ),
            ),
        )
        val device = ble(1, "C37C", fleet.id)
        val rows = SignatureFieldDecoder.decodeSighting(device, listOf(fleet))
        // 0xC37C = 50044; + 50000 = 100044
        assertEquals("100044 Pa", rows.single().display)
    }

    @Test
    fun whenMismatchSkipsField() {
        val fleet = Fleet(
            id = "f",
            name = "P",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(
                    DecodeField(
                        id = "temp",
                        label = "Temperature",
                        offset = 1,
                        type = DecodeType.U8,
                        gate = DecodeWhen(offset = 0, op = DecodeWhenOp.EQ, valueHex = "05"),
                    ),
                ),
            ),
        )
        val device = ble(1, "0312", fleet.id)
        assertTrue(SignatureFieldDecoder.decodeSighting(device, listOf(fleet)).isEmpty())
    }

    @Test
    fun shortPayloadSkipsWithoutThrowing() {
        val fleet = Fleet(
            id = "f",
            name = "P",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(
                    DecodeField(id = "wide", label = "Wide", offset = 0, type = DecodeType.U32),
                ),
            ),
        )
        val device = ble(1, "01", fleet.id)
        assertTrue(SignatureFieldDecoder.decodeSighting(device, listOf(fleet)).isEmpty())
    }

    @Test
    fun serviceDataUuidMatch() {
        val fleet = Fleet(
            id = "f",
            name = "S",
            decode = FleetDecode(
                source = DecodeSource.SERVICE_DATA,
                serviceUuid = "FEAA",
                fields = listOf(
                    DecodeField(id = "frame", label = "Frame", offset = 0, type = DecodeType.U8),
                ),
            ),
        )
        val device = Sighting(
            key = "BLE:AA:BB:CC:DD:EE:01",
            kind = RadioKind.BLE,
            mac = "AA:BB:CC:DD:EE:01",
            name = "",
            rssi = -50,
            rssiMin = -50,
            rssiMax = -50,
            channel = 0,
            frequencyMhz = 2402,
            vendor = null,
            randomized = true,
            hiddenSsid = false,
            serviceUuids = listOf("FEAA"),
            manufacturerId = null,
            manufacturerDataHex = "",
            rawHex = "",
            extras = "",
            firstSeen = 1L,
            lastSeen = 1L,
            hitCount = 1,
            fleetIds = setOf(fleet.id),
            rssiHistory = emptyList(),
            presence = emptyList(),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FEAA", "20AB"))),
        )
        val rows = SignatureFieldDecoder.decodeSighting(device, listOf(fleet))
        assertEquals("32", rows.single().display)
    }

    @Test
    fun wifiIsIgnored() {
        val fleet = Fleet(
            id = "f",
            name = "P",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(DecodeField(id = "x", label = "X", offset = 0, type = DecodeType.U8)),
            ),
        )
        val ap = ble(1, "01", fleet.id).copy(kind = RadioKind.WIFI)
        assertTrue(SignatureFieldDecoder.decodeSighting(ap, listOf(fleet)).isEmpty())
    }

    @Test
    fun packRoundTripKeepsIncludeCompanyId() {
        val fleet = Fleet(
            id = "fleet-sytpms",
            name = "SYTPMS",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                includeCompanyId = true,
                fields = listOf(DecodeField(id = "temp", label = "Temperature", offset = 2, type = DecodeType.U8)),
            ),
        )
        val json = SignatureExchange.encode(SignatureExchange.pack(listOf(fleet), 0, "test", "now"))
        val parsed = SignatureExchange.parse(json).fleets.single()
        assertTrue(parsed.decode!!.includeCompanyId)
    }

    @Test
    fun packRoundTripKeepsDecode() {
        val fleet = Fleet(
            id = "fleet-ruuvi",
            name = "Ruuvi",
            rules = listOf(MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0499)),
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                companyId = 0x0499,
                fields = listOf(
                    DecodeField(id = "temperature", label = "Temperature", offset = 1, type = DecodeType.I16, endian = DecodeEndian.BE, scale = 0.005, unit = "°C"),
                ),
            ),
        )
        val json = SignatureExchange.encode(SignatureExchange.pack(listOf(fleet), 0, "test", "now"))
        val parsed = SignatureExchange.parse(json).fleets.single()
        assertEquals("temperature", parsed.decode!!.fields.single().id)
        assertEquals(DecodeEndian.BE, parsed.decode!!.fields.single().endian)
        assertEquals(0.005, parsed.decode!!.fields.single().scale)
    }

    @Test
    fun importBackupAppliesIncomingDecodeOnSameId() {
        val stock = Fleet(
            id = "fleet-fitbit",
            name = "Fitbit",
            rules = listOf(MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x018E)),
        )
        val backup = stock.copy(
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                companyId = 0x018E,
                fields = listOf(DecodeField(id = "status", label = "Status", offset = 0, type = DecodeType.U8)),
            ),
        )
        val (_, result) = SignatureExchange.merge(listOf(stock), listOf(backup))
        assertEquals(1, result.merged)
        val merged = SignatureExchange.merge(listOf(stock), listOf(backup)).first.single()
        assertEquals("status", merged.decode!!.fields.single().id)
    }

    @Test
    fun wifiOnlySignatureHasNoDecodeEditor() {
        val ap = Fleet(
            id = "fleet-unifi",
            name = "UniFi AP",
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "UniFi", radio = RadioKind.WIFI)),
        )
        assertTrue(!ap.canHaveBleDecode())
        val ble = Fleet(
            id = "fleet-fitbit",
            name = "Fitbit",
            rules = listOf(MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x018E)),
        )
        assertTrue(ble.canHaveBleDecode())
    }

    @Test
    fun normalizeEnumKeysTreatHexAndDecimalAsSame() {
        assertEquals("5", normalizeEnumKey("0x05"))
        assertEquals("5", normalizeEnumKey("05"))
        assertEquals("5", normalizeEnumKey("5"))
        assertEquals("10", normalizeEnumKey("10"))
        val labels = normalizeEnumLabels(mapOf("0x02" to "Active", "1" to "Idle"))
        assertEquals("Active", labels!!["2"])
        assertEquals("Idle", labels["1"])
    }

    @Test
    fun normalizedWhenKeepsEvenHex() {
        val gate = normalizeGate(DecodeWhen(offset = 0, op = DecodeWhenOp.EQ, valueHex = "0x5"))
        assertEquals("05", gate!!.valueHex)
        assertEquals(1, gate.length)
    }

    @Test
    fun normalizedWhenTwoByteHexSetsLength() {
        val gate = normalizeGate(DecodeWhen(offset = 10, op = DecodeWhenOp.EQ, valueHex = "544E"))
        assertEquals("544E", gate!!.valueHex)
        assertEquals(2, gate.length)
        assertEquals(10, gate.offset)
    }

    @Test
    fun enumMapsRawValue() {
        val fleet = Fleet(
            id = "f",
            name = "P",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(
                    DecodeField(
                        id = "mode",
                        label = "Mode",
                        offset = 0,
                        type = DecodeType.U8,
                        enumLabels = mapOf("1" to "idle", "2" to "active"),
                    ),
                ),
            ),
        )
        val device = ble(1, "02", fleet.id)
        assertEquals("active", SignatureFieldDecoder.decodeSighting(device, listOf(fleet)).single().display)
    }

    @Test
    fun catalogRuuviRawV2() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-ruuvi" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0499, "0512FC5394C37C0004FFFC040CAC364200CDCBB8334C884F", fleet.id),
            listOf(fleet),
        )
        assertEquals("5", rows.display("format"))
        assertEquals("24.3 °C", rows.display("temperature"))
        assertEquals("53.49 %", rows.display("humidity"))
        assertEquals("1000.44 hPa", rows.display("pressure"))
        assertEquals("0.004 g", rows.display("acc_x"))
        assertEquals("-0.004 g", rows.display("acc_y"))
        assertEquals("1.036 g", rows.display("acc_z"))
        assertEquals("2977 mV", rows.display("battery"))
        assertEquals("4 dBm", rows.display("tx_power"))
        assertEquals("CB:B8:33:4C:88:4F", rows.display("mac"))
    }

    @Test
    fun catalogRemoteIdBasicId() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        val payload = "0D000212" + "5445535453455249414C31323334353637383930" + "000000"
        val rows = SignatureFieldDecoder.decodeSighting(bleService("FFFA", payload, fleet.id), listOf(fleet))
        assertEquals("Open Drone ID", rows.display("app"))
        assertEquals("Basic ID", rows.display("msg_type"))
        assertEquals("Serial (CTA-2063)", rows.display("id_type"))
        assertEquals("Helicopter / multirotor", rows.display("ua_type"))
        assertEquals("TESTSERIAL1234567890", rows.display("uas_id"))
    }

    @Test
    fun catalogPenguinTnSerial() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-penguin" }
        // Ryan O'Horo SCAN_RSP payload after company 0x09C8.
        val payload = "D8A0D89F4A5E2030502A544E3732303233303232303030373731"
        val rows = SignatureFieldDecoder.decodeSighting(ble(0x09C8, payload, fleet.id), listOf(fleet))
        assertEquals("D8:A0:D8:9F:4A:5E", rows.display("adv_mac"))
        assertEquals("TN72023022000771", rows.display("serial"))
    }

    @Test
    fun catalogPenguinWithoutTnSkipsDecode() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-penguin" }
        val payload = "D8A0D89F4A5E2030502A00003732303233303232303030373731"
        val rows = SignatureFieldDecoder.decodeSighting(ble(0x09C8, payload, fleet.id), listOf(fleet))
        assertTrue(rows.isEmpty())
    }

    @Test
    fun eqGateUsesHexByteLength() {
        val fleet = Fleet(
            id = "f",
            name = "P",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(
                    DecodeField(
                        id = "tag",
                        label = "Tag",
                        offset = 0,
                        length = 2,
                        type = DecodeType.UTF8,
                        gate = DecodeWhen(offset = 0, op = DecodeWhenOp.EQ, valueHex = "544E"),
                    ),
                ),
            ),
        )
        val rows = SignatureFieldDecoder.decodeSighting(ble(1, "544E3132", fleet.id), listOf(fleet))
        assertEquals("TN", rows.display("tag"))
    }

    @Test
    fun catalogRemoteIdLocation() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        // 40° N, 74° W, HAE 100 m, height 50 m (OpenDroneID packed, proto v2).
        val payload = "0D0012200000000084D717007FE4D3000098083408000000000000"
        val rows = SignatureFieldDecoder.decodeSighting(bleService("FFFA", payload, fleet.id), listOf(fleet))
        assertEquals("Location", rows.display("msg_type"))
        assertEquals("Airborne", rows.display("status"))
        val airborne = SignatureFieldDecoder.liveChips(bleService("FFFA", payload, fleet.id), listOf(fleet))
        assertEquals("Airborne", airborne.single().text)
        assertFalse(airborne.single().emphasis)
        val emergency = "0D001230" + payload.removePrefix("0D001220")
        val strong = SignatureFieldDecoder.liveChips(bleService("FFFA", emergency, fleet.id), listOf(fleet))
        assertEquals("Emergency", strong.single().text)
        assertTrue(strong.single().emphasis)
        val basicId = "0D000220" + payload.removePrefix("0D001220")
        assertTrue(SignatureFieldDecoder.liveChips(bleService("FFFA", basicId, fleet.id), listOf(fleet)).isEmpty())
        assertEquals("40 °", rows.display("latitude"))
        assertEquals("-74 °", rows.display("longitude"))
        assertEquals("100 m", rows.display("alt_geo"))
        assertEquals("50 m", rows.display("height"))
        assertEquals("Takeoff", rows.display("height_ref"))
        assertEquals("0 °", rows.display("heading"))
        assertEquals("0 m/s", rows.display("hspeed"))
        assertEquals(40.0, rows.number("latitude")!!, 1e-6)
        assertEquals(-74.0, rows.number("longitude")!!, 1e-6)
        assertEquals(100.0, rows.number("alt_geo")!!, 1e-6)
        assertEquals(0.0, rows.number("heading")!!, 1e-6)
        assertEquals(0.0, rows.number("hspeed")!!, 1e-6)
    }

    @Test
    fun catalogRemoteIdWifiMessagePackUsesBleMap() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        val hex = "D9F2190302123135383146335954444A3144303033315A353330000000" +
            "1220820A00864228110CFF80CF0000F508B2083A022E310A00" +
            "420176E42711B5FF81CF010000000000000005088B02900E00"
        val rows = SignatureFieldDecoder.decodeSighting(wifiRid(hex, fleet.id), listOf(fleet))
        assertEquals("1581F3YTDJ1D0031Z530", rows.display("uas_id"))
        assertEquals("Helicopter / multirotor", rows.display("ua_type"))
        assertEquals("Airborne", rows.display("status"))
        assertEquals(28.7851142, rows.number("latitude")!!, 1e-6)
        assertEquals(-81.3629684, rows.number("longitude")!!, 1e-6)
        assertEquals(130.0, rows.number("heading")!!, 1e-6)
        assertEquals(2.5, rows.number("hspeed")!!, 1e-6)
        assertEquals(28.7827062, rows.number("op_lat")!!, 1e-6)
        assertEquals(-81.3563979, rows.number("op_lon")!!, 1e-6)
        assertEquals("Live GPS", rows.display("op_loc_type"))
        assertEquals("Takeoff", rows.display("height_ref"))
        assertEquals(26.5, rows.number("op_alt")!!, 1e-6)
        assertTrue(rows.none { it.id == "eu_class" || it.id == "eu_category" })
    }

    @Test
    fun catalogRemoteIdSystemTakeoffEuAndUnknownAltitude() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        // Takeoff, EU classification, category Open, class C0, operator altitude 50 m.
        val eu = "0D00" + "4204" + "00".repeat(15) + "113408" + "00".repeat(5)
        val rows = SignatureFieldDecoder.decodeSighting(bleService("FFFA", eu, fleet.id), listOf(fleet))
        assertEquals("Takeoff", rows.display("op_loc_type"))
        assertEquals("Open", rows.display("eu_category"))
        assertEquals("C0", rows.display("eu_class"))
        assertEquals(50.0, rows.number("op_alt")!!, 1e-6)
        val chips = SignatureFieldDecoder.liveChips(bleService("FFFA", eu, fleet.id), listOf(fleet))
        assertEquals("Takeoff", chips.single().text)
        assertFalse(chips.single().emphasis)
        // Live GPS, classification not EU, altitude encoded 0 (unknown).
        val unknown = "0D00" + "4201" + "00".repeat(23)
        val quiet = SignatureFieldDecoder.decodeSighting(bleService("FFFA", unknown, fleet.id), listOf(fleet))
        assertEquals("Live GPS", quiet.display("op_loc_type"))
        assertTrue(quiet.none { it.id == "eu_class" || it.id == "eu_category" || it.id == "op_alt" })
        // Classification type 3 is not EU, so class and category stay off.
        val notEu = "0D00" + "420C" + "00".repeat(15) + "113408" + "00".repeat(5)
        val hidden = SignatureFieldDecoder.decodeSighting(bleService("FFFA", notEu, fleet.id), listOf(fleet))
        assertTrue(hidden.none { it.id == "eu_class" || it.id == "eu_category" })
        assertEquals(50.0, hidden.number("op_alt")!!, 1e-6)
    }

    @Test
    fun catalogRemoteIdHeightOverGround() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        val payload = "0D0012240000000084D717007FE4D3000098083408000000000000"
        val rows = SignatureFieldDecoder.decodeSighting(bleService("FFFA", payload, fleet.id), listOf(fleet))
        assertEquals("Over ground", rows.display("height_ref"))
        assertEquals("Airborne", rows.display("status"))
        assertEquals(listOf("Airborne"), SignatureFieldDecoder.liveChips(
            bleService("FFFA", payload, fleet.id),
            listOf(fleet),
        ).map { it.text })
    }

    @Test
    fun catalogRemoteIdLocationWestHeadingAndSpeed() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        // Airborne, EWDirection, direction 90 → 270°. Speed 40 × 0.25 = 10 m/s.
        val payload = "0D0012225A28000084D717007FE4D3000098083408000000000000"
        val rows = SignatureFieldDecoder.decodeSighting(bleService("FFFA", payload, fleet.id), listOf(fleet))
        assertEquals("Location", rows.display("msg_type"))
        assertEquals("270 °", rows.display("heading"))
        assertEquals("10 m/s", rows.display("hspeed"))
        assertEquals(270.0, rows.number("heading")!!, 1e-6)
        assertEquals(10.0, rows.number("hspeed")!!, 1e-6)
        assertEquals(1, rows.count { it.id == "heading" })
        assertEquals(1, rows.count { it.id == "hspeed" })
    }

    @Test
    fun catalogRemoteIdLocationHighSpeedMultiplier() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        // SpeedMult set, SpeedHorizontal 4 → 4×0.75 + 255×0.25 = 66.75 m/s.
        val payload = "0D0012210004000084D717007FE4D3000098083408000000000000"
        val rows = SignatureFieldDecoder.decodeSighting(bleService("FFFA", payload, fleet.id), listOf(fleet))
        assertEquals(66.75, rows.number("hspeed")!!, 1e-6)
        assertEquals(0.0, rows.number("heading")!!, 1e-6)
    }

    @Test
    fun catalogFindHubSeparatedMode() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-find-hub" }
        val eid = "11".repeat(20)
        val rows = SignatureFieldDecoder.decodeSighting(
            bleService("FEAA", "41$eid" + "00", fleet.id),
            listOf(fleet),
        )
        assertEquals("separated", rows.display("mode"))
        assertEquals("11 11 11 11 11 11 11 11 11 11 11 11 11 11 11 11 11 11 11 11", rows.display("eid"))
        assertEquals("present", rows.display("hashed_flags"))
        assertTrue(rows.first { it.id == "hashed_flags" }.note.contains("Encrypted"))
        val strong = SignatureFieldDecoder.liveChips(
            bleService("FEAA", "41$eid" + "00", fleet.id),
            listOf(fleet),
        )
        assertEquals("separated", strong.single().text)
        assertTrue(strong.single().emphasis)
        assertTrue(strong.single().note.contains("about a day"))
        val quiet = SignatureFieldDecoder.liveChips(
            bleService("FEAA", "40$eid" + "00", fleet.id),
            listOf(fleet),
        )
        assertEquals("not separated", quiet.single().text)
        assertFalse(quiet.single().emphasis)
        assertTrue(quiet.single().note.contains("not flagged separated"))
        assertFalse(quiet.single().note.contains("own tag"))
    }

    @Test
    fun catalogFindHubKeyLengthFollowsThePayload() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-find-hub" }
        val shortKey = "22".repeat(20)
        val longKey = "33".repeat(32)
        val short = SignatureFieldDecoder.decodeSighting(
            bleService("FEAA", "40$shortKey", fleet.id),
            listOf(fleet),
        )
        assertEquals("22 22 22 22 22 22 22 22 22 22 22 22 22 22 22 22 22 22 22 22", short.display("eid"))
        assertEquals("not present", short.display("hashed_flags"))
        assertTrue(short.first { it.id == "hashed_flags" }.note.contains("left this byte out"))
        val long = SignatureFieldDecoder.decodeSighting(
            bleService("FEAA", "41$longKey", fleet.id),
            listOf(fleet),
        )
        assertEquals(List(32) { "33" }.joinToString(" "), long.display("eid"))
        assertEquals("not present", long.display("hashed_flags"))
        val longFlags = SignatureFieldDecoder.decodeSighting(
            bleService("FEAA", "41$longKey" + "AB", fleet.id),
            listOf(fleet),
        )
        assertEquals(List(32) { "33" }.joinToString(" "), longFlags.display("eid"))
        assertEquals("present", longFlags.display("hashed_flags"))
        assertFalse(longFlags.display("eid").contains("AB"))
    }

    @Test
    fun catalogDultSeparatedAndNearOwner() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-dult" }
        val separated = SignatureFieldDecoder.decodeSighting(
            bleService("FCB2", "0100", fleet.id),
            listOf(fleet),
        )
        assertEquals("1", separated.display("network_id"))
        assertEquals("separated", separated.display("mode"))
        val separatedDevice = bleService("FCB2", "0100", fleet.id)
        val strong = SignatureFieldDecoder.liveChips(separatedDevice, listOf(fleet))
        assertEquals("separated", strong.single().text)
        assertTrue(strong.single().emphasis)
        assertTrue(strong.single().note.contains("about a day"))
        val near = SignatureFieldDecoder.decodeSighting(
            bleService("FCB2", "0201", fleet.id),
            listOf(fleet),
        )
        assertEquals("2", near.display("network_id"))
        assertEquals("near owner", near.display("mode"))
        val quiet = SignatureFieldDecoder.liveChips(bleService("FCB2", "0201", fleet.id), listOf(fleet))
        assertEquals("near owner", quiet.single().text)
        assertFalse(quiet.single().emphasis)
        assertTrue(quiet.single().note.contains("own tag"))
        assertTrue(quiet.single().note.contains("joined"))
    }

    @Test
    fun liveFlagRoundTripsAndOlderPacksOmitIt() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-dult" }
        val encoded = SignatureExchange.encode(
            SignatureExchange.pack(listOf(fleet), catalogVersion = 85, appVersion = "t", exportedAt = ""),
        )
        val mode = SignatureExchange.parse(encoded).fleets.single().decode!!.fields.single { it.id == "mode" }
        assertTrue(mode.live)
        assertEquals(listOf("0"), mode.liveEmphasis)
        assertTrue(mode.enumNotes?.get("0")?.contains("about a day") == true)
        assertTrue(mode.enumNotes?.get("1")?.contains("own tag") == true)
        val older = """
            {"format":"fieldwatch-signatures","formatVersion":1,"catalogVersion":1,"fleets":[
              {"id":"fleet-x","name":"X","rules":[{"kind":"SERVICE_DATA","text":"FCB2"}],
               "decode":{"source":"serviceData","serviceUuid":"FCB2","fields":[
                 {"id":"mode","label":"Mode","offset":1,"type":"bits","bitOffset":0,"bitWidth":1,
                  "enum":{"0":"separated","1":"near owner"}}
               ]}}
            ]}
        """.trimIndent()
        val parsed = SignatureExchange.parse(older).fleets.single().decode!!.fields.single()
        assertFalse(parsed.live)
        assertTrue(parsed.liveEmphasis.isEmpty())
        assertEquals(null, parsed.enumNotes)
    }

    @Test
    fun catalogBlueMaestroV23() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-bluemaestro" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0133, "1764000A000100E001F4", fleet.id),
            listOf(fleet),
        )
        assertEquals("23", rows.display("version"))
        assertEquals("100 %", rows.display("battery"))
        assertEquals("22.4 °C", rows.display("temperature"))
        assertEquals("50 %", rows.display("humidity"))
    }

    @Test
    fun catalogGoproHero12() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-gopro" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x02F2, "02073E000000000000000001", fleet.id),
            listOf(fleet),
        )
        assertEquals("2", rows.display("schema"))
        assertEquals("awake", rows.display("awake"))
        assertEquals("on", rows.display("wifi_ap"))
        assertEquals("yes", rows.display("pairing"))
        assertEquals("HERO12 Black", rows.display("model"))
    }

    @Test
    fun catalogOsmoAction3Model() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-osmo" }
        val rows = SignatureFieldDecoder.decodeSighting(ble(0x08AA, "1200", fleet.id), listOf(fleet))
        assertEquals("Osmo Action 3", rows.display("model"))
    }

    @Test
    fun catalogDjiPower2000ModelLabel() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-dji-power" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x08AA, "941110E4B063D0AA76", fleet.id),
            listOf(fleet),
        )
        assertEquals("Power 2000", rows.display("model"))
    }

    @Test
    fun catalogRuuviRawV1() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-ruuvi" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0499, "03291A1ECE1EFC18F94202CA0B53", fleet.id),
            listOf(fleet),
        )
        assertEquals("3", rows.display("format"))
        assertEquals("20.5 %", rows.display("humidity"))
        assertEquals("1027.66 hPa", rows.display("pressure"))
        assertEquals("-1 g", rows.display("acc_x"))
        assertEquals("2899 mV", rows.display("battery"))
    }

    @Test
    fun catalogGoveeH5075Packed() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0xEC88, "0003215D64", fleet.id),
            listOf(fleet),
        )
        assertEquals("20.5149 °C", rows.display("temperature"))
        assertEquals("14.9 %", rows.display("humidity"))
        assertEquals("100 %", rows.display("battery"))
    }

    @Test
    fun catalogGoveeH5074() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0xEC88, "00580AE6116402", fleet.id),
            listOf(fleet),
        )
        assertEquals("26.48 °C", rows.display("temperature"))
        assertEquals("45.82 %", rows.display("humidity"))
        assertEquals("100 %", rows.display("battery"))
    }

    @Test
    fun decodedFractionsStayPeriodOnFrenchLocale() {
        val prev = Locale.getDefault()
        Locale.setDefault(Locale.FRANCE)
        try {
            catalogGoveeH5074()
        } finally {
            Locale.setDefault(prev)
        }
    }

    @Test
    fun catalogGoveeH5102Packed() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0001, "010103215D64", fleet.id),
            listOf(fleet),
        )
        assertEquals("20.5149 °C", rows.display("temperature"))
        assertEquals("14.9 %", rows.display("humidity"))
        assertEquals("100 %", rows.display("battery"))
    }

    @Test
    fun catalogGoveeH5102EightByte() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0001, "010103215D640000", fleet.id),
            listOf(fleet),
        )
        assertEquals("20.5149 °C", rows.display("temperature"))
        assertEquals("14.9 %", rows.display("humidity"))
        assertEquals("100 %", rows.display("battery"))
    }

    @Test
    fun catalogGoveeStripsIntelliRocksSuffix() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val rocks = "INTELLI_ROCKS".encodeToByteArray().joinToString("") { "%02X".format(it) }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0xEC88, "0003215D64$rocks", fleet.id),
            listOf(fleet),
        )
        assertEquals("20.5149 °C", rows.display("temperature"))
        assertEquals("100 %", rows.display("battery"))
    }

    @Test
    fun catalogGoveeSkipsUnrelatedMakerRecord() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x004C, "0215AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA01020304C5", fleet.id),
            listOf(fleet),
        )
        assertTrue(rows.isEmpty())
    }

    @Test
    fun catalogGoveePicksHygrometerAmongMakerRecords() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-govee" }
        val device = ble(0x004C, "0215AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA01020304C5", fleet.id).copy(
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x004C, "0215AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA01020304C5"),
                    MfgRecord(0xEC88, "0003215D64"),
                ),
            ),
        )
        val rows = SignatureFieldDecoder.decodeSighting(device, listOf(fleet))
        assertEquals("20.5149 °C", rows.display("temperature"))
    }

    @Test
    fun catalogKontaktLocation() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-kontakt" }
        val rows = SignatureFieldDecoder.decodeSighting(
            bleService("FE6A", "0764F4250A00", fleet.id),
            listOf(fleet),
        )
        assertEquals("Location", rows.display("kind"))
        assertEquals("100 %", rows.display("battery"))
        assertEquals("still", rows.display("moving"))
    }

    @Test
    fun catalogNestWeaveProtect2() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-nest-weave" }
        val rows = SignatureFieldDecoder.decodeSighting(
            bleService("FEAF", "0900", fleet.id),
            listOf(fleet),
        )
        assertEquals("Nest Protect (2nd gen)", rows.display("product"))
    }

    @Test
    fun catalogNestWeaveIdentificationBlock() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-nest-weave" }
        // OpenWeave WeaveBLEDeviceIdentificationInfo: len 0x10, type 0x01,
        // v0.1, vendor 0x235A, product 0x0009 Protect 2nd gen, device id, paired.
        val payload = "100100015A230900010203040506070801"
        val rows = SignatureFieldDecoder.decodeSighting(
            bleService("FEAF", payload, fleet.id),
            listOf(fleet),
        )
        assertEquals("Nest Labs", rows.display("vendor"))
        assertEquals("Nest Protect (2nd gen)", rows.display("product"))
        assertEquals("01 02 03 04 05 06 07 08", rows.display("device_id"))
        assertEquals("paired", rows.display("pairing"))
        assertTrue(rows.none { it.id == "product" && it.display.contains("272") })
    }

    @Test
    fun catalogTuyaBound() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tuya" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x07D0, "8004", fleet.id),
            listOf(fleet),
        )
        assertEquals("bound", rows.display("bound"))
        assertEquals("4", rows.display("protocol"))
    }

    @Test
    fun catalogHuamiHeartRate() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-huami" }
        val on = SignatureFieldDecoder.decodeSighting(
            ble(0x0157, "0202017D", fleet.id),
            listOf(fleet),
        )
        assertEquals("125 bpm", on.display("activity_hr"))
        val off = SignatureFieldDecoder.decodeSighting(
            ble(0x0157, "020201FF", fleet.id),
            listOf(fleet),
        )
        assertTrue(off.none { it.id == "activity_hr" })
        val otherFrame = SignatureFieldDecoder.decodeSighting(
            ble(0x0157, "0002017D", fleet.id),
            listOf(fleet),
        )
        assertTrue(otherFrame.none { it.id == "activity_hr" })
    }

    @Test
    fun catalogTilePrivateId() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tile" }
        val rows = SignatureFieldDecoder.decodeSighting(
            bleService("FEED", "0102030405060708", fleet.id),
            listOf(fleet),
        )
        assertEquals("01 02 03 04 05 06 07 08", rows.display("private_id"))
    }

    @Test
    fun catalogEstimoteTelemetryFrame() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-estimote" }
        val rows = SignatureFieldDecoder.decodeSighting(ble(0x015D, "02ABCD", fleet.id), listOf(fleet))
        assertEquals("Telemetry", rows.display("frame"))
    }

    @Test
    fun catalogHasDecodeOnPublishedLayoutsOnly() {
        val byId = DefaultCatalog.fleets().associateBy { it.id }
        assertTrue(byId.getValue("fleet-ruuvi").decode != null)
        assertTrue(byId.getValue("fleet-remote-id").decode != null)
        assertTrue(byId.getValue("fleet-bluemaestro").decode != null)
        assertTrue(byId.getValue("fleet-gopro").decode != null)
        assertTrue(byId.getValue("fleet-osmo").decode != null)
        assertTrue(byId.getValue("fleet-dji").decode != null)
        assertTrue(byId.getValue("fleet-dji-power").decode != null)
        assertTrue(byId.getValue("fleet-govee").decode != null)
        assertTrue(byId.getValue("fleet-kontakt").decode != null)
        assertTrue(byId.getValue("fleet-estimote").decode != null)
        assertTrue(byId.getValue("fleet-nest-weave").decode != null)
        assertTrue(byId.getValue("fleet-tuya").decode != null)
        assertTrue(byId.getValue("fleet-tile").decode != null)
        assertTrue(byId.getValue("fleet-huami").decode != null)
        assertTrue(byId.getValue("fleet-fitbit").decode == null)
        assertTrue(byId.getValue("fleet-airtag").decode == null)
        assertTrue(byId.getValue("fleet-tpms-ble").decode != null)
        assertTrue(byId.getValue("fleet-sytpms").decode != null)
        assertTrue(byId.getValue("fleet-tesla-tstpms").decode != null)
        assertTrue(byId.getValue("fleet-goodyear").decode != null)
        assertTrue(byId.getValue("fleet-fobo").decode == null)
        assertTrue(byId.getValue("fleet-tirecheck").decode == null)
        assertTrue(byId.getValue("fleet-schrader").decode == null)
        assertTrue(byId.getValue("fleet-pacific-tpms").decode == null)
        assertTrue(byId.getValue("fleet-huf").decode == null)
        assertTrue(byId.getValue("fleet-air-weigh").decode == null)
        assertTrue(byId.getValue("fleet-polar").decode == null)
        assertTrue(byId.getValue("fleet-victron").decode == null)
        assertTrue(byId.getValue("fleet-xiaomi-mihome").decode == null)
        assertTrue(byId.getValue("fleet-switchbot").decode != null)
        assertTrue(byId.getValue("fleet-tpms-service").decode == null)
        assertTrue(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-tpms-service")))
        assertTrue(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-victron")))
        assertTrue(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-switchbot")))
        assertTrue(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-ruuvi")))
        assertFalse(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-fobo")))
        assertFalse(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-schrader")))
        assertFalse(SignatureFieldDecoder.marksLiveDecode(byId.getValue("fleet-fitbit")))
    }

    @Test
    fun catalogVictronNamesTheProductFromTheAdvertisement() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-victron" }
        val rows = SignatureFieldDecoder.decodeSighting(ble(0x02E1, "100257A0", fleet.id), listOf(fleet))
        assertEquals("SmartSolar Charger MPPT 100/50", rows.display("model"))
        assertFalse(rows.single { it.id == "model" }.live)
        assertTrue(SignatureFieldDecoder.liveChips(ble(0x02E1, "100257A0", fleet.id), listOf(fleet)).isEmpty())
        assertEquals("BMV-700", model(fleet, "10000302"))
        assertEquals("BMV-702", model(fleet, "10000402"))
        assertEquals("BMV-700H", model(fleet, "10000502"))
        assertEquals("BlueSolar Charger MPPT 70/15", model(fleet, "10000003"))
        assertEquals("BlueSolar Charger MPPT 75/50", model(fleet, "100040A0"))
        assertEquals("BlueSolar Charger MPPT 75/15", model(fleet, "100042A0"))
        assertEquals("SmartSolar Charger MPPT 75/15", model(fleet, "100053A0"))
        assertTrue(SignatureFieldDecoder.decodeSighting(ble(0x02E1, "000257A0", fleet.id), listOf(fleet)).isEmpty())
        assertTrue(SignatureFieldDecoder.decodeSighting(ble(0x02E1, "1002", fleet.id), listOf(fleet)).isEmpty())
        assertTrue(SignatureFieldDecoder.decodeSighting(ble(0x02E1, "1002FFFF", fleet.id), listOf(fleet)).isEmpty())
        assertTrue(SignatureFieldDecoder.decodeSighting(ble(0x004C, "100257A0", fleet.id), listOf(fleet)).isEmpty())
        val other = DefaultCatalog.fleets().single { it.id == "fleet-goodyear" }
        assertTrue(
            SignatureFieldDecoder.decodeSighting(ble(0x02E1, "100257A0", other.id), listOf(other))
                .none { it.id == "model" },
        )
        assertTrue(VictronModel.name(1) == null)
        assertTrue(VictronModel.name(0x0B) == null)
    }

    private fun model(fleet: Fleet, dataHex: String): String =
        SignatureFieldDecoder.decodeSighting(ble(0x02E1, dataHex, fleet.id), listOf(fleet)).display("model")

    @Test
    fun catalogAftermarketTpmsPressureTempBattery() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tpms-ble" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0100, "80EACA108A78E36D0000E60A00005B00", fleet.id),
            listOf(fleet),
        )
        assertEquals("1", rows.display("wheel"))
        assertEquals("EA CA 10 8A 78", rows.display("sensor_id"))
        assertEquals("28.131 kPa", rows.display("pressure"))
        assertEquals("27.9 °C", rows.display("temperature"))
        assertEquals("91 %", rows.display("battery"))
        assertEquals("ok", rows.display("alarm"))
    }

    @Test
    fun catalogSytpmsIncludesCompanyIdBytes() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-sytpms" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x1E28, "1401558536", fleet.id),
            listOf(fleet),
        )
        assertEquals("ok", rows.display("alarm"))
        assertEquals("no", rows.display("rotating"))
        assertEquals("yes", rows.display("still"))
        assertEquals("3 V", rows.display("battery"))
        assertEquals("20 °C", rows.display("temperature"))
        assertEquals("19.6 psi", rows.display("pressure"))
    }

    @Test
    fun catalogGoodyearTpmsBestGuess() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-goodyear" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0B99, "01055BCAFF22043002A0DA43B401", fleet.id),
            listOf(fleet),
        )
        assertEquals("91 °F", rows.display("temperature"))
        assertEquals("202 kPa", rows.display("pressure"))
        assertTrue(rows.none { it.live })
        val otherCompany = SignatureFieldDecoder.decodeSighting(
            ble(0x0100, "01055BCAFF22043002A0DA43B401", fleet.id),
            listOf(fleet),
        )
        assertTrue(otherCompany.isEmpty())
        val shortFrame = SignatureFieldDecoder.decodeSighting(
            ble(0x0B99, "01055BCAFF22043002A0DA43B4", fleet.id),
            listOf(fleet),
        )
        assertTrue(shortFrame.isEmpty())
        val otherMarker = SignatureFieldDecoder.decodeSighting(
            ble(0x0B99, "00055BCAFF22043002A0DA43B401", fleet.id),
            listOf(fleet),
        )
        assertTrue(otherMarker.isEmpty())
    }

    @Test
    fun catalogTeslaTstpmsAwakePressure() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tesla-tstpms" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x022B, "0000058A0147B80B", fleet.id),
            listOf(fleet),
        )
        assertEquals("5", rows.display("mode"))
        assertEquals("42 psi", rows.display("pressure"))
        assertEquals("70 °F", rows.display("temperature"))
        assertEquals("3000 mV", rows.display("battery"))
    }

    @Test
    fun catalogTeslaTstpmsSleepSkipsSensors() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tesla-tstpms" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x022B, "0000008A0147B80B", fleet.id),
            listOf(fleet),
        )
        assertEquals("sleep", rows.display("mode"))
        assertTrue(rows.none { it.id == "pressure" })
        assertTrue(rows.none { it.id == "temperature" })
        assertTrue(rows.none { it.id == "battery" })
    }

    @Test
    fun catalogSwitchBotDeviceTypeUsesServiceDataBits() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-switchbot" }
        assertEquals("Bot", SignatureFieldDecoder.decodeSighting(bleService("FD3D", "48", fleet.id), listOf(fleet)).display("device"))
        assertEquals("Bot", SignatureFieldDecoder.decodeSighting(bleService("FD3D", "C8", fleet.id), listOf(fleet)).display("device"))
        assertEquals("Humidifier", SignatureFieldDecoder.decodeSighting(bleService("FD3D", "65", fleet.id), listOf(fleet)).display("device"))
        assertEquals("Curtain 3", SignatureFieldDecoder.decodeSighting(bleService("FD3D", "7B", fleet.id), listOf(fleet)).display("device"))
        assertEquals("1", SignatureFieldDecoder.decodeSighting(bleService("FD3D", "01", fleet.id), listOf(fleet)).display("device"))
        assertTrue(SignatureFieldDecoder.decodeSighting(bleService("FD3D", "00", fleet.id), listOf(fleet)).isEmpty())
        assertTrue(SignatureFieldDecoder.decodeSighting(bleService("FD3D", "80", fleet.id), listOf(fleet)).isEmpty())
    }

    @Test
    fun catalogSwitchBotMeterReadsThePublishedBroadcast() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-switchbot" }
        val meter = SignatureFieldDecoder.decodeSighting(switchBot("5400E4059838"), listOf(fleet))
        assertEquals("Meter", meter.display("device"))
        assertEquals("100 %", meter.display("battery"))
        assertEquals("24.5 °C", meter.display("temperature"))
        assertEquals("56 %", meter.display("humidity"))
        assertTrue(meter.none { it.id == "co2" })
        assertTrue(meter.none { it.live })

        val fromManufacturer = SignatureFieldDecoder.decodeSighting(
            switchBot("5400E4059838", "0000000000002903059838"),
            listOf(fleet),
        )
        assertEquals("24.5 °C", fromManufacturer.display("temperature"))
        assertEquals("56 %", fromManufacturer.display("humidity"))

        val outdoor = SignatureFieldDecoder.decodeSighting(
            switchBot("770064", "000000000000360302963700"),
            listOf(fleet),
        )
        assertEquals("Indoor/Outdoor Thermo-Hygrometer", outdoor.display("device"))
        assertEquals("100 %", outdoor.display("battery"))
        assertEquals("22.2 °C", outdoor.display("temperature"))
        assertEquals("55 %", outdoor.display("humidity"))

        val belowZero = SignatureFieldDecoder.decodeSighting(switchBot("540032010328"), listOf(fleet))
        assertEquals("50 %", belowZero.display("battery"))
        assertEquals("-3.1 °C", belowZero.display("temperature"))
        assertEquals("40 %", belowZero.display("humidity"))

        val zero = SignatureFieldDecoder.decodeSighting(switchBot("540064000000"), listOf(fleet))
        assertEquals("0 °C", zero.display("temperature"))
        assertEquals("0 %", zero.display("humidity"))

        val fahrenheitScale = SignatureFieldDecoder.decodeSighting(switchBot("5400E40598B8"), listOf(fleet))
        assertEquals("24.5 °C", fahrenheitScale.display("temperature"))
        assertEquals("56 %", fahrenheitScale.display("humidity"))

        val badTenth = SignatureFieldDecoder.decodeSighting(switchBot("5400640A9838"), listOf(fleet))
        assertEquals("100 %", badTenth.display("battery"))
        assertEquals("56 %", badTenth.display("humidity"))
        assertTrue(badTenth.none { it.id == "temperature" })

        val badHumidity = SignatureFieldDecoder.decodeSighting(switchBot("540064059864"), listOf(fleet))
        assertEquals("24.5 °C", badHumidity.display("temperature"))
        assertTrue(badHumidity.none { it.id == "humidity" })

        val curtain = SignatureFieldDecoder.decodeSighting(
            switchBot("7B0064059838", "0000000000002903059838"),
            listOf(fleet),
        )
        assertEquals("Curtain 3", curtain.display("device"))
        assertEquals("100 %", curtain.display("battery"))
        assertEquals("5 %", curtain.display("position"))
        assertEquals("no", curtain.display("moving"))
        assertTrue(curtain.none { it.id == "temperature" || it.id == "humidity" || it.id == "co2" })

        val purifier = SignatureFieldDecoder.decodeSighting(switchBot("2A0050059838"), listOf(fleet))
        assertEquals("Air Purifier (US)", purifier.display("device"))
        assertEquals("80 %", purifier.display("battery"))
        assertTrue(purifier.none { it.id == "temperature" })

        val hub = SignatureFieldDecoder.decodeSighting(switchBot("7600"), listOf(fleet))
        assertEquals("Hub 2", hub.display("device"))
        assertTrue(hub.none { it.id == "battery" || it.id == "temperature" })

        val fullBatteryFlag = SignatureFieldDecoder.decodeSighting(switchBot("4800FF"), listOf(fleet))
        assertEquals("Bot", fullBatteryFlag.display("device"))
        assertTrue(fullBatteryFlag.none { it.id == "battery" })
        assertEquals(
            "100 %",
            SignatureFieldDecoder.decodeSighting(switchBot("4800E4"), listOf(fleet)).display("battery"),
        )

        val plus = SignatureFieldDecoder.decodeSighting(
            switchBot("690064010A14", "0000000000000000009637"),
            listOf(fleet),
        )
        assertEquals("Meter Plus", plus.display("device"))
        assertEquals("22 °C", plus.display("temperature"))
        assertEquals("55 %", plus.display("humidity"))

        val plusShort = SignatureFieldDecoder.decodeSighting(
            switchBot("690064010A14", "00000000000000000096"),
            listOf(fleet),
        )
        assertEquals("100 %", plusShort.display("battery"))
        assertTrue(plusShort.none { it.id == "temperature" || it.id == "humidity" })

        val meterShort = SignatureFieldDecoder.decodeSighting(
            switchBot("5400E4059838", "00000000000029030598"),
            listOf(fleet),
        )
        assertEquals("24.5 °C", meterShort.display("temperature"))

        val otherCompany = SignatureFieldDecoder.decodeSighting(
            switchBot("5400E4059838", "0000000000002903059838", companyId = 0x004C),
            listOf(fleet),
        )
        assertEquals("24.5 °C", otherCompany.display("temperature"))

        assertTrue(
            SignatureFieldDecoder.decodeSighting(
                ble(0x0969, "000000000000360302963700", fleet.id),
                listOf(fleet),
            ).isEmpty(),
        )

        val blankType = SignatureFieldDecoder.decodeSighting(
            switchBot("000064", "0000000000002903059838"),
            listOf(fleet),
        )
        assertTrue(blankType.none { it.id == "device" || it.id == "temperature" })
        assertEquals("100 %", blankType.display("battery"))

        val co2 = SignatureFieldDecoder.decodeSighting(
            switchBot("350064", "000000000000000005983200000320"),
            listOf(fleet),
        )
        assertEquals("Meter Pro CO2", co2.display("device"))
        assertEquals("100 %", co2.display("battery"))
        assertEquals("24.5 °C", co2.display("temperature"))
        assertEquals("50 %", co2.display("humidity"))
        assertEquals("800 ppm", co2.display("co2"))
        assertTrue(
            SignatureFieldDecoder.decodeSighting(
                switchBot("350064", "000000000000000005983200000000"),
                listOf(fleet),
            ).none { it.id == "co2" },
        )
        assertTrue(
            SignatureFieldDecoder.decodeSighting(
                switchBot("350064", "000000000000000005983200002711"),
                listOf(fleet),
            ).none { it.id == "co2" },
        )
        assertEquals(
            "10000 ppm",
            SignatureFieldDecoder.decodeSighting(
                switchBot("350064", "000000000000000005983200002710"),
                listOf(fleet),
            ).display("co2"),
        )

        val ownBattery = fleet.copy(
            decode = fleet.decode!!.copy(
                fields = fleet.decode!!.fields + DecodeField(
                    id = "battery",
                    label = "Battery",
                    offset = 2,
                    type = DecodeType.U8,
                ),
            ),
        )
        val kept = SignatureFieldDecoder.decodeSighting(switchBot("5400E4059838"), listOf(ownBattery))
        assertEquals(1, kept.count { it.id == "battery" })
        assertEquals("228", kept.display("battery"))
    }

    @Test
    fun catalogSwitchBotCurtainContactAndMotionUseThePublishedBroadcast() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-switchbot" }
        val open = SignatureFieldDecoder.decodeSighting(switchBot("630040A4"), listOf(fleet))
        assertEquals("Curtain", open.display("device"))
        assertEquals("64 %", open.display("battery"))
        assertEquals("36 %", open.display("position"))
        assertEquals("yes", open.display("moving"))
        assertTrue(open.none { it.live || it.id == "temperature" })

        val shut = SignatureFieldDecoder.decodeSighting(switchBot("43006400"), listOf(fleet))
        assertEquals("0 %", shut.display("position"))
        assertEquals("no", shut.display("moving"))

        val full = SignatureFieldDecoder.decodeSighting(switchBot("630064E4"), listOf(fleet))
        assertEquals("100 %", full.display("position"))
        assertEquals("yes", full.display("moving"))
        assertTrue(SignatureFieldDecoder.decodeSighting(switchBot("63006465"), listOf(fleet)).none { it.id == "position" })
        assertTrue(SignatureFieldDecoder.decodeSighting(switchBot("630064"), listOf(fleet)).none { it.id == "position" || it.id == "moving" })

        val door = SignatureFieldDecoder.decodeSighting(switchBot("64405002"), listOf(fleet))
        assertEquals("Contact Sensor", door.display("device"))
        assertEquals("80 %", door.display("battery"))
        assertEquals("yes", door.display("motion"))
        assertEquals("open", door.display("contact"))
        assertTrue(door.none { it.id == "position" || it.id == "temperature" || it.live })

        val closed = SignatureFieldDecoder.decodeSighting(switchBot("44005000"), listOf(fleet))
        assertEquals("no", closed.display("motion"))
        assertEquals("closed", closed.display("contact"))
        assertEquals(
            "not closed",
            SignatureFieldDecoder.decodeSighting(switchBot("64005004"), listOf(fleet)).display("contact"),
        )
        assertTrue(SignatureFieldDecoder.decodeSighting(switchBot("64005006"), listOf(fleet)).none { it.id == "contact" })

        val pir = SignatureFieldDecoder.decodeSighting(switchBot("7340"), listOf(fleet))
        assertEquals("Motion Sensor", pir.display("device"))
        assertEquals("yes", pir.display("motion"))
        assertTrue(pir.none { it.id == "contact" || it.id == "position" || it.id == "battery" })
        assertEquals(
            "no",
            SignatureFieldDecoder.decodeSighting(switchBot("5300"), listOf(fleet)).display("motion"),
        )
        assertTrue(SignatureFieldDecoder.decodeSighting(switchBot("5400E4059838"), listOf(fleet)).none { it.id == "position" || it.id == "motion" || it.id == "contact" })
    }

    @Test
    fun catalogTpmsServiceReadsThePublishedAdvertisement() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tpms-service" }
        assertTrue(fleet.decode == null)
        val rows = SignatureFieldDecoder.decodeSighting(bleService("1860", "800C015500", fleet.id), listOf(fleet))
        assertEquals("200 kPa", rows.display("pressure"))
        assertEquals(200.0, rows.number("pressure")!!, 0.0)
        assertEquals("25 °C", rows.display("temperature"))
        assertTrue(rows.none { it.live })
        assertEquals(
            "200.0625 kPa",
            SignatureFieldDecoder.decodeSighting(bleService("1860", "810C015500", fleet.id), listOf(fleet)).display("pressure"),
        )
        val uncertain = SignatureFieldDecoder.decodeSighting(bleService("1860", "808C015500", fleet.id), listOf(fleet))
        assertEquals("200 kPa", uncertain.display("pressure"))
        assertTrue(uncertain.first { it.id == "pressure" }.note.isNotBlank())
        val missingPressure = SignatureFieldDecoder.decodeSighting(bleService("1860", "FFFF003C00", fleet.id), listOf(fleet))
        assertTrue(missingPressure.none { it.id == "pressure" })
        assertEquals("0 °C", missingPressure.display("temperature"))
        assertEquals(
            "2047.875 kPa or higher",
            SignatureFieldDecoder.decodeSighting(bleService("1860", "FF7F013C00", fleet.id), listOf(fleet)).display("pressure"),
        )
        val pressureOnly = SignatureFieldDecoder.decodeSighting(bleService("1860", "800C", fleet.id), listOf(fleet))
        assertEquals("200 kPa", pressureOnly.display("pressure"))
        assertTrue(pressureOnly.none { it.id == "temperature" })
        assertTrue(SignatureFieldDecoder.decodeSighting(bleService("1860", "80", fleet.id), listOf(fleet)).isEmpty())
        assertEquals(
            "-60 °C or lower",
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C010000", fleet.id), listOf(fleet)).display("temperature"),
        )
        assertEquals(
            "150 °C or higher",
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C01D200", fleet.id), listOf(fleet)).display("temperature"),
        )
        assertEquals(
            "149 °C",
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C01D100", fleet.id), listOf(fleet)).display("temperature"),
        )
        assertEquals(
            "-59 °C",
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C010100", fleet.id), listOf(fleet)).display("temperature"),
        )
        assertTrue(
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C01FF00", fleet.id), listOf(fleet))
                .none { it.id == "temperature" },
        )
        assertTrue(
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C01D300", fleet.id), listOf(fleet))
                .none { it.id == "temperature" },
        )
        val longUuid = SignatureFieldDecoder.decodeSighting(
            bleService("00001860-0000-1000-8000-00805F9B34FB", "800C015500", fleet.id),
            listOf(fleet),
        )
        assertEquals("200 kPa", longUuid.display("pressure"))
        val goodyear = DefaultCatalog.fleets().single { it.id == "fleet-goodyear" }
        assertTrue(
            SignatureFieldDecoder.decodeSighting(
                bleService("1860", "800C015500", goodyear.id),
                listOf(goodyear),
            ).isEmpty(),
        )
        val schrader = DefaultCatalog.fleets().single { it.id == "fleet-schrader" }
        assertTrue(
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C015500", schrader.id), listOf(schrader)).isEmpty(),
        )
    }

    @Test
    fun catalogTpmsServiceShowsThePublishedWheel() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tpms-service" }
        fun frame(middle: String, indicators: String = "00") =
            bleService("1860", "800C0155$indicators$middle" + "00000000" + "00000000", fleet.id)
        val axle1 = SignatureFieldDecoder.decodeSighting(frame("1207"), listOf(fleet))
        assertEquals("200 kPa", axle1.display("pressure"))
        assertEquals("25 °C", axle1.display("temperature"))
        assertEquals("Axle 1 outer left", axle1.display("wheel"))
        assertEquals(7.0, axle1.number("wheel")!!, 0.0)
        assertEquals("Wheel", axle1.first { it.id == "wheel" }.label)
        assertTrue(axle1.none { it.live })
        assertTrue(SignatureFieldDecoder.liveChips(frame("1207"), listOf(fleet)).isEmpty())
        assertEquals("Center front", SignatureFieldDecoder.decodeSighting(frame("1201"), listOf(fleet)).display("wheel"))
        assertEquals("Center rear", SignatureFieldDecoder.decodeSighting(frame("1202"), listOf(fleet)).display("wheel"))
        assertEquals("Spare tire 1", SignatureFieldDecoder.decodeSighting(frame("1203"), listOf(fleet)).display("wheel"))
        assertEquals("Spare tire 4", SignatureFieldDecoder.decodeSighting(frame("1206"), listOf(fleet)).display("wheel"))
        assertEquals(
            "Axle 1 inner left or single tire on left",
            SignatureFieldDecoder.decodeSighting(frame("1208"), listOf(fleet)).display("wheel"),
        )
        assertEquals(
            "Axle 1 inner right or single tire on right",
            SignatureFieldDecoder.decodeSighting(frame("1209"), listOf(fleet)).display("wheel"),
        )
        assertEquals("Axle 1 outer right", SignatureFieldDecoder.decodeSighting(frame("120A"), listOf(fleet)).display("wheel"))
        assertEquals("Axle 2 outer left", SignatureFieldDecoder.decodeSighting(frame("120B"), listOf(fleet)).display("wheel"))
        assertEquals("Axle 4 outer left", SignatureFieldDecoder.decodeSighting(frame("1213"), listOf(fleet)).display("wheel"))
        assertEquals("Axle 4 outer right", SignatureFieldDecoder.decodeSighting(frame("1216"), listOf(fleet)).display("wheel"))
        assertEquals("Axle 6 outer right", SignatureFieldDecoder.decodeSighting(frame("121E"), listOf(fleet)).display("wheel"))
        assertTrue(SignatureFieldDecoder.decodeSighting(frame("1200"), listOf(fleet)).none { it.id == "wheel" })
        assertTrue(SignatureFieldDecoder.decodeSighting(frame("121F"), listOf(fleet)).none { it.id == "wheel" })
        assertTrue(SignatureFieldDecoder.decodeSighting(frame("12FF"), listOf(fleet)).none { it.id == "wheel" })
        assertEquals(
            "Center front",
            SignatureFieldDecoder.decodeSighting(frame("12001201"), listOf(fleet)).display("wheel"),
        )
        val withAccuracy = SignatureFieldDecoder.decodeSighting(frame("1102120A"), listOf(fleet))
        assertEquals("Axle 1 outer right", withAccuracy.display("wheel"))
        assertTrue(withAccuracy.none { it.id != "pressure" && it.id != "temperature" && it.id != "wheel" })
        assertEquals(
            "Axle 1 outer left",
            SignatureFieldDecoder.decodeSighting(frame("25AABB1207"), listOf(fleet)).display("wheel"),
        )
        assertEquals(
            "Axle 1 outer left",
            SignatureFieldDecoder.decodeSighting(frame("1207", indicators = "8000"), listOf(fleet)).display("wheel"),
        )
        assertTrue(SignatureFieldDecoder.decodeSighting(frame("220700"), listOf(fleet)).none { it.id == "wheel" })
        assertTrue(SignatureFieldDecoder.decodeSighting(frame("32AA"), listOf(fleet)).none { it.id == "wheel" })
        val seqLooksLikeWheel = SignatureFieldDecoder.decodeSighting(
            bleService("1860", "800C015500" + "12070000" + "00000000", fleet.id),
            listOf(fleet),
        )
        assertEquals("200 kPa", seqLooksLikeWheel.display("pressure"))
        assertTrue(seqLooksLikeWheel.none { it.id == "wheel" })
        assertTrue(
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C015580" + "80000000" + "00000000", fleet.id), listOf(fleet))
                .none { it.id == "wheel" },
        )
        assertTrue(SignatureFieldDecoder.decodeSighting(bleService("1860", "800C015500", fleet.id), listOf(fleet)).none { it.id == "wheel" })
        val schrader = DefaultCatalog.fleets().single { it.id == "fleet-schrader" }
        assertTrue(
            SignatureFieldDecoder.decodeSighting(bleService("1860", "800C0155001207" + "00000000" + "00000000", schrader.id), listOf(schrader))
                .isEmpty(),
        )
    }

    @Test
    fun catalogAranetLongFrameShowsReadings() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-aranet" }
        val rows = SignatureFieldDecoder.decodeSighting(
            ble(0x0702, "210e0401000c0f01ac04e301be272b5c022c011b019e", fleet.id),
            listOf(fleet),
        )
        assertEquals("1196 ppm", rows.display("co2"))
        assertEquals("24.15 °C", rows.display("temperature"))
        assertEquals("1017.4 hPa", rows.display("pressure"))
        assertEquals("43 %", rows.display("humidity"))
        assertEquals("92 %", rows.display("battery"))
        val other = SignatureFieldDecoder.decodeSighting(
            ble(0x0702, "f1000000000000000000000000000000", fleet.id),
            listOf(fleet),
        )
        assertTrue(other.isEmpty())
    }

    @Test
    fun catalogHearingAidSideAndFit() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-hearing-aid" }
        val right = SignatureFieldDecoder.decodeSighting(
            bleService("FDF0", "0103AABBCCDD", fleet.id),
            listOf(fleet),
        )
        assertEquals("Right", right.display("side"))
        assertEquals("Pair", right.display("fit"))
        assertEquals(2, right.size)
        val left = SignatureFieldDecoder.decodeSighting(
            bleService("FDF0", "0102AABBCCDD", fleet.id),
            listOf(fleet),
        )
        assertEquals("Left", left.display("side"))
        assertEquals("Pair", left.display("fit"))
        val single = SignatureFieldDecoder.decodeSighting(
            bleService("FDF0", "0100AABBCCDD", fleet.id),
            listOf(fleet),
        )
        assertEquals("Left", single.display("side"))
        assertEquals("Single aid", single.display("fit"))
        assertTrue(
            SignatureFieldDecoder.decodeSighting(
                bleService("FDF0", "0203AABBCCDD", fleet.id),
                listOf(fleet),
            ).isEmpty(),
        )
        assertTrue(
            SignatureFieldDecoder.decodeSighting(
                bleService("FDF0", "01", fleet.id),
                listOf(fleet),
            ).isEmpty(),
        )
    }

    @Test
    fun catalogAirthingsSerialIsTheAdvertisement() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-airthings" }
        val rows = SignatureFieldDecoder.decodeSighting(ble(0x0334, "78563412", fleet.id), listOf(fleet))
        assertEquals("305419896", rows.display("serial"))
        assertTrue(SignatureFieldDecoder.decodeSighting(ble(0x0334, "7856", fleet.id), listOf(fleet)).isEmpty())
    }

    @Test
    fun rotatingPayloadsStayBoundedAndARepeatKeepsTheParse() {
        val fleet = Fleet(
            id = "fleet-decode-cache",
            name = "Cache",
            decode = FleetDecode(
                source = DecodeSource.MANUFACTURER_DATA,
                fields = listOf(
                    DecodeField(
                        id = "n",
                        label = "N",
                        offset = 0,
                        type = DecodeType.U16,
                        endian = DecodeEndian.BE,
                    ),
                ),
            ),
        )
        fun row(i: Int) = SignatureFieldDecoder.decodeSighting(
            ble(1, "%04X".format(i), fleet.id),
            listOf(fleet),
        ).single()

        val kept = row(0)
        assertEquals("0", kept.display)
        assertSame(kept, row(0))

        var recent = kept
        for (i in 1..SignatureFieldDecoder.DECODE_CACHE_MAX) {
            val parsed = row(i)
            assertEquals(i.toString(), parsed.display)
            if (i == SignatureFieldDecoder.DECODE_CACHE_MAX) recent = parsed
        }
        assertEquals(SignatureFieldDecoder.DECODE_CACHE_MAX, SignatureFieldDecoder.decodeCacheSize())

        val newest = row(SignatureFieldDecoder.DECODE_CACHE_MAX + 1)
        assertEquals((SignatureFieldDecoder.DECODE_CACHE_MAX + 1).toString(), newest.display)
        assertEquals(SignatureFieldDecoder.DECODE_CACHE_MAX, SignatureFieldDecoder.decodeCacheSize())

        val again = row(0)
        assertEquals("0", again.display)
        assertNotSame(kept, again)
        assertSame(recent, row(SignatureFieldDecoder.DECODE_CACHE_MAX))
    }

    private fun List<DecodedFieldValue>.display(id: String): String =
        first { it.id == id }.display

    private fun List<DecodedFieldValue>.number(id: String): Double? =
        first { it.id == id }.number

    private fun wifiRid(dataHex: String, fleetId: String) = Sighting(
        key = "WIFI:60:60:1F:06:31:08",
        kind = RadioKind.WIFI,
        mac = "60:60:1F:06:31:08",
        name = "RID-1581F3YTDJ1D0031Z530",
        rssi = -80,
        rssiMin = -80,
        rssiMax = -80,
        channel = 6,
        frequencyMhz = 2437,
        vendor = null,
        randomized = false,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = setOf(fleetId),
        rssiHistory = emptyList(),
        presence = emptyList(),
        facts = RadioFacts(vendorIes = listOf(VendorIeRecord("FA:0B:BC", 0x0D, dataHex))),
    )

    private fun switchBot(serviceHex: String, mfgHex: String? = null, companyId: Int = 0x0969): Sighting {
        val row = bleService("FD3D", serviceHex, "fleet-switchbot")
        if (mfgHex == null) return row
        return row.copy(
            manufacturerId = companyId,
            manufacturerDataHex = mfgHex,
            facts = row.facts.copy(mfgRecords = listOf(MfgRecord(companyId, mfgHex))),
        )
    }

    private fun bleService(uuid: String, dataHex: String, fleetId: String) = Sighting(
        key = "BLE:AA:BB:CC:DD:EE:01",
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:01",
        name = "",
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 0,
        frequencyMhz = 2402,
        vendor = null,
        randomized = true,
        hiddenSsid = false,
        serviceUuids = listOf(uuid),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = setOf(fleetId),
        rssiHistory = emptyList(),
        presence = emptyList(),
        facts = RadioFacts(serviceData = listOf(ServiceDataRecord(uuid, dataHex))),
    )

    private fun ble(companyId: Int, dataHex: String, fleetId: String) = Sighting(
        key = "BLE:AA:BB:CC:DD:EE:01",
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:01",
        name = "",
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 0,
        frequencyMhz = 2402,
        vendor = null,
        randomized = true,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = companyId,
        manufacturerDataHex = dataHex,
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = setOf(fleetId),
        rssiHistory = emptyList(),
        presence = emptyList(),
        facts = RadioFacts(mfgRecords = listOf(MfgRecord(companyId, dataHex))),
    )
}
