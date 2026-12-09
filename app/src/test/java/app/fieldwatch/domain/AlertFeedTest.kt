package app.fieldwatch.domain

import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertFeedTest {
    private val token = "K7M2N4P8"
    private val pkg = "net.dinglisch.android.taskerm"

    @Test
    fun masterOffBlankPackageBadPackageAndPrivacySendNothing() {
        val event = gnss()
        assertNull(send(ready(master = false), event))
        assertNull(send(ready(packageName = ""), event))
        assertNull(send(ready(packageName = "not a package"), event))
        assertNull(send(ready(packageName = "tasker"), event))
        assertNull(AlertFeed.extras(ready(), privacy = true, event = event))
    }

    @Test
    fun kindSwitchOffAndUnknownKindAndBadTimeSendNothing() {
        val off = ready().copy(alertFeedGnss = false)
        assertNull(send(off, gnss()))
        assertNull(send(ready(), AlertFeed.Event(kind = "hunt", text = "Hunt", timeMs = 1L)))
        assertNull(send(ready(), gnss().copy(timeMs = 0L)))
        assertNull(send(ready(), gnss().copy(timeMs = -1L)))
    }

    @Test
    fun gnssKeepsTheSentenceAndDropsAStuffedRadio() {
        val event = AlertFeed.Event(
            kind = AlertFeed.KIND_GNSS,
            text = "GNSS warning",
            timeMs = 1_700_000_000_000L,
            signatureClass = "Finder tags",
            signature = "AirTag",
            name = "Keys",
            radio = "ble",
            rssi = -40,
            address = "AA:BB:CC:DD:EE:FF",
        )
        val out = send(ready(position = false), event)!!
        assertEquals(AlertFeed.KIND_GNSS, out["kind"])
        assertEquals("1700000000000", out["time"])
        assertEquals("GNSS warning", out["text"])
        assertEquals(token, out["token"])
        assertNull(out["class"])
        assertNull(out["signature"])
        assertNull(out["name"])
        assertNull(out["radio"])
        assertNull(out["rssi"])
        assertNull(out["address"])
        assertNull(out["lat"])
        assertNull(out["lon"])
    }

    @Test
    fun watchedCarriesClassSignatureNameRadioAndRssi() {
        val fleet = Fleet(id = "f1", name = "AirTag", kind = SignatureClass.FINDER)
        val device = sighting(rssi = -40, fleets = setOf("f1"))
        val row = WatchTarget(id = "w", fleetId = "f1", deviceKey = "k", label = "Keys")
        val event = AlertFeed.watched(row, device, listOf(fleet), 50L)
        val out = send(ready(), event)!!
        assertEquals(AlertFeed.KIND_WATCHED, out["kind"])
        assertEquals("Finder tags", out["class"])
        assertEquals("AirTag", out["signature"])
        assertEquals("Keys", out["name"])
        assertEquals("Keys", out["text"])
        assertEquals("ble", out["radio"])
        assertEquals("-40", out["rssi"])
        assertNull(out["address"])
    }

    @Test
    fun addressOffStripsAMacFromTheText() {
        val event = gnss().copy(text = "Seen AA:BB:CC:DD:EE:FF now", address = "AA:BB:CC:DD:EE:FF")
        val out = send(ready(address = false), event)!!
        assertEquals("Seen now", out["text"])
        assertNull(out["address"])
    }

    @Test
    fun addressOnKeepsOneRealMac() {
        val event = gnss().copy(kind = AlertFeed.KIND_WATCHED, address = "aa-bb-cc-dd-ee-ff")
        val out = send(ready(address = true), event)!!
        assertEquals("AA:BB:CC:DD:EE:FF", out["address"])
        val short = gnss().copy(kind = AlertFeed.KIND_WATCHED, address = "AA:BB:CC:DD:EE")
        assertNull(send(ready(address = true), short)!!["address"])
    }

    @Test
    fun positionStaysOffUntilAskedAndThenUsesThePhoneFix() {
        val event = gnss()
        assertNull(send(ready(position = false), event, lat = 37.5, lon = -122.25)!!["lat"])
        val on = send(ready(position = true), event, lat = 37.5, lon = -122.25)!!
        assertEquals("37.5", on["lat"])
        assertEquals("-122.25", on["lon"])
        val zero = send(ready(position = true), event, lat = -0.0, lon = 1.0)!!
        assertEquals("0", zero["lat"])
        assertEquals("1", zero["lon"])
        val bad = send(ready(position = true), event, lat = 91.0, lon = 1.0)!!
        assertNull(bad["lat"])
        assertNull(bad["lon"])
        val half = send(ready(position = true), event, lat = 1.0, lon = null)!!
        assertNull(half["lat"])
        assertNull(half["lon"])
    }

    @Test
    fun controlCharactersComeOutAndTextIsCapped() {
        val messy = send(ready(), gnss().copy(text = "Hello\n\tWorld"))!!
        assertEquals("Hello World", messy["text"])
        val long = "A".repeat(200)
        assertEquals(180, send(ready(), gnss().copy(text = long))!!["text"]!!.length)
        val split = "A".repeat(179) + "\uD83D\uDE00"
        assertEquals("A".repeat(179), send(ready(), gnss().copy(text = split))!!["text"])
    }

    @Test
    fun aLineThatIsOnlyAMacSendsNothing() {
        assertNull(send(ready(), gnss().copy(text = "AA:BB:CC:DD:EE:FF")))
        assertNull(send(ready(), gnss().copy(text = " \n ")))
    }

    @Test
    fun trustedKeepsWifiAndDropsClass() {
        val event = AlertFeed.Event(
            kind = AlertFeed.KIND_TRUSTED,
            text = "Trusted network",
            timeMs = 9L,
            signatureClass = "Home",
            signature = "Orient",
            name = "Kitchen",
            radio = "wifi",
            rssi = -55,
            address = "00:13:37:AA:BB:CC",
        )
        val out = send(ready(address = true), event)!!
        assertEquals("wifi", out["radio"])
        assertEquals("-55", out["rssi"])
        assertEquals("00:13:37:AA:BB:CC", out["address"])
        assertNull(out["class"])
        assertNull(out["signature"])
        assertNull(out["name"])
    }

    @Test
    fun rssiOutsideAMeasurementOrSwitchedOffIsLeftOut() {
        assertNull(send(ready(), gnss().copy(kind = AlertFeed.KIND_TRUSTED, radio = "wifi", rssi = 127))!!["rssi"])
        assertNull(send(ready(), gnss().copy(kind = AlertFeed.KIND_TRUSTED, radio = "wifi", rssi = -200))!!["rssi"])
        val measured = gnss().copy(kind = AlertFeed.KIND_TRUSTED, radio = "wifi", rssi = -60)
        assertNull(send(ready(rssi = false), measured)!!["rssi"])
        assertEquals("-60", send(ready(rssi = true), measured)!!["rssi"])
    }

    @Test
    fun aBadTokenSendsNothingAndAGoodOneIsKept() {
        assertNull(send(ready(token = "IIIIIIII"), gnss()))
        assertNull(send(ready(token = "short"), gnss()))
        assertEquals(token, send(ready(token = "k7m2n4p8"), gnss())!!["token"])
    }

    @Test
    fun packageNameTrims() {
        assertEquals(pkg, AlertFeed.packageName("  $pkg  "))
        assertNull(AlertFeed.packageName("a"))
        val out = send(ready(packageName = "  $pkg  "), gnss())
        assertEquals("GNSS warning", out!!["text"])
    }

    @Test
    fun exportBlanksTheTokenAndKeepsTheRest() {
        val settings = ready(address = true, position = true)
        val exported = AlertFeed.forExport(settings)
        assertEquals("", exported.alertFeedToken)
        assertTrue(exported.alertFeed)
        assertEquals(pkg, exported.alertFeedPackage)
        assertTrue(exported.alertFeedAddress)
        assertTrue(exported.alertFeedPosition)
        val blank = AppSettings()
        assertSame(blank, AlertFeed.forExport(blank))
    }

    @Test
    fun ensureMakesATokenOnceAndReplacesABadOne() {
        val random = Random(1L)
        val made = AlertFeed.ensure(AppSettings(), random)
        assertEquals(AlertFeed.TOKEN_LENGTH, made.alertFeedToken.length)
        assertEquals(made.alertFeedToken, AlertFeed.cleanToken(made.alertFeedToken))
        assertSame(made, AlertFeed.ensure(made, random))
        val fixed = AlertFeed.ensure(AppSettings(alertFeedToken = "k7m2n4p8"), random)
        assertEquals(token, fixed.alertFeedToken)
        val replaced = AlertFeed.ensure(AppSettings(alertFeedToken = "IIIIIIII"), Random(2L))
        assertEquals(AlertFeed.TOKEN_LENGTH, replaced.alertFeedToken.length)
        assertTrue(replaced.alertFeedToken != "IIIIIIII")
    }

    @Test
    fun quietSentenceDropsTheMacAndKeepsTheName() {
        val fleet = Fleet(id = "f1", name = "AirTag", kind = SignatureClass.FINDER)
        val row = WatchTarget(id = "w", fleetId = "f1", deviceKey = "k", label = "Keys")
        val edge = QuietEdge(
            key = "k",
            kind = RadioKind.BLE,
            mac = "AA:BB:CC:DD:EE:FF",
            name = "Keys",
            rssi = -70,
            lastSeen = 1L,
            spanStart = 1L,
        )
        val event = AlertFeed.quiet(row, edge, sighting(fleets = setOf("f1")), listOf(fleet), "Keys AA:BB:CC:DD:EE:FF", 3L)
        val out = send(ready(address = true), event)!!
        assertEquals("Keys went quiet", out["text"])
        assertEquals("Keys", out["name"])
        assertEquals("AA:BB:CC:DD:EE:FF", out["address"])
        assertEquals("-70", out["rssi"])
    }

    private fun gnss() = AlertFeed.Event(kind = AlertFeed.KIND_GNSS, text = "GNSS warning", timeMs = 5L)

    private fun ready(
        master: Boolean = true,
        packageName: String = pkg,
        token: String = this.token,
        address: Boolean = false,
        position: Boolean = false,
        rssi: Boolean = true,
    ) = AppSettings(
        alertFeed = master,
        alertFeedPackage = packageName,
        alertFeedToken = token,
        alertFeedWatched = true,
        alertFeedQuiet = true,
        alertFeedTracker = true,
        alertFeedDrone = true,
        alertFeedSwarm = true,
        alertFeedEmergency = true,
        alertFeedGnss = true,
        alertFeedCell = true,
        alertFeedTrusted = true,
        alertFeedCamera = true,
        alertFeedRssi = rssi,
        alertFeedAddress = address,
        alertFeedPosition = position,
    )

    private fun send(
        settings: AppSettings,
        event: AlertFeed.Event,
        lat: Double? = null,
        lon: Double? = null,
    ) = AlertFeed.extras(settings, privacy = false, event = event, phoneLat = lat, phoneLon = lon)

    private fun sighting(rssi: Int = -40, fleets: Set<String> = emptySet()) = Sighting(
        key = "k",
        kind = RadioKind.BLE,
        mac = "AA:BB:CC:DD:EE:FF",
        name = "tag",
        rssi = rssi,
        rssiMin = rssi,
        rssiMax = rssi,
        channel = 0,
        frequencyMhz = 0,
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
        fleetIds = fleets,
        rssiHistory = emptyList(),
        presence = emptyList(),
    )
}
