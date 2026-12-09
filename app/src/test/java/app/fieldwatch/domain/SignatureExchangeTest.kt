package app.fieldwatch.domain

import app.fieldwatch.radio.BleAdParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignatureExchangeTest {
    private val stock = DefaultCatalog.fleets()

    @Test
    fun sonyPlusIBeaconLayoutIsSonyNotIBeacon() {
        val ibeacon = "0215E2C56DB5DFFB48D2B060D0F5A71096E000010002C5"
        val tv = Sighting(
            key = "BLE:AA:BB:CC:DD:EE:02",
            kind = RadioKind.BLE,
            mac = "AA:BB:CC:DD:EE:02",
            name = "Sony TV",
            rssi = -45,
            rssiMin = -45,
            rssiMax = -45,
            channel = 0,
            frequencyMhz = 0,
            vendor = null,
            randomized = false,
            hiddenSsid = false,
            serviceUuids = emptyList(),
            manufacturerId = 0x012D,
            manufacturerDataHex = ibeacon,
            rawHex = "",
            extras = "",
            firstSeen = 1L,
            lastSeen = 1L,
            hitCount = 1,
            fleetIds = emptySet(),
            rssiHistory = emptyList(),
            presence = emptyList(),
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x012D, "0300"),
                    MfgRecord(0x004C, ibeacon),
                ),
            ),
        )
        val hits = SignatureEngine().match(listOf(tv), stock).getValue(tv.key)
        assertTrue("Sony", "fleet-sony" in hits)
        assertFalse("iBeacon is protocol noise on a Sony TV", "fleet-ibeacon" in hits)
    }

    @Test
    fun teslaPhoneKeyIBeaconIsTeslaNotIBeacon() {
        val data = DefaultCatalog.TESLA_IBEACON_MFG_PREFIX + "00015D"
        val car = Sighting(
            key = "BLE:AA:BB:CC:DD:EE:01",
            kind = RadioKind.BLE,
            mac = "AA:BB:CC:DD:EE:01",
            name = "S1a87a5a75f3df858C",
            rssi = -40,
            rssiMin = -40,
            rssiMax = -40,
            channel = 0,
            frequencyMhz = 0,
            vendor = null,
            randomized = false,
            hiddenSsid = false,
            serviceUuids = emptyList(),
            manufacturerId = 0x004C,
            manufacturerDataHex = data,
            rawHex = "",
            extras = "",
            firstSeen = 1L,
            lastSeen = 1L,
            hitCount = 1,
            fleetIds = emptySet(),
            rssiHistory = emptyList(),
            presence = emptyList(),
            facts = RadioFacts(mfgRecords = listOf(MfgRecord(0x004C, data))),
        )
        val hits = SignatureEngine().match(listOf(car), stock).getValue(car.key)
        assertTrue("Tesla", "fleet-tesla" in hits)
        assertFalse("not a mall iBeacon", "fleet-ibeacon" in hits)
        assertFalse("not an Atrius cart tag", "fleet-target-atrius" in hits)
    }

    @Test
    fun targetAtriusIBeaconIsTargetAndIBeacon() {
        val data = DefaultCatalog.TARGET_ATRIUS_IBEACON_MFG_PREFIX + "6C42CC85C3"
        val tag = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = data,
        ).copy(
            serviceUuids = listOf("0000B1BB-0000-1000-8000-00805F9B34FB"),
        )
        val hits = SignatureEngine().match(listOf(tag), stock).getValue(tag.key)
        assertTrue("Atrius cart tag", "fleet-target-atrius" in hits)
        assertTrue("still dual-labels iBeacon", "fleet-ibeacon" in hits)
        val fleet = stock.first { it.id == "fleet-target-atrius" }
        assertEquals(SignatureClass.BEACON, fleet.kind)
        assertEquals("Retail beacons", fleet.kind.label())
    }

    @Test
    fun targetAtriusB1bbOnlyStillMatches() {
        val tag = ble(name = "").copy(
            serviceUuids = listOf("B1BB"),
        )
        val hits = SignatureEngine().match(listOf(tag), stock).getValue(tag.key)
        assertTrue("B1BB hits Atrius cart tag", "fleet-target-atrius" in hits)
    }

    @Test
    fun genericIBeaconIsNotTargetAtrius() {
        val other = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = "0215E2C56DB5DFFB48D2B060D0F5A71096E000010002C5",
        )
        val hits = SignatureEngine().match(listOf(other), stock).getValue(other.key)
        assertTrue("generic iBeacon", "fleet-ibeacon" in hits)
        assertFalse("not Target UUID", "fleet-target-atrius" in hits)
    }

    @Test
    fun iphoneOfflineFindingIsAppleDeviceNotAirTag() {
        val phone = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = "10AABBCCDDEE",
        ).copy(
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x004C, "10AABBCCDDEE"),
                    MfgRecord(0x004C, "12" + "00".repeat(24)),
                ),
            ),
        )
        val hits = SignatureEngine().match(listOf(phone), stock).getValue(phone.key)
        assertTrue("Apple Device", "fleet-apple-device" in hits)
        assertFalse("OF on an iPhone is not an AirTag", "fleet-airtag" in hits)
    }

    @Test
    fun namedIphoneWithOnlyFindMyIsAppleDeviceNotAirTag() {
        val phone = ble(
            name = "iPhone",
            manufacturerId = 0x004C,
            manufacturerDataHex = "12" + "00".repeat(24),
        )
        val hits = SignatureEngine().match(listOf(phone), stock).getValue(phone.key)
        assertTrue("Apple Device", "fleet-apple-device" in hits)
        assertFalse("named iPhone is not an AirTag", "fleet-airtag" in hits)
    }

    @Test
    fun airTagOfflineFindingStillAirTag() {
        val tag = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = "12" + "00".repeat(24),
        )
        val hits = SignatureEngine().match(listOf(tag), stock).getValue(tag.key)
        assertTrue("AirTag OF", "fleet-airtag" in hits)
        assertFalse("not Continuity", "fleet-apple-device" in hits)
    }

    @Test
    fun airTagNameKeepsAirTagEvenWithContinuity() {
        val tag = ble(
            name = "AirTag",
            manufacturerId = 0x004C,
            manufacturerDataHex = "10AABBCCDDEE",
        ).copy(
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x004C, "10AABBCCDDEE"),
                    MfgRecord(0x004C, "12" + "00".repeat(24)),
                ),
            ),
        )
        val hits = SignatureEngine().match(listOf(tag), stock).getValue(tag.key)
        assertTrue("name AirTag wins", "fleet-airtag" in hits)
        assertTrue("Continuity still labels Apple Device", "fleet-apple-device" in hits)
    }

    @Test
    fun findMyUuidKeepsAirTagEvenWithContinuity() {
        val accessory = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = "10AABBCCDDEE",
        ).copy(
            serviceUuids = listOf("0000FD44-0000-1000-8000-00805F9B34FB"),
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x004C, "10AABBCCDDEE"),
                    MfgRecord(0x004C, "12" + "00".repeat(24)),
                ),
            ),
        )
        val hits = SignatureEngine().match(listOf(accessory), stock).getValue(accessory.key)
        assertTrue("FD44 is a Find My accessory", "fleet-airtag" in hits)
        assertTrue("Continuity still labels Apple Device", "fleet-apple-device" in hits)
    }

    @Test
    fun continuityPlusFindMyIsNotFindMyPayloadAlone() {
        val phone = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = "10AABBCCDDEE",
        ).copy(
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x004C, "10AABBCCDDEE"),
                    MfgRecord(0x004C, "12" + "00".repeat(24)),
                ),
            ),
        )
        assertTrue(TrackerMatch.isAppleContinuity(phone))
        assertFalse(TrackerMatch.isFindMyPayload(phone))
        val tag = ble(
            name = "",
            manufacturerId = 0x004C,
            manufacturerDataHex = "12" + "00".repeat(24),
        )
        assertFalse(TrackerMatch.isAppleContinuity(tag))
        assertTrue(TrackerMatch.isFindMyPayload(tag))
    }

    @Test
    fun teslaMatchesVinPhoneKeyAndCybertruck() {
        val tesla = stock.first { it.id == "fleet-tesla" }
        assertTrue(tesla.rules.any { it.kind == RuleKind.NAME_CONTAINS && it.text.equals("Cybertruck", ignoreCase = true) })
        assertTrue(tesla.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "S????????????????C" })
        assertTrue(TextMatch.glob("S1a87a5a75f3df858C", "S????????????????C"))
        assertFalse(TextMatch.glob("Tesla", "S????????????????C"))
    }

    @Test
    fun stockPresetIdsAreBuiltInAndUnique() {
        val presets = FilterEngine().defaultPresets()
        assertEquals(presets.map { it.id }, presets.map { it.id }.distinct())
        presets.forEach { preset ->
            assertTrue(preset.id, preset.isBuiltIn())
        }
        assertEquals(6, presets.size)
        assertEquals("watched", presets.first { it.name == "Watched only" }.id)
        assertTrue(presets.none { it.id == "cameras" })
        assertTrue(presets.none { it.id == "trackers" })
    }

    @Test
    fun consumerCamerasAreCameraClass() {
        val ids = stock.associateBy { it.id }
        for (id in listOf(
            "fleet-gopro", "fleet-osmo", "fleet-insta360",
            "fleet-wyze", "fleet-ring", "fleet-arlo", "fleet-eufy",
            "fleet-liteon-camera-radio",
            "fleet-nest", "fleet-tapo", "fleet-reolink",
        )) {
            assertEquals(id, SignatureClass.CAMERA, ids.getValue(id).kind)
        }
        assertEquals(SignatureClass.GLASSES, ids.getValue("fleet-meta-glasses").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-unifi-ap").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-unifi").kind)
        assertEquals(SignatureClass.SURVEILLANCE, ids.getValue("fleet-unifi-protect").kind)
        for (id in listOf(
            "fleet-meraki", "fleet-cisco", "fleet-aruba", "fleet-ruckus",
            "fleet-fortinet", "fleet-mist", "fleet-sophos", "fleet-extreme",
            "fleet-edgecore", "fleet-watchguard-ap", "fleet-mojo",
        )) {
            assertEquals(id, SignatureClass.ISP, ids.getValue(id).kind)
        }
        assertEquals(SignatureClass.SURVEILLANCE, ids.getValue("fleet-flock-cameras").kind)
        assertEquals(SignatureClass.SURVEILLANCE, ids.getValue("fleet-fs-ext-battery").kind)
        val publicCameras = listOf(
            "fleet-flock-cameras", "fleet-fs-ext-battery", "fleet-penguin", "fleet-pigvision",
            "fleet-genetec", "fleet-rekor", "fleet-vigilant", "fleet-verkada",
            "fleet-avigilon", "fleet-axis", "fleet-hikvision", "fleet-dahua",
            "fleet-hanwha-wisenet", "fleet-uniview", "fleet-rhombus",
        )
        for (id in publicCameras) {
            assertTrue(id, ids.getValue(id).attentionNote.isNotBlank())
        }
        assertTrue(ids.getValue("fleet-liteon-camera-radio").attentionNote.isBlank())
        assertTrue(ids.getValue("fleet-unifi-protect").attentionNote.isBlank())
        assertTrue(ids.getValue("fleet-salto").attentionNote.isBlank())
        assertEquals("Access control", SignatureClass.LOCK.label())
        for (id in listOf("fleet-seos", "fleet-salto", "fleet-dormakaba", "fleet-paxton", "fleet-august")) {
            assertEquals(id, SignatureClass.LOCK, ids.getValue(id).kind)
        }
        assertEquals(SignatureClass.SURVEILLANCE, ids.getValue("fleet-bluetoad").kind)
        assertTrue(ids.getValue("fleet-bluetoad").attentionNote.isBlank())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        for (id in publicCameras) {
            assertTrue(id, id in watched)
        }
        assertFalse("fleet-unifi-protect" in watched)
        assertFalse("fleet-bluetoad" in watched)
        assertFalse("fleet-bliptrack" in watched)
        assertEquals(SignatureClass.SURVEILLANCE, ids.getValue("fleet-bliptrack").kind)
        assertTrue(ids.getValue("fleet-bliptrack").attentionNote.isBlank())
        assertEquals(SignatureClass.MESH, ids.getValue("fleet-meshcore").kind)
        assertEquals(SignatureClass.MESH, ids.getValue("fleet-bitchat").kind)
        assertEquals(SignatureClass.MESH, ids.getValue("fleet-gotenna").kind)
        assertEquals(SignatureClass.MESH, ids.getValue("fleet-sensecap").kind)
        assertEquals(SignatureClass.MESH, ids.getValue("fleet-rak-wisgate").kind)
        assertTrue(ids.getValue("fleet-meshcore").attentionNote.isBlank())
        assertTrue(ids.getValue("fleet-bitchat").attentionNote.isBlank())
        assertFalse("fleet-meshcore" in watched)
        assertFalse("fleet-bitchat" in watched)
        assertFalse("fleet-gotenna" in watched)
        assertFalse("fleet-sensecap" in watched)
        assertFalse("fleet-rak-wisgate" in watched)
        assertEquals(SignatureClass.HACKING, ids.getValue("fleet-ghostesp").kind)
        assertEquals(SignatureClass.HACKING, ids.getValue("fleet-bruce").kind)
        assertTrue(ids.getValue("fleet-ghostesp").attentionNote.isNotBlank())
        assertTrue(ids.getValue("fleet-bruce").attentionNote.isNotBlank())
        assertTrue("fleet-ghostesp" in watched)
        assertTrue("fleet-bruce" in watched)
        val extraSurveillance = ids.values.filter {
            it.builtIn && it.kind == SignatureClass.SURVEILLANCE && it.attentionNote.isNotBlank()
        }.map { it.id }
        assertTrue(extraSurveillance.isNotEmpty())
        for (id in extraSurveillance) {
            assertTrue(id, id in watched)
        }
        assertFalse("fleet-raven" in watched)
        val drones = ids.values.filter { it.builtIn && it.kind == SignatureClass.DRONE }.map { it.id }
        assertTrue(drones.isNotEmpty())
        for (id in drones) {
            assertTrue(id, id in watched)
        }
        assertTrue("fleet-dji" in watched)
        assertTrue("fleet-remote-id" in watched)
        assertTrue("fleet-skydio" in watched)
        assertTrue("fleet-autel" in watched)
        assertTrue("fleet-parrot" in watched)
        assertTrue("fleet-hoverair" in watched)
        assertFalse("fleet-osmo" in watched)
        assertEquals(SignatureClass.LAW_ENFORCEMENT, ids.getValue("fleet-axon").kind)
        assertEquals(SignatureClass.LAW_ENFORCEMENT, ids.getValue("fleet-watchguard").kind)
        assertEquals(SignatureClass.LAW_ENFORCEMENT, ids.getValue("fleet-cradlepoint").kind)
        assertEquals(SignatureClass.LAW_ENFORCEMENT, ids.getValue("fleet-airlink").kind)
        assertEquals(SignatureClass.LAW_ENFORCEMENT, ids.getValue("fleet-compex").kind)
        assertFalse(ids.containsKey("fleet-novatel"))
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-inseego").kind)
        assertTrue(
            ids.getValue("fleet-inseego").rules.any {
                it.kind == RuleKind.OUI && it.text.equals("28:80:A2", true)
            },
        )
        assertFalse(
            ids.getValue("fleet-hatch").rules.any {
                it.kind == RuleKind.OUI && it.text.equals("C8:FA:9C", true)
            },
        )
        assertEquals(SignatureClass.LAW_ENFORCEMENT, ids.getValue("fleet-utility-inc").kind)
        assertEquals(SignatureClass.VEHICLE, ids.getValue("fleet-tesla").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-ruijie").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-dwnet").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-wavlink").kind)
        assertEquals(SignatureClass.VEHICLE, ids.getValue("fleet-peoplenet").kind)
        assertEquals(SignatureClass.VEHICLE, ids.getValue("fleet-uconnect").kind)
        assertEquals(SignatureClass.VEHICLE, ids.getValue("fleet-carplay").kind)
        assertEquals(SignatureClass.HOME, ids.getValue("fleet-roku").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-franklin").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-huawei").kind)
        assertEquals(SignatureClass.ISP, ids.getValue("fleet-plume").kind)
        assertEquals(SignatureClass.PHONE, ids.getValue("fleet-phone-hotspot").kind)
        assertEquals(SignatureClass.HOME, ids.getValue("fleet-samsung-appliance").kind)
        assertEquals(SignatureClass.HOME, ids.getValue("fleet-ecowater").kind)
        assertTrue(stock.none { it.kind == SignatureClass.BODYWORN })
        assertEquals(SignatureClass.THERMOSTAT, ids.getValue("fleet-nest-thermostat").kind)
        assertEquals(SignatureClass.DRONE, ids.getValue("fleet-dji").kind)
        assertEquals(SignatureClass.DRONE, ids.getValue("fleet-hoverair").kind)
        assertEquals(SignatureClass.HEALTH, ids.getValue("fleet-honeywell-xenon-hc").kind)
        assertEquals(SignatureClass.HEALTH, ids.getValue("fleet-omron").kind)
        assertEquals(SignatureClass.HEALTH, ids.getValue("fleet-withings").kind)
        assertEquals(SignatureClass.HEALTH, ids.getValue("fleet-dexcom").kind)
    }

    @Test
    fun blueToadSpectraHitsNameAndIterisOuiButNotGenericWords() {
        val engine = SignatureEngine()
        val named = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:10", "BlueTOAD-12AB")
        val velocity = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:11", "Vantage Velocity 4")
        val oui = sighting(RadioKind.WIFI, "00:14:7B:11:22:33", "Cabinet")
        val generic = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:12", "Spectra Audio")
        val vantage = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:13", "Vantage Point")
        val hits = engine.match(listOf(named, velocity, oui, generic, vantage), stock)
        assertTrue("BlueTOAD SSID", "fleet-bluetoad" in hits.getValue(named.key))
        assertTrue("Vantage Velocity name", "fleet-bluetoad" in hits.getValue(velocity.key))
        assertTrue("Iteris OUI 00:14:7B", "fleet-bluetoad" in hits.getValue(oui.key))
        assertTrue("Spectra alone stays unmatched", hits.getValue(generic.key).isEmpty())
        assertTrue("Vantage alone stays unmatched", hits.getValue(vantage.key).isEmpty())
    }

    @Test
    fun catalogV70FamiliesHitUniqueIdsNotGenericWords() {
        val engine = SignatureEngine()
        val blip = sighting(RadioKind.WIFI, "00:0E:A5:11:22:33", "Cabinet")
        val wisenet = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:20", "XNV-6080_0076_WISENET")
        val uniview = sighting(RadioKind.WIFI, "48:EA:63:11:22:33", "Yard")
        val rhombus = sighting(RadioKind.WIFI, "CC:47:BD:11:22:33", "Lobby")
        val mesh = ble(name = "MeshCore_A1B2", mac = "AA:BB:CC:DD:EE:10")
        val nordic = ble(name = "", mac = "AA:BB:CC:DD:EE:11").copy(
            serviceUuids = listOf("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"),
        )
        val gotenna = ble(name = "", mac = "AA:BB:CC:DD:EE:12").copy(
            serviceUuids = listOf("1276aaee-df5e-11e6-bf01-fe55135034f3"),
        )
        val sense = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:21", "SenseCAP_A1B2C3")
        val rak = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:22", "RAK7268_A1B2")
        val ghost = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:23", "GhostNet")
        val bruce = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:24", "BruceNet")
        val genericGhost = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:25", "Ghost")
        val genericBruce = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:26", "Bruce")
        val hits = engine.match(
            listOf(
                blip, wisenet, uniview, rhombus, mesh, nordic, gotenna,
                sense, rak, ghost, bruce, genericGhost, genericBruce,
            ),
            stock,
        )
        assertTrue("BlipTrack OUI", "fleet-bliptrack" in hits.getValue(blip.key))
        assertTrue("Wisenet setup SSID", "fleet-hanwha-wisenet" in hits.getValue(wisenet.key))
        assertTrue("Uniview OUI", "fleet-uniview" in hits.getValue(uniview.key))
        assertTrue("Rhombus OUI", "fleet-rhombus" in hits.getValue(rhombus.key))
        assertTrue("MeshCore name", "fleet-meshcore" in hits.getValue(mesh.key))
        assertFalse("Nordic UART is not MeshCore", "fleet-meshcore" in hits.getValue(nordic.key))
        assertTrue("goTenna service UUID", "fleet-gotenna" in hits.getValue(gotenna.key))
        assertTrue("SenseCAP setup AP", "fleet-sensecap" in hits.getValue(sense.key))
        assertTrue("RAK WisGate setup AP", "fleet-rak-wisgate" in hits.getValue(rak.key))
        assertTrue("GhostNet", "fleet-ghostesp" in hits.getValue(ghost.key))
        assertTrue("BruceNet", "fleet-bruce" in hits.getValue(bruce.key))
        assertFalse("Ghost alone", "fleet-ghostesp" in hits.getValue(genericGhost.key))
        assertFalse("Bruce alone", "fleet-bruce" in hits.getValue(genericBruce.key))
    }

    @Test
    fun honeywellXenonHealthcareNameHits() {
        val scan = ble(name = "Xenon_CCB-U00-HC_SN_25139B493", mac = "C4:EF:DA:40:63:56")
        val hits = SignatureEngine().match(listOf(scan), stock).getValue(scan.key)
        assertTrue("Xenon CCB-U00-HC", "fleet-honeywell-xenon-hc" in hits)
        val warehouse = ble(name = "Xenon_CCB-U00-G_SN_12345")
        val warehouseHits = SignatureEngine().match(listOf(warehouse), stock).getValue(warehouse.key)
        assertFalse("general-purpose Xenon is not HC", "fleet-honeywell-xenon-hc" in warehouseHits)
    }

    @Test
    fun omronHealthcareCompanyHits() {
        val cuff = ble(name = "BLESmart_0000025828FFB232E019", manufacturerId = 0x020E)
        val hits = SignatureEngine().match(listOf(cuff), stock).getValue(cuff.key)
        assertTrue("Omron 0x020E", "fleet-omron" in hits)
    }

    @Test
    fun osmoActionIsCameraNotDji() {
        val cam = ble(
            name = "OsmoAction5Pro",
            manufacturerId = 0x08AA,
            manufacturerDataHex = "150000AABBCCDDEE03",
        )
        val hits = SignatureEngine().match(listOf(cam), stock).getValue(cam.key)
        assertTrue("Osmo", "fleet-osmo" in hits)
        assertFalse("Osmo must not dual-chip DJI", "fleet-dji" in hits)
    }

    @Test
    fun osmoUnnamedModelIdIsCameraNotDji() {
        val cam = ble(
            name = "",
            manufacturerId = 0x08AA,
            manufacturerDataHex = "1200",
        )
        val hits = SignatureEngine().match(listOf(cam), stock).getValue(cam.key)
        assertTrue("Osmo Action 3 model id", "fleet-osmo" in hits)
        assertFalse("not DJI aircraft", "fleet-dji" in hits)
    }

    @Test
    fun djiAircraftStaysDjiNotOsmo() {
        val drone = ble(
            name = "DJI Mini 4",
            manufacturerId = 0x08AA,
            manufacturerDataHex = "7000",
        )
        val hits = SignatureEngine().match(listOf(drone), stock).getValue(drone.key)
        assertTrue("DJI", "fleet-dji" in hits)
        assertFalse("Mavic/Mini model id is not Osmo", "fleet-osmo" in hits)
    }

    @Test
    fun osmoMobileGimbalIsNotOsmoCamera() {
        val gimbal = ble(name = "Osmo Mobile 6")
        val hits = SignatureEngine().match(listOf(gimbal), stock).getValue(gimbal.key)
        assertFalse("Osmo Mobile is a gimbal", "fleet-osmo" in hits)
        assertFalse(TextMatch.glob("Osmo Mobile 6", "OsmoAction*"))
        assertFalse(TextMatch.glob("Osmo Mobile 6", "Osmo Pocket*"))
    }

    @Test
    fun insta360NameAndCompanyIdAreCamera() {
        val named = ble(name = "X3 11WC1A")
        val company = ble(name = "", manufacturerId = 0x10D7, manufacturerDataHex = "0102")
        val ap = sighting(kind = RadioKind.WIFI, mac = "AA:BB:CC:11:22:33", name = "GO 3 AABB")
        val engine = SignatureEngine()
        val namedHits = engine.match(listOf(named), stock).getValue(named.key)
        val companyHits = engine.match(listOf(company), stock).getValue(company.key)
        val apHits = engine.match(listOf(ap), stock).getValue(ap.key)
        assertTrue("X3 serial name", "fleet-insta360" in namedHits)
        assertTrue("Arashi 0x10D7", "fleet-insta360" in companyHits)
        assertTrue("GO 3 AP", "fleet-insta360" in apHits)
        assertFalse(TextMatch.glob("X300", "X3 *"))
        assertFalse(TextMatch.glob("Ace Hardware", "Ace Pro*"))
    }

    @Test
    fun oemVehicleCompanyIdsAreStock() {
        val ids = stock.associateBy { it.id }
        assertEquals(0x0723, ids.getValue("fleet-ford").rules.first { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
        assertEquals(0x0915, ids.getValue("fleet-honda").rules.first { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
        assertEquals(0x05EB, ids.getValue("fleet-bmw").rules.first { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
    }

    @Test
    fun fastPairIsStockOnFe2c() {
        val row = stock.first { it.id == "fleet-fast-pair" }
        assertEquals("Fast Pair", row.name)
        assertTrue(row.enabled)
        assertTrue(row.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FE2C", ignoreCase = true) })
    }

    @Test
    fun stockPackRoundTripsAndImportsAsNoOp() {
        val json = SignatureExchange.encode(
            SignatureExchange.pack(
                fleets = stock,
                catalogVersion = 37,
                appVersion = "1.0.0",
                exportedAt = "2026-08-27T00:00:00Z",
            ),
        )
        assertTrue(json.startsWith("{"))
        assertTrue(json.contains("\"format\": \"fieldwatch-signatures\""))
        val pack = SignatureExchange.parse(json)
        assertEquals(stock.size, pack.fleets.size)
        assertEquals("fieldwatch-signatures", pack.format)
        assertEquals("", pack.publisher)
        assertTrue(pack.fleets.all { it.publisher.isEmpty() })
        assertEquals(37, pack.catalogVersion)

        val (merged, result) = SignatureExchange.merge(stock, pack.fleets)
        assertEquals(stock.size, merged.size)
        assertEquals(0, result.added)
        assertEquals(0, result.merged)
        assertEquals(stock.size, result.skipped)
        assertEquals(null, result.error)
        assertEquals("Nothing new. ${stock.size} already on this phone.", result.summary())
    }

    @Test
    fun overlayStockReplacesAttentionAndClassKeepsMuteAndExtraRules() {
        val localGovee = stock.first { it.id == "fleet-govee" }
        val muted = localGovee.copy(enabled = false)
        val extra = MatchRule(kind = RuleKind.NAME_CONTAINS, text = "MyGovee")
        val customized = muted.copy(rules = muted.rules + extra)
        val custom = Fleet(
            id = "custom-bag",
            name = "Bag tag",
            builtIn = false,
            kind = SignatureClass.FINDER,
            rules = listOf(MatchRule(kind = RuleKind.NAME_CONTAINS, text = "Bag")),
        )
        val incomingGovee = localGovee.copy(
            attentionNote = "Govee Extra attention for test.",
            notes = "new notes",
            kind = SignatureClass.HOME,
        )
        val brandNew = Fleet(
            id = "fleet-new-stock",
            name = "New Stock",
            builtIn = true,
            kind = SignatureClass.SURVEILLANCE,
            attentionNote = "Look with your eyes.",
            rules = listOf(MatchRule(kind = RuleKind.NAME_CONTAINS, text = "BrandNew")),
        )
        val (next, result) = SignatureExchange.overlayStock(
            listOf(customized, custom),
            listOf(incomingGovee, brandNew),
        )
        assertEquals(null, result.error)
        assertEquals(1, result.added)
        assertEquals(1, result.updated)
        val govee = next.first { it.id == "fleet-govee" }
        assertFalse(govee.enabled)
        assertEquals("Govee Extra attention for test.", govee.attentionNote)
        assertEquals("new notes", govee.notes)
        assertTrue(govee.rules.any { it.text == "MyGovee" })
        assertTrue(next.any { it.id == "custom-bag" })
        val added = next.first { it.id == "fleet-new-stock" }
        assertEquals("Look with your eyes.", added.attentionNote)
        assertTrue(added.builtIn)
    }

    @Test
    fun unknownClassRuleOrRadioStaysInTheFile() {
        val base = """
            {"format":"fieldwatch-signatures","formatVersion":1,"catalogVersion":103,"fleets":[
              {"id":"fleet-x","name":"X","kind":"MESH","rules":[{"kind":"NAME_CONTAINS","text":"X","radio":"BLE"}]}
            ]}
        """.trimIndent()
        val back = SignatureExchange.parse(base)
        assertEquals(SignatureClass.MESH, back.fleets.single().kind)
        assertEquals(RadioKind.BLE, back.fleets.single().rules.single().radio)
        assertTrue(back.fleets.single().visibleOnPhone())

        val unknownClass = SignatureExchange.parsePack(base.replace("\"kind\":\"MESH\"", "\"kind\":\"NOT_A_CLASS\""))
        val classRow = unknownClass.pack.fleets.single()
        assertEquals(SignatureClass.OTHER, classRow.kind)
        assertEquals("NOT_A_CLASS", classRow.kindRaw)
        assertTrue(classRow.visibleOnPhone())
        val classJson = SignatureExchange.encode(unknownClass.pack)
        assertTrue(classJson.contains("\"kind\": \"NOT_A_CLASS\""))
        assertFalse(classJson.contains("kindRaw"))

        val unknownRule = SignatureExchange.parsePack(base.replace("NAME_CONTAINS", "NOT_A_RULE"))
        val ruleRow = unknownRule.pack.fleets.single()
        assertTrue(ruleRow.rules.single().foreign.toString().contains("NOT_A_RULE"))
        assertFalse(ruleRow.visibleOnPhone())
        assertTrue(SignatureExchange.encode(unknownRule.pack).contains("NOT_A_RULE"))

        val unknownRadio = SignatureExchange.parsePack(base.replace("\"radio\":\"BLE\"", "\"radio\":\"ZIGBEE\""))
        assertFalse(unknownRadio.pack.fleets.single().visibleOnPhone())
        assertTrue(SignatureExchange.encode(unknownRadio.pack).contains("ZIGBEE"))

        val newer = SignatureExchange.parsePack(base.replace("\"formatVersion\":1", "\"formatVersion\":2"))
        assertTrue(newer.newer)
        assertEquals("fleet-x", newer.pack.fleets.single().id)
        assertTrue(newer.pack.fleets.single().visibleOnPhone())

        val decode = base.replace(
            "\"rules\":[{\"kind\":\"NAME_CONTAINS\",\"text\":\"X\",\"radio\":\"BLE\"}]",
            "\"rules\":[{\"kind\":\"NAME_CONTAINS\",\"text\":\"X\",\"radio\":\"BLE\"}]," +
                "\"decode\":{\"source\":\"manufacturerData\",\"fields\":[" +
                "{\"id\":\"a\",\"label\":\"A\",\"offset\":0,\"type\":\"q99\"}," +
                "{\"id\":\"ok\",\"label\":\"Ok\",\"offset\":1,\"type\":\"u8\"}" +
                "]}",
        )
        val decoded = SignatureExchange.parsePack(decode)
        assertEquals(listOf("ok"), decoded.pack.fleets.single().decode!!.fields.map { it.id })
        val wifi = sighting(kind = RadioKind.WIFI, mac = "AA:BB:CC:11:22:33", name = "X")
        assertFalse(
            "fleet-x" in SignatureEngine().match(listOf(wifi), unknownRadio.pack.fleets).getValue(wifi.key),
        )
        try {
            SignatureExchange.parse("not json")
            throw AssertionError("a broken file is not an app update")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Not a Fieldwatch signature pack"))
        }
    }

    @Test
    fun conformingReaderKeepsAFileThatNamesANewRule() {
        val text = """
            {"format":"radio-signatures","formatVersion":1,"publisher":"fieldwatch","catalogVersion":1,"fleets":[
              {"id":"fleet-hearing-aid","name":"Hearing aid","matchAny":true,"kind":"HEALTH","rules":[
                {"kind":"NOT_A_RULE","text":"0A40","radio":"BLE"},
                {"kind":"SERVICE_UUID","text":"1854","radio":"BLE"}
              ]}
            ]}
        """.trimIndent()
        val parsed = SignatureExchange.parsePack(text)
        assertFalse(parsed.newer)
        assertEquals(1, parsed.pack.formatVersion)
        val row = parsed.pack.fleets.single()
        assertTrue(row.visibleOnPhone())
        assertTrue(row.matchAny)
        assertTrue(row.rules.first().foreign.toString().contains("NOT_A_RULE"))
        val again = SignatureExchange.encode(parsed.pack)
        assertTrue(again.contains("NOT_A_RULE"))
        assertTrue(again.contains("1854"))
        val access = sighting(RadioKind.BLE, "7C:42:62:11:22:04").copy(serviceUuids = listOf("1854"))
        val onlyNew = sighting(RadioKind.BLE, "7C:42:62:11:22:0A")
        val hits = SignatureEngine().match(listOf(access, onlyNew), parsed.pack.fleets)
        assertEquals(setOf("fleet-hearing-aid"), hits.getValue(access.key))
        assertFalse("unknown kind alone", "fleet-hearing-aid" in hits.getValue(onlyNew.key))

        val required = text.replace("\"matchAny\":true", "\"matchAny\":false")
        val closed = SignatureExchange.parsePack(required)
        assertFalse(closed.pack.fleets.single().visibleOnPhone())
        val closedHits = SignatureEngine().match(listOf(access), closed.pack.fleets)
        assertFalse("required unknown rule", "fleet-hearing-aid" in closedHits.getValue(access.key))
    }

    @Test
    fun baselinePackOmitsAppearanceAndRsiKeepsIt() {
        val fleet = stock.single { it.id == "fleet-hearing-aid" }
        val baseline = SignatureExchange.parse(
            SignatureExchange.encode(SignatureExchange.pack(listOf(fleet), 135, "stock", "")),
        )
        val rsi = SignatureExchange.parse(
            SignatureExchange.encode(SignatureExchange.exportPack(listOf(fleet), 135, "stock", "")),
        )
        assertEquals("fieldwatch-signatures", baseline.format)
        assertEquals(1, baseline.formatVersion)
        assertEquals(
            listOf(
                MatchRule(RuleKind.SERVICE_UUID, text = "1854", radio = RadioKind.BLE),
                MatchRule(
                    RuleKind.SERVICE_UUID,
                    text = "7D74F4BD-C74A-4431-862C-CCE884371592",
                    radio = RadioKind.BLE,
                ),
                MatchRule(RuleKind.SERVICE_UUID, text = "FDF0", radio = RadioKind.BLE),
            ),
            baseline.fleets.single().rules,
        )
        assertEquals("radio-signatures", rsi.format)
        assertEquals(1, rsi.formatVersion)
        assertEquals(fleet.rules, rsi.fleets.single().rules)
        assertTrue(rsi.fleets.single().rules.any { it.kind == RuleKind.APPEARANCE })
    }

    @Test
    fun parsePackDropsUnknownDecodeSourceKeepsSignature() {
        val fleet = stock.first { it.id == "fleet-govee" }
        val json = SignatureExchange.encode(
            SignatureExchange.pack(listOf(fleet), 90, "test", "now"),
        ).replace("\"source\": \"manufacturerData\"", "\"source\": \"vendorIe\"")
        val parsed = SignatureExchange.parsePack(json)
        assertEquals(1, parsed.skippedDecode)
        val row = parsed.pack.fleets.single()
        assertEquals("fleet-govee", row.id)
        assertTrue(row.rules.isNotEmpty())
        assertEquals(null, row.decode)
    }

    @Test
    fun overlayStockKeepsLocalDecodeWhenPackSkippedIt() {
        val local = stock.first { it.id == "fleet-ruuvi" }
        assertTrue(local.decode != null)
        val incoming = local.copy(decode = null, notes = "from pack")
        val (next, result) = SignatureExchange.overlayStock(listOf(local), listOf(incoming))
        assertEquals(null, result.error)
        val row = next.first { it.id == "fleet-ruuvi" }
        assertEquals("from pack", row.notes)
        assertEquals(local.decode, row.decode)
    }

    @Test
    fun overlayStockDoesNotClobberCustomWithSameId() {
        val stockRow = stock.first { it.id == "fleet-govee" }
        val custom = stockRow.copy(builtIn = false, name = "My Govee")
        val incoming = stockRow.copy(attentionNote = "stock attention")
        val (next, result) = SignatureExchange.overlayStock(listOf(custom), listOf(incoming))
        assertEquals(0, result.updated)
        assertEquals(0, result.added)
        assertEquals("My Govee", next.single().name)
        assertTrue(next.single().attentionNote.isEmpty())
    }

    @Test
    fun parseAcceptsLegacySpectreFormat() {
        val json = SignatureExchange.encode(
            SignatureExchange.pack(
                fleets = stock.take(1),
                catalogVersion = 1,
                appVersion = "1.2.14",
                exportedAt = "2026-09-15T00:00:00Z",
            ),
        ).replace("fieldwatch-signatures", "spectre-signatures")
        val pack = SignatureExchange.parse(json)
        assertEquals("spectre-signatures", pack.format)
        assertEquals(1, pack.fleets.size)
    }

    @Test
    fun customSignatureAddsAndNameCollisionRenames() {
        val custom = Fleet(
            id = "custom-pete-wifi",
            name = "Pete Test AP",
            rules = listOf(
                MatchRule(RuleKind.NAME_GLOB, text = "PeteTest*", radio = RadioKind.WIFI),
            ),
        )
        val (added, addResult) = SignatureExchange.merge(stock, listOf(custom))
        assertEquals(1, addResult.added)
        assertEquals(0, addResult.renamed)
        assertTrue(added.any { it.id == custom.id && it.name == "Pete Test AP" && !it.builtIn })

        val cloneName = custom.copy(id = "custom-pete-wifi-2", name = "Cisco")
        val (renamed, renameResult) = SignatureExchange.merge(stock, listOf(cloneName))
        assertEquals(1, renameResult.added)
        assertEquals(1, renameResult.renamed)
        assertTrue(renamed.any { it.id == "custom-pete-wifi-2" && it.name == "Cisco (imported)" })
    }

    @Test
    fun importedBodywornStaysBodyworn() {
        val custom = Fleet(
            id = "custom-old-bodyworn",
            name = "Old body cam",
            kind = SignatureClass.BODYWORN,
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "BodyCam")),
        )
        val (added, result) = SignatureExchange.merge(stock, listOf(custom))
        assertEquals(1, result.added)
        val row = added.first { it.id == custom.id }
        assertEquals(SignatureClass.BODYWORN, row.kind)
        assertEquals("", row.kindRaw)
    }

    @Test
    fun exportPackIsRadioSignaturesAndPublishesBuiltInOnly() {
        val custom = Fleet(
            id = "custom-bag",
            name = "Bag",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "Bag")),
        )
        val json = SignatureExchange.encode(
            SignatureExchange.exportPack(
                fleets = listOf(stock.first(), custom),
                catalogVersion = 113,
                appVersion = "1.1.44",
                exportedAt = "now",
            ),
        )
        assertTrue(json.contains("\"format\": \"radio-signatures\""))
        val pack = SignatureExchange.parse(json)
        assertEquals(SignaturePack.RSI_FORMAT, pack.format)
        assertEquals(SignaturePack.PUBLISHER, pack.publisher)
        assertEquals(SignaturePack.PUBLISHER, pack.fleets.first { it.builtIn }.publisher)
        assertEquals("", pack.fleets.first { it.id == "custom-bag" }.publisher)
    }

    @Test
    fun sameIdWithMissingPublisherStaysOneRow() {
        val local = stock.first { it.id == "fleet-govee" }
        val incoming = local.copy(publisher = "fieldwatch")
        val (merged, result) = SignatureExchange.merge(listOf(local), listOf(incoming))
        assertEquals(1, merged.size)
        assertEquals(0, result.merged)
        assertEquals(1, result.skipped)
        assertEquals("fieldwatch", merged.single().publisher)
        assertEquals("fleet-govee", merged.single().id)
    }

    @Test
    fun differentPublisherSameIdIsASecondSignature() {
        val local = stock.first { it.id == "fleet-govee" }.copy(publisher = "fieldwatch")
        val incoming = local.copy(publisher = "example.com", name = "Other Govee")
        val (merged, result) = SignatureExchange.merge(listOf(local), listOf(incoming))
        assertEquals(1, result.added)
        val other = merged.first { it.publisher == "example.com" }
        assertEquals("example.com:fleet-govee", other.id)
        val exported = SignatureExchange.parse(
            SignatureExchange.encode(SignatureExchange.exportPack(merged, 1, "1.1.44", "now")),
        )
        assertEquals("fleet-govee", exported.fleets.first { it.publisher == "example.com" }.id)
        assertEquals("fleet-govee", exported.fleets.first { it.publisher == "fieldwatch" }.id)
    }

    @Test
    fun otherRadioIsLoadedHiddenAndDoesNotMatch() {
        val json = """
            {"format":"radio-signatures","formatVersion":1,"publisher":"example.com","catalogVersion":1,"fleets":[
              {"id":"fleet-433","name":"Sensor","publisher":"example.com","matchAny":false,"rules":[
                {"kind":"NAME_CONTAINS","text":"Sensor","radio":"ISM433"}
              ]},
              {"id":"fleet-mix","name":"Mix","matchAny":true,"rules":[
                {"kind":"NAME_CONTAINS","text":"Desk","radio":"WIFI"},
                {"kind":"PULSE","text":"x","radio":"ISM433","extra":1}
              ]},
              {"id":"fleet-all","name":"All","matchAny":false,"rules":[
                {"kind":"NAME_CONTAINS","text":"Desk","radio":"WIFI"},
                {"kind":"NAME_CONTAINS","text":"Nope","radio":"ISM433"}
              ]},
              {"id":"fleet-off","name":"Off","matchAny":false,"rules":[
                {"kind":"NAME_CONTAINS","text":"Desk","radio":"WIFI"},
                {"kind":"NAME_CONTAINS","text":"Nope","radio":"ISM433","enabled":false}
              ]}
            ]}
        """.trimIndent()
        val parsed = SignatureExchange.parsePack(json)
        assertFalse(parsed.newer)
        val fleets = parsed.pack.fleets
        assertFalse(fleets[0].visibleOnPhone())
        assertTrue(fleets[1].visibleOnPhone())
        assertFalse(fleets[2].visibleOnPhone())
        assertTrue(fleets[3].visibleOnPhone())
        val wifi = sighting(kind = RadioKind.WIFI, mac = "AA:BB:CC:11:22:33", name = "Desk")
        val hits = SignatureEngine().match(listOf(wifi), fleets).getValue(wifi.key)
        assertFalse("fleet-433" in hits)
        assertTrue("fleet-mix" in hits)
        assertFalse("fleet-all" in hits)
        assertTrue("fleet-off" in hits)
        val encoded = SignatureExchange.encode(parsed.pack)
        assertTrue(encoded.contains("ISM433"))
        assertTrue(encoded.contains("PULSE"))
        assertTrue(encoded.contains("extra"))
        val again = SignatureExchange.parse(encoded)
        assertEquals(4, again.fleets.size)
        assertEquals("example.com", again.fleets.first { it.id == "fleet-433" }.publisher)
    }

    @Test
    fun omittedServiceUuidDoesNotMatchWifi() {
        val fleet = Fleet(
            id = "fleet-svc",
            name = "Svc",
            matchAny = true,
            rules = listOf(MatchRule(RuleKind.SERVICE_UUID, text = "FEA0")),
        )
        val wifi = sighting(kind = RadioKind.WIFI, mac = "AA:BB:CC:11:22:33", name = "FEA0").copy(
            serviceUuids = listOf("FEA0"),
        )
        val ble = bleUuid("AA:BB:CC:DD:EE:09", "", "FEA0")
        val engine = SignatureEngine()
        assertFalse("fleet-svc" in engine.match(listOf(wifi), listOf(fleet)).getValue(wifi.key))
        assertTrue("fleet-svc" in engine.match(listOf(ble), listOf(fleet)).getValue(ble.key))
    }

    @Test
    fun matchAllIgnoresARuleForTheOtherRadio() {
        val fleet = Fleet(
            id = "fleet-split",
            name = "Split",
            matchAny = false,
            rules = listOf(
                MatchRule(RuleKind.NAME_CONTAINS, text = "Ray", radio = RadioKind.BLE),
                MatchRule(RuleKind.NAME_CONTAINS, text = "Ray", radio = RadioKind.WIFI),
            ),
        )
        assertTrue(fleet.visibleOnPhone())
        val engine = SignatureEngine()
        val wifi = sighting(kind = RadioKind.WIFI, mac = "AA:BB:CC:11:22:33", name = "Ray")
        val bleHit = ble(name = "Ray")
        assertTrue("fleet-split" in engine.match(listOf(wifi), listOf(fleet)).getValue(wifi.key))
        assertTrue("fleet-split" in engine.match(listOf(bleHit), listOf(fleet)).getValue(bleHit.key))
        val ray = sighting(kind = RadioKind.WIFI, mac = "AA:BB:CC:11:22:44", name = "RayNeo X")
        assertFalse("fleet-rayneo" in engine.match(listOf(ray), stock).getValue(ray.key))
    }

    @Test
    fun overlayKeepsBodywornClass() {
        val local = Fleet(
            id = "fleet-old-body",
            name = "Old",
            builtIn = true,
            kind = SignatureClass.BODYWORN,
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "Cam")),
        )
        val (next, result) = SignatureExchange.overlayStock(
            listOf(local),
            listOf(local.copy(notes = "kept")),
        )
        assertEquals(1, result.updated)
        assertEquals(SignatureClass.BODYWORN, next.single().kind)
    }

    @Test
    fun extraRuleOnStockRowMerges() {
        val cisco = stock.first { it.id == "fleet-cisco" }
        val extra = cisco.copy(
            rules = cisco.rules + MatchRule(
                RuleKind.NAME_GLOB,
                text = "PeteCiscoLab*",
                radio = RadioKind.WIFI,
            ),
        )
        val (merged, result) = SignatureExchange.merge(stock, listOf(extra))
        assertEquals(1, result.merged)
        assertEquals(0, result.added)
        val after = merged.first { it.id == "fleet-cisco" }
        assertEquals(cisco.rules.size + 1, after.rules.size)
        assertTrue(after.rules.any { it.text == "PeteCiscoLab*" })
    }

    @Test
    fun sameRulesDifferentIdAreSkipped() {
        val cisco = stock.first { it.id == "fleet-cisco" }
        val clone = cisco.copy(id = "not-cisco", name = "Cisco clone")
        val (_, result) = SignatureExchange.merge(stock, listOf(clone))
        assertEquals(0, result.added)
        assertEquals(1, result.skipped)
    }

    @Test
    fun parseRejectsLogsAndEmpty() {
        val log = "timestamp,iso,kind,mac,name\n1,x,WIFI,AA:BB:CC:DD:EE:FF,test\n"
        try {
            SignatureExchange.parse(log)
            throw AssertionError("expected parse to fail")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Not a Fieldwatch signature pack"))
        }
        try {
            SignatureExchange.parse("")
            throw AssertionError("expected parse to fail")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("empty"))
        }
    }

    @Test
    fun matcherStillHitsAfterImportAndRespectsRadio() {
        val custom = Fleet(
            id = "custom-pete-wifi",
            name = "Pete Test AP",
            matchAny = true,
            rules = listOf(
                MatchRule(RuleKind.NAME_GLOB, text = "PeteTest*", radio = RadioKind.WIFI),
            ),
        )
        val (fleets, result) = SignatureExchange.merge(stock, listOf(custom))
        assertEquals(1, result.added)

        val engine = SignatureEngine()
        val ciscoAp = sighting(
            kind = RadioKind.WIFI,
            mac = "00:00:0C:11:22:33",
            name = "Campus",
        )
        val unifiVirtual = sighting(
            kind = RadioKind.WIFI,
            mac = "82:F9:2C:00:00:01",
            name = "Deep Learning",
            ies = listOf("00:50:F2", "00:0F:AC", "AC:8B:A9"),
        )
        val peteAp = sighting(
            kind = RadioKind.WIFI,
            mac = "AA:BB:CC:11:22:33",
            name = "PeteTest-lab",
        )
        val peteBle = sighting(
            kind = RadioKind.BLE,
            mac = "AA:BB:CC:11:22:33",
            name = "PeteTest-lab",
        )
        val airTag = sighting(
            kind = RadioKind.BLE,
            mac = "F4:5C:89:00:00:01",
            name = "AirTag",
        )
        val ciscoOnBle = sighting(
            kind = RadioKind.BLE,
            mac = "00:00:0C:11:22:33",
            name = "Campus",
        )

        val hits = engine.match(
            listOf(ciscoAp, unifiVirtual, peteAp, peteBle, airTag, ciscoOnBle),
            fleets,
        )
        assertTrue("Cisco OUI on Wi-Fi", "fleet-cisco" in hits.getValue(ciscoAp.key))
        assertTrue("UniFi vendor IE on virtual BSSID", "fleet-unifi-ap" in hits.getValue(unifiVirtual.key))
        assertTrue("imported Wi-Fi glob", "custom-pete-wifi" in hits.getValue(peteAp.key))
        assertFalse("imported Wi-Fi glob must not hit BLE", "custom-pete-wifi" in hits.getValue(peteBle.key))
        assertTrue("AirTag name on BLE", "fleet-airtag" in hits.getValue(airTag.key))
        assertFalse("Cisco must not label BLE", "fleet-cisco" in hits.getValue(ciscoOnBle.key))

        val again = engine.match(listOf(ciscoAp), fleets)
        assertTrue(again.getValue(ciscoAp.key).contains("fleet-cisco"))
    }

    @Test
    fun fieldUnmatchedWifiGetsUniqueApAndVehicleRows() {
        val engine = SignatureEngine()
        val ruijie = sighting(RadioKind.WIFI, "F0:74:8D:11:22:33", "MAB Family")
        val reyee = sighting(RadioKind.WIFI, "AA:BB:CC:11:22:33", "@Reyee-s3F2D")
        val dwnet = sighting(RadioKind.WIFI, "2C:67:BE:11:22:33", "MorrellHouse")
        val wavlink = sighting(RadioKind.WIFI, "80:3F:5D:11:22:33", "WAVLINK-N")
        val glinet = sighting(RadioKind.WIFI, "94:83:C4:11:22:33", "Academy - 6805")
        val keepTruckin = sighting(RadioKind.WIFI, "00:25:CA:11:22:33", "KeepTruckin Hotspot - HB492085")
        val pnet = sighting(RadioKind.WIFI, "98:5D:46:11:22:33", "PNet20267513")
        val toyota = sighting(RadioKind.WIFI, "E0:2D:F0:11:22:33", "TOYOTA Sienna_3dabe4e96405")
        val carPlay = sighting(RadioKind.WIFI, "FC:98:16:11:22:33", "BMW 51919 CarPlay")
        val uconnect = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:01", "Uconnect-4326653b")
        val hpPrint = sighting(RadioKind.WIFI, "F0:92:1C:11:22:33", "HP-Print-34-ENVY 4500 series")
        val house = sighting(RadioKind.WIFI, "9C:4F:5F:11:22:33", "Jameson")
        val hits = engine.match(
            listOf(
                ruijie, reyee, dwnet, wavlink, glinet, keepTruckin, pnet,
                toyota, carPlay, uconnect, hpPrint, house,
            ),
            stock,
        )
        assertTrue("Ruijie OUI", "fleet-ruijie" in hits.getValue(ruijie.key))
        assertTrue("Reyee factory SSID", "fleet-ruijie" in hits.getValue(reyee.key))
        assertTrue("DWnet OUI", "fleet-dwnet" in hits.getValue(dwnet.key))
        assertTrue("WAVLINK SSID", "fleet-wavlink" in hits.getValue(wavlink.key))
        assertTrue("GL.iNet OUI", "fleet-glinet" in hits.getValue(glinet.key))
        assertTrue("KeepTruckin is Motive", "fleet-motive" in hits.getValue(keepTruckin.key))
        assertTrue("PeopleNet", "fleet-peoplenet" in hits.getValue(pnet.key))
        assertTrue("Toyota factory SSID", "fleet-toyota" in hits.getValue(toyota.key))
        assertTrue("CarPlay in-car", "fleet-carplay" in hits.getValue(carPlay.key))
        assertTrue("Uconnect", "fleet-uconnect" in hits.getValue(uconnect.key))
        assertTrue("HP-Print", "fleet-hp" in hits.getValue(hpPrint.key))
        assertTrue("house SSID stays unmatched", hits.getValue(house.key).isEmpty())
    }

    @Test
    fun wifiOui24UniversalClearsLocalBitOnly() {
        assertEquals("00095B", MacUtil.wifiOui24Universal("02:09:5B:11:22:33"))
        assertEquals("1C3BF3", MacUtil.wifiOui24Universal("1E:3B:F3:AA:BB:CC"))
        assertNull(MacUtil.wifiOui24Universal("00:09:5B:11:22:33"))
        assertNull(MacUtil.wifiOui24Universal("03:09:5B:11:22:33"))
        assertTrue(MacUtil.isRandomized("02:09:5B:11:22:33"))
    }

    @Test
    fun virtualBssidHitsCatalogOuiNotMacPinOrBle() {
        val engine = SignatureEngine()
        val netgearVirtual = sighting(RadioKind.WIFI, "02:09:5B:11:22:33", "Jameson")
        val tplinkVirtual = sighting(RadioKind.WIFI, "1E:3B:F3:AA:BB:CC", "SmithWifi")
        val netgearBle = sighting(RadioKind.BLE, "02:09:5B:11:22:33", "Jameson")
        val burned = sighting(RadioKind.WIFI, "00:09:5B:11:22:33", "Jameson")
        val pinFleet = Fleet(
            id = "custom-pin",
            name = "Pinned NETGEAR radio",
            matchAny = true,
            rules = listOf(
                MatchRule(RuleKind.MAC_PREFIX, text = "00:09:5B:11:22:33", radio = RadioKind.WIFI),
            ),
        )
        val hits = engine.match(
            listOf(netgearVirtual, tplinkVirtual, netgearBle, burned),
            stock + pinFleet,
        )
        assertTrue("NETGEAR virtual BSSID", "fleet-netgear" in hits.getValue(netgearVirtual.key))
        assertTrue("TP-Link virtual BSSID", "fleet-tplink" in hits.getValue(tplinkVirtual.key))
        assertFalse("BLE must not recover Wi-Fi OUI", "fleet-netgear" in hits.getValue(netgearBle.key))
        assertTrue("universal NETGEAR still hits", "fleet-netgear" in hits.getValue(burned.key))
        assertFalse("MAC pin does not follow virtual BSSID", "custom-pin" in hits.getValue(netgearVirtual.key))
        assertTrue("MAC pin still exact", "custom-pin" in hits.getValue(burned.key))
        assertTrue("virtual still marked randomized", netgearVirtual.randomized)
    }

    @Test
    fun phoneHotspotHuaweiAndPlumeCatchFactoryWifi() {
        val engine = SignatureEngine()
        val androidAp = sighting(RadioKind.WIFI, "C2:11:22:33:44:55", "AndroidAP_1234")
        val galaxy = sighting(RadioKind.WIFI, "C2:11:22:33:44:56", "Galaxy A54 5G")
        val galaxyDash = sighting(RadioKind.WIFI, "C2:11:22:33:44:57", "Galaxy-A54-XXXX")
        val pixel = sighting(RadioKind.WIFI, "C2:11:22:33:44:58", "Pixel 8")
        val iphone = sighting(RadioKind.WIFI, "C2:11:22:33:44:59", "Pete's iPhone")
        val custom = sighting(RadioKind.WIFI, "C2:11:22:33:44:5A", "PeteHotspot")
        val galaxyBle = sighting(RadioKind.BLE, "C2:11:22:33:44:5B", "Galaxy A54 5G")
        val huaweiName = sighting(RadioKind.WIFI, "C2:AA:BB:CC:DD:01", "HUAWEI-B535")
        val huaweiOui = sighting(RadioKind.WIFI, "00:18:82:11:22:33", "Jameson")
        val plumeOui = sighting(RadioKind.WIFI, "60:B4:F7:11:22:33", "SmithWifi")
        val superPod = sighting(RadioKind.WIFI, "C2:AA:BB:CC:DD:02", "SuperPod-setup")
        val hits = engine.match(
            listOf(
                androidAp, galaxy, galaxyDash, pixel, iphone, custom, galaxyBle,
                huaweiName, huaweiOui, plumeOui, superPod,
            ),
            stock,
        )
        assertTrue("AndroidAP", "fleet-phone-hotspot" in hits.getValue(androidAp.key))
        assertTrue("Galaxy space", "fleet-phone-hotspot" in hits.getValue(galaxy.key))
        assertTrue("Galaxy dash", "fleet-phone-hotspot" in hits.getValue(galaxyDash.key))
        assertTrue("Pixel", "fleet-phone-hotspot" in hits.getValue(pixel.key))
        assertTrue("iPhone stays Apple Device", "fleet-apple-device" in hits.getValue(iphone.key))
        assertFalse("iPhone is not Phone hotspot", "fleet-phone-hotspot" in hits.getValue(iphone.key))
        assertTrue("custom hotspot unmatched", hits.getValue(custom.key).isEmpty())
        assertFalse("Galaxy BLE is not Phone hotspot", "fleet-phone-hotspot" in hits.getValue(galaxyBle.key))
        assertTrue("Huawei factory SSID", "fleet-huawei" in hits.getValue(huaweiName.key))
        assertTrue("Huawei OUI renamed", "fleet-huawei" in hits.getValue(huaweiOui.key))
        assertTrue("Plume OUI renamed", "fleet-plume" in hits.getValue(plumeOui.key))
        assertTrue("SuperPod name", "fleet-plume" in hits.getValue(superPod.key))
    }

    @Test
    fun ringSsidOnUgsiOuiIsRingNotFlock() {
        val engine = SignatureEngine()
        val ring = sighting(RadioKind.WIFI, "E0:4F:43:DC:6C:94", "Ring-dc6c94")
        val module = sighting(RadioKind.WIFI, "70:C9:4E:11:22:33", "Home")
        val pole = sighting(RadioKind.WIFI, "B4:1E:52:00:00:01", "Flock-ABCDEF")
        val hits = engine.match(listOf(ring, module, pole), stock)
        assertTrue("Ring glob", "fleet-ring" in hits.getValue(ring.key))
        assertFalse("UGSI is not Flock", "fleet-flock-cameras" in hits.getValue(ring.key))
        assertFalse("UGSI is not LiteOn row", "fleet-liteon-camera-radio" in hits.getValue(ring.key))
        assertTrue("LiteOn prefix labels module row", "fleet-liteon-camera-radio" in hits.getValue(module.key))
        assertFalse("LiteOn prefix is not Extra-attention Flock", "fleet-flock-cameras" in hits.getValue(module.key))
        assertTrue("Flock IEEE + name", "fleet-flock-cameras" in hits.getValue(pole.key))
        val ringDevice = ring.copy(fleetIds = hits.getValue(ring.key))
        val moduleDevice = module.copy(fleetIds = hits.getValue(module.key))
        val poleDevice = pole.copy(fleetIds = hits.getValue(pole.key))
        assertTrue(ringDevice.attentionNotes(stock).none { it.first.contains("Flock") })
        assertTrue(moduleDevice.attentionNotes(stock).isEmpty())
        assertTrue(poleDevice.attentionNotes(stock).any { it.first == "Flock Safety Cameras" })
        val ringGuess = DeviceExplain.guess(ringDevice, listOf("LiteOn camera radio", "Ring"))
        assertTrue(ringGuess.headline, ringGuess.headline.contains("Ring", ignoreCase = true))
    }

    @Test
    fun xuntongMfgHitsPenguinNotRaven() {
        val engine = SignatureEngine()
        val pack = ble(name = "", manufacturerId = 0x09C8, mac = "AA:BB:CC:DD:EE:08")
        val ravenNamed = ble(name = "RAVEN-1", mac = "AA:BB:CC:DD:EE:09")
        val hits = engine.match(listOf(pack, ravenNamed), stock)
        assertTrue("XUNTONG is Penguin battery", "fleet-penguin" in hits.getValue(pack.key))
        assertFalse("XUNTONG is not Raven", "fleet-raven" in hits.getValue(pack.key))
        assertTrue("RAVEN name stays Raven", "fleet-raven" in hits.getValue(ravenNamed.key))
        assertFalse("RAVEN name is not Penguin", "fleet-penguin" in hits.getValue(ravenNamed.key))
    }

    @Test
    fun axonBwcdeviceMatchesServiceDataNotName() {
        val engine = SignatureEngine()
        val tagged = ble(name = "", mac = "AA:BB:CC:11:22:33").copy(
            facts = RadioFacts(
                serviceData = listOf(ServiceDataRecord("FE6B", "41584A414E5553425743444556494345")),
            ),
        )
        val reversed = ble(name = "", mac = "AA:BB:CC:11:22:34").copy(
            facts = RadioFacts(
                serviceData = listOf(ServiceDataRecord("FC81", "454349564544435742")),
            ),
        )
        val namedOnly = ble(name = "BWCDEVICE", mac = "AA:BB:CC:11:22:35")
        val hits = engine.match(listOf(tagged, reversed, namedOnly), stock)
        assertTrue("BWCDEVICE in service data", "fleet-axon" in hits.getValue(tagged.key))
        assertTrue("byte-reversed BWCDEVICE", "fleet-axon" in hits.getValue(reversed.key))
        assertFalse("name-only BWCDEVICE is not Axon", "fleet-axon" in hits.getValue(namedOnly.key))
    }

    @Test
    fun dultFcb2ServiceDataHitsNotUuidList() {
        val engine = SignatureEngine()
        val tagged = ble(name = "", mac = "AA:BB:CC:11:22:40").copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCB2", "0100"))),
        )
        val uuidOnly = bleUuid("AA:BB:CC:11:22:41", "", "FCB2")
        val hits = engine.match(listOf(tagged, uuidOnly), stock)
        assertTrue("FCB2 service data is DULT", "fleet-dult" in hits.getValue(tagged.key))
        assertFalse("FCB2 UUID list is not DULT", "fleet-dult" in hits.getValue(uuidOnly.key))
        assertTrue(stock.single { it.id == "fleet-dult" }.attentionNote.isBlank())
    }

    @Test
    fun ravenWifiDirectSsidHitsRavenOnly() {
        val engine = SignatureEngine()
        val raven = sighting(RadioKind.WIFI, "00:0A:F5:86:56:DD", "DIRECT-rR-Raven-607")
        val genericDirect = sighting(RadioKind.WIFI, "02:11:22:33:44:55", "DIRECT-xy-LivingRoom")
        val hits = engine.match(listOf(raven, genericDirect), stock)
        assertTrue("Raven SSID", "fleet-raven" in hits.getValue(raven.key))
        assertFalse("Raven is not Unknown", "fleet-unknown" in hits.getValue(raven.key))
        assertFalse("generic DIRECT- is unmatched", "fleet-unknown" in hits.getValue(genericDirect.key))
        assertTrue("generic DIRECT- has no stock family", hits.getValue(genericDirect.key).isEmpty())
    }

    @Test
    fun digitalAllyOuiAndFirstVuNameHit() {
        val engine = SignatureEngine()
        val oui = sighting(RadioKind.BLE, "00:23:BD:11:22:33", "")
        val named = sighting(RadioKind.WIFI, "02:11:22:33:44:55", "FirstVu-PRO")
        val hits = engine.match(listOf(oui, named), stock)
        assertTrue("Digital Ally OUI", "fleet-digital-ally" in hits.getValue(oui.key))
        assertTrue("FirstVu name", "fleet-digital-ally" in hits.getValue(named.key))
    }

    @Test
    fun pendantUuidsAndNamesHit() {
        val engine = SignatureEngine()
        val limitless = bleUuid("AA:BB:CC:DD:EE:01", "Limitless", "632DE001-604C-446B-A80F-7963E950F3FB")
        val bee = bleUuid("AA:BB:CC:DD:EE:02", "Bee Pioneer", "03D5D5C4-A86C-11EE-9D89-8F2089A49E7E")
        val friend = bleUuid("AA:BB:CC:DD:EE:03", "", "1A3FD0E7-B1F3-AC9E-2E49-B647B2C4F8DA")
        val omi = bleUuid("AA:BB:CC:DD:EE:04", "Omi", "")
        val naomi = bleUuid("AA:BB:CC:DD:EE:05", "Naomi", "")
        val arduino = bleUuid("AA:BB:CC:DD:EE:06", "ESP32", "19B10000-E8F2-537E-4F6C-D104768A1214")
        val hits = engine.match(listOf(limitless, bee, friend, omi, naomi, arduino), stock)
        assertTrue("Limitless UUID", "fleet-limitless" in hits.getValue(limitless.key))
        assertTrue("Bee UUID", "fleet-bee" in hits.getValue(bee.key))
        assertTrue("Friend UUID", "fleet-friend-pendant" in hits.getValue(friend.key))
        assertTrue("Omi name", "fleet-omi" in hits.getValue(omi.key))
        assertFalse("Naomi is not Omi", "fleet-omi" in hits.getValue(naomi.key))
        assertFalse("Arduino 19B10000 is not Omi", "fleet-omi" in hits.getValue(arduino.key))
    }

    @Test
    fun overlayStockDropsRetiredUnknownSignature() {
        val unknown = Fleet(
            id = "fleet-unknown",
            name = "Unknown Signature",
            builtIn = true,
            kind = SignatureClass.OTHER,
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "DIRECT-")),
        )
        val (next, _) = SignatureExchange.overlayStock(listOf(unknown) + stock.take(3), stock.take(3))
        assertFalse(next.any { it.id == "fleet-unknown" })
    }

    @Test
    fun carlinkAdapterHitsGlobAndPanasonicOuiNotAlpsAlone() {
        val engine = SignatureEngine()
        val named = sighting(RadioKind.WIFI, "CC:57:63:11:22:33", "CARLINK-7D0AF4")
        val randNamed = sighting(RadioKind.WIFI, "C2:11:22:33:44:55", "CARLINK-B6789A")
        val panasonicRenamed = sighting(RadioKind.WIFI, "CC:57:63:AA:BB:CC", "MyCar")
        val zhuolian = sighting(RadioKind.WIFI, "68:8F:C9:11:22:33", "CARLINK-ABCDEF")
        val toyotaAlps = sighting(RadioKind.WIFI, "E0:2D:F0:11:22:33", "TOYOTA Sienna_3dabe4e96405")
        val alpsHouse = sighting(RadioKind.WIFI, "E0:2D:F0:44:55:66", "Jameson")
        val hits = engine.match(
            listOf(named, randNamed, panasonicRenamed, zhuolian, toyotaAlps, alpsHouse),
            stock,
        )
        assertTrue("Panasonic + glob", "fleet-carlink" in hits.getValue(named.key))
        assertTrue("randomized BSSID still hits glob", "fleet-carlink" in hits.getValue(randNamed.key))
        assertTrue("Panasonic OUI renamed SSID", "fleet-carlink" in hits.getValue(panasonicRenamed.key))
        assertTrue("Zhuolian + glob", "fleet-carlink" in hits.getValue(zhuolian.key))
        assertFalse("Toyota on Alps Alpine is not CARLINK", "fleet-carlink" in hits.getValue(toyotaAlps.key))
        assertTrue("Toyota factory SSID still Toyota", "fleet-toyota" in hits.getValue(toyotaAlps.key))
        assertFalse("Alps Alpine house SSID is not CARLINK", "fleet-carlink" in hits.getValue(alpsHouse.key))
    }

    @Test
    fun rokuHiddenWifiDirectHitsVendorIeNotWps() {
        val engine = SignatureEngine()
        val hidden = sighting(
            kind = RadioKind.WIFI,
            mac = "C2:D2:F3:E1:1D:02",
            name = "",
            ies = listOf("00:50:F2", "50:6F:9A", "C8:3A:6B"),
        )
        val wpsOnly = sighting(
            kind = RadioKind.WIFI,
            mac = "C2:D2:F3:E1:1D:03",
            name = "",
            ies = listOf("00:50:F2", "50:6F:9A"),
        )
        val factory = sighting(
            kind = RadioKind.WIFI,
            mac = "AA:BB:CC:00:00:02",
            name = "DIRECT-roku-abcd",
        )
        val burned = sighting(
            kind = RadioKind.WIFI,
            mac = "C8:3A:6B:11:22:33",
            name = "",
        )
        val onBle = sighting(
            kind = RadioKind.BLE,
            mac = "C8:3A:6B:11:22:33",
            name = "",
        )
        val hits = engine.match(listOf(hidden, wpsOnly, factory, burned, onBle), stock)
        assertTrue("Roku vendor IE on randomized BSSID", "fleet-roku" in hits.getValue(hidden.key))
        assertFalse("WPS/P2P IEs are not Roku", "fleet-roku" in hits.getValue(wpsOnly.key))
        assertTrue("DIRECT-roku factory SSID", "fleet-roku" in hits.getValue(factory.key))
        assertTrue("Roku burned-in OUI", "fleet-roku" in hits.getValue(burned.key))
        assertFalse("Roku must not label BLE", "fleet-roku" in hits.getValue(onBle.key))
    }

    @Test
    fun franklinRg3100HitsOuiAndFactorySsidNotQualcommIe() {
        val engine = SignatureEngine()
        val burned = sighting(
            kind = RadioKind.WIFI,
            mac = "50:FB:FF:02:CA:C8",
            name = "RG3100-8434 guest",
            ies = listOf("00:50:F2", "8C:FD:F0"),
        )
        val renamed = sighting(
            kind = RadioKind.WIFI,
            mac = "50:FB:FF:11:22:33",
            name = "HouseNet",
        )
        val factoryOnly = sighting(
            kind = RadioKind.WIFI,
            mac = "AA:BB:CC:00:00:03",
            name = "RG3100-8434 guest",
        )
        val qualcommOnly = sighting(
            kind = RadioKind.WIFI,
            mac = "AA:BB:CC:00:00:04",
            name = "HouseNet",
            ies = listOf("8C:FD:F0"),
        )
        val electric = sighting(
            kind = RadioKind.WIFI,
            mac = "00:12:27:11:22:33",
            name = "Pump",
        )
        val hits = engine.match(listOf(burned, renamed, factoryOnly, qualcommOnly, electric), stock)
        assertTrue("Franklin OUI + RG3100 guest", "fleet-franklin" in hits.getValue(burned.key))
        assertTrue("Franklin OUI renamed SSID", "fleet-franklin" in hits.getValue(renamed.key))
        assertTrue("RG3100 factory SSID", "fleet-franklin" in hits.getValue(factoryOnly.key))
        assertFalse("Qualcomm chip IE is not Franklin", "fleet-franklin" in hits.getValue(qualcommOnly.key))
        assertFalse("Franklin Electric is not the gateway row", "fleet-franklin" in hits.getValue(electric.key))
    }

    @Test
    fun samsungApplianceAndEcoWaterFactorySsids() {
        val engine = SignatureEngine()
        val fridge = sighting(RadioKind.WIFI, "1C:E8:9E:01:8F:92", "[fridge]_E30AJT5133207Z")
        val oven = sighting(RadioKind.WIFI, "34:FC:99:11:22:33", "[oven] Samsung")
        val h2o = sighting(RadioKind.WIFI, "04:7B:CB:D1:14:00", "H2O-047bcbd11400")
        val house = sighting(RadioKind.WIFI, "CE:BE:8F:24:DC:E3", "IonCannon")
        val guest = sighting(RadioKind.WIFI, "A2:53:22:C6:84:42", "LOB_Guest")
        val h2oBar = sighting(RadioKind.WIFI, "AA:BB:CC:00:00:05", "H2O-Lounge")
        val hits = engine.match(listOf(fridge, oven, h2o, house, guest, h2oBar), stock)
        assertTrue("[fridge] setup", "fleet-samsung-appliance" in hits.getValue(fridge.key))
        assertTrue("[oven] Samsung", "fleet-samsung-appliance" in hits.getValue(oven.key))
        assertTrue("H2O- + 12", "fleet-ecowater" in hits.getValue(h2o.key))
        assertTrue("house SSID stays unmatched", hits.getValue(house.key).isEmpty())
        assertTrue("guest SSID stays unmatched", hits.getValue(guest.key).isEmpty())
        assertTrue("short H2O- is not EcoWater", hits.getValue(h2oBar.key).isEmpty())
    }

    @Test
    fun merakiApDoesNotDualChipCiscoVendorIe() {
        val meraki = sighting(
            kind = RadioKind.WIFI,
            mac = "00:18:0A:11:22:33",
            name = "Campus",
            ies = listOf("00:50:F2", "00:0F:AC", "00:00:0C"),
        )
        val cisco = sighting(
            kind = RadioKind.WIFI,
            mac = "00:00:0C:11:22:33",
            name = "Campus",
            ies = listOf("00:00:0C"),
        )
        val hits = SignatureEngine().match(listOf(meraki, cisco), stock)
        assertTrue("Meraki OUI", "fleet-meraki" in hits.getValue(meraki.key))
        assertFalse("Meraki must not dual-chip Cisco vendor IE", "fleet-cisco" in hits.getValue(meraki.key))
        assertTrue("Cisco OUI still Cisco", "fleet-cisco" in hits.getValue(cisco.key))
        assertFalse("Cisco must not take Meraki", "fleet-meraki" in hits.getValue(cisco.key))
    }

    @Test
    fun createFromDeviceSkipsDirectGlob() {
        val printer = sighting(
            kind = RadioKind.WIFI,
            mac = "AC:F4:66:A4:BC:A8",
            name = "DIRECT-HP-DeskJet-A1B2",
        )
        val fleet = SignatureEngine().suggestFleet(printer)
        assertTrue(fleet.rules.any { it.kind == RuleKind.MAC_PREFIX && it.text == printer.mac })
        assertFalse(
            "DIRECT- must not become DIRECT*",
            fleet.rules.any { it.kind == RuleKind.NAME_GLOB && it.text.uppercase().startsWith("DIRECT") },
        )
        val nameRule = fleet.rules.single { it.kind == RuleKind.NAME_CONTAINS }
        assertEquals("DIRECT-HP-DeskJet-A1B2", nameRule.text)
        assertTrue(SignatureCandidates.isOverbroadCreateName("DIRECT*"))
        assertTrue(SignatureCandidates.isOverbroadCreateName("DIRECT-*"))
        assertFalse(SignatureCandidates.isOverbroadCreateName("DIRECT-HP-DeskJet-A1B2"))
        assertFalse(SignatureCandidates.isOverbroadCreateName("HP-Print*"))
    }

    @Test
    fun custom128BitUuidDoesNotAliasTo0000() {
        val epson = "802A0000-4EF4-4E59-B573-2BED4A4AC159"
        val sensorPush = "EF090000-11D6-42BA-93B8-9DD7EC090AA9"
        assertFalse(uuidAliases(epson).any { it in uuidAliases(sensorPush) })
        assertTrue("0000" !in uuidAliases(epson))
        assertTrue("0000" !in uuidAliases(sensorPush))
        assertTrue("FD44" in uuidAliases("FD44"))
        assertTrue("FD44" in uuidAliases("0000FD44"))
        assertTrue("FD44" in uuidAliases("0000FD44-0000-1000-8000-00805F9B34FB"))
        assertTrue("0000FD44" in uuidAliases("FD44"))
        val benshi = "138C35B6-0000-1000-8000-00805F9B34FB"
        assertTrue("138C35B6" in uuidAliases(benshi))
        assertTrue("35B6" !in uuidAliases(benshi))
        assertTrue("35B6" !in uuidAliases("138C35B6"))
        val vendor = "23BA7924-0000-1000-7450-346EAC492E92"
        assertTrue("7924" !in uuidAliases(vendor))
        assertEquals("138C35B6", serviceUuidRule(benshi))
        assertEquals(
            "23BA7924000010007450346EAC492E92",
            serviceUuidRule(vendor),
        )
    }

    @Test
    fun epsonEt4800BleIsNotSensorPush() {
        val radio = sighting(
            kind = RadioKind.BLE,
            mac = "5A:05:D9:2A:CE:B0",
            name = "ET-4800 Series",
        ).copy(serviceUuids = listOf("802A0000-4EF4-4E59-B573-2BED4A4AC159"))
        val hits = SignatureEngine().match(listOf(radio), stock).getValue(radio.key)
        assertFalse("Epson printer UUID is not SensorPush", "fleet-sensorpush" in hits)
        assertTrue("ET-4800 Series is Epson", "fleet-epson" in hits)
    }

    @Test
    fun createFromDeviceKeepsProductGlob() {
        val radio = sighting(
            kind = RadioKind.WIFI,
            mac = "00:11:22:33:44:55",
            name = "RG3100-7A21",
        )
        val fleet = SignatureEngine().suggestFleet(radio)
        assertTrue(fleet.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "RG3100*" })
        assertFalse(fleet.rules.any { it.kind == RuleKind.NAME_CONTAINS })
    }

    @Test
    fun homeKitPrefixIsHomeKitNotAppleDevice() {
        val stockFleets = DefaultCatalog.fleets()
        val home = stockFleets.single { it.id == "fleet-homekit" }
        assertEquals(SignatureClass.HOME, home.kind)
        assertEquals(6, home.colorIndex)
        assertTrue(home.attentionNote.isBlank())
        assertTrue(home.matchAny)
        assertFalse("fleet-homekit" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        val rule = home.rules.single()
        assertEquals(RuleKind.MANUFACTURER_DATA, rule.kind)
        assertEquals(0x004C, rule.companyId)
        assertEquals("06", rule.dataPrefixHex)
        assertEquals(RadioKind.BLE, rule.radio)
        val apple = stockFleets.single { it.id == "fleet-apple-device" }
        assertFalse(apple.rules.any { it.dataPrefixHex.equals("06", true) })

        val cam = "060D" + "01222022F38F011100FA920202"
        val hits = SignatureEngine().match(listOf(ble(name = "", manufacturerId = 0x004C, manufacturerDataHex = cam)), stock)
            .values.single()
        assertTrue("HomeKit", "fleet-homekit" in hits)
        assertFalse("not Apple Device", "fleet-apple-device" in hits)
        assertFalse("not an AirTag", "fleet-airtag" in hits)

        val wifi = sighting(RadioKind.WIFI, "AA:BB:CC:DD:EE:02").copy(
            manufacturerId = 0x004C,
            manufacturerDataHex = cam,
            facts = RadioFacts(mfgRecords = listOf(MfgRecord(0x004C, cam))),
        )
        assertFalse(
            "Wi-Fi does not take the BLE rule",
            "fleet-homekit" in SignatureEngine().match(listOf(wifi), stock).getValue(wifi.key),
        )
    }

    @Test
    fun nearbyPrefixStaysAppleDeviceWhenHomeKitIsLaterInTheSameRecord() {
        val buried = "1005AABBCCDDEE" + "060D" + "01222022F38F011100FA920202"
        val phone = ble(name = "", manufacturerId = 0x004C, manufacturerDataHex = buried)
        val hits = SignatureEngine().match(listOf(phone), stock).getValue(phone.key)
        assertTrue("Apple Device", "fleet-apple-device" in hits)
        assertFalse("prefix is Nearby, not HomeKit", "fleet-homekit" in hits)
        assertEquals(17, AdvPayloadDecoder.homekitFacts(phone.facts.mfgRecords)!!.category)
    }

    @Test
    fun separateHomeKitAndNearbyAdvertisementsBothMatch() {
        val phone = ble(name = "", manufacturerId = 0x004C, manufacturerDataHex = "10AABBCCDDEE").copy(
            facts = RadioFacts(
                mfgRecords = listOf(
                    MfgRecord(0x004C, "10AABBCCDDEE"),
                    MfgRecord(0x004C, "060D01222022F38F011100FA920202"),
                ),
            ),
        )
        val hits = SignatureEngine().match(listOf(phone), stock).getValue(phone.key)
        assertTrue("Apple Device", "fleet-apple-device" in hits)
        assertTrue("HomeKit", "fleet-homekit" in hits)
    }

    @Test
    fun matterUuidIsMatterOnBleOnly() {
        val stockFleets = DefaultCatalog.fleets()
        val matter = stockFleets.single { it.id == "fleet-matter" }
        assertEquals(SignatureClass.HOME, matter.kind)
        assertEquals(6, matter.colorIndex)
        assertTrue(matter.attentionNote.isBlank())
        assertTrue(matter.matchAny)
        assertNull(matter.decode)
        assertFalse("fleet-matter" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        val rule = matter.rules.single()
        assertEquals(RuleKind.SERVICE_UUID, rule.kind)
        assertEquals("FFF6", rule.text)
        assertEquals(RadioKind.BLE, rule.radio)

        val payload = "00AB03F1FF008001"
        val radio = ble(name = "").copy(
            serviceUuids = listOf("0000FFF6-0000-1000-8000-00805F9B34FB"),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FFF6", payload))),
        )
        val hits = SignatureEngine().match(listOf(radio), stock).getValue(radio.key)
        assertTrue("Matter", "fleet-matter" in hits)

        val both = radio.copy(
            facts = RadioFacts(
                serviceData = listOf(
                    ServiceDataRecord("FE2C", "AABBCC"),
                    ServiceDataRecord("FFF6", payload),
                ),
            ),
        )
        val bothHits = SignatureEngine().match(listOf(both), stock).getValue(both.key)
        assertTrue("Matter", "fleet-matter" in bothHits)
        assertTrue("Fast Pair", "fleet-fast-pair" in bothHits)

        val wifi = sighting(RadioKind.WIFI, "AA:BB:CC:DD:EE:02").copy(
            serviceUuids = listOf("FFF6"),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FFF6", payload))),
        )
        assertFalse(
            "Wi-Fi does not take the BLE rule",
            "fleet-matter" in SignatureEngine().match(listOf(wifi), stock).getValue(wifi.key),
        )
    }

    @Test
    fun bthomeUuidIsBthomeOnBleOnly() {
        val stockFleets = DefaultCatalog.fleets()
        val row = stockFleets.single { it.id == "fleet-bthome" }
        assertEquals(SignatureClass.HOME, row.kind)
        assertEquals(6, row.colorIndex)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertNull(row.decode)
        assertFalse("fleet-bthome" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        val rule = row.rules.single()
        assertEquals(RuleKind.SERVICE_UUID, rule.kind)
        assertEquals("FCD2", rule.text)
        assertEquals(RadioKind.BLE, rule.radio)

        val radio = ble(name = "").copy(
            serviceUuids = listOf("0000FCD2-0000-1000-8000-00805F9B34FB"),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCD2", "400161"))),
        )
        val hits = SignatureEngine().match(listOf(radio), stock).getValue(radio.key)
        assertTrue("BTHome", "fleet-bthome" in hits)

        val empty = ble(name = "").copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCD2", ""))),
        )
        assertTrue(
            "empty payload still matches",
            "fleet-bthome" in SignatureEngine().match(listOf(empty), stock).getValue(empty.key),
        )
        assertNull(empty.facts.bthome)

        val wifi = sighting(RadioKind.WIFI, "AA:BB:CC:DD:EE:03").copy(
            serviceUuids = listOf("FCD2"),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCD2", "400161"))),
        )
        assertFalse(
            "Wi-Fi does not take the BLE rule",
            "fleet-bthome" in SignatureEngine().match(listOf(wifi), stock).getValue(wifi.key),
        )
    }

    @Test
    fun exposureNotificationUuidIsPhoneOnBleOnly() {
        val row = stock.single { it.id == "fleet-exposure-notification" }
        assertEquals(SignatureClass.PHONE, row.kind)
        assertEquals("Phones / PCs", row.kind.label())
        assertEquals(4, row.colorIndex)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertNull(row.decode)
        assertFalse(row.kind == SignatureClass.FINDER)
        assertFalse(
            "fleet-exposure-notification" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId },
        )
        val rule = row.rules.single()
        assertEquals(RuleKind.SERVICE_UUID, rule.kind)
        assertEquals("FD6F", rule.text)
        assertEquals(RadioKind.BLE, rule.radio)
        assertEquals(
            "Apple/Google Exposure Notification (COVID-era contact tracing). The identifier rotates and the metadata is encrypted. This is not a finder tag and not a name for the phone.",
            row.notes,
        )

        val radio = ble(name = "").copy(
            serviceUuids = listOf("0000FD6F-0000-1000-8000-00805F9B34FB"),
        )
        val hits = SignatureEngine().match(listOf(radio), stock).getValue(radio.key)
        assertTrue("Exposure Notification", "fleet-exposure-notification" in hits)

        val empty = ble(name = "").copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FD6F", ""))),
        )
        assertTrue(
            "empty payload still matches",
            "fleet-exposure-notification" in SignatureEngine().match(listOf(empty), stock).getValue(empty.key),
        )

        val wifi = sighting(RadioKind.WIFI, "AA:BB:CC:DD:EE:03").copy(
            serviceUuids = listOf("FD6F"),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FD6F", "00".repeat(20)))),
        )
        assertFalse(
            "Wi-Fi does not take the BLE rule",
            "fleet-exposure-notification" in SignatureEngine().match(listOf(wifi), stock).getValue(wifi.key),
        )
    }

    @Test
    fun sidewalkNeedsTheAmaUuidAndDropsAmazon() {
        val row = stock.single { it.id == "fleet-sidewalk" }
        assertEquals(SignatureClass.HOME, row.kind)
        assertEquals(6, row.colorIndex)
        assertFalse(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertNull(row.decode)
        assertFalse("fleet-sidewalk" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertEquals(RuleKind.SERVICE_UUID, row.rules[0].kind)
        assertEquals("FE03", row.rules[0].text)
        assertEquals(RadioKind.BLE, row.rules[0].radio)
        assertEquals(RuleKind.MANUFACTURER_ID, row.rules[1].kind)
        assertEquals(0x0171, row.rules[1].companyId)
        assertEquals(RadioKind.BLE, row.rules[1].radio)
        val amazon = stock.single { it.id == "fleet-amazon" }
        assertTrue(amazon.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0171 })
        assertTrue(amazon.notes.endsWith("is the Sidewalk row, not this one."))
        assertTrue(amazon.notes.contains("UUID FE03"))

        val reg = sidewalkSighting("0433DEAD")
        val hits = SignatureEngine().match(listOf(reg), stock).getValue(reg.key)
        assertTrue("Sidewalk", "fleet-sidewalk" in hits)
        assertFalse("not Amazon", "fleet-amazon" in hits)

        val longUuid = reg.copy(serviceUuids = listOf("0000FE03-0000-1000-8000-00805F9B34FB"))
        assertTrue(
            "long-form FE03",
            "fleet-sidewalk" in SignatureEngine().match(listOf(longUuid), stock).getValue(longUuid.key),
        )

        val echo = ble(name = "Echo", manufacturerId = 0x0171, manufacturerDataHex = "0433")
        val echoHits = SignatureEngine().match(listOf(echo), stock).getValue(echo.key)
        assertTrue("Echo stays Amazon", "fleet-amazon" in echoHits)
        assertFalse("no AMA UUID", "fleet-sidewalk" in echoHits)

        val uuidOnly = ble(name = "").copy(serviceUuids = listOf("FE03"))
        assertFalse(
            "UUID alone",
            "fleet-sidewalk" in SignatureEngine().match(listOf(uuidOnly), stock).getValue(uuidOnly.key),
        )

        val short = sidewalkSighting("04")
        val shortHits = SignatureEngine().match(listOf(short), stock).getValue(short.key)
        assertTrue("one byte still matches", "fleet-sidewalk" in shortHits)
        assertNull(short.facts.sidewalk)

        val ring = sidewalkSighting("2121").copy(name = "Ring Doorbell")
        val ringHits = SignatureEngine().match(listOf(ring), stock).getValue(ring.key)
        assertTrue("Sidewalk", "fleet-sidewalk" in ringHits)
        assertTrue("Ring", "fleet-ring" in ringHits)
        assertFalse("not Amazon", "fleet-amazon" in ringHits)

        val wifi = sighting(RadioKind.WIFI, "AA:BB:CC:DD:EE:02").copy(
            serviceUuids = listOf("FE03"),
            manufacturerId = 0x0171,
            manufacturerDataHex = "0433",
            facts = RadioFacts(mfgRecords = listOf(MfgRecord(0x0171, "0433"))),
        )
        assertFalse(
            "Wi-Fi does not take the BLE rules",
            "fleet-sidewalk" in SignatureEngine().match(listOf(wifi), stock).getValue(wifi.key),
        )

        val wireOrder = reg.copy(serviceUuids = listOf("03FE"))
        assertFalse(
            "stored byte order is FE03",
            "fleet-sidewalk" in SignatureEngine().match(listOf(wireOrder), stock).getValue(wireOrder.key),
        )
        val raw = byteArrayOf(
            3, 0x03, 0x03, 0xFE.toByte(),
            5, 0xFF.toByte(), 0x71, 0x01, 0x04, 0x33,
        )
        val parsed = BleAdParser.parse(raw)
        assertEquals(listOf("FE03"), parsed.uuids)
        assertEquals(0x0171, parsed.mfg.single().companyId)
        assertEquals("0433", parsed.mfg.single().dataHex)
        val fromAir = ble(name = "", manufacturerId = 0x0171, manufacturerDataHex = "0433").copy(
            serviceUuids = parsed.uuids,
            facts = RadioFacts(
                mfgRecords = parsed.mfg,
                sidewalk = Sidewalk.read(parsed.mfg, parsed.uuids),
            ),
        )
        assertEquals(SidewalkBeacon.REGISTRATION, fromAir.facts.sidewalk?.beacon)
        assertTrue(
            "raw AD 03 FE is Sidewalk",
            "fleet-sidewalk" in SignatureEngine().match(listOf(fromAir), stock).getValue(fromAir.key),
        )
    }

    private fun sidewalkSighting(payload: String): Sighting {
        val records = listOf(MfgRecord(0x0171, payload))
        val uuids = listOf("FE03")
        return ble(name = "", manufacturerId = 0x0171, manufacturerDataHex = payload).copy(
            serviceUuids = uuids,
            facts = RadioFacts(mfgRecords = records, sidewalk = Sidewalk.read(records, uuids)),
        )
    }

    private fun ble(
        name: String,
        manufacturerId: Int? = null,
        manufacturerDataHex: String = "",
        mac: String = "AA:BB:CC:DD:EE:01",
    ) = sighting(
        kind = RadioKind.BLE,
        mac = mac,
        name = name,
    ).copy(
        manufacturerId = manufacturerId,
        manufacturerDataHex = manufacturerDataHex,
        facts = if (manufacturerId == null) RadioFacts()
        else RadioFacts(mfgRecords = listOf(MfgRecord(manufacturerId, manufacturerDataHex))),
    )

    private fun bleUuid(mac: String, name: String, uuid: String) = Sighting(
        key = "BLE:$mac",
        kind = RadioKind.BLE,
        mac = mac,
        name = name,
        rssi = -40,
        rssiMin = -40,
        rssiMax = -40,
        channel = 0,
        frequencyMhz = 0,
        vendor = null,
        randomized = true,
        hiddenSsid = false,
        serviceUuids = if (uuid.isBlank()) emptyList() else listOf(uuid),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
    )

    private fun sighting(
        kind: RadioKind,
        mac: String,
        name: String = "",
        ies: List<String> = emptyList(),
    ) = Sighting(
        key = "${kind.name}:$mac",
        kind = kind,
        mac = mac,
        name = name,
        rssi = -40,
        rssiMin = -40,
        rssiMax = -40,
        channel = 1,
        frequencyMhz = 2412,
        vendor = null,
        randomized = kind == RadioKind.BLE || (mac.take(2).toInt(16) and 0x02) != 0,
        hiddenSsid = false,
        serviceUuids = emptyList(),
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
        vendorIeOuis = ies,
    )
}
