package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogReplayTest {
    private val csvHeader =
        "timestamp,iso,kind,mac,name,rssi,channel,freq,oui,vendor,fleets,mfg,uuids,flags,raw,lat,lon,vendor_ie\n"

    @Test
    fun csvRowsMergeToOneRadio() {
        val log = csvHeader +
            "1000,iso,BLE,aa:bb:cc:dd:ee:01,Tag,-60,0,0,,Acme,,4C,,,AB12,,,\n" +
            "2000,iso,BLE,AA:BB:CC:DD:EE:01,Tag,-55,0,0,,Acme,,4C,,,AB12,,,\n"
        val radios = LogReplay.parse(log)
        assertEquals(1, radios.size)
        val r = radios[0]
        assertEquals("AA:BB:CC:DD:EE:01", r.mac)
        assertEquals("Tag", r.name)
        assertEquals(-55, r.rssi) // last row wins
        assertEquals(1000L, r.firstSeen)
        assertEquals(2000L, r.lastSeen)
        assertEquals(2, r.hits)
        assertEquals(0x4C, r.manufacturerId)
        assertEquals("AB12", r.manufacturerDataHex)
    }

    @Test
    fun csvKeepsLastGpsFixAndChannel() {
        fun row(
            rssi: String,
            ch: String,
            freq: String,
            lat: String,
            lon: String,
        ) = listOf(
            "2000", "iso", "WIFI", "00:11:22:33:44:55", "Cafe", rssi, ch, freq,
            "", "Acme", "", "", "", "", "", lat, lon, "",
        ).joinToString(",")
        val log = csvHeader +
            row("-80", "1", "2412", "", "") + "\n" +
            row("-70", "6", "2437", "37.5", "-122.1") + "\n"
        val r = LogReplay.parse(log).single()
        assertEquals(6, r.channel)
        assertEquals(2437, r.frequencyMhz)
        assertEquals(37.5, r.latitude!!, 0.0001)
        assertEquals(-122.1, r.longitude!!, 0.0001)
        assertTrue(r.hasPosition)
    }

    @Test
    fun lineKindReadsCsvAndJson() {
        val csv = listOf(
            "2000", "iso", "BLE", "AA:BB:CC:DD:EE:01", "Tag", "-50", "0", "0",
            "", "", "", "", "", "", "", "", "", "",
        ).joinToString(",")
        assertEquals(RadioKind.BLE, LogReplay.lineKind(csv, json = false))
        assertEquals("BLE:AA:BB:CC:DD:EE:01", LogReplay.lineKey(csv, json = false))
        assertEquals(RadioKind.WIFI, LogReplay.lineKind("""{"kind":"WIFI","mac":"00:11:22:33:44:55"}""", json = true))
        assertEquals(
            "WIFI:00:11:22:33:44:55",
            LogReplay.lineKey("""{"kind":"WIFI","mac":"001122334455"}""", json = true),
        )
        assertTrue(LogExportRadios.WIFI.matches(RadioKind.WIFI))
        assertTrue(!LogExportRadios.WIFI.matches(RadioKind.BLE))
        assertTrue(LogExportRadios.BOTH.matches(RadioKind.BLE))
    }

    @Test
    fun csvRoundTripToJsonlKeepsKindMacAndGps() {
        val csv = listOf(
            "2000", "iso", "WIFI", "00:11:22:33:44:55", "Cafe", "-70", "6", "2437",
            "", "Acme", "", "4C", "", "RAND", "AB", "37.5", "-122.1", "",
        ).joinToString(",")
        val json = LogReplay.csvRowToJson(csv)!!
        assertTrue(json.contains("\"kind\":\"WIFI\""))
        assertTrue(json.contains("\"mac\":\"00:11:22:33:44:55\""))
        assertTrue(json.contains("\"rand\":true"))
        val back = LogReplay.jsonRowToCsv(json)!!
        val cols = back.split(',')
        assertEquals("WIFI", cols[2])
        assertEquals("00:11:22:33:44:55", cols[3])
        assertEquals("37.500000", cols[15])
        assertEquals("-122.100000", cols[16])
        val hostile = LogReplay.jsonRowToCsv(
            """{"kind":"WIFI","mac":"00:11:22:33:44:55","name":"=cmd","vendor":"@sum","fleets":"ok","lat":37.5,"lon":-122.1}""",
        )!!
        val hostileCols = hostile.split(',')
        assertEquals("'=cmd", hostileCols[4])
        assertEquals("'@sum", hostileCols[9])
        assertEquals("-122.100000", hostileCols[16])
        assertTrue(cols[13].contains("RAND"))
    }

    @Test
    fun csvWithoutHeaderUsesDefaultLayout() {
        // A rotated part or a hand-cut excerpt has no header line.
        val log = "3000,iso,WIFI,00:11:22:33:44:55,CafeWiFi,-70,6,2437,,Cisco,,,,,,,\n"
        val radios = LogReplay.parse(log)
        assertEquals(1, radios.size)
        assertEquals(RadioKind.WIFI, radios[0].kind)
        assertEquals("CafeWiFi", radios[0].name)
        assertEquals(3000L, radios[0].firstSeen)
    }

    @Test
    fun jsonLinesParseAndMerge() {
        val log = """
            {"ts":500,"kind":"BLE","mac":"aa:bb:cc:dd:ee:02","name":"Buds","rssi":-48,"mfg":76,"rand":true}
            {"ts":900,"kind":"BLE","mac":"AA:BB:CC:DD:EE:02","rssi":-40,"uuids":"FE2C"}
        """.trimIndent()
        val radios = LogReplay.parse(log)
        assertEquals(1, radios.size)
        val r = radios[0]
        assertEquals("Buds", r.name)
        assertEquals(-40, r.rssi)
        assertEquals(listOf("FE2C"), r.serviceUuids)
        assertTrue(r.randomized)
        assertEquals(2, r.hits)
    }

    @Test
    fun junkLinesAreSkipped() {
        val log = csvHeader +
            "\n" +
            "garbage line with no commas that parses to nothing\n" +
            "1500,iso,NOPE,AA:BB:CC:DD:EE:03,X,-1,0,0,,,,,,,,,\n" +
            "1600,iso,BLE,AA:BB:CC:DD:EE:03,Real,-70,0,0,,,,,,,,,\n"
        val radios = LogReplay.parse(log)
        assertEquals(1, radios.size)
        assertEquals("Real", radios[0].name)
    }

    @Test
    fun flagsAndHiddenSurviveReplay() {
        val log = csvHeader +
            "1000,iso,WIFI,02:11:22:33:44:55,,-80,0,0,,,,,,RAND HIDDEN,,,,\n"
        val r = LogReplay.parse(log).single()
        assertTrue(r.randomized)
        assertTrue(r.hiddenSsid)
    }

    @Test
    fun emptyInputGivesEmptyList() {
        assertTrue(LogReplay.parse("").isEmpty())
        assertTrue(LogReplay.parse("\n\n").isEmpty())
    }

    @Test
    fun mfgFieldParsesHexFirst() {
        // "mfg" is written hex by the logger ("4C"); a bare digit string is still hex-parsed.
        val log = csvHeader +
            "1000,iso,BLE,AA:BB:CC:DD:EE:04,X,-50,0,0,,,,76,,,,,\n" +
            "2000,iso,BLE,AA:BB:CC:DD:EE:05,Y,-50,0,0,,,,4C,,,,,\n"
        val radios = LogReplay.parse(log).associateBy { it.mac }
        assertEquals(0x76, radios.getValue("AA:BB:CC:DD:EE:04").manufacturerId)
        assertEquals(0x4C, radios.getValue("AA:BB:CC:DD:EE:05").manufacturerId)
    }

    @Test
    fun nullJsonMfgStaysNull() {
        val log = """{"ts":1,"kind":"BLE","mac":"AA:BB:CC:DD:EE:06","mfg":null}"""
        assertNull(LogReplay.parse(log).single().manufacturerId)
    }

    @Test
    fun advertisementFieldKeepsTheBytesThePhoneStored() {
        val advertisement = "AB".repeat(200)
        assertEquals(400, advertisement.length)
        assertEquals(advertisement, LogReplay.advertisementField(advertisement, "FFEE"))
        assertEquals("FFEE", LogReplay.advertisementField("", "FFEE"))
        assertEquals("A".repeat(1024), LogReplay.advertisementField("A".repeat(2000), "FF"))
        assertEquals("B".repeat(512), LogReplay.manufacturerField("B".repeat(900)))
    }

    @Test
    fun newLogKeepsManufacturerPayloadApartFromTheAdvertisement() {
        val advertisement = "0C".repeat(120)
        val log = """{"ts":1,"kind":"BLE","mac":"AA:BB:CC:DD:EE:07","raw":"$advertisement","mfg_hex":"AB12"}"""
        assertEquals("AB12", LogReplay.parse(log).single().manufacturerDataHex)
        val csv = LogReplay.jsonRowToCsv(log)!!
        val cols = csv.split(',')
        assertEquals(advertisement, cols[14])
        assertEquals("AB12", cols[18])
        assertEquals("", cols[19])
        assertEquals("", cols[20])
        assertEquals("", cols[21])
    }

    @Test
    fun emptyManufacturerFieldDoesNotTreatTheAdvertisementAsPayload() {
        val advertisement = "0D".repeat(40)
        val log = """{"ts":1,"kind":"BLE","mac":"AA:BB:CC:DD:EE:08","raw":"$advertisement","mfg_hex":""}"""
        assertEquals("", LogReplay.parse(log).single().manufacturerDataHex)
    }

    @Test
    fun olderLogStillReadsRawAsManufacturerPayload() {
        val log = """{"ts":1,"kind":"BLE","mac":"AA:BB:CC:DD:EE:09","raw":"AB12"}"""
        assertEquals("AB12", LogReplay.parse(log).single().manufacturerDataHex)
        val csv = LogReplay.jsonRowToCsv(log)!!
        val cols = csv.split(',')
        assertEquals("AB12", cols[18])
        assertEquals("", cols[21])
    }

    @Test
    fun advertisementOnTheLoggedHearStaysThatHear() {
        val obj = org.json.JSONObject()
            .put("ts", 1)
            .put("kind", "BLE")
            .put("mac", "AA:BB:CC:DD:EE:0D")
        LogReplay.putAdvertisement(
            obj,
            RadioFacts(
                advertisingSid = 0,
                legacyAdvertising = false,
                advertisementCutShort = false,
            ),
        )
        val csv = LogReplay.jsonRowToCsv(obj.toString())!!
        val cols = csv.split(',')
        assertEquals("0", cols[19])
        assertEquals("extended", cols[20])
        assertEquals("complete", cols[21])
        val header = LogReplay.DEFAULT_CSV_HEADER + listOf("mfg_hex", "adv_sid", "adv_type", "adv_data")
        val back = LogReplay.csvRowToJson(csv, header)!!
        assertTrue(back.contains("\"adv_sid\":0"))
        assertTrue(back.contains("\"adv_legacy\":false"))
        assertTrue(back.contains("\"adv_truncated\":false"))
        val cut = org.json.JSONObject()
            .put("kind", "BLE")
            .put("mac", "AA:BB:CC:DD:EE:0E")
        LogReplay.putAdvertisement(
            cut,
            RadioFacts(advertisingSid = 3, legacyAdvertising = true, advertisementCutShort = true),
        )
        val cutCols = LogReplay.jsonRowToCsv(cut.toString())!!.split(',')
        assertEquals("3", cutCols[19])
        assertEquals("legacy", cutCols[20])
        assertEquals("cut short", cutCols[21])
        val quiet = org.json.JSONObject().put("kind", "WIFI").put("mac", "00:11:22:33:44:55")
        LogReplay.putAdvertisement(quiet, RadioFacts())
        assertFalse(quiet.has("adv_sid"))
        val quietCols = LogReplay.jsonRowToCsv(quiet.toString())!!.split(',')
        assertEquals("", quietCols[19])
        assertEquals("", quietCols[20])
        assertEquals("", quietCols[21])
        assertEquals("", quietCols[22])
        assertEquals("", quietCols[23])
        assertEquals("", quietCols[24])
        assertEquals("", quietCols[25])
        assertEquals("", quietCols[26])
    }

    @Test
    fun loggedHearKeepsPhyConnectableTxAndPeriodic() {
        val obj = org.json.JSONObject()
            .put("kind", "BLE")
            .put("mac", "AA:BB:CC:DD:EE:11")
        LogReplay.putAdvertisement(
            obj,
            RadioFacts(
                primaryPhy = "LE 1M",
                secondaryPhy = RadioFacts.PHY_UNUSED,
                connectable = false,
                scanTxPowerDbm = 0,
                txPowerDbm = -8,
                periodicIntervalMs = 101.25,
            ),
        )
        assertEquals("LE 1M", obj.getString("adv_phy"))
        assertEquals("unused", obj.getString("adv_phy2"))
        assertFalse(obj.getBoolean("adv_connectable"))
        assertEquals(0, obj.getInt("adv_tx"))
        assertEquals(101.25, obj.getDouble("adv_periodic"), 0.001)
        val csv = LogReplay.jsonRowToCsv(obj.toString())!!
        val cols = csv.split(',')
        assertEquals("LE 1M", cols[22])
        assertEquals("unused", cols[23])
        assertEquals("no", cols[24])
        assertEquals("0", cols[25])
        assertEquals("101.25", cols[26])
        val header = LogReplay.DEFAULT_CSV_HEADER + listOf(
            "mfg_hex", "adv_sid", "adv_type", "adv_data",
            "adv_phy", "adv_phy2", "adv_connectable", "adv_tx", "adv_periodic",
        )
        val back = LogReplay.csvRowToJson(csv, header)!!
        assertTrue(back.contains("\"adv_phy\":\"LE 1M\""))
        assertTrue(back.contains("\"adv_phy2\":\"unused\""))
        assertTrue(back.contains("\"adv_connectable\":false"))
        assertTrue(back.contains("\"adv_tx\":0"))
        assertTrue(back.contains("101.25"))
        val payloadOnly = org.json.JSONObject().put("kind", "BLE").put("mac", "AA:BB:CC:DD:EE:12")
        LogReplay.putAdvertisement(
            payloadOnly,
            RadioFacts(txPowerDbm = -8, connectable = true, primaryPhy = "LE Coded"),
        )
        assertFalse(payloadOnly.has("adv_tx"))
        assertFalse(payloadOnly.has("adv_phy2"))
        assertTrue(payloadOnly.getBoolean("adv_connectable"))
        assertEquals("LE Coded", payloadOnly.getString("adv_phy"))
        val payloadCols = LogReplay.jsonRowToCsv(payloadOnly.toString())!!.split(',')
        assertEquals("LE Coded", payloadCols[22])
        assertEquals("", payloadCols[23])
        assertEquals("yes", payloadCols[24])
        assertEquals("", payloadCols[25])
        assertEquals("", payloadCols[26])
        val even = org.json.JSONObject()
        LogReplay.putAdvertisement(even, RadioFacts(periodicIntervalMs = 100.0))
        assertEquals("100", LogReplay.advertisementCsvCells(even)[7])
    }

    @Test
    fun loggedHearKeepsElapsedTimeScanRecordAndRawPeriodicUnits() {
        val elapsed = "9223372036854775807"
        val obj = org.json.JSONObject()
            .put("kind", "BLE")
            .put("mac", "AA:BB:CC:DD:EE:13")
        LogReplay.putAdvertisement(
            obj,
            RadioFacts(
                elapsedNs = elapsed,
                scanRecordPresent = false,
                periodicIntervalMs = 101.25,
                periodicIntervalRaw = 81,
            ),
        )
        val text = obj.toString()
        assertTrue(text.contains("\"adv_elapsed_ns\":\"$elapsed\""))
        assertFalse(obj.getBoolean("adv_record"))
        assertEquals(81, obj.getInt("adv_periodic_raw"))
        assertEquals(101.25, obj.getDouble("adv_periodic"), 0.001)
        val csv = LogReplay.jsonRowToCsv(obj.toString())!!
        val cols = csv.split(',')
        assertEquals(elapsed, cols[27])
        assertEquals("no", cols[28])
        assertEquals("81", cols[29])
        val header = LogReplay.DEFAULT_CSV_HEADER + listOf(
            "mfg_hex", "adv_sid", "adv_type", "adv_data",
            "adv_phy", "adv_phy2", "adv_connectable", "adv_tx", "adv_periodic",
            "adv_elapsed_ns", "adv_record", "adv_periodic_raw",
        )
        val back = LogReplay.csvRowToJson(csv, header)!!
        assertTrue(back.contains("\"adv_elapsed_ns\":\"$elapsed\""))
        assertTrue(back.contains("\"adv_record\":false"))
        assertTrue(back.contains("\"adv_periodic_raw\":81"))
        val present = org.json.JSONObject()
        LogReplay.putAdvertisement(present, RadioFacts(scanRecordPresent = true, elapsedNs = "0"))
        assertTrue(present.getBoolean("adv_record"))
        assertEquals("0", present.getString("adv_elapsed_ns"))
        assertEquals("yes", LogReplay.advertisementCsvCells(present)[9])
        assertEquals("0", LogReplay.advertisementCsvCells(present)[8])
        val quiet = org.json.JSONObject().put("kind", "WIFI").put("mac", "00:11:22:33:44:66")
        LogReplay.putAdvertisement(quiet, RadioFacts())
        assertFalse(quiet.has("adv_elapsed_ns"))
        assertFalse(quiet.has("adv_record"))
        assertFalse(quiet.has("adv_periodic_raw"))
        val quietCols = LogReplay.jsonRowToCsv(quiet.toString())!!.split(',')
        assertEquals("", quietCols[27])
        assertEquals("", quietCols[28])
        assertEquals("", quietCols[29])
        val session = RadioFacts(elapsedNs = elapsed, scanRecordPresent = false, periodicIntervalRaw = 81)
            .merge(RadioFacts(elapsedNs = "1", scanRecordPresent = true, periodicIntervalRaw = 6))
        assertEquals(null, session.elapsedNs)
        assertEquals(null, session.scanRecordPresent)
        assertEquals(null, session.periodicIntervalRaw)
    }

    @Test
    fun shortOlderCsvRowKeepsRawWhenTheNewHeaderHasNoMfgHexCell() {
        val header = csvHeader.trim() + ",mfg_hex\n"
        val log = header + "1000,iso,BLE,AA:BB:CC:DD:EE:0A,Tag,-60,0,0,,Acme,,4C,,,AB12,,,\n"
        assertEquals("AB12", LogReplay.parse(log).single().manufacturerDataHex)
    }

    @Test
    fun bluetoothChannelAndFrequencyStayBlank() {
        assertEquals("", LogReplay.csvChannel(RadioKind.BLE, 0))
        assertEquals("", LogReplay.csvFreq(RadioKind.BLE, 0))
        assertEquals("6", LogReplay.csvChannel(RadioKind.WIFI, 6))
        assertEquals("2437", LogReplay.csvFreq(RadioKind.WIFI, 2437))
        val blank = """{"ts":1,"kind":"BLE","mac":"AA:BB:CC:DD:EE:0B","channel":null,"freq":null,"rssi":-60}"""
        val radio = LogReplay.parse(blank).single()
        assertEquals(0, radio.channel)
        assertEquals(0, radio.frequencyMhz)
        assertEquals(-60, radio.rssi)
        val csv = LogReplay.jsonRowToCsv(blank)!!
        val cols = csv.split(',')
        assertEquals("", cols[6])
        assertEquals("", cols[7])
        val back = LogReplay.csvRowToJson(csv)!!
        assertTrue(back.contains("\"channel\":null") || back.contains("\"channel\": null"))
        val old = """{"ts":1,"kind":"BLE","mac":"AA:BB:CC:DD:EE:0C","channel":0,"freq":2402}"""
        val oldCols = LogReplay.jsonRowToCsv(old)!!.split(',')
        assertEquals("0", oldCols[6])
        assertEquals("2402", oldCols[7])
    }
}
