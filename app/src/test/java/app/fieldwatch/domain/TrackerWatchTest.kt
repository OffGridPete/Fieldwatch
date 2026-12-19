package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerWatchTest {
    @Test
    fun separatedTagWarnsOnceAfterThirtyMinutesAndThreePlaces() {
        val monitor = TrackerMonitor()
        val first = step(monitor, 0, P1, dult("00"))
        assertNull(first)
        val second = step(monitor, 15 * MINUTE, P2, dult("00"))
        assertNull(second)
        val third = step(monitor, 30 * MINUTE, P3, dult("00"))
        val notice = third!!
        assertEquals(TrackerWatch.Kind.FOLLOW, notice.kind)
        assertEquals(30, notice.minutes)
        assertEquals(3, notice.places)
        assertEquals(TrackerSensitivity.STANDARD, notice.sensitivity)
        assertEquals("DULT tracker", notice.name)
        val held = step(monitor, 31 * MINUTE, P3, dult("00"))
        assertNull(held)
        assertEquals(notice.id, monitor.notice.value?.id)
    }

    @Test
    fun dismissStaysQuietUntilTheTagIsGoneAndTheClockStartsOver() {
        val monitor = TrackerMonitor()
        step(monitor, 0, P1, dult("00"))
        step(monitor, 15 * MINUTE, P2, dult("00"))
        val notice = step(monitor, 30 * MINUTE, P3, dult("00"))!!
        assertNull(monitor.dismissCurrent())
        assertNull(step(monitor, 40 * MINUTE, P3, dult("00")))
        assertNull(step(monitor, 40 * MINUTE + TrackerWatch.GAP_MS + 1, P1, dult("00")))
        assertNull(step(monitor, 55 * MINUTE + TrackerWatch.GAP_MS + 1, P2, dult("00")))
        val again = step(monitor, 70 * MINUTE + TrackerWatch.GAP_MS + 1, P3, dult("00"))
        assertEquals(notice.deviceKey, again!!.deviceKey)
        assertEquals(TrackerWatch.Kind.FOLLOW, again.kind)
    }

    @Test
    fun nearOwnerClearsTheClock() {
        val monitor = TrackerMonitor()
        step(monitor, 0, P1, dult("00"))
        step(monitor, 15 * MINUTE, P2, dult("00"))
        assertNull(step(monitor, 20 * MINUTE, P2, dult("01")))
        assertNull(step(monitor, 50 * MINUTE, P3, dult("00")))
    }

    @Test
    fun shortAndMaintainedFindMyStayOutAndALostLongFormCounts() {
        val monitor = TrackerMonitor()
        assertNull(walk(monitor, findMy("02", "0000")))
        assertNull(walk(monitor, findMy("19", "44" + "11".repeat(24))))
        assertNull(walk(monitor, findMy("19", "00" + "11".repeat(24)), name = "", fleets = setOf("fleet-apple-device")))
        val phone = findMy("19", "00" + "11".repeat(24))
        val withContinuity = RadioFacts(
            mfgRecords = listOf(MfgRecord(0x004C, "100100" + "12" + "19" + "00" + "11".repeat(24))),
        )
        assertNull(walk(monitor, withContinuity))
        val tag = walk(monitor, phone, name = "AirTag")
        assertEquals(TrackerWatch.Kind.FOLLOW, tag!!.kind)
        assertTrue(tag.name.contains("AirTag"))
        assertEquals("Apple device locating itself", tag.findMyType)
        assertTrue(TrackerCopy.details(tag, false).contains("Find My type: Apple device locating itself"))
    }

    @Test
    fun findMyWarningNamesTheTypeUnderTheName() {
        val apple = walk(TrackerMonitor(), findMy("19", "00" + "11".repeat(24)), name = "Lost")!!
        assertEquals("Apple device locating itself", apple.findMyType)
        assertTrue(TrackerCopy.details(apple, false).startsWith("Lost\nFind My type: Apple device locating itself\n"))
        val note = TrackerCopy.notification(apple, false).lines()
        val nameAt = note.indexOf("Lost")
        assertEquals("Find My type: Apple device locating itself", note[nameAt + 1])

        val airtag = walk(TrackerMonitor(), findMy("19", "10" + "11".repeat(24)), name = "Tag")!!
        assertEquals("AirTag", airtag.findMyType)
        assertTrue(TrackerCopy.details(airtag, false).contains("Find My type: AirTag"))

        val unread = walk(TrackerMonitor(), findMy("03", "000000"), name = "Tag")!!
        assertEquals("", unread.findMyType)
        assertFalse(TrackerCopy.details(unread, false).contains("Find My type"))
        assertFalse(TrackerCopy.notification(unread, false).contains("Find My type"))

        val places = TrackerWatch.places(
            emptySet(),
            listOf(placeRow(3).copy(findMyType = "AirPods")),
            armed = true,
        ).fresh.single()
        assertEquals("AirPods", places.findMyType)
        assertTrue(TrackerCopy.details(places, false).contains("Find My type: AirPods"))
    }

    @Test
    fun otherFindMyLengthsFollowTheOwnerBit() {
        val away = TrackerMonitor()
        val notice = walk(away, findMy("03", "000000"), name = "AirTag")
        assertEquals(TrackerWatch.Kind.FOLLOW, notice!!.kind)
        val seen = TrackerMonitor()
        assertNull(walk(seen, findMy("03", "040000"), name = "AirTag"))
        val clear = TrackerMonitor()
        step(clear, 0, P1, findMy("03", "000000"), name = "AirTag")
        step(clear, 15 * MINUTE, P2, findMy("03", "000000"), name = "AirTag")
        assertNull(step(clear, 20 * MINUTE, P2, findMy("03", "040000"), name = "AirTag"))
        assertNull(step(clear, 50 * MINUTE, P3, findMy("03", "000000"), name = "AirTag"))
        assertNull(walk(TrackerMonitor(), findMy("00", "")))
    }

    @Test
    fun findMyAccessoryUuidStillCountsBesideContinuity() {
        val monitor = TrackerMonitor()
        val packet = RadioFacts(
            mfgRecords = listOf(MfgRecord(0x004C, "100100" + "12" + "19" + "00" + "11".repeat(24))),
        )
        val notice = walk(monitor, packet, serviceUuids = listOf("FD44"))
        assertEquals(TrackerWatch.Kind.FOLLOW, notice!!.kind)
    }

    @Test
    fun nearWinsWhenTheSamePacketAlsoSaysSeparated() {
        val monitor = TrackerMonitor()
        val both = RadioFacts(
            serviceData = listOf(
                ServiceDataRecord("FCB2", "0000"),
                ServiceDataRecord("FEAA", "40" + "11".repeat(20)),
            ),
        )
        assertNull(walk(monitor, both))
    }

    @Test
    fun smartTagPrivacyIdStitchesANewAddress() {
        val monitor = TrackerMonitor()
        val id = "AABBCCDDEEFF0011"
        step(monitor, 0, P1, fd5a(1, id), mac = "02:00:00:00:00:01")
        step(monitor, 15 * MINUTE, P2, fd5a(1, id), mac = "02:00:00:00:00:02")
        val notice = step(monitor, 30 * MINUTE, P3, fd5a(1, id), mac = "02:00:00:00:00:03")
        assertEquals("smarttag:$id", notice!!.id)
        assertEquals("BLE:02:00:00:00:00:03", notice.deviceKey)
        assertNull(step(monitor, 31 * MINUTE, P3, fd5a(4, id), mac = "02:00:00:00:00:03"))
        assertNull(monitor.notice.value)
    }

    @Test
    fun mineAndANameOnlyTagDoNotWarn() {
        val monitor = TrackerMonitor()
        val mineKey = "BLE:$MAC"
        assertNull(
            step(monitor, 0, P1, dult("00"), mine = setOf(mineKey)),
        )
        assertNull(step(monitor, 15 * MINUTE, P2, dult("00"), mine = setOf(mineKey)))
        assertNull(step(monitor, 30 * MINUTE, P3, dult("00"), mine = setOf(mineKey)))
        val named = TrackerMonitor()
        assertNull(walk(named, RadioFacts.Empty, name = "Tile"))
    }

    @Test
    fun placesSwitchOffRemembersHistoryAndADropCanWarnAgain() {
        val row = placeRow(count = 2)
        val off = TrackerWatch.places(emptySet(), listOf(row), armed = false)
        assertTrue(off.fresh.isEmpty())
        assertEquals(setOf(row.id), off.seen)
        val held = TrackerWatch.places(off.seen, listOf(row), armed = true)
        assertTrue(held.fresh.isEmpty())
        val dropped = TrackerWatch.places(held.seen, listOf(row.copy(count = 1)), armed = true)
        assertTrue(dropped.seen.isEmpty())
        val back = TrackerWatch.places(dropped.seen, listOf(row), armed = true)
        assertEquals(1, back.fresh.size)
        assertEquals(TrackerWatch.Kind.PLACES, back.fresh.single().kind)
        val aircraft = TrackerWatch.places(
            emptySet(),
            listOf(row.copy(id = "rid:SERIAL", count = 2)),
            armed = true,
        )
        assertTrue(aircraft.fresh.isEmpty())
    }

    @Test
    fun oneRadioThatTripsBothGetsTheSeparatedTitle() {
        val follow = TrackerWatch.Notice(
            id = "ble:$MAC",
            kind = TrackerWatch.Kind.FOLLOW,
            deviceKey = "BLE:$MAC",
            name = "Keys",
            mac = MAC,
            rssi = -50,
            minutes = 30,
            places = 3,
        )
        val places = TrackerWatch.Notice(
            id = "places:ble:$MAC",
            kind = TrackerWatch.Kind.PLACES,
            deviceKey = "BLE:$MAC",
            name = "Keys",
            mac = MAC,
            rssi = -50,
            places = 2,
        )
        val other = places.copy(id = "places:ble:00:00:00:00:00:02", deviceKey = "BLE:00:00:00:00:00:02")
        val merged = TrackerWatch.merge(listOf(follow), listOf(places, other))
        assertEquals(2, merged.size)
        assertEquals(TrackerWatch.Kind.FOLLOW, merged[0].kind)
        assertEquals(2, merged[0].alsoPlaces)
        assertEquals(TrackerWatch.Kind.PLACES, merged[1].kind)
    }

    @Test
    fun aSecondRadioWaitsUntilTheFirstIsDismissed() {
        val monitor = TrackerMonitor()
        step(monitor, 0, P1, dult("00"), mac = MAC)
        step(monitor, 15 * MINUTE, P2, dult("00"), mac = MAC)
        val first = step(monitor, 30 * MINUTE, P3, dult("00"), mac = MAC)!!
        val otherMac = "00:11:22:33:44:66"
        val findMy = findMy("19", "00" + "11".repeat(24))
        assertNull(step(monitor, 30 * MINUTE, P1, findMy, mac = otherMac))
        assertEquals(first.deviceKey, monitor.notice.value?.deviceKey)
        step(monitor, 35 * MINUTE, P3, dult("00"), mac = MAC)
        step(monitor, 45 * MINUTE, P2, findMy, mac = otherMac)
        step(monitor, 50 * MINUTE, P3, dult("00"), mac = MAC)
        val waiting = step(monitor, 60 * MINUTE, P3, findMy, mac = otherMac)
        assertNull(waiting)
        assertEquals(first.deviceKey, monitor.notice.value?.deviceKey)
        val next = monitor.dismissCurrent()
        assertEquals("BLE:$otherMac", next!!.deviceKey)
    }

    @Test
    fun standardBarMatchesTheOriginalClock() {
        val bar = TrackerWatch.Bar.STANDARD
        assertEquals(TrackerWatch.FOLLOW_MS, bar.heardMs)
        assertEquals(TrackerWatch.GAP_MS, bar.gapMs)
        assertEquals(TrackerWatch.FOLLOW_PLACES, bar.places)
        assertEquals(2, bar.stops)
        assertEquals(TrackerWatch.COVER_MIN_MS, bar.coverMinMs)
        assertEquals(TrackerWatch.RECENT_MS, bar.recentMs)
        assertEquals(TrackerWatch.RECENT_GAP_MS, bar.recentGapMs)
        assertEquals(TrackerWatch.GAP_MS, TrackerWatch.Bar.LOW.gapMs)
        assertEquals(10 * MINUTE, TrackerWatch.Bar.HIGH.gapMs)
        assertEquals(15 * MINUTE / 2, TrackerWatch.Bar.HIGH.coverMinMs)
        assertEquals(15 * MINUTE / 2, TrackerWatch.Bar.HIGH.recentMs)
        assertEquals(15 * MINUTE / 6, TrackerWatch.Bar.HIGH.recentGapMs)
        assertEquals(30 * MINUTE, TrackerWatch.Bar.LOW.coverMinMs)
        assertEquals(30 * MINUTE, TrackerWatch.Bar.LOW.recentMs)
        assertEquals(10 * MINUTE, TrackerWatch.Bar.LOW.recentGapMs)
        assertEquals(100.0, TrackerWatch.APART_M, 0.0)
    }

    @Test
    fun highWarnsAfterFifteenMinutesAtTwoPlaces() {
        val standard = TrackerMonitor()
        assertNull(step(standard, 0, P1, dult("00")))
        assertNull(step(standard, 15 * MINUTE, P2, dult("00")))
        val high = TrackerMonitor()
        assertNull(step(high, 0, P1, dult("00"), bar = TrackerWatch.Bar.HIGH))
        assertNull(step(high, 10 * MINUTE, P2, dult("00"), bar = TrackerWatch.Bar.HIGH))
        val notice = step(high, 15 * MINUTE, P2, dult("00"), bar = TrackerWatch.Bar.HIGH)!!
        assertEquals(TrackerWatch.Kind.FOLLOW, notice.kind)
        assertEquals(15, notice.minutes)
        assertEquals(2, notice.places)
        assertEquals(TrackerSensitivity.HIGH, notice.sensitivity)
        assertNull(step(high, 16 * MINUTE, P2, dult("00"), bar = TrackerWatch.Bar.STANDARD))
        assertEquals(notice.id, high.notice.value?.id)
    }

    @Test
    fun aLowerBarWarnsOnTheNextPass() {
        val monitor = TrackerMonitor()
        assertNull(step(monitor, 0, P1, dult("00")))
        assertNull(step(monitor, 15 * MINUTE, P2, dult("00")))
        val notice = step(monitor, 15 * MINUTE, P2, dult("00"), bar = TrackerWatch.Bar.HIGH)!!
        assertEquals(15, notice.minutes)
        assertEquals(TrackerSensitivity.HIGH, notice.sensitivity)
    }

    @Test
    fun lowWaitsAnHourAndFourPlaces() {
        val monitor = TrackerMonitor()
        val bar = TrackerWatch.Bar.LOW
        assertNull(step(monitor, 0, P1, dult("00"), bar = bar))
        assertNull(step(monitor, 20 * MINUTE, P2, dult("00"), bar = bar))
        assertNull(step(monitor, 40 * MINUTE, P3, dult("00"), bar = bar))
        assertNull(step(monitor, 60 * MINUTE, P3, dult("00"), bar = bar))
        val notice = step(monitor, 60 * MINUTE, P4, dult("00"), bar = bar)!!
        assertEquals(TrackerWatch.Kind.FOLLOW, notice.kind)
        assertEquals(60, notice.minutes)
        assertEquals(4, notice.places)
        assertEquals(TrackerSensitivity.LOW, notice.sensitivity)
    }

    @Test
    fun placesUsesTheStopCountAndKeepsTheReportThreshold() {
        val row = placeRow(count = 2)
        val standard = TrackerWatch.places(emptySet(), listOf(row), armed = true)
        assertEquals(1, standard.fresh.size)
        assertEquals(TrackerSensitivity.STANDARD, standard.fresh.single().sensitivity)
        val high = TrackerWatch.places(
            emptySet(),
            listOf(row),
            armed = true,
            stops = TrackerWatch.Bar.HIGH.stops,
            sensitivity = TrackerSensitivity.HIGH,
        )
        assertEquals(1, high.fresh.size)
        val lowShort = TrackerWatch.places(
            emptySet(),
            listOf(row),
            armed = true,
            stops = TrackerWatch.Bar.LOW.stops,
            sensitivity = TrackerSensitivity.LOW,
        )
        assertTrue(lowShort.fresh.isEmpty())
        assertTrue(lowShort.seen.isEmpty())
        val low = TrackerWatch.places(
            emptySet(),
            listOf(row.copy(count = 3)),
            armed = true,
            stops = 3,
            sensitivity = TrackerSensitivity.LOW,
        )
        assertEquals(TrackerSensitivity.LOW, low.fresh.single().sensitivity)
        assertEquals(3, low.fresh.single().places)
        assertEquals(2, PlaceMemory.MIN_PLACES)
    }

    @Test
    fun notesShowTheChosenNumbers() {
        LanguageText.clear()
        val high = TrackerSensitivity.HIGH.bar()
        val follow = LanguageText.text(
            "tracker.follow.note",
            mapOf(
                "minutes" to high.heardMinutes.toString(),
                "gap" to high.gapMinutes.toString(),
                "places" to high.places.toString(),
            ),
        )
        assertTrue(follow.contains("15 minutes"))
        assertTrue(follow.contains("10 minutes"))
        assertTrue(follow.contains("2 places"))
        assertFalse(follow.contains("{"))
        val low = TrackerSensitivity.LOW.bar()
        val places = LanguageText.text("tracker.places.note", mapOf("n" to low.stops.toString()))
        assertTrue(places.contains("3 stops"))
        assertEquals("Heard at three places", LanguageText.text("tracker.places.three"))
        assertEquals("Heard at two places", LanguageText.text("tracker.places"))
        val standard = TrackerSensitivity.STANDARD.bar()
        val channel = LanguageText.text(
            "tracker.follow.note",
            mapOf(
                "minutes" to standard.heardMinutes.toString(),
                "gap" to standard.gapMinutes.toString(),
                "places" to standard.places.toString(),
            ),
        )
        assertTrue(channel.contains("30 minutes"))
        assertTrue(channel.contains("20 minutes"))
        assertTrue(channel.contains("3 places"))
    }

    @Test
    fun aFastHighDriveWarnsInFifteenMinutesAndASparseOneDoesNot() {
        val rule = fastRule(highway = true)
        val heard = drive(TrackerMonitor(), 15 * MINUTE, rule, TrackerWatch.Bar.HIGH)
        assertEquals(TrackerWatch.Kind.FOLLOW, heard!!.kind)
        assertEquals(15, heard.minutes)
        val sparse = TrackerMonitor()
        assertNull(step(sparse, 0, P1, dult("00"), pass = rule, bar = TrackerWatch.Bar.HIGH))
        assertNull(step(sparse, 15 * MINUTE, P1, dult("00"), pass = rule, bar = TrackerWatch.Bar.HIGH))
    }

    @Test
    fun aFastLowDriveStillWaitsAnHour() {
        val rule = fastRule(highway = true)
        assertNull(drive(TrackerMonitor(), 30 * MINUTE, rule, TrackerWatch.Bar.LOW))
        val notice = drive(TrackerMonitor(), 60 * MINUTE, rule, TrackerWatch.Bar.LOW)
        assertEquals(TrackerWatch.Kind.FOLLOW, notice!!.kind)
        assertEquals(60, notice.minutes)
    }

    @Test
    fun aPassingTagStaysQuietWhenTheFastDriveRuleIsOn() {
        val monitor = TrackerMonitor()
        val rule = fastRule(highway = true)
        assertNull(step(monitor, 0, P1, dult("00"), pass = rule))
        assertNull(step(monitor, 15 * MINUTE, P2, dult("00"), pass = rule))
        assertNull(step(monitor, 30 * MINUTE, P3, dult("00"), pass = rule))
    }

    @Test
    fun aTagHeardTheWholeFastDriveWarnsWithoutThreePlaces() {
        val monitor = TrackerMonitor()
        val notice = drive(monitor, 30 * MINUTE, fastRule(highway = true))
        assertEquals(TrackerWatch.Kind.FOLLOW, notice!!.kind)
    }

    @Test
    fun aSlowerDriveStillNeedsThreePlaces() {
        val monitor = TrackerMonitor()
        assertNull(drive(monitor, 30 * MINUTE, fastRule(highway = false)))
    }

    @Test
    fun missingSpeedOrASaverScanKeepsTheUsualWarning() {
        val sparse = TrackerWatch.PassRule(on = true, performance = true, speedKnown = false, highway = false)
        val monitor = TrackerMonitor()
        assertNull(step(monitor, 0, P1, dult("00"), pass = sparse))
        assertNull(step(monitor, 15 * MINUTE, P2, dult("00"), pass = sparse))
        assertEquals(TrackerWatch.Kind.FOLLOW, step(monitor, 30 * MINUTE, P3, dult("00"), pass = sparse)!!.kind)
        val saver = TrackerWatch.PassRule(on = true, performance = false, speedKnown = true, highway = true)
        val other = TrackerMonitor()
        assertNull(step(other, 0, P1, dult("00"), pass = saver))
        assertNull(step(other, 15 * MINUTE, P2, dult("00"), pass = saver))
        assertEquals(TrackerWatch.Kind.FOLLOW, step(other, 30 * MINUTE, P3, dult("00"), pass = saver)!!.kind)
    }

    @Test
    fun aLongHoleAtTheEndHoldsTheWarningUntilTheTagStaysHeard() {
        val monitor = TrackerMonitor()
        val rule = fastRule(highway = true)
        var shown: TrackerWatch.Notice? = null
        var at = 0L
        while (at <= 38 * MINUTE) {
            val quiet = at > 20 * MINUTE && at < 28 * MINUTE
            if (!quiet) {
                val notice = step(monitor, at, P1, dult("00"), pass = rule)
                if (at < 38 * MINUTE) assertNull(notice) else shown = notice
            }
            at += 30_000L
        }
        assertEquals(TrackerWatch.Kind.FOLLOW, shown!!.kind)
    }

    @Test
    fun separatedTraceSkipsMineAndANearOwnerTag() {
        val mine = setOf("BLE:$MAC")
        val separated = TrackerWatch.separatedHits(
            listOf(TrackerWatch.Hear(radio(MAC, "", emptySet(), emptyList()), dult("00"))),
            emptySet(),
        )
        assertEquals(1, separated.size)
        assertEquals(MAC, separated.single().mac)
        assertTrue(
            TrackerWatch.separatedHits(
                listOf(TrackerWatch.Hear(radio(MAC, "", emptySet(), emptyList()), dult("00"))),
                mine,
            ).isEmpty(),
        )
        assertTrue(
            TrackerWatch.separatedHits(
                listOf(TrackerWatch.Hear(radio(MAC, "", emptySet(), emptyList()), dult("01"))),
                emptySet(),
            ).isEmpty(),
        )
    }

    @Test
    fun aSeparatedFindMyClockFollowsTheNewAddress() {
        val monitor = TrackerMonitor()
        val oldMac = "02:00:00:00:00:01"
        val newMac = "02:00:00:00:00:02"
        val packet = findMy("19", "00" + "11".repeat(24))
        assertNull(step(monitor, 0, P1, packet, mac = oldMac, name = "AirTag"))
        assertNull(step(monitor, 15 * MINUTE, P2, packet, mac = oldMac, name = "AirTag"))
        val notice = step(
            monitor,
            30 * MINUTE,
            P3,
            packet,
            mac = newMac,
            name = "AirTag",
            carries = listOf(TrackerWatch.AddressCarry("BLE:$oldMac", oldMac, "BLE:$newMac", newMac)),
        )
        assertEquals("ble:$newMac", notice!!.id)
        assertEquals(newMac, notice.mac)
        assertEquals(30, notice.minutes)
        assertEquals(3, notice.places)
        assertNull(step(monitor, 31 * MINUTE, P3, packet, mac = newMac, name = "AirTag"))
    }

    @Test
    fun aCarryWithoutAClockDoesNotOpenOne() {
        val result = TrackerWatch.follow(
            emptyList(),
            emptyList(),
            emptySet(),
            null,
            null,
            0L,
            enabled = true,
            carries = listOf(
                TrackerWatch.AddressCarry(
                    "BLE:02:00:00:00:00:01",
                    "02:00:00:00:00:01",
                    "BLE:02:00:00:00:00:02",
                    "02:00:00:00:00:02",
                ),
            ),
        )
        assertTrue(result.episodes.isEmpty())
        assertTrue(result.ready.isEmpty())
    }

    @Test
    fun aYoungEpisodeOnTheNewAddressKeepsTheEarlierStart() {
        val oldMac = "02:00:00:00:00:01"
        val newMac = "02:00:00:00:00:02"
        val now = 10 * MINUTE + 30_000L
        val old = TrackerWatch.Episode(
            id = "ble:$oldMac",
            deviceKey = "BLE:$oldMac",
            name = "AirTag",
            mac = oldMac,
            rssi = -50,
            startedAt = 0L,
            lastHeard = 10 * MINUTE,
            spots = listOf(TrackerWatch.Spot(P1.first, P1.second)),
            coveredMs = 10 * MINUTE,
            lastCreditAt = 10 * MINUTE,
            findMyType = "AirTag",
        )
        val young = TrackerWatch.Episode(
            id = "ble:$newMac",
            deviceKey = "BLE:$newMac",
            name = "Tag",
            mac = newMac,
            rssi = -40,
            startedAt = now,
            lastHeard = now,
            spots = listOf(TrackerWatch.Spot(P2.first, P2.second)),
            coveredMs = 0L,
            lastCreditAt = now,
            findMyType = "Find My accessory",
        )
        val result = TrackerWatch.follow(
            listOf(old, young),
            emptyList(),
            emptySet(),
            null,
            null,
            now,
            enabled = true,
            carries = listOf(TrackerWatch.AddressCarry("BLE:$oldMac", oldMac, "BLE:$newMac", newMac)),
        )
        val episode = result.episodes.single()
        assertEquals("ble:$newMac", episode.id)
        assertEquals(0L, episode.startedAt)
        assertEquals(2, episode.spots.size)
        assertEquals(10 * MINUTE, episode.coveredMs)
        assertEquals(now, episode.lastHeard)
        assertEquals("Tag", episode.name)
        assertEquals(-40, episode.rssi)
        assertEquals("Find My accessory", episode.findMyType)
        assertFalse(episode.raised)
        assertTrue(result.ready.isEmpty())
    }

    @Test
    fun aSmartTagClockStaysOnItsPrivacyId() {
        val oldMac = "02:00:00:00:00:01"
        val episode = TrackerWatch.Episode(
            id = "smarttag:AABBCCDDEEFF0011",
            deviceKey = "BLE:$oldMac",
            name = "SmartTag",
            mac = oldMac,
            rssi = -50,
            startedAt = 0L,
            lastHeard = 0L,
        )
        val result = TrackerWatch.follow(
            listOf(episode),
            emptyList(),
            emptySet(),
            null,
            null,
            0L,
            enabled = true,
            carries = listOf(
                TrackerWatch.AddressCarry(episode.deviceKey, oldMac, "BLE:02:00:00:00:00:02", "02:00:00:00:00:02"),
            ),
        )
        assertEquals("smarttag:AABBCCDDEEFF0011", result.episodes.single().id)
        assertEquals(oldMac, result.episodes.single().mac)
    }

    @Test
    fun openingTheWarnedRadioCountsAsSeeingIt() {
        val monitor = TrackerMonitor()
        val notice = walk(monitor, dult("00"))!!
        assertNull(monitor.seenDevice("BLE:someone-else"))
        assertEquals(notice.id, monitor.notice.value?.id)
        assertNull(monitor.seenDevice(notice.deviceKey))
        assertNull(monitor.notice.value)
        assertNull(step(monitor, 31 * MINUTE, P3, dult("00")))
    }

    private fun walk(
        monitor: TrackerMonitor,
        packet: RadioFacts,
        name: String = "",
        mac: String = MAC,
        fleets: Set<String> = emptySet(),
        fleetNames: List<String> = listOf("DULT tracker"),
        serviceUuids: List<String> = emptyList(),
    ): TrackerWatch.Notice? {
        var shown: TrackerWatch.Notice? = null
        val points = listOf(P1, P2, P3)
        for (i in points.indices) {
            shown = step(
                monitor,
                i * 15 * MINUTE,
                points[i],
                packet,
                name = name,
                mac = mac,
                fleets = fleets,
                fleetNames = fleetNames,
                serviceUuids = serviceUuids,
            ) ?: shown
        }
        return shown
    }

    private fun step(
        monitor: TrackerMonitor,
        at: Long,
        where: Pair<Double, Double>,
        packet: RadioFacts,
        name: String = "",
        mac: String = MAC,
        fleets: Set<String> = emptySet(),
        fleetNames: List<String> = listOf("DULT tracker"),
        serviceUuids: List<String> = emptyList(),
        mine: Set<String> = emptySet(),
        pass: TrackerWatch.PassRule = TrackerWatch.PassRule(),
        bar: TrackerWatch.Bar = TrackerWatch.Bar.STANDARD,
        carries: List<TrackerWatch.AddressCarry> = emptyList(),
    ): TrackerWatch.Notice? = monitor.hear(
        hears = listOf(
            TrackerWatch.Hear(
                device = radio(mac, name, fleets, serviceUuids),
                packet = packet,
                fleetNames = fleetNames,
                custom = null,
            ),
        ),
        mine = mine,
        lat = where.first,
        lon = where.second,
        now = T0 + at,
        followOn = true,
        placesOn = false,
        placeFresh = emptyList(),
        pass = pass,
        bar = bar,
        carries = carries,
    )

    private fun fastRule(highway: Boolean) = TrackerWatch.PassRule(
        on = true,
        performance = true,
        speedKnown = true,
        highway = highway,
    )

    /** Hears every 30 seconds at one place. A quiet stretch is left out. */
    private fun drive(
        monitor: TrackerMonitor,
        until: Long,
        rule: TrackerWatch.PassRule,
        bar: TrackerWatch.Bar = TrackerWatch.Bar.STANDARD,
    ): TrackerWatch.Notice? {
        var notice: TrackerWatch.Notice? = null
        var at = 0L
        while (at <= until) {
            notice = step(monitor, at, P1, dult("00"), pass = rule, bar = bar) ?: notice
            at += 30_000L
        }
        return notice
    }

    private fun placeRow(count: Int) = TrackerWatch.PlaceRow(
        id = "ble:$MAC",
        deviceKey = "BLE:$MAC",
        name = "Tile",
        mac = MAC,
        rssi = -55,
        count = count,
        stops = listOf(TrackerWatch.Spot(P1.first, P1.second), TrackerWatch.Spot(P2.first, P2.second)),
    )

    private fun dult(mode: String) = RadioFacts(
        serviceData = listOf(ServiceDataRecord("FCB2", "00$mode")),
    )

    private fun findMy(length: String, payload: String) = RadioFacts(
        mfgRecords = listOf(MfgRecord(0x004C, "12$length$payload")),
    )

    private fun fd5a(state: Int, id: String) = RadioFacts(
        serviceData = listOf(
            ServiceDataRecord("FD5A", "%02X010000%s07".format(0x10 or state, id)),
        ),
    )

    private fun radio(
        mac: String,
        name: String,
        fleets: Set<String>,
        serviceUuids: List<String>,
    ) = Sighting(
        key = "BLE:$mac",
        kind = RadioKind.BLE,
        mac = mac,
        name = name,
        rssi = -48,
        rssiMin = -60,
        rssiMax = -48,
        channel = 0,
        frequencyMhz = 2402,
        vendor = null,
        randomized = true,
        hiddenSsid = false,
        serviceUuids = serviceUuids,
        manufacturerId = null,
        manufacturerDataHex = "",
        rawHex = "",
        extras = "",
        firstSeen = T0,
        lastSeen = T0,
        hitCount = 1,
        fleetIds = fleets,
        rssiHistory = emptyList(),
        presence = emptyList(),
    )

    private companion object {
        const val MAC = "00:11:22:33:44:55"
        const val T0 = 1_700_000_000_000L
        const val MINUTE = 60_000L
        val P1 = 38.0 to -77.0
        val P2 = 38.001 to -77.0
        val P3 = 38.002 to -77.0
        val P4 = 38.003 to -77.0
    }
}
