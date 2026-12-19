package app.fieldwatch.domain

import app.fieldwatch.data.ADDED_IN_V118
import app.fieldwatch.data.ADDED_IN_V120
import app.fieldwatch.data.ADDED_IN_V121
import app.fieldwatch.data.ADDED_IN_V123
import app.fieldwatch.data.ADDED_IN_V124
import app.fieldwatch.data.ADDED_IN_V125
import app.fieldwatch.data.ADDED_IN_V126
import app.fieldwatch.data.ADDED_IN_V127
import app.fieldwatch.data.ADDED_IN_V128
import app.fieldwatch.data.ADDED_IN_V129
import app.fieldwatch.data.ADDED_IN_V130
import app.fieldwatch.data.ADDED_IN_V131
import app.fieldwatch.data.ADDED_IN_V132
import app.fieldwatch.data.ADDED_IN_V134
import app.fieldwatch.data.ADDED_IN_V135
import app.fieldwatch.data.ADDED_IN_V137
import app.fieldwatch.data.ADDED_IN_V138
import app.fieldwatch.data.ADDED_IN_V143
import app.fieldwatch.data.ADDED_IN_V144
import app.fieldwatch.data.ADDED_IN_V145
import app.fieldwatch.data.ADDED_IN_V146
import app.fieldwatch.data.ADDED_IN_V147
import app.fieldwatch.data.ADDED_IN_V148
import app.fieldwatch.data.ADDED_IN_V149
import app.fieldwatch.data.ADDED_IN_V150
import app.fieldwatch.data.ADDED_IN_V152
import app.fieldwatch.data.ADDED_IN_V153
import app.fieldwatch.data.ADDED_IN_V154
import app.fieldwatch.data.ADDED_IN_V155
import app.fieldwatch.data.ADDED_IN_V156
import app.fieldwatch.data.ADDED_IN_V160
import app.fieldwatch.data.ADDED_IN_V161
import app.fieldwatch.data.ADDED_IN_V162
import app.fieldwatch.data.ADDED_IN_V163
import app.fieldwatch.data.ADDED_IN_V164
import app.fieldwatch.data.ADDED_IN_V165
import app.fieldwatch.data.ADDED_IN_V166
import app.fieldwatch.data.ADDED_IN_V167
import app.fieldwatch.data.ADDED_IN_V168
import app.fieldwatch.data.ADDED_IN_V169
import app.fieldwatch.data.ADDED_IN_V170
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultCatalogTest {
    @Test
    fun stockCatalogDoesNotShipUnknownSignature() {
        assertFalse(DefaultCatalog.fleets().any { it.id == "fleet-unknown" })
        assertFalse(DefaultCatalog.fleets().any { it.name.equals("Unknown Signature", ignoreCase = true) })
    }

    @Test
    fun stockNotesDoNotSayShipsOn() {
        DefaultCatalog.fleets().forEach { fleet ->
            assertFalse(
                "${fleet.name} notes still mention Ships on: ${fleet.notes}",
                fleet.notes.contains("Ships on", ignoreCase = true),
            )
        }
    }

    @Test
    fun ibeaconNoteKeepsMallAdvice() {
        val note = DefaultCatalog.fleets().single { it.id == "fleet-ibeacon" }.notes
        assertTrue(note.contains("Mute in a dense mall."))
        assertFalse(note.contains("Ships on"))
        assertTrue(note.contains("proximity beacon", ignoreCase = true))
    }

    @Test
    fun stockNotesExplainTheFamilyNotTheMatcher() {
        DefaultCatalog.fleets().forEach { fleet ->
            assertTrue("${fleet.name} has empty notes", fleet.notes.isNotBlank())
            assertFalse(
                "${fleet.name} notes still look like matcher copy: ${fleet.notes}",
                Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(fleet.notes),
            )
        }
        val oura = DefaultCatalog.fleets().single { it.id == "fleet-oura" }.notes
        assertTrue(oura, oura.contains("ring", ignoreCase = true))
    }

    @Test
    fun flockAndFsExtDropEspressifAndSilabsOuis() {
        val flock = DefaultCatalog.fleets().single { it.id == "fleet-flock-cameras" }
        val fs = DefaultCatalog.fleets().single { it.id == "fleet-fs-ext-battery" }
        val flockOuis = flock.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet()
        val fsOuis = fs.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet()
        assertFalse(flockOuis.contains("A4:CF:12"))
        assertFalse(flockOuis.contains("3C:71:BF"))
        assertFalse(flockOuis.contains("E0:4F:43"))
        assertFalse(flockOuis.contains("70:C9:4E"))
        assertTrue(flockOuis.contains("B4:1E:52"))
        val lite = DefaultCatalog.fleets().single { it.id == "fleet-liteon-camera-radio" }
        val liteOuis = lite.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet()
        assertTrue(liteOuis.contains("70:C9:4E"))
        assertFalse(liteOuis.contains("E0:4F:43"))
        assertFalse(liteOuis.contains("B4:1E:52"))
        assertTrue(lite.attentionNote.isBlank())
        assertEquals(SignatureClass.CAMERA, lite.kind)
        assertFalse(fsOuis.contains("90:35:EA"))
        assertFalse(fsOuis.contains("58:8E:81"))
        assertFalse(fsOuis.contains("EC:1B:BD"))
    }

    @Test
    fun catalogV77AddsGlassesAndAxonUuids() {
        val axon = DefaultCatalog.fleets().single { it.id == "fleet-axon" }
        val meta = DefaultCatalog.fleets().single { it.id == "fleet-meta-glasses" }
        val snap = DefaultCatalog.fleets().single { it.id == "fleet-snap-spectacles" }
        val vuzix = DefaultCatalog.fleets().single { it.id == "fleet-vuzix" }
        val rid = DefaultCatalog.fleets().single { it.id == "fleet-remote-id" }
        assertTrue(axon.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FC81", true) })
        assertTrue(axon.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x034D })
        assertTrue(meta.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FEB7", true) })
        assertTrue(snap.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FE45", true) })
        assertTrue(vuzix.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x060C })
        assertTrue(rid.rules.any { it.kind == RuleKind.VENDOR_IE_OUI && it.text.equals("FA:0B:BC", true) })
    }

    @Test
    fun findHubMatchesSeparatedFrameNotEddystoneUid() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val eid = "11".repeat(20)
        val hub = ble(
            name = "",
            serviceUuids = listOf("FEAA"),
        ).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FEAA", "41$eid" + "00"))),
        )
        val uid = ble(
            name = "",
            serviceUuids = listOf("FEAA"),
        ).copy(
            facts = RadioFacts(
                serviceData = listOf(ServiceDataRecord("FEAA", "00C5" + "11".repeat(10) + "22".repeat(6))),
            ),
        )
        assertTrue("Find Hub", "fleet-find-hub" in engine.match(listOf(hub), stock).getValue(hub.key))
        assertFalse("Eddystone-UID is not Find Hub", "fleet-find-hub" in engine.match(listOf(uid), stock).getValue(uid.key))
    }

    @Test
    fun dultMatchesFcb2ServiceDataNotUuidList() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val tagged = ble(name = "", serviceUuids = listOf("FCB2")).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCB2", "0100"))),
        )
        val uuidOnly = ble(name = "", serviceUuids = listOf("FCB2"))
        val hub = ble(name = "", serviceUuids = listOf("FEAA")).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FEAA", "41" + "11".repeat(20)))),
        )
        assertTrue("DULT", "fleet-dult" in engine.match(listOf(tagged), stock).getValue(tagged.key))
        assertFalse("UUID list is not DULT", "fleet-dult" in engine.match(listOf(uuidOnly), stock).getValue(uuidOnly.key))
        assertFalse("Find Hub is not DULT", "fleet-dult" in engine.match(listOf(hub), stock).getValue(hub.key))
        assertTrue("Find Hub still matches", "fleet-find-hub" in engine.match(listOf(hub), stock).getValue(hub.key))
        val fleet = stock.single { it.id == "fleet-dult" }
        assertEquals(SignatureClass.FINDER, fleet.kind)
        assertTrue(fleet.attentionNote.isBlank())
    }

    @Test
    fun aftermarketTpmsMatchesPrefixAndNameNotBareNokia() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val cap = ble(
            name = "TPMS1_A1B2",
            manufacturerId = 0x0001,
            manufacturerDataHex = "80EACA108A78E36D0000E60A00005B00",
            serviceUuids = listOf("FBB0"),
        )
        val hits = engine.match(listOf(cap), stock).getValue(cap.key)
        assertTrue("aftermarket TPMS", "fleet-tpms-ble" in hits)
        assertFalse("not Tesla tsTPMS", "fleet-tesla-tstpms" in hits)

        val nokia = ble(
            name = "",
            manufacturerId = 0x0001,
            manufacturerDataHex = "010103215D64",
        )
        val nokiaHits = engine.match(listOf(nokia), stock).getValue(nokia.key)
        assertFalse("bare Nokia 0x0001 is not aftermarket TPMS", "fleet-tpms-ble" in nokiaHits)

        val prefix = ble(
            name = "",
            manufacturerId = 0x0100,
            manufacturerDataHex = "82EACA108A78E36D0000E60A00005B00",
        ).copy(key = "BLE:tpms-prefix", mac = "02:11:22:33:70:01")
        assertTrue(
            "TomTom prefix",
            "fleet-tpms-ble" in engine.match(listOf(prefix), stock).getValue(prefix.key),
        )
        val oldCompany = ble(
            name = "",
            manufacturerId = 0x0001,
            manufacturerDataHex = "80EACA108A78E36D0000E60A00005B00",
        ).copy(key = "BLE:tpms-old", mac = "02:11:22:33:70:02")
        assertFalse(
            "Nokia company with the wheel prefix",
            "fleet-tpms-ble" in engine.match(listOf(oldCompany), stock).getValue(oldCompany.key),
        )
        val shortPrefix = ble(
            name = "",
            manufacturerId = 0x0100,
            manufacturerDataHex = "80FFFF",
        ).copy(key = "BLE:tpms-short", mac = "02:11:22:33:70:03")
        assertFalse(
            "wheel byte without EACA",
            "fleet-tpms-ble" in engine.match(listOf(shortPrefix), stock).getValue(shortPrefix.key),
        )
        val bareTomtom = ble(name = "", manufacturerId = 0x0100)
            .copy(key = "BLE:tpms-bare", mac = "02:11:22:33:70:04")
        assertFalse(
            "bare TomTom company id",
            "fleet-tpms-ble" in engine.match(listOf(bareTomtom), stock).getValue(bareTomtom.key),
        )

        val teslaTire = ble(name = "tsTPMS")
        val teslaHits = engine.match(listOf(teslaTire), stock).getValue(teslaTire.key)
        assertTrue("Tesla tsTPMS", "fleet-tesla-tstpms" in teslaHits)
        assertFalse("tsTPMS is not Aftermarket TPMS", "fleet-tpms-ble" in teslaHits)
    }

    @Test
    fun sytpmsMatchesBrNameAndPressureUuidNotBrother() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val sensor = ble(name = "BR", serviceUuids = listOf("27A5"))
        val hits = engine.match(listOf(sensor), stock).getValue(sensor.key)
        assertTrue("SYTPMS", "fleet-sytpms" in hits)

        val printer = ble(name = "Brother Printer")
        val printerHits = engine.match(listOf(printer), stock).getValue(printer.key)
        assertFalse("BR contains is not used", "fleet-sytpms" in printerHits)
    }

    @Test
    fun foboMatchesServiceUuid() {
        val stock = DefaultCatalog.fleets()
        val sensor = ble(name = "", serviceUuids = listOf("00EE"))
        val hits = SignatureEngine().match(listOf(sensor), stock).getValue(sensor.key)
        assertTrue("FOBO", "fleet-fobo" in hits)
    }

    @Test
    fun aftermarketTpmsDoesNotUseBareNokiaCompanyId() {
        val fleet = DefaultCatalog.fleets().single { it.id == "fleet-tpms-ble" }
        assertFalse(fleet.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0001 })
        assertFalse(fleet.rules.any { it.kind == RuleKind.MANUFACTURER_DATA && it.companyId == 0x0001 })
        assertEquals(
            listOf("80EACA", "81EACA", "82EACA", "83EACA"),
            fleet.rules.filter { it.kind == RuleKind.MANUFACTURER_DATA }.map { it.dataPrefixHex },
        )
        assertTrue(fleet.rules.filter { it.kind == RuleKind.MANUFACTURER_DATA }.all { it.companyId == 0x0100 })
        assertEquals(0x0100, fleet.decode?.companyId)
    }

    @Test
    fun signatureNotesAreSeparateFromExtraAttention() {
        val oura = DefaultCatalog.fleets().single { it.id == "fleet-oura" }
        val axon = DefaultCatalog.fleets().single { it.id == "fleet-axon" }
        val device = ble().copy(fleetIds = setOf(oura.id, axon.id))
        val notes = device.signatureNotes(listOf(oura, axon))
        val attention = device.attentionNotes(listOf(oura, axon))
        assertTrue(oura.notes.isNotBlank())
        assertTrue(notes.any { it.first == oura.name && it.second == oura.notes })
        assertTrue(notes.any { it.first == axon.name && it.second == axon.notes })
        assertEquals(listOf(axon.name), attention.map { it.first })
        assertFalse(attention.any { it.first == oura.name })
        val dump = DeviceDetailText.build(
            device,
            listOf(oura.name, axon.name),
            now = 1L,
            attentionNotes = attention,
            signatureNotes = notes,
            fleets = listOf(oura, axon),
        )
        assertTrue(dump.contains("## Notes"))
        assertTrue(dump.contains(oura.notes))
        assertTrue(dump.contains("EXTRA ATTENTION (${axon.name})"))
        assertFalse(dump.contains("EXTRA ATTENTION (${oura.name})"))
    }

    @Test
    fun catalog89RayNeoRequiresNameAndTclEvenOrsCompanyIdLiteOnStaysQuiet() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val ray = stock.single { it.id == "fleet-rayneo" }
        val even = stock.single { it.id == "fleet-even-g1" }
        val lite = stock.single { it.id == "fleet-liteon-camera-radio" }
        val flock = stock.single { it.id == "fleet-flock-cameras" }

        assertFalse(ray.matchAny)
        assertEquals(
            listOf("fleet-sidewalk", "fleet-mxt144", "fleet-rayneo"),
            stock.filter { !it.matchAny }.map { it.id },
        )
        assertEquals(SignatureClass.GLASSES, ray.kind)
        assertTrue(ray.attentionNote.isNotBlank())
        assertEquals(0x0BC6, ray.rules.single { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
        assertEquals("RayNeo*", ray.rules.single { it.kind == RuleKind.NAME_GLOB }.text)
        assertEquals(2, ray.rules.size)
        assertTrue(even.matchAny)
        assertTrue(even.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x10F9 })
        assertTrue(even.rules.any { it.kind == RuleKind.NAME_CONTAINS && it.text == "Even G1" })
        assertFalse(even.notes.contains("Name-only", ignoreCase = true))
        val liteOuis = lite.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet()
        assertTrue(liteOuis.contains("E0:0A:F6"))
        assertTrue(liteOuis.contains("14:B5:CD"))
        assertTrue(liteOuis.contains("08:3A:88"))
        assertTrue(lite.attentionNote.isBlank())
        assertEquals(SignatureClass.CAMERA, lite.kind)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        assertTrue("fleet-rayneo" in watched)
        assertTrue("fleet-even-g1" in watched)
        assertFalse("fleet-liteon-camera-radio" in watched)
        assertFalse(stock.any { fleet ->
            fleet.rules.any { rule ->
                rule.kind == RuleKind.MANUFACTURER_ID &&
                    rule.companyId in setOf(0x07D7, 0x0BA7, 0xFD5F)
            }
        })
        assertFalse(stock.any { fleet ->
            fleet.rules.any { rule ->
                rule.text.contains("FlockCam", ignoreCase = true) ||
                    rule.text.contains("RWLS", ignoreCase = true) ||
                    rule.text.contains("META_RB", ignoreCase = true) ||
                    rule.text.equals("Pico", ignoreCase = true)
            }
        })
        assertFalse(flock.rules.any { it.kind == RuleKind.NAME_CONTAINS && it.text == "Flock" })
        assertTrue(flock.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "Flock-*" })

        val both = tagged("01", "RayNeo Air 2", 0x0BC6)
        val bare = tagged("02", "RayNeo", 0x0BC6)
        val lower = tagged("03", "rayneo", 0x0BC6)
        val nameOnly = tagged("04", "RayNeo Air 2", null)
        val tclOnly = tagged("05", "TCL 50", 0x0BC6)
        val midName = tagged("06", "My RayNeo", 0x0BC6)
        val qinheng = tagged("07", "RayNeo", 0x07D7)
        val hearx = tagged("08", "RayNeo", 0x0BA7)
        val evenId = tagged("09", "", 0x10F9)
        val evenName = tagged("0A", "Even G1", null)
        val uart = ble(name = "", serviceUuids = listOf("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"))
            .copy(key = "BLE:0B", mac = "AA:BB:CC:DD:EE:0B")
        val liteA = wifi("E0:0A:F6:11:22:33")
        val liteB = wifi("14:B5:CD:11:22:33")
        val flockCam = wifi("02:11:22:33:44:55", "FlockCam-9")
        val rwls = wifi("02:11:22:33:44:56", "RWLS-1")
        val hits = engine.match(
            listOf(
                both, bare, lower, nameOnly, tclOnly, midName, qinheng, hearx,
                evenId, evenName, uart, liteA, liteB, flockCam, rwls,
            ),
            stock,
        )
        assertTrue("name and TCL id", "fleet-rayneo" in hits.getValue(both.key))
        assertTrue("bare RayNeo", "fleet-rayneo" in hits.getValue(bare.key))
        assertTrue("lowercase rayneo", "fleet-rayneo" in hits.getValue(lower.key))
        assertFalse("name only", "fleet-rayneo" in hits.getValue(nameOnly.key))
        assertFalse("TCL phone", "fleet-rayneo" in hits.getValue(tclOnly.key))
        assertFalse("name not at the start", "fleet-rayneo" in hits.getValue(midName.key))
        assertFalse("Qinheng id", "fleet-rayneo" in hits.getValue(qinheng.key))
        assertFalse("hearX id", "fleet-rayneo" in hits.getValue(hearx.key))
        assertTrue("Even company id", "fleet-even-g1" in hits.getValue(evenId.key))
        assertFalse("Even id is not RayNeo", "fleet-rayneo" in hits.getValue(evenId.key))
        assertTrue("Even name", "fleet-even-g1" in hits.getValue(evenName.key))
        assertFalse("Nordic UART", "fleet-even-g1" in hits.getValue(uart.key))
        assertTrue("E0:0A:F6", "fleet-liteon-camera-radio" in hits.getValue(liteA.key))
        assertFalse("E0:0A:F6 is not Flock", "fleet-flock-cameras" in hits.getValue(liteA.key))
        assertTrue("14:B5:CD", "fleet-liteon-camera-radio" in hits.getValue(liteB.key))
        assertFalse("14:B5:CD is not Flock", "fleet-flock-cameras" in hits.getValue(liteB.key))
        assertFalse("FlockCam is not Flock-", "fleet-flock-cameras" in hits.getValue(flockCam.key))
        assertFalse("RWLS is not Flock", "fleet-flock-cameras" in hits.getValue(rwls.key))
        assertTrue(liteA.copy(fleetIds = hits.getValue(liteA.key)).attentionNotes(stock).isEmpty())
    }

    @Test
    fun catalog90FrenchPlateAndNamedDronesStayNarrow() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val added = listOf(
            "fleet-tello", "fleet-potensic", "fleet-holystone", "fleet-hubsan",
            "fleet-yuneec", "fleet-swellpro", "fleet-crazyflie",
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        for (id in added) {
            val fleet = stock.single { it.id == id }
            assertEquals(id, SignatureClass.DRONE, fleet.kind)
            assertTrue(fleet.matchAny)
            assertTrue(fleet.attentionNote.isBlank())
            assertTrue(id in watched)
        }
        val remote = stock.single { it.id == "fleet-remote-id" }
        assertTrue(remote.rules.any { it.kind == RuleKind.VENDOR_IE_OUI && it.text.equals("6A:5C:35", true) })
        assertTrue(remote.rules.any { it.kind == RuleKind.VENDOR_IE_OUI && it.text.equals("FA:0B:BC", true) })
        val crazy = stock.single { it.id == "fleet-crazyflie" }
        assertFalse(crazy.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertTrue(stock.single { it.id == "fleet-parrot" }.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "Skycontroller*"
        })

        val french = wifi("02:00:00:00:00:01", "RID", "6A:5C:35")
        val astm = wifi("02:00:00:00:00:02", "RID", "FA:0B:BC")
        val nan = wifi("02:00:00:00:00:03", "RID", "50:6F:9A")
        val parrotOui = wifi("90:3A:E6:11:22:33", "Home")
        val tello = wifi("02:00:00:00:00:11", "TELLO-ABCDEF")
        val talent = wifi("02:00:00:00:00:12", "RMTT-9AFF2A")
        val telloMid = wifi("02:00:00:00:00:13", "my TELLO")
        val dji = wifi("02:00:00:00:00:14", "DJI-Mini")
        val potensic = wifi("02:00:00:00:00:21", "Potensic-ATOM-1")
        val atom = wifi("02:00:00:00:00:22", "ATOM-1")
        val holy = wifi("02:00:00:00:00:31", "HolyStoneFPV-1")
        val holySpaced = wifi("02:00:00:00:00:32", "Holy Stone HS720")
        val fpv = wifi("02:00:00:00:00:33", "FPV_WIFI")
        val hubsan = wifi("02:00:00:00:00:41", "HUBSAN-Zino")
        val exo = wifi("02:00:00:00:00:42", "EXO-1234")
        val yuneec = wifi("02:00:00:00:00:51", "Yuneec-H520")
        val typhoon = wifi("02:00:00:00:00:52", "Typhoon")
        val swell = wifi("02:00:00:00:00:61", "SwellPro-Splash")
        val crazyName = wifi("02:00:00:00:00:71", "Crazyflie")
        val bitcraze = tagged("81", "", 0x01C5)
        val sky = wifi("02:00:00:00:00:91", "Skycontroller 3")
        val autelSsid = wifi("02:00:00:00:00:A1", "default-ssid")
        val elrs = wifi("02:00:00:00:00:A2", "ExpressLRS")
        val radios = listOf(
            french, astm, nan, parrotOui, tello, talent, telloMid, dji,
            potensic, atom, holy, holySpaced, fpv, hubsan, exo, yuneec, typhoon,
            swell, crazyName, bitcraze, sky, autelSsid, elrs,
        )
        val hits = engine.match(radios, stock)
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("French plate", "fleet-remote-id" in ids(french))
        assertTrue("ASTM plate", "fleet-remote-id" in ids(astm))
        assertFalse("NAN is not Remote ID", "fleet-remote-id" in ids(nan))
        assertFalse("Parrot OUI alone", "fleet-parrot" in ids(parrotOui))
        assertTrue("Tello", "fleet-tello" in ids(tello))
        assertFalse("Tello is not DJI", "fleet-dji" in ids(tello))
        assertTrue("Tello Talent", "fleet-tello" in ids(talent))
        assertFalse("TELLO in the middle", "fleet-tello" in ids(telloMid))
        assertTrue("DJI name", "fleet-dji" in ids(dji))
        assertFalse("DJI name is not Tello", "fleet-tello" in ids(dji))
        assertTrue("Potensic", "fleet-potensic" in ids(potensic))
        assertFalse("bare ATOM", "fleet-potensic" in ids(atom))
        assertTrue("HolyStone", "fleet-holystone" in ids(holy))
        assertTrue("Holy Stone", "fleet-holystone" in ids(holySpaced))
        assertFalse("generic FPV", "fleet-holystone" in ids(fpv))
        assertTrue("Hubsan", "fleet-hubsan" in ids(hubsan))
        assertFalse("bare EXO", "fleet-hubsan" in ids(exo))
        assertTrue("Yuneec", "fleet-yuneec" in ids(yuneec))
        assertFalse("Typhoon", "fleet-yuneec" in ids(typhoon))
        assertTrue("SwellPro", "fleet-swellpro" in ids(swell))
        assertTrue("Crazyflie name", "fleet-crazyflie" in ids(crazyName))
        assertFalse("Bitcraze company id", "fleet-crazyflie" in ids(bitcraze))
        assertTrue("Skycontroller", "fleet-parrot" in ids(sky))
        assertFalse("default-ssid", "fleet-autel" in ids(autelSsid))
        assertTrue(added.none { id -> id in ids(elrs) })
        for (id in added) {
            assertTrue(wifi("02:11:22:33:44:55", "Home").let { quiet ->
                engine.match(listOf(quiet), stock).getValue(quiet.key).contains(id).not()
            })
        }
    }

    @Test
    fun catalog91DjiPowerIsHomeNotDrone() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val power = stock.single { it.id == "fleet-dji-power" }
        assertEquals(SignatureClass.HOME, power.kind)
        assertTrue(power.matchAny)
        assertTrue(power.attentionNote.isBlank())
        assertEquals(RadioKind.BLE, power.rules.single().radio)
        assertEquals("Power2000*", power.rules.single().text)
        assertFalse(
            "DJI Power is not bookmarked",
            "fleet-dji-power" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId },
        )
        assertTrue(stock.single { it.id == "fleet-dji" }.notes.contains("DJI Power"))

        val named = tagged("01", "Power2000-1006HZ", 0x08AA)
            .copy(manufacturerDataHex = "941110E4B063D0AA76")
        val lower = tagged("02", "power2000-1006hz", 0x08AA)
            .copy(manufacturerDataHex = "9411")
        val nameOnly = tagged("03", "Power2000", null)
        val mid = tagged("04", "my Power2000", 0x08AA)
            .copy(manufacturerDataHex = "9411")
        val bare = tagged("05", "", 0x08AA)
            .copy(manufacturerDataHex = "9411")
        val djiName = tagged("06", "DJI Mini 4", 0x08AA)
            .copy(manufacturerDataHex = "7000")
        val wifiPower = wifi("02:00:00:00:00:77", "Power2000-1006HZ")
        val hits = engine.match(listOf(named, lower, nameOnly, mid, bare, djiName, wifiPower), stock)
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("named power", "fleet-dji-power" in ids(named))
        assertFalse("named power is not the drone row", "fleet-dji" in ids(named))
        assertTrue("lowercase name", "fleet-dji-power" in ids(lower))
        assertFalse("lowercase name is not the drone row", "fleet-dji" in ids(lower))
        assertTrue("name only", "fleet-dji-power" in ids(nameOnly))
        assertFalse("name only is not the drone row", "fleet-dji" in ids(nameOnly))
        assertFalse("Power2000 in the middle", "fleet-dji-power" in ids(mid))
        assertTrue("middle name with company stays DJI", "fleet-dji" in ids(mid))
        assertFalse("bare company is not Power", "fleet-dji-power" in ids(bare))
        assertTrue("bare company stays DJI", "fleet-dji" in ids(bare))
        assertTrue("DJI name", "fleet-dji" in ids(djiName))
        assertFalse("DJI name is not Power", "fleet-dji-power" in ids(djiName))
        assertFalse("Wi-Fi Power2000", "fleet-dji-power" in ids(wifiPower))
        val guess = DeviceExplain.guess(named, listOf("DJI Power"))
        assertTrue(guess.headline, guess.headline.contains("Power station", ignoreCase = true))
        assertFalse(guess.headline, guess.headline.contains("drone", ignoreCase = true))
    }

    @Test
    fun catalog99OlderDjiDroneIdLabelsDji() {
        val stock = DefaultCatalog.fleets()
        val dji = stock.single { it.id == "fleet-dji" }
        assertTrue(dji.rules.any { it.kind == RuleKind.VENDOR_IE_OUI && it.text.equals("26:37:12", true) })
        assertFalse(dji.rules.any { it.kind == RuleKind.OUI })
        val beacon = wifi("60:60:1F:11:22:33", "", "26:37:12")
        val macOnly = wifi("60:60:1F:44:55:66", "")
        val hits = SignatureEngine().match(listOf(beacon, macOnly), stock)
        assertTrue("older DroneID beacon", "fleet-dji" in hits.getValue(beacon.key))
        assertFalse("older DroneID is not Remote ID", "fleet-remote-id" in hits.getValue(beacon.key))
        assertFalse("DJI address alone", "fleet-dji" in hits.getValue(macOnly.key))
    }

    @Test
    fun catalog92DropsBadLiteOnOuisNamesMetaDisplayAndSoftensAxon() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val lite = stock.single { it.id == "fleet-liteon-camera-radio" }
        val meta = stock.single { it.id == "fleet-meta-glasses" }
        val axon = stock.single { it.id == "fleet-axon" }
        val liteOuis = lite.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet()
        assertTrue(liteOuis.contains("F8:A2:D6"))
        assertTrue(liteOuis.contains("E0:0A:F6"))
        assertTrue(liteOuis.contains("14:B5:CD"))
        assertFalse(liteOuis.contains("48:27:EA"))
        assertFalse(liteOuis.contains("82:6B:F2"))
        assertTrue(lite.attentionNote.isBlank())
        assertEquals(SignatureClass.CAMERA, lite.kind)
        assertFalse("fleet-liteon-camera-radio" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertTrue(meta.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "Meta RB Display*" && it.radio == RadioKind.BLE })
        assertFalse(meta.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FD5F", true) })
        assertTrue(meta.notes.contains("Meta Display"))
        assertTrue(axon.notes.contains("fixed ALPR"))
        assertTrue(axon.attentionNote.contains("fixed readers"))
        assertTrue(axon.attentionNote.contains("BWCDEVICE"))
        assertTrue(axon.rules.any { it.kind == RuleKind.OUI && it.text.equals("00:25:DF", true) })
        assertTrue(axon.rules.any {
            it.kind == RuleKind.SERVICE_DATA && it.dataPrefixHex.equals("425743444556494345", true)
        })
        assertFalse(stock.any { fleet ->
            fleet.rules.any { rule ->
                (rule.kind == RuleKind.MANUFACTURER_ID && rule.companyId == 0xFD5F) ||
                    (rule.kind == RuleKind.SERVICE_UUID && rule.text.equals("FD5F", true))
            }
        })

        val samsung = wifi("48:27:EA:11:22:33")
        val local = wifi("82:6B:F2:11:22:33")
        val kept = wifi("F8:A2:D6:11:22:33")
        val display = ble(name = "Meta RB Display 0053").copy(key = "BLE:21", mac = "AA:BB:CC:DD:EE:21")
        val short = ble(name = "Meta RB").copy(key = "BLE:22", mac = "AA:BB:CC:DD:EE:22")
        val mid = ble(name = "my Meta RB Display").copy(key = "BLE:23", mac = "AA:BB:CC:DD:EE:23")
        val fd5f = ble(name = "", serviceUuids = listOf("0000FD5F-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:24", mac = "AA:BB:CC:DD:EE:24")
        val hits = engine.match(listOf(samsung, local, kept, display, short, mid, fd5f), stock)
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertFalse("Samsung prefix", "fleet-liteon-camera-radio" in ids(samsung))
        assertFalse("local prefix", "fleet-liteon-camera-radio" in ids(local))
        assertTrue("LiteOn F8:A2:D6", "fleet-liteon-camera-radio" in ids(kept))
        assertTrue("Meta Display name", "fleet-meta-glasses" in ids(display))
        assertFalse("short Meta RB", "fleet-meta-glasses" in ids(short))
        assertFalse("Display not at the start", "fleet-meta-glasses" in ids(mid))
        assertFalse("FD5F alone", "fleet-meta-glasses" in ids(fd5f))
    }

    @Test
    fun catalog93TightensFlockPenguinFsExtAndLiteOn() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val flock = stock.single { it.id == "fleet-flock-cameras" }
        val penguin = stock.single { it.id == "fleet-penguin" }
        val fs = stock.single { it.id == "fleet-fs-ext-battery" }
        val lite = stock.single { it.id == "fleet-liteon-camera-radio" }
        assertEquals(
            setOf("B4:1E:52"),
            flock.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet(),
        )
        assertEquals(listOf("Flock-*"), flock.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text })
        assertFalse(flock.rules.any { it.kind == RuleKind.NAME_CONTAINS })
        assertEquals(listOf("Penguin-*"), penguin.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text })
        assertFalse(penguin.rules.any { it.kind == RuleKind.NAME_CONTAINS })
        assertTrue(penguin.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x09C8 })
        assertTrue(fs.rules.none { it.kind == RuleKind.OUI })
        assertTrue(fs.rules.any { it.kind == RuleKind.NAME_CONTAINS && it.text == "FS Ext Battery" })
        assertEquals(listOf("FS Ext*"), fs.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text })
        val liteOuis = lite.rules.filter { it.kind == RuleKind.OUI }.map { it.text.uppercase() }.toSet()
        assertFalse(liteOuis.contains("B8:35:32"))
        assertTrue(liteOuis.contains("08:3A:88"))
        assertTrue(liteOuis.contains("C0:35:32"))
        assertTrue(lite.notes.contains("Universal Global Scientific"))
        assertTrue(lite.attentionNote.isBlank())

        val pole = wifi("B4:1E:52:00:00:01", "Home")
        val flockName = wifi("02:11:22:33:44:70", "Flock-ABCDEF")
        val flockLong = wifi("02:11:22:33:44:71", "Flock-ABCDEFGH")
        val falcons = wifi("02:11:22:33:44:72", "Atlanta-Falcons")
        val flck = wifi("02:11:22:33:44:73", "FLCK-9")
        val flockCam = wifi("02:11:22:33:44:74", "FlockCam-9")
        val penguinOld = wifi("02:11:22:33:44:80", "Penguin")
        val penguinName = wifi("02:11:22:33:44:81", "Penguin-12345")
        val penguinMid = wifi("02:11:22:33:44:82", "my Penguin-1")
        val digits = wifi("02:11:22:33:44:83", "7202302200")
        val xuntong = tagged("91", "7202302200", 0x09C8)
        val pack = wifi("02:11:22:33:44:90", "FS Ext Battery")
        val packTail = wifi("02:11:22:33:44:91", "FS Ext 2")
        val fsStar = wifi("02:11:22:33:44:92", "FS_1234")
        val silabs = wifi("04:0D:84:11:22:33", "Home")
        val bogus = wifi("B8:35:32:11:22:33", "Home")
        val ugsi = wifi("08:3A:88:11:22:33", "Home")
        val hits = engine.match(
            listOf(
                pole, flockName, flockLong, falcons, flck, flockCam,
                penguinOld, penguinName, penguinMid, digits, xuntong,
                pack, packTail, fsStar, silabs, bogus, ugsi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("Flock OUI", "fleet-flock-cameras" in ids(pole))
        assertTrue("Flock- name", "fleet-flock-cameras" in ids(flockName))
        assertTrue("longer Flock- name", "fleet-flock-cameras" in ids(flockLong))
        assertFalse("Atlanta-Falcons", "fleet-flock-cameras" in ids(falcons))
        assertFalse("FLCK", "fleet-flock-cameras" in ids(flck))
        assertFalse("FlockCam", "fleet-flock-cameras" in ids(flockCam))
        assertFalse("bare Penguin", "fleet-penguin" in ids(penguinOld))
        assertTrue("Penguin- name", "fleet-penguin" in ids(penguinName))
        assertFalse("Penguin- in the middle", "fleet-penguin" in ids(penguinMid))
        assertFalse("10-digit name alone", "fleet-penguin" in ids(digits))
        assertTrue("XUNTONG id", "fleet-penguin" in ids(xuntong))
        assertTrue("FS Ext Battery name", "fleet-fs-ext-battery" in ids(pack))
        assertTrue("FS Ext prefix", "fleet-fs-ext-battery" in ids(packTail))
        assertFalse("FS_ wildcard", "fleet-fs-ext-battery" in ids(fsStar))
        assertFalse("Silicon Labs prefix", "fleet-fs-ext-battery" in ids(silabs))
        assertFalse("unassigned prefix", "fleet-liteon-camera-radio" in ids(bogus))
        assertTrue("UGSI prefix stays on the module row", "fleet-liteon-camera-radio" in ids(ugsi))
        assertFalse("UGSI is not Flock", "fleet-flock-cameras" in ids(ugsi))
    }

    @Test
    fun catalog94AddsFlipperServiceTilePreactivationAndPolar() {
        val stock = DefaultCatalog.fleets()
        val engine = SignatureEngine()
        val flipper = stock.single { it.id == "fleet-flipper" }
        val tile = stock.single { it.id == "fleet-tile" }
        val polar = stock.single { it.id == "fleet-polar" }
        assertEquals(SignatureClass.WEARABLE, polar.kind)
        assertTrue(polar.attentionNote.isBlank())
        assertFalse("fleet-polar" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        for (uuid in listOf("3080", "3081", "3082", "3083")) {
            assertTrue(uuid, flipper.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals(uuid, true) })
        }
        assertTrue(tile.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FEEC", true) })
        assertTrue(polar.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x006B })
        assertTrue(polar.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FEEE", true) })
        assertTrue(polar.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "Polar*" && it.radio == RadioKind.BLE })
        assertTrue(DeviceExplain.uuidGloss("FEEC")!!.contains("Tile"))
        assertTrue(DeviceExplain.uuidGloss("FEEE")!!.contains("Polar"))

        val renamed = ble(name = "Widget", serviceUuids = listOf("00003082-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:f1", mac = "AA:BB:CC:DD:EE:31")
        val tileNew = ble(name = "", serviceUuids = listOf("0000FEEC-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:f2", mac = "AA:BB:CC:DD:EE:32")
        val h10 = ble(
            name = "Polar H10 E7BAC71A",
            manufacturerId = 0x006B,
            manufacturerDataHex = "37060000",
            serviceUuids = listOf(
                "0000180D-0000-1000-8000-00805F9B34FB",
                "0000FEEE-0000-1000-8000-00805F9B34FB",
                "0000FEA5-0000-1000-8000-00805F9B34FB",
            ),
        ).copy(key = "BLE:f3", mac = "AA:BB:CC:DD:EE:33")
        val gopro = ble(name = "GoPro 1234", serviceUuids = listOf("0000FEA5-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:f4", mac = "AA:BB:CC:DD:EE:34")
        val hrOnly = ble(name = "", serviceUuids = listOf("0000180D-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:f5", mac = "AA:BB:CC:DD:EE:35")
        val hits = engine.match(listOf(renamed, tileNew, h10, gopro, hrOnly), stock)
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("renamed Flipper service", "fleet-flipper" in ids(renamed))
        assertTrue("Tile FEEC", "fleet-tile" in ids(tileNew))
        assertTrue("Polar H10", "fleet-polar" in ids(h10))
        assertFalse("Polar strap is not a camera", "fleet-gopro" in ids(h10))
        assertTrue("GoPro still matches", "fleet-gopro" in ids(gopro))
        assertFalse("GoPro is not Polar", "fleet-polar" in ids(gopro))
        assertFalse("heart rate alone", "fleet-polar" in ids(hrOnly))
        assertEquals(
            TrackerMatch.Kind.WEARABLE,
            TrackerMatch.kind(h10.copy(fleetIds = setOf("fleet-polar")), mapOf("fleet-polar" to "Polar")),
        )
    }

    @Test
    fun bitchatMatchesMainnetServiceUuidOnly() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-bitchat" }
        assertEquals(SignatureClass.MESH, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertFalse("fleet-bitchat" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertEquals(
            listOf("f47b5e2d-4a9e-4c5a-9b3f-8e1d2c3a4b5c"),
            row.rules.map { it.text },
        )
        val mainnet = ble(
            name = "",
            serviceUuids = listOf("F47B5E2D-4A9E-4C5A-9B3F-8E1D2C3A4B5C"),
        ).copy(key = "BLE:b1", mac = "AA:BB:CC:DD:EE:51")
        val testnet = ble(
            name = "",
            serviceUuids = listOf("F47B5E2D-4A9E-4C5A-9B3F-8E1D2C3A4B5A"),
        ).copy(key = "BLE:b2", mac = "AA:BB:CC:DD:EE:52")
        val characteristic = ble(
            name = "",
            serviceUuids = listOf("A1B2C3D4-E5F6-4A5B-8C9D-0E1F2A3B4C5D"),
        ).copy(key = "BLE:b3", mac = "AA:BB:CC:DD:EE:53")
        val namedOnly = ble(name = "Bitchat").copy(key = "BLE:b4", mac = "AA:BB:CC:DD:EE:54")
        val hits = SignatureEngine().match(listOf(mainnet, testnet, characteristic, namedOnly), stock)
        assertTrue("mainnet service UUID", "fleet-bitchat" in hits.getValue(mainnet.key))
        assertFalse("testnet UUID", "fleet-bitchat" in hits.getValue(testnet.key))
        assertFalse("characteristic UUID", "fleet-bitchat" in hits.getValue(characteristic.key))
        assertFalse("name alone", "fleet-bitchat" in hits.getValue(namedOnly.key))
        assertTrue(DeviceExplain.guess(mainnet, listOf("Bitchat")).headline.contains("Bitchat BLE mesh"))
    }

    @Test
    fun chipoloMatchesServiceUuidNotNeighborUuids() {
        val stock = DefaultCatalog.fleets()
        val chipolo = stock.single { it.id == "fleet-chipolo" }
        assertTrue(chipolo.attentionNote.isBlank())
        assertFalse("fleet-chipolo" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertTrue(chipolo.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FE33", true) })
        assertFalse(chipolo.rules.any { it.text.equals("FE65", true) || it.text.equals("FE34", true) })
        assertTrue(DeviceExplain.uuidGloss("FE33")!!.contains("Chipolo"))
        assertEquals(559, stock.size)

        val unnamed = ble(name = "", serviceUuids = listOf("FE33"))
            .copy(key = "BLE:c1", mac = "AA:BB:CC:DD:EE:41")
        val longForm = ble(name = "", serviceUuids = listOf("0000FE33-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:c2", mac = "AA:BB:CC:DD:EE:42")
        val serviceData = ble(name = "").copy(
            key = "BLE:c3",
            mac = "AA:BB:CC:DD:EE:43",
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FE33", "01"))),
        )
        val named = ble(name = "Chipolo")
            .copy(key = "BLE:c4", mac = "AA:BB:CC:DD:EE:44")
        val fe65 = ble(name = "", serviceUuids = listOf("FE65"))
            .copy(key = "BLE:c5", mac = "AA:BB:CC:DD:EE:45")
        val fe34 = ble(name = "", serviceUuids = listOf("FE34"))
            .copy(key = "BLE:c6", mac = "AA:BB:CC:DD:EE:46")
        val feaa = ble(name = "", serviceUuids = listOf("FEAA"))
            .copy(key = "BLE:c7", mac = "AA:BB:CC:DD:EE:47")
        val hits = SignatureEngine().match(
            listOf(unnamed, longForm, serviceData, named, fe65, fe34, feaa),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("unnamed FE33", "fleet-chipolo" in ids(unnamed))
        assertTrue("long-form FE33", "fleet-chipolo" in ids(longForm))
        assertTrue("service data FE33", "fleet-chipolo" in ids(serviceData))
        assertTrue("Chipolo name", "fleet-chipolo" in ids(named))
        assertFalse("FE65", "fleet-chipolo" in ids(fe65))
        assertFalse("FE34", "fleet-chipolo" in ids(fe34))
        assertFalse("FEAA is Find Hub, not Chipolo", "fleet-chipolo" in ids(feaa))
    }

    @Test
    fun pebblebeeMatchesServiceFa25AndKeepsTheName() {
        val stock = DefaultCatalog.fleets()
        val pebble = stock.single { it.id == "fleet-pebblebee" }
        assertTrue(pebble.attentionNote.isBlank())
        assertFalse("fleet-pebblebee" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertTrue(pebble.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FA25", true) })
        assertTrue(pebble.notes.contains("FA25"))

        val unnamed = ble(name = "", serviceUuids = listOf("FA25"))
            .copy(key = "BLE:p1", mac = "AA:BB:CC:DD:EE:61")
        val longForm = ble(name = "", serviceUuids = listOf("0000FA25-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:p2", mac = "AA:BB:CC:DD:EE:62")
        val serviceData = ble(name = "").copy(
            key = "BLE:p3",
            mac = "AA:BB:CC:DD:EE:63",
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FA25", "01"))),
        )
        val named = ble(name = "Pebblebee")
            .copy(key = "BLE:p4", mac = "AA:BB:CC:DD:EE:64")
        val moto = ble(name = "moto tag")
            .copy(key = "BLE:p5", mac = "AA:BB:CC:DD:EE:65")
        val neighbor = ble(name = "", serviceUuids = listOf("FA26"))
            .copy(key = "BLE:p6", mac = "AA:BB:CC:DD:EE:66")
        val hits = SignatureEngine().match(
            listOf(unnamed, longForm, serviceData, named, moto, neighbor),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("unnamed FA25", "fleet-pebblebee" in ids(unnamed))
        assertTrue("long-form FA25", "fleet-pebblebee" in ids(longForm))
        assertTrue("service data FA25", "fleet-pebblebee" in ids(serviceData))
        assertTrue("Pebblebee name", "fleet-pebblebee" in ids(named))
        assertTrue("moto tag name", "fleet-pebblebee" in ids(moto))
        assertFalse("FA26", "fleet-pebblebee" in ids(neighbor))
        assertFalse("FA25 is not Find Hub", "fleet-find-hub" in ids(unnamed))
        assertFalse("FA25 is not DULT", "fleet-dult" in ids(unnamed))
    }

    @Test
    fun smartTagMatchesNameOrFd5aNotSamsungCompanyId() {
        val stock = DefaultCatalog.fleets()
        val fleet = stock.single { it.id == "fleet-smarttag" }
        assertTrue(fleet.matchAny)
        assertTrue(fleet.attentionNote.isBlank())
        assertFalse(fleet.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertTrue(fleet.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text.equals("FD5A", true) })
        val engine = SignatureEngine()
        val tv = ble(name = "", manufacturerId = 0x0075, manufacturerDataHex = "0102")
            .copy(key = "BLE:tv", mac = "AA:BB:CC:DD:EE:75")
        val named = ble(name = "SmartTag").copy(key = "BLE:st", mac = "AA:BB:CC:DD:EE:76")
        val spaced = ble(name = "Galaxy Smart Tag").copy(key = "BLE:sp", mac = "AA:BB:CC:DD:EE:77")
        val uuid = ble(name = "", serviceUuids = listOf("FD5A"))
            .copy(key = "BLE:fd", mac = "AA:BB:CC:DD:EE:78")
        val hits = engine.match(listOf(tv, named, spaced, uuid), stock)
        assertFalse("Samsung company ID", "fleet-smarttag" in hits.getValue(tv.key))
        assertFalse("company id is not a Samsung TV", "fleet-samsung-tv" in hits.getValue(tv.key))
        assertTrue("SmartTag name", "fleet-smarttag" in hits.getValue(named.key))
        assertTrue("Smart Tag name", "fleet-smarttag" in hits.getValue(spaced.key))
        assertTrue("FD5A", "fleet-smarttag" in hits.getValue(uuid.key))
    }

    @Test
    fun catalog112LabelsRepeatedSitFamiliesAndSkipsTheBroadKeys() {
        val stock = DefaultCatalog.fleets()
        val added = listOf(
            "fleet-samsung-tv", "fleet-google-cast", "fleet-levoit", "fleet-melk", "fleet-midea",
            "fleet-zebra", "fleet-jlab", "fleet-escort", "fleet-gard-pro",
            "fleet-chb", "fleet-vizio", "fleet-owlet", "fleet-tandem", "fleet-sleeptracker",
            "fleet-whoop", "fleet-soundcore", "fleet-hume", "fleet-platco", "fleet-harpbt",
            "fleet-gt201", "fleet-neewer", "fleet-70mai", "fleet-blackvue", "fleet-galaxy-watch",
            "fleet-galaxy-buds",
        )
        assertEquals(added.toSet(), stock.map { it.id }.filter { it in added }.toSet())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        added.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertFalse(id, id in watched)
            assertFalse(id, row.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0075 })
            assertFalse(id, row.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x06D0 })
        }
        val tv = stock.single { it.id == "fleet-samsung-tv" }
        assertEquals(SignatureClass.HOME, tv.kind)
        assertTrue(tv.rules.none { it.kind == RuleKind.MANUFACTURER_ID })
        assertEquals(RadioKind.BLE, tv.rules.first().radio)

        val qled = ble(name = "43\" QLED").copy(key = "BLE:qled", mac = "B0:E4:5C:00:00:01")
        val frame = ble(name = "65\" The Frame").copy(key = "BLE:frame", mac = "28:07:08:00:00:01")
        val bracket = ble(name = "[TV] Samsung BE 65 TV").copy(key = "BLE:be", mac = "F8:4E:58:00:00:01")
        val bar = ble(name = "[AV] HW-Q800D").copy(key = "BLE:av", mac = "28:E6:A9:00:00:01")
        val crystal = ble(name = "55\" Crystal UHD").copy(key = "BLE:uhd", mac = "B8:B4:09:00:00:01")
        val cu = ble(name = "Samsung CU7000 55").copy(key = "BLE:cu", mac = "E0:03:6B:00:00:01")
        val watch = ble(name = "Galaxy Watch7 (DFHD)", manufacturerId = 0x0075)
            .copy(key = "BLE:watch", mac = "4F:71:D9:00:00:01")
        val buds = ble(name = "Buds FE", manufacturerId = 0x0075)
            .copy(key = "BLE:buds", mac = "E0:61:7B:00:00:01")
        val buds2 = ble(name = "Galaxy Buds2 Pro LE").copy(key = "BLE:buds2", mac = "C4:94:1F:00:00:01")
        val picture = ble(name = "Picture Frame").copy(key = "BLE:pic", mac = "AA:BB:CC:00:00:11")
        val wifiTv = wifi("AA:BB:CC:00:00:12", "[TV] Samsung BE 65 TV")
        val oven = ble(name = "[oven]Samsung(152Y)", manufacturerId = 0x0075)
            .copy(key = "BLE:oven", mac = "50:FD:D5:00:00:01")
        val cast = ble(name = "Kitchen Display", serviceUuids = listOf("FEA0"))
            .copy(key = "BLE:cast", mac = "4A:D8:DC:00:00:01")
        val castLong = ble(
            name = "",
            serviceUuids = listOf("0000FEA0-0000-1000-8000-00805F9B34FB"),
        ).copy(key = "BLE:cast2", mac = "5C:67:91:00:00:01")
        val roomOnly = ble(name = "Kitchen Display").copy(key = "BLE:room", mac = "AA:BB:CC:00:00:13")
        val lap = ble(name = "LAP-V102S-WUS", manufacturerId = 0x06D0)
            .copy(key = "BLE:lap", mac = "24:58:7C:00:00:01")
        val core = ble(name = "Core300s", manufacturerId = 0x06D0)
            .copy(key = "BLE:core", mac = "94:3C:C6:00:00:01")
        val espressif = ble(name = "CTO-R251S-KUS", manufacturerId = 0x06D0)
            .copy(key = "BLE:cto", mac = "08:D1:F9:00:00:01")
        val lamp = ble(name = "MELK-OB12").copy(key = "BLE:melk", mac = "BE:FF:A1:00:00:01")
        val midea = ble(name = "net", manufacturerId = 0x06A8)
            .copy(key = "BLE:midea", mac = "C4:39:60:00:00:01")
        val netOnly = ble(name = "net").copy(key = "BLE:net", mac = "AA:BB:CC:00:00:14")
        val zebra = ble(name = "D8N251305279", serviceUuids = listOf("FE79"))
            .copy(key = "BLE:zebra", mac = "60:95:32:00:00:01")
        val jlab = ble(name = "T21", manufacturerId = 0x05D6)
            .copy(key = "BLE:jlab", mac = "53:A6:6B:00:00:01")
        val t21 = ble(name = "T21").copy(key = "BLE:t21", mac = "AA:BB:CC:00:00:15")
        val scent = ble(name = "ScentAir", manufacturerId = 0x02E5, serviceUuids = listOf("1811"))
            .copy(key = "BLE:scent", mac = "AC:15:18:00:00:01")
        val alert = ble(name = "", serviceUuids = listOf("1811"))
            .copy(key = "BLE:alert", mac = "AA:BB:CC:00:00:16")
        val escort = ble(
            name = "ESCORT REDLINE 360c",
            serviceUuids = listOf("B5E22DE9-31EE-42AB-BE6A-9BE0837AA344"),
        ).copy(key = "BLE:escort", mac = "00:25:CA:00:00:01")
        val escortName = ble(name = "MAX 360c").copy(key = "BLE:max", mac = "00:25:CA:00:00:02")
        val gard = ble(name = "Gard Pro UItra 2+").copy(key = "BLE:gard", mac = "78:02:B7:00:00:01")
        val chb = ble(name = "CHB202044004360", serviceUuids = listOf("FFA0"))
            .copy(key = "BLE:chb", mac = "2F:27:98:00:00:01")
        val chbShort = ble(name = "CHB1").copy(key = "BLE:chb1", mac = "AA:BB:CC:00:00:17")
        val ffa0 = ble(name = "", serviceUuids = listOf("FFA0"))
            .copy(key = "BLE:ffa0", mac = "AA:BB:CC:00:00:18")
        val vizio = ble(name = "VIZIO Mobile App", manufacturerId = 0x0058)
            .copy(key = "BLE:vizio", mac = "F7:2B:6B:00:00:01")
        val owlet = ble(
            name = "OB",
            serviceUuids = listOf("C5163C4B-9B63-570D-A3A8-407716F04276"),
        ).copy(key = "BLE:owlet", mac = "F0:6E:73:00:00:01")
        val ob = ble(name = "OB").copy(key = "BLE:ob", mac = "AA:BB:CC:00:00:19")
        val pump = ble(name = "tslim X2 ***349", serviceUuids = listOf("FDFB"))
            .copy(key = "BLE:pump", mac = "E7:2D:F9:00:00:01")
        val sleep = ble(name = "SleepTracker").copy(key = "BLE:sleep", mac = "54:EF:FE:00:00:01")
        val whoop = ble(name = "WHOOP 5AM0005917").copy(key = "BLE:whoop", mac = "E3:98:8E:00:00:01")
        val sound = ble(name = "soundcore Sport X20").copy(key = "BLE:sound", mac = "70:2E:9B:00:00:01")
        val hume = ble(name = "Hume Band V2 B1D2").copy(key = "BLE:hume", mac = "FF:D4:77:00:00:01")
        val platco = ble(name = "Platco PR1", serviceUuids = listOf("1802"))
            .copy(key = "BLE:platco", mac = "B8:C0:65:00:00:01")
        val immediate = ble(name = "", serviceUuids = listOf("1802"))
            .copy(key = "BLE:1802", mac = "AA:BB:CC:00:00:1A")
        val harp = ble(name = "HarpBT194601559").copy(key = "BLE:harp", mac = "34:15:13:00:00:01")
        val gt = ble(name = "GT201_PV").copy(key = "BLE:gt", mac = "E0:46:E5:00:00:01")
        val light = ble(name = "NEEWER-RGB168").copy(key = "BLE:neewer", mac = "FB:43:CD:00:00:01")
        val mai = wifi("BC:FD:0C:00:00:01", "70mai_d06_258d")
        val vue = wifi("00:25:42:00:00:01", "Blackvue750XPlus-E4E73D")
        val et = ble(name = "ET-2800 Series").copy(key = "BLE:et", mac = "D6:80:8B:00:00:01")
        val osmo = wifi("54:AE:BC:00:00:01", "osmo_6e3b")
        val u6 = ble(name = "U6-LR").copy(key = "BLE:u6", mac = "60:22:32:00:00:01")
        val uxg = ble(name = "UXGLITE").copy(key = "BLE:uxg", mac = "9C:05:D6:00:00:01")

        val hits = SignatureEngine().match(
            listOf(
                qled, frame, bracket, bar, crystal, cu, watch, buds, buds2, picture, wifiTv, oven,
                cast, castLong, roomOnly, lap, core, espressif, lamp, midea, netOnly, zebra, jlab, t21,
                scent, alert, escort, escortName, gard, chb, chbShort, ffa0, vizio, owlet, ob, pump,
                sleep, whoop, sound, hume, platco, immediate, harp, gt, light, mai, vue, et, osmo, u6, uxg,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("QLED", "fleet-samsung-tv" in ids(qled))
        assertTrue("The Frame", "fleet-samsung-tv" in ids(frame))
        assertTrue("[TV]", "fleet-samsung-tv" in ids(bracket))
        assertTrue("[AV]", "fleet-samsung-tv" in ids(bar))
        assertTrue("Crystal UHD", "fleet-samsung-tv" in ids(crystal))
        assertTrue("CU7000", "fleet-samsung-tv" in ids(cu))
        assertFalse("watch name", "fleet-samsung-tv" in ids(watch))
        assertTrue("watch", "fleet-galaxy-watch" in ids(watch))
        assertFalse("buds are not a watch", "fleet-galaxy-watch" in ids(buds))
        assertTrue("Buds FE", "fleet-galaxy-buds" in ids(buds))
        assertTrue("Galaxy Buds", "fleet-galaxy-buds" in ids(buds2))
        assertFalse("Picture Frame", "fleet-samsung-tv" in ids(picture))
        assertTrue("Wi-Fi [TV] name stays off the TV row", ids(wifiTv).isEmpty())
        assertFalse("oven is not a TV", "fleet-samsung-tv" in ids(oven))
        assertTrue("Bluetooth oven", "fleet-samsung-appliance" in ids(oven))
        assertTrue("FEA0 display", "fleet-google-cast" in ids(cast))
        assertTrue("long FEA0", "fleet-google-cast" in ids(castLong))
        assertFalse("room name alone", "fleet-google-cast" in ids(roomOnly))
        assertTrue("LAP-", "fleet-levoit" in ids(lap))
        assertTrue("Core300", "fleet-levoit" in ids(core))
        assertFalse("Espressif company id", "fleet-levoit" in ids(espressif))
        assertTrue("MELK", "fleet-melk" in ids(lamp))
        assertTrue("Midea company", "fleet-midea" in ids(midea))
        assertFalse("the word net", "fleet-midea" in ids(netOnly))
        assertTrue("FE79", "fleet-zebra" in ids(zebra))
        assertFalse("JLab chip id on T21", "fleet-jlab" in ids(jlab))
        assertFalse("T21 name alone", "fleet-jlab" in ids(t21))
        assertFalse("ScentAir company", "fleet-scentair" in ids(scent))
        assertFalse("alert service", "fleet-scentair" in ids(alert))
        assertTrue("Escort UUID", "fleet-escort" in ids(escort))
        assertFalse("Escort name alone", "fleet-escort" in ids(escortName))
        assertTrue("Gard Pro", "fleet-gard-pro" in ids(gard))
        assertTrue("CHB2020", "fleet-chb" in ids(chb))
        assertFalse("short CHB", "fleet-chb" in ids(chbShort))
        assertFalse("FFA0", "fleet-chb" in ids(ffa0))
        assertTrue("Vizio company", "fleet-vizio" in ids(vizio))
        assertTrue("Owlet UUID", "fleet-owlet" in ids(owlet))
        assertFalse("name OB", "fleet-owlet" in ids(ob))
        assertTrue("t:slim", "fleet-tandem" in ids(pump))
        assertTrue("SleepTracker", "fleet-sleeptracker" in ids(sleep))
        assertTrue("WHOOP", "fleet-whoop" in ids(whoop))
        assertTrue("soundcore", "fleet-soundcore" in ids(sound))
        assertTrue("Hume", "fleet-hume" in ids(hume))
        assertTrue("Platco", "fleet-platco" in ids(platco))
        assertFalse("immediate alert", "fleet-platco" in ids(immediate))
        assertTrue("HarpBT", "fleet-harpbt" in ids(harp))
        assertTrue("GT201", "fleet-gt201" in ids(gt))
        assertTrue("NEEWER", "fleet-neewer" in ids(light))
        assertTrue("70mai", "fleet-70mai" in ids(mai))
        assertTrue("BlackVue", "fleet-blackvue" in ids(vue))
        assertTrue("ET- Series", "fleet-epson" in ids(et))
        assertTrue("osmo_", "fleet-osmo" in ids(osmo))
        assertFalse("osmo_ is not the aircraft row", "fleet-dji" in ids(osmo))
        assertTrue("U6-", "fleet-unifi" in ids(u6))
        assertTrue("UXG", "fleet-unifi" in ids(uxg))
    }

    @Test
    fun catalog114AddsSitFamiliesAndNameRules() {
        val stock = DefaultCatalog.fleets()
        val added = listOf(
            "fleet-phillips-connect", "fleet-acuity", "fleet-cobra", "fleet-jlg-clearsky",
            "fleet-gm-peps", "fleet-lg-appliance", "fleet-gli-open", "fleet-iosix",
            "fleet-rove", "fleet-cardo", "fleet-mazda", "fleet-gree", "fleet-tozo",
            "fleet-irobot",
        )
        assertEquals(added.toSet(), stock.map { it.id }.filter { it in added }.toSet())
        assertEquals(559, stock.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        added.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertTrue(id, row.decode == null)
            assertFalse(id, id in watched)
        }
        assertFalse(stock.single { it.id == "fleet-target-atrius" }.rules.any { it.companyId == 0x0346 })
        assertFalse(stock.any { fleet ->
            fleet.rules.any { it.text.equals("Hotspot*", true) || it.text.equals("Hotspot????", true) }
        })
        val cobra = stock.single { it.id == "fleet-cobra" }
        assertEquals(1, cobra.rules.size)
        assertFalse(cobra.rules.any { it.text.contains("C46B558B", true) })
        val peps = stock.single { it.id == "fleet-gm-peps" }
        assertFalse(peps.rules.any { it.text.equals("FE47", true) })
        val lg = stock.single { it.id == "fleet-lg-appliance" }
        assertFalse(lg.rules.any { it.companyId == 0x00C4 })
        assertFalse(stock.single { it.id == "fleet-gree" }.rules.any { it.companyId == 0x005D })
        assertFalse(stock.single { it.id == "fleet-tozo" }.rules.any { it.companyId == 35757 })
        val cardo = stock.single { it.id == "fleet-cardo" }
        assertFalse(cardo.rules.any { it.text.contains("CD007F80", true) || it.companyId == 0xA106 })
        assertFalse(stock.single { it.id == "fleet-gli-open" }.rules.any { it.text.contains("E7810A71", true) })
        assertFalse(stock.single { it.id == "fleet-irobot" }.rules.any { it.kind == RuleKind.SERVICE_UUID })
        assertEquals(SignatureClass.VEHICLE, stock.single { it.id == "fleet-rove" }.kind)
        assertEquals(SignatureClass.SIGNAGE, stock.single { it.id == "fleet-gli-open" }.kind)
        assertEquals(SignatureClass.AUDIO, cardo.kind)
        assertEquals(SignatureClass.HOME, lg.kind)

        val phillips = ble(name = "PCAM_1234", manufacturerId = 0x087F)
            .copy(key = "BLE:pc", mac = "AA:BB:CC:14:00:01")
        val pcam = ble(name = "PCAM_1234").copy(key = "BLE:pcam", mac = "AA:BB:CC:14:00:02")
        val acuityCo = ble(name = "A1B2C3", manufacturerId = 0x0346)
            .copy(key = "BLE:acu", mac = "AA:BB:CC:14:00:03")
        val acuityUuid = ble(
            name = "",
            serviceUuids = listOf("7fc4c6d5-8fab-452a-9871-8d707c939a6f"),
        ).copy(key = "BLE:acuu", mac = "AA:BB:CC:14:00:04")
        val cobraHit = ble(
            name = "RAD 480i",
            serviceUuids = listOf("2A668FA4-2902-4468-8568-3EBE69A930A0"),
        ).copy(key = "BLE:cobra", mac = "AA:BB:CC:14:00:05")
        val cobraOther = ble(name = "SC 200", serviceUuids = listOf("C46B558B"))
            .copy(key = "BLE:sc", mac = "AA:BB:CC:14:00:06")
        val escortName = ble(name = "MAX 360c").copy(key = "BLE:max2", mac = "AA:BB:CC:14:00:07")
        val jlg = ble(name = "serial", manufacturerId = 0x0753)
            .copy(key = "BLE:jlg", mac = "AA:BB:CC:14:00:08")
        val clearSky = ble(name = "ClearSky Smart Fleet").copy(key = "BLE:cs", mac = "AA:BB:CC:14:00:09")
        val pepsUuid = ble(
            name = "",
            serviceUuids = listOf("0000FE48-0000-1000-8000-00805F9B34FB"),
        ).copy(key = "BLE:fe48", mac = "AA:BB:CC:14:00:0A")
        val pepsName = ble(name = "GM_PEPS_VKM").copy(key = "BLE:vkm", mac = "AA:BB:CC:14:00:0B")
        val fe47 = ble(name = "", serviceUuids = listOf("FE47"))
            .copy(key = "BLE:fe47", mac = "AA:BB:CC:14:00:0C")
        val oven = wifi("AA:BB:CC:14:00:0D", "[LG_Oven]1234")
        val micro = wifi("AA:BB:CC:14:00:0E", "[LG_MicrowaveOven]1")
        val fridge = wifi("AA:BB:CC:14:00:0F", "[LG_Refrigerator]1")
        val washer = wifi("AA:BB:CC:14:00:10", "[LG_Washer]1")
        val wall = wifi("AA:BB:CC:14:00:11", "[LG_Wall-Mount A/C]1")
        val window = wifi("AA:BB:CC:14:00:12", "[LG_Window A/C]1")
        val speaker = ble(name = "LG_Speaker_SC9S_2129").copy(key = "BLE:spk", mac = "AA:BB:CC:14:00:13")
        val bar = ble(name = "LG S77S(37)").copy(key = "BLE:s77", mac = "AA:BB:CC:14:00:14")
        val webos = ble(name = "webOS TV").copy(key = "BLE:webos", mac = "AA:BB:CC:14:00:15")
        val lgCo = ble(name = "", manufacturerId = 0x00C4).copy(key = "BLE:lgc", mac = "AA:BB:CC:14:00:16")
        val gli = ble(name = "GLI1050.I", serviceUuids = listOf("E7810A71"))
            .copy(key = "BLE:gli", mac = "AA:BB:CC:14:00:17")
        val uart = ble(name = "", serviceUuids = listOf("E7810A71", "18F0"))
            .copy(key = "BLE:uart", mac = "AA:BB:CC:14:00:18")
        val gliShort = ble(name = "GLI").copy(key = "BLE:glishort", mac = "AA:BB:CC:14:00:19")
        val eld = wifi("AA:BB:CC:14:00:1A", "IOSiX ELD")
        val eldHex = wifi("AA:BB:CC:14:00:1B", "IOSiX ELD; AB12")
        val eldBare = wifi("AA:BB:CC:14:00:1C", "IOSiX")
        val eldUuid = ble(name = "", serviceUuids = listOf("FC32AE3C"))
            .copy(key = "BLE:fc32", mac = "AA:BB:CC:14:00:1D")
        val rovePro = wifi("AA:BB:CC:14:00:1E", "ROVE R2-PRO-4K_1")
        val roveDual = wifi("AA:BB:CC:14:00:1F", "ROVE_R2-4K-DUAL_1")
        val rove4k = wifi("AA:BB:CC:14:00:20", "ROVE_R2-4K_1")
        val freecom = ble(name = "FREECOM4X").copy(key = "BLE:free", mac = "AA:BB:CC:14:00:21")
        val cardoName = ble(name = "Cardo").copy(key = "BLE:cardo", mac = "AA:BB:CC:14:00:22")
        val cardboard = ble(name = "Cardboard").copy(key = "BLE:board", mac = "AA:BB:CC:14:00:23")
        val cardoUuid = ble(name = "", serviceUuids = listOf("CD007F80"), manufacturerId = 0xA106)
            .copy(key = "BLE:cdu", mac = "AA:BB:CC:14:00:24")
        val mazdaHit = wifi("AA:BB:CC:14:00:25", "Mazda_CX5_SPL")
        val greeHit = ble(name = "GR-AC_10001_09_1_SC", manufacturerId = 0x005D)
            .copy(key = "BLE:gree", mac = "AA:BB:CC:14:00:26")
        val realtek = ble(name = "RTL", manufacturerId = 0x005D)
            .copy(key = "BLE:rtl", mac = "AA:BB:CC:14:00:27")
        val tozoHit = ble(name = "TOZO NC20", manufacturerId = 35757)
            .copy(key = "BLE:tozo", mac = "AA:BB:CC:14:00:28")
        val tozoCo = ble(name = "", manufacturerId = 35757)
            .copy(key = "BLE:tozoc", mac = "AA:BB:CC:14:00:29")
        val roomba = ble(name = "G181020", manufacturerId = 0x0600, serviceUuids = listOf("C74EDD21"))
            .copy(key = "BLE:roomba", mac = "AA:BB:CC:14:00:2A")
        val roombaUuid = ble(name = "G181020", serviceUuids = listOf("C74EDD21"))
            .copy(key = "BLE:c74", mac = "AA:BB:CC:14:00:2B")
        val bmwDirect = wifi("AA:BB:CC:14:00:2C", "DIRECT-BMW1234")
        val bmwUnder = wifi("AA:BB:CC:14:00:2D", "BMW_1234")
        val gmc = wifi("AA:BB:CC:14:00:2E", "GMC3088")
        val gmcShort = wifi("AA:BB:CC:14:00:2F", "GMC308")
        val gmcLong = wifi("AA:BB:CC:14:00:30", "GMC30888")
        val myGmc = wifi("AA:BB:CC:14:00:31", "myGMC1234")
        val mb = wifi("AA:BB:CC:14:00:32", "MB Hotspot 1")
        val mbux = wifi("AA:BB:CC:14:00:33", "MBUX1234")
        val rogue = wifi("AA:BB:CC:14:00:34", "MY ROGUE")
        val rogueOnly = wifi("AA:BB:CC:14:00:35", "ROGUE")
        val laser = wifi("AA:BB:CC:14:00:36", "DIRECT-03-HP M283 LaserJet")
        val office = wifi("AA:BB:CC:14:00:37", "DIRECT-06-HP OfficeJet Pro 7740")
        val envy = wifi("AA:BB:CC:14:00:38", "DIRECT-6F-HP ENVY 7640 series")
        val canon = wifi("AA:BB:CC:14:00:39", "DIRECT-99-Canon")
        val business = ble(name = "Business TV BED-H").copy(key = "BLE:bed", mac = "AA:BB:CC:14:00:3A")
        val carUnder = wifi("AA:BB:CC:14:00:3B", "CARLINK_54BF42")
        val carDash = wifi("AA:BB:CC:14:00:3C", "CARLINK-54BF42")
        val carAp = wifi("AA:BB:CC:14:00:3D", "CarLinkAP276")
        val bareHotspot = wifi("AA:BB:CC:14:00:3E", "Hotspot1234")

        val hits = SignatureEngine().match(
            listOf(
                phillips, pcam, acuityCo, acuityUuid, cobraHit, cobraOther, escortName, jlg, clearSky,
                pepsUuid, pepsName, fe47, oven, micro, fridge, washer, wall, window, speaker, bar,
                webos, lgCo, gli, uart, gliShort, eld, eldHex, eldBare, eldUuid, rovePro, roveDual,
                rove4k, freecom, cardoName, cardboard, cardoUuid, mazdaHit, greeHit, realtek, tozoHit,
                tozoCo, roomba, roombaUuid, bmwDirect, bmwUnder, gmc, gmcShort, gmcLong, myGmc, mb,
                mbux, rogue, rogueOnly, laser, office, envy, canon, business, carUnder, carDash,
                carAp, bareHotspot,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("Phillips company", "fleet-phillips-connect" in ids(phillips))
        assertFalse("Phillips serial", "fleet-phillips-connect" in ids(pcam))
        assertTrue("Acuity company", "fleet-acuity" in ids(acuityCo))
        assertFalse("Acuity is not a cart tag", "fleet-target-atrius" in ids(acuityCo))
        assertTrue("Acuity service", "fleet-acuity" in ids(acuityUuid))
        assertTrue("Cobra service", "fleet-cobra" in ids(cobraHit))
        assertFalse("Cobra is not Escort", "fleet-escort" in ids(cobraHit))
        assertFalse("other Cobra service", "fleet-cobra" in ids(cobraOther))
        assertFalse("Escort name", "fleet-cobra" in ids(escortName))
        assertFalse("Escort name stays off Escort", "fleet-escort" in ids(escortName))
        assertTrue("JLG company", "fleet-jlg-clearsky" in ids(jlg))
        assertTrue("ClearSky name", "fleet-jlg-clearsky" in ids(clearSky))
        assertTrue("FE48", "fleet-gm-peps" in ids(pepsUuid))
        assertFalse("phone-as-key is not the hotspot row", "fleet-gm-hotspot" in ids(pepsUuid))
        assertTrue("GM_PEPS", "fleet-gm-peps" in ids(pepsName))
        assertFalse("FE47", "fleet-gm-peps" in ids(fe47))
        assertTrue("LG oven", "fleet-lg-appliance" in ids(oven))
        assertTrue("LG microwave", "fleet-lg-appliance" in ids(micro))
        assertTrue("LG fridge", "fleet-lg-appliance" in ids(fridge))
        assertTrue("LG washer", "fleet-lg-appliance" in ids(washer))
        assertTrue("LG wall A/C", "fleet-lg-appliance" in ids(wall))
        assertTrue("LG window A/C", "fleet-lg-appliance" in ids(window))
        assertTrue("LG speaker", "fleet-lg-appliance" in ids(speaker))
        assertTrue("LG soundbar", "fleet-lg-appliance" in ids(bar))
        assertFalse("webOS stays off the appliance row", "fleet-lg-appliance" in ids(webos))
        assertTrue("webOS TV", "fleet-lg-webos" in ids(webos))
        assertFalse("LG company id", "fleet-lg-appliance" in ids(lgCo))
        assertTrue("GLI1050", "fleet-gli-open" in ids(gli))
        assertFalse("Nordic UART", "fleet-gli-open" in ids(uart))
        assertFalse("short GLI", "fleet-gli-open" in ids(gliShort))
        assertTrue("IOSiX ELD", "fleet-iosix" in ids(eld))
        assertTrue("IOSiX ELD hex", "fleet-iosix" in ids(eldHex))
        assertFalse("IOSiX alone", "fleet-iosix" in ids(eldBare))
        assertFalse("IOSiX service", "fleet-iosix" in ids(eldUuid))
        assertTrue("ROVE R2-PRO", "fleet-rove" in ids(rovePro))
        assertTrue("ROVE dual", "fleet-rove" in ids(roveDual))
        assertTrue("ROVE 4K", "fleet-rove" in ids(rove4k))
        assertTrue("FREECOM", "fleet-cardo" in ids(freecom))
        assertTrue("Cardo", "fleet-cardo" in ids(cardoName))
        assertFalse("Cardboard", "fleet-cardo" in ids(cardboard))
        assertFalse("Cardo service and company", "fleet-cardo" in ids(cardoUuid))
        assertTrue("Mazda", "fleet-mazda" in ids(mazdaHit))
        assertTrue("Gree name", "fleet-gree" in ids(greeHit))
        assertFalse("Realtek company", "fleet-gree" in ids(realtek))
        assertTrue("TOZO name", "fleet-tozo" in ids(tozoHit))
        assertFalse("TOZO company", "fleet-tozo" in ids(tozoCo))
        assertTrue("iRobot company", "fleet-irobot" in ids(roomba))
        assertFalse("iRobot service", "fleet-irobot" in ids(roombaUuid))
        assertTrue("DIRECT-BMW", "fleet-bmw" in ids(bmwDirect))
        assertTrue("BMW_", "fleet-bmw" in ids(bmwUnder))
        assertTrue("GMC and four characters", "fleet-gm-hotspot" in ids(gmc))
        assertFalse("short GMC", "fleet-gm-hotspot" in ids(gmcShort))
        assertFalse("long GMC", "fleet-gm-hotspot" in ids(gmcLong))
        assertTrue("myGMC", "fleet-gm-hotspot" in ids(myGmc))
        assertTrue("MB Hotspot", "fleet-mbux" in ids(mb))
        assertTrue("MBUX", "fleet-mbux" in ids(mbux))
        assertTrue("MY ROGUE", "fleet-nissan" in ids(rogue))
        assertFalse("ROGUE alone", "fleet-nissan" in ids(rogueOnly))
        assertTrue("LaserJet", "fleet-hp" in ids(laser))
        assertTrue("OfficeJet", "fleet-hp" in ids(office))
        assertTrue("ENVY", "fleet-hp" in ids(envy))
        assertFalse("DIRECT Canon", "fleet-hp" in ids(canon))
        assertTrue("Business TV", "fleet-samsung-tv" in ids(business))
        assertTrue("Business TV needs no company id", business.manufacturerId == null)
        assertTrue("CARLINK_", "fleet-carlink" in ids(carUnder))
        assertTrue("CARLINK-", "fleet-carlink" in ids(carDash))
        assertFalse("CarLinkAP", "fleet-carlink" in ids(carAp))
        assertTrue("bare Hotspot stays unmatched", ids(bareHotspot).isEmpty())
        assertTrue(
            DeviceExplain.guess(phillips, listOf("Phillips Connect")).headline.contains("Phillips Connect"),
        )
        assertTrue(DeviceExplain.guess(cobraHit, listOf("Cobra")).headline.contains("Cobra"))
        assertTrue(DeviceExplain.guess(roomba, listOf("iRobot")).headline.contains("iRobot"))
    }

    @Test
    fun catalog114AddsGlassesMeshCrossfireAndOptics() {
        val stock = DefaultCatalog.fleets()
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val frame = stock.single { it.id == "fleet-brilliant-frame" }
        val mentra = stock.single { it.id == "fleet-mentra-live" }
        val even = stock.single { it.id == "fleet-even-g1" }
        val rnode = stock.single { it.id == "fleet-rnode" }
        val tbs = stock.single { it.id == "fleet-tbs-crossfire" }
        val hik = stock.single { it.id == "fleet-hikmicro-optics" }
        val pulsar = stock.single { it.id == "fleet-pulsar-optics" }
        assertEquals(
            listOf("7A230001-5475-A6A4-654C-8431F6AD49C4"),
            frame.rules.map { it.text },
        )
        assertTrue(frame.attentionNote.isNotBlank())
        assertTrue("fleet-brilliant-frame" in watched)
        assertEquals(SignatureClass.GLASSES, mentra.kind)
        assertTrue(mentra.attentionNote.isNotBlank())
        assertTrue("fleet-mentra-live" in watched)
        assertTrue(even.rules.any { it.text == "Even G2_*" })
        assertFalse(even.rules.any { it.companyId == 0x4552 })
        assertEquals(SignatureClass.MESH, rnode.kind)
        assertTrue(rnode.attentionNote.isBlank())
        assertFalse("fleet-rnode" in watched)
        assertEquals(SignatureClass.DRONE, tbs.kind)
        assertTrue(tbs.attentionNote.isBlank())
        assertTrue("fleet-tbs-crossfire" in watched)
        assertEquals(SignatureClass.CAMERA, hik.kind)
        assertEquals(SignatureClass.CAMERA, pulsar.kind)
        assertEquals(17, pulsar.rules.size)
        assertFalse("fleet-hikmicro-optics" in watched)
        assertFalse("fleet-pulsar-optics" in watched)
        assertFalse(pulsar.rules.any { it.text.startsWith("Trail_") || it.text.startsWith("PROTON_") })
        assertEquals(listOf("fleet-steiner-lrf"), stock.filter { it.kind == SignatureClass.MILITARY }.map { it.id })

        val frameUuid = ble(
            name = "Frame 3C",
            serviceUuids = listOf("7a230001-5475-a6a4-654c-8431f6ad49c4"),
        ).copy(key = "BLE:fr", mac = "AA:BB:CC:14:01:01")
        val oldUuid = ble(
            name = "Brilliant Frame",
            serviceUuids = listOf("7A230001-5475-A6A4-654C-576174636800"),
        ).copy(key = "BLE:old", mac = "AA:BB:CC:14:01:02")
        val frameName = ble(name = "Frame 3C").copy(key = "BLE:fn", mac = "AA:BB:CC:14:01:03")
        val halo = ble(
            name = "Halo A1",
            serviceUuids = listOf("7A230001-5475-A6A4-654C-8431F6AD49C4"),
        ).copy(key = "BLE:halo", mac = "AA:BB:CC:14:01:04")
        val mentraName = ble(name = "Mentra_Live_01A4").copy(key = "BLE:ml", mac = "AA:BB:CC:14:01:05")
        val mentraUpper = ble(name = "MENTRA_LIVE_BLE").copy(key = "BLE:mu", mac = "AA:BB:CC:14:01:06")
        val mentraLower = ble(name = "mentra_live").copy(key = "BLE:mlo", mac = "AA:BB:CC:14:01:07")
        val xy = ble(name = "XyBLE_K900").copy(key = "BLE:xy", mac = "AA:BB:CC:14:01:08")
        val xyShort = ble(name = "Xy_A").copy(key = "BLE:xya", mac = "AA:BB:CC:14:01:09")
        val mentraWifi = wifi("AA:BB:CC:14:01:0A", "Mentra_Live_01A4")
        val g2 = ble(name = "Even G2_32_L_123456", manufacturerId = 0x4552)
            .copy(key = "BLE:g2", mac = "AA:BB:CC:14:01:0B")
        val g2Only = ble(name = "", manufacturerId = 0x4552)
            .copy(key = "BLE:er", mac = "AA:BB:CC:14:01:0C")
        val rnodeBle = ble(name = "RNode 3FA2").copy(key = "BLE:rn", mac = "AA:BB:CC:14:01:0D")
        val rnodeWifi = wifi("AA:BB:CC:14:01:0E", "rnode 3fa2")
        val rnodeShort = ble(name = "RNode 3FA").copy(key = "BLE:rns", mac = "AA:BB:CC:14:01:0F")
        val rnodeLong = ble(name = "RNode 3FA2X").copy(key = "BLE:rnl", mac = "AA:BB:CC:14:01:10")
        val tbsHit = wifi("AA:BB:CC:14:01:11", "TBS_XF_AP_3A2F1C")
        val tbsBle = ble(name = "TBS_XF_AP_3A2F1C").copy(key = "BLE:tbs", mac = "AA:BB:CC:14:01:12")
        val tbsShort = wifi("AA:BB:CC:14:01:13", "TBS_XF")
        val tbsMid = wifi("AA:BB:CC:14:01:14", "My TBS_XF_AP_1")
        val hikHit = wifi("AA:BB:CC:14:01:15", "HIKMICRO_FA1234567")
        val hikBare = wifi("AA:BB:CC:14:01:16", "HIKMICRO")
        val hikMine = wifi("AA:BB:CC:14:01:17", "MyHIKMICRO_1")
        val hikBle = ble(name = "HIKMICRO_FA1234567").copy(key = "BLE:hik", mac = "AA:BB:CC:14:01:18")
        val thermion2 = wifi("AA:BB:CC:14:01:19", "Thermion2_1234")
        val thermion = wifi("AA:BB:CC:14:01:1A", "Thermion_1234")
        val axion = wifi("AA:BB:CC:14:01:1B", "AXION2_1234")
        val helionLong = wifi("AA:BB:CC:14:01:1C", "Helion2_12345")
        val oryx = wifi("AA:BB:CC:14:01:1D", "Oryx_serial")
        val trail = wifi("AA:BB:CC:14:01:1E", "Trail_1234")
        val forward = wifi("AA:BB:CC:14:01:1F", "Forward F_12AB")
        val hits = SignatureEngine().match(
            listOf(
                frameUuid, oldUuid, frameName, halo, mentraName, mentraUpper, mentraLower, xy, xyShort,
                mentraWifi, g2, g2Only, rnodeBle, rnodeWifi, rnodeShort, rnodeLong, tbsHit, tbsBle, tbsShort,
                tbsMid, hikHit, hikBare, hikMine, hikBle, thermion2, thermion, axion, helionLong, oryx, trail,
                forward,
            ),
            stock,
        )
        fun ids(sighting: Sighting) = hits.getValue(sighting.key)
        assertTrue("Frame UUID", "fleet-brilliant-frame" in ids(frameUuid))
        assertFalse("old Frame UUID", "fleet-brilliant-frame" in ids(oldUuid))
        assertFalse("Frame name alone", "fleet-brilliant-frame" in ids(frameName))
        assertTrue("Halo UUID", "fleet-brilliant-frame" in ids(halo))
        assertTrue("Mentra_Live", "fleet-mentra-live" in ids(mentraName))
        assertTrue("MENTRA_LIVE_BLE", "fleet-mentra-live" in ids(mentraUpper))
        assertTrue("mentra_live", "fleet-mentra-live" in ids(mentraLower))
        assertTrue("XyBLE_", "fleet-mentra-live" in ids(xy))
        assertFalse("Xy_A", "fleet-mentra-live" in ids(xyShort))
        assertFalse("Mentra Wi-Fi", "fleet-mentra-live" in ids(mentraWifi))
        assertTrue("Even G2 name", "fleet-even-g1" in ids(g2))
        assertFalse("company 0x4552", "fleet-even-g1" in ids(g2Only))
        assertTrue("RNode BLE", "fleet-rnode" in ids(rnodeBle))
        assertTrue("RNode Wi-Fi", "fleet-rnode" in ids(rnodeWifi))
        assertFalse("short RNode", "fleet-rnode" in ids(rnodeShort))
        assertFalse("long RNode", "fleet-rnode" in ids(rnodeLong))
        assertTrue("Crossfire", "fleet-tbs-crossfire" in ids(tbsHit))
        assertFalse("Crossfire BLE", "fleet-tbs-crossfire" in ids(tbsBle))
        assertFalse("TBS_XF", "fleet-tbs-crossfire" in ids(tbsShort))
        assertFalse("TBS in the middle", "fleet-tbs-crossfire" in ids(tbsMid))
        assertTrue("HIKMICRO", "fleet-hikmicro-optics" in ids(hikHit))
        assertFalse("HIKMICRO is not Hikvision", "fleet-hikvision" in ids(hikHit))
        assertFalse("bare HIKMICRO", "fleet-hikmicro-optics" in ids(hikBare))
        assertFalse("MyHIKMICRO", "fleet-hikmicro-optics" in ids(hikMine))
        assertFalse("HIKMICRO BLE", "fleet-hikmicro-optics" in ids(hikBle))
        assertTrue("Thermion2", "fleet-pulsar-optics" in ids(thermion2))
        assertTrue("Thermion", "fleet-pulsar-optics" in ids(thermion))
        assertTrue("AXION2", "fleet-pulsar-optics" in ids(axion))
        assertFalse("Helion2 five digits", "fleet-pulsar-optics" in ids(helionLong))
        assertTrue("Oryx", "fleet-pulsar-optics" in ids(oryx))
        assertFalse("Trail", "fleet-pulsar-optics" in ids(trail))
        assertTrue("Forward F", "fleet-pulsar-optics" in ids(forward))

        val frameHint = DeviceExplain.guess(frameUuid, listOf(frame.name))
        assertTrue(frameHint.headline.contains("Brilliant Labs Frame"))
        val haloHint = DeviceExplain.guess(halo, listOf(frame.name))
        assertTrue(haloHint.headline.contains("Brilliant Labs Halo"))
        val bareFrame = DeviceExplain.guess(frameName, emptyList())
        assertFalse(bareFrame.headline.contains("Brilliant"))
        val g2Hint = DeviceExplain.guess(g2, listOf(even.name))
        assertTrue(g2Hint.headline.contains("Even Realities G2 glasses"))
        val g2Alone = DeviceExplain.guess(g2, emptyList())
        assertFalse(g2Alone.headline.contains("Even Realities G2"))
    }

    @Test
    fun catalog114AddsSteinerBurrisThermalNames() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-steiner-burris-thermal" }
        assertEquals(SignatureClass.CAMERA, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertFalse(
            "fleet-steiner-burris-thermal" in
                DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId },
        )
        assertEquals(
            listOf(
                "STEINER Thermal Handheld*",
                "Nighthunter-*",
                "Nighthunter C35*",
                "Burris_BTH*",
            ),
            row.rules.map { it.text },
        )
        val handheld = wifi("AA:BB:CC:14:02:01", "STEINER Thermal Handheld-1A2B3C")
        val h35 = wifi("AA:BB:CC:14:02:02", "Nighthunter-H35-0042")
        val s35 = wifi("AA:BB:CC:14:02:03", "Nighthunter-S35X")
        val c35 = wifi("AA:BB:CC:14:02:04", "Nighthunter C35 12")
        val burris = wifi("AA:BB:CC:14:02:05", "Burris_BTH_9F21")
        val shortBth = wifi("AA:BB:CC:14:02:06", "BTH-A1B2")
        val shortBts = wifi("AA:BB:CC:14:02:07", "BTS-0001")
        val shortBtc = wifi("AA:BB:CC:14:02:08", "BTC-ZZ99")
        val noDash = wifi("AA:BB:CC:14:02:09", "BTHA1B2")
        val mid = wifi("AA:BB:CC:14:02:0A", "XBTS-0001")
        val bleName = ble(name = "STEINER Thermal Handheld-1")
            .copy(key = "BLE:st", mac = "AA:BB:CC:14:02:0B")
        val hik = wifi("AA:BB:CC:14:02:0C", "HIKMICRO_123")
        val thermion = wifi("AA:BB:CC:14:02:0D", "Thermion2_1234")
        val hits = SignatureEngine().match(
            listOf(handheld, h35, s35, c35, burris, shortBth, shortBts, shortBtc, noDash, mid, bleName, hik, thermion),
            stock,
        )
        fun ids(sighting: Sighting) = hits.getValue(sighting.key)
        assertTrue("handheld", "fleet-steiner-burris-thermal" in ids(handheld))
        assertTrue("H35", "fleet-steiner-burris-thermal" in ids(h35))
        assertTrue("S35", "fleet-steiner-burris-thermal" in ids(s35))
        assertTrue("C35", "fleet-steiner-burris-thermal" in ids(c35))
        assertTrue("Burris_BTH", "fleet-steiner-burris-thermal" in ids(burris))
        assertFalse("short BTH", "fleet-steiner-burris-thermal" in ids(shortBth))
        assertFalse("short BTS", "fleet-steiner-burris-thermal" in ids(shortBts))
        assertFalse("short BTC", "fleet-steiner-burris-thermal" in ids(shortBtc))
        assertFalse("no dash", "fleet-steiner-burris-thermal" in ids(noDash))
        assertFalse("in the middle", "fleet-steiner-burris-thermal" in ids(mid))
        assertFalse("BLE name", "fleet-steiner-burris-thermal" in ids(bleName))
        assertFalse("HIKMICRO", "fleet-steiner-burris-thermal" in ids(hik))
        assertTrue("HIKMICRO stays on its row", "fleet-hikmicro-optics" in ids(hik))
        assertFalse("Thermion", "fleet-steiner-burris-thermal" in ids(thermion))
        assertTrue("Thermion stays on Pulsar", "fleet-pulsar-optics" in ids(thermion))
    }

    @Test
    fun catalog114AddsSteinerM830LrfAsMilitary() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-steiner-lrf" }
        assertEquals(SignatureClass.MILITARY, row.kind)
        assertEquals(7, row.colorIndex)
        assertTrue(row.attentionNote.isNotBlank())
        assertFalse(row.rules.any { it.companyId == 0x04CA || it.text.startsWith("Dongle") })
        assertEquals(
            listOf("watch-fleet-steiner-lrf"),
            DefaultCatalog.defaultWatchlist().filter { it.fleetId == row.id }.map { it.id },
        )
        val lrfX = ble(name = "LRF X 1234567").copy(key = "BLE:l1", mac = "AA:BB:CC:14:03:01")
        val steinerX = ble(name = "Steiner LRF X1234567").copy(key = "BLE:l2", mac = "AA:BB:CC:14:03:02")
        val lrf1535 = ble(name = "LRF1535 004711").copy(key = "BLE:l3", mac = "AA:BB:CC:14:03:03")
        val steiner1535 = ble(name = "Steiner LRF1535").copy(key = "BLE:l4", mac = "AA:BB:CC:14:03:04")
        val lower = ble(name = "lrf x 12").copy(key = "BLE:l5", mac = "AA:BB:CC:14:03:05")
        val dongle = ble(name = "Dongle 01").copy(key = "BLE:l6", mac = "AA:BB:CC:14:03:06")
        val noSpace = ble(name = "LRFX").copy(key = "BLE:l7", mac = "AA:BB:CC:14:03:07")
        val mine = ble(name = "MyLRF X").copy(key = "BLE:l8", mac = "AA:BB:CC:14:03:08")
        val accolade = wifi("AA:BB:CC:14:03:09", "Accolade 2 LRF_1234")
        val wifiName = wifi("AA:BB:CC:14:03:0A", "LRF X 1234567")
        val hits = SignatureEngine().match(
            listOf(lrfX, steinerX, lrf1535, steiner1535, lower, dongle, noSpace, mine, accolade, wifiName),
            stock,
        )
        fun ids(sighting: Sighting) = hits.getValue(sighting.key)
        assertTrue("LRF X", "fleet-steiner-lrf" in ids(lrfX))
        assertTrue("Steiner LRF X", "fleet-steiner-lrf" in ids(steinerX))
        assertTrue("LRF1535", "fleet-steiner-lrf" in ids(lrf1535))
        assertTrue("Steiner LRF1535", "fleet-steiner-lrf" in ids(steiner1535))
        assertTrue("lowercase", "fleet-steiner-lrf" in ids(lower))
        assertFalse("Dongle", "fleet-steiner-lrf" in ids(dongle))
        assertFalse("LRFX", "fleet-steiner-lrf" in ids(noSpace))
        assertFalse("MyLRF X", "fleet-steiner-lrf" in ids(mine))
        assertFalse("Accolade", "fleet-steiner-lrf" in ids(accolade))
        assertTrue("Accolade stays on Pulsar", "fleet-pulsar-optics" in ids(accolade))
        assertFalse("Wi-Fi name", "fleet-steiner-lrf" in ids(wifiName))
        assertFalse("thermal row", "fleet-steiner-burris-thermal" in ids(lrfX))
    }

    @Test
    fun catalog114AddsElkLedStrip() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-elk-led" }
        assertEquals("ELK LED strip", row.name)
        assertEquals(SignatureClass.HOME, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertFalse("fleet-elk-led" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertEquals(listOf("ELK-BLEDO*", "ELK-BLEDDM*"), row.rules.map { it.text })
        assertTrue(row.rules.all { it.kind == RuleKind.NAME_GLOB && it.radio == RadioKind.BLE })
        val dob = ble(name = "ELK-BLEDOB").copy(key = "BLE:e1", mac = "AA:BB:CC:14:04:01")
        val dom = ble(name = "ELK-BLEDOM").copy(key = "BLE:e2", mac = "AA:BB:CC:14:04:02")
        val suffix = ble(name = "ELK-BLEDOM0B").copy(key = "BLE:e3", mac = "AA:BB:CC:14:04:03")
        val lower = ble(name = "elk-bledob").copy(key = "BLE:e4", mac = "AA:BB:CC:14:04:04")
        val short = ble(name = "ELK-BLE").copy(key = "BLE:e5", mac = "AA:BB:CC:14:04:05")
        val bulb = ble(name = "ELK-BULB").copy(key = "BLE:e6", mac = "AA:BB:CC:14:04:06")
        val melk = ble(name = "MELK-1234").copy(key = "BLE:e7", mac = "AA:BB:CC:14:04:07")
        val hid = ble(name = "", serviceUuids = listOf("1812", "180F"), manufacturerId = 12849)
            .copy(key = "BLE:e8", mac = "AA:BB:CC:14:04:08")
        val wifiName = wifi("AA:BB:CC:14:04:09", "ELK-BLEDOB")
        val hits = SignatureEngine().match(
            listOf(dob, dom, suffix, lower, short, bulb, melk, hid, wifiName),
            stock,
        )
        fun ids(sighting: Sighting) = hits.getValue(sighting.key)
        assertTrue("ELK-BLEDOB", "fleet-elk-led" in ids(dob))
        assertTrue("ELK-BLEDOM", "fleet-elk-led" in ids(dom))
        assertTrue("ELK-BLEDOM0B", "fleet-elk-led" in ids(suffix))
        assertTrue("lowercase", "fleet-elk-led" in ids(lower))
        assertFalse("ELK-BLE", "fleet-elk-led" in ids(short))
        assertFalse("ELK-BULB", "fleet-elk-led" in ids(bulb))
        assertFalse("MELK name", "fleet-elk-led" in ids(melk))
        assertTrue("MELK stays on MELK", "fleet-melk" in ids(melk))
        assertFalse("HID and company field", "fleet-elk-led" in ids(hid))
        assertFalse("Wi-Fi name", "fleet-elk-led" in ids(wifiName))
    }

    @Test
    fun catalog100AddsExpressLrsXiaomiMiHomeAndEzviz() {
        val stock = DefaultCatalog.fleets()
        val elrs = stock.single { it.id == "fleet-elrs" }
        val xiaomi = stock.single { it.id == "fleet-xiaomi-mihome" }
        val ezviz = stock.single { it.id == "fleet-ezviz" }
        assertEquals(SignatureClass.DRONE, elrs.kind)
        assertEquals(SignatureClass.HOME, xiaomi.kind)
        assertEquals(SignatureClass.CAMERA, ezviz.kind)
        assertTrue(elrs.attentionNote.isBlank())
        assertTrue(xiaomi.attentionNote.isBlank())
        assertTrue(ezviz.attentionNote.isBlank())
        assertEquals(RadioKind.WIFI, elrs.rules.single().radio)
        assertEquals("ExpressLRS*", elrs.rules.single().text)
        assertEquals(RuleKind.SERVICE_UUID, xiaomi.rules.single().kind)
        assertEquals("FE95", xiaomi.rules.single().text)
        assertFalse(xiaomi.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertEquals(RadioKind.WIFI, ezviz.rules.single().radio)
        assertEquals("EZVIZ_*", ezviz.rules.single().text)
        assertFalse(ezviz.rules.any { it.kind == RuleKind.OUI })
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        assertTrue("ExpressLRS is bookmarked", "fleet-elrs" in watched)
        assertFalse("Xiaomi is not bookmarked", "fleet-xiaomi-mihome" in watched)
        assertFalse("EZVIZ is not bookmarked", "fleet-ezviz" in watched)

        val tx = wifi("02:00:00:00:10:01", "ExpressLRS TX")
        val rx = wifi("02:00:00:00:10:02", "ExpressLRS RX")
        val txPack = wifi("02:00:00:00:10:03", "ExpressLRS TX Backpack")
        val vrxPack = wifi("02:00:00:00:10:04", "ExpressLRS VRx Backpack")
        val aatPack = wifi("02:00:00:00:10:05", "ExpressLRS AAT Backpack")
        val lower = wifi("02:00:00:00:10:06", "expresslrs")
        val mine = wifi("02:00:00:00:10:07", "MyExpressLRS")
        val bleName = ble(name = "ExpressLRS TX").copy(key = "BLE:elrs", mac = "AA:BB:CC:DD:10:01")
        val ez = wifi("02:00:00:00:10:08", "EZVIZ_C123456")
        val ezLower = wifi("02:00:00:00:10:09", "ezviz_C654321")
        val ezBare = wifi("02:00:00:00:10:0A", "EZVIZ")
        val ezDash = wifi("02:00:00:00:10:0B", "EZVIZ-C123")
        val ezMid = wifi("02:00:00:00:10:0C", "my EZVIZ_1")
        val fe95 = ble(name = "", serviceUuids = listOf("FE95"))
            .copy(key = "BLE:fe95", mac = "AA:BB:CC:DD:10:02")
        val fe95Long = ble(name = "", serviceUuids = listOf("0000FE95-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:fe95l", mac = "AA:BB:CC:DD:10:03")
        val company = ble(name = "", manufacturerId = 0x038F, manufacturerDataHex = "0102")
            .copy(key = "BLE:mi", mac = "AA:BB:CC:DD:10:04")
        val djiMac = wifi("60:60:1F:99:88:77", "")
        val hits = SignatureEngine().match(
            listOf(
                tx, rx, txPack, vrxPack, aatPack, lower, mine, bleName,
                ez, ezLower, ezBare, ezDash, ezMid,
                fe95, fe95Long, company, djiMac,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("ExpressLRS TX", "fleet-elrs" in ids(tx))
        assertTrue("ExpressLRS RX", "fleet-elrs" in ids(rx))
        assertTrue("TX backpack", "fleet-elrs" in ids(txPack))
        assertTrue("VRx backpack", "fleet-elrs" in ids(vrxPack))
        assertTrue("AAT backpack", "fleet-elrs" in ids(aatPack))
        assertTrue("lowercase ExpressLRS", "fleet-elrs" in ids(lower))
        assertFalse("ExpressLRS in the middle", "fleet-elrs" in ids(mine))
        assertFalse("Bluetooth name", "fleet-elrs" in ids(bleName))
        assertTrue("EZVIZ setup name", "fleet-ezviz" in ids(ez))
        assertFalse("EZVIZ setup is not Hikvision", "fleet-hikvision" in ids(ez))
        assertTrue("lowercase EZVIZ_", "fleet-ezviz" in ids(ezLower))
        assertFalse("EZVIZ without the underscore", "fleet-ezviz" in ids(ezBare))
        assertFalse("EZVIZ with a dash", "fleet-ezviz" in ids(ezDash))
        assertFalse("EZVIZ_ in the middle", "fleet-ezviz" in ids(ezMid))
        assertTrue("FE95", "fleet-xiaomi-mihome" in ids(fe95))
        assertTrue("long-form FE95", "fleet-xiaomi-mihome" in ids(fe95Long))
        assertFalse("Xiaomi company id", "fleet-xiaomi-mihome" in ids(company))
        assertFalse("DJI address alone", "fleet-dji" in ids(djiMac))
        assertTrue(
            DeviceExplain.guess(tx, listOf("ExpressLRS")).headline
                .contains("an ExpressLRS radio in Wi-Fi setup"),
        )
        assertTrue(
            DeviceExplain.guess(fe95, listOf("Xiaomi Mi Home")).headline
                .contains("a Xiaomi Mi Home device"),
        )
        assertTrue(
            DeviceExplain.guess(ez, listOf("EZVIZ")).headline
                .contains("an EZVIZ camera on its setup network"),
        )
    }

    @Test
    fun catalog101KeepsInseegoAddressOffNovatelAndDropsTheHatchAddress() {
        val stock = DefaultCatalog.fleets()
        assertFalse(stock.any { it.id == "fleet-novatel" })
        val inseego = stock.single { it.id == "fleet-inseego" }
        assertTrue(inseego.attentionNote.isBlank())
        assertTrue(inseego.rules.any { it.kind == RuleKind.OUI && it.text.equals("28:80:A2", true) })
        val hatch = stock.single { it.id == "fleet-hatch" }
        assertFalse(hatch.rules.any { it.kind == RuleKind.OUI && it.text.equals("C8:FA:9C", true) })
        assertTrue(hatch.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0434 })
        assertFalse("fleet-novatel" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val address = wifi("28:80:A2:11:22:33", "")
        val hits = SignatureEngine().match(listOf(address), stock).getValue(address.key)
        assertTrue("Inseego", "fleet-inseego" in hits)
        assertFalse("Novatel", "fleet-novatel" in hits)
    }

    @Test
    fun catalog102AddsIcomId52ByItsBluetoothName() {
        val stock = DefaultCatalog.fleets()
        val icom = stock.single { it.id == "fleet-icom-id52" }
        assertEquals(SignatureClass.TWO_WAY, icom.kind)
        assertTrue(icom.attentionNote.isBlank())
        assertEquals(listOf("ICOM BT(ID-52)"), icom.rules.map { it.text })
        assertEquals(RadioKind.BLE, icom.rules.single().radio)
        assertFalse("fleet-icom-id52" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertEquals(listOf("fleet-steiner-lrf"), stock.filter { it.kind == SignatureClass.MILITARY }.map { it.id })
        assertEquals(17, stock.count { it.kind == SignatureClass.TWO_WAY })

        val named = ble(name = "ICOM BT(ID-52)").copy(key = "BLE:i1", mac = "AA:BB:CC:DD:11:01")
        val lower = ble(name = "icom bt(id-52)").copy(key = "BLE:i2", mac = "AA:BB:CC:DD:11:02")
        val edited = ble(name = "ICOM BT(ID-52)A").copy(key = "BLE:i3", mac = "AA:BB:CC:DD:11:03")
        val other = ble(name = "ICOM BT(ID-5200)").copy(key = "BLE:i4", mac = "AA:BB:CC:DD:11:04")
        val classic = ble(name = "ICOM BT(IC-705)").copy(key = "BLE:i5", mac = "AA:BB:CC:DD:11:05")
        val wifiName = wifi("02:00:00:00:11:06", "ICOM BT(ID-52)")
        val hits = SignatureEngine().match(listOf(named, lower, edited, other, classic, wifiName), stock)
        assertTrue("factory name", "fleet-icom-id52" in hits.getValue(named.key))
        assertTrue("lowercase", "fleet-icom-id52" in hits.getValue(lower.key))
        assertFalse("edited name", "fleet-icom-id52" in hits.getValue(edited.key))
        assertFalse("ID-5200", "fleet-icom-id52" in hits.getValue(other.key))
        assertFalse("IC-705", "fleet-icom-id52" in hits.getValue(classic.key))
        assertFalse("Wi-Fi name", "fleet-icom-id52" in hits.getValue(wifiName.key))
        assertTrue(
            DeviceExplain.guess(named, listOf("Icom ID-52")).headline
                .contains("an Icom ID-52 handheld"),
        )
    }

    @Test
    fun catalog103QuestNameBeatsMetaGlasses() {
        val stock = DefaultCatalog.fleets()
        val quest = stock.single { it.id == "fleet-meta-quest" }
        assertEquals(SignatureClass.WEARABLE, quest.kind)
        assertTrue(quest.attentionNote.isBlank())
        assertEquals(
            listOf("Quest", "Quest *", "Quest-*", "Meta Quest*"),
            quest.rules.map { it.text },
        )
        assertTrue(quest.rules.all { it.radio == RadioKind.BLE && it.kind == RuleKind.NAME_GLOB })
        assertFalse("fleet-meta-quest" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertTrue("fleet-meta-glasses" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val named = ble(
            name = "Quest 3S",
            manufacturerId = 0x058E,
            manufacturerDataHex = "01",
            serviceUuids = listOf("0000FEB8-0000-1000-8000-00805F9B34FB"),
        ).copy(key = "BLE:q1", mac = "46:2A:A1:00:00:01")
        val lower = ble(name = "quest 3s", manufacturerId = 0x058E)
            .copy(key = "BLE:q2", mac = "46:2A:A1:00:00:02")
        val metaName = ble(name = "Meta Quest 3", manufacturerId = 0x058E)
            .copy(key = "BLE:q3", mac = "46:2A:A1:00:00:03")
        val hyphen = ble(name = "Quest-3S", manufacturerId = 0x058E)
            .copy(key = "BLE:q4", mac = "46:2A:A1:00:00:04")
        val bare = ble(name = "Quest", manufacturerId = 0x058E)
            .copy(key = "BLE:q5", mac = "46:2A:A1:00:00:05")
        val question = ble(name = "Question", manufacturerId = 0x058E)
            .copy(key = "BLE:q6", mac = "46:2A:A1:00:00:06")
        val unnamed = ble(
            name = "",
            manufacturerId = 0x058E,
            serviceUuids = listOf("FEB8"),
        ).copy(key = "BLE:q7", mac = "46:2A:A1:00:00:07")
        val feb8Only = ble(name = "", serviceUuids = listOf("FEB8"))
            .copy(key = "BLE:q8", mac = "46:2A:A1:00:00:08")
        val ray = ble(name = "Ray-Ban Meta", manufacturerId = 0x058E)
            .copy(key = "BLE:q9", mac = "46:2A:A1:00:00:09")
        val wifiName = wifi("02:00:00:00:00:0A", "Quest 3S")
        val hits = SignatureEngine().match(
            listOf(named, lower, metaName, hyphen, bare, question, unnamed, feb8Only, ray, wifiName),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        listOf(named, lower, metaName, hyphen, bare).forEach { radio ->
            assertTrue(radio.name, "fleet-meta-quest" in ids(radio))
            assertFalse(radio.name, "fleet-meta-glasses" in ids(radio))
        }
        assertFalse("Question is not Quest", "fleet-meta-quest" in ids(question))
        assertTrue("Question still glasses by company id", "fleet-meta-glasses" in ids(question))
        assertFalse("company id alone", "fleet-meta-quest" in ids(unnamed))
        assertTrue("company id alone is glasses", "fleet-meta-glasses" in ids(unnamed))
        assertFalse("FEB8 alone is not Quest", "fleet-meta-quest" in ids(feb8Only))
        assertTrue("FEB8 alone is glasses", "fleet-meta-glasses" in ids(feb8Only))
        assertFalse("Ray-Ban", "fleet-meta-quest" in ids(ray))
        assertTrue("Ray-Ban stays glasses", "fleet-meta-glasses" in ids(ray))
        assertFalse("Wi-Fi name", "fleet-meta-quest" in ids(wifiName))
        assertTrue(
            DeviceExplain.guess(named, listOf("Meta Quest")).headline.contains("a Meta Quest headset"),
        )
    }

    @Test
    fun wirelessMicsMatchByTheirBluetoothNames() {
        val stock = DefaultCatalog.fleets()
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val rows = listOf(
            MicRow("fleet-icom-vs3", "ICOM BT-002", "an Icom VS-3 headset"),
            MicRow("fleet-yaesu-ssm-bt10", "SSM-BT10", "a Yaesu SSM-BT10 headset"),
            MicRow("fleet-yaesu-ssm-bt20", "SSM-BT20", "a Yaesu SSM-BT20 headset"),
            MicRow("fleet-kenwood-khs-55bt", "KHS-55BT", "a Kenwood KHS-55BT headset"),
            MicRow("fleet-kenwood-khs-56bt", "KHS-56BT*", "a Kenwood KHS-56BT headset"),
            MicRow("fleet-vgc-bhm-88", "BHM-88", "a VGC BHM-88 headset"),
        )
        val radios = mutableListOf<Sighting>()
        rows.forEachIndexed { index, row ->
            val fleet = stock.single { it.id == row.id }
            assertEquals(SignatureClass.TWO_WAY, fleet.kind)
            assertTrue(fleet.attentionNote.isBlank())
            assertEquals(listOf(row.pattern), fleet.rules.map { it.text })
            assertEquals(RadioKind.BLE, fleet.rules.single().radio)
            assertTrue(fleet.notes.contains("how the microphone works"))
            assertFalse(row.id in watched)
            val tail = "%02X".format(index + 1)
            val factory = row.pattern.removeSuffix("*")
            radios += ble(name = factory).copy(key = "BLE:m$tail", mac = "AA:BB:CC:DD:22:$tail")
            radios += wifi("02:00:00:00:33:$tail", factory)
        }
        val coded = ble(name = "KHS-56BT 1234").copy(key = "BLE:m56", mac = "AA:BB:CC:DD:22:56")
        val otherMic = ble(name = "SSM-BT20").copy(key = "BLE:m20", mac = "AA:BB:CC:DD:22:20")
        val edited = ble(name = "ICOM BT-002A").copy(key = "BLE:mEA", mac = "AA:BB:CC:DD:22:EA")
        val longer = ble(name = "SSM-BT100").copy(key = "BLE:m100", mac = "AA:BB:CC:DD:22:64")
        val hits = SignatureEngine().match(radios + coded + otherMic + edited + longer, stock)
        assertTrue("VS-3", "fleet-icom-vs3" in hits.getValue("BLE:m01"))
        assertFalse("VS-3 is not the ID-52", "fleet-icom-id52" in hits.getValue("BLE:m01"))
        assertFalse("VS-3 wifi", "fleet-icom-vs3" in hits.getValue("WIFI:02:00:00:00:33:01"))
        assertTrue("SSM-BT10", "fleet-yaesu-ssm-bt10" in hits.getValue("BLE:m02"))
        assertFalse("SSM-BT10 does not take SSM-BT20", "fleet-yaesu-ssm-bt10" in hits.getValue(otherMic.key))
        assertTrue("SSM-BT20", "fleet-yaesu-ssm-bt20" in hits.getValue(otherMic.key))
        assertFalse("SSM-BT100", "fleet-yaesu-ssm-bt10" in hits.getValue(longer.key))
        assertTrue("KHS-55BT", "fleet-kenwood-khs-55bt" in hits.getValue("BLE:m04"))
        assertFalse("KHS-55BT is not KHS-56BT", "fleet-kenwood-khs-56bt" in hits.getValue("BLE:m04"))
        assertTrue("KHS-56BT", "fleet-kenwood-khs-56bt" in hits.getValue("BLE:m05"))
        assertTrue("KHS-56BT code", "fleet-kenwood-khs-56bt" in hits.getValue(coded.key))
        assertFalse("KHS-55BT is not the coded KHS-56BT", "fleet-kenwood-khs-55bt" in hits.getValue(coded.key))
        assertTrue("BHM-88", "fleet-vgc-bhm-88" in hits.getValue("BLE:m06"))
        assertFalse("edited VS-3", "fleet-icom-vs3" in hits.getValue(edited.key))
        rows.forEach { row ->
            val fleet = stock.single { it.id == row.id }
            val heard = radios.first { it.kind == RadioKind.BLE && it.name.equals(row.pattern.removeSuffix("*"), true) }
            assertTrue(
                row.headline,
                DeviceExplain.guess(heard, listOf(fleet.name)).headline.contains(row.headline),
            )
        }
    }

    @Test
    fun benshiRadiosAndPttButtonsMatchExactBluetoothNames() {
        val stock = DefaultCatalog.fleets()
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val benshi = stock.single { it.id == "fleet-benshi-radio" }
        val ptt = stock.single { it.id == "fleet-ble-ptt-button" }
        assertEquals(SignatureClass.TWO_WAY, benshi.kind)
        assertEquals(SignatureClass.TWO_WAY, ptt.kind)
        assertTrue(benshi.attentionNote.isBlank())
        assertTrue(ptt.attentionNote.isBlank())
        assertFalse("fleet-benshi-radio" in watched)
        assertFalse("fleet-ble-ptt-button" in watched)
        assertEquals(
            listOf("UV-PRO", "UV-50PRO", "GA-5WB", "VR-N75", "VR-N76", "VR-N7500", "VR-N7600", "DB50-B"),
            benshi.rules.map { it.text },
        )
        assertEquals(listOf("PTT-Z", "PTT-AZ", "PTT-Z01"), ptt.rules.map { it.text })
        assertTrue(benshi.rules.all { it.radio == RadioKind.BLE && it.kind == RuleKind.NAME_GLOB })
        assertTrue(ptt.rules.all { it.radio == RadioKind.BLE && it.kind == RuleKind.NAME_GLOB })
        assertTrue(benshi.rules.none { it.kind == RuleKind.SERVICE_UUID || it.kind == RuleKind.MANUFACTURER_ID })
        assertTrue(ptt.rules.none { it.kind == RuleKind.SERVICE_UUID })

        val radios = mutableListOf<Sighting>()
        var n = 0
        fun add(name: String, kind: RadioKind = RadioKind.BLE): String {
            n += 1
            val key = "${kind.name}:q%02X".format(n)
            radios += ble(name = name).copy(
                key = key,
                kind = kind,
                mac = "AA:BB:CC:DD:44:%02X".format(n),
            )
            return key
        }
        val uvPro = add("UV-PRO")
        val uvProLower = add("uv-pro")
        val uv50 = add("UV-50PRO")
        val ga = add("GA-5WB")
        val vr75 = add("VR-N75")
        val vr76 = add("VR-N76")
        val vr7500 = add("VR-N7500")
        val vr7600 = add("VR-N7600")
        val db50 = add("DB50-B")
        val pttZ = add("PTT-Z")
        val pttAz = add("ptt-az")
        val pttZ01 = add("PTT-Z01")
        val wifiName = add("UV-PRO", RadioKind.WIFI)
        val missed = listOf("UV-P", "UV-PRO 2", "BTECH UV-50PRO", "VR-N750", "GMRS-PRO", "PTT-Z02", "XPTT-Z", "")
            .map { add(it) }
        val matched = SignatureEngine().match(radios, stock)
        listOf(uvPro, uvProLower, uv50, ga, vr75, vr76, vr7500, vr7600, db50).forEach { key ->
            assertTrue(key, "fleet-benshi-radio" in matched.getValue(key))
            assertFalse(key, "fleet-ble-ptt-button" in matched.getValue(key))
        }
        listOf(pttZ, pttAz, pttZ01).forEach { key ->
            assertTrue(key, "fleet-ble-ptt-button" in matched.getValue(key))
            assertFalse(key, "fleet-benshi-radio" in matched.getValue(key))
        }
        assertFalse("Wi-Fi name", "fleet-benshi-radio" in matched.getValue(wifiName))
        missed.forEach { key ->
            assertFalse(key, "fleet-benshi-radio" in matched.getValue(key))
            assertFalse(key, "fleet-ble-ptt-button" in matched.getValue(key))
        }
        assertTrue(
            DeviceExplain.guess(radios.first { it.key == uvPro }, listOf("Benshi radio")).headline
                .contains("a Benshi handheld or mobile radio"),
        )
        assertTrue(
            DeviceExplain.guess(radios.first { it.key == pttZ }, listOf("BLE PTT button")).headline
                .contains("a Bluetooth push-to-talk button"),
        )
    }

    @Test
    fun bleKissTncMatchesTheKissServiceUuid() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-ble-kiss-tnc" }
        assertEquals(SignatureClass.TWO_WAY, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertEquals(RuleKind.SERVICE_UUID, row.rules.single().kind)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertEquals("00000001-ba2a-46c9-ae49-01b0961f68bb", row.rules.single().text)
        assertFalse("fleet-ble-kiss-tnc" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val kiss = "00000001-ba2a-46c9-ae49-01b0961f68bb"
        val blank = ble(name = "", serviceUuids = listOf(kiss)).copy(key = "BLE:k1", mac = "AA:BB:CC:DD:55:01")
        val upper = ble(name = "", serviceUuids = listOf(kiss.uppercase())).copy(key = "BLE:k2", mac = "AA:BB:CC:DD:55:02")
        val benshi = ble(name = "UV-PRO", serviceUuids = listOf(kiss)).copy(key = "BLE:k3", mac = "AA:BB:CC:DD:55:03")
        val tx = ble(name = "", serviceUuids = listOf("00000002-ba2a-46c9-ae49-01b0961f68bb"))
            .copy(key = "BLE:k4", mac = "AA:BB:CC:DD:55:04")
        val nordic = ble(name = "", serviceUuids = listOf("6e400001-b5a3-f393-e0a9-e50e24dcca9e"))
            .copy(key = "BLE:k5", mac = "AA:BB:CC:DD:55:05")
        val ffe0 = ble(name = "", serviceUuids = listOf("FFE0")).copy(key = "BLE:k6", mac = "AA:BB:CC:DD:55:06")
        val named = ble(name = "TNC4").copy(key = "BLE:k7", mac = "AA:BB:CC:DD:55:07")
        val wifiKiss = wifi("02:00:00:00:22:01").copy(serviceUuids = listOf(kiss))
        val hits = SignatureEngine().match(
            listOf(blank, upper, benshi, tx, nordic, ffe0, named, wifiKiss),
            stock,
        )
        assertTrue("blank", "fleet-ble-kiss-tnc" in hits.getValue(blank.key))
        assertTrue("upper case", "fleet-ble-kiss-tnc" in hits.getValue(upper.key))
        assertTrue("UV-PRO keeps KISS", "fleet-ble-kiss-tnc" in hits.getValue(benshi.key))
        assertTrue("UV-PRO keeps Benshi", "fleet-benshi-radio" in hits.getValue(benshi.key))
        assertFalse("TX characteristic", "fleet-ble-kiss-tnc" in hits.getValue(tx.key))
        assertFalse("Nordic UART", "fleet-ble-kiss-tnc" in hits.getValue(nordic.key))
        assertFalse("FFE0", "fleet-ble-kiss-tnc" in hits.getValue(ffe0.key))
        assertFalse("name TNC4", "fleet-ble-kiss-tnc" in hits.getValue(named.key))
        assertFalse("Wi-Fi", "fleet-ble-kiss-tnc" in hits.getValue(wifiKiss.key))
        assertTrue(
            DeviceExplain.guess(blank, listOf("BLE KISS TNC")).headline
                .contains("a Bluetooth packet-radio modem (KISS TNC)"),
        )
    }

    @Test
    fun icomIc705Id5200AndUt137MatchFactoryNames() {
        val stock = DefaultCatalog.fleets()
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val ic705 = stock.single { it.id == "fleet-icom-ic705" }
        val id5200 = stock.single { it.id == "fleet-icom-id5200" }
        val ut137 = stock.single { it.id == "fleet-icom-ut137" }
        listOf(ic705, id5200, ut137).forEach { row ->
            assertEquals(SignatureClass.TWO_WAY, row.kind)
            assertTrue(row.attentionNote.isBlank())
            assertTrue(row.matchAny)
            assertTrue(row.rules.all { it.kind == RuleKind.NAME_GLOB && it.radio != null })
            assertTrue(
                row.rules.none {
                    it.kind == RuleKind.RADIO_KIND ||
                        it.kind == RuleKind.SERVICE_UUID ||
                        it.kind == RuleKind.MANUFACTURER_ID ||
                        it.kind == RuleKind.MANUFACTURER_DATA ||
                        it.kind == RuleKind.OUI
                },
            )
            assertFalse(row.id in watched)
        }
        assertEquals(listOf("ICOM BT(IC-705)", "IC-705"), ic705.rules.map { it.text })
        assertEquals(listOf(RadioKind.BLE, RadioKind.WIFI), ic705.rules.map { it.radio })
        assertEquals(listOf("ICOM BT(ID-5200)"), id5200.rules.map { it.text })
        assertEquals(RadioKind.BLE, id5200.rules.single().radio)
        assertEquals(listOf("ICOM BT-003"), ut137.rules.map { it.text })
        assertEquals(RadioKind.BLE, ut137.rules.single().radio)

        val ble705 = ble(name = "ICOM BT(IC-705)").copy(key = "BLE:c1", mac = "AA:BB:CC:DD:66:01")
        val ble705Lower = ble(name = "icom bt(ic-705)").copy(key = "BLE:c2", mac = "AA:BB:CC:DD:66:02")
        val wifi705 = wifi("02:00:00:00:66:03", "IC-705")
        val wifi705Lower = wifi("02:00:00:00:66:04", "ic-705")
        val bleBare = ble(name = "IC-705").copy(key = "BLE:c5", mac = "AA:BB:CC:DD:66:05")
        val wifiBleName = wifi("02:00:00:00:66:06", "ICOM BT(IC-705)")
        val wifi7050 = wifi("02:00:00:00:66:07", "IC-7050")
        val wifiHome = wifi("02:00:00:00:66:08", "IC-705-Home")
        val ble5200 = ble(name = "ICOM BT(ID-5200)").copy(key = "BLE:c9", mac = "AA:BB:CC:DD:66:09")
        val ble52 = ble(name = "ICOM BT(ID-52)").copy(key = "BLE:cA", mac = "AA:BB:CC:DD:66:0A")
        val ble003 = ble(name = "ICOM BT-003").copy(key = "BLE:cB", mac = "AA:BB:CC:DD:66:0B")
        val ble003Edited = ble(name = "ICOM BT-003 A").copy(key = "BLE:cC", mac = "AA:BB:CC:DD:66:0C")
        val ble002 = ble(name = "ICOM BT-002").copy(key = "BLE:cD", mac = "AA:BB:CC:DD:66:0D")
        val hits = SignatureEngine().match(
            listOf(
                ble705, ble705Lower, wifi705, wifi705Lower, bleBare, wifiBleName, wifi7050, wifiHome,
                ble5200, ble52, ble003, ble003Edited, ble002,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("IC-705 BLE", "fleet-icom-ic705" in ids(ble705))
        assertFalse("IC-705 BLE is not ID-52", "fleet-icom-id52" in ids(ble705))
        assertFalse("IC-705 BLE is not ID-5200", "fleet-icom-id5200" in ids(ble705))
        assertTrue("IC-705 lower", "fleet-icom-ic705" in ids(ble705Lower))
        assertTrue("IC-705 Wi-Fi", "fleet-icom-ic705" in ids(wifi705))
        assertTrue("ic-705 Wi-Fi", "fleet-icom-ic705" in ids(wifi705Lower))
        assertFalse("BLE name IC-705", "fleet-icom-ic705" in ids(bleBare))
        assertFalse("Wi-Fi Bluetooth name", "fleet-icom-ic705" in ids(wifiBleName))
        assertFalse("IC-7050", "fleet-icom-ic705" in ids(wifi7050))
        assertFalse("IC-705-Home", "fleet-icom-ic705" in ids(wifiHome))
        assertTrue("ID-5200", "fleet-icom-id5200" in ids(ble5200))
        assertFalse("ID-5200 is not ID-52", "fleet-icom-id52" in ids(ble5200))
        assertTrue("ID-52", "fleet-icom-id52" in ids(ble52))
        assertFalse("ID-52 is not ID-5200", "fleet-icom-id5200" in ids(ble52))
        assertTrue("UT-137", "fleet-icom-ut137" in ids(ble003))
        assertFalse("edited UT-137", "fleet-icom-ut137" in ids(ble003Edited))
        assertTrue("VS-3", "fleet-icom-vs3" in ids(ble002))
        assertFalse("VS-3 is not UT-137", "fleet-icom-ut137" in ids(ble002))
        assertTrue(
            DeviceExplain.guess(ble705, listOf("Icom IC-705")).headline
                .contains("an Icom IC-705 portable transceiver"),
        )
        assertTrue(
            DeviceExplain.guess(ble5200, listOf("Icom ID-5200")).headline
                .contains("an Icom ID-5200 mobile radio"),
        )
        assertTrue(
            DeviceExplain.guess(ble003, listOf("Icom UT-137")).headline
                .contains("an Icom ID-4100 mobile radio's UT-137 Bluetooth unit"),
        )
    }

    @Test
    fun codaPttButtonMatchesItsAdvertisedService() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-coda-ptt-button" }
        assertEquals(SignatureClass.TWO_WAY, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertEquals(RuleKind.SERVICE_UUID, row.rules.single().kind)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertEquals("2320ae58-8394-4652-95f7-0a872ac0958f", row.rules.single().text)
        assertFalse("fleet-coda-ptt-button" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val uuid = "2320AE58-8394-4652-95F7-0A872AC0958F"
        val blank = ble(name = "", serviceUuids = listOf(uuid)).copy(key = "BLE:p1", mac = "AA:BB:CC:DD:77:01")
        val named = ble(name = "Blu-PTT", serviceUuids = listOf(uuid.lowercase()))
            .copy(key = "BLE:p2", mac = "AA:BB:CC:DD:77:02")
        val notify = ble(name = "", serviceUuids = listOf("89A8591D-BB19-485B-9F59-58492BC33E24"))
            .copy(key = "BLE:p3", mac = "AA:BB:CC:DD:77:03")
        val coda = ble(name = "CODA").copy(key = "BLE:p4", mac = "AA:BB:CC:DD:77:04")
        val pttZ = ble(name = "PTT-Z").copy(key = "BLE:p5", mac = "AA:BB:CC:DD:77:05")
        val ffe0 = ble(name = "", serviceUuids = listOf("FFE0")).copy(key = "BLE:p6", mac = "AA:BB:CC:DD:77:06")
        val wifiCoda = wifi("02:00:00:00:33:01").copy(serviceUuids = listOf(uuid))
        val hits = SignatureEngine().match(listOf(blank, named, notify, coda, pttZ, ffe0, wifiCoda), stock)
        assertTrue("blank", "fleet-coda-ptt-button" in hits.getValue(blank.key))
        assertTrue("named", "fleet-coda-ptt-button" in hits.getValue(named.key))
        assertFalse("notify service", "fleet-coda-ptt-button" in hits.getValue(notify.key))
        assertFalse("name CODA", "fleet-coda-ptt-button" in hits.getValue(coda.key))
        assertTrue("PTT-Z", "fleet-ble-ptt-button" in hits.getValue(pttZ.key))
        assertFalse("PTT-Z is not Blu-PTT", "fleet-coda-ptt-button" in hits.getValue(pttZ.key))
        assertFalse("FFE0", "fleet-coda-ptt-button" in hits.getValue(ffe0.key))
        assertFalse("Wi-Fi", "fleet-coda-ptt-button" in hits.getValue(wifiCoda.key))
        assertTrue(
            DeviceExplain.guess(blank, listOf("Blu-PTT button")).headline
                .contains("a Blu-PTT push-to-talk button"),
        )
    }

    @Test
    fun tidradioTdH9MatchesItsNamePrefix() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-tidradio-td-h9" }
        assertEquals(SignatureClass.TWO_WAY, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertEquals(RuleKind.NAME_GLOB, row.rules.single().kind)
        assertEquals("TD-H9*", row.rules.single().text)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertFalse("fleet-tidradio-td-h9" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val coded = ble(name = "TD-H9-0536").copy(key = "BLE:t1", mac = "AA:BB:CC:DD:88:01")
        val lower = ble(name = "td-h9-0536").copy(key = "BLE:t2", mac = "AA:BB:CC:DD:88:02")
        val bare = ble(name = "TD-H9").copy(key = "BLE:t3", mac = "AA:BB:CC:DD:88:03")
        val h8 = ble(name = "TD-H8").copy(key = "BLE:t4", mac = "AA:BB:CC:DD:88:04")
        val h3 = ble(name = "TD-H3").copy(key = "BLE:t5", mac = "AA:BB:CC:DD:88:05")
        val prefixed = ble(name = "XTD-H9").copy(key = "BLE:t6", mac = "AA:BB:CC:DD:88:06")
        val ff00 = ble(name = "", serviceUuids = listOf("FF00")).copy(key = "BLE:t7", mac = "AA:BB:CC:DD:88:07")
        val wifiName = wifi("02:00:00:00:88:08", "TD-H9-0536")
        val hits = SignatureEngine().match(listOf(coded, lower, bare, h8, h3, prefixed, ff00, wifiName), stock)
        assertTrue("TD-H9-0536", "fleet-tidradio-td-h9" in hits.getValue(coded.key))
        assertTrue("lower", "fleet-tidradio-td-h9" in hits.getValue(lower.key))
        assertTrue("bare", "fleet-tidradio-td-h9" in hits.getValue(bare.key))
        assertFalse("TD-H8", "fleet-tidradio-td-h9" in hits.getValue(h8.key))
        assertFalse("TD-H3", "fleet-tidradio-td-h9" in hits.getValue(h3.key))
        assertFalse("XTD-H9", "fleet-tidradio-td-h9" in hits.getValue(prefixed.key))
        assertFalse("FF00", "fleet-tidradio-td-h9" in hits.getValue(ff00.key))
        assertFalse("Wi-Fi", "fleet-tidradio-td-h9" in hits.getValue(wifiName.key))
        assertTrue(
            DeviceExplain.guess(coded, listOf("TIDRADIO TD-H9")).headline
                .contains("a TIDRADIO TD-H9 handheld radio"),
        )
    }

    @Test
    fun ainaSmartButtonMatchesAsbPlusSixCharacters() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-aina-smart-button" }
        assertEquals(SignatureClass.TWO_WAY, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertEquals(RuleKind.NAME_GLOB, row.rules.single().kind)
        assertEquals("ASB??????", row.rules.single().text)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertFalse("fleet-aina-smart-button" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val sample = ble(name = "ASB99C2F0").copy(key = "BLE:a1", mac = "AA:BB:CC:DD:99:01")
        val lower = ble(name = "asb99c2f0").copy(key = "BLE:a2", mac = "AA:BB:CC:DD:99:02")
        val zeros = ble(name = "ASB000001").copy(key = "BLE:a3", mac = "AA:BB:CC:DD:99:03")
        val short = ble(name = "ASB99C2F").copy(key = "BLE:a4", mac = "AA:BB:CC:DD:99:04")
        val long = ble(name = "ASB99C2F01").copy(key = "BLE:a5", mac = "AA:BB:CC:DD:99:05")
        val prefixed = ble(name = "XASB99C2F0").copy(key = "BLE:a6", mac = "AA:BB:CC:DD:99:06")
        val voice = ble(name = "APTT1234").copy(key = "BLE:a7", mac = "AA:BB:CC:DD:99:07")
        val pttZ = ble(name = "PTT-Z").copy(key = "BLE:a8", mac = "AA:BB:CC:DD:99:08")
        val wifiName = wifi("02:00:00:00:99:09", "ASB99C2F0")
        val hits = SignatureEngine().match(
            listOf(sample, lower, zeros, short, long, prefixed, voice, pttZ, wifiName),
            stock,
        )
        assertTrue("ASB99C2F0", "fleet-aina-smart-button" in hits.getValue(sample.key))
        assertTrue("lower", "fleet-aina-smart-button" in hits.getValue(lower.key))
        assertTrue("zeros", "fleet-aina-smart-button" in hits.getValue(zeros.key))
        assertFalse("five characters", "fleet-aina-smart-button" in hits.getValue(short.key))
        assertFalse("seven characters", "fleet-aina-smart-button" in hits.getValue(long.key))
        assertFalse("prefixed", "fleet-aina-smart-button" in hits.getValue(prefixed.key))
        assertFalse("Voice Responder", "fleet-aina-smart-button" in hits.getValue(voice.key))
        assertTrue("PTT-Z", "fleet-ble-ptt-button" in hits.getValue(pttZ.key))
        assertFalse("PTT-Z is not AINA", "fleet-aina-smart-button" in hits.getValue(pttZ.key))
        assertFalse("Wi-Fi", "fleet-aina-smart-button" in hits.getValue(wifiName.key))
        assertTrue(
            DeviceExplain.guess(sample, listOf("AINA PTT Smart Button")).headline
                .contains("an AINA push-to-talk button"),
        )
    }

    @Test
    fun wirelessCpsRadioMatchesExactWalkieTalkieName() {
        val stock = DefaultCatalog.fleets()
        val row = stock.single { it.id == "fleet-wireless-cps-radio" }
        assertEquals(SignatureClass.TWO_WAY, row.kind)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertEquals(RuleKind.NAME_GLOB, row.rules.single().kind)
        assertEquals("walkie-talkie", row.rules.single().text)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertFalse("fleet-wireless-cps-radio" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })

        val lower = ble(name = "walkie-talkie").copy(key = "BLE:w1", mac = "AA:BB:CC:DD:AA:01")
        val mixed = ble(name = "Walkie-Talkie").copy(key = "BLE:w2", mac = "AA:BB:CC:DD:AA:02")
        val upper = ble(name = "WALKIE-TALKIE").copy(key = "BLE:w3", mac = "AA:BB:CC:DD:AA:03")
        val numbered = ble(name = "walkie-talkie 2").copy(key = "BLE:w4", mac = "AA:BB:CC:DD:AA:04")
        val mine = ble(name = "My walkie-talkie").copy(key = "BLE:w5", mac = "AA:BB:CC:DD:AA:05")
        val spaced = ble(name = "walkie talkie").copy(key = "BLE:w6", mac = "AA:BB:CC:DD:AA:06")
        val ffe0 = ble(name = "", serviceUuids = listOf("FFE0")).copy(key = "BLE:w7", mac = "AA:BB:CC:DD:AA:07")
        val wifiName = wifi("02:00:00:00:AA:08", "walkie-talkie")
        val hits = SignatureEngine().match(
            listOf(lower, mixed, upper, numbered, mine, spaced, ffe0, wifiName),
            stock,
        )
        assertTrue("lower", "fleet-wireless-cps-radio" in hits.getValue(lower.key))
        assertTrue("mixed", "fleet-wireless-cps-radio" in hits.getValue(mixed.key))
        assertTrue("upper", "fleet-wireless-cps-radio" in hits.getValue(upper.key))
        assertFalse("numbered", "fleet-wireless-cps-radio" in hits.getValue(numbered.key))
        assertFalse("prefixed", "fleet-wireless-cps-radio" in hits.getValue(mine.key))
        assertFalse("space", "fleet-wireless-cps-radio" in hits.getValue(spaced.key))
        assertFalse("FFE0", "fleet-wireless-cps-radio" in hits.getValue(ffe0.key))
        assertFalse("Wi-Fi", "fleet-wireless-cps-radio" in hits.getValue(wifiName.key))
        assertTrue(
            DeviceExplain.guess(lower, listOf("Walkie-talkie (wireless programming)")).headline
                .contains("a handheld radio with phone programming switched on"),
        )
    }

    @Test
    fun porkchopMatchesTheExactNameAndTheVendorMark() {
        val stock = DefaultCatalog.fleets()
        val pork = stock.single { it.id == "fleet-porkchop" }
        assertFalse(pork.rules.any { it.kind == RuleKind.NAME_CONTAINS })
        assertFalse(pork.rules.any { it.text == "PORKCHOP*" })
        val exact = wifi("02:11:22:33:44:55", "PORKCHOP")
        val lower = wifi("02:11:22:33:44:56", "porkchop")
        val soup = wifi("02:11:22:33:44:57", "PorkChopSoup")
        val guest = wifi("02:11:22:33:44:58", "PORKCHOP-Guest")
        val m5 = wifi("02:11:22:33:44:59", "M5PORKCHOP")
        val m5more = wifi("02:11:22:33:44:5A", "M5PORKCHOP-1")
        val marked = wifi("02:11:22:33:44:5B", "Cafe", vendorIe = "50:52:4B")
        val plain = wifi("02:11:22:33:44:5C", "Cafe")
        val bleName = ble(name = "PORKCHOP").copy(key = "BLE:AA:BB:CC:DD:EE:01", mac = "AA:BB:CC:DD:EE:01")
        val bleSoup = ble(name = "PorkChopSoup").copy(key = "BLE:AA:BB:CC:DD:EE:02", mac = "AA:BB:CC:DD:EE:02")
        val hits = SignatureEngine().match(
            listOf(exact, lower, soup, guest, m5, m5more, marked, plain, bleName, bleSoup),
            stock,
        )
        assertTrue(hits.getValue(exact.key).contains("fleet-porkchop"))
        assertTrue(hits.getValue(lower.key).contains("fleet-porkchop"))
        assertFalse(hits.getValue(soup.key).contains("fleet-porkchop"))
        assertFalse(hits.getValue(guest.key).contains("fleet-porkchop"))
        assertTrue(hits.getValue(m5.key).contains("fleet-porkchop"))
        assertTrue(hits.getValue(m5more.key).contains("fleet-porkchop"))
        assertTrue(hits.getValue(marked.key).contains("fleet-porkchop"))
        assertFalse(hits.getValue(plain.key).contains("fleet-porkchop"))
        assertTrue(hits.getValue(bleName.key).contains("fleet-porkchop"))
        assertFalse(hits.getValue(bleSoup.key).contains("fleet-porkchop"))
    }

    @Test
    fun catalog116AddsLednetwfEzLynkTrackunitAndOontz() {
        val stock = DefaultCatalog.fleets()
        val added = listOf("fleet-lednetwf", "fleet-ez-lynk", "fleet-trackunit", "fleet-oontz")
        assertEquals(559, stock.size)
        assertEquals(added.toSet(), stock.map { it.id }.filter { it in added }.toSet())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        added.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertTrue(id, row.decode == null)
            assertEquals(id, 1, row.rules.size)
            assertFalse(id, id in watched)
        }
        val led = stock.single { it.id == "fleet-lednetwf" }
        val ez = stock.single { it.id == "fleet-ez-lynk" }
        val track = stock.single { it.id == "fleet-trackunit" }
        val speaker = stock.single { it.id == "fleet-oontz" }
        assertEquals(SignatureClass.HOME, led.kind)
        assertEquals(SignatureClass.VEHICLE, ez.kind)
        assertEquals(SignatureClass.VEHICLE, track.kind)
        assertEquals(SignatureClass.AUDIO, speaker.kind)
        assertEquals(RuleKind.NAME_GLOB, led.rules.single().kind)
        assertEquals("LEDnetWF*", led.rules.single().text)
        assertEquals(RadioKind.BLE, led.rules.single().radio)
        assertEquals(RuleKind.NAME_GLOB, ez.rules.single().kind)
        assertEquals("EZLYNK*", ez.rules.single().text)
        assertEquals(RadioKind.WIFI, ez.rules.single().radio)
        assertEquals(RuleKind.MANUFACTURER_ID, track.rules.single().kind)
        assertEquals(0x086F, track.rules.single().companyId)
        assertEquals(RadioKind.BLE, track.rules.single().radio)
        assertEquals(RuleKind.NAME_GLOB, speaker.rules.single().kind)
        assertEquals("OontZ*", speaker.rules.single().text)
        assertEquals(RadioKind.BLE, speaker.rules.single().radio)

        val ledOne = ble(name = "LEDnetWF02003544C420", manufacturerId = 0x5A00)
            .copy(key = "BLE:led1", mac = "E4:98:BB:00:00:01")
        val ledTwo = ble(name = "lednetwf02003544C622")
            .copy(key = "BLE:led2", mac = "E4:98:BB:00:00:02")
        val ledExact = ble(name = "LEDnetWF").copy(key = "BLE:led3", mac = "E4:98:BB:00:00:03")
        val ledPrefixed = ble(name = "xLEDnetWF0200").copy(key = "BLE:led4", mac = "E4:98:BB:00:00:04")
        val ledWifi = wifi("E4:98:BB:00:00:05", "LEDnetWF02003544C420")
        val ledCompany = ble(name = "", manufacturerId = 0x5A00)
            .copy(key = "BLE:led6", mac = "E4:98:BB:00:00:06")
        val ezExact = wifi("C2:EE:40:B5:63:F8", "EZLYNK")
        val ezOne = wifi("C2:EE:40:B5:63:F9", "EZLYNK_CCB0EFQ8")
        val ezTwo = wifi("50:33:8B:62:D1:9D", "EZLYNK_BEKK3AK7")
        val ezLower = wifi("50:33:8B:62:D1:9E", "ezlynk_abc")
        val ezShort = wifi("50:33:8B:62:D1:9F", "EZLYN")
        val ezPrefixed = wifi("50:33:8B:62:D1:A0", "XEZLYNK")
        val ezBle = ble(name = "EZLYNK_CCB0EFQ8").copy(key = "BLE:ez", mac = "C2:EE:40:B5:63:FA")
        val herc = ble(name = "Herc MAC", manufacturerId = 0x086F, serviceUuids = listOf("1802"))
            .copy(key = "BLE:herc", mac = "84:B4:DB:11:40:9A")
        val unit = ble(name = "TU3654367", manufacturerId = 0x086F)
            .copy(key = "BLE:tu", mac = "84:FD:27:EE:F8:F5")
        val unitBare = ble(name = "", manufacturerId = 0x086F)
            .copy(key = "BLE:tub", mac = "84:FD:27:EE:F8:F6")
        val immediate = ble(name = "Herc MAC", serviceUuids = listOf("1802"))
            .copy(key = "BLE:1802", mac = "84:B4:DB:11:40:9B")
        val trackWifi = wifi("84:B4:DB:11:40:9C", "Herc MAC").copy(manufacturerId = 0x086F)
        val oontz = ble(name = "OontZ Angle 3U App C17", manufacturerId = 0x03EE, serviceUuids = listOf("FFC0"))
            .copy(key = "BLE:oz1", mac = "AA:BB:CC:03:EE:01")
        val oontzTwo = ble(name = "OontZ Angle 3U App F92")
            .copy(key = "BLE:oz2", mac = "AA:BB:CC:03:EE:02")
        val oontzLower = ble(name = "oontz angle").copy(key = "BLE:oz3", mac = "AA:BB:CC:03:EE:03")
        val oontzPrefixed = ble(name = "My OontZ").copy(key = "BLE:oz4", mac = "AA:BB:CC:03:EE:04")
        val cube = ble(name = "", manufacturerId = 0x03EE).copy(key = "BLE:oz5", mac = "AA:BB:CC:03:EE:05")
        val ffc0 = ble(name = "", serviceUuids = listOf("FFC0")).copy(key = "BLE:oz6", mac = "AA:BB:CC:03:EE:06")
        val oontzWifi = wifi("AA:BB:CC:03:EE:07", "OontZ Angle 3U App C17")

        val hits = SignatureEngine().match(
            listOf(
                ledOne, ledTwo, ledExact, ledPrefixed, ledWifi, ledCompany,
                ezExact, ezOne, ezTwo, ezLower, ezShort, ezPrefixed, ezBle,
                herc, unit, unitBare, immediate, trackWifi,
                oontz, oontzTwo, oontzLower, oontzPrefixed, cube, ffc0, oontzWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("LEDnetWF serial", "fleet-lednetwf" in ids(ledOne))
        assertTrue("lednetwf lower", "fleet-lednetwf" in ids(ledTwo))
        assertTrue("LEDnetWF exact", "fleet-lednetwf" in ids(ledExact))
        assertFalse("prefixed LEDnetWF", "fleet-lednetwf" in ids(ledPrefixed))
        assertFalse("LEDnetWF Wi-Fi", "fleet-lednetwf" in ids(ledWifi))
        assertFalse("LEDnetWF company id", "fleet-lednetwf" in ids(ledCompany))
        assertTrue("EZLYNK exact", "fleet-ez-lynk" in ids(ezExact))
        assertTrue("EZLYNK serial", "fleet-ez-lynk" in ids(ezOne))
        assertTrue("EZLYNK second", "fleet-ez-lynk" in ids(ezTwo))
        assertTrue("ezlynk lower", "fleet-ez-lynk" in ids(ezLower))
        assertFalse("short EZLYN", "fleet-ez-lynk" in ids(ezShort))
        assertFalse("prefixed EZLYNK", "fleet-ez-lynk" in ids(ezPrefixed))
        assertFalse("EZLYNK Bluetooth", "fleet-ez-lynk" in ids(ezBle))
        assertTrue("Trackunit Herc", "fleet-trackunit" in ids(herc))
        assertTrue("Trackunit serial", "fleet-trackunit" in ids(unit))
        assertTrue("Trackunit company id", "fleet-trackunit" in ids(unitBare))
        assertFalse("Immediate Alert", "fleet-trackunit" in ids(immediate))
        assertFalse("Trackunit Wi-Fi", "fleet-trackunit" in ids(trackWifi))
        assertTrue("OontZ name", "fleet-oontz" in ids(oontz))
        assertTrue("OontZ second", "fleet-oontz" in ids(oontzTwo))
        assertTrue("oontz lower", "fleet-oontz" in ids(oontzLower))
        assertFalse("prefixed OontZ", "fleet-oontz" in ids(oontzPrefixed))
        assertFalse("Cube company id", "fleet-oontz" in ids(cube))
        assertFalse("FFC0", "fleet-oontz" in ids(ffc0))
        assertFalse("OontZ Wi-Fi", "fleet-oontz" in ids(oontzWifi))
        assertTrue(
            DeviceExplain.guess(ledOne, listOf("LEDnetWF")).headline.contains("a Zengge LED controller"),
        )
        assertTrue(
            DeviceExplain.guess(ezOne, listOf("EZ Lynk")).headline.contains("an EZ Lynk vehicle tuner"),
        )
        assertTrue(
            DeviceExplain.guess(unit, listOf("Trackunit")).headline.contains("a Trackunit equipment tracker"),
        )
        assertTrue(
            DeviceExplain.guess(oontz, listOf("OontZ")).headline.contains("an OontZ speaker"),
        )
    }

    @Test
    fun catalog117AddsItagViofoAndTheUfoDrone() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val tag = stock.single { it.id == "fleet-itag" }
        val cam = stock.single { it.id == "fleet-viofo" }
        val drone = stock.single { it.id == "fleet-ufo-drone" }
        listOf(tag, cam, drone).forEach { row ->
            assertTrue(row.id, row.builtIn)
            assertTrue(row.id, row.enabled)
            assertTrue(row.id, row.attentionNote.isBlank())
            assertTrue(row.id, row.matchAny)
            assertTrue(row.id, row.decode == null)
        }
        assertEquals(SignatureClass.FINDER, tag.kind)
        assertEquals(SignatureClass.VEHICLE, cam.kind)
        assertEquals(SignatureClass.DRONE, drone.kind)
        assertEquals(listOf(bleGlobText("iTAG")), tag.rules.map { it.text to it.radio })
        assertEquals(listOf("VIOFO*" to RadioKind.WIFI), cam.rules.map { it.text to it.radio })
        assertEquals(
            listOf("WIFI_UFO*" to RadioKind.WIFI, "FLY-UFO-*" to RadioKind.WIFI),
            drone.rules.map { it.text to it.radio },
        )
        assertFalse("fleet-itag" in watched)
        assertFalse("fleet-viofo" in watched)
        assertTrue("fleet-ufo-drone" in watched)

        val exact = ble(name = "iTAG").copy(key = "BLE:it1", mac = "AA:BB:CC:00:00:01")
        val lower = ble(name = "itag").copy(key = "BLE:it2", mac = "AA:BB:CC:00:00:02")
        val longer = ble(name = "iTAG-1").copy(key = "BLE:it3", mac = "AA:BB:CC:00:00:03")
        val prefixed = ble(name = "xiTAG").copy(key = "BLE:it4", mac = "AA:BB:CC:00:00:04")
        val tagWifi = wifi("AA:BB:CC:00:00:05", "iTAG")
        val viofo = wifi("02:11:22:33:44:01", "VIOFO_A329T_1234")
        val viofoDash = wifi("02:11:22:33:44:02", "VIOFO-A119M-1234")
        val viofoLower = wifi("02:11:22:33:44:03", "viofo")
        val viofoPrefixed = wifi("02:11:22:33:44:04", "XVIOFO")
        val viofoBle = ble(name = "VIOFO_A329T_1234").copy(key = "BLE:vf", mac = "02:11:22:33:44:05")
        val wifiUfo = wifi("02:11:22:33:44:11", "WIFI_UFO_40828c")
        val wifiUfoBare = wifi("02:11:22:33:44:12", "WiFi_UFO")
        val fly = wifi("02:11:22:33:44:13", "FLY-UFO-123456")
        val flow = wifi("02:11:22:33:44:14", "FLOW-UFO-123456")
        val flowShort = wifi("02:11:22:33:44:15", "FLOW_123456")
        val visuo = wifi("02:11:22:33:44:16", "WiFi-720P-1234")
        val ufoBle = ble(name = "WIFI_UFO_40828c").copy(key = "BLE:ufo", mac = "02:11:22:33:44:17")

        val hits = SignatureEngine().match(
            listOf(
                exact, lower, longer, prefixed, tagWifi,
                viofo, viofoDash, viofoLower, viofoPrefixed, viofoBle,
                wifiUfo, wifiUfoBare, fly, flow, flowShort, visuo, ufoBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("iTAG exact", "fleet-itag" in ids(exact))
        assertTrue("itag lower", "fleet-itag" in ids(lower))
        assertFalse("iTAG longer", "fleet-itag" in ids(longer))
        assertFalse("prefixed iTAG", "fleet-itag" in ids(prefixed))
        assertFalse("iTAG Wi-Fi", "fleet-itag" in ids(tagWifi))
        assertTrue("VIOFO serial", "fleet-viofo" in ids(viofo))
        assertTrue("VIOFO dash", "fleet-viofo" in ids(viofoDash))
        assertTrue("viofo lower", "fleet-viofo" in ids(viofoLower))
        assertFalse("prefixed VIOFO", "fleet-viofo" in ids(viofoPrefixed))
        assertFalse("VIOFO Bluetooth", "fleet-viofo" in ids(viofoBle))
        assertTrue("WIFI_UFO serial", "fleet-ufo-drone" in ids(wifiUfo))
        assertTrue("WiFi_UFO bare", "fleet-ufo-drone" in ids(wifiUfoBare))
        assertTrue("FLY-UFO", "fleet-ufo-drone" in ids(fly))
        assertFalse("FLOW-UFO", "fleet-ufo-drone" in ids(flow))
        assertFalse("FLOW_ short", "fleet-ufo-drone" in ids(flowShort))
        assertFalse("WiFi-720P", "fleet-ufo-drone" in ids(visuo))
        assertFalse("UFO Bluetooth", "fleet-ufo-drone" in ids(ufoBle))
    }

    @Test
    fun catalog118AddsSetupAndSerialNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val tuya = stock.single { it.id == "fleet-tuya" }
        val unifi = stock.single { it.id == "fleet-unifi" }
        val midea = stock.single { it.id == "fleet-midea" }
        val motive = stock.single { it.id == "fleet-motive" }
        listOf(tuya, unifi, midea, motive).forEach { row ->
            assertTrue(row.id, row.attentionNote.isBlank())
            assertFalse(row.id, row.id in watched)
            assertFalse(row.id, row.rules.any { it.kind == RuleKind.OUI })
        }
        assertEquals(
            listOf("SmartLife-????" to RadioKind.WIFI, "SmartLife_????" to RadioKind.WIFI),
            tuya.rules.filter { it.text.startsWith("SmartLife") }.map { it.text to it.radio },
        )
        assertEquals(listOf("UDM Setup*" to RadioKind.WIFI), unifi.rules.filter { it.text.startsWith("UDM Setup") }.map { it.text to it.radio })
        assertFalse(unifi.rules.any { it.text.startsWith("UDM-") })
        assertEquals(0x06A8, midea.rules.single { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
        assertEquals(listOf("net_ac_*" to RadioKind.WIFI), midea.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text to it.radio })
        assertFalse(midea.rules.any { it.text.equals("net", true) || it.text.startsWith("midea_") })
        assertEquals(listOf("AABL*" to RadioKind.BLE), motive.rules.filter { it.text.startsWith("AABL") }.map { it.text to it.radio })
        assertFalse(motive.rules.any { it.text.equals("FC6D", true) })

        val hyphen = wifi("02:11:22:33:50:01", "SmartLife-EE19")
        val underscore = wifi("02:11:22:33:50:02", "smartlife_ee19")
        val shortLife = wifi("02:11:22:33:50:03", "SmartLife-EE1")
        val longLife = wifi("02:11:22:33:50:04", "SmartLife-EE190")
        val bareLife = wifi("02:11:22:33:50:05", "SmartLife")
        val lifeBle = ble(name = "SmartLife-EE19").copy(key = "BLE:life", mac = "02:11:22:33:50:06")
        val udm = wifi("02:11:22:33:50:11", "UDM Setup 1A2B")
        val udmBare = wifi("02:11:22:33:50:12", "UDM")
        val udmDash = wifi("02:11:22:33:50:13", "UDM-Pro")
        val udmBle = ble(name = "UDM").copy(key = "BLE:udm", mac = "02:11:22:33:50:14")
        val udmBleDash = ble(name = "UDM-1234").copy(key = "BLE:udm2", mac = "02:11:22:33:50:15")
        val ac = wifi("02:11:22:33:50:21", "net_ac_A1B2")
        val net = wifi("02:11:22:33:50:22", "net")
        val mideaName = wifi("02:11:22:33:50:23", "midea_ab_1234")
        val acShort = wifi("02:11:22:33:50:24", "net_ac")
        val acBle = ble(name = "net_ac_A1B2").copy(key = "BLE:ac", mac = "02:11:22:33:50:25")
        val gateway = ble(name = "AABL36Q1234567").copy(key = "BLE:aabl", mac = "02:11:22:33:50:31")
        val gatewayBare = ble(name = "aabl").copy(key = "BLE:aabl2", mac = "02:11:22:33:50:32")
        val gatewayWifi = wifi("02:11:22:33:50:33", "AABL36Q1234567")
        val prefixed = ble(name = "XAABL36").copy(key = "BLE:xaabl", mac = "02:11:22:33:50:34")

        val hits = SignatureEngine().match(
            listOf(
                hyphen, underscore, shortLife, longLife, bareLife, lifeBle,
                udm, udmBare, udmDash, udmBle, udmBleDash,
                ac, net, mideaName, acShort, acBle,
                gateway, gatewayBare, gatewayWifi, prefixed,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("SmartLife hyphen", "fleet-tuya" in ids(hyphen))
        assertTrue("SmartLife underscore", "fleet-tuya" in ids(underscore))
        assertFalse("SmartLife short", "fleet-tuya" in ids(shortLife))
        assertFalse("SmartLife long", "fleet-tuya" in ids(longLife))
        assertFalse("SmartLife bare", "fleet-tuya" in ids(bareLife))
        assertFalse("SmartLife Bluetooth", "fleet-tuya" in ids(lifeBle))
        assertTrue("UDM Setup", "fleet-unifi" in ids(udm))
        assertFalse("UDM bare", "fleet-unifi" in ids(udmBare))
        assertFalse("UDM dash", "fleet-unifi" in ids(udmDash))
        assertTrue("exact Bluetooth UDM", "fleet-unifi" in ids(udmBle))
        assertFalse("UDM- Bluetooth", "fleet-unifi" in ids(udmBleDash))
        assertTrue("net_ac_", "fleet-midea" in ids(ac))
        assertFalse("the word net", "fleet-midea" in ids(net))
        assertFalse("midea_ name", "fleet-midea" in ids(mideaName))
        assertFalse("net_ac short", "fleet-midea" in ids(acShort))
        assertFalse("net_ac Bluetooth", "fleet-midea" in ids(acBle))
        assertTrue("AABL serial", "fleet-motive" in ids(gateway))
        assertTrue("AABL bare", "fleet-motive" in ids(gatewayBare))
        assertFalse("AABL Wi-Fi", "fleet-motive" in ids(gatewayWifi))
        assertFalse("prefixed AABL", "fleet-motive" in ids(prefixed))
    }

    @Test
    fun catalog118AddsProductNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(ADDED_IN_V118.size, 29)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V118.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertFalse(id, id in watched)
            assertFalse(id, row.rules.any { it.kind == RuleKind.OUI })
        }
        assertFalse(stock.any { it.id == "fleet-eddystone" || it.id == "fleet-ezlynk" })
        assertFalse(stock.any { fleet ->
            fleet.rules.any {
                it.companyId == 0x055D || it.companyId == 0x01F4 || it.companyId == 0x0794 || it.companyId == 0x05C7
            }
        })
        val gn = stock.single { it.id == "fleet-gn-hearing" }
        assertTrue(gn.rules.any { it.companyId == 0x0089 })
        assertTrue(gn.rules.any { it.text.equals("FEFE", true) })
        assertFalse(gn.rules.any { it.text.equals("FD20", true) })

        val air = ble(name = "WirelessONE-2").copy(key = "BLE:air", mac = "02:11:22:33:60:01")
        val dreo = ble(name = "DREO-FAN").copy(key = "BLE:dreo", mac = "02:11:22:33:60:02")
        val prep = ble(name = "PrepWizard-1").copy(key = "BLE:prep", mac = "02:11:22:33:60:03")
        val dash = wifi("02:11:22:33:60:04", "REDTIGER-A1")
        val dashLower = wifi("02:11:22:33:60:05", "Redtiger-A1")
        val dashBle = ble(name = "REDTIGER-A1").copy(key = "BLE:dash", mac = "02:11:22:33:60:06")
        val heater = ble(name = "Rinnai CX").copy(key = "BLE:rinnai", mac = "02:11:22:33:60:07")
        val heaterBare = ble(name = "Rinnai").copy(key = "BLE:rinnai2", mac = "02:11:22:33:60:08")
        val opt = wifi("02:11:22:33:60:09", "MyOptimum-123")
        val altice = wifi("02:11:22:33:60:0A", "optimumwifi")
        val kiaWifi = wifi("02:11:22:33:60:0B", "Kia_Soul")
        val kiaBle = ble(name = "Kia Soul").copy(key = "BLE:kia", mac = "02:11:22:33:60:0C")
        val nokia = ble(name = "Nokia").copy(key = "BLE:nokia", mac = "02:11:22:33:60:0D")
        val hughes = wifi("02:11:22:33:60:0E", "HughesNet-1")
        val sonic = wifi("02:11:22:33:60:0F", "SonicWall-TZ")
        val ubee = wifi("02:11:22:33:60:10", "Ubee-1234")
        val toast = wifi("02:11:22:33:60:11", "CAFE_TOAST")
        val toastMiss = wifi("02:11:22:33:60:12", "TOAST_BAR")
        val logger = ble(name = "DL-1234567890").copy(key = "BLE:dl", mac = "02:11:22:33:60:13")
        val loggerShort = ble(name = "DL-123456789").copy(key = "BLE:dl2", mac = "02:11:22:33:60:14")
        val parrot = ble(name = "BlueParrott B450").copy(key = "BLE:bp", mac = "02:11:22:33:60:15")
        val nimbus = ble(name = "ST-NIMBUS-1").copy(key = "BLE:nim", mac = "02:11:22:33:60:16")
        val table = ble(manufacturerId = 0x1006, manufacturerDataHex = "534F554E445441424C45")
            .copy(key = "BLE:table", mac = "02:11:22:33:60:17")
        val bareTable = ble(manufacturerId = 0x1006).copy(key = "BLE:table2", mac = "02:11:22:33:60:18")
        val solar = ble(manufacturerId = 0x02E1, manufacturerDataHex = "10AABB")
            .copy(key = "BLE:vic", mac = "02:11:22:33:60:19")
        val cpap = ble(name = "ResMed 11").copy(key = "BLE:res", mac = "02:11:22:33:60:1A")
        val tank = ble(manufacturerId = 0x03B1).copy(key = "BLE:oto", mac = "02:11:22:33:60:1B")
        val scent = ble(name = "Pura-4").copy(key = "BLE:pura", mac = "02:11:22:33:60:1C")
        val arrow = ble(name = "ArrowQ1").copy(key = "BLE:arrow", mac = "02:11:22:33:60:1D")
        val beach = ble(manufacturerId = 0x00D9).copy(key = "BLE:tb", mac = "02:11:22:33:60:1E")
        val hearing = ble(manufacturerId = 0x0089).copy(key = "BLE:gn", mac = "02:11:22:33:60:1F")
        val treadmill = ble(manufacturerId = 0x01A5).copy(key = "BLE:ifit", mac = "02:11:22:33:60:20")
        val ambeo = ble(name = "AMBEO Soundbar").copy(key = "BLE:amb", mac = "02:11:22:33:60:21")
        val remote = ble(name = "LCIRemote1").copy(key = "BLE:lci", mac = "02:11:22:33:60:22")
        val hub = ble(name = "VIVINT-HUB-1").copy(key = "BLE:viv", mac = "02:11:22:33:60:23")
        val porch = ble(name = "Kuna Light").copy(key = "BLE:kuna", mac = "02:11:22:33:60:24")
        val pump = ble(name = "ALPHA HWR 15").copy(key = "BLE:pump2", mac = "02:11:22:33:60:25")
        val dei = ble(name = "DEI-DS4").copy(key = "BLE:dei", mac = "02:11:22:33:60:26")
        val base = ble(name = "LHB-2").copy(key = "BLE:lhb", mac = "02:11:22:33:60:27")
        val valve = ble(manufacturerId = 0x055D).copy(key = "BLE:valve", mac = "02:11:22:33:60:28")

        val hits = SignatureEngine().match(
            listOf(
                air, dreo, prep, dash, dashLower, dashBle, heater, heaterBare, opt, altice,
                kiaWifi, kiaBle, nokia, hughes, sonic, ubee, toast, toastMiss, logger, loggerShort,
                parrot, nimbus, table, bareTable, solar, cpap, tank, scent, arrow, beach, hearing,
                treadmill, ambeo, remote, hub, porch, pump, dei, base, valve,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("WirelessONE", "fleet-air-lift" in ids(air))
        assertTrue("Dreo", "fleet-dreo" in ids(dreo))
        assertTrue("PrepWizard", "fleet-prepwizard" in ids(prep))
        assertTrue("REDTIGER", "fleet-redtiger" in ids(dash))
        assertTrue("Redtiger", "fleet-redtiger" in ids(dashLower))
        assertFalse("Redtiger Bluetooth", "fleet-redtiger" in ids(dashBle))
        assertTrue("Rinnai space", "fleet-rinnai" in ids(heater))
        assertFalse("Rinnai bare", "fleet-rinnai" in ids(heaterBare))
        assertTrue("MyOptimum", "fleet-optimum" in ids(opt))
        assertTrue("optimumwifi", "fleet-optimum" in ids(altice))
        assertTrue("Kia Wi-Fi", "fleet-kia" in ids(kiaWifi))
        assertTrue("Kia Bluetooth", "fleet-kia" in ids(kiaBle))
        assertFalse("Nokia", "fleet-kia" in ids(nokia))
        assertTrue("HughesNet", "fleet-hughesnet" in ids(hughes))
        assertTrue("SonicWall", "fleet-sonicwall" in ids(sonic))
        assertTrue("Ubee", "fleet-ubee" in ids(ubee))
        assertTrue("Toast suffix", "fleet-toast" in ids(toast))
        assertFalse("Toast prefix", "fleet-toast" in ids(toastMiss))
        assertTrue("Danlaw ten", "fleet-danlaw" in ids(logger))
        assertFalse("Danlaw nine", "fleet-danlaw" in ids(loggerShort))
        assertTrue("BlueParrott", "fleet-blueparrott" in ids(parrot))
        assertTrue("Nimbus", "fleet-soundstream" in ids(nimbus))
        assertTrue("SOUNDTABLE", "fleet-soundstream" in ids(table))
        assertFalse("bare 0x1006", "fleet-soundstream" in ids(bareTable))
        assertTrue("Victron", "fleet-victron" in ids(solar))
        assertTrue("ResMed", "fleet-resmed" in ids(cpap))
        assertTrue("Otodata", "fleet-otodata" in ids(tank))
        assertTrue("Pura", "fleet-pura" in ids(scent))
        assertTrue("ArrowQ", "fleet-procon" in ids(arrow))
        assertTrue("Turtle Beach", "fleet-turtle-beach" in ids(beach))
        assertTrue("GN Hearing", "fleet-gn-hearing" in ids(hearing))
        assertTrue("iFIT", "fleet-ifit" in ids(treadmill))
        assertTrue("AMBEO", "fleet-sennheiser" in ids(ambeo))
        assertTrue("Lippert", "fleet-lippert" in ids(remote))
        assertTrue("Vivint", "fleet-vivint" in ids(hub))
        assertTrue("Kuna", "fleet-kuna" in ids(porch))
        assertTrue("Grundfos", "fleet-grundfos" in ids(pump))
        assertTrue("Directed", "fleet-directed" in ids(dei))
        assertTrue("Lighthouse", "fleet-lighthouse" in ids(base))
        assertFalse("Valve company id", "fleet-lighthouse" in ids(valve))
    }

    @Test
    fun catalog119AddsEightNamesOnExistingRows() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val ids = listOf(
            "fleet-govee",
            "fleet-levoit",
            "fleet-iosix",
            "fleet-elk-led",
            "fleet-gli-open",
            "fleet-samsung-appliance",
            "fleet-grundfos",
            "fleet-unifi",
        )
        ids.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val govee = stock.single { it.id == "fleet-govee" }
        val levoit = stock.single { it.id == "fleet-levoit" }
        val iosix = stock.single { it.id == "fleet-iosix" }
        val elk = stock.single { it.id == "fleet-elk-led" }
        val gli = stock.single { it.id == "fleet-gli-open" }
        val samsung = stock.single { it.id == "fleet-samsung-appliance" }
        val grundfos = stock.single { it.id == "fleet-grundfos" }
        val unifi = stock.single { it.id == "fleet-unifi" }
        assertEquals(listOf("GVH6*" to RadioKind.BLE), govee.rules.filter { it.text.startsWith("GVH6") }.map { it.text to it.radio })
        assertEquals(listOf("Core200*" to RadioKind.BLE), levoit.rules.filter { it.text.startsWith("Core200") }.map { it.text to it.radio })
        assertFalse(levoit.rules.any { it.text.startsWith("Core600") })
        assertEquals(
            listOf("IOSiX ELD*" to RadioKind.WIFI, "IOSiX ELD*" to RadioKind.BLE),
            iosix.rules.map { it.text to it.radio },
        )
        assertTrue(elk.rules.any { it.text == "ELK-BLEDDM*" && it.radio == RadioKind.BLE })
        assertTrue(gli.rules.any { it.text == "GLI1057*" && it.radio == RadioKind.BLE })
        assertEquals(listOf("Samsung Range*" to RadioKind.BLE), samsung.rules.filter { it.text.startsWith("Samsung Range") }.map { it.text to it.radio })
        assertEquals(listOf("Grundfos" to RadioKind.BLE), grundfos.rules.filter { it.text == "Grundfos" }.map { it.text to it.radio })
        assertFalse(grundfos.rules.any { it.text.equals("FE5D", true) })
        assertEquals(listOf("AP-UBWAPM-*" to RadioKind.BLE), unifi.rules.filter { it.text.startsWith("AP-UBWAPM") }.map { it.text to it.radio })
        assertFalse(stock.single { it.id == "fleet-zebra" }.rules.any { it.companyId == 0x01F1 })

        val bulb = ble(name = "GVH600B46D6").copy(key = "BLE:gvh", mac = "02:11:22:33:70:01")
        val bulbWifi = wifi("02:11:22:33:70:02", "GVH600B46D6")
        val notGovee = ble(name = "XGVH600B").copy(key = "BLE:xgvh", mac = "02:11:22:33:70:03")
        val core = ble(name = "Core200S").copy(key = "BLE:c200", mac = "02:11:22:33:70:04")
        val coreShort = ble(name = "Core20").copy(key = "BLE:c20", mac = "02:11:22:33:70:05")
        val coreWifi = wifi("02:11:22:33:70:06", "Core200S")
        val eldBle = ble(name = "IOSiX ELD").copy(key = "BLE:eld", mac = "02:11:22:33:70:07")
        val eldTail = ble(name = "IOSiX ELD; AB12").copy(key = "BLE:eld2", mac = "02:11:22:33:70:08")
        val eldPrefixed = ble(name = "XIOSiX ELD").copy(key = "BLE:xeld", mac = "02:11:22:33:70:09")
        val dimmer = ble(name = "ELK-BLEDDM").copy(key = "BLE:ddm", mac = "02:11:22:33:70:0A")
        val dimmerShort = ble(name = "ELK-BLED").copy(key = "BLE:bled", mac = "02:11:22:33:70:0B")
        val dimmerWifi = wifi("02:11:22:33:70:0C", "ELK-BLEDDM")
        val sign = ble(name = "GLI1057.I").copy(key = "BLE:gli", mac = "02:11:22:33:70:0D")
        val signB = ble(name = "GLI1057B").copy(key = "BLE:glib", mac = "02:11:22:33:70:0E")
        val signShort = ble(name = "GLI105").copy(key = "BLE:gli2", mac = "02:11:22:33:70:0F")
        val range = ble(name = "Samsung Range").copy(key = "BLE:range", mac = "02:11:22:33:70:10")
        val rangeBare = ble(name = "Range").copy(key = "BLE:range2", mac = "02:11:22:33:70:11")
        val rangeWifi = wifi("02:11:22:33:70:12", "Samsung Range")
        val pumpName = ble(name = "Grundfos").copy(key = "BLE:gf", mac = "02:11:22:33:70:13")
        val pumpLower = ble(name = "grundfos").copy(key = "BLE:gf2", mac = "02:11:22:33:70:14")
        val pumpLong = ble(name = "Grundfos Alpha").copy(key = "BLE:gf3", mac = "02:11:22:33:70:15")
        val pumpWifi = wifi("02:11:22:33:70:16", "Grundfos")
        val pumpUuid = ble(name = "", serviceUuids = listOf("FE5D")).copy(key = "BLE:fe5d", mac = "02:11:22:33:70:17")
        val wave = ble(name = "AP-UBWAPM-60-UB090-270-").copy(key = "BLE:wave", mac = "02:11:22:33:70:18")
        val waveWifi = wifi("02:11:22:33:70:19", "AP-UBWAPM-60-UB090-270-")
        val waveShort = ble(name = "AP-UBW").copy(key = "BLE:wave2", mac = "02:11:22:33:70:1A")

        val hits = SignatureEngine().match(
            listOf(
                bulb, bulbWifi, notGovee, core, coreShort, coreWifi,
                eldBle, eldTail, eldPrefixed, dimmer, dimmerShort, dimmerWifi,
                sign, signB, signShort, range, rangeBare, rangeWifi,
                pumpName, pumpLower, pumpLong, pumpWifi, pumpUuid,
                wave, waveWifi, waveShort,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("GVH600B", "fleet-govee" in ids(bulb))
        assertFalse("GVH Wi-Fi", "fleet-govee" in ids(bulbWifi))
        assertFalse("prefixed GVH", "fleet-govee" in ids(notGovee))
        assertTrue("Core200S", "fleet-levoit" in ids(core))
        assertFalse("Core20", "fleet-levoit" in ids(coreShort))
        assertFalse("Core200 Wi-Fi", "fleet-levoit" in ids(coreWifi))
        assertTrue("IOSiX Bluetooth", "fleet-iosix" in ids(eldBle))
        assertTrue("IOSiX tail", "fleet-iosix" in ids(eldTail))
        assertFalse("prefixed IOSiX", "fleet-iosix" in ids(eldPrefixed))
        assertTrue("ELK dimmer", "fleet-elk-led" in ids(dimmer))
        assertFalse("ELK-BLED", "fleet-elk-led" in ids(dimmerShort))
        assertFalse("ELK Wi-Fi", "fleet-elk-led" in ids(dimmerWifi))
        assertTrue("GLI1057.I", "fleet-gli-open" in ids(sign))
        assertTrue("GLI1057B", "fleet-gli-open" in ids(signB))
        assertFalse("GLI105", "fleet-gli-open" in ids(signShort))
        assertTrue("Samsung Range", "fleet-samsung-appliance" in ids(range))
        assertFalse("Range alone", "fleet-samsung-appliance" in ids(rangeBare))
        assertFalse("Samsung Range Wi-Fi", "fleet-samsung-appliance" in ids(rangeWifi))
        assertTrue("Grundfos", "fleet-grundfos" in ids(pumpName))
        assertTrue("grundfos", "fleet-grundfos" in ids(pumpLower))
        assertFalse("Grundfos Alpha", "fleet-grundfos" in ids(pumpLong))
        assertFalse("Grundfos Wi-Fi", "fleet-grundfos" in ids(pumpWifi))
        assertFalse("FE5D", "fleet-grundfos" in ids(pumpUuid))
        assertTrue("Wave AP", "fleet-unifi" in ids(wave))
        assertFalse("Wave AP Wi-Fi", "fleet-unifi" in ids(waveWifi))
        assertFalse("AP-UBW", "fleet-unifi" in ids(waveShort))
    }

    @Test
    fun catalog120AddsTheFitRows() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(18, ADDED_IN_V120.size)
        assertEquals(ADDED_IN_V120.toSet(), stock.map { it.id }.filter { it in ADDED_IN_V120 }.toSet())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val kinds = mapOf(
            "fleet-air-weigh" to SignatureClass.VEHICLE,
            "fleet-amazfit" to SignatureClass.WEARABLE,
            "fleet-calamp" to SignatureClass.VEHICLE,
            "fleet-coros" to SignatureClass.WEARABLE,
            "fleet-dual-iplug" to SignatureClass.VEHICLE,
            "fleet-ecolab" to SignatureClass.HOME,
            "fleet-eufy-lock" to SignatureClass.LOCK,
            "fleet-invue" to SignatureClass.LOCK,
            "fleet-oxxo" to SignatureClass.OTHER,
            "fleet-scenxus" to SignatureClass.HOME,
            "fleet-simplisafe" to SignatureClass.CAMERA,
            "fleet-skullcandy" to SignatureClass.AUDIO,
            "fleet-smart-wave" to SignatureClass.HOME,
            "fleet-star-micronics" to SignatureClass.HOME,
            "fleet-trimble" to SignatureClass.OTHER,
            "fleet-type-s-led" to SignatureClass.VEHICLE,
            "fleet-vantrue" to SignatureClass.VEHICLE,
            "fleet-wq-scooter" to SignatureClass.VEHICLE,
        )
        assertEquals(ADDED_IN_V120.toSet(), kinds.keys)
        ADDED_IN_V120.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertTrue(id, row.decode == null)
            assertEquals(id, kinds.getValue(id), row.kind)
            assertFalse(id, id in watched)
        }
        fun rules(id: String) = stock.single { it.id == id }.rules
        assertEquals(0x0A30, rules("fleet-air-weigh").single().companyId)
        assertEquals(RadioKind.BLE, rules("fleet-air-weigh").single().radio)
        assertEquals(listOf("Amazfit*" to RadioKind.BLE), rules("fleet-amazfit").map { it.text to it.radio })
        assertEquals(listOf("LMU_*" to RadioKind.BLE), rules("fleet-calamp").map { it.text to it.radio })
        assertEquals(listOf("COROS *" to RadioKind.BLE), rules("fleet-coros").map { it.text to it.radio })
        assertEquals(
            listOf("Dual iPlug*" to RadioKind.BLE, "SmartBT iPlug*" to RadioKind.BLE),
            rules("fleet-dual-iplug").map { it.text to it.radio },
        )
        assertEquals(0x0BB0, rules("fleet-ecolab").single().companyId)
        assertEquals(listOf("T8502_*" to RadioKind.BLE), rules("fleet-eufy-lock").map { it.text to it.radio })
        assertEquals(0x0AB1, rules("fleet-invue").single().companyId)
        assertEquals(
            listOf("OXXO-Orders" to RadioKind.WIFI, "OXXO-Appliance" to RadioKind.WIFI),
            rules("fleet-oxxo").map { it.text to it.radio },
        )
        assertEquals(listOf("ScenXus-*" to RadioKind.WIFI), rules("fleet-scenxus").map { it.text to it.radio })
        assertEquals(0x06B1, rules("fleet-simplisafe").single().companyId)
        assertEquals(
            listOf(
                "Skullcandy*" to RadioKind.BLE,
                "SKDY *" to RadioKind.BLE,
                "Crusher Evo" to RadioKind.BLE,
                "SMOKIN' BUDS 360-BLE" to RadioKind.BLE,
                "DIME 360-BLE" to RadioKind.BLE,
            ),
            rules("fleet-skullcandy").map { it.text to it.radio },
        )
        assertEquals(0x07CD, rules("fleet-smart-wave").single().companyId)
        assertEquals(0x01B0, rules("fleet-star-micronics").single { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
        assertEquals(listOf("TSP100*" to RadioKind.BLE), rules("fleet-star-micronics").filter { it.kind == RuleKind.NAME_GLOB }.map { it.text to it.radio })
        assertEquals(listOf("Trimble *" to RadioKind.BLE), rules("fleet-trimble").map { it.text to it.radio })
        assertEquals(listOf("TYPE_S_LED_*" to RadioKind.BLE), rules("fleet-type-s-led").map { it.text to it.radio })
        assertEquals(
            listOf("VANTRUE_*" to RadioKind.WIFI, "*_VANTRUE_*" to RadioKind.WIFI),
            rules("fleet-vantrue").map { it.text to it.radio },
        )
        assertEquals(
            listOf("WQ-87X*" to RadioKind.BLE, "WQ-88X*" to RadioKind.BLE),
            rules("fleet-wq-scooter").map { it.text to it.radio },
        )
        assertEquals(SignatureClass.CAMERA, stock.single { it.id == "fleet-eufy" }.kind)
        assertFalse(stock.single { it.id == "fleet-eufy" }.rules.any { it.text.contains("T8502") })
        assertEquals(SignatureClass.ISP, stock.single { it.id == "fleet-toast" }.kind)
        listOf(
            "fleet-hubspace", "fleet-ge-appliances", "fleet-milwaukee", "fleet-gozio",
            "fleet-wiliot", "fleet-trackonomy", "fleet-drivewell",
        ).forEach { id -> assertFalse(id, stock.any { it.id == id }) }
        val bannedCompany = setOf(
            0x02D2, 0x02E5, 0x05D6, 0x0929, 0x0165, 0x01FA, 0x03FD, 0x07C9, 0xB10A, 0x0EF7,
        )
        stock.forEach { fleet ->
            fleet.rules.forEach { rule ->
                assertFalse("${fleet.id} ${rule.companyId}", rule.companyId in bannedCompany)
                assertFalse(
                    "${fleet.id} ${rule.text}",
                    listOf("FDF5", "FCC6", "F3B3DC00", "8C850001", "333E15DD")
                        .any { banned -> rule.text.contains(banned, true) || rule.dataPrefixHex.contains(banned, true) },
                )
            }
        }
        assertEquals(
            setOf("fleet-huami"),
            stock.filter { fleet -> fleet.rules.any { it.companyId == 0x0157 } }.map { it.id }.toSet(),
        )

        var n = 0
        fun nextMac(): String {
            n += 1
            return "02:11:22:33:80:%02X".format(n)
        }
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            serviceUuids: List<String> = emptyList(),
            wifiName: String? = null,
        ): Sighting {
            val mac = nextMac()
            return if (wifiName != null) {
                wifi(mac, wifiName)
            } else {
                ble(name, manufacturerId, serviceUuids = serviceUuids).copy(key = "BLE:$mac", mac = mac)
            }
        }
        val scale = heard(manufacturerId = 0x0A30)
        val scaleWifi = heard(wifiName = "Air-Weigh")
        val watch = heard(name = "Amazfit GTR 4", manufacturerId = 0x0157)
        val watchBare = heard(name = "Amazfit")
        val watchPrefixed = heard(name = "My Amazfit")
        val huami = heard(manufacturerId = 0x0157)
        val watchWifi = heard(wifiName = "Amazfit GTR 4")
        val lmu = heard(name = "LMU_3030")
        val lmuShort = heard(name = "LMU")
        val lmuPrefixed = heard(name = "XLMU_3030")
        val lmuUuid = heard(serviceUuids = listOf("F3B3DC00-0000-1000-8000-00805F9B34FB"))
        val lmuWifi = heard(wifiName = "LMU_3030")
        val coros = heard(name = "COROS VERTIX")
        val corosLower = heard(name = "coros pace 3")
        val corosBare = heard(name = "COROS")
        val corosJoined = heard(name = "COROSVERTIX")
        val corosWifi = heard(wifiName = "COROS VERTIX")
        val stereo = heard(name = "Dual iPlug")
        val stereoTail = heard(name = "dual iplug-42")
        val stereoShort = heard(name = "Dual iPlu")
        val stereoWifi = heard(wifiName = "Dual iPlug")
        val ecolab = heard(manufacturerId = 0x0BB0)
        val ecolabName = heard(name = "SP")
        val lock = heard(name = "T8502_1234")
        val lockShort = heard(name = "T8502")
        val lockPrefixed = heard(name = "XT8502_1")
        val lockUuid = heard(serviceUuids = listOf("8C850001-0000-1000-8000-00805F9B34FB"))
        val lockWifi = heard(wifiName = "T8502_1234")
        val camera = heard(name = "eufy")
        val invue = heard(manufacturerId = 0x0AB1)
        val invueSwapped = heard(manufacturerId = 0xB10A)
        val orders = heard(wifiName = "OXXO-Orders")
        val appliance = heard(wifiName = "OXXO-Appliance")
        val ordersLong = heard(wifiName = "OXXO-Orders-2")
        val ordersBare = heard(wifiName = "OXXO")
        val ordersBle = heard(name = "OXXO-Orders")
        val scent = heard(wifiName = "ScenXus-12")
        val scentShort = heard(wifiName = "ScenXus")
        val scentBle = heard(name = "ScenXus-12")
        val alarm = heard(manufacturerId = 0x06B1)
        val alarmName = heard(name = "SimpliSafe")
        val buds = heard(name = "Skullcandy Crusher")
        val budsBare = heard(name = "Skullcandy")
        val budsShort = heard(name = "Skullcand")
        val skdy = heard(name = "SKDY Crusher")
        val skdyBare = heard(name = "SKDY")
        val skdyJoined = heard(name = "SKDYCrusher")
        val skullId = heard(manufacturerId = 0x07C9)
        val budsWifi = heard(wifiName = "Skullcandy")
        val trap = heard(manufacturerId = 0x07CD)
        val trapName = heard(name = "BG")
        val printer = heard(manufacturerId = 0x01B0)
        val tsp = heard(name = "TSP100III")
        val tspBare = heard(name = "TSP100")
        val tspShort = heard(name = "TSP10")
        val tspWifi = heard(wifiName = "TSP100")
        val survey = heard(name = "Trimble R12i", manufacturerId = 0x03FD)
        val surveyBare = heard(name = "Trimble")
        val surveyJoined = heard(name = "TrimbleR12")
        val trimbleId = heard(manufacturerId = 0x03FD)
        val surveyWifi = heard(wifiName = "Trimble R12i")
        val led = heard(name = "TYPE_S_LED_001")
        val ledShort = heard(name = "TYPE_S_LED")
        val ledWifi = heard(wifiName = "TYPE_S_LED_001")
        val dash = heard(wifiName = "VANTRUE_N4")
        val dashLite = heard(wifiName = "E1 Lite_VANTRUE_abc")
        val dashBare = heard(wifiName = "VANTRUE")
        val dashBle = heard(name = "VANTRUE_N4")
        val scooter = heard(name = "WQ-87X")
        val scooterTail = heard(name = "WQ-87X-Pro")
        val scooterShort = heard(name = "WQ-87")
        val scooterWifi = heard(wifiName = "WQ-87X")

        val hits = SignatureEngine().match(
            listOf(
                scale, scaleWifi, watch, watchBare, watchPrefixed, huami, watchWifi,
                lmu, lmuShort, lmuPrefixed, lmuUuid, lmuWifi,
                coros, corosLower, corosBare, corosJoined, corosWifi,
                stereo, stereoTail, stereoShort, stereoWifi,
                ecolab, ecolabName, lock, lockShort, lockPrefixed, lockUuid, lockWifi, camera,
                invue, invueSwapped, orders, appliance, ordersLong, ordersBare, ordersBle,
                scent, scentShort, scentBle, alarm, alarmName,
                buds, budsBare, budsShort, skdy, skdyBare, skdyJoined, skullId, budsWifi,
                trap, trapName, printer, tsp, tspBare, tspShort, tspWifi,
                survey, surveyBare, surveyJoined, trimbleId, surveyWifi,
                led, ledShort, ledWifi, dash, dashLite, dashBare, dashBle,
                scooter, scooterTail, scooterShort, scooterWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("Air-Weigh", "fleet-air-weigh" in ids(scale))
        assertFalse("Air-Weigh Wi-Fi", "fleet-air-weigh" in ids(scaleWifi))
        assertTrue("Amazfit named", "fleet-amazfit" in ids(watch))
        assertTrue("named Amazfit is also Huami", "fleet-huami" in ids(watch))
        assertTrue("Amazfit exact", "fleet-amazfit" in ids(watchBare))
        assertFalse("prefixed Amazfit", "fleet-amazfit" in ids(watchPrefixed))
        assertFalse("Huami company id", "fleet-amazfit" in ids(huami))
        assertTrue("unnamed Huami", "fleet-huami" in ids(huami))
        assertFalse("Amazfit Wi-Fi", "fleet-amazfit" in ids(watchWifi))
        assertTrue("LMU serial", "fleet-calamp" in ids(lmu))
        assertFalse("LMU short", "fleet-calamp" in ids(lmuShort))
        assertFalse("prefixed LMU", "fleet-calamp" in ids(lmuPrefixed))
        assertFalse("CalAmp UUID", "fleet-calamp" in ids(lmuUuid))
        assertFalse("LMU Wi-Fi", "fleet-calamp" in ids(lmuWifi))
        assertTrue("COROS space", "fleet-coros" in ids(coros))
        assertTrue("coros lower", "fleet-coros" in ids(corosLower))
        assertFalse("COROS bare", "fleet-coros" in ids(corosBare))
        assertFalse("COROS joined", "fleet-coros" in ids(corosJoined))
        assertFalse("COROS Wi-Fi", "fleet-coros" in ids(corosWifi))
        assertTrue("Dual iPlug", "fleet-dual-iplug" in ids(stereo))
        assertTrue("dual iplug tail", "fleet-dual-iplug" in ids(stereoTail))
        assertFalse("Dual iPlu", "fleet-dual-iplug" in ids(stereoShort))
        assertFalse("Dual iPlug Wi-Fi", "fleet-dual-iplug" in ids(stereoWifi))
        assertTrue("Ecolab", "fleet-ecolab" in ids(ecolab))
        assertFalse("SP name", "fleet-ecolab" in ids(ecolabName))
        assertTrue("T8502", "fleet-eufy-lock" in ids(lock))
        assertFalse("T8502 short", "fleet-eufy-lock" in ids(lockShort))
        assertFalse("prefixed T8502", "fleet-eufy-lock" in ids(lockPrefixed))
        assertFalse("eufy lock UUID", "fleet-eufy-lock" in ids(lockUuid))
        assertFalse("T8502 Wi-Fi", "fleet-eufy-lock" in ids(lockWifi))
        assertFalse("T8502 is not the camera", "fleet-eufy" in ids(lock))
        assertTrue("eufy camera", "fleet-eufy" in ids(camera))
        assertFalse("eufy name is not the lock", "fleet-eufy-lock" in ids(camera))
        assertTrue("InVue", "fleet-invue" in ids(invue))
        assertFalse("swapped InVue id", "fleet-invue" in ids(invueSwapped))
        assertTrue("OXXO orders", "fleet-oxxo" in ids(orders))
        assertTrue("OXXO appliance", "fleet-oxxo" in ids(appliance))
        assertFalse("OXXO longer", "fleet-oxxo" in ids(ordersLong))
        assertFalse("OXXO bare", "fleet-oxxo" in ids(ordersBare))
        assertFalse("OXXO Bluetooth", "fleet-oxxo" in ids(ordersBle))
        assertFalse("OXXO is not an internet provider", "fleet-toast" in ids(orders))
        assertTrue("ScenXus", "fleet-scenxus" in ids(scent))
        assertFalse("ScenXus short", "fleet-scenxus" in ids(scentShort))
        assertFalse("ScenXus Bluetooth", "fleet-scenxus" in ids(scentBle))
        assertTrue("SimpliSafe", "fleet-simplisafe" in ids(alarm))
        assertFalse("SimpliSafe name", "fleet-simplisafe" in ids(alarmName))
        assertTrue("Skullcandy", "fleet-skullcandy" in ids(buds))
        assertTrue("Skullcandy exact", "fleet-skullcandy" in ids(budsBare))
        assertFalse("Skullcand", "fleet-skullcandy" in ids(budsShort))
        assertTrue("SKDY space", "fleet-skullcandy" in ids(skdy))
        assertFalse("SKDY bare", "fleet-skullcandy" in ids(skdyBare))
        assertFalse("SKDY joined", "fleet-skullcandy" in ids(skdyJoined))
        assertFalse("Skullcandy company id", "fleet-skullcandy" in ids(skullId))
        assertFalse("Skullcandy Wi-Fi", "fleet-skullcandy" in ids(budsWifi))
        assertTrue("Smart Wave", "fleet-smart-wave" in ids(trap))
        assertFalse("BG name", "fleet-smart-wave" in ids(trapName))
        assertTrue("Star company id", "fleet-star-micronics" in ids(printer))
        assertTrue("TSP100III", "fleet-star-micronics" in ids(tsp))
        assertTrue("TSP100 exact", "fleet-star-micronics" in ids(tspBare))
        assertFalse("TSP10", "fleet-star-micronics" in ids(tspShort))
        assertFalse("TSP100 Wi-Fi", "fleet-star-micronics" in ids(tspWifi))
        assertTrue("Trimble space", "fleet-trimble" in ids(survey))
        assertFalse("Trimble bare", "fleet-trimble" in ids(surveyBare))
        assertFalse("Trimble joined", "fleet-trimble" in ids(surveyJoined))
        assertFalse("Trimble company id", "fleet-trimble" in ids(trimbleId))
        assertFalse("Trimble Wi-Fi", "fleet-trimble" in ids(surveyWifi))
        assertTrue("TYPE_S_LED", "fleet-type-s-led" in ids(led))
        assertFalse("TYPE_S_LED short", "fleet-type-s-led" in ids(ledShort))
        assertFalse("TYPE_S_LED Wi-Fi", "fleet-type-s-led" in ids(ledWifi))
        assertTrue("VANTRUE prefix", "fleet-vantrue" in ids(dash))
        assertTrue("VANTRUE contained", "fleet-vantrue" in ids(dashLite))
        assertFalse("VANTRUE bare", "fleet-vantrue" in ids(dashBare))
        assertFalse("VANTRUE Bluetooth", "fleet-vantrue" in ids(dashBle))
        assertTrue("WQ-87X", "fleet-wq-scooter" in ids(scooter))
        assertTrue("WQ-87X tail", "fleet-wq-scooter" in ids(scooterTail))
        assertFalse("WQ-87", "fleet-wq-scooter" in ids(scooterShort))
        assertFalse("WQ-87X Wi-Fi", "fleet-wq-scooter" in ids(scooterWifi))
    }

    @Test
    fun catalog121AddsTheHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(6, ADDED_IN_V121.size)
        assertEquals(ADDED_IN_V121.toSet(), stock.map { it.id }.filter { it in ADDED_IN_V121 }.toSet())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val kinds = mapOf(
            "fleet-clickshare" to SignatureClass.HOME,
            "fleet-driveri" to SignatureClass.VEHICLE,
            "fleet-marquardt" to SignatureClass.VEHICLE,
            "fleet-peztio" to SignatureClass.VEHICLE,
            "fleet-triones" to SignatureClass.HOME,
            "fleet-type-s-dvr" to SignatureClass.VEHICLE,
        )
        ADDED_IN_V121.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertTrue(id, row.decode == null)
            assertEquals(id, kinds.getValue(id), row.kind)
            assertFalse(id, id in watched)
        }
        fun rules(id: String) = stock.single { it.id == id }.rules
        assertEquals(listOf("*ClickShare-*" to RadioKind.WIFI), rules("fleet-clickshare").map { it.text to it.radio })
        assertEquals(
            listOf("Driveri:*" to RadioKind.WIFI, "Driveri VBUS:*" to RadioKind.WIFI),
            rules("fleet-driveri").map { it.text to it.radio },
        )
        assertEquals(listOf("MQFOB" to RadioKind.BLE), rules("fleet-marquardt").map { it.text to it.radio })
        assertEquals(listOf("Peztio-*" to RadioKind.WIFI), rules("fleet-peztio").map { it.text to it.radio })
        assertEquals(
            listOf("Triones-*" to RadioKind.BLE, "Triones:*" to RadioKind.BLE),
            rules("fleet-triones").map { it.text to it.radio },
        )
        assertEquals(listOf("TYPE_S_DVR*" to RadioKind.WIFI), rules("fleet-type-s-dvr").map { it.text to it.radio })
        assertTrue(rules("fleet-vizio").any { it.text == "VIZIOCastDisplay*" && it.radio == RadioKind.WIFI })
        assertTrue(rules("fleet-wyze").any { it.companyId == 0x0870 && it.radio == RadioKind.BLE })
        assertTrue(rules("fleet-franklin").any { it.text == "Franklin T10*" && it.radio == RadioKind.WIFI })
        assertTrue(rules("fleet-fitbit").any { it.text == "Versa 2" && it.radio == RadioKind.BLE })
        assertEquals("WQ scooter", stock.single { it.id == "fleet-wq-scooter" }.name)
        assertFalse(stock.any { fleet -> fleet.rules.any { it.companyId == 0x5148 } })
        assertFalse(stock.any { fleet -> fleet.rules.any { it.text.contains("FFD0", true) || it.text.contains("FFD5", true) } })

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            serviceUuids: List<String> = emptyList(),
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val mac = "02:11:22:33:90:%02X".format(n)
            val radio = if (wifiName != null) {
                wifi(mac, wifiName)
            } else {
                ble(name, manufacturerId, serviceUuids = serviceUuids).copy(key = "BLE:$mac", mac = mac)
            }
            return if (wifiName != null && manufacturerId != null) {
                radio.copy(
                    manufacturerId = manufacturerId,
                    facts = RadioFacts(mfgRecords = listOf(MfgRecord(manufacturerId, ""))),
                )
            } else {
                radio
            }
        }
        val cast = heard(wifiName = "VIZIOCastDisplay1846")
        val castShort = heard(wifiName = "VIZIO")
        val castBle = heard(name = "VIZIOCastDisplay1846")
        val wyzeId = heard(manufacturerId = 0x0870)
        val wyzeNamed = heard(name = "GW_CHI1", manufacturerId = 0x0870)
        val wyzeNameOnly = heard(name = "GW_CHI1")
        val wyzeWifi = heard(wifiName = "GW_CHI1", manufacturerId = 0x0870)
        val hotspot = heard(wifiName = "Franklin T10 4478")
        val hotspotShort = heard(wifiName = "Franklin T9")
        val hotspotBare = heard(wifiName = "Franklin")
        val dash88 = heard(name = "WQ-88X142570437")
        val dash88Short = heard(name = "WQ-88")
        val dash88Wifi = heard(wifiName = "WQ-88X142570437")
        val versa = heard(name = "Versa 2")
        val versaBare = heard(name = "Versa")
        val versaJoined = heard(name = "Versa2")
        val versaWifi = heard(wifiName = "Versa 2")
        val q3 = heard(wifiName = "Peztio-Q3-b641a5")
        val q4 = heard(wifiName = "Peztio-Q4-03c7b2")
        val m2 = heard(wifiName = "Peztio-M2-OFFSA18A")
        val peztioShort = heard(wifiName = "Peztio")
        val peztioBle = heard(name = "Peztio-Q3-b641a5")
        val driver = heard(wifiName = "Driveri:6603108665")
        val vbus = heard(wifiName = "Driveri VBUS: 7C9EBD9BCBE2")
        val driverShort = heard(wifiName = "Driveri")
        val driverBle = heard(name = "Driveri:6603108665")
        val dvr = heard(wifiName = "TYPE_S_DVR27_4K_6D6051")
        val dvrShort = heard(wifiName = "TYPE_S_DV")
        val dvrBle = heard(name = "TYPE_S_DVR27_4K_6D6051")
        val ledWifi = heard(wifiName = "TYPE_S_LED_001")
        val light = heard(name = "Triones-A4C138CE96")
        val light2 = heard(name = "Triones-A4C138CE44")
        val lightShort = heard(name = "Triones")
        val lightId = heard(manufacturerId = 0x5148)
        val lightSvc = heard(serviceUuids = listOf("FFD0", "FFD5"))
        val fob = heard(name = "MQFOB")
        val fobTail = heard(name = "MQFOB2")
        val fobUuid = heard(serviceUuids = listOf("01FF5550-BA5E-F4EE-5CA1-EB1E5E4B1CE0"))
        val room = heard(wifiName = "Napa ClickShare-1871878310")
        val bareShare = heard(wifiName = "ClickShare-1")
        val shareShort = heard(wifiName = "ClickShare")
        val shareBle = heard(name = "ClickShare-1")

        val hits = SignatureEngine().match(
            listOf(
                cast, castShort, castBle, wyzeId, wyzeNamed, wyzeNameOnly, wyzeWifi,
                hotspot, hotspotShort, hotspotBare, dash88, dash88Short, dash88Wifi,
                versa, versaBare, versaJoined, versaWifi,
                q3, q4, m2, peztioShort, peztioBle,
                driver, vbus, driverShort, driverBle,
                dvr, dvrShort, dvrBle, ledWifi,
                light, light2, lightShort, lightId, lightSvc,
                fob, fobTail, fobUuid,
                room, bareShare, shareShort, shareBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("Vizio cast", "fleet-vizio" in ids(cast))
        assertFalse("Vizio short", "fleet-vizio" in ids(castShort))
        assertFalse("Vizio Bluetooth name", "fleet-vizio" in ids(castBle))
        assertTrue("Wyze company id", "fleet-wyze" in ids(wyzeId))
        assertTrue("Wyze named id", "fleet-wyze" in ids(wyzeNamed))
        assertFalse("GW_ name", "fleet-wyze" in ids(wyzeNameOnly))
        assertFalse("Wyze Wi-Fi", "fleet-wyze" in ids(wyzeWifi))
        assertTrue("Franklin T10", "fleet-franklin" in ids(hotspot))
        assertFalse("Franklin T9", "fleet-franklin" in ids(hotspotShort))
        assertFalse("Franklin bare", "fleet-franklin" in ids(hotspotBare))
        assertTrue("WQ-88X", "fleet-wq-scooter" in ids(dash88))
        assertFalse("WQ-88", "fleet-wq-scooter" in ids(dash88Short))
        assertFalse("WQ-88X Wi-Fi", "fleet-wq-scooter" in ids(dash88Wifi))
        assertTrue("Versa 2", "fleet-fitbit" in ids(versa))
        assertFalse("Versa bare", "fleet-fitbit" in ids(versaBare))
        assertFalse("Versa joined", "fleet-fitbit" in ids(versaJoined))
        assertFalse("Versa Wi-Fi", "fleet-fitbit" in ids(versaWifi))
        assertTrue("Peztio Q3", "fleet-peztio" in ids(q3))
        assertTrue("Peztio Q4", "fleet-peztio" in ids(q4))
        assertTrue("Peztio M2", "fleet-peztio" in ids(m2))
        assertFalse("Peztio short", "fleet-peztio" in ids(peztioShort))
        assertFalse("Peztio Bluetooth", "fleet-peztio" in ids(peztioBle))
        assertTrue("Driveri serial", "fleet-driveri" in ids(driver))
        assertTrue("Driveri VBUS", "fleet-driveri" in ids(vbus))
        assertFalse("Driveri short", "fleet-driveri" in ids(driverShort))
        assertFalse("Driveri Bluetooth", "fleet-driveri" in ids(driverBle))
        assertFalse("VBUS is not the serial rule only", "fleet-driveri" in ids(driver) && "fleet-driveri" !in ids(vbus))
        assertTrue("TYPE_S_DVR", "fleet-type-s-dvr" in ids(dvr))
        assertFalse("TYPE_S_DVR needs more", "fleet-type-s-dvr" in ids(dvrShort))
        assertFalse("TYPE_S_DVR Bluetooth", "fleet-type-s-dvr" in ids(dvrBle))
        assertFalse("LED name is not the dashcam", "fleet-type-s-dvr" in ids(ledWifi))
        assertFalse("dashcam is not the LED row", "fleet-type-s-led" in ids(dvr))
        assertTrue("Triones", "fleet-triones" in ids(light))
        assertTrue("Triones second", "fleet-triones" in ids(light2))
        assertFalse("Triones short", "fleet-triones" in ids(lightShort))
        assertFalse("Triones company id", "fleet-triones" in ids(lightId))
        assertFalse("Triones services", "fleet-triones" in ids(lightSvc))
        assertTrue("MQFOB", "fleet-marquardt" in ids(fob))
        assertFalse("MQFOB tail", "fleet-marquardt" in ids(fobTail))
        assertFalse("Marquardt UUID", "fleet-marquardt" in ids(fobUuid))
        assertTrue("ClickShare room", "fleet-clickshare" in ids(room))
        assertTrue("ClickShare serial", "fleet-clickshare" in ids(bareShare))
        assertFalse("ClickShare short", "fleet-clickshare" in ids(shareShort))
        assertFalse("ClickShare Bluetooth", "fleet-clickshare" in ids(shareBle))
    }

    @Test
    fun catalog122AddsNamesOnExistingRows() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val ids = listOf(
            "fleet-levoit",
            "fleet-epson",
            "fleet-verizon",
            "fleet-carplay",
            "fleet-unifi",
            "fleet-lg-appliance",
            "fleet-ibeacon",
        )
        ids.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val levoit = stock.single { it.id == "fleet-levoit" }
        val epson = stock.single { it.id == "fleet-epson" }
        val verizon = stock.single { it.id == "fleet-verizon" }
        val carPlay = stock.single { it.id == "fleet-carplay" }
        val unifi = stock.single { it.id == "fleet-unifi" }
        val lg = stock.single { it.id == "fleet-lg-appliance" }
        val beacon = stock.single { it.id == "fleet-ibeacon" }
        assertEquals(listOf("LUH-*" to RadioKind.BLE), levoit.rules.filter { it.text.startsWith("LUH") }.map { it.text to it.radio })
        assertEquals(listOf("Core400*" to RadioKind.BLE), levoit.rules.filter { it.text.startsWith("Core400") }.map { it.text to it.radio })
        assertFalse(levoit.rules.any { it.companyId != 0 || it.text.startsWith("Core600") })
        assertTrue(epson.rules.any { it.text == "*EPSON-EP-*" && it.radio == RadioKind.WIFI && it.kind == RuleKind.NAME_GLOB })
        assertFalse(epson.rules.any { it.text.contains("EPSON-XP") })
        assertFalse(epson.rules.any { it.radio == RadioKind.BLE && it.text.contains("EPSON-EP") })
        assertFalse(epson.rules.any { it.kind == RuleKind.OUI })
        assertTrue(verizon.rules.any { it.text == "FWA_??????" && it.radio == RadioKind.WIFI && it.kind == RuleKind.NAME_GLOB })
        assertFalse(verizon.rules.any { it.text == "FWA_*" })
        assertEquals(
            listOf("XAV-AX*" to RadioKind.WIFI, "DMH-W*" to RadioKind.WIFI, "KW-Z*" to RadioKind.WIFI),
            carPlay.rules.filter { it.text.startsWith("XAV") || it.text.startsWith("DMH") || it.text.startsWith("KW") }
                .map { it.text to it.radio },
        )
        assertFalse(carPlay.rules.any { it.kind == RuleKind.OUI || it.radio == RadioKind.BLE })
        assertFalse(carPlay.rules.any { it.text.startsWith("PROJ") || it.text.startsWith("Smartphone_connect") || it.text.startsWith("ScreenAudio") })
        val udm = unifi.rules.single { it.text == "UDM" }
        assertEquals(RuleKind.NAME_GLOB, udm.kind)
        assertEquals(RadioKind.BLE, udm.radio)
        assertFalse(unifi.rules.any { it.text == "UDM*" || it.text.startsWith("UDM-") })
        assertFalse(unifi.rules.any { it.text.contains("D83B80E3", true) || it.text.contains("73B08668", true) })
        assertEquals(
            listOf("LG S70TR*", "LG SH4*", "LG SPM2*", "LG CK43*", "LG CK99*", "LG CKM4*", "LG CL98*"),
            lg.rules.filter { it.text.startsWith("LG S70") || it.text.startsWith("LG SH4") || it.text.startsWith("LG SPM2") || it.text.startsWith("LG CK") || it.text.startsWith("LG CL") }
                .map { it.text },
        )
        assertTrue(lg.rules.filter { it.text.startsWith("LG S70") || it.text.startsWith("LG SH4") || it.text.startsWith("LG SPM2") || it.text.startsWith("LG CK") || it.text.startsWith("LG CL") }
            .all { it.radio == RadioKind.BLE && it.kind == RuleKind.NAME_GLOB })
        assertFalse(lg.rules.any { it.companyId == 0x00C4 })
        assertFalse(lg.rules.any { it.text.contains("(*)") || it.text.contains("??") })
        assertEquals(
            listOf(0x004C to "0215", 0x4C00 to "0215"),
            beacon.rules.filter { it.kind == RuleKind.MANUFACTURER_DATA }.map { it.companyId to it.dataPrefixHex.uppercase() },
        )
        assertTrue(beacon.rules.filter { it.kind == RuleKind.MANUFACTURER_DATA }.all { it.radio == null })
        assertTrue(beacon.notes.contains("Mute in a dense mall."))
        assertTrue(beacon.notes.contains("proximity beacon", ignoreCase = true))
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(beacon.notes))

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            manufacturerDataHex: String = "",
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val mac = "02:11:22:33:91:%02X".format(n)
            return if (wifiName != null) {
                wifi(mac, wifiName).copy(
                    manufacturerId = manufacturerId,
                    manufacturerDataHex = manufacturerDataHex,
                    facts = if (manufacturerId == null) {
                        RadioFacts()
                    } else {
                        RadioFacts(mfgRecords = listOf(MfgRecord(manufacturerId, manufacturerDataHex)))
                    },
                )
            } else {
                ble(name, manufacturerId, manufacturerDataHex).copy(key = "BLE:$mac", mac = mac)
            }
        }
        val humid = heard(name = "LUH-M101S-WUS")
        val humidBare = heard(name = "LUH-")
        val humidShort = heard(name = "LUH")
        val humidWifi = heard(wifiName = "LUH-M101S-WUS")
        val humidId = heard(manufacturerId = 0x06D0)
        val core400 = heard(name = "Core400S")
        val core600 = heard(name = "Core600S")
        val printer = heard(wifiName = "DIRECT-vl-EPSON-EP-C800 Series")
        val printerBle = heard(name = "DIRECT-vl-EPSON-EP-C800 Series")
        val printerXp = heard(wifiName = "EPSON-XP-C800 Series")
        val printerShort = heard(wifiName = "EPSON-EP")
        val fwa = heard(wifiName = "FWA_P6T76V")
        val fwaOther = heard(wifiName = "FWA_AB12CD")
        val fwaShort = heard(wifiName = "FWA_P6T76")
        val fwaLong = heard(wifiName = "FWA_P6T76VX")
        val fwaBle = heard(name = "FWA_P6T76V")
        val sony = heard(wifiName = "XAV-AX4000-AB12")
        val pioneer = heard(wifiName = "DMH-W3000NEX")
        val pioneer2 = heard(wifiName = "DMH-W3050NEX")
        val pioneerT = heard(wifiName = "DMH-WT5000NEX")
        val pioneerT2 = heard(wifiName = "DMH-WT6000NEX")
        val jvc = heard(wifiName = "KW-Z900W_AB12")
        val sonyBle = heard(name = "XAV-AX4000-AB12")
        val pioneerBle = heard(name = "DMH-W3000NEX")
        val jvcBle = heard(name = "KW-Z900W_AB12")
        val proj = heard(wifiName = "PROJ123456")
        val phoneConnect = heard(wifiName = "Smartphone_connect_ABCDEF")
        val screenAudio = heard(wifiName = "ScreenAudio1234")
        val dream = heard(name = "UDM")
        val dreamSetup = heard(name = "UDM Setup")
        val dreamDash = heard(name = "UDM-Pro")
        val dreamTail = heard(name = "UDMX")
        val dreamWifi = heard(wifiName = "UDM")
        val s70 = heard(name = "LG S70TR(D2)")
        val sh4 = heard(name = "LG SH4(FC)")
        val spm = heard(name = "LG SPM2(46)")
        val ck43 = heard(name = "LG CK43  (B0)")
        val ck99 = heard(name = "LG CK99  (28)")
        val ckm4 = heard(name = "LG CKM4  (A3)")
        val cl98 = heard(name = "LG CL98  (FD)")
        val lgShort = heard(name = "LG CK")
        val lgWide = heard(name = "LG S99TR(1)")
        val lgWifi = heard(wifiName = "LG S70TR(D2)")
        val lgId = heard(manufacturerId = 0x00C4)
        val swapped = heard(
            manufacturerId = 0x4C00,
            manufacturerDataHex = "02152686F39CBADA4658854AA62E7E5E8B8D00010002C5",
        )
        val swappedOther = heard(manufacturerId = 0x4C00, manufacturerDataHex = "10AABB")
        val apple = heard(
            manufacturerId = 0x004C,
            manufacturerDataHex = "02152686F39CBADA4658854AA62E7E5E8B8D00010002C5",
        )
        val swappedWifi = heard(
            wifiName = "Home",
            manufacturerId = 0x4C00,
            manufacturerDataHex = "02152686F39CBADA4658854AA62E7E5E8B8D00010002C5",
        )
        val tesla = heard(
            manufacturerId = 0x004C,
            manufacturerDataHex = DefaultCatalog.TESLA_IBEACON_MFG_PREFIX + "00015D",
        )

        val hits = SignatureEngine().match(
            listOf(
                humid, humidBare, humidShort, humidWifi, humidId, core400, core600,
                printer, printerBle, printerXp, printerShort,
                fwa, fwaOther, fwaShort, fwaLong, fwaBle,
                sony, pioneer, pioneer2, pioneerT, pioneerT2, jvc, sonyBle, pioneerBle, jvcBle,
                proj, phoneConnect, screenAudio,
                dream, dreamSetup, dreamDash, dreamTail, dreamWifi,
                s70, sh4, spm, ck43, ck99, ckm4, cl98, lgShort, lgWide, lgWifi, lgId,
                swapped, swappedOther, apple, swappedWifi, tesla,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("LUH humidifier", "fleet-levoit" in ids(humid))
        assertTrue("LUH hyphen", "fleet-levoit" in ids(humidBare))
        assertFalse("LUH short", "fleet-levoit" in ids(humidShort))
        assertFalse("LUH Wi-Fi", "fleet-levoit" in ids(humidWifi))
        assertFalse("Levoit company id", "fleet-levoit" in ids(humidId))
        assertTrue("Core400", "fleet-levoit" in ids(core400))
        assertFalse("Core600", "fleet-levoit" in ids(core600))
        assertTrue("Epson EP", "fleet-epson" in ids(printer))
        assertFalse("Epson EP Bluetooth", "fleet-epson" in ids(printerBle))
        assertFalse("Epson XP", "fleet-epson" in ids(printerXp))
        assertFalse("Epson EP short", "fleet-epson" in ids(printerShort))
        assertTrue("FWA six", "fleet-verizon" in ids(fwa))
        assertTrue("FWA six other", "fleet-verizon" in ids(fwaOther))
        assertFalse("FWA five", "fleet-verizon" in ids(fwaShort))
        assertFalse("FWA seven", "fleet-verizon" in ids(fwaLong))
        assertFalse("FWA Bluetooth", "fleet-verizon" in ids(fwaBle))
        assertTrue("Sony XAV", "fleet-carplay" in ids(sony))
        assertTrue("Pioneer DMH-W", "fleet-carplay" in ids(pioneer))
        assertTrue("Pioneer DMH-W3050", "fleet-carplay" in ids(pioneer2))
        assertTrue("Pioneer DMH-WT", "fleet-carplay" in ids(pioneerT))
        assertTrue("Pioneer DMH-WT6000", "fleet-carplay" in ids(pioneerT2))
        assertTrue("JVC KW-Z", "fleet-carplay" in ids(jvc))
        assertFalse("Sony Bluetooth", "fleet-carplay" in ids(sonyBle))
        assertFalse("Pioneer Bluetooth", "fleet-carplay" in ids(pioneerBle))
        assertFalse("JVC Bluetooth", "fleet-carplay" in ids(jvcBle))
        assertFalse("PROJ", "fleet-carplay" in ids(proj))
        assertFalse("Smartphone connect", "fleet-carplay" in ids(phoneConnect))
        assertFalse("ScreenAudio", "fleet-carplay" in ids(screenAudio))
        assertTrue("exact UDM", "fleet-unifi" in ids(dream))
        assertFalse("UDM Setup Bluetooth", "fleet-unifi" in ids(dreamSetup))
        assertFalse("UDM-Pro", "fleet-unifi" in ids(dreamDash))
        assertFalse("UDMX", "fleet-unifi" in ids(dreamTail))
        assertFalse("UDM Wi-Fi", "fleet-unifi" in ids(dreamWifi))
        assertTrue("LG S70TR", "fleet-lg-appliance" in ids(s70))
        assertTrue("LG SH4", "fleet-lg-appliance" in ids(sh4))
        assertTrue("LG SPM2", "fleet-lg-appliance" in ids(spm))
        assertTrue("LG CK43", "fleet-lg-appliance" in ids(ck43))
        assertTrue("LG CK99", "fleet-lg-appliance" in ids(ck99))
        assertTrue("LG CKM4", "fleet-lg-appliance" in ids(ckm4))
        assertTrue("LG CL98", "fleet-lg-appliance" in ids(cl98))
        assertFalse("LG CK short", "fleet-lg-appliance" in ids(lgShort))
        assertFalse("LG wide soundbar", "fleet-lg-appliance" in ids(lgWide))
        assertFalse("LG Wi-Fi name", "fleet-lg-appliance" in ids(lgWifi))
        assertFalse("LG company id", "fleet-lg-appliance" in ids(lgId))
        assertTrue("swapped iBeacon", "fleet-ibeacon" in ids(swapped))
        assertFalse("swapped other prefix", "fleet-ibeacon" in ids(swappedOther))
        assertFalse("swapped is not Apple", "fleet-apple-device" in ids(swapped))
        assertFalse("swapped is not Tesla", "fleet-tesla" in ids(swapped))
        assertFalse("swapped is not Atrius", "fleet-target-atrius" in ids(swapped))
        assertTrue("Apple iBeacon", "fleet-ibeacon" in ids(apple))
        assertFalse("iBeacon Wi-Fi", "fleet-ibeacon" in ids(swappedWifi))
        assertFalse("Tesla stays off iBeacon", "fleet-ibeacon" in ids(tesla))
        assertTrue("Tesla still matches", "fleet-tesla" in ids(tesla))
    }

    @Test
    fun catalog123AddsConcept2AndKeiser() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(2, ADDED_IN_V123.size)
        assertEquals(ADDED_IN_V123.toSet(), stock.map { it.id }.filter { it in ADDED_IN_V123 }.toSet())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V123.forEach { id ->
            val row = stock.single { it.id == id }
            assertEquals(id, SignatureClass.HOME, row.kind)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertTrue(id, row.decode == null)
            assertFalse(id, id in watched)
            assertFalse(id, Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val concept = stock.single { it.id == "fleet-concept2" }
        val keiser = stock.single { it.id == "fleet-keiser" }
        assertEquals(
            listOf("PM5" to RadioKind.BLE, "PM5 *" to RadioKind.BLE),
            concept.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text to it.radio },
        )
        assertEquals(
            "CE060000-43E5-11E4-916C-0800200C9A66",
            concept.rules.single { it.kind == RuleKind.SERVICE_UUID }.text,
        )
        assertTrue(concept.rules.all { it.radio == RadioKind.BLE })
        assertFalse(concept.rules.any { it.companyId != 0 })
        assertEquals(0x0102, keiser.rules.single { it.kind == RuleKind.MANUFACTURER_ID }.companyId)
        assertEquals(RadioKind.BLE, keiser.rules.single { it.kind == RuleKind.MANUFACTURER_ID }.radio)
        assertEquals(
            listOf("M3iS*" to RadioKind.BLE, "M3i#*" to RadioKind.BLE),
            keiser.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text to it.radio },
        )
        assertFalse(keiser.rules.any { it.text == "M3" || it.text == "M3*" || it.text == "M3i*" })

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            serviceUuids: List<String> = emptyList(),
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val mac = "02:11:22:33:92:%02X".format(n)
            return if (wifiName != null) {
                wifi(mac, wifiName).copy(
                    manufacturerId = manufacturerId,
                    facts = if (manufacturerId == null) {
                        RadioFacts()
                    } else {
                        RadioFacts(mfgRecords = listOf(MfgRecord(manufacturerId, "")))
                    },
                )
            } else {
                ble(name, manufacturerId, serviceUuids = serviceUuids).copy(key = "BLE:$mac", mac = mac)
            }
        }
        val pm5 = heard(name = "PM5")
        val serial = heard(name = "PM5 430343693")
        val example = heard(name = "PM5 430000000")
        val joined = heard(name = "PM55")
        val hyphen = heard(name = "PM5-430")
        val short = heard(name = "PM")
        val pm5Wifi = heard(wifiName = "PM5 430343693")
        val discovery = heard(serviceUuids = listOf("CE060000-43E5-11E4-916C-0800200C9A66"))
        val rowing = heard(serviceUuids = listOf("CE060030-43E5-11E4-916C-0800200C9A66"))
        val ftms = heard(serviceUuids = listOf("1826"))
        val keiserId = heard(manufacturerId = 0x0102)
        val keiserNamed = heard(name = "M3", manufacturerId = 0x0102)
        val swapped = heard(manufacturerId = 0x0201)
        val bareM3 = heard(name = "M3")
        val bareM3i = heard(name = "M3i")
        val studio = heard(name = "M3iS12")
        val converter = heard(name = "M3i#000")
        val studioWifi = heard(wifiName = "M3iS12")
        val idWifi = heard(wifiName = "Keiser", manufacturerId = 0x0102)
        val ifit = heard(manufacturerId = 0x01A5)

        val hits = SignatureEngine().match(
            listOf(
                pm5, serial, example, joined, hyphen, short, pm5Wifi,
                discovery, rowing, ftms,
                keiserId, keiserNamed, swapped, bareM3, bareM3i, studio, converter,
                studioWifi, idWifi, ifit,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertTrue("PM5", "fleet-concept2" in ids(pm5))
        assertTrue("PM5 serial", "fleet-concept2" in ids(serial))
        assertTrue("PM5 example", "fleet-concept2" in ids(example))
        assertFalse("PM55", "fleet-concept2" in ids(joined))
        assertFalse("PM5 hyphen", "fleet-concept2" in ids(hyphen))
        assertFalse("PM", "fleet-concept2" in ids(short))
        assertFalse("PM5 Wi-Fi", "fleet-concept2" in ids(pm5Wifi))
        assertTrue("discovery service", "fleet-concept2" in ids(discovery))
        assertFalse("rowing service", "fleet-concept2" in ids(rowing))
        assertFalse("FTMS", "fleet-concept2" in ids(ftms))
        assertFalse("FTMS is not Keiser", "fleet-keiser" in ids(ftms))
        assertTrue("Keiser company id", "fleet-keiser" in ids(keiserId))
        assertTrue("Keiser named id", "fleet-keiser" in ids(keiserNamed))
        assertFalse("swapped company id", "fleet-keiser" in ids(swapped))
        assertFalse("bare M3", "fleet-keiser" in ids(bareM3))
        assertFalse("bare M3i", "fleet-keiser" in ids(bareM3i))
        assertTrue("M3iS", "fleet-keiser" in ids(studio))
        assertTrue("M3i#", "fleet-keiser" in ids(converter))
        assertFalse("M3iS Wi-Fi", "fleet-keiser" in ids(studioWifi))
        assertFalse("Keiser id on Wi-Fi", "fleet-keiser" in ids(idWifi))
        assertFalse("iFIT is not Concept2", "fleet-concept2" in ids(ifit))
        assertFalse("iFIT is not Keiser", "fleet-keiser" in ids(ifit))
        assertTrue("iFIT still matches", "fleet-ifit" in ids(ifit))
    }

    @Test
    fun catalog124AddsLifeFitness() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-life-fitness"), ADDED_IN_V124)
        val row = stock.single { it.id == "fleet-life-fitness" }
        assertEquals("Life Fitness", row.name)
        assertEquals(SignatureClass.HOME, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertTrue(row.decode == null)
        assertFalse("fleet-life-fitness" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertEquals("LF1" + "?".repeat(15), row.rules.single().text)
        assertEquals(RuleKind.NAME_GLOB, row.rules.single().kind)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertEquals(0, row.rules.single().companyId)

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            serviceUuids: List<String> = emptyList(),
            wifiName: String? = null,
            mac: String? = null,
        ): Sighting {
            n += 1
            val address = mac ?: "02:11:22:33:93:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name, manufacturerId, serviceUuids = serviceUuids).copy(key = "BLE:$address", mac = address)
            }
        }
        val gym = heard(name = "LF1BC25F019EC9F089")
        val lower = heard(name = "lf1b01f81d12345094")
        val bare = heard(name = "LF1")
        val short = heard(name = "LF1B01F81D1234509")
        val long = heard(name = "LF1BC25F019EC9F089X")
        val otherPrefix = heard(name = "LF2BC25F019EC9F089")
        val wifiName = heard(wifiName = "LF1BC25F019EC9F089")
        val facility = heard(wifiName = "LFwireless")
        val ftms = heard(serviceUuids = listOf("1826"), mac = "B0:1F:81:D0:10:81")
        val apple = heard(serviceUuids = listOf("FE13"))
        val namedServices = heard(
            name = "LF1BC25F019EC9F089",
            serviceUuids = listOf("1826", "FE13"),
        )
        val ownBlock = heard(mac = "48:82:44:00:00:01")
        val ifit = heard(manufacturerId = 0x01A5)

        val hits = SignatureEngine().match(
            listOf(
                gym, lower, bare, short, long, otherPrefix, wifiName, facility,
                ftms, apple, namedServices, ownBlock, ifit,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-life-fitness"), ids(gym))
        assertEquals(setOf("fleet-life-fitness"), ids(lower))
        assertEquals(setOf("fleet-life-fitness"), ids(namedServices))
        assertFalse("LF1", "fleet-life-fitness" in ids(bare))
        assertFalse("fourteen more", "fleet-life-fitness" in ids(short))
        assertFalse("sixteen more", "fleet-life-fitness" in ids(long))
        assertFalse("LF2", "fleet-life-fitness" in ids(otherPrefix))
        assertFalse("Wi-Fi name", "fleet-life-fitness" in ids(wifiName))
        assertFalse("LFwireless", "fleet-life-fitness" in ids(facility))
        assertFalse("FTMS", "fleet-life-fitness" in ids(ftms))
        assertFalse("Apple member UUID", "fleet-life-fitness" in ids(apple))
        assertFalse("Life Fitness address block", "fleet-life-fitness" in ids(ownBlock))
        assertFalse("iFIT", "fleet-life-fitness" in ids(ifit))
        assertTrue("iFIT still matches", "fleet-ifit" in ids(ifit))
    }

    @Test
    fun catalog125AddsRainBirdAndTheTwoNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-rain-bird"), ADDED_IN_V125)
        val row = stock.single { it.id == "fleet-rain-bird" }
        assertEquals("Rain Bird", row.name)
        assertEquals(SignatureClass.HOME, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertTrue(row.decode == null)
        assertFalse("fleet-rain-bird" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertEquals("RAINBIRD*", row.rules.single().text)
        assertEquals(RuleKind.NAME_GLOB, row.rules.single().kind)
        assertEquals(RadioKind.WIFI, row.rules.single().radio)
        assertEquals(0, row.rules.single().companyId)

        val sony = stock.single { it.id == "fleet-sony" }
        assertEquals(
            listOf("Sony", "WH-1000", "WF-1000", "WH-CH", "WH-XB", "ULT WEAR"),
            sony.rules.filter { it.kind == RuleKind.NAME_CONTAINS }.map { it.text },
        )
        assertTrue(sony.rules.all { it.kind != RuleKind.NAME_CONTAINS || it.radio == RadioKind.BLE })
        assertTrue(sony.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x012D })
        assertTrue(sony.notes.startsWith("Sony headphones, TV, or camera."))
        assertFalse(sony.notes.contains("WH-CH"))

        val tv = stock.single { it.id == "fleet-samsung-tv" }
        assertEquals(
            "Samsung TV, soundbar, or Smart Monitor from the setup name. The name starts with [TV], [AV], or [Monitor] Samsung, or it says QLED, The Frame, Crystal UHD, CU7000, CU8000, Business TV, Hotel TV, or Smart Monitor. Phones, watches, and buds share Samsung's company id, so this row uses the name. Manufacturer data that starts with 4204 is a TV or soundbar.",
            tv.notes,
        )
        assertTrue(tv.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "[TV]*" && it.radio == RadioKind.BLE })
        assertTrue(tv.rules.any {
            it.kind == RuleKind.NAME_CONTAINS && it.text == "Smart Monitor" && it.radio == RadioKind.BLE
        })
        assertTrue(tv.rules.none { it.radio == RadioKind.WIFI })
        assertTrue(tv.rules.none { it.kind == RuleKind.MANUFACTURER_ID })

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val address = "02:11:22:33:94:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name, manufacturerId).copy(key = "BLE:$address", mac = address)
            }
        }
        val headset = heard(name = "WH-CH720N")
        val lower = heard(name = "wh-ch520")
        val older = heard(name = "WH-1000XM5")
        val noHyphen = heard(name = "WHCH720N")
        val headsetWifi = heard(wifiName = "WH-CH720N")
        val monitor = heard(name = "32\" Smart Monitor M8")
        val qled = heard(name = "43\" QLED")
        val smart = heard(name = "Smart")
        val word = heard(name = "Monitor")
        val monitorWifi = heard(wifiName = "32\" Smart Monitor M8")
        val samsungId = heard(manufacturerId = 0x0075)
        val controller = heard(wifiName = "RAINBIRD817920")
        val lnk = heard(wifiName = "RainBird-lnk2")
        val exact = heard(wifiName = "RAINBIRD")
        val controllerBle = heard(name = "RAINBIRD817920")
        val middle = heard(wifiName = "NOTRAINBIRD")

        val hits = SignatureEngine().match(
            listOf(
                headset, lower, older, noHyphen, headsetWifi, monitor, qled, smart, word,
                monitorWifi, samsungId, controller, lnk, exact, controllerBle, middle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-sony"), ids(headset))
        assertEquals(setOf("fleet-sony"), ids(lower))
        assertTrue("WH-1000", "fleet-sony" in ids(older))
        assertFalse("WHCH", "fleet-sony" in ids(noHyphen))
        assertFalse("WH-CH Wi-Fi", "fleet-sony" in ids(headsetWifi))
        assertEquals(setOf("fleet-samsung-tv"), ids(monitor))
        assertTrue("QLED", "fleet-samsung-tv" in ids(qled))
        assertFalse("Smart", "fleet-samsung-tv" in ids(smart))
        assertFalse("Monitor", "fleet-samsung-tv" in ids(word))
        assertFalse("Smart Monitor Wi-Fi", "fleet-samsung-tv" in ids(monitorWifi))
        assertFalse("Samsung company id", "fleet-samsung-tv" in ids(samsungId))
        assertEquals(setOf("fleet-rain-bird"), ids(controller))
        assertEquals(setOf("fleet-rain-bird"), ids(lnk))
        assertEquals(setOf("fleet-rain-bird"), ids(exact))
        assertFalse("RAINBIRD Bluetooth", "fleet-rain-bird" in ids(controllerBle))
        assertFalse("RAINBIRD in the middle", "fleet-rain-bird" in ids(middle))
        assertFalse("Sony is not Rain Bird", "fleet-rain-bird" in ids(headset))
        assertFalse("monitor is not Rain Bird", "fleet-rain-bird" in ids(controllerBle))
    }

    @Test
    fun catalog126AddsTwoRowsAndThreeNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-rockford-fosgate", "fleet-veepeak"), ADDED_IN_V126)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V126.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.decode == null)
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
            assertEquals(1, row.rules.size)
            assertEquals(RuleKind.NAME_GLOB, row.rules.single().kind)
            assertEquals(RadioKind.BLE, row.rules.single().radio)
            assertEquals(0, row.rules.single().companyId)
        }
        val rockford = stock.single { it.id == "fleet-rockford-fosgate" }
        assertEquals("Rockford Fosgate", rockford.name)
        assertEquals(SignatureClass.AUDIO, rockford.kind)
        assertEquals("PMX-1", rockford.rules.single().text)
        val veepeak = stock.single { it.id == "fleet-veepeak" }
        assertEquals("Veepeak", veepeak.name)
        assertEquals(SignatureClass.VEHICLE, veepeak.kind)
        assertEquals("VEEPEAK", veepeak.rules.single().text)

        val sony = stock.single { it.id == "fleet-sony" }
        assertEquals(
            listOf("WF-C*" to RadioKind.BLE, "LE_WF-C*" to RadioKind.BLE),
            sony.rules.filter { it.text.contains("WF-C") }.map { it.text to it.radio },
        )
        assertTrue(sony.rules.filter { it.text.contains("WF-C") }.all { it.kind == RuleKind.NAME_GLOB })
        assertTrue(sony.notes.startsWith("Sony headphones, TV, or camera."))

        val tv = stock.single { it.id == "fleet-samsung-tv" }
        assertTrue(tv.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "*Hotel TV*" && it.radio == RadioKind.BLE
        })
        assertTrue(tv.notes.contains("Hotel TV"))
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(tv.notes))

        val epson = stock.single { it.id == "fleet-epson" }
        assertTrue(epson.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "XP-* Series" && it.radio == RadioKind.BLE
        })
        assertFalse(epson.rules.any { it.text.contains("EPSON-XP") })
        assertFalse(epson.rules.any { it.radio == RadioKind.WIFI && it.text.startsWith("XP-") })
        assertTrue(epson.notes.contains("Expression"))
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(epson.notes))

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val address = "02:11:22:33:95:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name, manufacturerId).copy(key = "BLE:$address", mac = address)
            }
        }
        val buds = heard(name = "LE_WF-C710N")
        val budsPlain = heard(name = "WF-C710N")
        val budsLower = heard(name = "le_wf-c500")
        val older = heard(name = "WH-1000XM5")
        val onEar = heard(name = "WH-CH720N")
        val budsWifi = heard(wifiName = "LE_WF-C710N")
        val workforce = heard(name = "EPSON-WF-C5790")
        val hotel = heard(name = "55\" Hotel TV HU6000F")
        val hotel2 = heard(name = "55\" Hotel TV HU8000F")
        val hotelOnly = heard(name = "Hotel")
        val tvOnly = heard(name = "TV")
        val business = heard(name = "55\" Business TV")
        val hotelWifi = heard(wifiName = "55\" Hotel TV HU6000F")
        val expression = heard(name = "XP-4200 Series")
        val expressionLower = heard(name = "xp-4200 series")
        val expressionShort = heard(name = "XP-4200")
        val expressionWifi = heard(wifiName = "XP-4200 Series")
        val expressionWide = heard(name = "EPSON-XP-4200 Series")
        val tank = heard(name = "ET-2800 Series")
        val head = heard(name = "PMX-1")
        val headLower = heard(name = "pmx-1")
        val headOther = heard(name = "PMX-10")
        val headTail = heard(name = "PMX-1 extra")
        val headWifi = heard(wifiName = "PMX-1")
        val soundmax = heard(manufacturerId = 0x06A9)
        val rockfordId = heard(manufacturerId = 0x03F8)
        val obd = heard(name = "VEEPEAK")
        val obdLower = heard(name = "veepeak")
        val obdTail = heard(name = "VEEPEAK-OBD")
        val generic = heard(name = "OBDII")
        val obdWifi = heard(wifiName = "VEEPEAK")

        val hits = SignatureEngine().match(
            listOf(
                buds, budsPlain, budsLower, older, onEar, budsWifi, workforce,
                hotel, hotel2, hotelOnly, tvOnly, business, hotelWifi,
                expression, expressionLower, expressionShort, expressionWifi, expressionWide, tank,
                head, headLower, headOther, headTail, headWifi, soundmax, rockfordId,
                obd, obdLower, obdTail, generic, obdWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-sony"), ids(buds))
        assertEquals(setOf("fleet-sony"), ids(budsPlain))
        assertEquals(setOf("fleet-sony"), ids(budsLower))
        assertTrue("WH-1000", "fleet-sony" in ids(older))
        assertTrue("WH-CH", "fleet-sony" in ids(onEar))
        assertFalse("WF-C Wi-Fi", "fleet-sony" in ids(budsWifi))
        assertTrue("WorkForce stays Epson", "fleet-epson" in ids(workforce))
        assertFalse("WorkForce is not Sony", "fleet-sony" in ids(workforce))
        assertEquals(setOf("fleet-samsung-tv"), ids(hotel))
        assertEquals(setOf("fleet-samsung-tv"), ids(hotel2))
        assertFalse("Hotel", "fleet-samsung-tv" in ids(hotelOnly))
        assertFalse("TV", "fleet-samsung-tv" in ids(tvOnly))
        assertTrue("Business TV", "fleet-samsung-tv" in ids(business))
        assertFalse("Hotel TV Wi-Fi", "fleet-samsung-tv" in ids(hotelWifi))
        assertEquals(setOf("fleet-epson"), ids(expression))
        assertEquals(setOf("fleet-epson"), ids(expressionLower))
        assertFalse("XP without Series", "fleet-epson" in ids(expressionShort))
        assertFalse("XP Wi-Fi", "fleet-epson" in ids(expressionWifi))
        assertFalse("EPSON-XP", "fleet-epson" in ids(expressionWide))
        assertTrue("EcoTank", "fleet-epson" in ids(tank))
        assertEquals(setOf("fleet-rockford-fosgate"), ids(head))
        assertEquals(setOf("fleet-rockford-fosgate"), ids(headLower))
        assertFalse("PMX-10", "fleet-rockford-fosgate" in ids(headOther))
        assertFalse("PMX-1 tail", "fleet-rockford-fosgate" in ids(headTail))
        assertFalse("PMX-1 Wi-Fi", "fleet-rockford-fosgate" in ids(headWifi))
        assertFalse("Soundmax company id", "fleet-rockford-fosgate" in ids(soundmax))
        assertFalse("Rockford company id", "fleet-rockford-fosgate" in ids(rockfordId))
        assertEquals(setOf("fleet-veepeak"), ids(obd))
        assertEquals(setOf("fleet-veepeak"), ids(obdLower))
        assertFalse("VEEPEAK tail", "fleet-veepeak" in ids(obdTail))
        assertFalse("OBDII", "fleet-veepeak" in ids(generic))
        assertFalse("VEEPEAK Wi-Fi", "fleet-veepeak" in ids(obdWifi))
    }

    @Test
    fun catalog127AddsTheCut() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(41, ADDED_IN_V127.size)
        assertEquals(ADDED_IN_V127, ADDED_IN_V127.distinct())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        ADDED_IN_V127.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, id == "fleet-ecoflow" || row.decode == null)
            assertFalse(id, id in watched)
            assertFalse(id, hexNote.containsMatchIn(row.notes))
            assertTrue(id, row.notes.isNotBlank())
        }
        listOf("fleet-ceretone", "fleet-widex", "fleet-omnipod").forEach { id ->
            assertTrue(id, stock.single { it.id == id }.notes.contains("Pattern match, not a person"))
        }

        fun bleGlob(text: String) = MatchRule(RuleKind.NAME_GLOB, text = text, radio = RadioKind.BLE)
        fun wifiGlob(text: String) = MatchRule(RuleKind.NAME_GLOB, text = text, radio = RadioKind.WIFI)
        fun bleMfg(company: Int) = MatchRule(RuleKind.MANUFACTURER_ID, companyId = company, radio = RadioKind.BLE)
        fun bleUuid(text: String) = MatchRule(RuleKind.SERVICE_UUID, text = text, radio = RadioKind.BLE)
        fun bleMfgData(company: Int, prefix: String) =
            MatchRule(RuleKind.MANUFACTURER_DATA, companyId = company, dataPrefixHex = prefix, radio = RadioKind.BLE)
        fun expect(id: String, name: String, kind: SignatureClass, rules: List<MatchRule>) {
            val row = stock.single { it.id == id }
            assertEquals(id, name, row.name)
            assertEquals(id, kind, row.kind)
            assertEquals(id, rules, row.rules)
        }
        expect("fleet-komatsu", "Komatsu", SignatureClass.VEHICLE, listOf(wifiGlob("HM400-5-*")))
        expect("fleet-caterpillar", "Caterpillar", SignatureClass.VEHICLE, listOf(bleGlob("CATBTNT-*")))
        expect("fleet-fixd", "FIXD", SignatureClass.VEHICLE, listOf(bleGlob("FIXD")))
        expect("fleet-equipmentshare", "EquipmentShare", SignatureClass.VEHICLE, listOf(wifiGlob("EquipmentShare *")))
        expect("fleet-banks", "Banks", SignatureClass.VEHICLE, listOf(bleGlob("Pedal Monster*"), bleGlob("iDash *")))
        expect("fleet-furrion", "Furrion", SignatureClass.VEHICLE, listOf(bleGlob("DV3300-*")))
        expect("fleet-cfmoto", "CFMOTO", SignatureClass.VEHICLE, listOf(bleGlob("CFMOTO-*")))
        expect("fleet-kenwood-dashcam", "Kenwood dashcam", SignatureClass.VEHICLE, listOf(bleGlob("DRV-A*")))
        expect("fleet-ingenico", "Ingenico", SignatureClass.HOME, listOf(bleGlob("MOB55-*")))
        expect("fleet-stripe", "Stripe", SignatureClass.HOME, listOf(bleGlob("STRM2*")))
        expect("fleet-exfo", "EXFO", SignatureClass.OTHER, listOf(bleGlob("FIP-500-*")))
        expect("fleet-onset", "Onset", SignatureClass.HOME, listOf(bleMfg(0x00C5)))
        expect(
            "fleet-teltonika",
            "Teltonika",
            SignatureClass.ISP,
            listOf(
                wifiGlob("RUT95?_????"),
                wifiGlob("RUT24?_????"),
                wifiGlob("RUTX??_????*"),
                wifiGlob("RUT_????_2G"),
                wifiGlob("RUT_????_5G"),
            ),
        )
        expect("fleet-blink", "Blink", SignatureClass.CAMERA, listOf(wifiGlob("BLINK-????")))
        expect("fleet-ceretone", "Ceretone", SignatureClass.HEALTH, listOf(bleGlob("Ceretone *")))
        expect("fleet-widex", "Widex", SignatureClass.HEALTH, listOf(bleMfg(0x01E0), bleGlob("COM-DEX *")))
        expect("fleet-fi", "Fi", SignatureClass.FINDER, listOf(bleGlob("Fi-FC*")))
        expect(
            "fleet-pit-boss",
            "Pit Boss",
            SignatureClass.HOME,
            listOf(bleGlob("PBL3-*"), bleGlob("PBM-*"), bleGlob("PBM2-*"), bleGlob("PBT-*"), bleGlob("PBG-*")),
        )
        expect(
            "fleet-enphase",
            "Enphase",
            SignatureClass.HOME,
            listOf(wifiGlob("Enpower/*"), wifiGlob("Envoy /*"), wifiGlob("Encharg/*")),
        )
        expect("fleet-modern-forms", "Modern Forms", SignatureClass.HOME, listOf(wifiGlob("ModernFormsFan_*")))
        expect("fleet-sleep-number", "Sleep Number", SignatureClass.HOME, listOf(bleGlob("Smart bed *")))
        expect(
            "fleet-anker-solix",
            "Anker SOLIX",
            SignatureClass.HOME,
            listOf(bleGlob("SOLIX *"), bleGlob("Anker SOLIX*")),
        )
        expect(
            "fleet-ecoflow",
            "EcoFlow",
            SignatureClass.HOME,
            listOf(bleGlob("EF-R3*"), bleMfgData(0xB5B5, "13")),
        )
        expect("fleet-thermopro", "ThermoPro", SignatureClass.HOME, listOf(bleGlob("TP35* (*)")))
        expect("fleet-isotunes", "ISOtunes", SignatureClass.AUDIO, listOf(bleGlob("ISOtunes *")))
        expect("fleet-altec", "Altec", SignatureClass.AUDIO, listOf(bleGlob("al hydra*")))
        expect("fleet-yamaha-av", "Yamaha AV", SignatureClass.AUDIO, listOf(bleGlob("YamahaAV*")))
        expect("fleet-openpath", "Openpath", SignatureClass.LOCK, listOf(bleUuid("FE04")))
        expect("fleet-omnipod", "Omnipod", SignatureClass.HEALTH, listOf(bleMfg(0x0360)))
        expect("fleet-cycliq", "Cycliq", SignatureClass.CAMERA, listOf(bleGlob("FLY12_*")))
        expect("fleet-night-owl", "Night Owl", SignatureClass.CAMERA, listOf(wifiGlob("NVR????????????")))
        expect(
            "fleet-philips-hue",
            "Philips Hue",
            SignatureClass.HOME,
            listOf(bleUuid("FE0F"), bleGlob("Hue color lamp*"), bleGlob("Hue white*")),
        )
        expect("fleet-quietcool", "QuietCool", SignatureClass.HOME, listOf(bleGlob("ATTICFAN_*")))
        expect("fleet-winix", "Winix", SignatureClass.HOME, listOf(wifiGlob("AT_401_WIN_*")))
        expect(
            "fleet-brother",
            "Brother",
            SignatureClass.HOME,
            listOf(
                wifiGlob("DIRECT-??MFC-*"),
                wifiGlob("DIRECT-?????_QL-1110NWB"),
                bleGlob("RJ-4230B_*"),
            ),
        )
        expect(
            "fleet-scansnap",
            "ScanSnap",
            SignatureClass.HOME,
            listOf(wifiGlob("iX500-*"), wifiGlob("iX1600-*")),
        )
        expect("fleet-kodak-instant", "Kodak", SignatureClass.HOME, listOf(bleGlob("Kodak Instant-*")))
        expect("fleet-dbit", "Dbit", SignatureClass.ISP, listOf(wifiGlob("Dbit_2.4G_*"), wifiGlob("Dbit_5G_*")))
        expect("fleet-ryoko", "Ryoko", SignatureClass.ISP, listOf(wifiGlob("Ryoko_????")))
        expect("fleet-razer", "Razer", SignatureClass.AUDIO, listOf(bleGlob("Razer *")))
        expect(
            "fleet-ion-audio",
            "ION Audio",
            SignatureClass.AUDIO,
            listOf(bleGlob("Total PA *"), bleGlob("Power Glow 300_Ble")),
        )

        val motive = stock.single { it.id == "fleet-motive" }
        assertTrue(motive.rules.any { it.text == "ADBV32*" && it.kind == RuleKind.NAME_GLOB && it.radio == RadioKind.BLE })
        assertTrue(motive.rules.any { it.text == "ADBV52JG??????" && it.kind == RuleKind.NAME_GLOB && it.radio == RadioKind.BLE })
        assertFalse(motive.rules.any { it.text == "ADBV*" || it.text == "ADBV52*" || it.text.equals("FC70", true) })
        assertTrue(motive.notes.contains("ADBV52JG"))
        val garmin = stock.single { it.id == "fleet-garmin" }
        assertTrue(garmin.rules.any { it.text == "BLE_dēzl*" && it.radio == RadioKind.BLE })
        assertTrue(garmin.rules.any { it.text == "BLE_dezl*" && it.radio == RadioKind.BLE })
        assertFalse(garmin.rules.any { it.text.contains("AA745BE2", true) })
        val whoop = stock.single { it.id == "fleet-whoop" }
        assertTrue(whoop.rules.any { it.text == "WBB5CP*" && it.radio == RadioKind.BLE })
        assertFalse(whoop.rules.any { it.text.contains("11500001", true) })
        val sony = stock.single { it.id == "fleet-sony" }
        assertEquals(
            listOf("WH-XB" to RuleKind.NAME_CONTAINS, "ULT WEAR" to RuleKind.NAME_CONTAINS),
            sony.rules.filter { it.text == "WH-XB" || it.text == "ULT WEAR" }.map { it.text to it.kind },
        )
        assertTrue(sony.rules.filter { it.text == "WH-XB" || it.text == "ULT WEAR" }.all { it.radio == RadioKind.BLE })
        val dexcom = stock.single { it.id == "fleet-dexcom" }
        assertTrue(dexcom.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x00D0 && it.radio == RadioKind.BLE })
        assertTrue(dexcom.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text == "FEBC" && it.radio == RadioKind.BLE })
        assertTrue(dexcom.rules.any { it.text == "DXCM??" && it.radio == RadioKind.BLE })
        assertTrue(dexcom.notes.contains("not a patient"))
        assertFalse(hexNote.containsMatchIn(dexcom.notes))
        val victron = stock.single { it.id == "fleet-victron" }
        assertTrue(victron.rules.any { it.text == "venus-HQ*" && it.radio == RadioKind.WIFI })
        assertFalse(victron.rules.any { it.text.contains("CD54C012", true) })
        val calix = stock.single { it.id == "fleet-calix" }
        assertEquals(
            listOf("CXNK????????*" to RadioKind.WIFI),
            calix.rules.filter { it.kind == RuleKind.NAME_GLOB }.map { it.text to it.radio },
        )
        val honeywell = stock.single { it.id == "fleet-honeywell-home" }
        assertTrue(honeywell.rules.any { it.text == "NewThermostat_??????" && it.radio == RadioKind.WIFI })
        assertFalse(honeywell.rules.any { it.kind == RuleKind.OUI })
        val ford = stock.single { it.id == "fleet-ford" }
        assertTrue(ford.rules.any { it.text == "SYNC_????????" && it.radio == RadioKind.WIFI })
        assertFalse(ford.rules.any { it.kind == RuleKind.OUI })
        val samsung = stock.single { it.id == "fleet-samsung-appliance" }
        assertTrue(samsung.rules.any { it.text == "[washer]*" && it.radio == RadioKind.WIFI })
        assertTrue(samsung.rules.any { it.text == "[dryer]*" && it.radio == RadioKind.WIFI })
        assertTrue(samsung.rules.any { it.text == "Bespoke Refrig*" && it.radio == RadioKind.BLE })
        assertTrue(samsung.rules.any { it.text == "Bespoke Family*" && it.radio == RadioKind.BLE })
        assertFalse(samsung.rules.any { it.companyId == 0x0075 || it.text == "Washer*" || it.text == "Dryer*" })
        val lg = stock.single { it.id == "fleet-lg-appliance" }
        assertTrue(lg.rules.any { it.text == "LG S20A*" && it.radio == RadioKind.BLE && it.kind == RuleKind.NAME_GLOB })
        assertTrue(lg.notes.contains("LG S20A"))
        assertFalse(lg.rules.any { it.companyId == 0x00C4 || it.text.contains("LG S??") })
        val veepeak = stock.single { it.id == "fleet-veepeak" }
        assertEquals("VEEPEAK", veepeak.rules.single().text)
        assertFalse(stock.any { fleet -> fleet.rules.any { it.text == "VEEPEAK*" } })
        val verizon = stock.single { it.id == "fleet-verizon" }
        assertTrue(verizon.rules.any { it.text == "FWA_??????" && it.radio == RadioKind.WIFI })
        assertFalse(verizon.rules.any { it.text == "FWA_*" || it.text == "FWA_SPX*" })
        val unifi = stock.single { it.id == "fleet-unifi" }
        val unifiAp = stock.single { it.id == "fleet-unifi-ap" }
        listOf(unifi, unifiAp).forEach { row ->
            assertFalse(row.rules.any {
                it.text.contains("73B08668", true) ||
                    it.text.contains("D83B80E3", true) ||
                    it.text.contains("B4BD9342", true)
            })
        }
        val epson = stock.single { it.id == "fleet-epson" }
        assertFalse(epson.rules.any { it.companyId == 0x0040 || it.text.contains("802A0000", true) })
        val bannedCompany = setOf(
            0x0040, 0x0059, 0x010D, 0x01E3, 0x02AB, 0x052D, 0x060F, 0x068E,
            0x07E0, 0x0AEB, 0x0D8C, 0xA55A, 0xDD02,
        )
        assertFalse(stock.any { fleet ->
            fleet.rules.any { rule ->
                rule.companyId in bannedCompany &&
                    !(rule.companyId == 0x0059 &&
                        rule.kind == RuleKind.MANUFACTURER_DATA &&
                        rule.dataPrefixHex.equals("545552424F484D49", true))
            }
        })
        val bannedText = listOf(
            "73B08668", "D83B80E3", "B4BD9342", "802A0000", "AA745BE2",
            "11500001", "CD54C012", "57B40001", "945CA2B0",
        )
        stock.forEach { fleet ->
            fleet.rules.forEach { rule ->
                bannedText.forEach { token ->
                    assertFalse("${fleet.id} $token", rule.text.contains(token, true))
                }
            }
        }
        assertTrue(stock.any { it.id == "fleet-kenwood-khs-55bt" })
        assertFalse(stock.single { it.id == "fleet-kenwood-dashcam" }.rules.any { it.text.contains("KHS") })

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            wifiName: String? = null,
            serviceUuids: List<String> = emptyList(),
        ): Sighting {
            n += 1
            val address = "02:11:22:33:A7:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name, manufacturerId, serviceUuids = serviceUuids).copy(key = "BLE:$address", mac = address)
            }
        }
        data class Probe(val label: String, val radio: Sighting, val fleet: String, val hit: Boolean)
        val probes = listOf(
            Probe("Komatsu", heard(wifiName = "HM400-5-12"), "fleet-komatsu", true),
            Probe("Komatsu Bluetooth", heard(name = "HM400-5-12"), "fleet-komatsu", false),
            Probe("Caterpillar", heard(name = "CATBTNT-1"), "fleet-caterpillar", true),
            Probe("Caterpillar company", heard(manufacturerId = 0x01E3), "fleet-caterpillar", false),
            Probe("FIXD", heard(name = "FIXD"), "fleet-fixd", true),
            Probe("fixd lower", heard(name = "fixd"), "fleet-fixd", true),
            Probe("FIXD tail", heard(name = "FIXD-OBD"), "fleet-fixd", false),
            Probe("FIXD glued", heard(name = "FIXD1"), "fleet-fixd", false),
            Probe("FIXD Wi-Fi", heard(wifiName = "FIXD"), "fleet-fixd", false),
            Probe("EquipmentShare", heard(wifiName = "EquipmentShare 434953"), "fleet-equipmentshare", true),
            Probe("Equipmentshare", heard(wifiName = "Equipmentshare 434953"), "fleet-equipmentshare", true),
            Probe("EquipmentShare exact", heard(wifiName = "EquipmentShare"), "fleet-equipmentshare", false),
            Probe("EquipmentShare glued", heard(wifiName = "EquipmentShare434953"), "fleet-equipmentshare", false),
            Probe("Pedal Monster", heard(name = "Pedal Monster 1"), "fleet-banks", true),
            Probe("iDash", heard(name = "iDash 1.0"), "fleet-banks", true),
            Probe("PedalMonster", heard(name = "PedalMonster1"), "fleet-banks", false),
            Probe("iDash glued", heard(name = "iDash1"), "fleet-banks", false),
            Probe("Nordic on Banks", heard(manufacturerId = 0x0059), "fleet-banks", false),
            Probe("Furrion", heard(name = "DV3300-1"), "fleet-furrion", true),
            Probe("FURRION", heard(name = "FURRION-1"), "fleet-furrion", false),
            Probe("CFMOTO", heard(name = "CFMOTO-1"), "fleet-cfmoto", true),
            Probe("CFMOTO company", heard(manufacturerId = 0xA55A), "fleet-cfmoto", false),
            Probe("Kenwood dashcam", heard(name = "DRV-A501W"), "fleet-kenwood-dashcam", true),
            Probe("Kenwood dashcam is not the headset", heard(name = "KHS-55BT"), "fleet-kenwood-dashcam", false),
            Probe("Ingenico", heard(name = "MOB55-1"), "fleet-ingenico", true),
            Probe("Stripe", heard(name = "STRM2ABC"), "fleet-stripe", true),
            Probe("STRM short", heard(name = "STRM"), "fleet-stripe", false),
            Probe("BBPOS company", heard(manufacturerId = 0x02AB), "fleet-stripe", false),
            Probe("EXFO", heard(name = "FIP-500-1"), "fleet-exfo", true),
            Probe("EXFO company", heard(manufacturerId = 0x052D), "fleet-exfo", false),
            Probe("Onset", heard(manufacturerId = 0x00C5), "fleet-onset", true),
            Probe("HOBO name alone", heard(name = "HOBO"), "fleet-onset", false),
            Probe("RUT951", heard(wifiName = "RUT951_AB12"), "fleet-teltonika", true),
            Probe("RUT241", heard(wifiName = "RUT241_WXYZ"), "fleet-teltonika", true),
            Probe("RUTX", heard(wifiName = "RUTX50_ABCD"), "fleet-teltonika", true),
            Probe("RUTX tail", heard(wifiName = "RUTX50_ABCD-extra"), "fleet-teltonika", true),
            Probe("RUT 2G", heard(wifiName = "RUT_AB12_2G"), "fleet-teltonika", true),
            Probe("RUT 5G", heard(wifiName = "RUT_AB12_5G"), "fleet-teltonika", true),
            Probe("RUT short", heard(wifiName = "RUT95_AB12"), "fleet-teltonika", false),
            Probe("RUT 2G short", heard(wifiName = "RUT_AB1_2G"), "fleet-teltonika", false),
            Probe("Teltonika brand", heard(wifiName = "Teltonika_home"), "fleet-teltonika", false),
            Probe("Teltonika Bluetooth", heard(name = "RUT951_AB12"), "fleet-teltonika", false),
            Probe("Blink", heard(wifiName = "BLINK-AB12"), "fleet-blink", true),
            Probe("blink lower", heard(wifiName = "blink-ab12"), "fleet-blink", true),
            Probe("Blink short", heard(wifiName = "BLINK-ABC"), "fleet-blink", false),
            Probe("Blink long", heard(wifiName = "BLINK-ABCDE"), "fleet-blink", false),
            Probe("Blink Bluetooth", heard(name = "BLINK-AB12"), "fleet-blink", false),
            Probe("Ceretone", heard(name = "Ceretone Core"), "fleet-ceretone", true),
            Probe("Ceretone exact", heard(name = "Ceretone"), "fleet-ceretone", false),
            Probe("Widex company", heard(manufacturerId = 0x01E0), "fleet-widex", true),
            Probe("COM-DEX", heard(name = "COM-DEX 1"), "fleet-widex", true),
            Probe("COM-DEX exact", heard(name = "COM-DEX"), "fleet-widex", false),
            Probe("Fi", heard(name = "Fi-FC36A229077"), "fleet-fi", true),
            Probe("Fi UUID", heard(serviceUuids = listOf("57B40001-0000-1000-8000-00805F9B34FB")), "fleet-fi", false),
            Probe("PBL3", heard(name = "PBL3-1"), "fleet-pit-boss", true),
            Probe("PBM", heard(name = "PBM-1"), "fleet-pit-boss", true),
            Probe("PBM2", heard(name = "PBM2-1"), "fleet-pit-boss", true),
            Probe("PBT", heard(name = "PBT-1"), "fleet-pit-boss", true),
            Probe("PBG", heard(name = "PBG-1"), "fleet-pit-boss", true),
            Probe("PBA", heard(name = "PBA-1"), "fleet-pit-boss", false),
            Probe("Enpower", heard(wifiName = "Enpower/1"), "fleet-enphase", true),
            Probe("Envoy", heard(wifiName = "Envoy /1"), "fleet-enphase", true),
            Probe("Encharg", heard(wifiName = "Encharg/1"), "fleet-enphase", true),
            Probe("Enphase wide", heard(wifiName = "Enphase-1"), "fleet-enphase", false),
            Probe("Envoy glued", heard(wifiName = "Envoy/1"), "fleet-enphase", false),
            Probe("Modern Forms", heard(wifiName = "ModernFormsFan_1"), "fleet-modern-forms", true),
            Probe("Smart bed", heard(name = "Smart bed 360"), "fleet-sleep-number", true),
            Probe("Smart bed exact", heard(name = "Smart bed"), "fleet-sleep-number", false),
            Probe("Smartbed", heard(name = "Smartbed 1"), "fleet-sleep-number", false),
            Probe("SOLIX", heard(name = "SOLIX 1"), "fleet-anker-solix", true),
            Probe("SOLIX exact", heard(name = "SOLIX"), "fleet-anker-solix", false),
            Probe("SOLIX glued", heard(name = "SOLIX1"), "fleet-anker-solix", false),
            Probe("EcoFlow", heard(name = "EF-R3P"), "fleet-ecoflow", true),
            Probe("EcoFlow brand", heard(name = "EcoFlow River"), "fleet-ecoflow", false),
            Probe("ThermoPro S", heard(name = "TP358S (8417)"), "fleet-thermopro", true),
            Probe("ThermoPro 9", heard(name = "TP359 (7A96)"), "fleet-thermopro", true),
            Probe("ThermoPro bare", heard(name = "TP358S"), "fleet-thermopro", false),
            Probe("ThermoPro no space", heard(name = "TP358S(8417)"), "fleet-thermopro", false),
            Probe("ISOtunes", heard(name = "ISOtunes FREE"), "fleet-isotunes", true),
            Probe("ISOtunes exact", heard(name = "ISOtunes"), "fleet-isotunes", false),
            Probe("Altec", heard(name = "al hydrajolt 2.0"), "fleet-altec", true),
            Probe("al wide", heard(name = "al speaker"), "fleet-altec", false),
            Probe("Yamaha AV", heard(name = "YamahaAV1"), "fleet-yamaha-av", true),
            Probe("Yamaha bare", heard(name = "Yamaha"), "fleet-yamaha-av", false),
            Probe("Yamaha UUID", heard(serviceUuids = listOf("945CA2B0-0000-1000-8000-00805F9B34FB")), "fleet-yamaha-av", false),
            Probe("Openpath", heard(serviceUuids = listOf("FE04")), "fleet-openpath", true),
            Probe("Openpath name", heard(name = "Openpath"), "fleet-openpath", false),
            Probe("Omnipod", heard(manufacturerId = 0x0360), "fleet-omnipod", true),
            Probe("Omnipod UUID", heard(serviceUuids = listOf("00000000-0000-1000-8000-00805F9B34FB")), "fleet-omnipod", false),
            Probe("Cycliq", heard(name = "FLY12_1"), "fleet-cycliq", true),
            Probe("FLY6", heard(name = "FLY6_1"), "fleet-cycliq", false),
            Probe("Cycliq company", heard(manufacturerId = 0xDD02), "fleet-cycliq", false),
            Probe("Night Owl", heard(wifiName = "NVR123456789012"), "fleet-night-owl", true),
            Probe("Night Owl short", heard(wifiName = "NVR12345678901"), "fleet-night-owl", false),
            Probe("Night Owl long", heard(wifiName = "NVR1234567890123"), "fleet-night-owl", false),
            Probe("Night Owl Bluetooth", heard(name = "NVR123456789012"), "fleet-night-owl", false),
            Probe("Hue service", heard(serviceUuids = listOf("FE0F")), "fleet-philips-hue", true),
            Probe("Hue color", heard(name = "Hue color lamp 1"), "fleet-philips-hue", true),
            Probe("Hue white", heard(name = "Hue white lamp"), "fleet-philips-hue", true),
            Probe("Hue wide", heard(name = "Hue"), "fleet-philips-hue", false),
            Probe("Hue bulb", heard(name = "Hue bulb"), "fleet-philips-hue", false),
            Probe("Signify company", heard(manufacturerId = 0x060F), "fleet-philips-hue", false),
            Probe("Hue Wi-Fi", heard(wifiName = "Hue color lamp 1"), "fleet-philips-hue", false),
            Probe("QuietCool", heard(name = "ATTICFAN_1"), "fleet-quietcool", true),
            Probe("QuietCool Wi-Fi", heard(wifiName = "ATTICFAN_1"), "fleet-quietcool", false),
            Probe("Winix", heard(wifiName = "AT_401_WIN_1"), "fleet-winix", true),
            Probe("WINIX SMART", heard(wifiName = "WINIX SMART"), "fleet-winix", false),
            Probe("Brother", heard(wifiName = "DIRECT-12MFC-L3750"), "fleet-brother", true),
            Probe("Brother hyphen", heard(wifiName = "DIRECT-12-MFC-L3750"), "fleet-brother", false),
            Probe("Brother HL", heard(wifiName = "DIRECT-12HL-L2350"), "fleet-brother", false),
            Probe("Brother DCP", heard(wifiName = "DIRECT-12DCP-L2550"), "fleet-brother", false),
            Probe("Brother short", heard(wifiName = "DIRECT-1MFC-L3750"), "fleet-brother", false),
            Probe("ScanSnap", heard(wifiName = "iX500-home"), "fleet-scansnap", true),
            Probe("iX100", heard(wifiName = "iX100-home"), "fleet-scansnap", false),
            Probe("iX1500", heard(wifiName = "iX1500-home"), "fleet-scansnap", false),
            Probe("iX1600", heard(wifiName = "iX1600-home"), "fleet-scansnap", true),
            Probe("ScanSnap Bluetooth", heard(name = "iX500-home"), "fleet-scansnap", false),
            Probe("Kodak", heard(name = "Kodak Instant-1"), "fleet-kodak-instant", true),
            Probe("Dbit 2.4", heard(wifiName = "Dbit_2.4G_1"), "fleet-dbit", true),
            Probe("Dbit 5", heard(wifiName = "Dbit_5G_1"), "fleet-dbit", true),
            Probe("Ryoko", heard(wifiName = "Ryoko_AB12"), "fleet-ryoko", true),
            Probe("Ryoko short", heard(wifiName = "Ryoko_ABC"), "fleet-ryoko", false),
            Probe("Ryoko long", heard(wifiName = "Ryoko_ABCDE"), "fleet-ryoko", false),
            Probe("Razer", heard(name = "Razer Hammerhead"), "fleet-razer", true),
            Probe("Razer exact", heard(name = "Razer"), "fleet-razer", false),
            Probe("Razer glued", heard(name = "RazerHammerhead"), "fleet-razer", false),
            Probe("Razer company", heard(manufacturerId = 0x068E), "fleet-razer", false),
            Probe("Razer service", heard(serviceUuids = listOf("FD65")), "fleet-razer", false),
            Probe("ION", heard(name = "Total PA Live BLE"), "fleet-ion-audio", true),
            Probe("ION brand", heard(name = "ION Audio"), "fleet-ion-audio", false),
            Probe("Total PA exact", heard(name = "Total PA"), "fleet-ion-audio", false),
            Probe("Motive ADBV32", heard(name = "ADBV32ABC"), "fleet-motive", true),
            Probe("Motive ADBV52", heard(name = "ADBV52ABC"), "fleet-motive", false),
            Probe("Motive ADBV52JG", heard(name = "ADBV52JG123456"), "fleet-motive", true),
            Probe("Motive ADBV52JG short", heard(name = "ADBV52JG12345"), "fleet-motive", false),
            Probe("Motive ADBV52JG long", heard(name = "ADBV52JG1234567"), "fleet-motive", false),
            Probe("Motive ADBV52JG Wi-Fi", heard(wifiName = "ADBV52JG123456"), "fleet-motive", false),
            Probe("Motive ADBV32 Wi-Fi", heard(wifiName = "ADBV32ABC"), "fleet-motive", false),
            Probe("Motive FC70", heard(serviceUuids = listOf("FC70")), "fleet-motive", false),
            Probe("Dash cam", heard(wifiName = "Dash-0703"), "fleet-dash-cam", true),
            Probe("Dash cam letters", heard(wifiName = "dash-4967"), "fleet-dash-cam", true),
            Probe("Dash cam short", heard(wifiName = "Dash-070"), "fleet-dash-cam", false),
            Probe("Dash cam long", heard(wifiName = "Dash-07031"), "fleet-dash-cam", false),
            Probe("Dash cam underscore", heard(wifiName = "Dash_0703"), "fleet-dash-cam", false),
            Probe("Dash cam Bluetooth", heard(name = "Dash-0703"), "fleet-dash-cam", false),
            Probe("V100 dashcam", heard(wifiName = "V100_8DKFC302"), "fleet-v100-dashcam", true),
            Probe("V100 other", heard(wifiName = "V100_FCGE2502"), "fleet-v100-dashcam", true),
            Probe("V100 short", heard(wifiName = "V100_8DKFC30"), "fleet-v100-dashcam", false),
            Probe("V100 long", heard(wifiName = "V100_8DKFC3021"), "fleet-v100-dashcam", false),
            Probe("V100 hyphen", heard(wifiName = "V100-8DKFC302"), "fleet-v100-dashcam", false),
            Probe("V100 bare", heard(wifiName = "V100"), "fleet-v100-dashcam", false),
            Probe("Lingdu V100", heard(wifiName = "LNDU V100"), "fleet-v100-dashcam", false),
            Probe("V100 Bluetooth", heard(name = "V100_8DKFC302"), "fleet-v100-dashcam", false),
            Probe("dezl macron", heard(name = "BLE_dēzl123"), "fleet-garmin", true),
            Probe("dezl ascii", heard(name = "BLE_dezl123"), "fleet-garmin", true),
            Probe("dezl Wi-Fi", heard(wifiName = "BLE_dezl123"), "fleet-garmin", false),
            Probe("dezl UUID", heard(serviceUuids = listOf("AA745BE2-9025-4BF2-A318-91F3DBA2999F")), "fleet-garmin", false),
            Probe("WHOOP serial", heard(name = "WBB5CP123"), "fleet-whoop", true),
            Probe("WHOOP UUID", heard(serviceUuids = listOf("11500001-6215-11EE-8C99-0242AC120002")), "fleet-whoop", false),
            Probe("WH-XB", heard(name = "LE_WH-XB910N"), "fleet-sony", true),
            Probe("ULT WEAR prefixed", heard(name = "LE_ULT WEAR"), "fleet-sony", true),
            Probe("ULT WEAR", heard(name = "ULT WEAR"), "fleet-sony", true),
            Probe("WH-XB Wi-Fi", heard(wifiName = "LE_WH-XB910N"), "fleet-sony", false),
            Probe("Dexcom company", heard(manufacturerId = 0x00D0), "fleet-dexcom", true),
            Probe("Dexcom service", heard(serviceUuids = listOf("FEBC")), "fleet-dexcom", true),
            Probe("DXCMOD", heard(name = "DXCMOD"), "fleet-dexcom", true),
            Probe("DXCM short", heard(name = "DXCM"), "fleet-dexcom", false),
            Probe("DXCM one", heard(name = "DXCMO"), "fleet-dexcom", false),
            Probe("DXCM three", heard(name = "DXCMODX"), "fleet-dexcom", false),
            Probe("DXCM Wi-Fi", heard(wifiName = "DXCMOD"), "fleet-dexcom", false),
            Probe("venus", heard(wifiName = "venus-HQ12345"), "fleet-victron", true),
            Probe("venus Bluetooth", heard(name = "venus-HQ12345"), "fleet-victron", false),
            Probe("Victron UUID", heard(serviceUuids = listOf("CD54C012-880B-425B-B167-81ED6A15E913")), "fleet-victron", false),
            Probe("Calix", heard(wifiName = "CXNK12345678"), "fleet-calix", true),
            Probe("Calix longer", heard(wifiName = "CXNK123456789"), "fleet-calix", true),
            Probe("Calix short", heard(wifiName = "CXNK1234567"), "fleet-calix", false),
            Probe("Calix Bluetooth", heard(name = "CXNK12345678"), "fleet-calix", false),
            Probe("Honeywell", heard(wifiName = "NewThermostat_ABCDEF"), "fleet-honeywell-home", true),
            Probe("Honeywell short", heard(wifiName = "NewThermostat_ABCDE"), "fleet-honeywell-home", false),
            Probe("Honeywell long", heard(wifiName = "NewThermostat_ABCDEFG"), "fleet-honeywell-home", false),
            Probe("Honeywell Bluetooth", heard(name = "NewThermostat_ABCDEF"), "fleet-honeywell-home", false),
            Probe("SYNC", heard(wifiName = "SYNC_ABCDEFGH"), "fleet-ford", true),
            Probe("SYNC short", heard(wifiName = "SYNC_ABCDEFG"), "fleet-ford", false),
            Probe("SYNC long", heard(wifiName = "SYNC_ABCDEFGHI"), "fleet-ford", false),
            Probe("SYNC Bluetooth", heard(name = "SYNC_ABCDEFGH"), "fleet-ford", false),
            Probe("washer", heard(wifiName = "[washer]Kitchen"), "fleet-samsung-appliance", true),
            Probe("dryer", heard(wifiName = "[dryer]1"), "fleet-samsung-appliance", true),
            Probe("Bespoke Refrig", heard(name = "Bespoke Refrig1"), "fleet-samsung-appliance", true),
            Probe("Bespoke Family", heard(name = "Bespoke Family1"), "fleet-samsung-appliance", true),
            Probe("Washer Bluetooth", heard(name = "Washer"), "fleet-samsung-appliance", false),
            Probe("Dryer Bluetooth", heard(name = "Dryer"), "fleet-samsung-appliance", false),
            Probe("Samsung company", heard(manufacturerId = 0x0075), "fleet-samsung-appliance", false),
            Probe("Bespoke Wi-Fi", heard(wifiName = "Bespoke Refrig1"), "fleet-samsung-appliance", false),
            Probe("LG S20A", heard(name = "LG S20A(D2)"), "fleet-lg-appliance", true),
            Probe("LG S20A Wi-Fi", heard(wifiName = "LG S20A(D2)"), "fleet-lg-appliance", false),
            Probe("LG company", heard(manufacturerId = 0x00C4), "fleet-lg-appliance", false),
            Probe("LG wide", heard(name = "LG S1TR(D2)"), "fleet-lg-appliance", false),
            Probe("FWA six", heard(wifiName = "FWA_SPX123"), "fleet-verizon", true),
            Probe("FWA five", heard(wifiName = "FWA_SPX12"), "fleet-verizon", false),
            Probe("FWA seven", heard(wifiName = "FWA_SPX1234"), "fleet-verizon", false),
            Probe("Veepeak tail", heard(name = "VEEPEAK-OBD"), "fleet-veepeak", false),
            Probe("Epson company", heard(manufacturerId = 0x0040), "fleet-epson", false),
            Probe("UniFi UUID", heard(serviceUuids = listOf("73B08668-52DF-4626-A3E3-7638815B781A")), "fleet-unifi", false),
            Probe("UniFi AP UUID", heard(serviceUuids = listOf("B4BD9342-C02F-411A-9BE5-8B6537D44A1F")), "fleet-unifi-ap", false),
        )
        val hits = SignatureEngine().match(probes.map { it.radio }, stock)
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        probes.forEach { probe ->
            if (probe.hit) {
                assertEquals(probe.label, setOf(probe.fleet), ids(probe.radio))
            } else {
                assertFalse("${probe.label} ${ids(probe.radio)}", probe.fleet in ids(probe.radio))
            }
        }
    }

    @Test
    fun catalog128AddsTheCut() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(5, ADDED_IN_V128.size)
        assertEquals(ADDED_IN_V128, ADDED_IN_V128.distinct())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        ADDED_IN_V128.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.decode == null)
            assertFalse(id, id in watched)
            assertFalse(id, hexNote.containsMatchIn(row.notes))
            assertTrue(id, row.notes.isNotBlank())
        }
        fun bleGlob(text: String) = MatchRule(RuleKind.NAME_GLOB, text = text, radio = RadioKind.BLE)
        fun wifiGlob(text: String) = MatchRule(RuleKind.NAME_GLOB, text = text, radio = RadioKind.WIFI)
        fun expect(id: String, name: String, kind: SignatureClass, rules: List<MatchRule>) {
            val row = stock.single { it.id == id }
            assertEquals(id, name, row.name)
            assertEquals(id, kind, row.kind)
            assertEquals(id, rules, row.rules)
        }
        expect(
            "fleet-canon",
            "Canon",
            SignatureClass.CAMERA,
            listOf(
                bleGlob("EOSR50V_??????"),
                bleGlob("EOSM50"),
                bleGlob("SX740"),
                bleGlob("G7Xm3_*"),
            ),
        )
        expect("fleet-square", "Square", SignatureClass.HOME, listOf(bleGlob("Square Reader ????")))
        expect(
            "fleet-guardian",
            "Guardian",
            SignatureClass.BEACON,
            listOf(bleGlob("Guardian#*"), bleGlob("Guardian #*")),
        )
        expect("fleet-uber-beacon", "Uber Beacon", SignatureClass.BEACON, listOf(bleGlob("Uber Beacon")))
        expect("fleet-mini-atmosphere", "Mini-Atmosphere", SignatureClass.HOME, listOf(bleGlob("Mini-Atmosphere")))

        val tv = stock.single { it.id == "fleet-samsung-tv" }
        assertTrue(tv.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "[Monitor] Samsung*" && it.radio == RadioKind.BLE
        })
        assertTrue(tv.notes.contains("[Monitor] Samsung"))
        assertFalse(tv.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        val candy = stock.single { it.id == "fleet-skullcandy" }
        assertTrue(candy.notes.contains("Crusher Evo"))
        assertTrue(candy.notes.contains("SMOKIN' BUDS 360-BLE"))
        assertFalse(candy.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        val hotspot = stock.single { it.id == "fleet-inseego" }
        assertTrue(hotspot.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "DO_NOT_CONNECT_MESH-FX4100-*" && it.radio == RadioKind.WIFI
        })
        assertTrue(hotspot.notes.contains("DO_NOT_CONNECT_MESH-FX4100-"))

        var n = 0
        fun heard(
            name: String = "",
            manufacturerId: Int? = null,
            serviceUuids: List<String> = emptyList(),
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val address = "02:11:22:33:A8:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name, manufacturerId, serviceUuids = serviceUuids).copy(key = "BLE:$address", mac = address)
            }
        }
        val eos = heard(name = "EOSR50V_297EE8", manufacturerId = 0x01A9)
        val eosLower = heard(name = "eosr50v_2d2bc4")
        val eosShort = heard(name = "EOSR50V_297EE")
        val eosLong = heard(name = "EOSR50V_297EE80")
        val eosBare = heard(name = "EOSR50V_")
        val m50 = heard(name = "EOSM50")
        val m50Tail = heard(name = "EOSM50X")
        val sx = heard(name = "SX740")
        val sxTail = heard(name = "SX740HS")
        val g7 = heard(name = "G7Xm3_576075")
        val g7Bare = heard(name = "G7Xm3")
        val canonId = heard(manufacturerId = 0x01A9)
        val canonService = heard(serviceUuids = listOf("00010000-0000-1000-0000-D8492FFFA821"))
        val eosWifi = heard(wifiName = "EOSR50V_297EE8")
        val reader = heard(name = "Square Reader 0290", manufacturerId = 0x827E)
        val readerOther = heard(name = "Square Reader 2222", manufacturerId = 0x0AEB)
        val readerLower = heard(name = "square reader 8636")
        val readerShort = heard(name = "Square Reader 029")
        val readerLong = heard(name = "Square Reader 02901")
        val readerGlued = heard(name = "Square Reader0290")
        val readerBare = heard(name = "Square Reader")
        val squareService = heard(serviceUuids = listOf("1581EE61-0815-4B7C-B117-BED8758FEE7C"))
        val stripe = heard(name = "STRM2ABC")
        val readerWifi = heard(wifiName = "Square Reader 0290")
        val guardHash = heard(name = "Guardian#8", serviceUuids = listOf("9AEF"))
        val guardSpace = heard(name = "Guardian #2")
        val guardLower = heard(name = "guardian#1")
        val guardBare = heard(name = "Guardian")
        val guardPlain = heard(name = "Guardian 1")
        val guardService = heard(serviceUuids = listOf("9AEF"))
        val guardWifi = heard(wifiName = "Guardian#1")
        val uber = heard(name = "Uber Beacon", manufacturerId = 0x0415)
        val uberLower = heard(name = "uber beacon")
        val uberTail = heard(name = "Uber Beacon 2")
        val uberBare = heard(name = "Uber")
        val uberId = heard(manufacturerId = 0x0415)
        val uberWifi = heard(wifiName = "Uber Beacon")
        val air = heard(name = "Mini-Atmosphere", manufacturerId = 0x0431)
        val airLower = heard(name = "mini-atmosphere")
        val airTail = heard(name = "Mini-Atmosphere Pro")
        val airBare = heard(name = "Atmosphere")
        val airId = heard(manufacturerId = 0x0431)
        val airWifi = heard(wifiName = "Mini-Atmosphere")
        val crusher = heard(
            name = "Crusher Evo",
            manufacturerId = 0x07C9,
            serviceUuids = listOf("0000FEEC-0000-1000-8000-00805F9B34FB"),
        )
        val crusherOnly = heard(name = "Crusher Evo", manufacturerId = 0x07C9)
        val crusherLower = heard(name = "crusher evo")
        val buds = heard(name = "SMOKIN' BUDS 360-BLE", manufacturerId = 0x07C9)
        val skullId = heard(manufacturerId = 0x07C9)
        val monitor = heard(name = "[Monitor] Samsung M5 (24)", manufacturerId = 0x0075)
        val monitorLower = heard(name = "[monitor] samsung m5")
        val monitorExact = heard(name = "Smart Monitor")
        val monitorOther = heard(name = "[Monitor] LG")
        val monitorWords = heard(name = "Monitor Samsung")
        val monitorWifi = heard(wifiName = "[Monitor] Samsung M5 (24)")
        val samsungId = heard(manufacturerId = 0x0075)
        val mesh = heard(wifiName = "DO_NOT_CONNECT_MESH-FX4100-C490")
        val meshOther = heard(wifiName = "DO_NOT_CONNECT_MESH-FX4100-9D80")
        val meshPlain = heard(wifiName = "DO_NOT_CONNECT")
        val meshWrong = heard(wifiName = "DO_NOT_CONNECT_MESH-OTHER")
        val meshBle = heard(name = "DO_NOT_CONNECT_MESH-FX4100-C490")

        val hits = SignatureEngine().match(
            listOf(
                eos, eosLower, eosShort, eosLong, eosBare, m50, m50Tail, sx, sxTail, g7, g7Bare,
                canonId, canonService, eosWifi,
                reader, readerOther, readerLower, readerShort, readerLong, readerGlued, readerBare,
                squareService, stripe, readerWifi,
                guardHash, guardSpace, guardLower, guardBare, guardPlain, guardService, guardWifi,
                uber, uberLower, uberTail, uberBare, uberId, uberWifi,
                air, airLower, airTail, airBare, airId, airWifi,
                crusher, crusherOnly, crusherLower, buds, skullId,
                monitor, monitorLower, monitorExact, monitorOther, monitorWords, monitorWifi, samsungId,
                mesh, meshOther, meshPlain, meshWrong, meshBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-canon"), ids(eos))
        assertEquals(setOf("fleet-canon"), ids(eosLower))
        assertFalse("EOS short", "fleet-canon" in ids(eosShort))
        assertFalse("EOS long", "fleet-canon" in ids(eosLong))
        assertFalse("EOS bare", "fleet-canon" in ids(eosBare))
        assertEquals(setOf("fleet-canon"), ids(m50))
        assertFalse("EOSM50 tail", "fleet-canon" in ids(m50Tail))
        assertEquals(setOf("fleet-canon"), ids(sx))
        assertFalse("SX740 tail", "fleet-canon" in ids(sxTail))
        assertEquals(setOf("fleet-canon"), ids(g7))
        assertFalse("G7X bare", "fleet-canon" in ids(g7Bare))
        assertFalse("Canon company id", "fleet-canon" in ids(canonId))
        assertFalse("Canon service", "fleet-canon" in ids(canonService))
        assertFalse("Canon Wi-Fi", "fleet-canon" in ids(eosWifi))
        assertEquals(setOf("fleet-square"), ids(reader))
        assertEquals(setOf("fleet-square"), ids(readerOther))
        assertEquals(setOf("fleet-square"), ids(readerLower))
        assertFalse("Square short", "fleet-square" in ids(readerShort))
        assertFalse("Square long", "fleet-square" in ids(readerLong))
        assertFalse("Square glued", "fleet-square" in ids(readerGlued))
        assertFalse("Square bare", "fleet-square" in ids(readerBare))
        assertFalse("Square service", "fleet-square" in ids(squareService))
        assertEquals(setOf("fleet-stripe"), ids(stripe))
        assertFalse("Square is not Stripe", "fleet-square" in ids(stripe))
        assertFalse("Stripe is not Square", "fleet-stripe" in ids(reader))
        assertFalse("Square Wi-Fi", "fleet-square" in ids(readerWifi))
        assertEquals(setOf("fleet-guardian"), ids(guardHash))
        assertEquals(setOf("fleet-guardian"), ids(guardSpace))
        assertEquals(setOf("fleet-guardian"), ids(guardLower))
        assertFalse("Guardian bare", "fleet-guardian" in ids(guardBare))
        assertFalse("Guardian plain", "fleet-guardian" in ids(guardPlain))
        assertFalse("Guardian service", "fleet-guardian" in ids(guardService))
        assertFalse("Guardian Wi-Fi", "fleet-guardian" in ids(guardWifi))
        assertEquals(setOf("fleet-uber-beacon"), ids(uber))
        assertEquals(setOf("fleet-uber-beacon"), ids(uberLower))
        assertFalse("Uber tail", "fleet-uber-beacon" in ids(uberTail))
        assertFalse("Uber bare", "fleet-uber-beacon" in ids(uberBare))
        assertFalse("Uber company id", "fleet-uber-beacon" in ids(uberId))
        assertFalse("Uber Wi-Fi", "fleet-uber-beacon" in ids(uberWifi))
        assertEquals(setOf("fleet-mini-atmosphere"), ids(air))
        assertEquals(setOf("fleet-mini-atmosphere"), ids(airLower))
        assertFalse("Atmosphere tail", "fleet-mini-atmosphere" in ids(airTail))
        assertFalse("Atmosphere bare", "fleet-mini-atmosphere" in ids(airBare))
        assertFalse("Alticor company id", "fleet-mini-atmosphere" in ids(airId))
        assertFalse("Atmosphere Wi-Fi", "fleet-mini-atmosphere" in ids(airWifi))
        assertEquals(setOf("fleet-skullcandy", "fleet-tile"), ids(crusher))
        assertEquals(setOf("fleet-skullcandy"), ids(crusherOnly))
        assertEquals(setOf("fleet-skullcandy"), ids(crusherLower))
        assertEquals(setOf("fleet-skullcandy"), ids(buds))
        assertFalse("SMOKIN is not Tile", "fleet-tile" in ids(buds))
        assertFalse("Skullcandy company id", "fleet-skullcandy" in ids(skullId))
        assertEquals(setOf("fleet-samsung-tv"), ids(monitor))
        assertEquals(setOf("fleet-samsung-tv"), ids(monitorLower))
        assertEquals(setOf("fleet-samsung-tv"), ids(monitorExact))
        assertFalse("other monitor", "fleet-samsung-tv" in ids(monitorOther))
        assertFalse("Monitor words", "fleet-samsung-tv" in ids(monitorWords))
        assertFalse("Monitor Wi-Fi", "fleet-samsung-tv" in ids(monitorWifi))
        assertFalse("Samsung company id", "fleet-samsung-tv" in ids(samsungId))
        assertEquals(setOf("fleet-inseego"), ids(mesh))
        assertEquals(setOf("fleet-inseego"), ids(meshOther))
        assertFalse("DO_NOT_CONNECT", "fleet-inseego" in ids(meshPlain))
        assertFalse("mesh without FX4100", "fleet-inseego" in ids(meshWrong))
        assertFalse("mesh Bluetooth", "fleet-inseego" in ids(meshBle))
    }

    @Test
    fun catalog129AddsTheCameraSetupNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(5, ADDED_IN_V129.size)
        assertEquals(ADDED_IN_V129, ADDED_IN_V129.distinct())
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        ADDED_IN_V129.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.decode == null)
            assertFalse(id, id in watched)
            assertFalse(id, hexNote.containsMatchIn(row.notes))
            assertTrue(id, row.notes.isNotBlank())
        }
        fun wifiGlob(text: String) = MatchRule(RuleKind.NAME_GLOB, text = text, radio = RadioKind.WIFI)
        fun expect(id: String, name: String, rules: List<MatchRule>) {
            val row = stock.single { it.id == id }
            assertEquals(id, name, row.name)
            assertEquals(id, SignatureClass.CAMERA, row.kind)
            assertEquals(id, rules, row.rules)
        }
        expect("fleet-amcrest", "Amcrest", listOf(wifiGlob("DAP-AMC*")))
        expect("fleet-cloudedge", "CloudEdge", listOf(wifiGlob("STRN_*")))
        expect("fleet-fosbaby", "FosBaby", listOf(wifiGlob("Fosbaby_*")))
        expect("fleet-kasa-cam", "Kasa Cam", listOf(wifiGlob("Kasa_Cam_*")))
        expect("fleet-ycc365", "YCC365 Plus", listOf(wifiGlob("CLOUDCAM_*")))

        var n = 0
        fun heard(name: String = "", wifiName: String? = null): Sighting {
            n += 1
            val address = "02:11:22:33:A9:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name).copy(key = "BLE:$address", mac = address)
            }
        }
        val amcrest = heard(wifiName = "DAP-AMC501ABCDEF")
        val amcrestLower = heard(wifiName = "dap-amcxxxx")
        val amcrestBare = heard(wifiName = "DAP-AMC")
        val dlink = heard(wifiName = "DAP-1665")
        val dapOnly = heard(wifiName = "DAP-1234ABCD")
        val amcrestBle = heard(name = "DAP-AMC501ABCDEF")
        val strn = heard(wifiName = "STRN_123456")
        val strnLower = heard(wifiName = "strn_abcdef")
        val strnBare = heard(wifiName = "STRN")
        val strnBle = heard(name = "STRN_123456")
        val fos = heard(wifiName = "Fosbaby_xxxxx")
        val fosLower = heard(wifiName = "fosbaby_1")
        val fosBare = heard(wifiName = "Fosbaby")
        val c1 = heard(wifiName = "C1_123")
        val fosBle = heard(name = "Fosbaby_xxxxx")
        val kasa = heard(wifiName = "Kasa_Cam_A1B2")
        val kasaLower = heard(wifiName = "kasa_cam_xxxx")
        val kasaBare = heard(wifiName = "Kasa_Cam")
        val kasaCamera = heard(wifiName = "Kasa_Camera")
        val tapo = heard(wifiName = "Tapo_Cam_1234")
        val kasaBle = heard(name = "Kasa_Cam_A1B2")
        val ycc = heard(wifiName = "CLOUDCAM_XXX")
        val yccOffice = heard(wifiName = "CloudCam_office")
        val yccBare = heard(wifiName = "CLOUDCAM")
        val yccCamera = heard(wifiName = "CLOUDCAMERA")
        val yccBle = heard(name = "CLOUDCAM_XXX")

        val hits = SignatureEngine().match(
            listOf(
                amcrest, amcrestLower, amcrestBare, dlink, dapOnly, amcrestBle,
                strn, strnLower, strnBare, strnBle,
                fos, fosLower, fosBare, c1, fosBle,
                kasa, kasaLower, kasaBare, kasaCamera, tapo, kasaBle,
                ycc, yccOffice, yccBare, yccCamera, yccBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-amcrest"), ids(amcrest))
        assertEquals(setOf("fleet-amcrest"), ids(amcrestLower))
        assertEquals(setOf("fleet-amcrest"), ids(amcrestBare))
        assertFalse("D-Link DAP", "fleet-amcrest" in ids(dlink))
        assertFalse("bare DAP", "fleet-amcrest" in ids(dapOnly))
        assertFalse("Amcrest Bluetooth", "fleet-amcrest" in ids(amcrestBle))
        assertEquals(setOf("fleet-cloudedge"), ids(strn))
        assertEquals(setOf("fleet-cloudedge"), ids(strnLower))
        assertFalse("STRN without underscore", "fleet-cloudedge" in ids(strnBare))
        assertFalse("CloudEdge Bluetooth", "fleet-cloudedge" in ids(strnBle))
        assertEquals(setOf("fleet-fosbaby"), ids(fos))
        assertEquals(setOf("fleet-fosbaby"), ids(fosLower))
        assertFalse("Fosbaby without underscore", "fleet-fosbaby" in ids(fosBare))
        assertFalse("C1", "fleet-fosbaby" in ids(c1))
        assertFalse("FosBaby Bluetooth", "fleet-fosbaby" in ids(fosBle))
        assertEquals(setOf("fleet-kasa-cam"), ids(kasa))
        assertEquals(setOf("fleet-kasa-cam"), ids(kasaLower))
        assertFalse("Kasa_Cam without underscore", "fleet-kasa-cam" in ids(kasaBare))
        assertFalse("Kasa_Camera", "fleet-kasa-cam" in ids(kasaCamera))
        assertEquals(setOf("fleet-tapo"), ids(tapo))
        assertFalse("Tapo is not Kasa", "fleet-kasa-cam" in ids(tapo))
        assertFalse("Kasa Bluetooth", "fleet-kasa-cam" in ids(kasaBle))
        assertEquals(setOf("fleet-ycc365"), ids(ycc))
        assertEquals(setOf("fleet-ycc365"), ids(yccOffice))
        assertFalse("CLOUDCAM without underscore", "fleet-ycc365" in ids(yccBare))
        assertFalse("CLOUDCAMERA", "fleet-ycc365" in ids(yccCamera))
        assertFalse("YCC365 Bluetooth", "fleet-ycc365" in ids(yccBle))
    }

    @Test
    fun catalog130AddsVigiAndTheHikvisionSetupName() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-vigi"), ADDED_IN_V130)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val vigi = stock.single { it.id == "fleet-vigi" }
        val hik = stock.single { it.id == "fleet-hikvision" }
        assertEquals("VIGI", vigi.name)
        assertEquals(SignatureClass.SURVEILLANCE, vigi.kind)
        assertEquals(listOf(MatchRule(RuleKind.NAME_GLOB, text = "VIGI_IPC_*", radio = RadioKind.WIFI)), vigi.rules)
        assertTrue(vigi.builtIn)
        assertTrue(vigi.enabled)
        assertTrue(vigi.matchAny)
        assertTrue(vigi.attentionNote.isNotBlank())
        assertTrue(vigi.decode == null)
        assertTrue("fleet-vigi" in watched)
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(vigi.notes))
        assertTrue(hik.rules.any { it.kind == RuleKind.NAME_GLOB && it.text == "HAP_*" && it.radio == RadioKind.WIFI })
        assertTrue("HAP_" in hik.notes)
        assertTrue("fleet-hikvision" in watched)

        var n = 0
        fun heard(name: String = "", wifiName: String? = null): Sighting {
            n += 1
            val address = "02:11:22:33:B0:%02X".format(n)
            return if (wifiName != null) wifi(address, wifiName) else ble(name).copy(key = "BLE:$address", mac = address)
        }
        val hap = heard(wifiName = "HAP_ABCDEF")
        val hapLower = heard(wifiName = "hap_abc123")
        val hapBare = heard(wifiName = "HAP_")
        val hapShort = heard(wifiName = "HAP")
        val happy = heard(wifiName = "HAPPY_HOUR")
        val hapBle = heard(name = "HAP_ABCDEF")
        val word = heard(wifiName = "Hikvision-01")
        val vigiHit = heard(wifiName = "VIGI_IPC_A1B2")
        val vigiLower = heard(wifiName = "vigi_ipc_abcd")
        val vigiBare = heard(wifiName = "VIGI_IPC_")
        val vigiNoTail = heard(wifiName = "VIGI_IPC")
        val vigiNvr = heard(wifiName = "VIGI_NVR_1")
        val vigiWord = heard(wifiName = "VIGI")
        val vigiBle = heard(name = "VIGI_IPC_A1B2")
        val tapo = heard(wifiName = "Tapo_Cam_1234")
        val hits = SignatureEngine().match(
            listOf(
                hap, hapLower, hapBare, hapShort, happy, hapBle, word,
                vigiHit, vigiLower, vigiBare, vigiNoTail, vigiNvr, vigiWord, vigiBle, tapo,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-hikvision"), ids(hap))
        assertEquals(setOf("fleet-hikvision"), ids(hapLower))
        assertEquals(setOf("fleet-hikvision"), ids(hapBare))
        assertFalse("HAP without underscore", "fleet-hikvision" in ids(hapShort))
        assertFalse("HAPPY", "fleet-hikvision" in ids(happy))
        assertFalse("HAP Bluetooth", "fleet-hikvision" in ids(hapBle))
        assertEquals(setOf("fleet-hikvision"), ids(word))
        assertFalse("Hikvision word is not VIGI", "fleet-vigi" in ids(word))
        assertEquals(setOf("fleet-vigi"), ids(vigiHit))
        assertEquals(setOf("fleet-vigi"), ids(vigiLower))
        assertEquals(setOf("fleet-vigi"), ids(vigiBare))
        assertFalse("VIGI_IPC without the second underscore", "fleet-vigi" in ids(vigiNoTail))
        assertFalse("VIGI NVR", "fleet-vigi" in ids(vigiNvr))
        assertFalse("bare VIGI", "fleet-vigi" in ids(vigiWord))
        assertFalse("VIGI Bluetooth", "fleet-vigi" in ids(vigiBle))
        assertFalse("VIGI is not TP-Link", "fleet-tplink" in ids(vigiHit))
        assertEquals(setOf("fleet-tapo"), ids(tapo))
        assertFalse("Tapo is not VIGI", "fleet-vigi" in ids(tapo))
    }

    @Test
    fun catalog131AddsYamahaCcu() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-yamaha-ccu"), ADDED_IN_V131)
        val row = stock.single { it.id == "fleet-yamaha-ccu" }
        val av = stock.single { it.id == "fleet-yamaha-av" }
        assertEquals("Yamaha CCU", row.name)
        assertEquals(SignatureClass.VEHICLE, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertTrue(row.decode == null)
        assertFalse("fleet-yamaha-ccu" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertEquals(listOf(MatchRule(RuleKind.NAME_GLOB, text = "YSCCU_*", radio = RadioKind.BLE)), row.rules)
        assertEquals(SignatureClass.AUDIO, av.kind)

        var n = 0
        fun heard(
            name: String = "",
            serviceUuids: List<String> = emptyList(),
            wifiName: String? = null,
        ): Sighting {
            n += 1
            val address = "02:11:22:33:C1:%02X".format(n)
            return if (wifiName != null) {
                wifi(address, wifiName)
            } else {
                ble(name, serviceUuids = serviceUuids).copy(key = "BLE:$address", mac = address)
            }
        }
        val bike = heard(name = "YSCCU_ABC123")
        val lower = heard(name = "ysccu_9")
        val prefix = heard(name = "YSCCU_")
        val bare = heard(name = "YSCCU")
        val hyphen = heard(name = "YSCCU-1")
        val avName = heard(name = "YamahaAV1")
        val word = heard(name = "Yamaha")
        val wifiName = heard(wifiName = "YSCCU_ABC123")
        val ancs = heard(serviceUuids = listOf("7905F431-B5CE-4E99-A40F-4B1E122D00D0"))
        val sdk = heard(serviceUuids = listOf("7905FFF0-B5CE-4E99-A40F-4B1E122D00D0"))
        val hits = SignatureEngine().match(
            listOf(bike, lower, prefix, bare, hyphen, avName, word, wifiName, ancs, sdk),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-yamaha-ccu"), ids(bike))
        assertEquals(setOf("fleet-yamaha-ccu"), ids(lower))
        assertEquals(setOf("fleet-yamaha-ccu"), ids(prefix))
        assertFalse("YSCCU", "fleet-yamaha-ccu" in ids(bare))
        assertFalse("hyphen", "fleet-yamaha-ccu" in ids(hyphen))
        assertFalse("Yamaha AV name", "fleet-yamaha-ccu" in ids(avName))
        assertEquals(setOf("fleet-yamaha-av"), ids(avName))
        assertFalse("bare Yamaha", "fleet-yamaha-ccu" in ids(word))
        assertFalse("bare Yamaha is not AV", "fleet-yamaha-av" in ids(word))
        assertFalse("Wi-Fi name", "fleet-yamaha-ccu" in ids(wifiName))
        assertFalse("ANCS", "fleet-yamaha-ccu" in ids(ancs))
        assertFalse("shared SDK UUID", "fleet-yamaha-ccu" in ids(sdk))
    }

    @Test
    fun catalog132AddsContixoF22() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-contixo-f22"), ADDED_IN_V132)
        val row = stock.single { it.id == "fleet-contixo-f22" }
        val ufo = stock.single { it.id == "fleet-ufo-drone" }
        assertEquals("Contixo F22", row.name)
        assertEquals(SignatureClass.DRONE, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertTrue(row.decode == null)
        assertFalse(row.rules.any { it.kind == RuleKind.OUI })
        assertTrue("fleet-contixo-f22" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertEquals(listOf(MatchRule(RuleKind.NAME_GLOB, text = "Contixo-F22-*", radio = RadioKind.WIFI)), row.rules)
        assertEquals(SignatureClass.DRONE, ufo.kind)

        val heard = wifi("02:11:22:33:C2:01", "Contixo-F22-5828ff")
        val lower = wifi("02:11:22:33:C2:02", "contixo-f22-abc")
        val prefix = wifi("02:11:22:33:C2:03", "Contixo-F22-")
        val bare = wifi("02:11:22:33:C2:04", "Contixo-F22")
        val otherModel = wifi("02:11:22:33:C2:05", "Contixo-F24-5828ff")
        val word = wifi("02:11:22:33:C2:06", "Contixo")
        val spaced = wifi("02:11:22:33:C2:07", "Contixo - F22 - ABCD")
        val bleName = ble(name = "Contixo-F22-5828ff").copy(key = "BLE:contixo", mac = "02:11:22:33:C2:08")
        val ufoName = wifi("02:11:22:33:C2:09", "WIFI_UFO_123")
        val hits = SignatureEngine().match(
            listOf(heard, lower, prefix, bare, otherModel, word, spaced, bleName, ufoName),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-contixo-f22"), ids(heard))
        assertEquals(setOf("fleet-contixo-f22"), ids(lower))
        assertEquals(setOf("fleet-contixo-f22"), ids(prefix))
        assertFalse("no hyphen", "fleet-contixo-f22" in ids(bare))
        assertFalse("other model", "fleet-contixo-f22" in ids(otherModel))
        assertFalse("brand only", "fleet-contixo-f22" in ids(word))
        assertFalse("spaced manual form", "fleet-contixo-f22" in ids(spaced))
        assertFalse("Bluetooth name", "fleet-contixo-f22" in ids(bleName))
        assertFalse("UFO name", "fleet-contixo-f22" in ids(ufoName))
        assertEquals(setOf("fleet-ufo-drone"), ids(ufoName))
    }

    @Test
    fun catalog133MatchesLinksysBluetoothName() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val row = stock.single { it.id == "fleet-linksys" }
        assertEquals("Linksys", row.name)
        assertEquals(SignatureClass.ISP, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertFalse("fleet-linksys" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertTrue(row.notes.contains("A Bluetooth name Linksys is the setup beacon."))
        assertFalse(row.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x005C })
        assertFalse(row.rules.any { it.kind == RuleKind.SERVICE_UUID })
        assertTrue(row.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "Linksys*" && it.radio == RadioKind.BLE
        })
        assertTrue(row.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "linksys*" && it.radio == RadioKind.BLE
        })
        assertTrue(row.rules.any {
            it.kind == RuleKind.NAME_CONTAINS && it.text == "Linksys" && it.radio == RadioKind.BLE
        })
        assertFalse(row.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "Velop*" && it.radio == RadioKind.BLE
        })
        assertTrue(row.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "Velop*" && it.radio == RadioKind.WIFI
        })

        val exact = ble(name = "Linksys").copy(key = "BLE:linksys", mac = "D8:EC:5E:11:22:01")
        val lower = ble(name = "linksys-setup").copy(key = "BLE:linksys-lower", mac = "D8:EC:5E:11:22:02")
        val suffix = ble(name = "Linksys01234").copy(key = "BLE:linksys-suffix", mac = "D8:EC:5E:11:22:03")
        val other = ble(name = "Netgear").copy(key = "BLE:other", mac = "D8:EC:5E:11:22:04")
        val velop = ble(name = "Velop").copy(key = "BLE:velop", mac = "D8:EC:5E:11:22:05")
        val wifiName = wifi("D8:EC:5E:11:22:06", "Linksys")
        val belkin = ble(manufacturerId = 0x005C).copy(key = "BLE:belkin-id", mac = "D8:EC:5E:11:22:07")
        val hits = SignatureEngine().match(
            listOf(exact, lower, suffix, other, velop, wifiName, belkin),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-linksys"), ids(exact))
        assertEquals(setOf("fleet-linksys"), ids(lower))
        assertEquals(setOf("fleet-linksys"), ids(suffix))
        assertFalse("other name", "fleet-linksys" in ids(other))
        assertFalse("Velop Bluetooth", "fleet-linksys" in ids(velop))
        assertTrue("Wi-Fi Linksys", "fleet-linksys" in ids(wifiName))
        assertFalse("Belkin company id", "fleet-linksys" in ids(belkin))
    }

    @Test
    fun catalog134AddsStarkey() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-starkey"), ADDED_IN_V134)
        val row = stock.single { it.id == "fleet-starkey" }
        val gn = stock.single { it.id == "fleet-gn-hearing" }
        assertEquals("Starkey", row.name)
        assertEquals(SignatureClass.HEALTH, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.matchAny)
        assertTrue(row.decode == null)
        assertFalse("fleet-starkey" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertEquals(listOf(MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x00BA, radio = RadioKind.BLE)), row.rules)
        assertFalse(row.rules.any { it.kind == RuleKind.NAME_CONTAINS || it.kind == RuleKind.NAME_GLOB })
        assertFalse(row.rules.any { it.kind == RuleKind.SERVICE_UUID })

        val company = ble(manufacturerId = 0x00BA).copy(key = "BLE:starkey", mac = "7C:42:62:11:22:01")
        val named = ble(name = "Example Hearing Aids").copy(key = "BLE:named", mac = "7C:42:62:11:22:02")
        val both = ble(name = "Example Hearing Aids", manufacturerId = 0x00BA)
            .copy(key = "BLE:both", mac = "7C:42:62:11:22:03")
        val access = ble(serviceUuids = listOf("1854")).copy(key = "BLE:has", mac = "7C:42:62:11:22:04")
        val asha = ble(serviceUuids = listOf("FDF0")).copy(key = "BLE:asha", mac = "7C:42:62:11:22:05")
        val gnOnly = ble(manufacturerId = 0x0089).copy(key = "BLE:gn-only", mac = "7C:42:62:11:22:06")
        val wifiCompany = wifi("7C:42:62:11:22:07").copy(manufacturerId = 0x00BA)
        val hits = SignatureEngine().match(
            listOf(company, named, both, access, asha, gnOnly, wifiCompany),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-starkey"), ids(company))
        assertFalse("advertised name", "fleet-starkey" in ids(named))
        assertEquals(setOf("fleet-starkey"), ids(both))
        assertFalse("Hearing Access", "fleet-starkey" in ids(access))
        assertFalse("ASHA", "fleet-starkey" in ids(asha))
        assertFalse("GN company id", "fleet-starkey" in ids(gnOnly))
        assertEquals(setOf("fleet-gn-hearing"), ids(gnOnly))
        assertFalse("Wi-Fi", "fleet-starkey" in ids(wifiCompany))
        assertTrue(gn.rules.any { it.companyId == 0x0089 })
    }

    @Test
    fun catalog135AddsHearingAid() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-hearing-aid"), ADDED_IN_V135)
        val row = stock.single { it.id == "fleet-hearing-aid" }
        assertEquals("Hearing aid", row.name)
        assertEquals(SignatureClass.HEALTH, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(CatalogDecodes.hearingAid, row.decode)
        assertFalse("fleet-hearing-aid" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertFalse(row.rules.any { it.kind == RuleKind.NAME_CONTAINS || it.kind == RuleKind.NAME_GLOB })
        assertEquals(
            listOf(
                MatchRule(RuleKind.APPEARANCE, text = "0A40", radio = RadioKind.BLE),
                MatchRule(RuleKind.SERVICE_UUID, text = "1854", radio = RadioKind.BLE),
                MatchRule(
                    RuleKind.SERVICE_UUID,
                    text = "7D74F4BD-C74A-4431-862C-CCE884371592",
                    radio = RadioKind.BLE,
                ),
                MatchRule(RuleKind.SERVICE_UUID, text = "FDF0", radio = RadioKind.BLE),
            ),
            row.rules,
        )

        val live = appearance("7C:42:62:11:22:0A", 0x0A40, serviceUuids = listOf("1853", "184E"))
        val inEar = appearance("7C:42:62:11:22:0B", 0x0A41)
        val behind = appearance("7C:42:62:11:22:0C", 0x0A42)
        val cochlear = appearance("7C:42:62:11:22:0D", 0x0A43)
        val earbuds = appearance("7C:42:62:11:22:0E", 0x0941)
        val access = ble(serviceUuids = listOf("1854")).copy(key = "BLE:has", mac = "7C:42:62:11:22:04")
        val common = ble(serviceUuids = listOf("1853")).copy(key = "BLE:cas", mac = "7C:42:62:11:22:11")
        val stream = ble(serviceUuids = listOf("184E")).copy(key = "BLE:ascs", mac = "7C:42:62:11:22:12")
        val asha = ble(serviceUuids = listOf("FDF0")).copy(key = "BLE:asha", mac = "7C:42:62:11:22:05")
        val ashaFull = ble(serviceUuids = listOf("0000FDF0-0000-1000-8000-00805F9B34FB"))
            .copy(key = "BLE:asha-full", mac = "7C:42:62:11:22:15")
        val mfi = ble(serviceUuids = listOf("7d74f4bd-c74a-4431-862c-cce884371592"))
            .copy(key = "BLE:mfi", mac = "7C:42:62:11:22:16")
        val streamed = ble().copy(
            key = "BLE:stream",
            mac = "7C:42:62:11:22:18",
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FDF0", "0103AABBCCDD"))),
        )
        val adapter = ble(name = "AudioStream Adapter").copy(key = "BLE:adapter", mac = "7C:42:62:11:22:19")
        val company = ble(manufacturerId = 0x00BA).copy(key = "BLE:starkey", mac = "7C:42:62:11:22:01")
        val both = appearance("7C:42:62:11:22:13", 0x0A40, manufacturerId = 0x00BA)
        val wifi = wifi("7C:42:62:11:22:07").copy(
            facts = RadioFacts(appearance = 0x0A40),
        )
        val wifiAsha = wifi("7C:42:62:11:22:1A").copy(serviceUuids = listOf("FDF0"))
        val blank = Fleet(
            id = "fleet-blank-appearance",
            name = "Blank",
            matchAny = true,
            rules = listOf(MatchRule(RuleKind.APPEARANCE, text = " ", radio = RadioKind.BLE)),
        )
        val exact = Fleet(
            id = "fleet-exact-appearance",
            name = "Exact",
            matchAny = true,
            rules = listOf(MatchRule(RuleKind.APPEARANCE, text = "0A41", radio = RadioKind.BLE)),
        )
        val hits = SignatureEngine().match(
            listOf(
                live, inEar, behind, cochlear, earbuds, access, common, stream,
                asha, ashaFull, mfi, streamed, adapter, company, both, wifi, wifiAsha,
            ),
            stock + blank + exact,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-hearing-aid"), ids(live))
        assertEquals(setOf("fleet-hearing-aid", "fleet-exact-appearance"), ids(inEar))
        assertEquals(setOf("fleet-hearing-aid"), ids(behind))
        assertEquals(setOf("fleet-hearing-aid"), ids(cochlear))
        assertFalse("earbuds", "fleet-hearing-aid" in ids(earbuds))
        assertEquals(setOf("fleet-hearing-aid"), ids(access))
        assertFalse("Starkey", "fleet-starkey" in ids(access))
        assertFalse("Common Audio", "fleet-hearing-aid" in ids(common))
        assertFalse("Audio Stream Control", "fleet-hearing-aid" in ids(stream))
        assertEquals(setOf("fleet-hearing-aid"), ids(asha))
        assertEquals(setOf("fleet-hearing-aid"), ids(ashaFull))
        assertEquals(setOf("fleet-hearing-aid"), ids(mfi))
        assertEquals(setOf("fleet-hearing-aid"), ids(streamed))
        assertEquals("Right", field(streamed, "fleet-hearing-aid", "side"))
        assertEquals("Pair", field(streamed, "fleet-hearing-aid", "fit"))
        assertFalse("product name alone", "fleet-hearing-aid" in ids(adapter))
        assertEquals(setOf("fleet-starkey"), ids(company))
        assertFalse("company id alone", "fleet-hearing-aid" in ids(company))
        assertEquals(setOf("fleet-hearing-aid", "fleet-starkey"), ids(both))
        assertFalse("Wi-Fi", "fleet-hearing-aid" in ids(wifi))
        assertFalse("Wi-Fi streaming service", "fleet-hearing-aid" in ids(wifiAsha))
        assertFalse("blank appearance", "fleet-blank-appearance" in ids(live))
        assertFalse("exact code is not the category", "fleet-exact-appearance" in ids(live))
    }

    @Test
    fun catalog137AddsPhonak() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-phonak"), ADDED_IN_V137)
        val row = stock.single { it.id == "fleet-phonak" }
        assertEquals("Phonak", row.name)
        assertEquals(SignatureClass.HEALTH, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.decode == null)
        assertFalse("fleet-phonak" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertFalse(row.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertFalse(row.rules.any { it.kind == RuleKind.SERVICE_UUID })
        assertEquals(
            listOf(
                MatchRule(RuleKind.NAME_GLOB, text = "R-Phonak hearing aid", radio = RadioKind.BLE),
                MatchRule(RuleKind.NAME_GLOB, text = "L-Phonak hearing aid", radio = RadioKind.BLE),
            ),
            row.rules,
        )

        val right = ble(name = "R-Phonak hearing aid").copy(key = "BLE:right", mac = "02:11:22:33:44:01")
        val left = ble(name = "l-phonak hearing aid").copy(key = "BLE:left", mac = "02:11:22:33:44:02")
        val renamed = ble(name = "Example Hearing Aids").copy(key = "BLE:renamed", mac = "02:11:22:33:44:03")
        val appLink = ble(name = "LE_R-Phonak").copy(key = "BLE:le", mac = "02:11:22:33:44:04")
        val longer = ble(name = "R-Phonak hearing aid extra").copy(key = "BLE:longer", mac = "02:11:22:33:44:05")
        val otherSide = ble(name = "X-Phonak hearing aid").copy(key = "BLE:other", mac = "02:11:22:33:44:06")
        val company = ble(manufacturerId = 0x0282).copy(key = "BLE:sonova", mac = "02:11:22:33:44:07")
        val wifi = wifi("02:11:22:33:44:08", "R-Phonak hearing aid")
        val both = appearance("02:11:22:33:44:09", 0x0A40).copy(name = "R-Phonak hearing aid")
        val hits = SignatureEngine().match(
            listOf(right, left, renamed, appLink, longer, otherSide, company, wifi, both),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-phonak"), ids(right))
        assertEquals(setOf("fleet-phonak"), ids(left))
        assertFalse("renamed", "fleet-phonak" in ids(renamed))
        assertFalse("app link", "fleet-phonak" in ids(appLink))
        assertFalse("longer name", "fleet-phonak" in ids(longer))
        assertFalse("other side letter", "fleet-phonak" in ids(otherSide))
        assertFalse("company id", "fleet-phonak" in ids(company))
        assertFalse("Wi-Fi", "fleet-phonak" in ids(wifi))
        assertEquals(setOf("fleet-phonak", "fleet-hearing-aid"), ids(both))
    }

    @Test
    fun catalog138AddsMaxtrackMxt144() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-mxt144"), ADDED_IN_V138)
        val row = stock.single { it.id == "fleet-mxt144" }
        assertEquals("Maxtrack MXT-144", row.name)
        assertEquals(SignatureClass.VEHICLE, row.kind)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertFalse(row.matchAny)
        assertEquals(0, row.minPeers)
        assertFalse(row.clusterByOui)
        assertFalse(row.sequentialMac)
        assertEquals(
            "Maxtrack vehicle fleet management tracker. Fixed ID, so the same unit is recognizable across sessions. A match means this name pattern was heard, not who owns the vehicle. Follow local laws.",
            row.attentionNote,
        )
        assertTrue("fleet-mxt144" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertEquals(
            listOf(
                MatchRule(RuleKind.NAME_GLOB, text = "MXT-144???????", radio = RadioKind.BLE),
                MatchRule(RuleKind.OUI, text = "44:34:8F", radio = RadioKind.BLE),
            ),
            row.rules,
        )

        val heard = mxt("heard", "MXT-1440066552", "44:34:8F:11:DE:FD")
        val lower = mxt("lower", "mxt-1440069730", "44:34:8F:11:F1:52")
        val letters = mxt("letters", "MXT-144ABCDEFG", "44:34:8F:12:AE:35")
        val otherModel = mxt("m130", "MXT-1308712864", "44:34:8F:11:DE:FD")
        val retail = mxt("m140", "MXT-140", "44:34:8F:11:DE:FD")
        val shortName = mxt("short", "MXT-144006655", "44:34:8F:11:DE:FD")
        val longName = mxt("long", "MXT-14400665520", "44:34:8F:11:DE:FD")
        val otherOui = mxt("other", "MXT-1440066552", "AA:BB:CC:11:DE:FD")
        val addressOnly = mxt("bare", "", "44:34:8F:11:DE:FD")
        val wifi = wifi("44:34:8F:11:DE:FD", "MXT-1440066552")
        val hits = SignatureEngine().match(
            listOf(heard, lower, letters, otherModel, retail, shortName, longName, otherOui, addressOnly, wifi),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-mxt144"), ids(heard))
        assertEquals(setOf("fleet-mxt144"), ids(lower))
        assertEquals(setOf("fleet-mxt144"), ids(letters))
        assertFalse("other model", "fleet-mxt144" in ids(otherModel))
        assertFalse("retail name", "fleet-mxt144" in ids(retail))
        assertFalse("short name", "fleet-mxt144" in ids(shortName))
        assertFalse("long name", "fleet-mxt144" in ids(longName))
        assertFalse("other address", "fleet-mxt144" in ids(otherOui))
        assertFalse("address only", "fleet-mxt144" in ids(addressOnly))
        assertFalse("Wi-Fi", "fleet-mxt144" in ids(wifi))
    }

    @Test
    fun catalog139MatchesRenamedMeshtasticByServiceUuid() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val row = stock.single { it.id == "fleet-meshtastic" }
        assertEquals(SignatureClass.MESH, row.kind)
        assertTrue(row.matchAny)
        assertTrue(row.builtIn)
        assertTrue(row.attentionNote.isBlank())
        assertFalse("fleet-meshtastic" in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        assertEquals(
            "6BA1B218-15A8-461F-9FA8-5DCAE273EAFD",
            row.rules.single { it.kind == RuleKind.SERVICE_UUID }.text,
        )
        val uuid = "6BA1B218-15A8-461F-9FA8-5DCAE273EAFD"
        val renamed = mesh("01", "ab12", listOf(uuid))
        val compact = mesh("02", "", listOf("6BA1B21815A8461F9FA85DCAE273EAFD"))
        val lower = mesh("03", "node", listOf(uuid.lowercase()))
        val named = mesh("04", "Meshtastic_9cc6", emptyList())
        val base = mesh("05", "", listOf("6BA1B218-0000-1000-8000-00805F9B34FB"))
        val battery = mesh("06", "ab12", listOf("180F"))
        val wifi = wifi("68:EE:8F:11:22:07", "Meshtastic_abcd")
        val hits = SignatureEngine().match(
            listOf(renamed, compact, lower, named, base, battery, wifi),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-meshtastic"), ids(renamed))
        assertEquals(setOf("fleet-meshtastic"), ids(compact))
        assertEquals(setOf("fleet-meshtastic"), ids(lower))
        assertEquals(setOf("fleet-meshtastic"), ids(named))
        assertFalse("bluetooth base", "fleet-meshtastic" in ids(base))
        assertFalse("battery service", "fleet-meshtastic" in ids(battery))
        assertEquals(setOf("fleet-meshtastic"), ids(wifi))
    }

    @Test
    fun catalog140MatchesRound5Names() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val watch = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val added = listOf(
            "fleet-polara",
            "fleet-johnson-controls",
            "fleet-gentex",
            "fleet-monster",
            "fleet-tribit",
            "fleet-martinlogan",
            "fleet-segway-ninebot",
        )
        assertTrue(added.all { it !in watch })
        assertEquals(SignatureClass.OTHER, stock.single { it.id == "fleet-polara" }.kind)
        assertEquals(SignatureClass.HOME, stock.single { it.id == "fleet-johnson-controls" }.kind)
        assertEquals(SignatureClass.VEHICLE, stock.single { it.id == "fleet-gentex" }.kind)
        assertEquals(SignatureClass.AUDIO, stock.single { it.id == "fleet-monster" }.kind)
        assertEquals(SignatureClass.AUDIO, stock.single { it.id == "fleet-tribit" }.kind)
        assertEquals(SignatureClass.AUDIO, stock.single { it.id == "fleet-martinlogan" }.kind)
        assertEquals(SignatureClass.VEHICLE, stock.single { it.id == "fleet-segway-ninebot" }.kind)
        assertTrue(added.all { stock.single { row -> row.id == it }.attentionNote.isBlank() })
        assertTrue(added.all { stock.single { row -> row.id == it }.matchAny })

        val estimote = hear(1, uuids = listOf("0000FE9A-0000-1000-8000-00805F9B34FB"))
        val estimoteName = hear(2, name = "Estimote")
        val battery = hear(3, uuids = listOf("180F"))
        val brother = hear(4, name = "RJ-4230B_7634")
        val brotherOther = hear(5, name = "RJ-4230A_7634")
        val dual = hear(6, name = "SmartBT iPlug")
        val dualOld = hear(7, name = "Dual iPlug X")
        val dualBare = hear(8, name = "SmartBT")
        val ion = hear(9, name = "Power Glow 300_Ble")
        val ionOther = hear(10, name = "Power Glow 200_Ble")
        val ionOld = hear(11, name = "Total PA Live BLE")
        val skull = hear(12, name = "DIME 360-BLE")
        val skullShort = hear(13, name = "DIME 360")
        val govee = hear(14, name = "GV51114A5C")
        val goveeOld = hear(15, name = "GV5108ABC")
        val goveeOther = hear(16, name = "GV5110")
        val air = hear(17, name = "airFiber 60 LR 1001 - Primar")
        val airOther = hear(18, name = "airFiber 5XHD")
        val samsara = hear(19, uuids = listOf("FCE5"))
        val samsaraOther = hear(20, uuids = listOf("FCE4"))
        val samsaraName = hear(21, name = "Samsara")
        val samsaraBleOui = hear(22, mac = "FC:DB:21:00:00:22")
        val polaraIns = hear(23, name = "NWCSB", uuids = listOf("60054001-F97C-C5A3-9941-1C799C307DDF"))
        val polaraNav = hear(24, uuids = listOf("5EE1B93C3DF611E49D9F164230D1DF67"))
        val polaraName = hear(25, name = "NWCSB")
        val jci = hear(26, name = "JCI-SE-ED:6A:B2")
        val jciBare = hear(27, name = "JCI")
        val gentex = hear(28, name = "HomeLink Mirror")
        val gentexShort = hear(29, name = "HomeLink")
        val gentexLong = hear(30, name = "HomeLink Mirror 2")
        val monster = hear(31, name = "RR270 APP")
        val monsterBar = hear(32, name = "SBA36G APP")
        val monsterShort = hear(33, name = "RR270")
        val tribit = hear(34, name = "LE_Tribit StormBox Blast")
        val tribitOther = hear(35, name = "LE_Tribit Micro")
        val martin = hear(36, name = "DSW229|Dynamo 1100X")
        val martinOther = hear(37, name = "Dynamo 800")
        val ninebot = hear(38, name = "NBScooter0823")
        val ninebotBare = hear(39, name = "NB")
        val airWifi = wifi("24:5A:4C:00:00:40", "airFiber 60 LR 1001 - Second")
        val samsaraWifi = wifi("FC:DB:21:00:00:41", "")
        val radios = listOf(
            estimote, estimoteName, battery, brother, brotherOther, dual, dualOld, dualBare,
            ion, ionOther, ionOld, skull, skullShort, govee, goveeOld, goveeOther, air, airOther,
            samsara, samsaraOther, samsaraName, samsaraBleOui, polaraIns, polaraNav, polaraName,
            jci, jciBare, gentex, gentexShort, gentexLong, monster, monsterBar, monsterShort,
            tribit, tribitOther, martin, martinOther, ninebot, ninebotBare, airWifi, samsaraWifi,
        )
        val hits = SignatureEngine().match(radios, stock)
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-estimote"), ids(estimote))
        assertEquals(setOf("fleet-estimote"), ids(estimoteName))
        assertFalse("battery", "fleet-estimote" in ids(battery))
        assertEquals(setOf("fleet-brother"), ids(brother))
        assertFalse("other brother", "fleet-brother" in ids(brotherOther))
        assertEquals(setOf("fleet-dual-iplug"), ids(dual))
        assertEquals(setOf("fleet-dual-iplug"), ids(dualOld))
        assertFalse("bare SmartBT", "fleet-dual-iplug" in ids(dualBare))
        assertEquals(setOf("fleet-ion-audio"), ids(ion))
        assertFalse("other glow", "fleet-ion-audio" in ids(ionOther))
        assertEquals(setOf("fleet-ion-audio"), ids(ionOld))
        assertEquals(setOf("fleet-skullcandy"), ids(skull))
        assertFalse("short dime", "fleet-skullcandy" in ids(skullShort))
        assertEquals(setOf("fleet-govee"), ids(govee))
        assertEquals(setOf("fleet-govee"), ids(goveeOld))
        assertFalse("other govee", "fleet-govee" in ids(goveeOther))
        assertEquals(setOf("fleet-unifi"), ids(air))
        assertFalse("other airFiber", "fleet-unifi" in ids(airOther))
        assertEquals(setOf("fleet-samsara"), ids(samsara))
        assertFalse("FCE4", "fleet-samsara" in ids(samsaraOther))
        assertEquals(setOf("fleet-samsara"), ids(samsaraName))
        assertFalse("BLE address", "fleet-samsara" in ids(samsaraBleOui))
        assertEquals(setOf("fleet-polara"), ids(polaraIns))
        assertEquals(setOf("fleet-polara"), ids(polaraNav))
        assertFalse("intersection name", "fleet-polara" in ids(polaraName))
        assertEquals(setOf("fleet-johnson-controls"), ids(jci))
        assertFalse("bare JCI", "fleet-johnson-controls" in ids(jciBare))
        assertEquals(setOf("fleet-gentex"), ids(gentex))
        assertFalse("short HomeLink", "fleet-gentex" in ids(gentexShort))
        assertFalse("longer HomeLink", "fleet-gentex" in ids(gentexLong))
        assertEquals(setOf("fleet-monster"), ids(monster))
        assertEquals(setOf("fleet-monster"), ids(monsterBar))
        assertFalse("short monster", "fleet-monster" in ids(monsterShort))
        assertEquals(setOf("fleet-tribit"), ids(tribit))
        assertFalse("other tribit", "fleet-tribit" in ids(tribitOther))
        assertEquals(setOf("fleet-martinlogan"), ids(martin))
        assertFalse("other dynamo", "fleet-martinlogan" in ids(martinOther))
        assertEquals(setOf("fleet-segway-ninebot"), ids(ninebot))
        assertFalse("bare NB", "fleet-segway-ninebot" in ids(ninebotBare))
        assertFalse("airFiber Wi-Fi", "fleet-unifi" in ids(airWifi))
        assertEquals(setOf("fleet-samsara"), ids(samsaraWifi))
    }

    @Test
    fun catalog141MatchesPacificTrack() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val row = stock.single { it.id == "fleet-pacific-track" }
        assertEquals("Pacific Track", row.name)
        assertEquals(SignatureClass.VEHICLE, row.kind)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertTrue(row.builtIn)
        val rule = row.rules.single()
        assertEquals(RuleKind.NAME_GLOB, rule.kind)
        assertEquals("PT30_????", rule.text)
        assertEquals(RadioKind.BLE, rule.radio)
        assertFalse(DefaultCatalog.defaultWatchlist().any { it.fleetId == "fleet-pacific-track" })

        val heard = hear(40, name = "PT30_B04C")
        val lower = hear(41, name = "pt30_b04c")
        val short = hear(42, name = "PT30_B04")
        val long = hear(43, name = "PT30_B04C1")
        val bare = hear(44, name = "PT30B04C")
        val wide = hear(45, name = "PT30")
        val address = hear(46, mac = "C1:44:B5:00:00:46")
        val uart = hear(47, uuids = listOf("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"))
        val wifiName = wifi("C1:44:B5:00:00:48", "PT30_B04C")
        val tpms = hear(49).copy(manufacturerId = 0x0E32)
        val hits = SignatureEngine().match(
            listOf(heard, lower, short, long, bare, wide, address, uart, wifiName, tpms),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-pacific-track"), ids(heard))
        assertEquals(setOf("fleet-pacific-track"), ids(lower))
        assertFalse("three characters", "fleet-pacific-track" in ids(short))
        assertFalse("five characters", "fleet-pacific-track" in ids(long))
        assertFalse("no underscore", "fleet-pacific-track" in ids(bare))
        assertFalse("PT30", "fleet-pacific-track" in ids(wide))
        assertFalse("address", "fleet-pacific-track" in ids(address))
        assertFalse("nordic uart", "fleet-pacific-track" in ids(uart))
        assertFalse("wifi", "fleet-pacific-track" in ids(wifiName))
        assertEquals(setOf("fleet-pacific-tpms"), ids(tpms))
        assertFalse("tpms name", "fleet-pacific-track" in ids(tpms))
    }

    @Test
    fun catalog142MatchesEpsonLSeries() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        val epson = stock.single { it.id == "fleet-epson" }
        assertTrue(epson.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "L3250 Series" && it.radio == RadioKind.BLE
        })
        assertTrue(epson.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "L6270 Series" && it.radio == RadioKind.BLE
        })
        assertFalse(epson.rules.any { it.text == "L1250 Series" })
        assertFalse(epson.rules.any { it.companyId == 0x0040 || it.text.contains("802A0000", true) })
        assertTrue(epson.notes.contains("L3250 Series"))
        assertTrue(epson.attentionNote.isBlank())

        val l3250 = hear(50, name = "L3250 Series")
        val l6270 = hear(51, name = "l6270 series")
        val l1250 = hear(52, name = "L1250 Series")
        val extra = hear(53, name = "L3250 Series X")
        val short = hear(54, name = "L3250")
        val wifiName = wifi("02:00:00:00:00:55", "L3250 Series")
        val uuidOnly = hear(56, uuids = listOf("802A0000-4EF4-4E59-B573-2BED4A4AC159"))
        val company = hear(57).copy(manufacturerId = 0x0040)
        val hits = SignatureEngine().match(
            listOf(l3250, l6270, l1250, extra, short, wifiName, uuidOnly, company),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-epson"), ids(l3250))
        assertEquals(setOf("fleet-epson"), ids(l6270))
        assertFalse("one hit", "fleet-epson" in ids(l1250))
        assertFalse("longer name", "fleet-epson" in ids(extra))
        assertFalse("no Series", "fleet-epson" in ids(short))
        assertFalse("wifi name", "fleet-epson" in ids(wifiName))
        assertFalse("service alone", "fleet-epson" in ids(uuidOnly))
        assertFalse("company id", "fleet-epson" in ids(company))
    }

    @Test
    fun catalog143MatchesTheHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(
            listOf("fleet-bluedriver", "fleet-furbo", "fleet-marshall", "fleet-mocreo", "fleet-oral-b"),
            ADDED_IN_V143,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        ADDED_IN_V143.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.decode == null)
            assertFalse(id, id in watched)
            assertFalse(hexNote.containsMatchIn(row.notes))
            assertTrue(id, row.rules.isNotEmpty())
            assertTrue(id, row.rules.all { it.kind == RuleKind.NAME_GLOB && it.radio == RadioKind.BLE && it.companyId == 0 })
        }
        val marshall = stock.single { it.id == "fleet-marshall" }
        assertEquals("Marshall", marshall.name)
        assertEquals(SignatureClass.AUDIO, marshall.kind)
        assertEquals(
            listOf("STANMORE II", "STANMORE III [LE]", "ACTON III [LE]", "ACTON II"),
            marshall.rules.map { it.text },
        )
        val blue = stock.single { it.id == "fleet-bluedriver" }
        assertEquals("BlueDriver", blue.name)
        assertEquals(SignatureClass.VEHICLE, blue.kind)
        assertEquals("BlueDriv", blue.rules.single().text)
        val oral = stock.single { it.id == "fleet-oral-b" }
        assertEquals("Oral-B", oral.name)
        assertEquals(SignatureClass.HOME, oral.kind)
        assertEquals("Oral-B Toothbrush", oral.rules.single().text)
        val furbo = stock.single { it.id == "fleet-furbo" }
        assertEquals("Furbo", furbo.name)
        assertEquals(SignatureClass.CAMERA, furbo.kind)
        assertEquals("Furbo3-S3", furbo.rules.single().text)
        val mocreo = stock.single { it.id == "fleet-mocreo" }
        assertEquals("MOCREO", mocreo.name)
        assertEquals(SignatureClass.HOME, mocreo.kind)
        assertEquals("MOCREO", mocreo.rules.single().text)

        val jlab = stock.single { it.id == "fleet-jlab" }
        assertFalse(jlab.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertTrue(jlab.rules.any {
            it.kind == RuleKind.NAME_CONTAINS && it.text == "JLab" && it.radio == RadioKind.BLE
        })
        assertTrue(jlab.notes.contains("A Bluetooth name that contains JLab is this row."))
        assertTrue(jlab.notes.endsWith("The chip company id is shared, so this row uses the name."))
        val sony = stock.single { it.id == "fleet-sony" }
        assertTrue(sony.rules.any {
            it.kind == RuleKind.NAME_GLOB && it.text == "LE_SRS-XB23" && it.radio == RadioKind.BLE
        })
        assertFalse(sony.rules.any { it.text.startsWith("LE_SRS-") && it.text != "LE_SRS-XB23" })
        assertTrue(sony.notes.startsWith("Sony headphones, TV, or camera."))
        assertTrue(sony.notes.endsWith("The Bluetooth name LE_SRS-XB23 is an XB speaker."))

        val stanmore2 = hear(60, name = "STANMORE II")
        val stanmore3 = hear(61, name = "stanmore iii [le]")
        val acton = hear(62, name = "ACTON III [LE]")
        val stanmorePlain = hear(63, name = "STANMORE III")
        val acton2 = hear(64, name = "ACTON II")
        val actonPlain = hear(65, name = "ACTON III")
        val marshallWifi = wifi("02:00:00:00:00:66", "STANMORE II")
        val marshallCompany = hear(67).copy(manufacturerId = 0x0412)
        val marshallOther = hear(68).copy(manufacturerId = 0x065A)
        val marshallFe = hear(69, uuids = listOf("FE8F"))
        val blueName = hear(70, name = "BlueDriv")
        val blueLower = hear(71, name = "bluedriv")
        val blueFull = hear(72, name = "BlueDriver")
        val blueShort = hear(73, name = "BlueDri")
        val blueLsb = hear(74, name = "LSB2-1234")
        val blueWifi = wifi("02:00:00:00:00:75", "BlueDriv")
        val blueService = hear(76, uuids = listOf("331A36F5-2459-45EA-9D95-6142F0C4B307"))
        val brush = hear(77, name = "Oral-B Toothbrush")
        val brushBare = hear(78, name = "Oral-B")
        val brushLong = hear(79, name = "Oral-B Toothbrush X")
        val brushWifi = wifi("02:00:00:00:00:80", "Oral-B Toothbrush")
        val brushCompany = hear(81).copy(manufacturerId = 0x00DC)
        val brushService = hear(82, uuids = listOf("FE0D"))
        val furboName = hear(83, name = "Furbo3-S3")
        val furboShort = hear(84, name = "Furbo3")
        val furboLong = hear(85, name = "Furbo3-S3X")
        val furboWifi = wifi("02:00:00:00:00:86", "Furbo3-S3")
        val furboCompany = hear(87).copy(manufacturerId = 0x3030)
        val sensor = hear(88, name = "MOCREO")
        val sensorLower = hear(89, name = "mocreo")
        val sensorModel = hear(90, name = "MOCREO ST5")
        val sensorWifi = wifi("02:00:00:00:00:91", "MOCREO")
        val jlabName = hear(92, name = "JLab Studio 2(BLE)")
        val jlabWifi = wifi("02:00:00:00:00:93", "JLab")
        val speaker = hear(94, name = "LE_SRS-XB23")
        val speakerLong = hear(95, name = "LE_SRS-XB233")
        val speakerShort = hear(96, name = "LE_SRS-XB2")
        val speakerOther = hear(97, name = "LE_SRS-XB33")
        val speakerWifi = wifi("02:00:00:00:00:98", "LE_SRS-XB23")
        val hits = SignatureEngine().match(
            listOf(
                stanmore2, stanmore3, acton, stanmorePlain, acton2, actonPlain, marshallWifi,
                marshallCompany, marshallOther, marshallFe, blueName, blueLower, blueFull, blueShort,
                blueLsb, blueWifi, blueService, brush, brushBare, brushLong, brushWifi, brushCompany,
                brushService, furboName, furboShort, furboLong, furboWifi, furboCompany, sensor,
                sensorLower, sensorModel, sensorWifi, jlabName, jlabWifi, speaker, speakerLong,
                speakerShort, speakerOther, speakerWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-marshall"), ids(stanmore2))
        assertEquals(setOf("fleet-marshall"), ids(stanmore3))
        assertEquals(setOf("fleet-marshall"), ids(acton))
        assertFalse("no bracket", "fleet-marshall" in ids(stanmorePlain))
        assertEquals(setOf("fleet-marshall"), ids(acton2))
        assertFalse("Acton without LE", "fleet-marshall" in ids(actonPlain))
        assertFalse("wifi", "fleet-marshall" in ids(marshallWifi))
        assertFalse("company 0x0412", "fleet-marshall" in ids(marshallCompany))
        assertFalse("company 0x065A", "fleet-marshall" in ids(marshallOther))
        assertFalse("FE8F", "fleet-marshall" in ids(marshallFe))
        assertEquals(setOf("fleet-bluedriver"), ids(blueName))
        assertEquals(setOf("fleet-bluedriver"), ids(blueLower))
        assertFalse("full word", "fleet-bluedriver" in ids(blueFull))
        assertFalse("short", "fleet-bluedriver" in ids(blueShort))
        assertFalse("LSB2", "fleet-bluedriver" in ids(blueLsb))
        assertFalse("wifi", "fleet-bluedriver" in ids(blueWifi))
        assertFalse("service", "fleet-bluedriver" in ids(blueService))
        assertEquals(setOf("fleet-oral-b"), ids(brush))
        assertFalse("bare Oral-B", "fleet-oral-b" in ids(brushBare))
        assertFalse("longer", "fleet-oral-b" in ids(brushLong))
        assertFalse("wifi", "fleet-oral-b" in ids(brushWifi))
        assertFalse("company 0x00DC", "fleet-oral-b" in ids(brushCompany))
        assertFalse("FE0D", "fleet-oral-b" in ids(brushService))
        assertEquals(setOf("fleet-furbo"), ids(furboName))
        assertFalse("Furbo3", "fleet-furbo" in ids(furboShort))
        assertFalse("longer", "fleet-furbo" in ids(furboLong))
        assertFalse("wifi", "fleet-furbo" in ids(furboWifi))
        assertFalse("company 0x3030", "fleet-furbo" in ids(furboCompany))
        assertEquals(setOf("fleet-mocreo"), ids(sensor))
        assertEquals(setOf("fleet-mocreo"), ids(sensorLower))
        assertFalse("model suffix", "fleet-mocreo" in ids(sensorModel))
        assertFalse("wifi", "fleet-mocreo" in ids(sensorWifi))
        assertTrue("JLab name", "fleet-jlab" in ids(jlabName))
        assertFalse("JLab wifi", "fleet-jlab" in ids(jlabWifi))
        assertEquals(setOf("fleet-sony"), ids(speaker))
        assertFalse("longer XB", "fleet-sony" in ids(speakerLong))
        assertFalse("shorter XB", "fleet-sony" in ids(speakerShort))
        assertFalse("XB33", "fleet-sony" in ids(speakerOther))
        assertFalse("wifi", "fleet-sony" in ids(speakerWifi))
    }

    @Test
    fun catalog144AddsThreeRowsAndCorrectsTileAndSidewalk() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf("fleet-huami", "fleet-movesense", "fleet-windows-pc"),
            ADDED_IN_V144,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        ADDED_IN_V144.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(hexNote.containsMatchIn(row.notes))
            assertTrue(id, row.rules.all { it.radio == RadioKind.BLE || it.radio == RadioKind.WIFI })
        }
        val huami = stock.single { it.id == "fleet-huami" }
        assertEquals("Huami band or watch", huami.name)
        assertEquals(SignatureClass.WEARABLE, huami.kind)
        assertEquals(3, huami.colorIndex)
        assertEquals(0x0157, huami.rules.single().companyId)
        assertEquals(RuleKind.MANUFACTURER_ID, huami.rules.single().kind)
        assertEquals(RadioKind.BLE, huami.rules.single().radio)
        assertTrue(huami.decode != null)
        val movesense = stock.single { it.id == "fleet-movesense" }
        assertEquals(SignatureClass.WEARABLE, movesense.kind)
        assertEquals("Movesense *", movesense.rules.single().text)
        assertEquals(RadioKind.BLE, movesense.rules.single().radio)
        assertNull(movesense.decode)
        val windows = stock.single { it.id == "fleet-windows-pc" }
        assertEquals(SignatureClass.PHONE, windows.kind)
        assertEquals(6, windows.colorIndex)
        assertNull(windows.decode)
        assertTrue(windows.rules.all { it.kind == RuleKind.NAME_GLOB && it.companyId == 0 })
        val tv = stock.single { it.id == "fleet-samsung-tv" }
        assertTrue(tv.rules.any {
            it.kind == RuleKind.MANUFACTURER_DATA && it.companyId == 0x0075 &&
                it.dataPrefixHex.equals("4204", true) && it.radio == RadioKind.BLE
        })
        assertTrue(tv.rules.none { it.kind == RuleKind.MANUFACTURER_ID })
        assertTrue(tv.notes.endsWith("Manufacturer data that starts with 4204 is a TV or soundbar."))
        val tile = stock.single { it.id == "fleet-tile" }
        assertEquals(listOf("Tile", "FEED", "FEEC"), tile.rules.map { it.text })
        assertFalse(tile.rules.any { it.text.equals("FEDD", true) || it.companyId == 0x00C7 })
        assertFalse(DeviceExplain.uuidGloss("FEDD").orEmpty().contains("Tile"))
        assertTrue(DeviceExplain.uuidGloss("FEED").orEmpty().contains("Tile"))
        val sidewalk = stock.single { it.id == "fleet-sidewalk" }
        assertEquals("FE03", sidewalk.rules.single { it.kind == RuleKind.SERVICE_UUID }.text)
        assertFalse(sidewalk.rules.any { it.text.equals("03FE", true) })

        val band = hear(100).copy(manufacturerId = 0x0157, manufacturerDataHex = "0202017D")
        val named = hear(101, name = "Amazfit GTR 4").copy(manufacturerId = 0x0157)
        val fee0 = hear(102, uuids = listOf("FEE0"))
        val huamiWifi = wifi("02:00:00:00:01:03", "Amazfit")
        val sensor = hear(104, name = "Movesense 204730000081")
        val sensorLower = hear(105, name = "movesense 1")
        val sensorBare = hear(106, name = "Movesense")
        val sensorJoined = hear(107, name = "MovesenseSensor")
        val sensorWifi = wifi("02:00:00:00:01:08", "Movesense 204730000081")
        val suunto = hear(109).copy(manufacturerId = 0x009F, manufacturerDataHex = "01020300")
        val desktop = hear(110, name = "DESKTOP-UU1KCDG")
        val laptop7 = hear(111, name = "LAPTOP-AB12CDE")
        val laptop8 = hear(112, name = "LAPTOP-FJNTRVPC")
        val desktopShort = hear(113, name = "DESKTOP-AB12")
        val desktopLong = hear(114, name = "DESKTOP-UU1KCDGX")
        val desktopWifiBare = wifi("02:00:00:00:01:15", "DESKTOP-UU1KCDG")
        val hotspot7 = wifi("02:00:00:00:01:16", "DESKTOP-0VSMCJA 1554")
        val hotspot8 = wifi("02:00:00:00:01:17", "LAPTOP-L55TLLN5 1560")
        val directDesktop = wifi("02:00:00:00:01:18", "DIRECT-IRDESKTOP-ETE41T5msTU")
        val directLaptop = wifi("02:00:00:00:01:19", "DIRECT-ByLAPTOP-GJJ0E8I8msWV")
        val directRoku = wifi("02:00:00:00:01:20", "DIRECT-roku-ABC")
        val swift = hear(121, name = "DESKTOP-UU1KCDG").copy(manufacturerId = 0x0006)
        val prefix = hear(122, name = "").copy(
            manufacturerId = 0x0075,
            manufacturerDataHex = "4204010161c0972721df15",
        )
        val otherPrefix = hear(123, name = "").copy(
            manufacturerId = 0x0075,
            manufacturerDataHex = "0102",
        )
        val unnamedId = hear(124).copy(manufacturerId = 0x0075)
        val tvWifi = wifi("02:00:00:00:01:25", "40\" FHD").copy(
            manufacturerId = 0x0075,
            manufacturerDataHex = "42040180",
        )
        val jawbone = hear(126, uuids = listOf("FEDD"))
        val quuppa = hear(127).copy(manufacturerId = 0x00C7)
        val tileUuid = hear(128, uuids = listOf("FEED"))
        val hits = SignatureEngine().match(
            listOf(
                band, named, fee0, huamiWifi, sensor, sensorLower, sensorBare, sensorJoined,
                sensorWifi, suunto, desktop, laptop7, laptop8, desktopShort, desktopLong,
                desktopWifiBare, hotspot7, hotspot8, directDesktop, directLaptop, directRoku,
                swift, prefix, otherPrefix, unnamedId, tvWifi, jawbone, quuppa, tileUuid,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-huami"), ids(band))
        assertTrue("named Amazfit", "fleet-amazfit" in ids(named))
        assertTrue("named Amazfit company", "fleet-huami" in ids(named))
        assertFalse("FEE0", "fleet-huami" in ids(fee0))
        assertFalse("Huami Wi-Fi", "fleet-huami" in ids(huamiWifi))
        assertEquals(setOf("fleet-movesense"), ids(sensor))
        assertEquals(setOf("fleet-movesense"), ids(sensorLower))
        assertFalse("bare Movesense", "fleet-movesense" in ids(sensorBare))
        assertFalse("joined", "fleet-movesense" in ids(sensorJoined))
        assertFalse("Movesense Wi-Fi", "fleet-movesense" in ids(sensorWifi))
        assertFalse("Suunto prefix", "fleet-movesense" in ids(suunto))
        assertEquals(setOf("fleet-windows-pc"), ids(desktop))
        assertEquals(setOf("fleet-windows-pc"), ids(laptop7))
        assertEquals(setOf("fleet-windows-pc"), ids(laptop8))
        assertFalse("short desktop", "fleet-windows-pc" in ids(desktopShort))
        assertFalse("long desktop", "fleet-windows-pc" in ids(desktopLong))
        assertFalse("desktop without hotspot suffix", "fleet-windows-pc" in ids(desktopWifiBare))
        assertEquals(setOf("fleet-windows-pc"), ids(hotspot7))
        assertEquals(setOf("fleet-windows-pc"), ids(hotspot8))
        assertEquals(setOf("fleet-windows-pc"), ids(directDesktop))
        assertEquals(setOf("fleet-windows-pc"), ids(directLaptop))
        assertFalse("Roku Direct", "fleet-windows-pc" in ids(directRoku))
        assertTrue("Swift Pair name", "fleet-windows-pc" in ids(swift))
        assertTrue("Swift Pair company", "fleet-microsoft" in ids(swift))
        assertEquals(setOf("fleet-samsung-tv"), ids(prefix))
        assertFalse("other Samsung prefix", "fleet-samsung-tv" in ids(otherPrefix))
        assertFalse("company id alone", "fleet-samsung-tv" in ids(unnamedId))
        assertFalse("TV prefix on Wi-Fi", "fleet-samsung-tv" in ids(tvWifi))
        assertFalse("Jawbone UUID", "fleet-tile" in ids(jawbone))
        assertFalse("Quuppa company id", "fleet-tile" in ids(quuppa))
        assertTrue("Tile FEED", "fleet-tile" in ids(tileUuid))
    }

    @Test
    fun catalog145AddsSixRowsAndDropsTheSharedChipIds() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-switchbot",
                "fleet-shelly-blu",
                "fleet-hilink-ld2410",
                "fleet-aranet",
                "fleet-airthings",
                "fleet-teltonika-eye",
            ),
            ADDED_IN_V145,
        )
        assertFalse(stock.any { it.id == "fleet-scentair" })
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        ADDED_IN_V145.forEach { id ->
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(hexNote.containsMatchIn(row.notes))
            assertTrue(id, row.rules.isNotEmpty())
            assertTrue(id, row.rules.all { it.radio == RadioKind.BLE })
        }
        val switchBot = stock.single { it.id == "fleet-switchbot" }
        assertEquals("SwitchBot", switchBot.name)
        assertEquals(SignatureClass.HOME, switchBot.kind)
        assertEquals(6, switchBot.colorIndex)
        assertTrue(switchBot.decode != null)
        assertTrue(switchBot.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0969 })
        assertTrue(switchBot.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text == "FD3D" })
        val shelly = stock.single { it.id == "fleet-shelly-blu" }
        assertEquals(SignatureClass.HOME, shelly.kind)
        assertEquals(
            listOf("SBDW-002C", "SBBT-002C", "SBHT-003C", "SBMO-003Z"),
            shelly.rules.map { it.text },
        )
        assertNull(shelly.decode)
        assertFalse(shelly.rules.any { it.companyId == 0x0BA9 || it.text.equals("FCD2", true) })
        val radar = stock.single { it.id == "fleet-hilink-ld2410" }
        assertEquals("Hi-Link LD2410 radar", radar.name)
        assertEquals("HLK-LD2410*", radar.rules.single().text)
        assertNull(radar.decode)
        val aranet = stock.single { it.id == "fleet-aranet" }
        assertEquals(SignatureClass.HOME, aranet.kind)
        assertEquals("Aranet4 *", aranet.rules.single { it.kind == RuleKind.NAME_GLOB }.text)
        assertTrue(aranet.decode != null)
        val airthings = stock.single { it.id == "fleet-airthings" }
        assertEquals(0x0334, airthings.rules.single().companyId)
        assertTrue(airthings.notes.contains("serial"))
        assertTrue(airthings.decode != null)
        val eye = stock.single { it.id == "fleet-teltonika-eye" }
        assertEquals("Teltonika EYE", eye.name)
        assertEquals(SignatureClass.BEACON, eye.kind)
        assertEquals(3, eye.colorIndex)
        assertEquals(RuleKind.MANUFACTURER_DATA, eye.rules.single().kind)
        assertEquals(0x089A, eye.rules.single().companyId)
        assertEquals("01", eye.rules.single().dataPrefixHex)
        assertNull(eye.decode)
        val routers = stock.single { it.id == "fleet-teltonika" }
        assertTrue(routers.rules.all { it.radio == RadioKind.WIFI })

        val bot = hear(200).copy(manufacturerId = 0x0969, manufacturerDataHex = "6909")
        val botService = hear(201, uuids = listOf("FD3D"))
        val nordic = hear(202).copy(manufacturerId = 0x0059)
        val botWifi = wifi("02:00:00:00:02:03", "SwitchBot")
        val door = hear(204, name = "SBDW-002C")
        val button = hear(205, name = "sbbt-002c")
        val climate = hear(206, name = "SBHT-003C")
        val motion = hear(207, name = "SBMO-003Z")
        val doorHome = hear(208, name = "SBDW-002C", uuids = listOf("FCD2"))
        val doorShort = hear(209, name = "SBDW-002")
        val doorLong = hear(210, name = "SBDW-002CX")
        val allterco = hear(211).copy(manufacturerId = 0x0BA9)
        val doorWifi = wifi("02:00:00:00:02:12", "SBDW-002C")
        val ld = hear(213, name = "HLK-LD2410_27AF")
        val ldB = hear(214, name = "HLK-LD2410B_522B")
        val ldOther = hear(215, name = "HLK-LD2411")
        val ldWifi = wifi("02:00:00:00:02:16", "HLK-LD2410_27AF")
        val jieli = hear(217).copy(manufacturerId = 0x05D6, manufacturerDataHex = "08004A4C414953444B")
        val aranetId = hear(218).copy(manufacturerId = 0x0702)
        val aranetService = hear(219, uuids = listOf("FCE0"))
        val aranetName = hear(220, name = "Aranet4 20A65")
        val aranetBare = hear(221, name = "Aranet4")
        val aranet2 = hear(222, name = "Aranet2 12345")
        val aranetWifi = wifi("02:00:00:00:02:23", "Aranet4 20A65")
        val wave = hear(224).copy(manufacturerId = 0x0334, manufacturerDataHex = "78563412")
        val waveName = hear(225, name = "Airthings")
        val waveWifi = wifi("02:00:00:00:02:26", "Airthings")
        val eyeHit = hear(227).copy(manufacturerId = 0x089A, manufacturerDataHex = "01B70B722800230100046C")
        val eyeBare = hear(228).copy(manufacturerId = 0x089A)
        val eyeOther = hear(229).copy(manufacturerId = 0x089A, manufacturerDataHex = "02")
        val eyeWifi = wifi("02:00:00:00:02:30", "TRLBS_00025")
        val rut = wifi("02:00:00:00:02:31", "RUTX11_1234")
        val jlabName = hear(232, name = "JLab Go Air")
        val espressif = hear(233).copy(manufacturerId = 0x02E5)
        val hits = SignatureEngine().match(
            listOf(
                bot, botService, nordic, botWifi, door, button, climate, motion, doorHome, doorShort,
                doorLong, allterco, doorWifi, ld, ldB, ldOther, ldWifi, jieli, aranetId, aranetService,
                aranetName, aranetBare, aranet2, aranetWifi, wave, waveName, waveWifi, eyeHit, eyeBare,
                eyeOther, eyeWifi, rut, jlabName, espressif,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-switchbot"), ids(bot))
        assertEquals(setOf("fleet-switchbot"), ids(botService))
        assertFalse("Nordic company id", "fleet-switchbot" in ids(nordic))
        assertFalse("SwitchBot Wi-Fi", "fleet-switchbot" in ids(botWifi))
        assertEquals(setOf("fleet-shelly-blu"), ids(door))
        assertEquals(setOf("fleet-shelly-blu"), ids(button))
        assertEquals(setOf("fleet-shelly-blu"), ids(climate))
        assertEquals(setOf("fleet-shelly-blu"), ids(motion))
        assertTrue("Shelly name", "fleet-shelly-blu" in ids(doorHome))
        assertTrue("BTHome service", "fleet-bthome" in ids(doorHome))
        assertFalse("short Shelly name", "fleet-shelly-blu" in ids(doorShort))
        assertFalse("longer Shelly name", "fleet-shelly-blu" in ids(doorLong))
        assertFalse("Allterco company id", "fleet-shelly-blu" in ids(allterco))
        assertFalse("Shelly Wi-Fi", "fleet-shelly-blu" in ids(doorWifi))
        assertEquals(setOf("fleet-hilink-ld2410"), ids(ld))
        assertEquals(setOf("fleet-hilink-ld2410"), ids(ldB))
        assertFalse("other Hi-Link", "fleet-hilink-ld2410" in ids(ldOther))
        assertFalse("radar Wi-Fi", "fleet-hilink-ld2410" in ids(ldWifi))
        assertFalse("Jieli company id", "fleet-jlab" in ids(jieli))
        assertTrue("Aranet company", "fleet-aranet" in ids(aranetId))
        assertTrue("Aranet service", "fleet-aranet" in ids(aranetService))
        assertTrue("Aranet name", "fleet-aranet" in ids(aranetName))
        assertFalse("bare Aranet4", "fleet-aranet" in ids(aranetBare))
        assertFalse("Aranet2", "fleet-aranet" in ids(aranet2))
        assertFalse("Aranet Wi-Fi", "fleet-aranet" in ids(aranetWifi))
        assertEquals(setOf("fleet-airthings"), ids(wave))
        assertFalse("Airthings name", "fleet-airthings" in ids(waveName))
        assertFalse("Airthings Wi-Fi", "fleet-airthings" in ids(waveWifi))
        assertEquals(setOf("fleet-teltonika-eye"), ids(eyeHit))
        assertFalse("Teltonika company id alone", "fleet-teltonika-eye" in ids(eyeBare))
        assertFalse("other Teltonika prefix", "fleet-teltonika-eye" in ids(eyeOther))
        assertFalse("EYE Wi-Fi", "fleet-teltonika-eye" in ids(eyeWifi))
        assertFalse("router is not EYE", "fleet-teltonika-eye" in ids(rut))
        assertTrue("RUT router", "fleet-teltonika" in ids(rut))
        assertEquals(setOf("fleet-jlab"), ids(jlabName))
        assertFalse("Espressif company id", "fleet-scentair" in ids(espressif))
        assertTrue(ids(espressif).isEmpty())
    }

    @Test
    fun catalog146AddsTheFulifeName() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(listOf("fleet-alliance-bt"), ADDED_IN_V146)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val row = stock.single { it.id == "fleet-alliance-bt" }
        assertEquals("Alliance bt", row.name)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertFalse("fleet-alliance-bt" in watched)
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertEquals(SignatureClass.HOME, row.kind)
        assertEquals(6, row.colorIndex)
        assertNull(row.decode)
        val rule = row.rules.single()
        assertEquals(RuleKind.NAME_GLOB, rule.kind)
        assertEquals("Fulife", rule.text)
        assertEquals(RadioKind.BLE, rule.radio)
        assertEquals(0, rule.companyId)
        assertFalse(row.rules.any { it.kind == RuleKind.SERVICE_UUID })
        assertFalse(row.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertFalse(row.rules.any { it.kind == RuleKind.MANUFACTURER_DATA })

        val exact = hear(240, name = "Fulife")
        val upper = hear(241, name = "FULIFE")
        val extra = hear(242, name = "Fulife Extra")
        val mine = hear(243, name = "My Fulife")
        val person = hear(244, name = "Mike Z")
        val wifiName = wifi("02:00:00:00:02:45", "Fulife")
        val telink = hear(246).copy(manufacturerId = 0x0211, manufacturerDataHex = "A013")
        val service = hear(247, uuids = listOf("FEF1"))
        val hits = SignatureEngine().match(
            listOf(exact, upper, extra, mine, person, wifiName, telink, service),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-alliance-bt"), ids(exact))
        assertEquals(setOf("fleet-alliance-bt"), ids(upper))
        assertFalse("longer name", "fleet-alliance-bt" in ids(extra))
        assertFalse("name with a prefix", "fleet-alliance-bt" in ids(mine))
        assertFalse("Mike Z", "fleet-alliance-bt" in ids(person))
        assertFalse("Wi-Fi name", "fleet-alliance-bt" in ids(wifiName))
        assertFalse("Telink company id", "fleet-alliance-bt" in ids(telink))
        assertFalse("member service", "fleet-alliance-bt" in ids(service))
    }

    @Test
    fun catalog147AddsSonnet3() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(listOf("fleet-sonnet-3"), ADDED_IN_V147)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val row = stock.single { it.id == "fleet-sonnet-3" }
        assertEquals("SONNET 3", row.name)
        assertTrue(row.builtIn)
        assertTrue(row.enabled)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertFalse("fleet-sonnet-3" in watched)
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        assertTrue(row.notes.endsWith("Pattern match, not a person."))
        assertEquals(SignatureClass.HEALTH, row.kind)
        assertEquals(8, row.colorIndex)
        assertNull(row.decode)
        val rule = row.rules.single()
        assertEquals(RuleKind.NAME_GLOB, rule.kind)
        assertEquals("SONNET 3", rule.text)
        assertEquals(RadioKind.BLE, rule.radio)
        assertEquals(0, rule.companyId)
        assertFalse(row.rules.any { it.kind == RuleKind.SERVICE_UUID })
        assertFalse(row.rules.any { it.kind == RuleKind.MANUFACTURER_ID })
        assertFalse(row.rules.any { it.kind == RuleKind.MANUFACTURER_DATA })

        val exact = hear(260, name = "SONNET 3")
        val lower = hear(261, name = "sonnet 3")
        val eas = hear(262, name = "SONNET 3 EAS")
        val older = hear(263, name = "SONNET 2")
        val bare = hear(264, name = "SONNET")
        val mine = hear(265, name = "My SONNET 3")
        val renamed = hear(266, name = "Martin Hearing Device")
        val wifiName = wifi("02:00:00:00:02:60", "SONNET 3")
        val company = hear(268).copy(manufacturerId = 0x0647)
        val asha = hear(269, uuids = listOf("FDF0"))
        val mfi = hear(270, uuids = listOf("7D74F4BD-C74A-4431-862C-CCE884371592"))
        val both = appearance("02:00:00:00:02:71", 0x0A43).copy(name = "SONNET 3")
        val hits = SignatureEngine().match(
            listOf(exact, lower, eas, older, bare, mine, renamed, wifiName, company, asha, mfi, both),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-sonnet-3"), ids(exact))
        assertEquals(setOf("fleet-sonnet-3"), ids(lower))
        assertFalse("EAS name", "fleet-sonnet-3" in ids(eas))
        assertFalse("SONNET 2", "fleet-sonnet-3" in ids(older))
        assertFalse("bare SONNET", "fleet-sonnet-3" in ids(bare))
        assertFalse("name with a prefix", "fleet-sonnet-3" in ids(mine))
        assertFalse("renamed", "fleet-sonnet-3" in ids(renamed))
        assertFalse("Wi-Fi name", "fleet-sonnet-3" in ids(wifiName))
        assertFalse("company id", "fleet-sonnet-3" in ids(company))
        assertEquals(setOf("fleet-hearing-aid"), ids(asha))
        assertEquals(setOf("fleet-hearing-aid"), ids(mfi))
        assertEquals(setOf("fleet-sonnet-3", "fleet-hearing-aid"), ids(both))
    }

    @Test
    fun catalog148AddsEightRows() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(
            listOf(
                "fleet-qingping",
                "fleet-mikrotik-tag",
                "fleet-hormann",
                "fleet-sensirion",
                "fleet-tilt",
                "fleet-ble-scale",
                "fleet-chefiq",
                "fleet-ela",
            ),
            ADDED_IN_V148,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V148) {
            val row = stock.single { it.id == id }
            assertTrue(row.builtIn)
            assertTrue(row.enabled)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
            assertFalse(id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode?.fields?.singleOrNull { it.id == "temp" })
        }

        val qingping = stock.single { it.id == "fleet-qingping" }
        assertEquals("Qingping", qingping.name)
        assertEquals(SignatureClass.HOME, qingping.kind)
        assertEquals(6, qingping.colorIndex)
        assertNull(qingping.decode)
        assertEquals(listOf(bleUuid("FDCD")), qingping.rules)

        val tag = stock.single { it.id == "fleet-mikrotik-tag" }
        assertEquals("MikroTik BLE tag", tag.name)
        assertEquals(SignatureClass.BEACON, tag.kind)
        assertEquals(3, tag.colorIndex)
        assertEquals(listOf(bleMfgData(0x094F, "01")), tag.rules)
        assertEquals("battery", tag.decode?.fields?.last()?.id)

        val door = stock.single { it.id == "fleet-hormann" }
        assertEquals("Hörmann", door.name)
        assertEquals(SignatureClass.HOME, door.kind)
        assertEquals(6, door.colorIndex)
        assertNull(door.decode)
        assertEquals("669A9001-0008-968F-E311-6050405558B3", door.rules.single().text)

        val air = stock.single { it.id == "fleet-sensirion" }
        assertEquals("Sensirion", air.name)
        assertEquals(SignatureClass.HOME, air.kind)
        assertNull(air.decode)
        assertEquals(listOf("MyCO2", "SHT4? Gadget"), air.rules.map { it.text })

        val tilt = stock.single { it.id == "fleet-tilt" }
        assertEquals("Tilt hydrometer", tilt.name)
        assertEquals(SignatureClass.HOME, tilt.kind)
        assertNull(tilt.decode)
        assertEquals(listOf(bleMfgData(0x004C, "0215A495BB")), tilt.rules)

        val scale = stock.single { it.id == "fleet-ble-scale" }
        assertEquals("BLE scale", scale.name)
        assertEquals(SignatureClass.HEALTH, scale.kind)
        assertEquals(8, scale.colorIndex)
        assertNull(scale.decode)
        assertEquals(listOf("181D", "181B"), scale.rules.map { it.text })

        val chef = stock.single { it.id == "fleet-chefiq" }
        assertEquals("Chef iQ", chef.name)
        assertEquals(SignatureClass.HOME, chef.kind)
        assertEquals(listOf(bleMfg(0x05CD), bleGlob("CQ60")), chef.rules)
        assertEquals("battery", chef.decode?.fields?.single()?.id)

        val ela = stock.single { it.id == "fleet-ela" }
        assertEquals("ELA Innovation", ela.name)
        assertEquals(SignatureClass.BEACON, ela.kind)
        assertEquals(3, ela.colorIndex)
        assertEquals(listOf(bleMfg(0x0757)), ela.rules)
        assertFalse(ela.decode?.fields.orEmpty().any { it.id == "magnet" })

        val fdcd = hear(280, uuids = listOf("FDCD"))
        val fdcdData = hear(281).copy(
            serviceUuids = emptyList(),
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FDCD", "08096F1C40342D58"))),
        )
        val fe95 = hear(282, uuids = listOf("FE95"))
        val bothQing = hear(283, uuids = listOf("FDCD", "FE95"))
        val fff9 = hear(284, uuids = listOf("FFF9"))
        val qingWifi = wifi("02:00:00:00:02:85", "Qingping")

        val tagHit = mfg(286, 0x094F, "010010A90000FDFF010000806BE866000062")
        val tagShort = mfg(287, 0x094F, "01")
        val tagOther = mfg(288, 0x094F, "020010A90000FDFF010000806BE866000062")
        val tagBare = mfg(289, 0x094F, "")
        val tagLocked = mfg(290, 0x094F, "010110A90000FDFF010000806BE866000062")
        val router = wifi("02:00:00:00:02:91", "MikroTik-AB12")

        val doorHit = hear(292, uuids = listOf("669a9001-0008-968f-e311-6050405558b3"))
        val doorCompany = mfg(293, 0x07B4, "01022D200000")
        val doorOther = hear(294, uuids = listOf("669A9001-0008-968F-E311-6050405558B4"))

        val myCo2 = hear(295, name = "MyCO2")
        val myCo2Lower = hear(296, name = "myco2")
        val sht40 = hear(297, name = "SHT40 Gadget")
        val sht41 = hear(298, name = "SHT41 Gadget")
        val sht45 = hear(299, name = "SHT45 Gadget")
        val sht30 = hear(300, name = "SHT30 Gadget")
        val shtBare = hear(301, name = "SHT40")
        val sensCompany = mfg(302, 0x06D5, "0102")
        val sensWifi = wifi("02:00:00:00:03:03", "MyCO2")

        val tiltRed = mfg(304, 0x004C, "0215A495BB10C5B14B44B5121370F02D74DE")
        val tiltPink = mfg(305, 0x004C, "0215A495BB80")
        val otherBeacon = mfg(306, 0x004C, "0215FFFFFFFF")
        val swappedTilt = mfg(307, 0x4C00, "0215A495BB10")

        val weight = hear(308, uuids = listOf("181D"))
        val body = hear(309, uuids = listOf("181B"))
        val scaleBand = hear(310, uuids = listOf("181D")).copy(
            manufacturerId = 0x0157,
            manufacturerDataHex = "C8478CC09589",
        )
        val heart = hear(311, uuids = listOf("180D"))

        val chefCompany = mfg(312, 0x05CD, "014063" + "00".repeat(15))
        val chefNew = mfg(313, 0x05CD, "0150" + "00".repeat(16))
        val chefName = hear(314, name = "CQ60")
        val chefLong = hear(315, name = "CQ60 extra")
        val chefWifi = wifi("02:00:00:00:03:16", "CQ60")

        val elaHit = mfg(317, 0x0757, "124D0A")
        val elaRh = mfg(318, 0x0757, "213012B80A")
        val elaOther = mfg(319, 0x0757, "32")
        val elaName = hear(320, name = "P T EN 80906F")
        val elaGeneric = hear(321).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("2A6E", "0A4D"))),
        )

        val hits = SignatureEngine().match(
            listOf(
                fdcd, fdcdData, fe95, bothQing, fff9, qingWifi,
                tagHit, tagShort, tagOther, tagBare, tagLocked, router,
                doorHit, doorCompany, doorOther,
                myCo2, myCo2Lower, sht40, sht41, sht45, sht30, shtBare, sensCompany, sensWifi,
                tiltRed, tiltPink, otherBeacon, swappedTilt,
                weight, body, scaleBand, heart,
                chefCompany, chefNew, chefName, chefLong, chefWifi,
                elaHit, elaRh, elaOther, elaName, elaGeneric,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)
        assertEquals(setOf("fleet-qingping"), ids(fdcd))
        assertEquals(setOf("fleet-qingping"), ids(fdcdData))
        assertEquals(setOf("fleet-xiaomi-mihome"), ids(fe95))
        assertEquals(setOf("fleet-qingping", "fleet-xiaomi-mihome"), ids(bothQing))
        assertFalse("FFF9", "fleet-qingping" in ids(fff9))
        assertFalse("Qingping Wi-Fi", "fleet-qingping" in ids(qingWifi))

        assertEquals(setOf("fleet-mikrotik-tag"), ids(tagHit))
        assertEquals(setOf("fleet-mikrotik-tag"), ids(tagShort))
        assertFalse("other version", "fleet-mikrotik-tag" in ids(tagOther))
        assertFalse("company id alone", "fleet-mikrotik-tag" in ids(tagBare))
        assertEquals(setOf("fleet-mikrotik-tag"), ids(tagLocked))
        assertEquals(setOf("fleet-mikrotik"), ids(router))
        assertFalse("router name", "fleet-mikrotik-tag" in ids(router))

        assertEquals(setOf("fleet-hormann"), ids(doorHit))
        assertFalse("company id alone", "fleet-hormann" in ids(doorCompany))
        assertFalse("other service", "fleet-hormann" in ids(doorOther))

        assertEquals(setOf("fleet-sensirion"), ids(myCo2))
        assertEquals(setOf("fleet-sensirion"), ids(myCo2Lower))
        assertEquals(setOf("fleet-sensirion"), ids(sht40))
        assertEquals(setOf("fleet-sensirion"), ids(sht41))
        assertEquals(setOf("fleet-sensirion"), ids(sht45))
        assertFalse("SHT30", "fleet-sensirion" in ids(sht30))
        assertFalse("bare SHT40", "fleet-sensirion" in ids(shtBare))
        assertFalse("company id", "fleet-sensirion" in ids(sensCompany))
        assertFalse("Sensirion Wi-Fi", "fleet-sensirion" in ids(sensWifi))

        assertEquals(setOf("fleet-tilt"), ids(tiltRed))
        assertEquals(setOf("fleet-tilt"), ids(tiltPink))
        assertEquals(setOf("fleet-ibeacon"), ids(otherBeacon))
        assertFalse("swapped company", "fleet-tilt" in ids(swappedTilt))
        assertTrue("swapped still iBeacon", "fleet-ibeacon" in ids(swappedTilt))

        assertEquals(setOf("fleet-ble-scale"), ids(weight))
        assertEquals(setOf("fleet-ble-scale"), ids(body))
        assertEquals(setOf("fleet-ble-scale", "fleet-huami"), ids(scaleBand))
        assertFalse("heart-rate service", "fleet-ble-scale" in ids(heart))

        assertEquals(setOf("fleet-chefiq"), ids(chefCompany))
        assertEquals(setOf("fleet-chefiq"), ids(chefNew))
        assertEquals(setOf("fleet-chefiq"), ids(chefName))
        assertFalse("longer name", "fleet-chefiq" in ids(chefLong))
        assertFalse("Chef iQ Wi-Fi", "fleet-chefiq" in ids(chefWifi))

        assertEquals(setOf("fleet-ela"), ids(elaHit))
        assertEquals(setOf("fleet-ela"), ids(elaRh))
        assertEquals(setOf("fleet-ela"), ids(elaOther))
        assertFalse("serial name", "fleet-ela" in ids(elaName))
        assertFalse("generic temperature", "fleet-ela" in ids(elaGeneric))

        assertEquals("Temperature", field(elaHit, "fleet-ela", "frame"))
        assertEquals("26.37 °C", field(elaHit, "fleet-ela", "temperature"))
        assertNull(field(elaHit, "fleet-ela", "humidity"))
        assertEquals("Temperature + humidity", field(elaRh, "fleet-ela", "frame"))
        assertEquals("48 %", field(elaRh, "fleet-ela", "humidity"))
        assertEquals("27.44 °C", field(elaRh, "fleet-ela", "temperature_rh"))
        assertEquals("50", field(elaOther, "fleet-ela", "frame"))
        assertNull(field(elaOther, "fleet-ela", "temperature"))

        assertEquals("Clear", field(tagHit, "fleet-mikrotik-tag", "encrypted"))
        assertEquals("Open", field(tagHit, "fleet-mikrotik-tag", "reed"))
        assertEquals("no", field(tagHit, "fleet-mikrotik-tag", "tilt"))
        assertEquals("no", field(tagHit, "fleet-mikrotik-tag", "fall"))
        assertEquals("98 %", field(tagHit, "fleet-mikrotik-tag", "battery"))
        assertNull(field(tagHit, "fleet-mikrotik-tag", "temperature"))
        assertNull(field(tagShort, "fleet-mikrotik-tag", "battery"))
        assertEquals("Encrypted", field(tagLocked, "fleet-mikrotik-tag", "encrypted"))
        assertNull(field(tagLocked, "fleet-mikrotik-tag", "battery"))
        assertNull(field(tagLocked, "fleet-mikrotik-tag", "reed"))

        assertEquals("99 %", field(chefCompany, "fleet-chefiq", "battery"))
        assertNull(field(chefNew, "fleet-chefiq", "battery"))
        assertNull(field(chefName, "fleet-chefiq", "battery"))
        assertNull(field(scaleBand, "fleet-huami", "activity_hr"))
    }

    @Test
    fun catalog149AddsSevenRowsAndFixesGoproAndKontakt() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(
            listOf(
                "fleet-pebble",
                "fleet-sesame",
                "fleet-hubble",
                "fleet-zwift",
                "fleet-feniex",
                "fleet-vgate",
                "fleet-canon-printer",
            ),
            ADDED_IN_V149,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V149) {
            val row = stock.single { it.id == id }
            assertTrue(row.builtIn)
            assertTrue(row.enabled)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
            assertFalse(id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
        }

        val pebble = stock.single { it.id == "fleet-pebble" }
        assertEquals("Pebble", pebble.name)
        assertEquals(SignatureClass.WEARABLE, pebble.kind)
        assertEquals(3, pebble.colorIndex)
        assertEquals(listOf(0x0154, 0x0EEA), pebble.rules.filter { it.kind == RuleKind.MANUFACTURER_ID }.map { it.companyId })
        assertEquals("FED9", pebble.rules.single { it.kind == RuleKind.SERVICE_UUID }.text)

        val sesame = stock.single { it.id == "fleet-sesame" }
        assertEquals(SignatureClass.LOCK, sesame.kind)
        assertEquals(6, sesame.colorIndex)
        assertNull(sesame.decode)
        assertEquals(listOf(bleMfg(0x055A), bleUuid("FD81")), sesame.rules)

        val hubble = stock.single { it.id == "fleet-hubble" }
        assertEquals(SignatureClass.BEACON, hubble.kind)
        assertEquals(3, hubble.colorIndex)
        assertEquals(listOf(bleUuid("FCA6")), hubble.rules)
        assertEquals(listOf("version", "sequence"), hubble.decode?.fields?.map { it.id })

        val zwift = stock.single { it.id == "fleet-zwift" }
        assertEquals("Zwift controller", zwift.name)
        assertEquals(SignatureClass.OTHER, zwift.kind)
        assertEquals(6, zwift.colorIndex)
        assertEquals(5, zwift.rules.size)
        assertTrue(zwift.rules.all { it.kind == RuleKind.MANUFACTURER_DATA && it.companyId == 0x094A })

        val feniex = stock.single { it.id == "fleet-feniex" }
        assertEquals(SignatureClass.VEHICLE, feniex.kind)
        assertEquals(7, feniex.colorIndex)
        assertEquals(listOf(bleGlob("Feniex 4200")), feniex.rules)

        val vgate = stock.single { it.id == "fleet-vgate" }
        assertEquals(SignatureClass.VEHICLE, vgate.kind)
        assertEquals(listOf(bleGlob("IOS-Vlink")), vgate.rules)

        val printer = stock.single { it.id == "fleet-canon-printer" }
        assertEquals(SignatureClass.HOME, printer.kind)
        assertEquals(
            listOf(
                MatchRule(RuleKind.NAME_GLOB, text = "Canon_ij_*", radio = RadioKind.WIFI),
                MatchRule(RuleKind.NAME_GLOB, text = "DIRECT-????-TR4700series", radio = RadioKind.WIFI),
                MatchRule(RuleKind.NAME_GLOB, text = "DIRECT-????-G6000series", radio = RadioKind.WIFI),
            ),
            printer.rules,
        )

        val gopro = stock.single { it.id == "fleet-gopro" }
        assertEquals(0x02F2, gopro.decode?.companyId)
        assertTrue(gopro.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x02F2 })
        val kontakt = stock.single { it.id == "fleet-kontakt" }
        assertTrue(kontakt.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text == "FE6A" })

        val pebbleHit = mfg(330, 0x0154, "0043353034343436413332454E0E1804030000")
        val pebbleFlags = mfg(331, 0x0154, "0043353034343436413332454E0E1804030003")
        val pebbleShort = mfg(332, 0x0154, "0043353034343436413332454E")
        val pebbleEmpty = mfg(333, 0x0154, "")
        val pebbleCore = mfg(334, 0x0EEA, "0043353034343436413332454E0E1804030000")
        val pebbleUuid = hear(335, uuids = listOf("FED9"))
        val pebbleName = hear(336, name = "Pebble 5DF8")
        val pebbleWifi = wifi("02:00:00:00:03:30", "Pebble")

        val sesameId = mfg(337, 0x055A, "050000")
        val sesameUuid = hear(338, uuids = listOf("FD81"))
        val sesameWifi = wifi("02:00:00:00:03:38", "Sesame")

        val hubbleUuid = hear(339, uuids = listOf("FCA6"))
        val hubbleData = hear(340).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCA6", "0001"))),
        )
        val hubbleSeq = hear(341, uuids = listOf("FCA6")).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FCA6", "07FF"))),
        )
        val hubbleOther = hear(342, uuids = listOf("FCA7"))
        val hubbleWifi = wifi("02:00:00:00:03:42", "Hubble")

        val playRight = mfg(343, 0x094A, "02AABB")
        val playLeft = mfg(344, 0x094A, "03")
        val rideRight = mfg(345, 0x094A, "07")
        val rideLeft = mfg(346, 0x094A, "08")
        val click = mfg(347, 0x094A, "09")
        val zwiftOther = mfg(348, 0x094A, "01")
        val zwiftBare = mfg(349, 0x094A, "")
        val zwiftWifi = wifi("02:00:00:00:03:49", "Zwift")

        val feniexHit = hear(350, name = "Feniex 4200")
        val feniexLower = hear(351, name = "feniex 4200")
        val feniexLong = hear(352, name = "Feniex 4200 extra")
        val feniexWifi = wifi("02:00:00:00:03:52", "Feniex 4200")

        val vgateHit = hear(353, name = "IOS-Vlink")
        val vgateLower = hear(354, name = "ios-vlink")
        val vgateClassic = hear(355, name = "ANDROID-VLINK")
        val vgateLong = hear(356, name = "IOS-Vlink Pro")
        val vgateWifi = wifi("02:00:00:00:03:56", "IOS-Vlink")

        val setup = wifi("02:00:00:00:03:57", "Canon_ij_Setup")
        val series = wifi("02:00:00:00:03:58", "Canon_ij_053xx_MG6800series")
        val setupBare = wifi("02:00:00:00:03:59", "Canon_ij")
        val setupBle = hear(360, name = "Canon_ij_Setup")
        val eos = hear(361, name = "EOSM50")

        val goproId = mfg(362, 0x02F2, "02073E000000000000000001")
        val goproSwapped = mfg(363, 0xF202, "02073E000000000000000001")
        val kontaktOnly = hear(364).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("FE6A", "0764F4250A00"))),
        )
        val kontaktName = hear(365, name = "Kontakt")

        val hits = SignatureEngine().match(
            listOf(
                pebbleHit, pebbleFlags, pebbleShort, pebbleEmpty, pebbleCore, pebbleUuid, pebbleName, pebbleWifi,
                sesameId, sesameUuid, sesameWifi,
                hubbleUuid, hubbleData, hubbleSeq, hubbleOther, hubbleWifi,
                playRight, playLeft, rideRight, rideLeft, click, zwiftOther, zwiftBare, zwiftWifi,
                feniexHit, feniexLower, feniexLong, feniexWifi,
                vgateHit, vgateLower, vgateClassic, vgateLong, vgateWifi,
                setup, series, setupBare, setupBle, eos,
                goproId, goproSwapped, kontaktOnly, kontaktName,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-pebble"), ids(pebbleHit))
        assertEquals(setOf("fleet-pebble"), ids(pebbleCore))
        assertEquals(setOf("fleet-pebble"), ids(pebbleUuid))
        assertEquals(setOf("fleet-pebble"), ids(pebbleEmpty))
        assertFalse("Pebble name", "fleet-pebble" in ids(pebbleName))
        assertFalse("Pebble Wi-Fi", "fleet-pebble" in ids(pebbleWifi))
        assertEquals("C504446A32EN", field(pebbleHit, "fleet-pebble", "serial"))
        assertEquals("4", field(pebbleHit, "fleet-pebble", "fw_major"))
        assertEquals("3", field(pebbleHit, "fleet-pebble", "fw_minor"))
        assertEquals("0", field(pebbleHit, "fleet-pebble", "fw_patch"))
        assertEquals("no", field(pebbleHit, "fleet-pebble", "recovery"))
        assertEquals("no", field(pebbleHit, "fleet-pebble", "first_use"))
        assertEquals("yes", field(pebbleFlags, "fleet-pebble", "recovery"))
        assertEquals("yes", field(pebbleFlags, "fleet-pebble", "first_use"))
        assertEquals("C504446A32EN", field(pebbleShort, "fleet-pebble", "serial"))
        assertNull(field(pebbleShort, "fleet-pebble", "fw_major"))
        assertNull(field(pebbleEmpty, "fleet-pebble", "serial"))
        assertEquals("C504446A32EN", field(pebbleCore, "fleet-pebble", "serial"))

        assertEquals(setOf("fleet-sesame"), ids(sesameId))
        assertEquals(setOf("fleet-sesame"), ids(sesameUuid))
        assertFalse("Sesame Wi-Fi", "fleet-sesame" in ids(sesameWifi))

        assertEquals(setOf("fleet-hubble"), ids(hubbleUuid))
        assertEquals(setOf("fleet-hubble"), ids(hubbleData))
        assertEquals(setOf("fleet-hubble"), ids(hubbleSeq))
        assertFalse("other Hubble uuid", "fleet-hubble" in ids(hubbleOther))
        assertFalse("Hubble Wi-Fi", "fleet-hubble" in ids(hubbleWifi))
        assertEquals("0", field(hubbleData, "fleet-hubble", "version"))
        assertEquals("1", field(hubbleData, "fleet-hubble", "sequence"))
        assertEquals("1", field(hubbleSeq, "fleet-hubble", "version"))
        assertEquals("1023", field(hubbleSeq, "fleet-hubble", "sequence"))

        assertEquals(setOf("fleet-zwift"), ids(playRight))
        assertEquals(setOf("fleet-zwift"), ids(playLeft))
        assertEquals(setOf("fleet-zwift"), ids(rideRight))
        assertEquals(setOf("fleet-zwift"), ids(rideLeft))
        assertEquals(setOf("fleet-zwift"), ids(click))
        assertFalse("other Zwift type", "fleet-zwift" in ids(zwiftOther))
        assertFalse("bare Zwift company", "fleet-zwift" in ids(zwiftBare))
        assertFalse("Zwift Wi-Fi", "fleet-zwift" in ids(zwiftWifi))
        assertEquals("Play right", field(playRight, "fleet-zwift", "device"))
        assertEquals("Play left", field(playLeft, "fleet-zwift", "device"))
        assertEquals("Ride right", field(rideRight, "fleet-zwift", "device"))
        assertEquals("Ride left", field(rideLeft, "fleet-zwift", "device"))
        assertEquals("Click", field(click, "fleet-zwift", "device"))

        assertEquals(setOf("fleet-feniex"), ids(feniexHit))
        assertEquals(setOf("fleet-feniex"), ids(feniexLower))
        assertFalse("longer Feniex name", "fleet-feniex" in ids(feniexLong))
        assertFalse("Feniex Wi-Fi", "fleet-feniex" in ids(feniexWifi))

        assertEquals(setOf("fleet-vgate"), ids(vgateHit))
        assertEquals(setOf("fleet-vgate"), ids(vgateLower))
        assertFalse("Classic name", "fleet-vgate" in ids(vgateClassic))
        assertFalse("longer Vgate name", "fleet-vgate" in ids(vgateLong))
        assertFalse("Vgate Wi-Fi", "fleet-vgate" in ids(vgateWifi))

        assertEquals(setOf("fleet-canon-printer"), ids(setup))
        assertEquals(setOf("fleet-canon-printer"), ids(series))
        assertFalse("bare Canon_ij", "fleet-canon-printer" in ids(setupBare))
        assertFalse("printer Bluetooth", "fleet-canon-printer" in ids(setupBle))
        assertFalse("camera name", "fleet-canon-printer" in ids(eos))
        assertEquals(setOf("fleet-canon"), ids(eos))
        assertFalse("setup is not a camera", "fleet-canon" in ids(setup))

        assertEquals(setOf("fleet-gopro"), ids(goproId))
        assertFalse("swapped GoPro company", "fleet-gopro" in ids(goproSwapped))
        assertEquals("HERO12 Black", field(goproId, "fleet-gopro", "model"))
        assertNull(field(goproSwapped, "fleet-gopro", "model"))
        assertEquals(setOf("fleet-kontakt"), ids(kontaktOnly))
        assertEquals(setOf("fleet-kontakt"), ids(kontaktName))
    }

    @Test
    fun catalog150AddsEightRowsAndTightensThree() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(
            listOf(
                "fleet-specialized-turbo",
                "fleet-bm6",
                "fleet-husqvarna",
                "fleet-medcom-inspector",
                "fleet-improv",
                "fleet-eq3",
                "fleet-pinecil",
                "fleet-eufy-scale",
            ),
            ADDED_IN_V150,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V150) {
            val row = stock.single { it.id == id }
            assertTrue(row.builtIn)
            assertTrue(row.enabled)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
            assertFalse(id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
        }
        listOf("fleet-tpms-ble", "fleet-victron", "fleet-ecoflow").forEach { id ->
            assertFalse(id, hexNote.containsMatchIn(stock.single { it.id == id }.notes))
        }

        val turbo = stock.single { it.id == "fleet-specialized-turbo" }
        assertEquals("Specialized Turbo", turbo.name)
        assertEquals(SignatureClass.VEHICLE, turbo.kind)
        assertEquals(7, turbo.colorIndex)
        assertNull(turbo.decode)
        assertEquals(
            listOf(
                bleMfgData(0x004C, "0215545552424F484D49"),
                bleMfgData(0x0059, "545552424F484D49"),
                bleGlob("WSBC*"),
            ),
            turbo.rules,
        )

        val bm6 = stock.single { it.id == "fleet-bm6" }
        assertEquals(SignatureClass.VEHICLE, bm6.kind)
        assertEquals(7, bm6.colorIndex)
        assertEquals(listOf(bleMfgData(0x004C, "02153BA29CD9A42C894856BADAF2606EF777")), bm6.rules)

        val husq = stock.single { it.id == "fleet-husqvarna" }
        assertEquals(SignatureClass.HOME, husq.kind)
        assertEquals(6, husq.colorIndex)
        assertEquals(
            listOf(bleMfg(0x0426), bleUuid("98bd0001-0b0e-421a-84e5-ddbf75dc6de4")),
            husq.rules,
        )

        val inspector = stock.single { it.id == "fleet-medcom-inspector" }
        assertEquals("Inspector BLE", inspector.name)
        assertEquals(SignatureClass.HOME, inspector.kind)
        assertEquals(
            listOf(
                bleGlob("InspectorBLE-????"),
                bleUuid("39b31fec-b63a-4ef7-b163-a7317872007f"),
            ),
            inspector.rules,
        )

        val improv = stock.single { it.id == "fleet-improv" }
        assertEquals("Improv Wi-Fi", improv.name)
        assertEquals(SignatureClass.HOME, improv.kind)
        assertEquals(listOf(bleUuid("00467768-6228-2272-4663-277478268000")), improv.rules)
        assertEquals("4677", improv.decode?.serviceUuid)

        val eq = stock.single { it.id == "fleet-eq3" }
        assertEquals(SignatureClass.THERMOSTAT, eq.kind)
        assertEquals(6, eq.colorIndex)
        assertEquals(listOf(bleGlob("CC-RT-BLE*"), bleGlob("CC-RT-M-BLE*")), eq.rules)

        val pine = stock.single { it.id == "fleet-pinecil" }
        assertEquals(SignatureClass.OTHER, pine.kind)
        assertEquals(listOf(bleGlob("Pinecil-*"), bleUuid("9eae1000-9d0d-48c5-AA55-33e27f9bc533")), pine.rules)

        val scale = stock.single { it.id == "fleet-eufy-scale" }
        assertEquals(SignatureClass.HEALTH, scale.kind)
        assertEquals(8, scale.colorIndex)
        assertEquals(listOf(bleGlob("eufy T91??*")), scale.rules)

        val victron = stock.single { it.id == "fleet-victron" }
        assertTrue(victron.rules.any { it.kind == RuleKind.MANUFACTURER_DATA && it.companyId == 0x02E1 && it.dataPrefixHex == "10" })
        assertFalse(victron.rules.any { it.kind == RuleKind.MANUFACTURER_ID })

        val turboApple = mfg(430, 0x004C, "0215545552424F484D493230313701000000")
        val turboNordic = mfg(431, 0x0059, "545552424F484D4901")
        val turboName = hear(432, name = "WSBC001057439S")
        val turboExact = hear(433, name = "SPECIALIZED")
        val turboBareApple = mfg(434, 0x004C, "0215FFFFFFFF")
        val turboBareNordic = mfg(435, 0x0059, "00")
        val turboWifi = wifi("02:00:00:00:04:36", "WSBC001057439S")

        val bm6Hit = mfg(440, 0x004C, "02153BA29CD9A42C894856BADAF2606EF77700010002C5")
        val bm6Name = hear(441, name = "BM6")
        val bm6Guard = hear(442, name = "Battery Guard")

        val husqHit = mfg(450, 0x0426, "050486739F0F")
        val husqUuid = hear(451, uuids = listOf("98bd0001-0b0e-421a-84e5-ddbf75dc6de4"))
        val husqName = hear(452, name = "VANTSO")
        val husqWifi = wifi("02:00:00:00:04:53", "Husqvarna")

        val inspectorHit = hear(460, name = "InspectorBLE-AB12")
        val inspectorLower = hear(461, name = "inspectorble-ab12")
        val inspectorShort = hear(462, name = "InspectorBLE-AB1")
        val inspectorLong = hear(463, name = "InspectorBLE-ABCDE")
        val inspectorUuid = hear(464, uuids = listOf("39b31fec-b63a-4ef7-b163-a7317872007f"))
        val inspectorWifi = wifi("02:00:00:00:04:65", "InspectorBLE-AB12")

        val improvHit = hear(470, uuids = listOf("00467768-6228-2272-4663-277478268000")).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("4677", "010000000000"))),
        )
        val improvReady = hear(471, uuids = listOf("00467768-6228-2272-4663-277478268000")).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("4677", "04"))),
        )
        val improvShort = hear(472).copy(
            facts = RadioFacts(serviceData = listOf(ServiceDataRecord("4677", "020000000000"))),
        )
        val improvWifi = wifi("02:00:00:00:04:73", "Improv")

        val eqHit = hear(480, name = "CC-RT-BLE")
        val eqLong = hear(481, name = "CC-RT-BLE-EQ")
        val eqM = hear(482, name = "CC-RT-M-BLE")
        val eqBare = hear(483, name = "CC-RT")
        val eqWifi = wifi("02:00:00:00:04:84", "CC-RT-BLE")

        val pineHit = hear(490, name = "Pinecil-ABC1234")
        val pineBare = hear(491, name = "Pinecil")
        val pineUuid = hear(492, uuids = listOf("9eae1000-9d0d-48c5-AA55-33e27f9bc533"))
        val pineWifi = wifi("02:00:00:00:04:93", "Pinecil-ABC1234")

        val scaleHit = hear(500, name = "eufy T9146 C1")
        val scaleShort = hear(501, name = "eufy T9146")
        val scaleMiss = hear(502, name = "eufy T91")
        val camera = hear(503, name = "eufyCam")
        val scaleWifi = wifi("02:00:00:00:05:04", "eufy T9146 C1")

        val ecoName = hear(510, name = "EF-R3P")
        val ecoBrand = hear(511, name = "EcoFlow River")
        val ecoMfg = mfg(512, 0xB5B5, "1352363331")
        val ecoOther = mfg(513, 0xB5B5, "00")
        val ecoWifi = wifi("02:00:00:00:05:14", "EF-R3P")

        val victronHit = mfg(520, 0x02E1, "10AABB")
        val victronBare = mfg(521, 0x02E1, "")
        val victronOther = mfg(522, 0x02E1, "01AABB")
        val victronName = hear(523, name = "SmartSolar 100")

        val hits = SignatureEngine().match(
            listOf(
                turboApple, turboNordic, turboName, turboExact, turboBareApple, turboBareNordic, turboWifi,
                bm6Hit, bm6Name, bm6Guard,
                husqHit, husqUuid, husqName, husqWifi,
                inspectorHit, inspectorLower, inspectorShort, inspectorLong, inspectorUuid, inspectorWifi,
                improvHit, improvReady, improvShort, improvWifi,
                eqHit, eqLong, eqM, eqBare, eqWifi,
                pineHit, pineBare, pineUuid, pineWifi,
                scaleHit, scaleShort, scaleMiss, camera, scaleWifi,
                ecoName, ecoBrand, ecoMfg, ecoOther, ecoWifi,
                victronHit, victronBare, victronOther, victronName,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-specialized-turbo"), ids(turboApple))
        assertEquals(setOf("fleet-specialized-turbo"), ids(turboNordic))
        assertEquals(setOf("fleet-specialized-turbo"), ids(turboName))
        assertFalse("Specialized name", "fleet-specialized-turbo" in ids(turboExact))
        assertFalse("other iBeacon", "fleet-specialized-turbo" in ids(turboBareApple))
        assertTrue("other iBeacon stays iBeacon", "fleet-ibeacon" in ids(turboBareApple))
        assertFalse("bare Nordic", "fleet-specialized-turbo" in ids(turboBareNordic))
        assertFalse("WSBC Wi-Fi", "fleet-specialized-turbo" in ids(turboWifi))

        assertEquals(setOf("fleet-bm6"), ids(bm6Hit))
        assertFalse("BM6 name", "fleet-bm6" in ids(bm6Name))
        assertFalse("Battery Guard name", "fleet-bm6" in ids(bm6Guard))

        assertEquals(setOf("fleet-husqvarna"), ids(husqHit))
        assertEquals(setOf("fleet-husqvarna"), ids(husqUuid))
        assertFalse("custom mower name", "fleet-husqvarna" in ids(husqName))
        assertFalse("Husqvarna Wi-Fi", "fleet-husqvarna" in ids(husqWifi))

        assertEquals(setOf("fleet-medcom-inspector"), ids(inspectorHit))
        assertEquals(setOf("fleet-medcom-inspector"), ids(inspectorLower))
        assertEquals(setOf("fleet-medcom-inspector"), ids(inspectorUuid))
        assertFalse("Inspector short", "fleet-medcom-inspector" in ids(inspectorShort))
        assertFalse("Inspector long", "fleet-medcom-inspector" in ids(inspectorLong))
        assertFalse("Inspector Wi-Fi", "fleet-medcom-inspector" in ids(inspectorWifi))

        assertEquals(setOf("fleet-improv"), ids(improvHit))
        assertEquals(setOf("fleet-improv"), ids(improvReady))
        assertFalse("short Improv id", "fleet-improv" in ids(improvShort))
        assertFalse("Improv Wi-Fi name", "fleet-improv" in ids(improvWifi))
        assertEquals("Authorization required", field(improvHit, "fleet-improv", "state"))
        assertEquals("Provisioned", field(improvReady, "fleet-improv", "state"))

        assertEquals(setOf("fleet-eq3"), ids(eqHit))
        assertEquals(setOf("fleet-eq3"), ids(eqLong))
        assertEquals(setOf("fleet-eq3"), ids(eqM))
        assertFalse("CC-RT", "fleet-eq3" in ids(eqBare))
        assertFalse("eQ-3 Wi-Fi", "fleet-eq3" in ids(eqWifi))

        assertEquals(setOf("fleet-pinecil"), ids(pineHit))
        assertEquals(setOf("fleet-pinecil"), ids(pineUuid))
        assertFalse("Pinecil exact", "fleet-pinecil" in ids(pineBare))
        assertFalse("Pinecil Wi-Fi", "fleet-pinecil" in ids(pineWifi))

        assertEquals(setOf("fleet-eufy-scale"), ids(scaleHit))
        assertEquals(setOf("fleet-eufy-scale"), ids(scaleShort))
        assertFalse("short scale", "fleet-eufy-scale" in ids(scaleMiss))
        assertTrue("short scale stays a camera", "fleet-eufy" in ids(scaleMiss))
        assertEquals(setOf("fleet-eufy"), ids(camera))
        assertFalse("camera is not the scale", "fleet-eufy-scale" in ids(camera))
        assertEquals(setOf("fleet-eufy"), ids(scaleWifi))

        assertTrue("EcoFlow name", "fleet-ecoflow" in ids(ecoName))
        assertFalse("EcoFlow brand", "fleet-ecoflow" in ids(ecoBrand))
        assertEquals(setOf("fleet-ecoflow"), ids(ecoMfg))
        assertFalse("other EcoFlow frame", "fleet-ecoflow" in ids(ecoOther))
        assertFalse("EcoFlow Wi-Fi", "fleet-ecoflow" in ids(ecoWifi))
        assertEquals("R631", field(ecoMfg, "fleet-ecoflow", "model"))
        assertNull(field(ecoName, "fleet-ecoflow", "model"))
        assertNull(field(ecoOther, "fleet-ecoflow", "model"))

        assertTrue("Victron readout", "fleet-victron" in ids(victronHit))
        assertFalse("bare Victron", "fleet-victron" in ids(victronBare))
        assertFalse("other Victron frame", "fleet-victron" in ids(victronOther))
        assertTrue("SmartSolar", "fleet-victron" in ids(victronName))
    }

    @Test
    fun catalog152AddsFiveRows() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(
            listOf(
                "fleet-playerdata",
                "fleet-blink-charging",
                "fleet-rachio",
                "fleet-pwrview",
                "fleet-lg-sc9s",
            ),
            ADDED_IN_V152,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V152) {
            val row = stock.single { it.id == id }
            assertTrue(row.builtIn)
            assertTrue(row.enabled)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
            assertFalse(id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }

        val player = stock.single { it.id == "fleet-playerdata" }
        assertEquals("PlayerData", player.name)
        assertEquals(SignatureClass.WEARABLE, player.kind)
        assertEquals(3, player.colorIndex)
        assertEquals(listOf(bleMfgData(0x09B8, "0101")), player.rules)

        val charger = stock.single { it.id == "fleet-blink-charging" }
        assertEquals("Blink charger", charger.name)
        assertEquals(SignatureClass.HOME, charger.kind)
        assertEquals(6, charger.colorIndex)
        assertEquals(listOf(wifiGlob("Blink-L1-*"), wifiGlob("Blink-L2-*")), charger.rules)
        assertEquals(listOf(wifiGlob("BLINK-????")), stock.single { it.id == "fleet-blink" }.rules)

        val rachio = stock.single { it.id == "fleet-rachio" }
        assertEquals("Rachio", rachio.name)
        assertEquals(SignatureClass.HOME, rachio.kind)
        assertEquals(listOf(wifiGlob("Rachio-??????")), rachio.rules)

        val pwr = stock.single { it.id == "fleet-pwrview" }
        assertEquals("PWRview", pwr.name)
        assertEquals(SignatureClass.HOME, pwr.kind)
        assertEquals(listOf(wifiGlob("PWRview-?????")), pwr.rules)

        val bar = stock.single { it.id == "fleet-lg-sc9s" }
        assertEquals("LG SC9S", bar.name)
        assertEquals(SignatureClass.AUDIO, bar.kind)
        assertEquals(5, bar.colorIndex)
        assertEquals(listOf(bleGlob("LG_Speaker_SC9S_*"), wifiGlob("LG_Speaker_SC9S_*")), bar.rules)

        val playerHit = mfg(600, 0x09B8, "0101AABBCCDDEE")
        val playerBare = mfg(601, 0x09B8, "")
        val playerShort = mfg(602, 0x09B8, "01")
        val playerOther = mfg(603, 0x09B8, "0102AABB")
        val playerUuid = hear(604, uuids = listOf("24897AB7-4CCF-44B0-95E3-75C8D53629B2"))
        val playerWifi = wifi("02:00:00:00:06:05", "PD99")

        val l1 = wifi("02:00:00:00:06:10", "Blink-L1-0207-1638-123456")
        val l2 = wifi("02:00:00:00:06:11", "Blink-L2-0207-ISO-1234")
        val l1Lower = wifi("02:00:00:00:06:12", "blink-l1-0205-w-1")
        val l3 = wifi("02:00:00:00:06:13", "Blink-L3-0207-1638-123456")
        val camera = wifi("02:00:00:00:06:14", "BLINK-AB12")
        val chargerBle = hear(615, name = "Blink-L1-0207-1638-123456")

        val rachioHit = wifi("02:00:00:00:06:20", "Rachio-9C2E74")
        val rachioLower = wifi("02:00:00:00:06:21", "rachio-9c2e74")
        val rachioBare = wifi("02:00:00:00:06:22", "Rachio")
        val rachioShort = wifi("02:00:00:00:06:23", "Rachio-9C2E7")
        val rachioLong = wifi("02:00:00:00:06:24", "Rachio-9C2E740")
        val rachioBle = hear(625, name = "Rachio-9C2E74")

        val pwrHit = wifi("02:00:00:00:06:30", "PWRview-70492")
        val pwrSpace = wifi("02:00:00:00:06:31", "PWRview 70492")
        val pwrShort = wifi("02:00:00:00:06:32", "PWRview-7049")
        val pwrLong = wifi("02:00:00:00:06:33", "PWRview-704921")
        val pwrBare = wifi("02:00:00:00:06:34", "PWRview")
        val pwrBle = hear(635, name = "PWRview-70492")

        val barManual = hear(640, name = "LG_Speaker_SC9S_2129")
        val barHeard = hear(641, name = "LG_Speaker_SC9S_2129.l105")
        val barWifi = wifi("02:00:00:00:06:42", "LG_Speaker_SC9S_2129.l105")
        val barRenamed = hear(643, name = "Living Room")
        val barOther = hear(644, name = "LG_Speaker_S95QR_1234")
        val barBare = hear(645, name = "LG_Speaker_SC9S")

        val hits = SignatureEngine().match(
            listOf(
                playerHit, playerBare, playerShort, playerOther, playerUuid, playerWifi,
                l1, l2, l1Lower, l3, camera, chargerBle,
                rachioHit, rachioLower, rachioBare, rachioShort, rachioLong, rachioBle,
                pwrHit, pwrSpace, pwrShort, pwrLong, pwrBare, pwrBle,
                barManual, barHeard, barWifi, barRenamed, barOther, barBare,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-playerdata"), ids(playerHit))
        assertFalse("bare PlayerData company", "fleet-playerdata" in ids(playerBare))
        assertFalse("PlayerData prefix 01", "fleet-playerdata" in ids(playerShort))
        assertFalse("other PlayerData frame", "fleet-playerdata" in ids(playerOther))
        assertFalse("PlayerData service", "fleet-playerdata" in ids(playerUuid))
        assertFalse("PlayerData Wi-Fi", "fleet-playerdata" in ids(playerWifi))

        assertEquals(setOf("fleet-blink-charging"), ids(l1))
        assertEquals(setOf("fleet-blink-charging"), ids(l2))
        assertEquals(setOf("fleet-blink-charging"), ids(l1Lower))
        assertFalse("Blink L3", "fleet-blink-charging" in ids(l3))
        assertFalse("camera name", "fleet-blink-charging" in ids(camera))
        assertEquals(setOf("fleet-blink"), ids(camera))
        assertFalse("charger name on the camera row", "fleet-blink" in ids(l1))
        assertFalse("charger Bluetooth", "fleet-blink-charging" in ids(chargerBle))

        assertEquals(setOf("fleet-rachio"), ids(rachioHit))
        assertEquals(setOf("fleet-rachio"), ids(rachioLower))
        assertFalse("bare Rachio", "fleet-rachio" in ids(rachioBare))
        assertFalse("Rachio short", "fleet-rachio" in ids(rachioShort))
        assertFalse("Rachio long", "fleet-rachio" in ids(rachioLong))
        assertFalse("Rachio Bluetooth", "fleet-rachio" in ids(rachioBle))

        assertEquals(setOf("fleet-pwrview"), ids(pwrHit))
        assertFalse("PWRview space", "fleet-pwrview" in ids(pwrSpace))
        assertFalse("PWRview short", "fleet-pwrview" in ids(pwrShort))
        assertFalse("PWRview long", "fleet-pwrview" in ids(pwrLong))
        assertFalse("bare PWRview", "fleet-pwrview" in ids(pwrBare))
        assertFalse("PWRview Bluetooth", "fleet-pwrview" in ids(pwrBle))

        assertTrue("manual SC9S name", "fleet-lg-sc9s" in ids(barManual))
        assertTrue("longer SC9S name", "fleet-lg-sc9s" in ids(barHeard))
        assertEquals(setOf("fleet-lg-sc9s"), ids(barWifi))
        assertFalse("renamed bar", "fleet-lg-sc9s" in ids(barRenamed))
        assertFalse("other LG speaker", "fleet-lg-sc9s" in ids(barOther))
        assertFalse("SC9S without the tail", "fleet-lg-sc9s" in ids(barBare))
        assertTrue("speaker name stays on LG appliance", "fleet-lg-appliance" in ids(barManual))
        assertFalse("SC9S Wi-Fi is not the appliance row", "fleet-lg-appliance" in ids(barWifi))
        assertFalse("SC9S is not webOS", "fleet-lg-webos" in ids(barManual))
        assertFalse("SC9S Wi-Fi is not webOS", "fleet-lg-webos" in ids(barWifi))
    }

    @Test
    fun catalog153AddsThreeRowsAndTwoNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(stock.size, stock.map { it.id }.distinct().size)
        assertEquals(
            listOf(
                "fleet-flightwall",
                "fleet-trane",
                "fleet-narwal",
            ),
            ADDED_IN_V153,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V153) {
            val row = stock.single { it.id == id }
            assertTrue(row.builtIn)
            assertTrue(row.enabled)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
            assertFalse(id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
            assertEquals(SignatureClass.HOME, row.kind)
            assertEquals(6, row.colorIndex)
            assertTrue(row.rules.none { it.companyId != 0 })
        }

        val wall = stock.single { it.id == "fleet-flightwall" }
        assertEquals("FlightWall", wall.name)
        assertEquals(listOf(wifiGlob("Flightwall-??????")), wall.rules)

        val trane = stock.single { it.id == "fleet-trane" }
        assertEquals("Trane", trane.name)
        assertEquals(listOf(bleGlob("TRANE_BLE_DEVICE")), trane.rules)

        val narwal = stock.single { it.id == "fleet-narwal" }
        assertEquals("Narwal", narwal.name)
        assertEquals(listOf(bleGlob("NARWAL-??????")), narwal.rules)

        val govee = stock.single { it.id == "fleet-govee" }
        assertEquals(listOf("GVH7126*" to RadioKind.BLE), govee.rules.filter { it.text.startsWith("GVH7126") }.map { it.text to it.radio })
        assertFalse(govee.rules.any { it.text == "GVH7*" || it.companyId == 0x8803 })
        assertTrue(govee.notes.contains("GVH7126 is an air purifier"))

        val levoit = stock.single { it.id == "fleet-levoit" }
        assertEquals(listOf("Core400*" to RadioKind.BLE), levoit.rules.filter { it.text.startsWith("Core400") }.map { it.text to it.radio })
        assertFalse(levoit.rules.any { it.text.startsWith("Core600") || it.companyId != 0 })
        assertTrue(levoit.notes.contains("Core400"))
        assertTrue(levoit.notes.contains("company id is shared"))

        val wallHit = wifi("02:00:00:00:07:01", "Flightwall-ABC123")
        val wallLower = wifi("02:00:00:00:07:02", "flightwall-abc123")
        val wallMaker = wifi("02:00:00:00:07:03", "FlightWall-ABC123")
        val wallBare = wifi("02:00:00:00:07:04", "Flightwall")
        val wallShort = wifi("02:00:00:00:07:05", "Flightwall-ABC12")
        val wallLong = wifi("02:00:00:00:07:06", "Flightwall-ABC1234")
        val wallOld = wifi("02:00:00:00:07:07", "Flight-ABC123")
        val wallBle = hear(708, name = "Flightwall-ABC123")

        val traneHit = hear(710, name = "TRANE_BLE_DEVICE")
        val traneLower = hear(711, name = "trane_ble_device")
        val traneCut = hear(712, name = "TRANE_BLE_")
        val traneLong = hear(713, name = "TRANE_BLE_DEVICE_2")
        val traneWifi = wifi("02:00:00:00:07:14", "TRANE_BLE_DEVICE")

        val narwalHit = hear(720, name = "NARWAL-ba80a0")
        val narwalOther = hear(721, name = "NARWAL-d9d392")
        val narwalLower = hear(722, name = "narwal-ba80a0")
        val narwalUnderscore = hear(723, name = "NARWAL_ba80a0")
        val narwalShort = hear(724, name = "NARWAL-ba80a")
        val narwalLong = hear(725, name = "NARWAL-ba80a00")
        val narwalWifi = wifi("02:00:00:00:07:26", "NARWAL-ba80a0")

        val purifier = hear(730, name = "GVH7126C58E")
        val purifierOther = hear(731, name = "GVH71260A3A")
        val purifierWifi = wifi("02:00:00:00:07:32", "GVH7126C58E")
        val purifierShort = hear(733, name = "GVH7")
        val purifierOtherModel = hear(734, name = "GVH7124C58E")

        val core = hear(740, name = "Core400s")
        val coreUpper = hear(741, name = "Core400S")
        val coreWifi = wifi("02:00:00:00:07:42", "Core400s")
        val core600 = hear(743, name = "Core600S")
        val otherPurifier = hear(744, name = "CTO-R251S-KUS").copy(manufacturerId = 0x06D0)

        val hits = SignatureEngine().match(
            listOf(
                wallHit, wallLower, wallMaker, wallBare, wallShort, wallLong, wallOld, wallBle,
                traneHit, traneLower, traneCut, traneLong, traneWifi,
                narwalHit, narwalOther, narwalLower, narwalUnderscore, narwalShort, narwalLong, narwalWifi,
                purifier, purifierOther, purifierWifi, purifierShort, purifierOtherModel,
                core, coreUpper, coreWifi, core600, otherPurifier,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-flightwall"), ids(wallHit))
        assertEquals(setOf("fleet-flightwall"), ids(wallLower))
        assertEquals(setOf("fleet-flightwall"), ids(wallMaker))
        assertFalse("bare Flightwall", "fleet-flightwall" in ids(wallBare))
        assertFalse("Flightwall short", "fleet-flightwall" in ids(wallShort))
        assertFalse("Flightwall long", "fleet-flightwall" in ids(wallLong))
        assertFalse("older Flight password", "fleet-flightwall" in ids(wallOld))
        assertFalse("Flightwall Bluetooth", "fleet-flightwall" in ids(wallBle))

        assertEquals(setOf("fleet-trane"), ids(traneHit))
        assertEquals(setOf("fleet-trane"), ids(traneLower))
        assertFalse("cut-off Trane name", "fleet-trane" in ids(traneCut))
        assertFalse("longer Trane name", "fleet-trane" in ids(traneLong))
        assertFalse("Trane Wi-Fi", "fleet-trane" in ids(traneWifi))

        assertEquals(setOf("fleet-narwal"), ids(narwalHit))
        assertEquals(setOf("fleet-narwal"), ids(narwalOther))
        assertEquals(setOf("fleet-narwal"), ids(narwalLower))
        assertFalse("Narwal underscore", "fleet-narwal" in ids(narwalUnderscore))
        assertFalse("Narwal short", "fleet-narwal" in ids(narwalShort))
        assertFalse("Narwal long", "fleet-narwal" in ids(narwalLong))
        assertFalse("Narwal Wi-Fi", "fleet-narwal" in ids(narwalWifi))

        assertTrue("Govee H7126", "fleet-govee" in ids(purifier))
        assertTrue("Govee H7126 other", "fleet-govee" in ids(purifierOther))
        assertFalse("Govee H7126 Wi-Fi", "fleet-govee" in ids(purifierWifi))
        assertFalse("GVH7", "fleet-govee" in ids(purifierShort))
        assertFalse("other Govee purifier", "fleet-govee" in ids(purifierOtherModel))

        assertTrue("Core400s", "fleet-levoit" in ids(core))
        assertTrue("Core400S", "fleet-levoit" in ids(coreUpper))
        assertFalse("Core400 Wi-Fi", "fleet-levoit" in ids(coreWifi))
        assertFalse("Core600", "fleet-levoit" in ids(core600))
        assertFalse("shared company id", "fleet-levoit" in ids(otherPurifier))
    }

    @Test
    fun catalog154AddsTwoDashcamsAndMotiveSerial() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(listOf("fleet-dash-cam", "fleet-v100-dashcam"), ADDED_IN_V154)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V154) {
            val row = stock.single { it.id == id }
            assertTrue(row.builtIn)
            assertTrue(row.enabled)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
            assertFalse(id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
            assertEquals(SignatureClass.VEHICLE, row.kind)
            assertTrue(row.rules.none { it.radio != RadioKind.WIFI })
            assertTrue(row.rules.none { it.companyId != 0 })
        }
        val dash = stock.single { it.id == "fleet-dash-cam" }
        assertEquals("Dash cam", dash.name)
        assertEquals(listOf(wifiGlob("Dash-????")), dash.rules)
        val v100 = stock.single { it.id == "fleet-v100-dashcam" }
        assertEquals("V100 dashcam", v100.name)
        assertEquals(listOf(wifiGlob("V100_????????")), v100.rules)
        val motive = stock.single { it.id == "fleet-motive" }
        assertTrue(motive.notes.contains("ADBV52JG plus six characters"))
        assertFalse(motive.rules.any { it.text.equals("FC70", true) || it.text == "ADBV52*" })
    }

    @Test
    fun catalog155AddsPocketAndBeeAdvertisedService() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(listOf("fleet-pocket"), ADDED_IN_V155)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        val bee = stock.single { it.id == "fleet-bee" }
        val pocket = stock.single { it.id == "fleet-pocket" }
        assertEquals("Pocket", pocket.name)
        assertTrue(pocket.builtIn)
        assertTrue(pocket.enabled)
        assertTrue(pocket.matchAny)
        assertEquals(SignatureClass.WEARABLE, pocket.kind)
        assertEquals(bee.colorIndex, pocket.colorIndex)
        assertEquals(listOf(bleGlob("PKT01_*")), pocket.rules)
        assertTrue(pocket.attentionNote.isNotBlank())
        assertTrue("fleet-pocket" in watched)
        assertTrue(pocket.notes.contains("PKT01_"))
        assertTrue(pocket.notes.contains("Wi-Fi name is hidden"))
        assertFalse(hexNote.containsMatchIn(pocket.notes))
        assertFalse(hexNote.containsMatchIn(pocket.attentionNote))
        assertFalse(pocket.notes.contains("Frontier"))
        assertFalse(pocket.notes.contains("Eclipse"))
        assertTrue(bee.rules.any { it.kind == RuleKind.SERVICE_UUID && it.text == "D5C4" && it.radio == null })
        assertTrue(bee.rules.any { it.text == "03D5D5C4-A86C-11EE-9D89-8F2089A49E7E" })
        assertTrue(bee.rules.any { it.text == "Bee Pioneer" && it.kind == RuleKind.NAME_CONTAINS })
        assertFalse(bee.rules.any { it.companyId != 0 })
        assertFalse(bee.rules.any { it.text.equals("Bee", ignoreCase = true) })
        assertTrue(bee.notes.contains("service d5c4"))
        assertTrue(bee.attentionNote.contains("short service d5c4"))
        assertFalse(bee.notes.contains("Frontier"))
        assertFalse(bee.notes.contains("Eclipse"))
        assertFalse(bee.attentionNote.contains("Frontier"))
        assertFalse(bee.attentionNote.contains("Eclipse"))
        assertFalse(hexNote.containsMatchIn(bee.notes))
        assertFalse(hexNote.containsMatchIn(bee.attentionNote))
        assertTrue("fleet-bee" in watched)

        val grey = hear(700, name = "PKT01_GREY_0000000e")
        val greyShort = hear(701, name = "PKT01_GREY")
        val otherColor = hear(702, name = "PKT01_PINK_00000001")
        val prefixOnly = hear(703, name = "PKT01_")
        val noUnderscore = hear(704, name = "PKT01")
        val pkt02 = hear(705, name = "PKT02_GREY_0000000e")
        val barePocket = hear(706, name = "Pocket")
        val pocketWifi = wifi("02:00:00:00:07:07", "PKT01_GREY_0000000e")
        val advertised = hear(710, uuids = listOf("0000d5c4-0000-1000-8000-00805f9b34fb"))
        val shortService = hear(711, uuids = listOf("D5C4"))
        val longService = hear(712, uuids = listOf("03D5D5C4-A86C-11EE-9D89-8F2089A49E7E"))
        val pioneer = hear(713, name = "Bee Pioneer")
        val pioneerTail = hear(714, name = "Bee Pioneer 2")
        val bareBee = hear(715, name = "Bee")
        val beeWifi = wifi("02:00:00:00:07:16", "Bee Pioneer")
        val companyOnly = mfg(717, 48878, "0102030405060708")
        val namedCompany = hear(718, name = "Bee").copy(manufacturerId = 48878, manufacturerDataHex = "0102030405060708")
        val frontierCompany = mfg(719, 48879, "01020304050607080103")
        val seeed = hear(720, name = "HMSoft", uuids = listOf("FFE0"))

        val hits = SignatureEngine().match(
            listOf(
                grey, greyShort, otherColor, prefixOnly, noUnderscore, pkt02, barePocket, pocketWifi,
                advertised, shortService, longService, pioneer, pioneerTail, bareBee, beeWifi,
                companyOnly, namedCompany, frontierCompany, seeed,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-pocket"), ids(grey))
        assertEquals(setOf("fleet-pocket"), ids(greyShort))
        assertEquals(setOf("fleet-pocket"), ids(otherColor))
        assertEquals(setOf("fleet-pocket"), ids(prefixOnly))
        assertFalse("PKT01", "fleet-pocket" in ids(noUnderscore))
        assertFalse("PKT02", "fleet-pocket" in ids(pkt02))
        assertFalse("bare Pocket", "fleet-pocket" in ids(barePocket))
        assertFalse("Pocket Wi-Fi", "fleet-pocket" in ids(pocketWifi))

        assertEquals(setOf("fleet-bee"), ids(advertised))
        assertEquals(setOf("fleet-bee"), ids(shortService))
        assertEquals(setOf("fleet-bee"), ids(longService))
        assertEquals(setOf("fleet-bee"), ids(pioneer))
        assertTrue("Bee Pioneer tail", "fleet-bee" in ids(pioneerTail))
        assertFalse("bare Bee", "fleet-bee" in ids(bareBee))
        assertFalse("Bee Pioneer Wi-Fi", "fleet-bee" in ids(beeWifi))
        assertFalse("company 48878", "fleet-bee" in ids(companyOnly))
        assertFalse("named company 48878", "fleet-bee" in ids(namedCompany))
        assertFalse("company 48879", "fleet-bee" in ids(frontierCompany))
        assertFalse("Seeed module", "fleet-bee" in ids(seeed))
        assertFalse("Pocket is not a Bee", "fleet-bee" in ids(grey))
        assertFalse("Bee is not a Pocket", "fleet-pocket" in ids(pioneer))
    }

    @Test
    fun catalog156AddsLimeMiofiveAndPowerDrive() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf("fleet-lime", "fleet-miofive", "fleet-powerdrive"),
            ADDED_IN_V156,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V156) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
            assertTrue(id, row.rules.none { it.companyId != 0 })
        }
        val lime = stock.single { it.id == "fleet-lime" }
        assertEquals("Lime", lime.name)
        assertEquals(SignatureClass.VEHICLE, lime.kind)
        assertEquals(listOf(bleGlob("lime-????????????")), lime.rules)
        assertEquals(12, lime.rules.single().text.removePrefix("lime-").length)
        val mio = stock.single { it.id == "fleet-miofive" }
        assertEquals("Miofive", mio.name)
        assertEquals(SignatureClass.VEHICLE, mio.kind)
        assertEquals(listOf(bleGlob("Miofive_S1_*"), wifiGlob("Miofive_*")), mio.rules)
        val drive = stock.single { it.id == "fleet-powerdrive" }
        assertEquals("PowerDrive", drive.name)
        assertEquals(SignatureClass.HOME, drive.kind)
        assertEquals(listOf(bleGlob("POWERDRIVER-*"), bleGlob("PowerDrive Plus")), drive.rules)
        val marshall = stock.single { it.id == "fleet-marshall" }
        assertTrue(marshall.rules.any { it.text == "ACTON II" && it.radio == RadioKind.BLE })
        assertTrue(marshall.notes.contains("ACTON II"))
        assertFalse(hexNote.containsMatchIn(marshall.notes))
        val senn = stock.single { it.id == "fleet-sennheiser" }
        assertTrue(senn.rules.any { it.text == "MOMENTUM TW 4" && it.radio == RadioKind.BLE })
        assertTrue(senn.notes.contains("MOMENTUM TW 4"))
        assertFalse(hexNote.containsMatchIn(senn.notes))
        val logi = stock.single { it.id == "fleet-logitech" }
        assertTrue(logi.rules.any { it.text == "M720 Triathlon" && it.radio == RadioKind.BLE })
        assertTrue(logi.notes.contains("M720 Triathlon"))
        assertFalse(hexNote.containsMatchIn(logi.notes))
        val motive = stock.single { it.id == "fleet-motive" }
        assertFalse(motive.rules.any { it.text.equals("FC70", true) || it.text == "ADBV52*" })

        val limeHit = hear(800, name = "lime-123456789012")
        val limeLower = hear(801, name = "LIME-abcdefghijkl")
        val limeOld = hear(802, name = "lime-12345678")
        val limeShort = hear(803, name = "lime-12345678901")
        val limeLong = hear(804, name = "lime-1234567890123")
        val limeBare = hear(805, name = "lime-")
        val limeWord = hear(806, name = "Lime scooter")
        val limeWifi = wifi("02:00:00:00:08:07", "lime-123456789012")
        val limeService = hear(808, uuids = listOf("00FF"))
        val s1Ble = hear(810, name = "Miofive_S1_0000")
        val s1Wifi = wifi("02:00:00:00:08:11", "Miofive_S1_0000")
        val pWifi = wifi("02:00:00:00:08:12", "Miofive_P_0000")
        val pBle = hear(813, name = "Miofive_P_0000")
        val mioBare = hear(814, name = "Miofive")
        val mioWifiBare = wifi("02:00:00:00:08:15", "Miofive")
        val driveHit = hear(820, name = "POWERDRIVER-L0000")
        val driveMaker = hear(821, name = "POWERDRIVER-c708")
        val driveLower = hear(822, name = "powerdriver-c708")
        val driveSpace = hear(823, name = "POWERDRIVER LC708")
        val driveBare = hear(824, name = "POWERDRIVER")
        val driveWifi = wifi("02:00:00:00:08:25", "POWERDRIVER-c708")
        val acton2 = hear(830, name = "ACTON II")
        val actonLower = hear(831, name = "acton ii")
        val actonPlain = hear(832, name = "ACTON III")
        val actonExtra = hear(833, name = "ACTON II extra")
        val actonWifi = wifi("02:00:00:00:08:34", "ACTON II")
        val actonService = hear(835, uuids = listOf("FE8F"))
        val actonCompany = hear(836).copy(manufacturerId = 786)
        val momentum = hear(840, name = "MOMENTUM TW 4")
        val momentumLower = hear(841, name = "momentum tw 4")
        val momentumExtra = hear(842, name = "MOMENTUM TW 4 extra")
        val momentumWifi = wifi("02:00:00:00:08:43", "MOMENTUM TW 4")
        val momentumCompany = hear(844).copy(manufacturerId = 2979)
        val momentumService = hear(845, uuids = listOf("1844", "184F", "1853", "FCFE"))
        val mouse = hear(850, name = "M720 Triathlon")
        val mouseLower = hear(851, name = "m720 triathlon")
        val mouseShort = hear(852, name = "M720")
        val mouseExtra = hear(853, name = "M720 Triathlon Extra")
        val mouseWifi = wifi("02:00:00:00:08:54", "M720 Triathlon")
        val motiveWide = hear(860, name = "ADBV52ABC")
        val motiveService = hear(861, uuids = listOf("FC70"))

        val hits = SignatureEngine().match(
            listOf(
                limeHit, limeLower, limeOld, limeShort, limeLong, limeBare, limeWord, limeWifi, limeService,
                s1Ble, s1Wifi, pWifi, pBle, mioBare, mioWifiBare,
                driveHit, driveMaker, driveLower, driveSpace, driveBare, driveWifi,
                acton2, actonLower, actonPlain, actonExtra, actonWifi, actonService, actonCompany,
                momentum, momentumLower, momentumExtra, momentumWifi, momentumCompany, momentumService,
                mouse, mouseLower, mouseShort, mouseExtra, mouseWifi,
                motiveWide, motiveService,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-lime"), ids(limeHit))
        assertEquals(setOf("fleet-lime"), ids(limeLower))
        assertFalse("eight characters", "fleet-lime" in ids(limeOld))
        assertFalse("eleven characters", "fleet-lime" in ids(limeShort))
        assertFalse("thirteen characters", "fleet-lime" in ids(limeLong))
        assertFalse("bare lime-", "fleet-lime" in ids(limeBare))
        assertFalse("Lime scooter", "fleet-lime" in ids(limeWord))
        assertFalse("Lime Wi-Fi", "fleet-lime" in ids(limeWifi))
        assertFalse("service 00FF", "fleet-lime" in ids(limeService))

        assertEquals(setOf("fleet-miofive"), ids(s1Ble))
        assertEquals(setOf("fleet-miofive"), ids(s1Wifi))
        assertEquals(setOf("fleet-miofive"), ids(pWifi))
        assertFalse("P series Bluetooth", "fleet-miofive" in ids(pBle))
        assertFalse("bare Miofive", "fleet-miofive" in ids(mioBare))
        assertFalse("bare Miofive Wi-Fi", "fleet-miofive" in ids(mioWifiBare))

        assertEquals(setOf("fleet-powerdrive"), ids(driveHit))
        assertEquals(setOf("fleet-powerdrive"), ids(driveMaker))
        assertEquals(setOf("fleet-powerdrive"), ids(driveLower))
        assertFalse("space form", "fleet-powerdrive" in ids(driveSpace))
        assertFalse("bare POWERDRIVER", "fleet-powerdrive" in ids(driveBare))
        assertFalse("PowerDrive Wi-Fi", "fleet-powerdrive" in ids(driveWifi))

        assertEquals(setOf("fleet-marshall"), ids(acton2))
        assertEquals(setOf("fleet-marshall"), ids(actonLower))
        assertFalse("ACTON III", "fleet-marshall" in ids(actonPlain))
        assertFalse("ACTON II extra", "fleet-marshall" in ids(actonExtra))
        assertFalse("ACTON II Wi-Fi", "fleet-marshall" in ids(actonWifi))
        assertFalse("FE8F", "fleet-marshall" in ids(actonService))
        assertFalse("company 786", "fleet-marshall" in ids(actonCompany))

        assertEquals(setOf("fleet-sennheiser"), ids(momentum))
        assertEquals(setOf("fleet-sennheiser"), ids(momentumLower))
        assertFalse("longer name", "fleet-sennheiser" in ids(momentumExtra))
        assertFalse("MOMENTUM Wi-Fi", "fleet-sennheiser" in ids(momentumWifi))
        assertFalse("company 2979", "fleet-sennheiser" in ids(momentumCompany))
        assertFalse("shared services", "fleet-sennheiser" in ids(momentumService))

        assertEquals(setOf("fleet-logitech"), ids(mouse))
        assertEquals(setOf("fleet-logitech"), ids(mouseLower))
        assertFalse("M720 alone", "fleet-logitech" in ids(mouseShort))
        assertFalse("longer name", "fleet-logitech" in ids(mouseExtra))
        assertFalse("M720 Wi-Fi", "fleet-logitech" in ids(mouseWifi))

        assertFalse("wider Motive prefix", "fleet-motive" in ids(motiveWide))
        assertFalse("Motive FC70", "fleet-motive" in ids(motiveService))
    }

    @Test
    fun catalog160AddsHeardNamesAndExtendsPowerDriveAndAnker() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-aura-s4t",
                "fleet-go-power",
                "fleet-coolled",
                "fleet-raycon",
                "fleet-sp110e",
                "fleet-apple-pencil",
            ),
            ADDED_IN_V160,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V160) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
            assertTrue(id, row.rules.none { it.companyId != 0 })
            assertTrue(id, row.rules.none { it.kind == RuleKind.SERVICE_UUID })
            assertTrue(id, row.rules.all { it.radio == RadioKind.BLE })
        }
        val aura = stock.single { it.id == "fleet-aura-s4t" }
        assertEquals("Aura S4T Pro", aura.name)
        assertEquals(SignatureClass.AUDIO, aura.kind)
        assertEquals(listOf(bleGlob("Aura S4T Pro BLE")), aura.rules)
        val solar = stock.single { it.id == "fleet-go-power" }
        assertEquals("Go Power", solar.name)
        assertEquals(SignatureClass.VEHICLE, solar.kind)
        assertEquals(listOf(bleGlob("GP-RVC-30-MPPT")), solar.rules)
        val led = stock.single { it.id == "fleet-coolled" }
        assertEquals("CoolLED", led.name)
        assertEquals(SignatureClass.SIGNAGE, led.kind)
        assertEquals(listOf(bleGlob("CoolLEDX"), bleGlob("CoolLEDUX")), led.rules)
        val buds = stock.single { it.id == "fleet-raycon" }
        assertEquals("Raycon", buds.name)
        assertEquals(SignatureClass.AUDIO, buds.kind)
        assertEquals(listOf(bleGlob("Raycon Everyday Earbuds")), buds.rules)
        val pixels = stock.single { it.id == "fleet-sp110e" }
        assertEquals("SP110E", pixels.name)
        assertEquals(SignatureClass.HOME, pixels.kind)
        assertEquals(listOf(bleGlob("SP110E")), pixels.rules)
        val pencil = stock.single { it.id == "fleet-apple-pencil" }
        assertEquals("Apple Pencil", pencil.name)
        assertEquals(SignatureClass.OTHER, pencil.kind)
        assertEquals(listOf(bleGlob("Apple Pencil")), pencil.rules)
        val drive = stock.single { it.id == "fleet-powerdrive" }
        assertTrue(drive.rules.any { it.text == "PowerDrive Plus" && it.radio == RadioKind.BLE })
        assertTrue(drive.notes.contains("PowerDrive Plus"))
        assertFalse(hexNote.containsMatchIn(drive.notes))
        val solix = stock.single { it.id == "fleet-anker-solix" }
        assertTrue(solix.rules.any { it.text == "Anker SOLIX*" && it.radio == RadioKind.BLE })
        assertTrue(solix.notes.contains("Anker SOLIX"))
        assertFalse(hexNote.containsMatchIn(solix.notes))

        val plus = hear(870, name = "PowerDrive Plus")
        val plusLower = hear(871, name = "powerdrive plus")
        val plusExtra = hear(872, name = "PowerDrive Plus 2")
        val plusWifi = wifi("02:00:00:00:08:73", "PowerDrive Plus")
        val plusHid = hear(874, uuids = listOf("1812"))
        val plusCompany = hear(875).copy(manufacturerId = 0x5448)
        val oldDrive = hear(876, name = "POWERDRIVER-c708")
        val c300 = hear(880, name = "Anker SOLIX C300")
        val c300dc = hear(881, name = "Anker SOLIX C300 DC")
        val solixBare = hear(882, name = "Anker SOLIX")
        val solixSpace = hear(883, name = "SOLIX C300")
        val solixWifi = wifi("02:00:00:00:08:84", "Anker SOLIX C300")
        val solixCompany = hear(885).copy(manufacturerId = 0xFFFF)
        val solixService = hear(886, uuids = listOf("FF09"))
        val auraHit = hear(890, name = "Aura S4T Pro BLE")
        val auraLower = hear(891, name = "aura s4t pro ble")
        val auraClassic = hear(892, name = "Aura S4T Pro")
        val auraWifi = wifi("02:00:00:00:08:93", "Aura S4T Pro BLE")
        val auraCompany = hear(894).copy(manufacturerId = 0x0D8C)
        val auraService = hear(895, uuids = listOf("260A"))
        val mppt = hear(900, name = "GP-RVC-30-MPPT")
        val mpptLower = hear(901, name = "gp-rvc-30-mppt")
        val mpptExtra = hear(902, name = "GP-RVC-30-MPPT-2")
        val mpptWifi = wifi("02:00:00:00:09:03", "GP-RVC-30-MPPT")
        val mpptService = hear(904, uuids = listOf("FFE0", "FEE7"))
        val coolx = hear(910, name = "CoolLEDX")
        val coolux = hear(911, name = "CoolLEDUX")
        val coolLower = hear(912, name = "coolledx")
        val coolBare = hear(913, name = "CoolLED")
        val coolWifi = wifi("02:00:00:00:09:14", "CoolLEDX")
        val coolService = hear(915, uuids = listOf("FFF0"))
        val rayconHit = hear(920, name = "Raycon Everyday Earbuds")
        val rayconLower = hear(921, name = "raycon everyday earbuds")
        val rayconClip = hear(922, name = "Raycon Everyday Clip Earbuds")
        val rayconBare = hear(923, name = "Raycon")
        val rayconWifi = wifi("02:00:00:00:09:24", "Raycon Everyday Earbuds")
        val pixel = hear(930, name = "SP110E")
        val pixelLower = hear(931, name = "sp110e")
        val pixelExtra = hear(932, name = "SP110E upstairs")
        val pixelWifi = wifi("02:00:00:00:09:33", "SP110E")
        val pixelService = hear(934, uuids = listOf("FFB0"))
        val pencilHit = hear(940, name = "Apple Pencil")
        val pencilLower = hear(941, name = "apple pencil")
        val pencilPro = hear(942, name = "Apple Pencil Pro")
        val pencilWifi = wifi("02:00:00:00:09:43", "Apple Pencil")
        val pencilCompany = hear(944).copy(manufacturerId = 0x004C)

        val hits = SignatureEngine().match(
            listOf(
                plus, plusLower, plusExtra, plusWifi, plusHid, plusCompany, oldDrive,
                c300, c300dc, solixBare, solixSpace, solixWifi, solixCompany, solixService,
                auraHit, auraLower, auraClassic, auraWifi, auraCompany, auraService,
                mppt, mpptLower, mpptExtra, mpptWifi, mpptService,
                coolx, coolux, coolLower, coolBare, coolWifi, coolService,
                rayconHit, rayconLower, rayconClip, rayconBare, rayconWifi,
                pixel, pixelLower, pixelExtra, pixelWifi, pixelService,
                pencilHit, pencilLower, pencilPro, pencilWifi, pencilCompany,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-powerdrive"), ids(plus))
        assertEquals(setOf("fleet-powerdrive"), ids(plusLower))
        assertFalse("longer Plus name", "fleet-powerdrive" in ids(plusExtra))
        assertFalse("Plus Wi-Fi", "fleet-powerdrive" in ids(plusWifi))
        assertFalse("HID", "fleet-powerdrive" in ids(plusHid))
        assertFalse("company 21576", "fleet-powerdrive" in ids(plusCompany))
        assertEquals(setOf("fleet-powerdrive"), ids(oldDrive))

        assertEquals(setOf("fleet-anker-solix"), ids(c300))
        assertEquals(setOf("fleet-anker-solix"), ids(c300dc))
        assertEquals(setOf("fleet-anker-solix"), ids(solixBare))
        assertEquals(setOf("fleet-anker-solix"), ids(solixSpace))
        assertFalse("SOLIX Wi-Fi", "fleet-anker-solix" in ids(solixWifi))
        assertFalse("company 65535", "fleet-anker-solix" in ids(solixCompany))
        assertFalse("service FF09", "fleet-anker-solix" in ids(solixService))

        assertEquals(setOf("fleet-aura-s4t"), ids(auraHit))
        assertEquals(setOf("fleet-aura-s4t"), ids(auraLower))
        assertFalse("name without BLE", "fleet-aura-s4t" in ids(auraClassic))
        assertFalse("Aura Wi-Fi", "fleet-aura-s4t" in ids(auraWifi))
        assertFalse("company 3468", "fleet-aura-s4t" in ids(auraCompany))
        assertFalse("service 260A", "fleet-aura-s4t" in ids(auraService))

        assertEquals(setOf("fleet-go-power"), ids(mppt))
        assertEquals(setOf("fleet-go-power"), ids(mpptLower))
        assertFalse("longer model", "fleet-go-power" in ids(mpptExtra))
        assertFalse("Go Power Wi-Fi", "fleet-go-power" in ids(mpptWifi))
        assertFalse("FFE0 and FEE7", "fleet-go-power" in ids(mpptService))

        assertEquals(setOf("fleet-coolled"), ids(coolx))
        assertEquals(setOf("fleet-coolled"), ids(coolux))
        assertEquals(setOf("fleet-coolled"), ids(coolLower))
        assertFalse("CoolLED alone", "fleet-coolled" in ids(coolBare))
        assertFalse("CoolLED Wi-Fi", "fleet-coolled" in ids(coolWifi))
        assertFalse("FFF0", "fleet-coolled" in ids(coolService))

        assertEquals(setOf("fleet-raycon"), ids(rayconHit))
        assertEquals(setOf("fleet-raycon"), ids(rayconLower))
        assertFalse("clip earbuds", "fleet-raycon" in ids(rayconClip))
        assertFalse("bare Raycon", "fleet-raycon" in ids(rayconBare))
        assertFalse("Raycon Wi-Fi", "fleet-raycon" in ids(rayconWifi))

        assertEquals(setOf("fleet-sp110e"), ids(pixel))
        assertEquals(setOf("fleet-sp110e"), ids(pixelLower))
        assertFalse("renamed controller", "fleet-sp110e" in ids(pixelExtra))
        assertFalse("SP110E Wi-Fi", "fleet-sp110e" in ids(pixelWifi))
        assertFalse("FFB0", "fleet-sp110e" in ids(pixelService))

        assertEquals(setOf("fleet-apple-pencil"), ids(pencilHit))
        assertEquals(setOf("fleet-apple-pencil"), ids(pencilLower))
        assertFalse("Pencil Pro", "fleet-apple-pencil" in ids(pencilPro))
        assertFalse("Pencil Wi-Fi", "fleet-apple-pencil" in ids(pencilWifi))
        assertFalse("Apple company", "fleet-apple-pencil" in ids(pencilCompany))
    }

    @Test
    fun catalog161AddsHeardCompaniesAndWifiNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-nanoleaf",
                "fleet-hunter-douglas",
                "fleet-nexar",
                "fleet-thinkware",
            ),
            ADDED_IN_V161,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V161) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val leaf = stock.single { it.id == "fleet-nanoleaf" }
        assertEquals("Nanoleaf", leaf.name)
        assertEquals(SignatureClass.HOME, leaf.kind)
        assertEquals(listOf(bleMfg(0x080B)), leaf.rules)
        val shade = stock.single { it.id == "fleet-hunter-douglas" }
        assertEquals("Hunter Douglas", shade.name)
        assertEquals(SignatureClass.HOME, shade.kind)
        assertEquals(listOf(bleMfg(0x0819)), shade.rules)
        val nexar = stock.single { it.id == "fleet-nexar" }
        assertEquals("Nexar", nexar.name)
        assertEquals(SignatureClass.VEHICLE, nexar.kind)
        assertEquals(listOf(wifiGlob("DIRECT-Nexar(5G)-*")), nexar.rules)
        val think = stock.single { it.id == "fleet-thinkware" }
        assertEquals("Thinkware", think.name)
        assertEquals(SignatureClass.VEHICLE, think.kind)
        assertEquals(listOf(wifiGlob("Thinkware_*")), think.rules)
        val snap = stock.single { it.id == "fleet-scansnap" }
        assertTrue(snap.rules.any { it.text == "iX1600-*" && it.radio == RadioKind.WIFI })
        assertTrue(snap.notes.contains("iX1600-"))
        assertFalse(hexNote.containsMatchIn(snap.notes))
        val bed = stock.single { it.id == "fleet-sleeptracker" }
        assertTrue(bed.rules.any { it.text == "Sleeptracker-*" && it.radio == RadioKind.WIFI })
        assertTrue(bed.rules.any { it.text == "SleepTracker*" && it.radio == RadioKind.BLE })
        assertTrue(bed.notes.contains("Sleeptracker-"))
        val nissan = stock.single { it.id == "fleet-nissan" }
        assertTrue(nissan.rules.any { it.text == "NISSAN_HotSpot_*" && it.radio == RadioKind.WIFI })
        assertTrue(nissan.notes.contains("NISSAN_HotSpot_"))

        val leafHit = hear(950).copy(manufacturerId = 0x080B)
        val leafName = hear(951, name = "Nanoleaf A19 383R")
        val leafWifi = wifi("02:00:00:00:09:52", "Elements 34D0")
        val leafOther = hear(953).copy(manufacturerId = 0x02E5)
        val shadeHit = hear(960).copy(manufacturerId = 0x0819)
        val shadeName = hear(961, name = "hny#165F")
        val shadeRoller = hear(962, name = "rol#5264")
        val shadeService = hear(963, uuids = listOf("FDC1"))
        val shadeWifi = wifi("02:00:00:00:09:64", "hny#165F")
        val nexarHit = wifi("02:00:00:00:09:70", "DIRECT-Nexar(5G)-2e0610")
        val nexarLower = wifi("02:00:00:00:09:71", "direct-nexar(5g)-2e0610")
        val nexarSpace = wifi("02:00:00:00:09:72", "DIRECT-Nexar (5G)-2e0610")
        val nexarBle = hear(973, name = "DIRECT-Nexar(5G)-2e0610")
        val thinkHit = wifi("02:00:00:00:09:80", "Thinkware_6D")
        val thinkLong = wifi("02:00:00:00:09:81", "Thinkware_068FF5")
        val thinkBare = wifi("02:00:00:00:09:82", "Thinkware")
        val thinkQ = wifi("02:00:00:00:09:83", "Q200")
        val thinkBle = hear(984, name = "Thinkware_6D")
        val ix = wifi("02:00:00:00:09:90", "iX1600-CCEAK05391")
        val ixOld = wifi("02:00:00:00:09:91", "iX500-home")
        val ix1500 = wifi("02:00:00:00:09:92", "iX1500-home")
        val ixBle = hear(993, name = "iX1600-home")
        val sleepWifi = wifi("02:00:00:00:10:00", "Sleeptracker-58-85")
        val sleepWifi2 = wifi("02:00:00:00:10:01", "Sleeptracker-73-CD")
        val sleepBle = hear(1002, name = "SleepTracker-home")
        val hot = wifi("02:00:00:00:10:10", "NISSAN_HotSpot_2191")
        val hot2 = wifi("02:00:00:00:10:11", "NISSAN_HotSpot_3742")
        val frontier = wifi("02:00:00:00:10:12", "MY FRONTIER4304")
        val pathfinder = wifi("02:00:00:00:10:13", "MY PATHFINDER0455")
        val spaced = wifi("02:00:00:00:10:14", "Nissan hotspot 7935")
        val hotBle = hear(1015, name = "NISSAN_HotSpot_2191")

        val hits = SignatureEngine().match(
            listOf(
                leafHit, leafName, leafWifi, leafOther,
                shadeHit, shadeName, shadeRoller, shadeService, shadeWifi,
                nexarHit, nexarLower, nexarSpace, nexarBle,
                thinkHit, thinkLong, thinkBare, thinkQ, thinkBle,
                ix, ixOld, ix1500, ixBle,
                sleepWifi, sleepWifi2, sleepBle,
                hot, hot2, frontier, pathfinder, spaced, hotBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-nanoleaf"), ids(leafHit))
        assertFalse("name without the company id", "fleet-nanoleaf" in ids(leafName))
        assertFalse("Nanoleaf Wi-Fi", "fleet-nanoleaf" in ids(leafWifi))
        assertFalse("other company", "fleet-nanoleaf" in ids(leafOther))

        assertEquals(setOf("fleet-hunter-douglas"), ids(shadeHit))
        assertFalse("honeycomb name alone", "fleet-hunter-douglas" in ids(shadeName))
        assertFalse("roller name alone", "fleet-hunter-douglas" in ids(shadeRoller))
        assertFalse("FDC1", "fleet-hunter-douglas" in ids(shadeService))
        assertFalse("shade Wi-Fi", "fleet-hunter-douglas" in ids(shadeWifi))

        assertEquals(setOf("fleet-nexar"), ids(nexarHit))
        assertEquals(setOf("fleet-nexar"), ids(nexarLower))
        assertFalse("spaced Nexar name", "fleet-nexar" in ids(nexarSpace))
        assertFalse("Nexar Bluetooth", "fleet-nexar" in ids(nexarBle))

        assertEquals(setOf("fleet-thinkware"), ids(thinkHit))
        assertEquals(setOf("fleet-thinkware"), ids(thinkLong))
        assertFalse("Thinkware alone", "fleet-thinkware" in ids(thinkBare))
        assertFalse("Q200", "fleet-thinkware" in ids(thinkQ))
        assertFalse("Thinkware Bluetooth", "fleet-thinkware" in ids(thinkBle))

        assertEquals(setOf("fleet-scansnap"), ids(ix))
        assertEquals(setOf("fleet-scansnap"), ids(ixOld))
        assertFalse("iX1500", "fleet-scansnap" in ids(ix1500))
        assertFalse("iX1600 Bluetooth", "fleet-scansnap" in ids(ixBle))

        assertEquals(setOf("fleet-sleeptracker"), ids(sleepWifi))
        assertEquals(setOf("fleet-sleeptracker"), ids(sleepWifi2))
        assertEquals(setOf("fleet-sleeptracker"), ids(sleepBle))

        assertTrue("NISSAN_HotSpot_", "fleet-nissan" in ids(hot))
        assertTrue("second hotspot", "fleet-nissan" in ids(hot2))
        assertFalse("MY FRONTIER", "fleet-nissan" in ids(frontier))
        assertFalse("MY PATHFINDER", "fleet-nissan" in ids(pathfinder))
        assertFalse("spaced Nissan hotspot", "fleet-nissan" in ids(spaced))
        assertTrue("hotspot Bluetooth still matches the Nissan name", "fleet-nissan" in ids(hotBle))
    }

    @Test
    fun catalog162AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-sp548e",
                "fleet-speedcheck",
                "fleet-ecovacs",
            ),
            ADDED_IN_V162,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V162) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val led = stock.single { it.id == "fleet-sp548e" }
        assertEquals("SP548E", led.name)
        assertEquals(SignatureClass.HOME, led.kind)
        assertEquals(listOf(bleGlob("SP548E"), wifiGlob("SP548E_*")), led.rules)
        val sign = stock.single { it.id == "fleet-speedcheck" }
        assertEquals("SpeedCheck", sign.name)
        assertEquals(SignatureClass.SIGNAGE, sign.kind)
        assertEquals(listOf(bleGlob("SpeedCheck-??????")), sign.rules)
        val vac = stock.single { it.id == "fleet-ecovacs" }
        assertEquals("Ecovacs", vac.name)
        assertEquals(SignatureClass.HOME, vac.kind)
        assertEquals(listOf(wifiGlob("ECOVACS_*")), vac.rules)
        val triones = stock.single { it.id == "fleet-triones" }
        assertTrue(triones.rules.any { it.text == "Triones:*" && it.radio == RadioKind.BLE })
        assertTrue(triones.notes.contains("Triones:"))
        val senn = stock.single { it.id == "fleet-sennheiser" }
        assertTrue(senn.rules.any { it.text == "MOMENTUM 4" && it.radio == RadioKind.BLE })
        assertTrue(senn.notes.contains("MOMENTUM 4"))

        val ledBle = hear(1100, name = "SP548E")
        val ledBle2 = hear(1101, name = "sp548e")
        val ledWifi = wifi("02:00:00:00:11:02", "SP548E_FE0BC7")
        val ledWifi2 = wifi("02:00:00:00:11:03", "SP548E_FE1A13")
        val ledBareWifi = wifi("02:00:00:00:11:04", "SP548E")
        val ledSuffixedBle = hear(1105, name = "SP548E_FE0BC7")
        val ledOther = hear(1106, name = "SP110E")
        val ledCompany = hear(1107).copy(manufacturerId = 20563)
        val ledUart = hear(1108, name = "Other", uuids = listOf("FFE1"))
        val speed = hear(1110, name = "SpeedCheck-A117A4")
        val speed2 = hear(1111, name = "SpeedCheck-ABC069")
        val speed3 = hear(1112, name = "speedcheck-c11d1f")
        val speedShort = hear(1113, name = "SpeedCheck-ABC")
        val speedLong = hear(1114, name = "SpeedCheck-A117A4X")
        val speedSpace = hear(1115, name = "SPEED CHECK-A117A4")
        val speedBare = hear(1116, name = "SpeedCheck")
        val speedWifi = wifi("02:00:00:00:11:17", "SpeedCheck-A117A4")
        val speedCompany = hear(1118, name = "MX2350047924045rigt").copy(manufacturerId = 739)
        val colon = hear(1120, name = "Triones:0205120001F8")
        val colon2 = hear(1121, name = "Triones:32051200008C")
        val hyphen = hear(1122, name = "Triones-A4C138CE96")
        val bareLight = hear(1123, name = "Triones")
        val momentum = hear(1130, name = "MOMENTUM 4")
        val momentumLower = hear(1131, name = "momentum 4")
        val momentumLe = hear(1132, name = "LE-MOMENTUM 4")
        val momentumExtra = hear(1133, name = "MOMENTUM 4 extra")
        val momentumWifi = wifi("02:00:00:00:11:34", "MOMENTUM 4")
        val momentumCompany = hear(1135).copy(manufacturerId = 2979)
        val bot = wifi("02:00:00:00:11:40", "ECOVACS_0612")
        val botLower = wifi("02:00:00:00:11:41", "ecovacs_0612")
        val botHyphen = wifi("02:00:00:00:11:42", "ECOVACS-0612")
        val botBare = wifi("02:00:00:00:11:43", "ECOVACS")
        val botBle = hear(1144, name = "ECOVACS_0612")

        val hits = SignatureEngine().match(
            listOf(
                ledBle, ledBle2, ledWifi, ledWifi2, ledBareWifi, ledSuffixedBle, ledOther, ledCompany, ledUart,
                speed, speed2, speed3, speedShort, speedLong, speedSpace, speedBare, speedWifi, speedCompany,
                colon, colon2, hyphen, bareLight,
                momentum, momentumLower, momentumLe, momentumExtra, momentumWifi, momentumCompany,
                bot, botLower, botHyphen, botBare, botBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-sp548e"), ids(ledBle))
        assertEquals(setOf("fleet-sp548e"), ids(ledBle2))
        assertEquals(setOf("fleet-sp548e"), ids(ledWifi))
        assertEquals(setOf("fleet-sp548e"), ids(ledWifi2))
        assertFalse("SP548E Wi-Fi without the underscore", "fleet-sp548e" in ids(ledBareWifi))
        assertFalse("SP548E suffix on Bluetooth", "fleet-sp548e" in ids(ledSuffixedBle))
        assertFalse("SP110E", "fleet-sp548e" in ids(ledOther))
        assertEquals(setOf("fleet-sp110e"), ids(ledOther))
        assertFalse("SP548E company id", "fleet-sp548e" in ids(ledCompany))
        assertFalse("FFE1", "fleet-sp548e" in ids(ledUart))

        assertEquals(setOf("fleet-speedcheck"), ids(speed))
        assertEquals(setOf("fleet-speedcheck"), ids(speed2))
        assertEquals(setOf("fleet-speedcheck"), ids(speed3))
        assertFalse("short SpeedCheck suffix", "fleet-speedcheck" in ids(speedShort))
        assertFalse("long SpeedCheck suffix", "fleet-speedcheck" in ids(speedLong))
        assertFalse("spaced SpeedCheck name", "fleet-speedcheck" in ids(speedSpace))
        assertFalse("SpeedCheck alone", "fleet-speedcheck" in ids(speedBare))
        assertFalse("SpeedCheck Wi-Fi", "fleet-speedcheck" in ids(speedWifi))
        assertFalse("shared company on another name", "fleet-speedcheck" in ids(speedCompany))

        assertEquals(setOf("fleet-triones"), ids(colon))
        assertEquals(setOf("fleet-triones"), ids(colon2))
        assertEquals(setOf("fleet-triones"), ids(hyphen))
        assertFalse("Triones alone", "fleet-triones" in ids(bareLight))

        assertTrue("MOMENTUM 4", "fleet-sennheiser" in ids(momentum))
        assertTrue("momentum 4", "fleet-sennheiser" in ids(momentumLower))
        assertFalse("LE-MOMENTUM 4", "fleet-sennheiser" in ids(momentumLe))
        assertFalse("longer MOMENTUM 4", "fleet-sennheiser" in ids(momentumExtra))
        assertFalse("MOMENTUM 4 Wi-Fi", "fleet-sennheiser" in ids(momentumWifi))
        assertFalse("company 2979", "fleet-sennheiser" in ids(momentumCompany))

        assertEquals(setOf("fleet-ecovacs"), ids(bot))
        assertEquals(setOf("fleet-ecovacs"), ids(botLower))
        assertFalse("hyphenated Ecovacs name", "fleet-ecovacs" in ids(botHyphen))
        assertFalse("Ecovacs alone", "fleet-ecovacs" in ids(botBare))
        assertFalse("Ecovacs Bluetooth", "fleet-ecovacs" in ids(botBle))
    }

    @Test
    fun catalog163AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-aquanta",
                "fleet-ring-chime",
                "fleet-ekg",
            ),
            ADDED_IN_V163,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V163) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val heater = stock.single { it.id == "fleet-aquanta" }
        assertEquals("Aquanta", heater.name)
        assertEquals(SignatureClass.HOME, heater.kind)
        assertEquals(listOf(wifiGlob("Aquanta-*")), heater.rules)
        val chime = stock.single { it.id == "fleet-ring-chime" }
        assertEquals("Ring Chime", chime.name)
        assertEquals(SignatureClass.HOME, chime.kind)
        assertEquals(listOf(wifiGlob("Chime-*")), chime.rules)
        val trace = stock.single { it.id == "fleet-ekg" }
        assertEquals("EKG", trace.name)
        assertEquals(SignatureClass.HEALTH, trace.kind)
        assertEquals(listOf(bleGlob("EKG-??-??-??")), trace.rules)
        val printer = stock.single { it.id == "fleet-brother" }
        assertTrue(printer.rules.any { it.text == "DIRECT-?????_QL-1110NWB" && it.radio == RadioKind.WIFI })
        assertTrue(printer.notes.contains("_QL-1110NWB"))

        val aquHeard = wifi("02:00:00:00:12:01", "Aquanta-a408ea48c5d6")
        val aquQuoted = wifi("02:00:00:00:12:02", "Aquanta-foc2de42b7a5")
        val aquLower = wifi("02:00:00:00:12:03", "aquanta-a408ea48c5d6")
        val aquBare = wifi("02:00:00:00:12:04", "Aquanta")
        val aquSpace = wifi("02:00:00:00:12:05", "Aquanta xxxxxxxx")
        val aquBle = hear(1206, name = "Aquanta-a408ea48c5d6")
        val chimeHeard = wifi("02:00:00:00:12:10", "Chime-82a872")
        val chimeQuoted = wifi("02:00:00:00:12:11", "Chime-9f7c5")
        val chimeLower = wifi("02:00:00:00:12:12", "chime-82a872")
        val chimeBare = wifi("02:00:00:00:12:13", "Chime")
        val chimeSpace = wifi("02:00:00:00:12:14", "Chime 82a872")
        val chimeBle = hear(1215, name = "Chime-82a872")
        val ringWifi = wifi("02:00:00:00:12:16", "Ring-12345")
        val ringBle = hear(1217, name = "Ring Doorbell")
        val ekgOne = hear(1220, name = "EKG-6d-49-3c")
        val ekgTwo = hear(1221, name = "EKG-37-46-58")
        val ekgLower = hear(1222, name = "ekg-6d-49-3c")
        val ekgSpace = hear(1223, name = "EKG 6d-49-3c")
        val ekgBare = hear(1224, name = "EKG")
        val ekgShort = hear(1225, name = "EKG-6d-49")
        val ekgLong = hear(1226, name = "EKG-6d-49-3cX")
        val ekgWifi = wifi("02:00:00:00:12:27", "EKG-6d-49-3c")
        val ql = wifi("02:00:00:00:12:30", "DIRECT-23821_QL-1110NWB")
        val qlLower = wifi("02:00:00:00:12:31", "direct-23821_ql-1110nwb")
        val qlShort = wifi("02:00:00:00:12:32", "DIRECT-2382_QL-1110NWB")
        val qlLong = wifi("02:00:00:00:12:33", "DIRECT-238210_QL-1110NWB")
        val qlBle = hear(1234, name = "DIRECT-23821_QL-1110NWB")
        val mfc = wifi("02:00:00:00:12:35", "DIRECT-12MFC-L3750")
        val mfcHyphen = wifi("02:00:00:00:12:36", "DIRECT-12-MFC-L3750")

        val hits = SignatureEngine().match(
            listOf(
                aquHeard, aquQuoted, aquLower, aquBare, aquSpace, aquBle,
                chimeHeard, chimeQuoted, chimeLower, chimeBare, chimeSpace, chimeBle, ringWifi, ringBle,
                ekgOne, ekgTwo, ekgLower, ekgSpace, ekgBare, ekgShort, ekgLong, ekgWifi,
                ql, qlLower, qlShort, qlLong, qlBle, mfc, mfcHyphen,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-aquanta"), ids(aquHeard))
        assertEquals(setOf("fleet-aquanta"), ids(aquQuoted))
        assertEquals(setOf("fleet-aquanta"), ids(aquLower))
        assertFalse("Aquanta alone", "fleet-aquanta" in ids(aquBare))
        assertFalse("spaced Aquanta name", "fleet-aquanta" in ids(aquSpace))
        assertFalse("Aquanta Bluetooth", "fleet-aquanta" in ids(aquBle))

        assertEquals(setOf("fleet-ring-chime"), ids(chimeHeard))
        assertEquals(setOf("fleet-ring-chime"), ids(chimeQuoted))
        assertEquals(setOf("fleet-ring-chime"), ids(chimeLower))
        assertFalse("Chime alone", "fleet-ring-chime" in ids(chimeBare))
        assertFalse("spaced Chime name", "fleet-ring-chime" in ids(chimeSpace))
        assertFalse("Chime Bluetooth", "fleet-ring-chime" in ids(chimeBle))
        assertFalse("Chime is not the Ring camera row", "fleet-ring" in ids(chimeHeard))
        assertTrue("Ring Wi-Fi still matches Ring", "fleet-ring" in ids(ringWifi))
        assertFalse("Ring Wi-Fi is not the chime", "fleet-ring-chime" in ids(ringWifi))
        assertEquals(setOf("fleet-ring"), ids(ringBle))

        assertEquals(setOf("fleet-ekg"), ids(ekgOne))
        assertEquals(setOf("fleet-ekg"), ids(ekgTwo))
        assertEquals(setOf("fleet-ekg"), ids(ekgLower))
        assertFalse("spaced EKG name", "fleet-ekg" in ids(ekgSpace))
        assertFalse("EKG alone", "fleet-ekg" in ids(ekgBare))
        assertFalse("short EKG name", "fleet-ekg" in ids(ekgShort))
        assertFalse("long EKG name", "fleet-ekg" in ids(ekgLong))
        assertFalse("EKG Wi-Fi", "fleet-ekg" in ids(ekgWifi))

        assertEquals(setOf("fleet-brother"), ids(ql))
        assertEquals(setOf("fleet-brother"), ids(qlLower))
        assertFalse("four characters before QL", "fleet-brother" in ids(qlShort))
        assertFalse("six characters before QL", "fleet-brother" in ids(qlLong))
        assertFalse("QL name on Bluetooth", "fleet-brother" in ids(qlBle))
        assertEquals(setOf("fleet-brother"), ids(mfc))
        assertFalse("hyphenated Brother name", "fleet-brother" in ids(mfcHyphen))
    }

    @Test
    fun catalog164AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-botslab",
                "fleet-glocalme",
                "fleet-ancel",
                "fleet-bond",
                "fleet-smartbox",
                "fleet-earfun",
            ),
            ADDED_IN_V164,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V164) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val cam = stock.single { it.id == "fleet-botslab" }
        assertEquals("Botslab", cam.name)
        assertEquals(SignatureClass.VEHICLE, cam.kind)
        assertEquals(
            listOf(wifiGlob("Botslab-G980HMC-????"), bleGlob("Botslab-G980HMC-????")),
            cam.rules,
        )
        val hot = stock.single { it.id == "fleet-glocalme" }
        assertEquals("GlocalMe", hot.name)
        assertEquals(SignatureClass.OTHER, hot.kind)
        assertEquals(listOf(wifiGlob("GlocalMe_*")), hot.rules)
        val obd = stock.single { it.id == "fleet-ancel" }
        assertEquals("ANCEL", obd.name)
        assertEquals(SignatureClass.VEHICLE, obd.kind)
        assertEquals(listOf(wifiGlob("OBD_ANCEL*"), bleGlob("OBD_ANCEL*")), obd.rules)
        val fan = stock.single { it.id == "fleet-bond" }
        assertEquals("Bond", fan.name)
        assertEquals(SignatureClass.HOME, fan.kind)
        assertEquals(listOf(wifiGlob("Bond Config *")), fan.rules)
        val box = stock.single { it.id == "fleet-smartbox" }
        assertEquals("SmartBox", box.name)
        assertEquals(SignatureClass.VEHICLE, box.kind)
        assertEquals(listOf(wifiGlob("SmartBox-????"), bleGlob("SmartBox-????")), box.rules)
        val buds = stock.single { it.id == "fleet-earfun" }
        assertEquals("EarFun", buds.name)
        assertEquals(SignatureClass.AUDIO, buds.kind)
        assertEquals(listOf(bleGlob("EarFun Wave Pro")), buds.rules)
        val pixel = stock.single { it.id == "fleet-google" }
        assertTrue(pixel.rules.any { it.text == "Chromecast????" && it.radio == RadioKind.WIFI })
        assertFalse(hexNote.containsMatchIn(pixel.notes))
        val tv = stock.single { it.id == "fleet-vizio" }
        assertTrue(tv.rules.any { it.text == "VIZIOCastAudio????" && it.radio == RadioKind.WIFI })
        assertTrue(tv.rules.any { it.text == "VIZIOCastDisplay*" && it.radio == RadioKind.WIFI })
        assertFalse(hexNote.containsMatchIn(tv.notes))

        val botWifi = wifi("02:00:00:00:16:01", "Botslab-G980HMC-7370")
        val botBle = hear(1602, name = "Botslab-G980HMC-7370")
        val botShort = wifi("02:00:00:00:16:03", "Botslab-G980HMC-737")
        val botLong = wifi("02:00:00:00:16:04", "Botslab-G980HMC-73701")
        val botSpace = wifi("02:00:00:00:16:05", "Botslab G980HMC-7370")
        val botBare = wifi("02:00:00:00:16:06", "Botslab")
        val botOther = wifi("02:00:00:00:16:07", "Botslab-G980H-7370")
        val gloHeard = wifi("02:00:00:00:16:10", "GlocalMe_F1WO9P")
        val gloShort = wifi("02:00:00:00:16:11", "GlocalMe_AB12")
        val gloSpace = wifi("02:00:00:00:16:12", "GlocalMe F1WO9P")
        val gloBare = wifi("02:00:00:00:16:13", "GlocalMe")
        val gloJoined = wifi("02:00:00:00:16:14", "GlocalMeF1WO9P")
        val gloBle = hear(1615, name = "GlocalMe_F1WO9P")
        val ancelWifi = wifi("02:00:00:00:16:20", "OBD_ANCEL30003321")
        val ancelBle = hear(1621, name = "OBD_ANCEL30003321")
        val ancelOnly = hear(1622, name = "ANCEL")
        val ancelColon = hear(1623, name = "ANCEL 03:D1")
        val bondHeard = wifi("02:00:00:00:16:30", "Bond Config AB12")
        val bondExact = wifi("02:00:00:00:16:31", "Bond Config")
        val bondJoined = wifi("02:00:00:00:16:32", "BondConfig AB12")
        val bondWord = wifi("02:00:00:00:16:33", "Bond Configuration")
        val bondBle = hear(1634, name = "Bond Config AB12")
        val boxWifi = wifi("02:00:00:00:16:40", "smartBox-67AB")
        val boxBle = hear(1641, name = "SmartBox-67AB")
        val boxShort = wifi("02:00:00:00:16:42", "smartBox-67A")
        val boxLong = wifi("02:00:00:00:16:43", "smartBox-67ABC")
        val boxUnder = wifi("02:00:00:00:16:44", "smartBox_67AB")
        val boxSpace = wifi("02:00:00:00:16:45", "Smart Box-67AB")
        val dongle = wifi("02:00:00:00:16:46", "smartDongle-A54C")
        val ear = hear(1650, name = "EarFun Wave Pro")
        val earLong = hear(1651, name = "EarFun Wave Pro X")
        val earShort = hear(1652, name = "EarFun Wave")
        val earWifi = wifi("02:00:00:00:16:53", "EarFun Wave Pro")
        val cast = wifi("02:00:00:00:16:60", "Chromecast3014")
        val castLong = wifi("02:00:00:00:16:61", "Chromecast30145")
        val castShort = wifi("02:00:00:00:16:62", "Chromecast301")
        val castSpace = wifi("02:00:00:00:16:63", "Chromecast 3014")
        val castDot = wifi("02:00:00:00:16:64", "Chromecast3014.b")
        val audio = wifi("02:00:00:00:16:70", "VIZIOCastAudio5512")
        val audioSpace = wifi("02:00:00:00:16:71", "VIZIOCastAudio 5512")
        val audioShort = wifi("02:00:00:00:16:72", "VIZIOCastAudio551")
        val audioLong = wifi("02:00:00:00:16:73", "VIZIOCastAudio55123")
        val audioBle = hear(1674, name = "VIZIOCastAudio5512")
        val display = wifi("02:00:00:00:16:75", "VIZIOCastDisplay1846")

        val hits = SignatureEngine().match(
            listOf(
                botWifi, botBle, botShort, botLong, botSpace, botBare, botOther,
                gloHeard, gloShort, gloSpace, gloBare, gloJoined, gloBle,
                ancelWifi, ancelBle, ancelOnly, ancelColon,
                bondHeard, bondExact, bondJoined, bondWord, bondBle,
                boxWifi, boxBle, boxShort, boxLong, boxUnder, boxSpace, dongle,
                ear, earLong, earShort, earWifi,
                cast, castLong, castShort, castSpace, castDot,
                audio, audioSpace, audioShort, audioLong, audioBle, display,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-botslab"), ids(botWifi))
        assertEquals(setOf("fleet-botslab"), ids(botBle))
        assertFalse("short Botslab name", "fleet-botslab" in ids(botShort))
        assertFalse("long Botslab name", "fleet-botslab" in ids(botLong))
        assertFalse("spaced Botslab name", "fleet-botslab" in ids(botSpace))
        assertFalse("Botslab alone", "fleet-botslab" in ids(botBare))
        assertFalse("other Botslab model", "fleet-botslab" in ids(botOther))

        assertEquals(setOf("fleet-glocalme"), ids(gloHeard))
        assertEquals(setOf("fleet-glocalme"), ids(gloShort))
        assertFalse("spaced GlocalMe name", "fleet-glocalme" in ids(gloSpace))
        assertFalse("GlocalMe alone", "fleet-glocalme" in ids(gloBare))
        assertFalse("GlocalMe without underscore", "fleet-glocalme" in ids(gloJoined))
        assertFalse("GlocalMe Bluetooth", "fleet-glocalme" in ids(gloBle))

        assertEquals(setOf("fleet-ancel"), ids(ancelWifi))
        assertEquals(setOf("fleet-ancel"), ids(ancelBle))
        assertFalse("ANCEL alone", "fleet-ancel" in ids(ancelOnly))
        assertFalse("ANCEL colon form", "fleet-ancel" in ids(ancelColon))

        assertEquals(setOf("fleet-bond"), ids(bondHeard))
        assertFalse("Bond Config alone", "fleet-bond" in ids(bondExact))
        assertFalse("BondConfig", "fleet-bond" in ids(bondJoined))
        assertFalse("Bond Configuration", "fleet-bond" in ids(bondWord))
        assertFalse("Bond Bluetooth", "fleet-bond" in ids(bondBle))

        assertEquals(setOf("fleet-smartbox"), ids(boxWifi))
        assertEquals(setOf("fleet-smartbox"), ids(boxBle))
        assertFalse("short SmartBox name", "fleet-smartbox" in ids(boxShort))
        assertFalse("long SmartBox name", "fleet-smartbox" in ids(boxLong))
        assertFalse("underscore SmartBox name", "fleet-smartbox" in ids(boxUnder))
        assertFalse("spaced SmartBox name", "fleet-smartbox" in ids(boxSpace))
        assertFalse("smartDongle is not SmartBox", "fleet-smartbox" in ids(dongle))

        assertEquals(setOf("fleet-earfun"), ids(ear))
        assertFalse("longer EarFun name", "fleet-earfun" in ids(earLong))
        assertFalse("shorter EarFun name", "fleet-earfun" in ids(earShort))
        assertFalse("EarFun Wi-Fi", "fleet-earfun" in ids(earWifi))

        assertEquals(setOf("fleet-google"), ids(cast))
        assertFalse("longer Chromecast name", "fleet-google" in ids(castLong))
        assertFalse("shorter Chromecast name", "fleet-google" in ids(castShort))
        assertFalse("spaced Chromecast name", "fleet-google" in ids(castSpace))
        assertFalse("Chromecast dot-b name", "fleet-google" in ids(castDot))

        assertEquals(setOf("fleet-vizio"), ids(audio))
        assertFalse("spaced Vizio speaker name", "fleet-vizio" in ids(audioSpace))
        assertFalse("short Vizio speaker name", "fleet-vizio" in ids(audioShort))
        assertFalse("long Vizio speaker name", "fleet-vizio" in ids(audioLong))
        assertFalse("Vizio speaker name on Bluetooth", "fleet-vizio" in ids(audioBle))
        assertEquals(setOf("fleet-vizio"), ids(display))
    }

    @Test
    fun catalog165AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-jabra",
                "fleet-soundpeats",
                "fleet-twinkly",
                "fleet-fellow",
                "fleet-onn",
                "fleet-havit",
            ),
            ADDED_IN_V165,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V165) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val jabra = stock.single { it.id == "fleet-jabra" }
        assertEquals("Jabra", jabra.name)
        assertEquals(SignatureClass.AUDIO, jabra.kind)
        assertEquals(listOf(bleGlob("Jabra Evolve2 65"), bleGlob("Jabra Evolve2 85")), jabra.rules)
        val peats = stock.single { it.id == "fleet-soundpeats" }
        assertEquals("SOUNDPEATS", peats.name)
        assertEquals(SignatureClass.AUDIO, peats.kind)
        assertEquals(listOf(bleGlob("SOUNDPEATS Air5 Pro+")), peats.rules)
        val lights = stock.single { it.id == "fleet-twinkly" }
        assertEquals("Twinkly", lights.name)
        assertEquals(SignatureClass.HOME, lights.kind)
        assertEquals(listOf(wifiGlob("Twinkly_??????")), lights.rules)
        val brewer = stock.single { it.id == "fleet-fellow" }
        assertEquals("Fellow Aiden", brewer.name)
        assertEquals(SignatureClass.HOME, brewer.kind)
        assertEquals(listOf(bleGlob("Fellow Aiden ????")), brewer.rules)
        val onn = stock.single { it.id == "fleet-onn" }
        assertEquals("onn.", onn.name)
        assertEquals(SignatureClass.AUDIO, onn.kind)
        assertEquals(listOf(bleGlob("onn. TWS Open-Ear Pro")), onn.rules)
        val havit = stock.single { it.id == "fleet-havit" }
        assertEquals("HAVIT", havit.name)
        assertEquals(SignatureClass.AUDIO, havit.kind)
        assertEquals(listOf(bleGlob("HAVIT SPACE S1")), havit.rules)
        val speaker = stock.single { it.id == "fleet-jbl" }
        assertTrue(speaker.rules.any { it.text == "HK Onyx Studio 4" && it.radio == RadioKind.BLE })
        assertFalse(hexNote.containsMatchIn(speaker.notes))
        val printer = stock.single { it.id == "fleet-canon-printer" }
        assertTrue(printer.rules.any { it.text == "DIRECT-????-TR4700series" && it.radio == RadioKind.WIFI })
        assertTrue(printer.rules.any { it.text == "DIRECT-????-G6000series" && it.radio == RadioKind.WIFI })
        assertFalse(hexNote.containsMatchIn(printer.notes))
        val router = stock.single { it.id == "fleet-glinet" }
        assertTrue(router.rules.any { it.text == "GL-XE3000-???" && it.radio == RadioKind.WIFI })
        assertFalse(hexNote.containsMatchIn(router.notes))
        val hp = stock.single { it.id == "fleet-hp" }
        assertTrue(hp.rules.any { it.text == "HP U27 4K W????" && it.radio == RadioKind.BLE })
        assertFalse(hexNote.containsMatchIn(hp.notes))

        val evolve65 = hear(1701, name = "Jabra Evolve2 65")
        val evolve85 = hear(1702, name = "jabra evolve2 85")
        val evolveFlex = hear(1703, name = "Jabra Evolve2 65 Flex")
        val evolveWifi = wifi("02:00:00:00:17:04", "Jabra Evolve2 65")
        val airPlus = hear(1710, name = "SOUNDPEATS Air5 Pro+")
        val airPlain = hear(1711, name = "SOUNDPEATS Air5 Pro")
        val airLong = hear(1712, name = "SOUNDPEATS Air5 Pro+ Stereo")
        val airWifi = wifi("02:00:00:00:17:13", "SOUNDPEATS Air5 Pro+")
        val twinklyHeard = wifi("02:00:00:00:17:20", "Twinkly_490D41")
        val twinklyShort = wifi("02:00:00:00:17:21", "Twinkly_490D4")
        val twinklyLong = wifi("02:00:00:00:17:22", "Twinkly_490D410")
        val twinklySpace = wifi("02:00:00:00:17:23", "Twinkly 490D41")
        val twinklyBle = hear(1724, name = "Twinkly_490D41")
        val aiden = hear(1730, name = "Fellow Aiden AC0C")
        val aidenLower = hear(1731, name = "fellow aiden ab12")
        val aidenBare = hear(1732, name = "Fellow Aiden")
        val aidenLong = hear(1733, name = "Fellow Aiden AC0C1")
        val aidenWifi = wifi("02:00:00:00:17:34", "Fellow Aiden AC0C")
        val onnHeard = hear(1750, name = "onn. TWS Open-Ear Pro")
        val onnOther = hear(1751, name = "onn On-Ear(BLE)")
        val onnVoice = hear(1752, name = "LE-onn.Voice BTFM")
        val onnWifi = wifi("02:00:00:00:17:53", "onn. TWS Open-Ear Pro")
        val havitHeard = hear(1760, name = "HAVIT SPACE S1")
        val havitLower = hear(1761, name = "havit space s1")
        val havitLong = hear(1762, name = "HAVIT SPACE S1 Pro")
        val havitWifi = wifi("02:00:00:00:17:63", "HAVIT SPACE S1")
        val onyx = hear(1770, name = "HK Onyx Studio 4")
        val onyxSwapped = hear(1771, name = "HK Onyx 4 Studio")
        val onyxOlder = hear(1772, name = "HK Onyx Studio")
        val onyxWifi = wifi("02:00:00:00:17:73", "HK Onyx Studio 4")
        val jbl = hear(1774, name = "JBL Flip 6")
        val tr4700 = wifi("02:00:00:00:17:80", "DIRECT-84F9-TR4700series")
        val g6000 = wifi("02:00:00:00:17:81", "DIRECT-wL63-G6000series")
        val g600 = wifi("02:00:00:00:17:82", "DIRECT-wL63-G600series")
        val trLong = wifi("02:00:00:00:17:83", "DIRECT-84F90-TR4700series")
        val trBle = hear(1784, name = "DIRECT-84F9-TR4700series")
        val ts4300 = wifi("02:00:00:00:17:85", "D6B9C1-TS4300series")
        val puli = wifi("02:00:00:00:17:90", "GL-XE3000-c7f")
        val puli5 = wifi("02:00:00:00:17:91", "GL-XE3000-c7f-5G")
        val puliShort = wifi("02:00:00:00:17:92", "GL-XE3000-c7")
        val puliBle = hear(1793, name = "GL-XE3000-c7f")
        val monitor = hear(1800, name = "HP U27 4K W3808")
        val monitorLower = hear(1801, name = "hp u27 4k w39b8")
        val monitorShort = hear(1802, name = "HP U27 4K W380")
        val monitorLong = hear(1803, name = "HP U27 4K W38081")
        val monitorWifi = wifi("02:00:00:00:18:04", "HP U27 4K W3808")

        val hits = SignatureEngine().match(
            listOf(
                evolve65, evolve85, evolveFlex, evolveWifi,
                airPlus, airPlain, airLong, airWifi,
                twinklyHeard, twinklyShort, twinklyLong, twinklySpace, twinklyBle,
                aiden, aidenLower, aidenBare, aidenLong, aidenWifi,
                onnHeard, onnOther, onnVoice, onnWifi,
                havitHeard, havitLower, havitLong, havitWifi,
                onyx, onyxSwapped, onyxOlder, onyxWifi, jbl,
                tr4700, g6000, g600, trLong, trBle, ts4300,
                puli, puli5, puliShort, puliBle,
                monitor, monitorLower, monitorShort, monitorLong, monitorWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-jabra"), ids(evolve65))
        assertEquals(setOf("fleet-jabra"), ids(evolve85))
        assertFalse("Jabra Flex", "fleet-jabra" in ids(evolveFlex))
        assertFalse("Jabra Wi-Fi", "fleet-jabra" in ids(evolveWifi))
        assertEquals(setOf("fleet-soundpeats"), ids(airPlus))
        assertFalse("Air5 Pro without plus", "fleet-soundpeats" in ids(airPlain))
        assertFalse("longer SOUNDPEATS name", "fleet-soundpeats" in ids(airLong))
        assertFalse("SOUNDPEATS Wi-Fi", "fleet-soundpeats" in ids(airWifi))
        assertEquals(setOf("fleet-twinkly"), ids(twinklyHeard))
        assertFalse("short Twinkly name", "fleet-twinkly" in ids(twinklyShort))
        assertFalse("long Twinkly name", "fleet-twinkly" in ids(twinklyLong))
        assertFalse("spaced Twinkly name", "fleet-twinkly" in ids(twinklySpace))
        assertFalse("Twinkly Bluetooth", "fleet-twinkly" in ids(twinklyBle))
        assertEquals(setOf("fleet-fellow"), ids(aiden))
        assertEquals(setOf("fleet-fellow"), ids(aidenLower))
        assertFalse("Fellow Aiden alone", "fleet-fellow" in ids(aidenBare))
        assertFalse("long Fellow Aiden name", "fleet-fellow" in ids(aidenLong))
        assertFalse("Fellow Aiden Wi-Fi", "fleet-fellow" in ids(aidenWifi))
        assertEquals(setOf("fleet-onn"), ids(onnHeard))
        assertFalse("other onn. name", "fleet-onn" in ids(onnOther))
        assertFalse("onn. voice name", "fleet-onn" in ids(onnVoice))
        assertFalse("onn. Wi-Fi", "fleet-onn" in ids(onnWifi))
        assertEquals(setOf("fleet-havit"), ids(havitHeard))
        assertEquals(setOf("fleet-havit"), ids(havitLower))
        assertFalse("longer HAVIT name", "fleet-havit" in ids(havitLong))
        assertFalse("HAVIT Wi-Fi", "fleet-havit" in ids(havitWifi))
        assertEquals(setOf("fleet-jbl"), ids(onyx))
        assertFalse("swapped Onyx name", "fleet-jbl" in ids(onyxSwapped))
        assertFalse("older Onyx name", "fleet-jbl" in ids(onyxOlder))
        assertFalse("Onyx Wi-Fi", "fleet-jbl" in ids(onyxWifi))
        assertEquals(setOf("fleet-jbl"), ids(jbl))
        assertEquals(setOf("fleet-canon-printer"), ids(tr4700))
        assertEquals(setOf("fleet-canon-printer"), ids(g6000))
        assertFalse("G600 series is not G6000", "fleet-canon-printer" in ids(g600))
        assertFalse("long Canon direct name", "fleet-canon-printer" in ids(trLong))
        assertFalse("Canon direct on Bluetooth", "fleet-canon-printer" in ids(trBle))
        assertFalse("TS4300 is not this printer row", "fleet-canon-printer" in ids(ts4300))
        assertEquals(setOf("fleet-glinet"), ids(puli))
        assertFalse("Puli 5G name", "fleet-glinet" in ids(puli5))
        assertFalse("short Puli name", "fleet-glinet" in ids(puliShort))
        assertFalse("Puli Bluetooth", "fleet-glinet" in ids(puliBle))
        assertTrue("HP monitor", "fleet-hp" in ids(monitor))
        assertTrue("HP monitor lower case", "fleet-hp" in ids(monitorLower))
        assertFalse("short HP monitor name", "fleet-hp" in ids(monitorShort))
        assertFalse("long HP monitor name", "fleet-hp" in ids(monitorLong))
        assertFalse("HP monitor Wi-Fi", "fleet-hp" in ids(monitorWifi))
    }

    @Test
    fun catalog166AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-cmf",
                "fleet-rt270",
                "fleet-shelly-plus",
                "fleet-ddpai",
                "fleet-sump-alarm",
            ),
            ADDED_IN_V166,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V166) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val cmf = stock.single { it.id == "fleet-cmf" }
        assertEquals("CMF", cmf.name)
        assertEquals(SignatureClass.AUDIO, cmf.kind)
        assertEquals(listOf(bleGlob("CMF Buds Pro 2")), cmf.rules)
        val tag = stock.single { it.id == "fleet-rt270" }
        assertEquals("RT270", tag.name)
        assertEquals(SignatureClass.VEHICLE, tag.kind)
        assertEquals(listOf(bleGlob("RT270")), tag.rules)
        val relay = stock.single { it.id == "fleet-shelly-plus" }
        assertEquals("Shelly Plus 1", relay.name)
        assertEquals(SignatureClass.HOME, relay.kind)
        assertEquals(listOf(wifiGlob("ShellyPlus1-????????????")), relay.rules)
        val dash = stock.single { it.id == "fleet-ddpai" }
        assertEquals("DDPAI", dash.name)
        assertEquals(SignatureClass.VEHICLE, dash.kind)
        assertEquals(listOf(wifiGlob("DDPAI_N3Pro_????")), dash.rules)
        val sump = stock.single { it.id == "fleet-sump-alarm" }
        assertEquals("Sump Alarm", sump.name)
        assertEquals(SignatureClass.HOME, sump.kind)
        assertEquals(listOf(wifiGlob("SumpAlarm????")), sump.rules)
        val speaker = stock.single { it.id == "fleet-jbl" }
        assertTrue(speaker.rules.any { it.text == "HK Onyx Studio 4" && it.radio == RadioKind.BLE })
        assertTrue(speaker.rules.any { it.text == "Onyx Studio 9" && it.radio == RadioKind.BLE })
        assertFalse(hexNote.containsMatchIn(speaker.notes))

        val buds = hear(1901, name = "CMF Buds Pro 2")
        val budsLower = hear(1902, name = "cmf buds pro 2")
        val budsLong = hear(1903, name = "CMF Buds Pro 2 Pro")
        val budsWifi = wifi("02:00:00:00:19:04", "CMF Buds Pro 2")
        val rt = hear(1910, name = "RT270")
        val rtLower = hear(1911, name = "rt270")
        val rb = hear(1912, name = "RB270")
        val rtLong = hear(1913, name = "RT2700")
        val rtWifi = wifi("02:00:00:00:19:14", "RT270")
        val plus = wifi("02:00:00:00:19:20", "ShellyPlus1-f008d1d8bd68")
        val plusLower = wifi("02:00:00:00:19:21", "shellyplus1-f008d1d8bd68")
        val plusShort = wifi("02:00:00:00:19:22", "ShellyPlus1-f008d1d8bd6")
        val plusLong = wifi("02:00:00:00:19:23", "ShellyPlus1-f008d1d8bd680")
        val plusPm = wifi("02:00:00:00:19:24", "ShellyPlus1PM-f008d1d8bd68")
        val plusBle = hear(1925, name = "ShellyPlus1-f008d1d8bd68")
        val n3 = wifi("02:00:00:00:19:30", "DDPAI_N3Pro_A1B2")
        val n3Lower = wifi("02:00:00:00:19:31", "ddpai_n3pro_a1b2")
        val n3Space = wifi("02:00:00:00:19:32", "DDPAI_N3 Pro_A1B2")
        val n3Short = wifi("02:00:00:00:19:33", "DDPAI_N3Pro_A1B")
        val n3Long = wifi("02:00:00:00:19:34", "DDPAI_N3Pro_A1B2C")
        val n3Ble = hear(1935, name = "DDPAI_N3Pro_A1B2")
        val alarm = wifi("02:00:00:00:19:40", "SumpAlarmAB12")
        val alarmLower = wifi("02:00:00:00:19:41", "sumpalarmab12")
        val alarmSpace = wifi("02:00:00:00:19:42", "SumpAlarm AB12")
        val alarmShort = wifi("02:00:00:00:19:43", "SumpAlarmAB1")
        val alarmLong = wifi("02:00:00:00:19:44", "SumpAlarmAB123")
        val alarmBle = hear(1945, name = "SumpAlarmAB12")
        val onyx4 = hear(1950, name = "HK Onyx Studio 4")
        val onyx9 = hear(1951, name = "Onyx Studio 9")
        val onyx9Lower = hear(1952, name = "onyx studio 9")
        val onyxBare = hear(1953, name = "Onyx Studio")
        val onyxLong = hear(1954, name = "Onyx Studio 9 Pro")
        val onyxWifi = wifi("02:00:00:00:19:55", "Onyx Studio 9")

        val hits = SignatureEngine().match(
            listOf(
                buds, budsLower, budsLong, budsWifi,
                rt, rtLower, rb, rtLong, rtWifi,
                plus, plusLower, plusShort, plusLong, plusPm, plusBle,
                n3, n3Lower, n3Space, n3Short, n3Long, n3Ble,
                alarm, alarmLower, alarmSpace, alarmShort, alarmLong, alarmBle,
                onyx4, onyx9, onyx9Lower, onyxBare, onyxLong, onyxWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-cmf"), ids(buds))
        assertEquals(setOf("fleet-cmf"), ids(budsLower))
        assertFalse("longer CMF name", "fleet-cmf" in ids(budsLong))
        assertFalse("CMF Wi-Fi", "fleet-cmf" in ids(budsWifi))
        assertEquals(setOf("fleet-rt270"), ids(rt))
        assertEquals(setOf("fleet-rt270"), ids(rtLower))
        assertFalse("RB270 is not RT270", "fleet-rt270" in ids(rb))
        assertFalse("longer RT270 name", "fleet-rt270" in ids(rtLong))
        assertFalse("RT270 Wi-Fi", "fleet-rt270" in ids(rtWifi))
        assertEquals(setOf("fleet-shelly-plus"), ids(plus))
        assertEquals(setOf("fleet-shelly-plus"), ids(plusLower))
        assertFalse("short Shelly Plus name", "fleet-shelly-plus" in ids(plusShort))
        assertFalse("long Shelly Plus name", "fleet-shelly-plus" in ids(plusLong))
        assertFalse("Shelly Plus PM", "fleet-shelly-plus" in ids(plusPm))
        assertFalse("Shelly Plus Bluetooth", "fleet-shelly-plus" in ids(plusBle))
        assertEquals(setOf("fleet-ddpai"), ids(n3))
        assertEquals(setOf("fleet-ddpai"), ids(n3Lower))
        assertFalse("spaced DDPAI name", "fleet-ddpai" in ids(n3Space))
        assertFalse("short DDPAI name", "fleet-ddpai" in ids(n3Short))
        assertFalse("long DDPAI name", "fleet-ddpai" in ids(n3Long))
        assertFalse("DDPAI Bluetooth", "fleet-ddpai" in ids(n3Ble))
        assertEquals(setOf("fleet-sump-alarm"), ids(alarm))
        assertEquals(setOf("fleet-sump-alarm"), ids(alarmLower))
        assertFalse("spaced Sump Alarm name", "fleet-sump-alarm" in ids(alarmSpace))
        assertFalse("short Sump Alarm name", "fleet-sump-alarm" in ids(alarmShort))
        assertFalse("long Sump Alarm name", "fleet-sump-alarm" in ids(alarmLong))
        assertFalse("Sump Alarm Bluetooth", "fleet-sump-alarm" in ids(alarmBle))
        assertEquals(setOf("fleet-jbl"), ids(onyx4))
        assertEquals(setOf("fleet-jbl"), ids(onyx9))
        assertEquals(setOf("fleet-jbl"), ids(onyx9Lower))
        assertFalse("Onyx Studio without 9", "fleet-jbl" in ids(onyxBare))
        assertFalse("longer Onyx Studio 9 name", "fleet-jbl" in ids(onyxLong))
        assertFalse("Onyx Studio 9 Wi-Fi", "fleet-jbl" in ids(onyxWifi))
    }

    @Test
    fun catalog167AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(listOf("fleet-heavys", "fleet-seaconnect"), ADDED_IN_V167)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V167) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val buds = stock.single { it.id == "fleet-heavys" }
        assertEquals("Heavys", buds.name)
        assertEquals(SignatureClass.AUDIO, buds.kind)
        assertEquals(listOf(bleGlob("Heavys Earbuds")), buds.rules)
        val gate = stock.single { it.id == "fleet-seaconnect" }
        assertEquals("SeaConnect 370", gate.name)
        assertEquals(SignatureClass.HOME, gate.kind)
        assertEquals(listOf(wifiGlob("SL370-21????")), gate.rules)

        val exact = hear(1960, name = "Heavys Earbuds")
        val lower = hear(1961, name = "heavys earbuds")
        val longer = hear(1962, name = "Heavys Earbuds Pro")
        val otherModel = hear(1963, name = "HEAVYS H2H Pro")
        val bare = hear(1964, name = "Heavys")
        val budsWifi = wifi("02:00:00:00:19:65", "Heavys Earbuds")
        val setup = wifi("02:00:00:00:19:70", "SL370-210027")
        val setupLower = wifi("02:00:00:00:19:71", "sl370-21ab4c")
        val setupShort = wifi("02:00:00:00:19:72", "SL370-21002")
        val setupLong = wifi("02:00:00:00:19:73", "SL370-2100271")
        val setupOther = wifi("02:00:00:00:19:74", "SL370-220027")
        val setupBle = hear(1975, name = "SL370-210027")

        val hits = SignatureEngine().match(
            listOf(
                exact, lower, longer, otherModel, bare, budsWifi,
                setup, setupLower, setupShort, setupLong, setupOther, setupBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-heavys"), ids(exact))
        assertEquals(setOf("fleet-heavys"), ids(lower))
        assertFalse("longer Heavys name", "fleet-heavys" in ids(longer))
        assertFalse("other Heavys model", "fleet-heavys" in ids(otherModel))
        assertFalse("bare Heavys name", "fleet-heavys" in ids(bare))
        assertFalse("Heavys Wi-Fi", "fleet-heavys" in ids(budsWifi))
        assertEquals(setOf("fleet-seaconnect"), ids(setup))
        assertEquals(setOf("fleet-seaconnect"), ids(setupLower))
        assertFalse("short SeaConnect name", "fleet-seaconnect" in ids(setupShort))
        assertFalse("long SeaConnect name", "fleet-seaconnect" in ids(setupLong))
        assertFalse("other SeaConnect prefix", "fleet-seaconnect" in ids(setupOther))
        assertFalse("SeaConnect Bluetooth", "fleet-seaconnect" in ids(setupBle))
    }

    @Test
    fun catalog168AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-cync",
                "fleet-easystart",
                "fleet-hptuners",
                "fleet-sitesage",
                "fleet-taramps",
                "fleet-ufi",
                "fleet-vm207",
            ),
            ADDED_IN_V168,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V168) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val light = stock.single { it.id == "fleet-cync" }
        assertEquals("Cync", light.name)
        assertEquals(SignatureClass.HOME, light.kind)
        assertEquals(listOf(bleGlob("Cync-???")), light.rules)
        val starter = stock.single { it.id == "fleet-easystart" }
        assertEquals("EasyStart", starter.name)
        assertEquals(SignatureClass.HOME, starter.kind)
        assertEquals(listOf(bleGlob("EasyStart_????")), starter.rules)
        val tuner = stock.single { it.id == "fleet-hptuners" }
        assertEquals("HP Tuners", tuner.name)
        assertEquals(SignatureClass.VEHICLE, tuner.kind)
        assertEquals(listOf(bleGlob("HP Tuners MPVI3")), tuner.rules)
        val gate = stock.single { it.id == "fleet-sitesage" }
        assertEquals("SiteSage", gate.name)
        assertEquals(SignatureClass.HOME, gate.kind)
        assertEquals(listOf(wifiGlob("SiteSage2_0*")), gate.rules)
        val amp = stock.single { it.id == "fleet-taramps" }
        assertEquals("TARAMPS", amp.name)
        assertEquals(SignatureClass.AUDIO, amp.kind)
        assertEquals(listOf(bleGlob("TARAMPS PRO")), amp.rules)
        val hotspot = stock.single { it.id == "fleet-ufi" }
        assertEquals("uFi", hotspot.name)
        assertEquals(SignatureClass.OTHER, hotspot.kind)
        assertEquals(listOf(wifiGlob("uFi_??????")), hotspot.rules)
        val fm = stock.single { it.id == "fleet-vm207" }
        assertEquals("VM-207", fm.name)
        assertEquals(SignatureClass.AUDIO, fm.kind)
        assertEquals(listOf(bleGlob("VM-207-BLE")), fm.rules)

        val cyncExact = hear(1980, name = "Cync-123")
        val cyncLower = hear(1981, name = "cync-045")
        val cyncShort = hear(1982, name = "Cync-12")
        val cyncLong = hear(1983, name = "Cync-1234")
        val cyncBare = hear(1984, name = "Cync")
        val cyncWifi = wifi("02:00:00:00:19:80", "Cync-123")
        val easy = hear(1985, name = "EasyStart_CFFA")
        val easyLower = hear(1986, name = "easystart_cffa")
        val easyShort = hear(1987, name = "EasyStart_CFF")
        val easyLong = hear(1988, name = "EasyStart_CFFAA")
        val easyBare = hear(1989, name = "EasyStart")
        val easyWifi = wifi("02:00:00:00:19:81", "EasyStart_CFFA")
        val hp = hear(1990, name = "HP Tuners MPVI3")
        val hpLower = hear(1991, name = "hp tuners mpvi3")
        val hpLong = hear(1992, name = "HP Tuners MPVI3 Pro")
        val hpBare = hear(1993, name = "HP Tuners")
        val hpOld = hear(1994, name = "WT12A")
        val hpWifi = wifi("02:00:00:00:19:82", "HP Tuners MPVI3")
        val sage = wifi("02:00:00:00:19:83", "SiteSage2_0-ABC123")
        val sageLower = wifi("02:00:00:00:19:84", "sitesage2_0")
        val sageOther = wifi("02:00:00:00:19:85", "SiteSage2_1-ABC123")
        val sageBare = wifi("02:00:00:00:19:86", "SiteSage")
        val sageBle = hear(1995, name = "SiteSage2_0-ABC123")
        val pro = hear(1996, name = "TARAMPS PRO")
        val proLower = hear(1997, name = "taramps pro")
        val proLong = hear(1998, name = "TARAMPS PRO 2")
        val proBare = hear(1999, name = "TARAMPS")
        val proWifi = wifi("02:00:00:00:19:87", "TARAMPS PRO")
        val ufiExact = wifi("02:00:00:00:19:88", "uFi_ABCDEF")
        val ufiLower = wifi("02:00:00:00:19:89", "ufi_abcdef")
        val ufiShort = wifi("02:00:00:00:19:8A", "uFi_ABCDE")
        val ufiLong = wifi("02:00:00:00:19:8B", "uFi_ABCDEFG")
        val ufiUni = wifi("02:00:00:00:19:8C", "UniFi_ABCDEF")
        val ufiBle = hear(2000, name = "uFi_ABCDEF")
        val vm = hear(2001, name = "VM-207-BLE")
        val vmLower = hear(2002, name = "vm-207-ble")
        val vmClassic = hear(2003, name = "VM-207")
        val vmLong = hear(2004, name = "VM-207-BLE-2")
        val vmWifi = wifi("02:00:00:00:19:8D", "VM-207-BLE")

        val hits = SignatureEngine().match(
            listOf(
                cyncExact, cyncLower, cyncShort, cyncLong, cyncBare, cyncWifi,
                easy, easyLower, easyShort, easyLong, easyBare, easyWifi,
                hp, hpLower, hpLong, hpBare, hpOld, hpWifi,
                sage, sageLower, sageOther, sageBare, sageBle,
                pro, proLower, proLong, proBare, proWifi,
                ufiExact, ufiLower, ufiShort, ufiLong, ufiUni, ufiBle,
                vm, vmLower, vmClassic, vmLong, vmWifi,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-cync"), ids(cyncExact))
        assertEquals(setOf("fleet-cync"), ids(cyncLower))
        assertFalse("short Cync name", "fleet-cync" in ids(cyncShort))
        assertFalse("long Cync name", "fleet-cync" in ids(cyncLong))
        assertFalse("bare Cync name", "fleet-cync" in ids(cyncBare))
        assertFalse("Cync Wi-Fi", "fleet-cync" in ids(cyncWifi))
        assertEquals(setOf("fleet-easystart"), ids(easy))
        assertEquals(setOf("fleet-easystart"), ids(easyLower))
        assertFalse("short EasyStart name", "fleet-easystart" in ids(easyShort))
        assertFalse("long EasyStart name", "fleet-easystart" in ids(easyLong))
        assertFalse("bare EasyStart name", "fleet-easystart" in ids(easyBare))
        assertFalse("EasyStart Wi-Fi", "fleet-easystart" in ids(easyWifi))
        assertEquals(setOf("fleet-hptuners"), ids(hp))
        assertEquals(setOf("fleet-hptuners"), ids(hpLower))
        assertFalse("longer HP Tuners name", "fleet-hptuners" in ids(hpLong))
        assertFalse("bare HP Tuners name", "fleet-hptuners" in ids(hpBare))
        assertFalse("old HP Tuners name", "fleet-hptuners" in ids(hpOld))
        assertFalse("HP Tuners Wi-Fi", "fleet-hptuners" in ids(hpWifi))
        assertEquals(setOf("fleet-sitesage"), ids(sage))
        assertEquals(setOf("fleet-sitesage"), ids(sageLower))
        assertFalse("other SiteSage prefix", "fleet-sitesage" in ids(sageOther))
        assertFalse("bare SiteSage name", "fleet-sitesage" in ids(sageBare))
        assertFalse("SiteSage Bluetooth", "fleet-sitesage" in ids(sageBle))
        assertEquals(setOf("fleet-taramps"), ids(pro))
        assertEquals(setOf("fleet-taramps"), ids(proLower))
        assertFalse("longer TARAMPS name", "fleet-taramps" in ids(proLong))
        assertFalse("bare TARAMPS name", "fleet-taramps" in ids(proBare))
        assertFalse("TARAMPS Wi-Fi", "fleet-taramps" in ids(proWifi))
        assertEquals(setOf("fleet-ufi"), ids(ufiExact))
        assertEquals(setOf("fleet-ufi"), ids(ufiLower))
        assertFalse("short uFi name", "fleet-ufi" in ids(ufiShort))
        assertFalse("long uFi name", "fleet-ufi" in ids(ufiLong))
        assertFalse("UniFi name", "fleet-ufi" in ids(ufiUni))
        assertFalse("uFi Bluetooth", "fleet-ufi" in ids(ufiBle))
        assertEquals(setOf("fleet-vm207"), ids(vm))
        assertEquals(setOf("fleet-vm207"), ids(vmLower))
        assertFalse("classic VM-207 name", "fleet-vm207" in ids(vmClassic))
        assertFalse("longer VM-207 name", "fleet-vm207" in ids(vmLong))
        assertFalse("VM-207 Wi-Fi", "fleet-vm207" in ids(vmWifi))
    }

    @Test
    fun catalog169AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-shelly-1pm-mini",
                "fleet-wiz",
            ),
            ADDED_IN_V169,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V169) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val mini = stock.single { it.id == "fleet-shelly-1pm-mini" }
        assertEquals("Shelly 1PM Mini Gen4", mini.name)
        assertEquals(SignatureClass.HOME, mini.kind)
        assertEquals(
            listOf(
                wifiGlob("Shelly1PMMiniG4-????????????"),
                bleGlob("Shelly1PMMiniG4-????????????"),
            ),
            mini.rules,
        )
        val light = stock.single { it.id == "fleet-wiz" }
        assertEquals("WiZ", light.name)
        assertEquals(SignatureClass.HOME, light.kind)
        assertEquals(listOf(wifiGlob("WiZConfig_????")), light.rules)

        val miniWifi = wifi("02:00:00:00:19:8E", "Shelly1PMMiniG4-ABCDEF123456")
        val miniLower = wifi("02:00:00:00:19:8F", "shelly1pmminig4-abcdef123456")
        val miniShort = wifi("02:00:00:00:19:90", "Shelly1PMMiniG4-ABCDEF12345")
        val miniLong = wifi("02:00:00:00:19:91", "Shelly1PMMiniG4-ABCDEF1234567")
        val miniPlus = wifi("02:00:00:00:19:92", "ShellyPlus1-ABCDEF123456")
        val miniBle = hear(2005, name = "Shelly1PMMiniG4-ABCDEF123456")
        val miniOther = hear(2006, name = "Shelly1MiniG4-ABCDEF123456")
        val wizExact = wifi("02:00:00:00:19:93", "WiZConfig_AB12")
        val wizLower = wifi("02:00:00:00:19:94", "wizconfig_ab12")
        val wizShort = wifi("02:00:00:00:19:95", "WiZConfig_AB1")
        val wizLong = wifi("02:00:00:00:19:96", "WiZConfig_AB123")
        val wizHyphen = wifi("02:00:00:00:19:97", "WiZConfig-AB12")
        val wizBare = wifi("02:00:00:00:19:98", "WiZ")
        val wizBle = hear(2007, name = "WiZConfig_AB12")

        val hits = SignatureEngine().match(
            listOf(
                miniWifi, miniLower, miniShort, miniLong, miniPlus, miniBle, miniOther,
                wizExact, wizLower, wizShort, wizLong, wizHyphen, wizBare, wizBle,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-shelly-1pm-mini"), ids(miniWifi))
        assertEquals(setOf("fleet-shelly-1pm-mini"), ids(miniLower))
        assertFalse("short Shelly Mini name", "fleet-shelly-1pm-mini" in ids(miniShort))
        assertFalse("long Shelly Mini name", "fleet-shelly-1pm-mini" in ids(miniLong))
        assertFalse("Shelly Plus name", "fleet-shelly-1pm-mini" in ids(miniPlus))
        assertEquals(setOf("fleet-shelly-plus"), ids(miniPlus))
        assertEquals(setOf("fleet-shelly-1pm-mini"), ids(miniBle))
        assertFalse("other Shelly Mini name", "fleet-shelly-1pm-mini" in ids(miniOther))
        assertFalse("Shelly Mini on Plus", "fleet-shelly-plus" in ids(miniWifi))
        assertEquals(setOf("fleet-wiz"), ids(wizExact))
        assertEquals(setOf("fleet-wiz"), ids(wizLower))
        assertFalse("short WiZ name", "fleet-wiz" in ids(wizShort))
        assertFalse("long WiZ name", "fleet-wiz" in ids(wizLong))
        assertFalse("hyphen WiZ name", "fleet-wiz" in ids(wizHyphen))
        assertFalse("bare WiZ name", "fleet-wiz" in ids(wizBare))
        assertFalse("WiZ Bluetooth", "fleet-wiz" in ids(wizBle))
    }

    @Test
    fun catalog170AddsHeardNames() {
        val stock = DefaultCatalog.fleets()
        assertEquals(559, stock.size)
        assertEquals(
            listOf(
                "fleet-sram",
                "fleet-powerstep",
                "fleet-carback",
            ),
            ADDED_IN_V170,
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        val hexNote = Regex("""0x[0-9A-Fa-f]{2,}""")
        for (id in ADDED_IN_V170) {
            val row = stock.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.enabled)
            assertTrue(id, row.matchAny)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(row.notes, hexNote.containsMatchIn(row.notes))
            assertNull(row.decode)
        }
        val sram = stock.single { it.id == "fleet-sram" }
        assertEquals("SRAM", sram.name)
        assertEquals(SignatureClass.VEHICLE, sram.kind)
        assertEquals(
            listOf(
                bleMfg(0x0933),
                bleUuid("FE51"),
                bleGlob("SRAM ??????????"),
            ),
            sram.rules,
        )
        val step = stock.single { it.id == "fleet-powerstep" }
        assertEquals("PowerStep", step.name)
        assertEquals(SignatureClass.VEHICLE, step.kind)
        assertEquals(listOf(bleGlob("PowerStep-??????")), step.rules)
        val radar = stock.single { it.id == "fleet-carback" }
        assertEquals("Trek CarBack", radar.name)
        assertEquals(SignatureClass.VEHICLE, radar.kind)
        assertEquals(listOf(bleGlob("CarBack")), radar.rules)
        val nissan = stock.single { it.id == "fleet-nissan" }
        assertEquals(
            "Nissan or Infiniti phone-as-key / infotainment, a MY ROGUE hotspot, a Wi-Fi name that starts with NISSAN_HotSpot_, or the Wi-Fi name Nissan RSE.",
            nissan.notes,
        )
        assertEquals(
            listOf(
                MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0BA6),
                MatchRule(RuleKind.NAME_CONTAINS, text = "Nissan", radio = RadioKind.BLE),
                MatchRule(RuleKind.NAME_CONTAINS, text = "Infiniti", radio = RadioKind.BLE),
                wifiGlob("MY ROGUE*"),
                wifiGlob("NISSAN_HotSpot_*"),
                wifiGlob("Nissan RSE"),
            ),
            nissan.rules,
        )
        assertEquals(1, stock.count { it.id == "fleet-nissan" })

        fun bleNamed(
            mac: String,
            name: String,
            company: Int? = null,
            uuids: List<String> = emptyList(),
        ) = ble(name = name, manufacturerId = company, serviceUuids = uuids)
            .copy(key = "BLE:$mac", mac = mac, randomized = false)

        val sramName = bleNamed("02:00:00:00:1A:01", "SRAM ABCDEF1234")
        val sramLower = bleNamed("02:00:00:00:1A:02", "sram abcdef1234")
        val sramShort = bleNamed("02:00:00:00:1A:03", "SRAM ABCDEF123")
        val sramLong = bleNamed("02:00:00:00:1A:04", "SRAM ABCDEF12345")
        val sramBare = bleNamed("02:00:00:00:1A:05", "SRAM")
        val sramTight = bleNamed("02:00:00:00:1A:06", "SRAMABCDEF1234")
        val sramCo = bleNamed("02:00:00:00:1A:07", "", company = 0x0933)
        val sramSvc = bleNamed("02:00:00:00:1A:08", "", uuids = listOf("FE51"))
        val stepName = bleNamed("02:00:00:00:1A:09", "PowerStep-ABCDEF")
        val stepLower = bleNamed("02:00:00:00:1A:0A", "powerstep-abcdef")
        val stepShort = bleNamed("02:00:00:00:1A:0B", "PowerStep-ABCDE")
        val stepLong = bleNamed("02:00:00:00:1A:0C", "PowerStep-ABCDEFG")
        val stepBare = bleNamed("02:00:00:00:1A:0D", "PowerStep")
        val back = bleNamed("02:00:00:00:1A:0E", "CarBack")
        val backLower = bleNamed("02:00:00:00:1A:0F", "carback")
        val backLong = bleNamed("02:00:00:00:1A:10", "CarBack Extra")
        val backTight = bleNamed("02:00:00:00:1A:11", "CarBackX")
        val sramWifi = wifi("02:00:00:00:1A:12", "SRAM ABCDEF1234")
        val stepWifi = wifi("02:00:00:00:1A:13", "PowerStep-ABCDEF")
        val backWifi = wifi("02:00:00:00:1A:14", "CarBack")
        val rse = wifi("02:00:00:00:1A:15", "Nissan RSE")
        val rseLower = wifi("02:00:00:00:1A:16", "nissan rse")
        val rseLong = wifi("02:00:00:00:1A:17", "Nissan RSE Extra")
        val rseTwo = wifi("02:00:00:00:1A:18", "Nissan RSE 2")

        val hits = SignatureEngine().match(
            listOf(
                sramName, sramLower, sramShort, sramLong, sramBare, sramTight, sramCo, sramSvc,
                stepName, stepLower, stepShort, stepLong, stepBare,
                back, backLower, backLong, backTight,
                sramWifi, stepWifi, backWifi, rse, rseLower, rseLong, rseTwo,
            ),
            stock,
        )
        fun ids(radio: Sighting) = hits.getValue(radio.key)

        assertEquals(setOf("fleet-sram"), ids(sramName))
        assertEquals(setOf("fleet-sram"), ids(sramLower))
        assertFalse("short SRAM name", "fleet-sram" in ids(sramShort))
        assertFalse("long SRAM name", "fleet-sram" in ids(sramLong))
        assertFalse("bare SRAM name", "fleet-sram" in ids(sramBare))
        assertFalse("SRAM name without a space", "fleet-sram" in ids(sramTight))
        assertEquals(setOf("fleet-sram"), ids(sramCo))
        assertEquals(setOf("fleet-sram"), ids(sramSvc))
        assertFalse("SRAM Wi-Fi", "fleet-sram" in ids(sramWifi))
        assertEquals(setOf("fleet-powerstep"), ids(stepName))
        assertEquals(setOf("fleet-powerstep"), ids(stepLower))
        assertFalse("short PowerStep name", "fleet-powerstep" in ids(stepShort))
        assertFalse("long PowerStep name", "fleet-powerstep" in ids(stepLong))
        assertFalse("bare PowerStep name", "fleet-powerstep" in ids(stepBare))
        assertFalse("PowerStep Wi-Fi", "fleet-powerstep" in ids(stepWifi))
        assertEquals(setOf("fleet-carback"), ids(back))
        assertEquals(setOf("fleet-carback"), ids(backLower))
        assertFalse("longer CarBack name", "fleet-carback" in ids(backLong))
        assertFalse("CarBack with an extra character", "fleet-carback" in ids(backTight))
        assertFalse("CarBack Wi-Fi", "fleet-carback" in ids(backWifi))
        assertEquals(setOf("fleet-nissan"), ids(rse))
        assertEquals(setOf("fleet-nissan"), ids(rseLower))
        assertFalse("longer Nissan RSE name", "fleet-nissan" in ids(rseLong))
        assertFalse("Nissan RSE with a suffix", "fleet-nissan" in ids(rseTwo))
    }

    private fun wifiGlob(pattern: String) =
        MatchRule(RuleKind.NAME_GLOB, text = pattern, radio = RadioKind.WIFI)

    private fun bleUuid(text: String) =
        MatchRule(RuleKind.SERVICE_UUID, text = text, radio = RadioKind.BLE)

    private fun bleMfg(id: Int) =
        MatchRule(RuleKind.MANUFACTURER_ID, companyId = id, radio = RadioKind.BLE)

    private fun bleMfgData(id: Int, prefix: String) =
        MatchRule(RuleKind.MANUFACTURER_DATA, companyId = id, dataPrefixHex = prefix, radio = RadioKind.BLE)

    private fun bleGlob(pattern: String) =
        MatchRule(RuleKind.NAME_GLOB, text = pattern, radio = RadioKind.BLE)

    private fun mfg(n: Int, company: Int, data: String) = hear(n).copy(
        manufacturerId = company,
        manufacturerDataHex = data,
    )

    private fun field(device: Sighting, fleetId: String, fieldId: String): String? =
        SignatureFieldDecoder.decodeSighting(
            device.copy(fleetIds = setOf(fleetId)),
            DefaultCatalog.fleets(),
        ).singleOrNull { it.id == fieldId }?.display

    private fun hear(
        n: Int,
        name: String = "",
        uuids: List<String> = emptyList(),
        mac: String = "68:EE:8F:14:%02X:%02X".format(n / 256, n % 256),
    ) = ble(name = name, serviceUuids = uuids).copy(
        key = "BLE:r$n",
        mac = mac,
        randomized = false,
    )

    private fun mesh(id: String, name: String, uuids: List<String>) = ble(
        name = name,
        serviceUuids = uuids,
    ).copy(
        key = "BLE:$id",
        mac = "68:EE:8F:11:22:$id",
        randomized = false,
    )

    private fun mxt(id: String, name: String, mac: String) = ble(name = name).copy(
        key = "BLE:$id",
        mac = mac,
        randomized = false,
    )

    private fun appearance(
        mac: String,
        code: Int,
        serviceUuids: List<String> = emptyList(),
        manufacturerId: Int? = null,
    ) = ble(manufacturerId = manufacturerId, serviceUuids = serviceUuids).copy(
        key = "BLE:$mac",
        mac = mac,
        facts = RadioFacts(
            appearance = code,
            mfgRecords = if (manufacturerId != null) listOf(MfgRecord(manufacturerId, "")) else emptyList(),
        ),
    )

    private fun bleGlobText(pattern: String) = pattern to RadioKind.BLE

    private data class MicRow(val id: String, val pattern: String, val headline: String)

    private fun tagged(tail: String, name: String, manufacturerId: Int?) =
        ble(name = name, manufacturerId = manufacturerId)
            .copy(key = "BLE:$tail", mac = "AA:BB:CC:DD:EE:$tail")

    private fun wifi(mac: String, name: String = "Home", vendorIe: String? = null) = ble(name = name).copy(
        key = "WIFI:$mac",
        kind = RadioKind.WIFI,
        mac = mac,
        randomized = false,
        vendorIeOuis = if (vendorIe == null) emptyList() else listOf(vendorIe),
    )

    private fun ble(
        name: String = "",
        manufacturerId: Int? = null,
        manufacturerDataHex: String = "",
        serviceUuids: List<String> = emptyList(),
    ) = Sighting(
        key = "BLE:AA:BB:CC:DD:EE:FF",
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:FF",
        name = name,
        rssi = -50,
        rssiMin = -50,
        rssiMax = -50,
        channel = 0,
        frequencyMhz = 0,
        vendor = null,
        randomized = true,
        hiddenSsid = false,
        serviceUuids = serviceUuids,
        manufacturerId = manufacturerId,
        manufacturerDataHex = manufacturerDataHex,
        rawHex = "",
        extras = "",
        firstSeen = 1L,
        lastSeen = 1L,
        hitCount = 1,
        fleetIds = emptySet(),
        rssiHistory = emptyList(),
        presence = emptyList(),
        facts = RadioFacts(
            mfgRecords = if (manufacturerId != null) {
                listOf(MfgRecord(manufacturerId, manufacturerDataHex))
            } else {
                emptyList()
            },
        ),
    )
}
