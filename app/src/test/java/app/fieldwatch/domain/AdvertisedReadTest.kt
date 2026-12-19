package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvertisedReadTest {
    @Test
    fun xiaomiReadsTemperatureAndHumidity() {
        val fields = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "40200000010D1004D200C201"))
        assertEquals("21.0 °C", value(fields, "Temperature"))
        assertEquals("45.0%", value(fields, "Humidity"))
    }

    @Test
    fun xiaomiEncryptedSaysSoAndDoesNotInventAReading() {
        val fields = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "0800000000"))
        assertEquals("Encrypted. The reading is not shown.", value(fields, "Xiaomi"))
        assertTrue(fields.none { it.label == "Temperature" || it.label == "Humidity" })
        assertTrue(AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "C020000000")).isEmpty())
        assertTrue(AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "4010000001")).isEmpty())
        assertTrue(fields.none { it.label == "Model" })
    }

    @Test
    fun xiaomiNamesAKnownModelAndStillHidesAnEncryptedReading() {
        val named = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "40205B0501"))
        assertEquals("LYWSD03MMC", value(named, "Model"))
        assertTrue(named.none { it.label == "Temperature" || it.label == "Humidity" })

        val encrypted = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "08005B0500"))
        assertEquals("LYWSD03MMC", value(encrypted, "Model"))
        assertEquals("Encrypted. The reading is not shown.", value(encrypted, "Xiaomi"))
        assertTrue(encrypted.none { it.label == "Temperature" || it.label == "Humidity" })

        val unknownEncrypted = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "0800FFFF00"))
        assertEquals("Encrypted. The reading is not shown.", value(unknownEncrypted, "Xiaomi"))
        assertTrue(unknownEncrypted.none { it.label == "Model" })

        assertTrue(AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "4020FFFF01")).none { it.label == "Model" })
        val shortHeader = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE95", "40105B0501"))
        assertEquals("LYWSD03MMC", value(shortHeader, "Model"))
        assertTrue(shortHeader.none { it.label == "Temperature" || it.label == "Humidity" })
    }

    @Test
    fun fastPairBatteryShowsLeftRightAndCase() {
        val fields = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE2C", "00335046E4"))
        assertTrue(value(fields, "Google Fast Pair").contains("Already paired"))
        assertTrue(value(fields, "Google Fast Pair").contains("battery level"))
        assertEquals("80%", value(fields, "Fast Pair left"))
        assertEquals("70%", value(fields, "Fast Pair right"))
        assertEquals("100%, charging", value(fields, "Fast Pair case"))
    }

    @Test
    fun fastPairAccountKeyFilterAddsNoBattery() {
        val fields = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE2C", "01020304050607"))
        assertTrue(fields.single().value.contains("Already paired"))
        val one = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE2C", "00317F"))
        assertTrue(one.none { it.label.startsWith("Fast Pair ") })
        val right = AdvPayloadDecoder.decodeService(ServiceDataRecord("FE2C", "00237F32"))
        assertEquals("50%", value(right, "Fast Pair right"))
        assertTrue(right.none { it.label == "Fast Pair left" })
    }

    @Test
    fun eddystoneTelemetryShowsTheNumbers() {
        val fields = AdvPayloadDecoder.decodeService(
            ServiceDataRecord("FEAA", "20000CE416000000000A00000064"),
        )
        assertEquals("3300 mV", value(fields, "Voltage"))
        assertEquals("22.0 °C", value(fields, "Temperature"))
        assertEquals("10", value(fields, "Advertisement count"))
        assertEquals("10 seconds", value(fields, "Uptime"))
        val unread = AdvPayloadDecoder.decodeService(ServiceDataRecord("FEAA", "200000008000"))
        assertEquals(
            "Telemetry. Battery and temperature are not reported.",
            value(unread, "Eddystone-TLM"),
        )
        val version = AdvPayloadDecoder.decodeService(ServiceDataRecord("FEAA", "2001"))
        assertTrue(value(version, "Eddystone-TLM").contains("not read"))
    }

    @Test
    fun batteryServiceKeepsAPercentInRange() {
        assertEquals("80%", value(AdvPayloadDecoder.decodeService(ServiceDataRecord("180F", "50")), "Battery"))
        assertTrue(AdvPayloadDecoder.decodeService(ServiceDataRecord("180F", "65")).isEmpty())
        assertTrue(AdvPayloadDecoder.decodeService(ServiceDataRecord("180F", "5001")).isEmpty())
    }

    @Test
    fun envSensingReadsBothThermometerLayouts() {
        val pvvx = AdvPayloadDecoder.decodeService(
            ServiceDataRecord("181A", "000000000000FC087C15800C5A0000"),
        )
        assertEquals("23.00 °C", value(pvvx, "Temperature"))
        assertEquals("55.00%", value(pvvx, "Humidity"))
        assertEquals("3200 mV", value(pvvx, "Voltage"))
        assertEquals("90%", value(pvvx, "Battery"))
        val atc = AdvPayloadDecoder.decodeService(
            ServiceDataRecord("181A", "00000000000000C837500C8000"),
        )
        assertEquals("20.0 °C", value(atc, "Temperature"))
        assertEquals("55%", value(atc, "Humidity"))
        assertEquals("80%", value(atc, "Battery"))
        assertEquals("3200 mV", value(atc, "Voltage"))
    }

    @Test
    fun airPlayKeepsTheSentenceAndAddsTheAddress() {
        val fields = AdvPayloadDecoder.decodeManufacturer(MfgRecord(0x004C, "090611040A00020A"))
        val text = value(fields, "AirPlay Target")
        assertTrue(text.contains("This device is an AirPlay target, such as a speaker or Apple TV."))
        assertTrue(text.contains("Address 10.0.2.10."))
        assertTrue(text.contains("Configuration 4."))
        val short = AdvPayloadDecoder.decodeManufacturer(MfgRecord(0x004C, "090100"))
        assertTrue(value(short, "AirPlay Target").contains("AirPlay target"))
        assertFalse(value(short, "AirPlay Target").contains("Address"))
        val masked = AdvPayloadDecoder.decodeManufacturer(MfgRecord(0x004C, "090611040A00020A"), demo = true)
        assertTrue(value(masked, "AirPlay Target").contains("Address masked."))
        assertFalse(value(masked, "AirPlay Target").contains("10.0.2.10"))
    }

    @Test
    fun airPrintShowsAnIpv4MappedAddressAsIpv4() {
        val mapped = "03" + "16" + "00".repeat(15) + "FFFF" + "0A010203" + "00"
        val fields = AdvPayloadDecoder.decodeManufacturer(MfgRecord(0x004C, mapped))
        assertEquals("Address 10.1.2.3.", value(fields, "AirPrint"))
        assertFalse(value(fields, "AirPrint").contains("ffff"))
        val v6 = "03" + "16" + "0000000000" + "20010DB8000000000000000000000001" + "00"
        assertEquals("Address 2001:db8::1.", value(AdvPayloadDecoder.decodeManufacturer(MfgRecord(0x004C, v6)), "AirPrint"))
        val short = AdvPayloadDecoder.decodeManufacturer(MfgRecord(0x004C, "030100"))
        assertEquals("Payload", short.last().label)
    }

    @Test
    fun carKeyIsOneLineAndOneChip() {
        val uuidOnly = radio(uuids = listOf("FFF5"))
        assertEquals(
            "Car key advertisement. The payload is not public.",
            value(AdvertisedRead.detailFields(uuidOnly, false), "Car key"),
        )
        val both = radio(uuids = listOf("FFF5"), service = listOf(ServiceDataRecord("FFF5", "AA")))
        assertTrue(AdvertisedRead.detailFields(both, false).isEmpty())
        val text = DeviceDetailText.build(both, emptyList())
        assertEquals(1, text.split("Car key advertisement").size - 1)
        val chips = uuidOnly.withLiveDecode(emptyList()).liveDecode
        assertEquals("Car key", chips.single().text)
        assertTrue(chips.single().emphasis)
    }

    @Test
    fun indoorPositionOmitsAnUnsetCoordinate() {
        val page = AdvertisedRead.detailFields(radio(raw = "0A250100000040000000C0"), false)
        assertEquals("45.00000, -90.00000", value(page, "Coordinates"))
        val masked = AdvertisedRead.detailFields(radio(raw = "0A250100000040000000C0"), true)
        assertEquals("masked", value(masked, "Coordinates"))
        assertTrue(AdvertisedRead.detailFields(radio(raw = "02250100"), false).isEmpty())
        val local = AdvertisedRead.detailFields(radio(raw = "0625030C00F6FF"), false)
        assertEquals("1.2 m north, 1.0 m west", value(local, "Local position"))
    }

    @Test
    fun meshSetupIsAChipAndTheNetworkIdStaysOff() {
        val open = radio(raw = "142B00" + "11".repeat(16) + "0801")
        val fields = AdvertisedRead.detailFields(open, false)
        assertEquals("This device is offering itself to a Bluetooth mesh.", value(fields, "Mesh setup"))
        assertEquals("11111111-1111-1111-1111-111111111111", value(fields, "Mesh device"))
        assertEquals("Other, On the box", value(fields, "Setup methods"))
        assertEquals("masked", value(AdvertisedRead.detailFields(open, true), "Mesh device"))
        val chips = open.withLiveDecode(emptyList()).liveDecode
        assertEquals("Mesh setup", chips.single().text)
        assertTrue(chips.single().emphasis)
        val secure = radio(raw = "172B0100" + "AA".repeat(8) + "00000000" + "BB".repeat(8))
        val quiet = AdvertisedRead.detailFields(secure, false)
        assertEquals("A mesh network is advertising.", value(quiet, "Bluetooth mesh"))
        assertTrue(quiet.none { it.value.contains("AA") || it.value.contains("BB") })
        assertTrue(secure.withLiveDecode(emptyList()).liveDecode.isEmpty())
    }

    @Test
    fun broadcastNameAndProgramStayOffTheLiveList() {
        val name = AdvertisedRead.detailFields(radio(raw = "0530476174FF"), false)
        assertEquals("Gat?", value(name, "Broadcast name"))
        val program = AdvPayloadDecoder.decodeService(ServiceDataRecord("1856", "010605034E657773"))
        assertEquals("Encrypted.", value(program, "Broadcast"))
        assertEquals("News", value(program, "Program"))
        val id = AdvPayloadDecoder.decodeService(ServiceDataRecord("1852", "785634"))
        assertEquals("345678", value(id, "Broadcast ID"))
        val radio = radio(
            service = listOf(ServiceDataRecord("1856", "010605034E657773")),
            raw = "0530476174FF",
        )
        assertTrue(radio.withLiveDecode(emptyList()).liveDecode.isEmpty())
    }

    @Test
    fun thermometerReadingsStayOffTheLiveList() {
        val radio = radio(service = listOf(ServiceDataRecord("FE95", "40200000010D1004D200C201")))
        assertTrue(radio.withLiveDecode(emptyList()).liveDecode.isEmpty())
        assertTrue(DeviceDetailText.build(radio, emptyList()).contains("Temperature: 21.0 °C"))
    }

    private fun value(fields: List<AdvPayloadDecoder.Field>, label: String): String =
        fields.first { it.label == label }.value

    private fun radio(
        uuids: List<String> = emptyList(),
        service: List<ServiceDataRecord> = emptyList(),
        raw: String = "",
    ): Sighting = Sighting(
        key = "BLE:AA:BB:CC:DD:EE:99",
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:99",
        name = "",
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 0,
        frequencyMhz = 0,
        vendor = null,
        randomized = false,
        hiddenSsid = false,
        serviceUuids = uuids,
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = raw,
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
        facts = RadioFacts(serviceData = service),
    )
}
