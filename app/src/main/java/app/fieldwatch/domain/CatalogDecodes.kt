package app.fieldwatch.domain

/**
 * Stock [Fleet.decode] maps for catalog BLE signatures whose advertisement
 * layout is published (vendor docs or ASTM/OpenDroneID). Identity match stays
 * on [Fleet.rules]; this is parse-only on detail and reports.
 *
 * Encrypted or connect/GATT-only payloads (modern Fitbit GATT, Find My tags)
 * are intentionally omitted. Older Fitbit ads still do not carry steps.
 */
internal object CatalogDecodes {
    /** SwitchBot device type, service-data byte 0 with bit 7 cleared. OpenWonderLabs device-type table. */
    private val SWITCHBOT_TYPES = mapOf(
        "72" to "Bot",
        "84" to "Meter", "116" to "Meter",
        "105" to "Meter Plus", "73" to "Meter Plus",
        "52" to "Meter Pro", "20" to "Meter Pro",
        "53" to "Meter Pro CO2", "21" to "Meter Pro CO2",
        "119" to "Indoor/Outdoor Thermo-Hygrometer", "87" to "Indoor/Outdoor Thermo-Hygrometer",
        "101" to "Humidifier", "69" to "Humidifier",
        "99" to "Curtain", "67" to "Curtain",
        "123" to "Curtain 3", "91" to "Curtain 3",
        "115" to "Motion Sensor", "83" to "Motion Sensor",
        "100" to "Contact Sensor", "68" to "Contact Sensor",
        "117" to "Color Bulb", "85" to "Color Bulb",
        "114" to "LED Strip Light", "82" to "LED Strip Light",
        "113" to "Ceiling Light", "81" to "Ceiling Light",
        "110" to "Ceiling Light Pro", "78" to "Ceiling Light Pro",
        "111" to "Smart Lock", "79" to "Smart Lock",
        "103" to "Plug Mini (US)", "71" to "Plug Mini (US)",
        "106" to "Plug Mini (JP)", "74" to "Plug Mini (JP)",
        "118" to "Hub 2", "86" to "Hub 2",
        "35" to "Evaporative Humidifier", "3" to "Evaporative Humidifier",
        "36" to "Smart Lock Pro", "4" to "Smart Lock Pro",
        "120" to "Blind Tilt", "88" to "Blind Tilt",
        "38" to "Water Leak Detector", "6" to "Water Leak Detector",
        "121" to "Keypad", "89" to "Keypad",
        "60" to "Relay Switch 1PM", "28" to "Relay Switch 1PM",
        "59" to "Relay Switch 1", "27" to "Relay Switch 1",
        "98" to "Remote", "66" to "Remote",
        "7" to "Universal Remote", "39" to "Universal Remote",
        "44" to "Roller Shade", "12" to "Roller Shade",
        "37" to "HubMini Matter", "5" to "HubMini Matter",
        "126" to "Circulator Fan", "94" to "Circulator Fan",
        "46" to "Robot Vacuum K20+ Pro", "15" to "Robot Vacuum K20+ Pro",
        "122" to "Floor Cleaning Robot S10", "90" to "Floor Cleaning Robot S10",
        "51" to "Robot Vacuum K10+ Pro Combo", "19" to "Robot Vacuum K10+ Pro Combo",
        "125" to "Mini Robot Vacuum K10+", "93" to "Mini Robot Vacuum K10+",
        "40" to "Mini Robot Vacuum K10+ Pro", "8" to "Mini Robot Vacuum K10+ Pro",
        "42" to "Air Purifier (US)", "10" to "Air Purifier (US)",
        "43" to "Air Purifier (JP)", "11" to "Air Purifier (JP)",
        "55" to "Air Purifier Table (US)", "23" to "Air Purifier Table (US)",
        "56" to "Air Purifier Table (JP)", "24" to "Air Purifier Table (JP)",
        "45" to "Smart Lock Lite", "13" to "Smart Lock Lite",
        "62" to "Garage Door Opener", "30" to "Garage Door Opener",
        "61" to "Relay Switch 2PM", "29" to "Relay Switch 2PM",
        "63" to "Plug Mini (EU)", "31" to "Plug Mini (EU)",
    )

    private val GOPRO_MODELS = mapOf(
        "55" to "HERO9 Black",
        "57" to "HERO10 Black",
        "58" to "HERO11 Black",
        "60" to "HERO11 Black Mini",
        "62" to "HERO12 Black",
        "64" to "MAX 2",
        "65" to "HERO13 Black",
        "66" to "HERO (2024)",
        "69" to "MISSION 1 Pro",
        "70" to "LIT HERO",
        "71" to "MISSION 1",
    )

    private val DJI_MODELS = mapOf(
        "6" to "Osmo Action 1",
        "16" to "Osmo Action 2",
        "18" to "Osmo Action 3",
        "20" to "Osmo Action 4",
        "21" to "Osmo Action 5 Pro",
        "23" to "Osmo 360",
        "24" to "Osmo Action 6",
        "25" to "Osmo Nano",
        "32" to "Osmo Pocket 3",
        "33" to "Osmo Pocket 4",
        "34" to "Osmo Pocket 4 Pro",
        "112" to "Mavic 3",
        "126" to "Neo 2",
        // Power2000-1006HZ, 2026-10-04. u16 LE 0x1194. The name selects the row.
        "4500" to "Power 2000",
    )

    /**
     * OpenWeave NestWeaveProductId (16-bit). Retail names where the
     * codename is published; otherwise the Nest internal name.
     */
    private val NEST_WEAVE_PRODUCTS = mapOf(
        "1" to "Nest Learning Thermostat (1st/2nd)",
        "2" to "Nest Learning Thermostat (1st/2nd) backplate",
        "3" to "Nest Learning Thermostat (3rd)",
        "4" to "Nest Learning Thermostat (3rd) backplate",
        "5" to "Nest Protect (1st gen)",
        "6" to "Nest Heat Link backplate",
        "7" to "Nest Heat Link",
        "8" to "Nest Pinna",
        "9" to "Nest Protect (2nd gen)",
        "10" to "Nest Learning Thermostat (3rd, EU)",
        "11" to "Nest Learning Thermostat (3rd, EU) backplate",
        "12" to "Nest Flintstone",
        "13" to "Nest Cam IQ indoor",
        "14" to "Nest Hello",
        "15" to "Nest Heat Link (2nd)",
        "16" to "Nest Cam IQ outdoor",
        "17" to "Nest Quartz2",
        "18" to "Nest Black Quartz",
        "19" to "Nest Detect",
        "20" to "Nest Guard",
        "21" to "Nest Guard backplate",
        "22" to "Nest Antigua",
        "23" to "Nest Rose Quartz",
        "24" to "Nest Moonstone",
        "26" to "Nest Kryptonite",
    )

    private val NEST_WEAVE_VENDORS = mapOf(
        "9050" to "Nest Labs",
        "59175" to "Yale",
    )

    /** Ruuvi Innovations 0x0499 Data Format 5 (RAWv2). Official docs. */
    val ruuvi: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0499,
        fields = listOf(
            u8("format", "Format", 0),
            i16be("temperature", "Temperature", 1, scale = 0.005, unit = "°C", gate = eq(0, "05")),
            u16be("humidity", "Humidity", 3, scale = 0.0025, unit = "%", gate = eq(0, "05")),
            u16be("pressure", "Pressure", 5, scale = 0.01, offsetAdd = 500.0, unit = "hPa", gate = eq(0, "05")),
            i16be("acc_x", "Accel X", 7, scale = 0.001, unit = "g", gate = eq(0, "05")),
            i16be("acc_y", "Accel Y", 9, scale = 0.001, unit = "g", gate = eq(0, "05")),
            i16be("acc_z", "Accel Z", 11, scale = 0.001, unit = "g", gate = eq(0, "05")),
            bits(
                "battery", "Battery", 13, length = 2, bitOffset = 5, bitWidth = 11,
                endian = DecodeEndian.BE, scale = 1.0, offsetAdd = 1600.0, unit = "mV",
                gate = eq(0, "05"),
            ),
            bits(
                "tx_power", "TX power", 13, length = 2, bitOffset = 0, bitWidth = 5,
                endian = DecodeEndian.BE, scale = 2.0, offsetAdd = -40.0, unit = "dBm",
                gate = eq(0, "05"),
            ),
            u8("movement", "Movement", 15, gate = eq(0, "05")),
            u16be("sequence", "Sequence", 16, gate = eq(0, "05")),
            mac("mac", "MAC in payload", 18, gate = eq(0, "05")),
        ) + ruuviRawV1(),
    )

    /**
     * ASTM F3411 / OpenDroneID on UUID 0xFFFA.
     * Service data: 0x0D app code, counter, then a 25-byte message.
     * Type-specific fields are gated on protocol versions 0–2 (F3411).
     * Older protocol bytes still show app code, counter, and message type.
     */
    val remoteId: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FFFA",
        fields = buildList {
            add(u8("app", "App code", 0, enumLabels = mapOf("13" to "Open Drone ID")))
            add(u8("counter", "Counter", 1))
            add(
                bits(
                    "msg_type", "Message", 2, bitOffset = 4, bitWidth = 4,
                    enumLabels = mapOf(
                        "0" to "Basic ID",
                        "1" to "Location",
                        "2" to "Auth",
                        "3" to "Self ID",
                        "4" to "System",
                        "5" to "Operator ID",
                        "15" to "Message pack",
                    ),
                ),
            )
            add(bits("proto", "Protocol", 2, bitOffset = 0, bitWidth = 4))
            addAll(forMessageType(0, basicIdFields()))
            addAll(forMessageType(1, locationFields()))
            addAll(forMessageType(3, selfIdFields()))
            addAll(forMessageType(4, systemFields()))
            addAll(forMessageType(5, operatorIdFields()))
        },
    )

    /** Blue Maestro Tempo Disc / Disc Mini-Maxi. Official advertisement API. */
    val blueMaestro: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0133,
        fields = listOf(
            u8("version", "Version", 0),
            u8("battery", "Battery", 1, unit = "%"),
            u16be("interval", "Log interval", 2, unit = "s"),
            u16be("logs", "Stored logs", 4),
            i16be("temperature", "Temperature", 6, scale = 0.1, unit = "°C"),
            u16be("humidity", "Humidity", 8, scale = 0.1, unit = "%", gate = eq(0, "17")),
        ),
    )

    /** Open GoPro BLE advertisement. Company id 0x02F2 is GoPro, Inc. On-air bytes are F2 02. */
    val gopro: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x02F2,
        fields = listOf(
            u8("schema", "Schema", 0),
            bits("awake", "Processor", 1, bitOffset = 0, bitWidth = 1, enumLabels = onOff("asleep", "awake")),
            bits("wifi_ap", "Wi-Fi AP", 1, bitOffset = 1, bitWidth = 1, enumLabels = onOff("off", "on")),
            bits("pairing", "Pairing", 1, bitOffset = 2, bitWidth = 1, enumLabels = onOff("no", "yes")),
            bits("new_media", "New media", 1, bitOffset = 4, bitWidth = 1, enumLabels = onOff("no", "yes")),
            u8("model", "Model", 2, enumLabels = GOPRO_MODELS),
            bits("offload", "Media offload", 11, bitOffset = 0, bitWidth = 1, enumLabels = onOff("no", "available")),
        ),
    )

    /**
     * Govee hygrometers. Company ID is empty so both 0xEC88 (H5074/H5075)
     * and 0x0001 (H5100/H5102/H5174/…) records are tried. Lights usually
     * have no matching length. H5075 starts 00; H510x packed ads start 01.
     */
    val govee: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = null,
        fields = buildList {
            addAll(goveeH5074())
            addAll(goveeH5075(lenEq(5, eq(0, "00"))))
            addAll(goveeH5075(lenEq(6, eq(0, "00"))))
            addAll(goveeH510x(lenEq(6, eq(0, "01"))))
            addAll(goveeH510x(lenEq(8, eq(0, "01"))))
        },
    )

    /** Kontakt.io Location packet on member UUID 0xFE6A. */
    val kontakt: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FE6A",
        fields = listOf(
            u8("kind", "Packet", 0, enumLabels = mapOf("7" to "Location"), gate = eq(0, "07")),
            u8("battery", "Battery", 1, unit = "%", gate = eq(0, "07")),
            i8("tx_power", "TX power", 2, unit = "dBm", gate = eq(0, "07")),
            u8("channel", "Channel", 3, gate = eq(0, "07")),
            u8("model", "Model id", 4, gate = eq(0, "07")),
            bits("moving", "Moving", 5, bitOffset = 0, bitWidth = 1, enumLabels = onOff("still", "moving"), gate = eq(0, "07")),
        ),
    )

    /** Estimote 0x015D frame type (Nearable vs Telemetry). Sensor bytes are packed. */
    val estimote: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x015D,
        fields = listOf(
            u8(
                "frame", "Frame", 0,
                enumLabels = mapOf("1" to "Nearable", "2" to "Telemetry"),
            ),
        ),
    )

    /**
     * Nest Weave FEAF service data is a WeaveBLEDeviceIdentificationInfo block
     * (OpenWeave WeaveBleServiceData.h), not a bare product u16.
     * Byte 0 = block length 0x10, byte 1 = type 0x01 (device identification).
     * Reading those two bytes as LE looks like product 272.
     * Truncated 2-byte ads still carry the product id at offset 0.
     */
    val nestWeave: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FEAF",
        fields = buildList {
            val idBlock = lenEq(17, eq(1, "01"))
            add(
                u16le(
                    "product", "Product", 0,
                    enumLabels = NEST_WEAVE_PRODUCTS,
                    gate = lenEq(2),
                ),
            )
            add(u16le("vendor", "Vendor", 4, enumLabels = NEST_WEAVE_VENDORS, gate = idBlock))
            add(u16le("product", "Product", 6, enumLabels = NEST_WEAVE_PRODUCTS, gate = idBlock))
            add(hex("device_id", "Weave device id", 8, length = 8, gate = idBlock))
            add(
                u8(
                    "pairing", "Pairing", 16,
                    enumLabels = onOff("unpaired", "paired"),
                    gate = idBlock,
                ),
            )
        },
    )

    /** Tuya 0x07D0: bound flag and protocol version. UUID bytes are encrypted. */
    val tuya: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x07D0,
        fields = listOf(
            bits("bound", "Bound", 0, bitOffset = 7, bitWidth = 1, enumLabels = onOff("unbound", "bound")),
            u8("protocol", "Protocol", 1),
        ),
    )

    /**
     * Penguin / XUNTONG 0x09C8 manufacturer data (Ryan O'Horo SCAN_RSP).
     * After company ID: 6-byte MAC, four unknown bytes, ASCII serial starting TN.
     */
    val penguin: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x09C8,
        fields = listOf(
            mac("adv_mac", "MAC in payload", 0, gate = eq(10, "544E")),
            utf8("serial", "Serial", 10, length = 16, gate = eq(10, "544E")),
        ),
    )

    /**
     * Huami activity heart rate. Byte 0 is 02 on a Mi Band frame.
     * Byte 3 is bpm, or FF when the broadcast is off. The address in the payload
     * repeats the radio's own MAC, so it is not a field.
     */
    val huami: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0157,
        fields = listOf(
            u8(
                "activity_hr",
                "Activity heart rate",
                3,
                unit = "bpm",
                gate = eq(0, "02").copy(and = neq(3, "FF")),
            ),
        ),
    )

    /**
     * SwitchBot scan-response service FD3D, byte 0 bits 6–0.
     * Values are the vendor device-type byte with bit 7 cleared.
     * A newer product leaves those bits at 0 and puts a product id at the end.
     * That id is not a field. Battery, temperature, humidity, and carbon dioxide
     * are read in [SwitchBotMeter], because this map has one source and no sign bit.
     */
    val switchbot: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FD3D",
        fields = listOf(
            bits(
                "device",
                "Device",
                0,
                bitOffset = 0,
                bitWidth = 7,
                enumLabels = SWITCHBOT_TYPES,
                gate = neq(0, "00", neq(0, "80")),
            ),
        ),
    )

    /**
     * Aranet4 manufacturer data after company id 0x0702, 22 bytes.
     * Readings are present when Smart Home integration is on.
     * A shorter frame, including the other Aranet layouts, shows nothing.
     */
    val aranet: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0702,
        fields = listOf(
            u16le("co2", "CO2", 8, unit = "ppm", gate = lenEq(22)),
            u16le("temperature", "Temperature", 10, scale = 0.05, unit = "°C", gate = lenEq(22)),
            u16le("pressure", "Pressure", 12, scale = 0.1, unit = "hPa", gate = lenEq(22)),
            u8("humidity", "Humidity", 14, unit = "%", gate = lenEq(22)),
            u8("battery", "Battery", 15, unit = "%", gate = lenEq(22)),
        ),
    )

    /** Airthings manufacturer data after company id 0x0334. The advertisement is the serial. */
    val airthings: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0334,
        fields = listOf(
            u32le("serial", "Serial", 0),
        ),
    )

    /**
     * ELA manufacturer data after company id 0x0757.
     * Byte 0 is the frame type. Only the temperature frame and the temperature-plus-humidity
     * frame are labeled. Any other type stays a number.
     */
    val ela: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0757,
        fields = listOf(
            u8(
                "frame",
                "Frame",
                0,
                enumLabels = mapOf(
                    "0x12" to "Temperature",
                    "0x21" to "Temperature + humidity",
                ),
            ),
            i16le(
                "temperature",
                "Temperature",
                1,
                scale = 0.01,
                unit = "°C",
                gate = eq(0, "12"),
            ),
            u8("humidity", "Humidity", 1, unit = "%", gate = eq(0, "21")),
            i16le(
                "temperature_rh",
                "Temperature",
                3,
                scale = 0.01,
                unit = "°C",
                gate = eq(0, "21").copy(and = eq(2, "12")),
            ),
        ),
    )

    /**
     * MikroTik TG-BT5 tag, manufacturer data after company id 0x094F.
     * The indoor tag sends the no-sensor temperature, so temperature is not a field.
     * Encryption hides the flags and the battery.
     */
    val mikrotikTag: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x094F,
        fields = listOf(
            bits(
                "encrypted",
                "Payload",
                1,
                bitOffset = 0,
                bitWidth = 1,
                enumLabels = mapOf("0" to "Clear", "1" to "Encrypted"),
                gate = lenEq(18),
            ),
            bits(
                "reed",
                "Reed switch",
                16,
                bitOffset = 0,
                bitWidth = 1,
                enumLabels = mapOf("0" to "Open", "1" to "Closed"),
                gate = lenEq(18, nmask(1, "01")),
            ),
            bits(
                "tilt",
                "Tilt",
                16,
                bitOffset = 1,
                bitWidth = 1,
                enumLabels = onOff("no", "yes"),
                gate = lenEq(18, nmask(1, "01")),
            ),
            bits(
                "fall",
                "Free fall",
                16,
                bitOffset = 2,
                bitWidth = 1,
                enumLabels = onOff("no", "yes"),
                gate = lenEq(18, nmask(1, "01")),
            ),
            u8(
                "battery",
                "Battery",
                17,
                unit = "%",
                gate = lenEq(18, nmask(1, "01")),
            ),
        ),
    )

    /**
     * CHEF iQ manufacturer data after company id 0x05CD.
     * Battery is only on the older 18-byte temperature packet. Newer firmware moved it.
     */
    val chefiq: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x05CD,
        fields = listOf(
            u8(
                "battery",
                "Battery",
                2,
                unit = "%",
                gate = lenEq(18, eq(0, "0140")),
            ),
        ),
    )

    /**
     * Pebble pairing advertisement, after the company id.
     * Company id is empty so both Pebble Technology and Core Devices records are tried.
     * A 13-byte payload is the type plus the serial. A 19-byte payload adds hardware,
     * color, firmware, and flags. Bonded watches send an empty payload.
     */
    val pebble: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = null,
        fields = listOf(
            utf8("serial", "Serial", 1, length = 12, gate = lenEq(19)),
            utf8("serial", "Serial", 1, length = 12, gate = lenEq(13)),
            u8("fw_major", "Firmware major", 15, gate = lenEq(19)),
            u8("fw_minor", "Firmware minor", 16, gate = lenEq(19)),
            u8("fw_patch", "Firmware patch", 17, gate = lenEq(19)),
            bits(
                "recovery", "Recovery", 18,
                bitOffset = 0, bitWidth = 1,
                enumLabels = onOff("no", "yes"),
                gate = lenEq(19),
            ),
            bits(
                "first_use", "First use", 18,
                bitOffset = 1, bitWidth = 1,
                enumLabels = onOff("no", "yes"),
                gate = lenEq(19),
            ),
        ),
    )

    /**
     * Hubble service data. The first two bytes are big-endian: top 6 bits are
     * the protocol version, bottom 10 bits are the sequence. The rotating id stays off.
     */
    val hubble: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FCA6",
        fields = listOf(
            bits(
                "version", "Version", 0,
                length = 2, bitOffset = 10, bitWidth = 6, endian = DecodeEndian.BE,
            ),
            bits(
                "sequence", "Sequence", 0,
                length = 2, bitOffset = 0, bitWidth = 10, endian = DecodeEndian.BE,
            ),
        ),
    )

    /**
     * EcoFlow manufacturer data. Byte 0 is 13 on the serial advertisement.
     * The next four bytes are the model code. The rest of the serial stays off.
     */
    val ecoFlow: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0xB5B5,
        fields = listOf(
            utf8("model", "Model", 1, length = 4, gate = eq(0, "13")),
        ),
    )

    /**
     * Improv service data 4677. The first byte is the setup state.
     * The match is the 128-bit Improv service, not this short id by itself.
     */
    val improv: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "4677",
        fields = listOf(
            u8(
                "state", "Setup", 0,
                enumLabels = mapOf(
                    "1" to "Authorization required",
                    "2" to "Authorized",
                    "3" to "Provisioning",
                    "4" to "Provisioned",
                ),
            ),
        ),
    )

    /**
     * Android hearing-aid streaming service data.
     * Byte 0 is protocol version 1. Byte 1 bit 0 is the side and bit 1 is the fit.
     * The pair id stays off.
     */
    val hearingAid: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FDF0",
        fields = listOf(
            bits(
                "side", "Side", 1, bitOffset = 0, bitWidth = 1,
                enumLabels = mapOf("0" to "Left", "1" to "Right"),
                gate = eq(0, "01"),
            ),
            bits(
                "fit", "Fit", 1, bitOffset = 1, bitWidth = 1,
                enumLabels = mapOf("0" to "Single aid", "1" to "Pair"),
                gate = eq(0, "01"),
            ),
        ),
    )

    /** Zwift controller manufacturer data. Byte 0 is the controller. The address bytes stay off. */
    val zwift: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x094A,
        fields = listOf(
            u8(
                "device", "Controller", 0,
                enumLabels = mapOf(
                    "2" to "Play right",
                    "3" to "Play left",
                    "7" to "Ride right",
                    "8" to "Ride left",
                    "9" to "Click",
                ),
            ),
        ),
    )

    /** Tile FEED rotating private id (not a serial). */
    val tile: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FEED",
        fields = listOf(
            hex("private_id", "Private ID", 0, length = 8),
        ),
    )

    /** DJI 0x08AA manufacturer-data model id (u16 LE). Osmo 0x0006–0x0022; some aircraft; Power 2000 is 4500. */
    val djiModel: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x08AA,
        fields = listOf(
            u16le("model", "Model", 0, enumLabels = DJI_MODELS),
        ),
    )

    /**
     * Cheap valve-cap BLE TPMS (TPMS1 / FBB0).
     * The on-air company id is TomTom's. The two company-id bytes are little-endian, so 00 01 is 0x0100.
     * 16 bytes after the company id: sensor, id, pressure kPa, temperature °C, battery, alarm.
     * The manufacturer-data rule requires the wheel byte and EACA. A bare Nokia company id does not match.
     */
    val tpmsAftermarket: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0100,
        fields = listOf(
            u8(
                "wheel", "Wheel", 0,
                enumLabels = mapOf(
                    "128" to "1",
                    "129" to "2",
                    "130" to "3",
                    "131" to "4",
                ),
                gate = lenEq(16),
            ),
            hex("sensor_id", "Sensor id", 1, length = 5, gate = lenEq(16)),
            u32le("pressure", "Pressure", 6, scale = 0.001, unit = "kPa", gate = lenEq(16)),
            i32le("temperature", "Temperature", 10, scale = 0.01, unit = "°C", gate = lenEq(16)),
            u8("battery", "Battery", 14, unit = "%", gate = lenEq(16)),
            u8(
                "alarm", "Alarm", 15,
                enumLabels = mapOf("0" to "ok", "1" to "no pressure"),
                gate = lenEq(16),
            ),
        ),
    )

    /**
     * SYTPMS / BR bicycle-scooter sensors. 7-byte manufacturer blob
     * SS BB TT PPPP CCCC — company ID is status+battery, so the map
     * prepends those two bytes. andi38/TPMS, Theengs TPMSBR.
     */
    val sytpms: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        includeCompanyId = true,
        fields = listOf(
            bits(
                "alarm", "Alarm", 0, bitOffset = 7, bitWidth = 1,
                enumLabels = onOff("ok", "zero pressure"),
                gate = lenEq(7),
            ),
            bits(
                "rotating", "Rotating", 0, bitOffset = 6, bitWidth = 1,
                enumLabels = onOff("no", "yes"),
                gate = lenEq(7),
            ),
            bits(
                "still", "Standing still", 0, bitOffset = 5, bitWidth = 1,
                enumLabels = onOff("no", "yes"),
                gate = lenEq(7),
            ),
            u8("battery", "Battery", 1, scale = 0.1, unit = "V", gate = lenEq(7)),
            u8("temperature", "Temperature", 2, unit = "°C", gate = lenEq(7)),
            u16be("pressure", "Pressure", 3, scale = 0.1, offsetAdd = -14.5, unit = "psi", gate = lenEq(7)),
        ),
    )

    /**
     * Google Find Hub Network on FEAA. Frame 0x40 is normal mode (protection off).
     * Frame 0x41 is unwanted-tracking protection, shown as separated.
     * Next 20 or 32 bytes are the rotating EID (not a serial).
     */
    val findHub: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FEAA",
        fields = listOf(
            u8(
                "mode", "Mode", 0,
                enumLabels = mapOf(
                    "64" to "not separated",
                    "65" to "separated",
                ),
                live = true,
                liveEmphasis = listOf("65"),
                enumNotes = mapOf(
                    "65" to "Separated from its owner. The address can hold still for about a day.",
                    "64" to "Normal mode, not flagged separated. The address keeps rotating. This frame does not say the tag is with its owner.",
                ),
            ),
            hex("eid", "Ephemeral ID", 1, length = 20, gate = lenEq(21)),
            hex("eid", "Ephemeral ID", 1, length = 20, gate = lenEq(22)),
            hex("eid", "Ephemeral ID", 1, length = 32, gate = lenEq(33)),
            hex("eid", "Ephemeral ID", 1, length = 32, gate = lenEq(34)),
            findHubFlags(present = false, gate = lenEq(21)),
            findHubFlags(present = true, gate = lenEq(22)),
            findHubFlags(present = false, gate = lenEq(33)),
            findHubFlags(present = true, gate = lenEq(34)),
        ),
    )

    /**
     * Presence only. The byte is XOR'd with a hash, so battery and the
     * protection bit inside it are not readable. The length says whether
     * the tag included it. The cleartext flag stays the frame type.
     */
    private fun findHubFlags(present: Boolean, gate: DecodeWhen): DecodeField {
        val word = if (present) "present" else "not present"
        val note = if (present) {
            "Encrypted. This line only says the byte is in the advertisement."
        } else {
            "The tag left this byte out."
        }
        return u8(
            "hashed_flags", "Hashed flags", 0,
            enumLabels = mapOf("64" to word, "65" to word),
            enumNotes = mapOf("64" to note, "65" to note),
            gate = gate,
        )
    }

    /**
     * IETF DULT location-enabled advertisement on FCB2.
     * Byte 0 is Network ID; LSB of byte 1 is near-owner (1) vs separated (0).
     */
    val dult: FleetDecode = FleetDecode(
        source = DecodeSource.SERVICE_DATA,
        serviceUuid = "FCB2",
        fields = listOf(
            u8("network_id", "Network ID", 0),
            bits(
                "mode", "Mode", 1,
                bitOffset = 0, bitWidth = 1,
                enumLabels = mapOf(
                    "0" to "separated",
                    "1" to "near owner",
                ),
                live = true,
                liveEmphasis = listOf("0"),
                enumNotes = mapOf(
                    "0" to "Separated from its owner. The address can hold still for about a day.",
                    "1" to "Near its owner. With you the whole sit, this is often your own tag. First heard after the sit started, it is more often someone who joined with their own keys.",
                ),
            ),
        ),
    )

    /**
     * Goodyear intelligent-tire data after company id 0x0B99.
     * Best guess from captures. It may be wrong.
     * Fourteen bytes: 01 05, temperature, pressure, two set bytes,
     * 04 30, a state, a little-endian counter, 43, a mixed byte, 01.
     * Temperature is the byte as degrees Fahrenheit. Tires heard together
     * warm in the afternoon and cool at night, in the 70s through the 100s.
     * Pressure is the next byte as kilopascals. It sits near 200 and
     * flickers by a couple of counts. It does not climb with temperature.
     * The counter, the state, and the set bytes stay off the page.
     * One set pair would display as a nonsense pressure, and the state
     * has no confirmed meaning. A different length or marker shows nothing.
     */
    val goodyear: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x0B99,
        fields = listOf(
            u8("temperature", "Temperature", 2, unit = "°F", gate = goodyearFrame()),
            u8("pressure", "Pressure", 3, unit = "kPa", gate = goodyearFrame()),
        ),
    )

    /** Framing bytes seen on every captured 14-byte Goodyear advertisement. */
    private fun goodyearFrame() = lenEq(
        14,
        eq(0, "0105").copy(
            and = eq(6, "0430").copy(
                and = eq(11, "43").copy(and = eq(13, "01")),
            ),
        ),
    )

    /**
     * Tesla tsTPMS manufacturer 0x022B after the name match.
     * Reverse-engineered (cunzulatu/Tesla_BLE_TPMS): type < 5 is sleep.
     * Pressure (raw−100)/7 psi; temperature is °F minus 1.
     */
    val teslaTstpms: FleetDecode = FleetDecode(
        source = DecodeSource.MANUFACTURER_DATA,
        companyId = 0x022B,
        fields = listOf(
            u8(
                "mode", "Mode", 2,
                enumLabels = mapOf(
                    "0" to "sleep",
                    "1" to "sleep",
                    "2" to "sleep",
                    "3" to "sleep",
                    "4" to "sleep",
                ),
            ),
            u16le(
                "pressure", "Pressure", 3,
                scale = 1.0 / 7.0, offsetAdd = -100.0 / 7.0, unit = "psi",
                gate = teslaAwake(),
            ),
            u8("temperature", "Temperature", 5, offsetAdd = -1.0, unit = "°F", gate = teslaAwake()),
            u16le("battery", "Battery", 6, unit = "mV", gate = teslaAwake()),
        ),
    )

    private fun basicIdFields(): List<DecodeField> = listOf(
        bits(
            "id_type", "ID type", 3, bitOffset = 4, bitWidth = 4,
            enumLabels = mapOf(
                "0" to "None",
                "1" to "Serial (CTA-2063)",
                "2" to "CAA registration",
                "3" to "UTM UUID",
                "4" to "Session ID",
            ),
        ),
        bits(
            "ua_type", "UA type", 3, bitOffset = 0, bitWidth = 4,
            enumLabels = mapOf(
                "0" to "None",
                "1" to "Aeroplane",
                "2" to "Helicopter / multirotor",
                "3" to "Gyroplane",
                "4" to "Hybrid lift",
                "6" to "Glider",
                "10" to "Airship",
                "15" to "Other",
            ),
        ),
        utf8("uas_id", "UAS ID", 4, length = 20),
    )

    /**
     * Packed Location after the 0x0D app code and counter (opendroneid.c).
     * Flags at offset 3: SpeedMult bit 0, EWDirection bit 1, HeightType bit 2.
     * Direction byte is 0–179; EWDirection adds 180. SpeedHorizontal is
     * value×0.25, or value×0.75 + 255×0.25 when SpeedMult is set.
     */
    private fun locationFields(): List<DecodeField> = listOf(
        bits(
            "status", "Status", 3, bitOffset = 4, bitWidth = 4,
            enumLabels = mapOf(
                "0" to "Undeclared",
                "1" to "Ground",
                "2" to "Airborne",
                "3" to "Emergency",
                "4" to "RID failure",
            ),
            live = true,
            liveEmphasis = listOf("3"),
        ),
        u8(
            "heading", "Heading", 4, offsetAdd = 180.0, unit = "°",
            gate = mask(3, "02", neq(4, "FF")),
        ),
        u8(
            "heading", "Heading", 4, unit = "°",
            gate = nmask(3, "02", neq(4, "FF")),
        ),
        u8(
            "hspeed", "Horizontal speed", 5, scale = 0.75, offsetAdd = 63.75, unit = "m/s",
            gate = mask(3, "01", neq(5, "FF")),
        ),
        u8(
            "hspeed", "Horizontal speed", 5, scale = 0.25, unit = "m/s",
            gate = nmask(3, "01", neq(5, "FF")),
        ),
        i8("vspeed", "Vertical speed", 6, scale = 0.5, unit = "m/s"),
        i32le("latitude", "Latitude", 7, scale = 1e-7, unit = "°"),
        i32le("longitude", "Longitude", 11, scale = 1e-7, unit = "°"),
        u16le("alt_baro", "Altitude (baro)", 15, scale = 0.5, offsetAdd = -1000.0, unit = "m"),
        u16le("alt_geo", "Altitude (HAE)", 17, scale = 0.5, offsetAdd = -1000.0, unit = "m"),
        u16le("height", "Height", 19, scale = 0.5, offsetAdd = -1000.0, unit = "m"),
        bits(
            "height_ref", "Height from", 3, bitOffset = 2, bitWidth = 1,
            enumLabels = mapOf(
                "0" to "Takeoff",
                "1" to "Over ground",
            ),
        ),
    )

    private fun selfIdFields(): List<DecodeField> = listOf(
        utf8("self_id", "Self ID", 4, length = 23),
    )

    private fun systemFields(): List<DecodeField> = listOf(
        bits(
            "op_loc_type", "Operator location", 3, bitOffset = 0, bitWidth = 2,
            enumLabels = mapOf(
                "0" to "Takeoff",
                "1" to "Live GPS",
                "2" to "Fixed",
            ),
            live = true,
        ),
        i32le("op_lat", "Operator lat", 4, scale = 1e-7, unit = "°"),
        i32le("op_lon", "Operator lon", 8, scale = 1e-7, unit = "°"),
        bits(
            "eu_category", "EU category", 19, bitOffset = 4, bitWidth = 4,
            enumLabels = mapOf(
                "0" to "Undeclared",
                "1" to "Open",
                "2" to "Specific",
                "3" to "Certified",
            ),
            gate = euClassification(),
        ),
        bits(
            "eu_class", "EU class", 19, bitOffset = 0, bitWidth = 4,
            enumLabels = mapOf(
                "0" to "Undeclared",
                "1" to "C0",
                "2" to "C1",
                "3" to "C2",
                "4" to "C3",
                "5" to "C4",
                "6" to "C5",
                "7" to "C6",
            ),
            gate = euClassification(),
        ),
        u16le(
            "op_alt", "Operator altitude", 20,
            scale = 0.5, offsetAdd = -1000.0, unit = "m",
            gate = neq(20, "0000"),
        ),
    )

    /** Classification bits 2–4 equal 1 (EU). Bit 2 set, bits 3 and 4 clear. */
    private fun euClassification(): DecodeWhen = mask(3, "04", nmask(3, "18"))

    private fun operatorIdFields(): List<DecodeField> = listOf(
        utf8("operator_id", "Operator ID", 4, length = 20),
    )

    /** Gate on message type for protocol versions 0–2 (header = type<<4 | version). */
    private fun forMessageType(type: Int, fields: List<DecodeField>): List<DecodeField> {
        return (0..2).flatMap { ver ->
            val headerGate = eq(2, "%02X".format((type shl 4) or ver))
            fields.map { field ->
                field.copy(gate = field.gate?.let { headerGate.copy(and = it) } ?: headerGate)
            }
        }
    }

    private fun ruuviRawV1(): List<DecodeField> = listOf(
        u8("humidity", "Humidity", 1, scale = 0.5, unit = "%", gate = eq(0, "03")),
        u16be("pressure", "Pressure", 4, scale = 0.01, offsetAdd = 500.0, unit = "hPa", gate = eq(0, "03")),
        i16be("acc_x", "Accel X", 6, scale = 0.001, unit = "g", gate = eq(0, "03")),
        i16be("acc_y", "Accel Y", 8, scale = 0.001, unit = "g", gate = eq(0, "03")),
        i16be("acc_z", "Accel Z", 10, scale = 0.001, unit = "g", gate = eq(0, "03")),
        u16be("battery", "Battery", 12, unit = "mV", gate = eq(0, "03")),
    )

    private fun goveeH5074(): List<DecodeField> {
        val gate = lenEq(7)
        return listOf(
            i16le("temperature", "Temperature", 1, scale = 0.01, unit = "°C", gate = gate),
            u16le("humidity", "Humidity", 3, scale = 0.01, unit = "%", gate = gate),
            u8("battery", "Battery", 5, unit = "%", gate = gate),
        )
    }

    private fun goveeH5075(gate: DecodeWhen): List<DecodeField> = listOf(
        u24be("temperature", "Temperature", 1, scale = 0.0001, unit = "°C", gate = gate),
        u24be("humidity", "Humidity", 1, modulo = 1000.0, scale = 0.1, unit = "%", gate = gate),
        u8("battery", "Battery", 4, unit = "%", gate = gate),
    )

    private fun goveeH510x(gate: DecodeWhen): List<DecodeField> = listOf(
        u24be("temperature", "Temperature", 2, scale = 0.0001, unit = "°C", gate = gate),
        u24be("humidity", "Humidity", 2, modulo = 1000.0, scale = 0.1, unit = "%", gate = gate),
        u8("battery", "Battery", 5, unit = "%", gate = gate),
    )

    private fun onOff(off: String, on: String) = mapOf("0" to off, "1" to on)

    private fun hexByteLen(hex: String): Int =
        (hex.filter { it.isLetterOrDigit() }.length / 2).coerceAtLeast(1)

    private fun eq(offset: Int, hex: String) =
        DecodeWhen(offset = offset, length = hexByteLen(hex), op = DecodeWhenOp.EQ, valueHex = hex)

    private fun neq(offset: Int, hex: String, and: DecodeWhen? = null) =
        DecodeWhen(offset = offset, length = hexByteLen(hex), op = DecodeWhenOp.NEQ, valueHex = hex, and = and)

    private fun mask(offset: Int, hex: String, and: DecodeWhen? = null) =
        DecodeWhen(offset = offset, length = hexByteLen(hex), op = DecodeWhenOp.MASK, valueHex = hex, and = and)

    private fun nmask(offset: Int, hex: String, and: DecodeWhen? = null) =
        DecodeWhen(offset = offset, length = hexByteLen(hex), op = DecodeWhenOp.NMASK, valueHex = hex, and = and)

    /** Tesla tsTPMS type byte at offset 2: 0–4 sleep, 5+ live. */
    private fun teslaAwake(): DecodeWhen =
        neq(2, "00", neq(2, "01", neq(2, "02", neq(2, "03", neq(2, "04")))))

    private fun lenEq(n: Int, and: DecodeWhen? = null) =
        DecodeWhen(offset = 0, length = n, op = DecodeWhenOp.LEN, valueHex = "", and = and)

    private fun u8(
        id: String, label: String, offset: Int,
        scale: Double? = null, offsetAdd: Double? = null, unit: String? = null,
        enumLabels: Map<String, String>? = null,
        live: Boolean = false,
        liveEmphasis: List<String> = emptyList(),
        enumNotes: Map<String, String>? = null,
        gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.U8, scale = scale, offsetAdd = offsetAdd,
        unit = unit, enumLabels = enumLabels, live = live, liveEmphasis = liveEmphasis,
        enumNotes = enumNotes, gate = gate,
    )

    private fun u16be(
        id: String, label: String, offset: Int,
        scale: Double? = null, offsetAdd: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.U16, endian = DecodeEndian.BE,
        scale = scale, offsetAdd = offsetAdd, unit = unit, gate = gate,
    )

    private fun u24be(
        id: String, label: String, offset: Int,
        scale: Double? = null, modulo: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.U24, endian = DecodeEndian.BE,
        scale = scale, modulo = modulo, unit = unit, gate = gate,
    )

    private fun i16le(
        id: String, label: String, offset: Int,
        scale: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.I16, endian = DecodeEndian.LE,
        scale = scale, unit = unit, gate = gate,
    )

    private fun i8(
        id: String, label: String, offset: Int,
        scale: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(id, label, offset, type = DecodeType.I8, scale = scale, unit = unit, gate = gate)

    private fun hex(
        id: String, label: String, offset: Int, length: Int,
        gate: DecodeWhen? = null,
    ) = DecodeField(id, label, offset, length = length, type = DecodeType.HEX, gate = gate)

    private fun u16le(
        id: String, label: String, offset: Int,
        scale: Double? = null, offsetAdd: Double? = null, unit: String? = null,
        enumLabels: Map<String, String>? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.U16, endian = DecodeEndian.LE,
        scale = scale, offsetAdd = offsetAdd, unit = unit, enumLabels = enumLabels, gate = gate,
    )

    private fun i16be(
        id: String, label: String, offset: Int,
        scale: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.I16, endian = DecodeEndian.BE,
        scale = scale, unit = unit, gate = gate,
    )

    private fun i32le(
        id: String, label: String, offset: Int,
        scale: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.I32, endian = DecodeEndian.LE,
        scale = scale, unit = unit, gate = gate,
    )

    private fun u32le(
        id: String, label: String, offset: Int,
        scale: Double? = null, unit: String? = null, gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, type = DecodeType.U32, endian = DecodeEndian.LE,
        scale = scale, unit = unit, gate = gate,
    )

    private fun utf8(id: String, label: String, offset: Int, length: Int, gate: DecodeWhen? = null) =
        DecodeField(id, label, offset, length = length, type = DecodeType.UTF8, gate = gate)

    private fun mac(id: String, label: String, offset: Int, gate: DecodeWhen? = null) =
        DecodeField(id, label, offset, type = DecodeType.MAC, gate = gate)

    private fun bits(
        id: String, label: String, offset: Int,
        length: Int? = null, bitOffset: Int, bitWidth: Int,
        endian: DecodeEndian = DecodeEndian.LE,
        scale: Double? = null, offsetAdd: Double? = null, unit: String? = null,
        enumLabels: Map<String, String>? = null,
        live: Boolean = false,
        liveEmphasis: List<String> = emptyList(),
        enumNotes: Map<String, String>? = null,
        gate: DecodeWhen? = null,
    ) = DecodeField(
        id, label, offset, length = length, type = DecodeType.BITS, endian = endian,
        bitOffset = bitOffset, bitWidth = bitWidth, scale = scale, offsetAdd = offsetAdd,
        unit = unit, enumLabels = enumLabels, live = live, liveEmphasis = liveEmphasis,
        enumNotes = enumNotes, gate = gate,
    )
}
