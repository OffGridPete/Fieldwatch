package app.fieldwatch.data

import app.fieldwatch.domain.AppSettings
import app.fieldwatch.domain.DefaultCatalog
import app.fieldwatch.domain.Fleet
import app.fieldwatch.domain.MatchRule
import app.fieldwatch.domain.RadioKind
import app.fieldwatch.domain.RuleKind
import app.fieldwatch.domain.SignatureClass
import app.fieldwatch.domain.WatchTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Catalog98MigrationTest {
    @Test
    fun savedSmartTagDropsSamsungCompanyIdAndKeepsOtherRules() {
        val stock = DefaultCatalog.fleets().single { it.id == "fleet-smarttag" }
        val saved = Fleet(
            id = "fleet-smarttag",
            name = "Samsung SmartTags",
            builtIn = true,
            notes = "Samsung SmartTag / SmartTag+ item finder. Addresses often rotate.",
            rules = listOf(
                MatchRule(RuleKind.NAME_CONTAINS, text = "SmartTag"),
                MatchRule(RuleKind.SERVICE_UUID, text = "FD5A"),
                MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0075),
                MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0076),
                MatchRule(RuleKind.NAME_CONTAINS, text = "Lobby"),
            ),
        )
        val custom = Fleet(
            id = "fleet-smarttag",
            name = "Mine",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0075)),
        )
        val edited = saved.copy(notes = "My hotel note")

        val next = catalog98SmartTag(saved, stock)
        val nextCustom = catalog98SmartTag(custom, stock)
        val nextEdited = catalog98SmartTag(edited, stock)

        assertFalse(next.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0075 })
        assertTrue(next.rules.any { it.kind == RuleKind.MANUFACTURER_ID && it.companyId == 0x0076 })
        assertEquals(setOf("SmartTag", "FD5A", "Lobby"), next.rules.map { it.text }.filter { it.isNotBlank() }.toSet())
        assertEquals(stock.notes, next.notes)
        assertEquals(listOf(0x0075), nextCustom.rules.map { it.companyId })
        assertEquals("My hotel note", nextEdited.notes)
        assertFalse(nextEdited.rules.any { it.companyId == 0x0075 })
    }
}

class Catalog99MigrationTest {
    @Test
    fun savedDjiNoteUpdatesAndAnEditedNoteStays() {
        val stock = DefaultCatalog.fleets().single { it.id == "fleet-dji" }
        val saved = stock.copy(
            notes = "DJI aircraft, controller, or setup Wi-Fi. Handheld Osmo cameras are the Osmo row. " +
                "Power stations named Power2000 are the DJI Power row. " +
                "In-flight digital license plate is the Remote ID row.",
        )
        val custom = saved.copy(builtIn = false, name = "Mine")
        val edited = saved.copy(notes = "My note")

        assertEquals(stock.notes, catalog99Dji(saved, stock).notes)
        assertEquals(saved.notes, catalog99Dji(custom, stock).notes)
        assertEquals("My note", catalog99Dji(edited, stock).notes)
    }
}

class Catalog100MigrationTest {
    @Test
    fun savedCatalogGainsTheThreeFleetsAndBookmarksExpressLrsOnly() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val (fleets, watch) = catalog100Migrate(emptyList(), emptyList(), stock)
        assertEquals(
            setOf("fleet-elrs", "fleet-xiaomi-mihome", "fleet-ezviz"),
            fleets.map { it.id }.toSet(),
        )
        assertEquals(listOf("fleet-elrs"), watch.map { it.fleetId })
        assertTrue(fleets.single { it.id == "fleet-elrs" }.builtIn)
        assertTrue(fleets.single { it.id == "fleet-xiaomi-mihome" }.builtIn)
        assertTrue(fleets.single { it.id == "fleet-ezviz" }.builtIn)
    }

    @Test
    fun customCopyWithTheSameIdStaysAndAnExistingBookmarkIsNotDuplicated() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val custom = Fleet(
            id = "fleet-elrs",
            name = "Mine",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.NAME_GLOB, text = "Mine*")),
        )
        val already = WatchTarget(id = "watch-fleet-elrs", fleetId = "fleet-elrs", label = "ExpressLRS")
        val (fleets, watch) = catalog100Migrate(listOf(custom), listOf(already), stock)
        val elrs = fleets.single { it.id == "fleet-elrs" }
        assertFalse(elrs.builtIn)
        assertEquals("Mine", elrs.name)
        assertEquals(listOf("Mine*"), elrs.rules.map { it.text })
        assertEquals(1, watch.count { it.fleetId == "fleet-elrs" })
        assertTrue(fleets.any { it.id == "fleet-xiaomi-mihome" && it.builtIn })
        assertTrue(fleets.any { it.id == "fleet-ezviz" && it.builtIn })
        assertFalse(watch.any { it.fleetId == "fleet-xiaomi-mihome" || it.fleetId == "fleet-ezviz" })
    }
}

class Catalog101MigrationTest {
    @Test
    fun savedNovatelRowIsRemovedAndHatchDropsTheUnlistedAddress() {
        val novatel = Fleet(
            id = "fleet-novatel",
            name = "Novatel Wireless",
            builtIn = true,
            attentionNote = "Novatel Wireless / Inseego OUI 28:80:A2.",
            rules = listOf(MatchRule(RuleKind.OUI, text = "28:80:A2")),
        )
        val hatch = Fleet(
            id = "fleet-hatch",
            name = "Hatch",
            builtIn = true,
            rules = listOf(
                MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0434),
                MatchRule(RuleKind.OUI, text = "C8:FA:9C"),
                MatchRule(RuleKind.NAME_GLOB, text = "Hatch Rest*"),
                MatchRule(RuleKind.OUI, text = "AA:BB:CC"),
            ),
        )
        val watch = listOf(
            WatchTarget(id = "watch-fleet-novatel", fleetId = "fleet-novatel", label = "Novatel Wireless"),
            WatchTarget(id = "watch-fleet-hatch", fleetId = "fleet-hatch", label = "Hatch"),
        )
        val (fleets, nextWatch) = catalog101Migrate(listOf(novatel, hatch), watch)
        assertFalse(fleets.any { it.id == "fleet-novatel" })
        assertFalse(nextWatch.any { it.fleetId == "fleet-novatel" })
        val kept = fleets.single { it.id == "fleet-hatch" }
        assertEquals(setOf("Hatch Rest*", "AA:BB:CC"), kept.rules.map { it.text }.filter { it.isNotBlank() }.toSet())
        assertTrue(kept.rules.any { it.companyId == 0x0434 })
        assertFalse(kept.rules.any { it.text.equals("C8:FA:9C", true) })
        assertTrue(nextWatch.any { it.fleetId == "fleet-hatch" })
    }

    @Test
    fun anAddedNovatelRuleStaysAndACustomCopyStays() {
        val novatel = Fleet(
            id = "fleet-novatel",
            name = "Novatel Wireless",
            builtIn = true,
            rules = listOf(
                MatchRule(RuleKind.OUI, text = "28:80:A2"),
                MatchRule(RuleKind.NAME_GLOB, text = "MiFi*"),
            ),
        )
        val custom = Fleet(
            id = "fleet-novatel",
            name = "Mine",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.OUI, text = "28:80:A2")),
        )
        val watch = listOf(
            WatchTarget(id = "watch-fleet-novatel", fleetId = "fleet-novatel", label = "Novatel Wireless"),
        )
        val (keptFleet, keptWatch) = catalog101Migrate(listOf(novatel), watch)
        assertEquals(listOf("MiFi*"), keptFleet.single().rules.map { it.text })
        assertEquals(1, keptWatch.size)
        val (customFleet, _) = catalog101Migrate(listOf(custom), watch)
        assertEquals("Mine", customFleet.single().name)
        assertEquals(listOf("28:80:A2"), customFleet.single().rules.map { it.text })
    }

    @Test
    fun pendingStaysTrueAfterACatalogUpdateLeftTheOldRows() {
        val novatel = Fleet(
            id = "fleet-novatel",
            name = "Novatel Wireless",
            builtIn = true,
            rules = listOf(MatchRule(RuleKind.OUI, text = "28:80:a2")),
        )
        val hatch = Fleet(
            id = "fleet-hatch",
            name = "Hatch",
            builtIn = true,
            rules = listOf(
                MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0434),
                MatchRule(RuleKind.OUI, text = "c8:fa:9c"),
            ),
        )
        val empty = Fleet(id = "fleet-novatel", name = "Novatel Wireless", builtIn = true)
        val custom = Fleet(
            id = "fleet-novatel",
            name = "Mine",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.OUI, text = "28:80:A2")),
        )
        val added = Fleet(
            id = "fleet-novatel",
            name = "Novatel Wireless",
            builtIn = true,
            rules = listOf(MatchRule(RuleKind.NAME_GLOB, text = "MiFi*")),
        )
        assertTrue(catalog101Pending(listOf(novatel)))
        assertTrue(catalog101Pending(listOf(hatch)))
        assertTrue(catalog101Pending(listOf(empty)))
        assertFalse(catalog101Pending(listOf(custom, added)))
        val (cleaned, _) = catalog101Migrate(listOf(novatel, hatch), emptyList())
        assertFalse(catalog101Pending(cleaned))
    }
}

class Catalog102MigrationTest {
    @Test
    fun savedCatalogGainsTheTwoWayRowsAndDoesNotBookmarkThem() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fleets = catalog102Migrate(emptyList(), stock)
        assertEquals(ADDED_IN_V102.toSet(), fleets.map { it.id }.toSet())
        assertTrue(fleets.all { it.builtIn })
        assertTrue(fleets.all { it.kind == SignatureClass.TWO_WAY })
        assertTrue(fleets.all { it.attentionNote.isBlank() })
    }

    @Test
    fun customCopyWithTheSameIdStays() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val custom = Fleet(
            id = "fleet-icom-id52",
            name = "Mine",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.NAME_GLOB, text = "Mine")),
        )
        val fleets = catalog102Migrate(listOf(custom), stock)
        val icom = fleets.single { it.id == "fleet-icom-id52" }
        assertFalse(icom.builtIn)
        assertEquals("Mine", icom.name)
        assertEquals(listOf("Mine"), icom.rules.map { it.text })
        assertEquals(ADDED_IN_V102.size, fleets.size)
        val yaesu = fleets.single { it.id == "fleet-yaesu-ssm-bt10" }
        assertTrue(yaesu.builtIn)
        assertEquals("SSM-BT10", yaesu.rules.single().text)
    }
}

class Catalog103MigrationTest {
    @Test
    fun savedCatalogGainsQuestAndRefreshesTheOldGlassesNote() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val glasses = stock.getValue("fleet-meta-glasses").copy(
            notes = "Ray-Ban Meta, Oakley Meta, or Meta Display smart glasses, or a Quest / other Meta wearable.",
        )
        val fleets = catalog103Migrate(listOf(glasses), stock)
        val quest = fleets.single { it.id == "fleet-meta-quest" }
        assertTrue(quest.builtIn)
        assertEquals(SignatureClass.WEARABLE, quest.kind)
        assertTrue(quest.attentionNote.isBlank())
        val refreshed = fleets.single { it.id == "fleet-meta-glasses" }
        assertEquals(stock.getValue("fleet-meta-glasses").notes, refreshed.notes)
        assertEquals(glasses.attentionNote, refreshed.attentionNote)
        val added = catalog103Migrate(emptyList(), stock)
        assertEquals(listOf("fleet-meta-quest"), added.map { it.id })
    }

    @Test
    fun customCopyAndEditedGlassesNotesStay() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val custom = Fleet(
            id = "fleet-meta-quest",
            name = "Mine",
            builtIn = false,
            rules = listOf(MatchRule(RuleKind.NAME_GLOB, text = "Mine")),
        )
        val edited = stock.getValue("fleet-meta-glasses").copy(notes = "Edited")
        val fleets = catalog103Migrate(listOf(custom, edited), stock)
        val quest = fleets.single { it.id == "fleet-meta-quest" }
        assertFalse(quest.builtIn)
        assertEquals("Mine", quest.name)
        assertEquals(listOf("Mine"), quest.rules.map { it.text })
        assertEquals("Edited", fleets.single { it.id == "fleet-meta-glasses" }.notes)
        assertEquals(2, fleets.size)
    }
}

class Catalog104MigrationTest {
    @Test
    fun builtInFindHubGainsTheNormalModeWording() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val old = stock.getValue("fleet-find-hub").copy(
            notes = "Google Find Hub / Find My Device network tag (Chipolo, Pebblebee, moto tag, " +
                "and other partners). Nearby vs separated frames. Separated mode can hold a MAC " +
                "about a day. Addresses otherwise rotate. Pattern match, not that bag.",
            decode = stock.getValue("fleet-find-hub").decode?.let { decode ->
                decode.copy(
                    fields = decode.fields.map { field ->
                        if (field.id != "mode") field
                        else field.copy(
                            enumLabels = field.enumLabels?.plus("64" to "nearby"),
                            enumNotes = field.enumNotes?.plus("64" to "Nearby its owner."),
                        )
                    },
                )
            },
        )
        val fleets = catalog104Migrate(listOf(old), stock)
        val hub = fleets.single()
        val mode = hub.decode?.fields?.single { it.id == "mode" }
        assertEquals("not separated", mode?.enumLabels?.get("64"))
        assertEquals("separated", mode?.enumLabels?.get("65"))
        assertTrue(mode?.enumNotes?.get("64")?.contains("not flagged separated") == true)
        assertEquals(stock.getValue("fleet-find-hub").notes, hub.notes)
    }

    @Test
    fun editedFindHubNoteStaysAndTheChipStillUpdates() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val edited = stock.getValue("fleet-find-hub").copy(notes = "Edited")
        val custom = stock.getValue("fleet-find-hub").copy(builtIn = false, notes = "Mine", decode = null)
        val fleets = catalog104Migrate(listOf(edited, custom), stock)
        assertEquals("Edited", fleets.single { it.builtIn }.notes)
        assertEquals("not separated", fleets.single { it.builtIn }.decode?.fields?.single { it.id == "mode" }?.enumLabels?.get("64"))
        assertEquals("Mine", fleets.single { !it.builtIn }.notes)
        assertNull(fleets.single { !it.builtIn }.decode)
    }
}

class Catalog105MigrationTest {
    @Test
    fun builtInFindHubGainsBothKeyLengths() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val old = stock.getValue("fleet-find-hub").let { fleet ->
            val decode = fleet.decode ?: error("find hub decode")
            fleet.copy(decode = decode.copy(fields = decode.fields.filter { it.id == "mode" }))
        }
        val hub = catalog105Migrate(listOf(old), stock).single()
        val lengths = hub.decode?.fields?.filter { it.id == "eid" }?.map { it.length }?.toSet()
        assertEquals(setOf(20, 32), lengths)
        assertTrue(hub.decode?.fields?.any { it.id == "hashed_flags" } == true)
        assertEquals(old.notes, hub.notes)
    }

    @Test
    fun customFindHubDecodeStays() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val custom = stock.getValue("fleet-find-hub").copy(
            builtIn = false,
            decode = stock.getValue("fleet-find-hub").decode?.copy(fields = emptyList()),
        )
        val kept = catalog105Migrate(listOf(custom), stock).single()
        assertTrue(kept.decode?.fields?.isEmpty() == true)
    }
}

class Catalog106MigrationTest {
    @Test
    fun builtInRemoteIdNoteSaysTheFrenchPlateCanFillPosition() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 106)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val old = stock.getValue("fleet-remote-id").copy(notes = OLD)
        val other = stock.getValue("fleet-dji")
        val fleets = catalog106Migrate(listOf(old, other), stock)
        val remote = fleets.single { it.id == "fleet-remote-id" }
        assertEquals(stock.getValue("fleet-remote-id").notes, remote.notes)
        assertFalse(remote.notes.contains("does not fill position"))
        assertTrue(remote.notes.contains("takeoff pin"))
        assertEquals(old.rules, remote.rules)
        assertEquals(other.notes, fleets.single { it.id == "fleet-dji" }.notes)
    }

    @Test
    fun editedRemoteIdNoteAndACustomCopyStay() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val edited = stock.getValue("fleet-remote-id").copy(notes = "Edited")
        val custom = stock.getValue("fleet-remote-id").copy(builtIn = false, notes = OLD)
        val fleets = catalog106Migrate(listOf(edited, custom), stock)
        assertEquals("Edited", fleets.single { it.builtIn }.notes)
        assertEquals(OLD, fleets.single { !it.builtIn }.notes)
    }

    private companion object {
        const val OLD =
            "In-flight drone digital license plate (ASTM / FAA Remote ID). Decoded fields can show ID, position, " +
                "heading, and operator location (takeoff, live GPS, or a fixed point). EU class shows only when the " +
                "plate says EU. The French Direct Remote ID vendor IE labels this row too. That plate does not fill " +
                "position or the operator pin. Pattern match, not a tail number. Wi-Fi Remote ID often misses on stock Android."
    }
}

class Catalog107MigrationTest {
    @Test
    fun addsHomeKitWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 107)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog107Migrate(listOf(other), stock)
        val home = added.single { it.id == "fleet-homekit" }
        assertTrue(home.builtIn)
        assertEquals("HomeKit", home.name)
        assertTrue(home.attentionNote.isBlank())
        assertEquals(listOf("fleet-dji", "fleet-homekit"), added.map { it.id })

        val custom = home.copy(builtIn = false, name = "Mine")
        val kept = catalog107Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-homekit" }.name)
        assertFalse(kept.single { it.id == "fleet-homekit" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-homekit" })
    }
}

class Catalog108MigrationTest {
    @Test
    fun addsMatterWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 108)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog108Migrate(listOf(other), stock)
        val matter = added.single { it.id == "fleet-matter" }
        assertTrue(matter.builtIn)
        assertEquals("Matter", matter.name)
        assertTrue(matter.attentionNote.isBlank())
        assertNull(matter.decode)
        assertEquals(listOf("fleet-dji", "fleet-matter"), added.map { it.id })

        val custom = matter.copy(builtIn = false, name = "Mine")
        val kept = catalog108Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-matter" }.name)
        assertFalse(kept.single { it.id == "fleet-matter" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-matter" })
    }
}

class Catalog109MigrationTest {
    @Test
    fun addsSidewalkWhenMissingAndKeepsAnEditedAmazonNote() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 109)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog109Migrate(listOf(other), stock)
        val sidewalk = added.single { it.id == "fleet-sidewalk" }
        assertTrue(sidewalk.builtIn)
        assertEquals("Amazon Sidewalk", sidewalk.name)
        assertEquals(SignatureClass.HOME, sidewalk.kind)
        assertFalse(sidewalk.matchAny)
        assertTrue(sidewalk.attentionNote.isBlank())
        assertNull(sidewalk.decode)
        assertEquals(2, sidewalk.rules.size)
        assertEquals(listOf("fleet-sidewalk", "fleet-dji"), added.map { it.id })

        val custom = sidewalk.copy(builtIn = false, name = "Mine")
        val kept = catalog109Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-sidewalk" }.name)
        assertFalse(kept.single { it.id == "fleet-sidewalk" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-sidewalk" })

        val amazon = stock.getValue("fleet-amazon").copy(notes = AMAZON_NOTES_BEFORE_V109)
        val noted = catalog109Migrate(listOf(amazon), stock).single { it.id == "fleet-amazon" }
        assertTrue(noted.notes.endsWith("is the Sidewalk row, not this one."))
        assertTrue(noted.notes.startsWith(AMAZON_NOTES_BEFORE_V109))

        val edited = amazon.copy(notes = "Mine")
        val left = catalog109Migrate(listOf(edited), stock).single { it.id == "fleet-amazon" }
        assertEquals("Mine", left.notes)

        val customAmazon = amazon.copy(builtIn = false)
        val customLeft = catalog109Migrate(listOf(customAmazon), stock).single { it.id == "fleet-amazon" }
        assertEquals(AMAZON_NOTES_BEFORE_V109, customLeft.notes)
        assertFalse(customLeft.builtIn)
    }
}

class Catalog110MigrationTest {
    @Test
    fun addsBthomeWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 110)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog110Migrate(listOf(other), stock)
        val row = added.single { it.id == "fleet-bthome" }
        assertTrue(row.builtIn)
        assertEquals("BTHome", row.name)
        assertEquals(SignatureClass.HOME, row.kind)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertNull(row.decode)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertEquals("FCD2", row.rules.single().text)
        assertEquals(listOf("fleet-bthome", "fleet-dji"), added.map { it.id })

        val custom = row.copy(builtIn = false, name = "Mine")
        val kept = catalog110Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-bthome" }.name)
        assertFalse(kept.single { it.id == "fleet-bthome" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-bthome" })
    }
}

class Catalog111MigrationTest {
    @Test
    fun addsExposureNotificationWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 111)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog111Migrate(listOf(other), stock)
        val row = added.single { it.id == "fleet-exposure-notification" }
        assertTrue(row.builtIn)
        assertEquals("Exposure Notification", row.name)
        assertEquals(SignatureClass.PHONE, row.kind)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertNull(row.decode)
        assertEquals(RadioKind.BLE, row.rules.single().radio)
        assertEquals("FD6F", row.rules.single().text)
        assertEquals(listOf("fleet-dji", "fleet-exposure-notification"), added.map { it.id })

        val custom = row.copy(builtIn = false, name = "Mine")
        val kept = catalog111Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-exposure-notification" }.name)
        assertFalse(kept.single { it.id == "fleet-exposure-notification" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-exposure-notification" })
    }
}

class Catalog112MigrationTest {
    @Test
    fun addsSitFamiliesWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 112)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog112Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V112.size + 1, added.size)
        ADDED_IN_V112.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
        }
        assertEquals(
            (listOf("DJI") + ADDED_IN_V112.map { stock.getValue(it).name }).sortedBy { it.lowercase() },
            added.map { it.name },
        )
        val tv = added.single { it.id == "fleet-samsung-tv" }
        assertEquals("Samsung TV", tv.name)
        assertEquals(SignatureClass.HOME, tv.kind)
        assertTrue(tv.rules.none { it.kind == RuleKind.MANUFACTURER_ID })
        assertEquals("FEA0", added.single { it.id == "fleet-google-cast" }.rules.single().text)
        assertEquals(RadioKind.BLE, added.single { it.id == "fleet-google-cast" }.rules.single().radio)
        assertEquals(
            0x06A8,
            added.single { it.id == "fleet-midea" }.rules.single { it.kind == RuleKind.MANUFACTURER_ID }.companyId,
        )
        val jlab = added.single { it.id == "fleet-jlab" }
        assertTrue(jlab.rules.any {
            it.kind == RuleKind.NAME_CONTAINS && it.text == "JLab" && it.radio == RadioKind.BLE
        })
        assertFalse(jlab.rules.any { it.kind == RuleKind.MANUFACTURER_ID })

        val custom = tv.copy(builtIn = false, name = "Mine")
        val kept = catalog112Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-samsung-tv" }.name)
        assertFalse(kept.single { it.id == "fleet-samsung-tv" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-samsung-tv" })
    }

    @Test
    fun copiesApplianceOsmoAndUnifiNotesOnlyWhenUnedited() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val appliance = stock.getValue("fleet-samsung-appliance").copy(
            notes = SAMSUNG_APPLIANCE_NOTES_BEFORE_V112,
        )
        val osmo = stock.getValue("fleet-osmo").copy(notes = OSMO_NOTES_BEFORE_V112)
        val unifi = stock.getValue("fleet-unifi").copy(notes = UNIFI_NOTES_BEFORE_V112)
        val edited = appliance.copy(notes = "My fridge note")
        val updated = catalog112Migrate(listOf(appliance, osmo, unifi, edited), stock)
        assertEquals(stock.getValue("fleet-samsung-appliance").notes, updated.single { it.id == "fleet-samsung-appliance" && it.notes != "My fridge note" }.notes)
        assertEquals(stock.getValue("fleet-osmo").notes, updated.single { it.id == "fleet-osmo" }.notes)
        assertEquals(stock.getValue("fleet-unifi").notes, updated.single { it.id == "fleet-unifi" }.notes)
        assertEquals("My fridge note", updated.single { it.notes == "My fridge note" }.notes)
    }
}

class Catalog113MigrationTest {
    @Test
    fun addsTwoWayRadiosWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 113)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog113Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V113.size + 1, added.size)
        ADDED_IN_V113.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertEquals(SignatureClass.TWO_WAY, row.kind)
            assertNull(row.decode)
        }
        assertEquals(
            (listOf("DJI") + ADDED_IN_V113.map { stock.getValue(it).name }).sortedBy { it.lowercase() },
            added.map { it.name },
        )

        val custom = stock.getValue("fleet-ble-kiss-tnc").copy(builtIn = false, name = "Mine")
        val kept = catalog113Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-ble-kiss-tnc" }.name)
        assertFalse(kept.single { it.id == "fleet-ble-kiss-tnc" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-ble-kiss-tnc" })
        assertEquals(ADDED_IN_V113.size, kept.count { it.id in ADDED_IN_V113 })
    }
}

class Catalog114MigrationTest {
    @Test
    fun addsSitFamiliesWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 114)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog114Migrate(listOf(other), stock).first
        assertEquals(ADDED_IN_V114.size + 1, added.size)
        ADDED_IN_V114.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            if (id != "fleet-mentra-live" && id != "fleet-steiner-lrf") {
                assertTrue(id, row.attentionNote.isBlank())
            }
            assertTrue(id, row.matchAny)
            assertNull(row.decode)
        }
        assertEquals(
            (listOf("DJI") + ADDED_IN_V114.map { stock.getValue(it).name }).sortedBy { it.lowercase() },
            added.map { it.name },
        )
        assertEquals(SignatureClass.VEHICLE, added.single { it.id == "fleet-cobra" }.kind)
        assertEquals(SignatureClass.SIGNAGE, added.single { it.id == "fleet-gli-open" }.kind)
        assertEquals(SignatureClass.HOME, added.single { it.id == "fleet-lg-appliance" }.kind)

        val custom = stock.getValue("fleet-cobra").copy(builtIn = false, name = "Mine")
        val kept = catalog114Migrate(listOf(custom, other), stock).first
        assertEquals("Mine", kept.single { it.id == "fleet-cobra" }.name)
        assertFalse(kept.single { it.id == "fleet-cobra" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-cobra" })
        assertEquals(ADDED_IN_V114.size, kept.count { it.id in ADDED_IN_V114 })
    }

    @Test
    fun copiesNameRuleNotesOnlyWhenUnedited() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val base = DefaultCatalog.fleets().map { fleet ->
            when (fleet.id) {
                "fleet-bmw" -> fleet.copy(notes = BMW_NOTES_BEFORE_V114)
                "fleet-gm-hotspot" -> fleet.copy(notes = GM_HOTSPOT_NOTES_BEFORE_V114)
                "fleet-mbux" -> fleet.copy(notes = MBUX_NOTES_BEFORE_V114)
                "fleet-nissan" -> fleet.copy(notes = NISSAN_NOTES_BEFORE_V114)
                "fleet-hp" -> fleet.copy(notes = HP_NOTES_BEFORE_V114)
                "fleet-samsung-tv" -> fleet.copy(notes = SAMSUNG_TV_NOTES_BEFORE_V114)
                "fleet-carlink" -> fleet.copy(notes = CARLINK_NOTES_BEFORE_V114)
                else -> fleet
            }
        } + Fleet(
            id = "custom-printer",
            name = "Mine",
            builtIn = false,
            notes = "My printer",
            rules = listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "Printer")),
        )
        val updated = catalog114Migrate(base, stock).first
        assertEquals(base.map { it.id }, updated.map { it.id })
        assertEquals(stock.getValue("fleet-bmw").notes, updated.single { it.id == "fleet-bmw" }.notes)
        assertEquals(stock.getValue("fleet-gm-hotspot").notes, updated.single { it.id == "fleet-gm-hotspot" }.notes)
        assertEquals(stock.getValue("fleet-mbux").notes, updated.single { it.id == "fleet-mbux" }.notes)
        assertEquals(stock.getValue("fleet-nissan").notes, updated.single { it.id == "fleet-nissan" }.notes)
        assertEquals(stock.getValue("fleet-hp").notes, updated.single { it.id == "fleet-hp" }.notes)
        assertEquals(stock.getValue("fleet-samsung-tv").notes, updated.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals(stock.getValue("fleet-carlink").notes, updated.single { it.id == "fleet-carlink" }.notes)
        assertEquals("My printer", updated.single { it.id == "custom-printer" }.notes)
    }

    @Test
    fun bookmarksMentraAndCrossfireAndRefreshesGlassesWhenUnedited() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val oldFrame = stock.getValue("fleet-brilliant-frame").copy(
            name = BRILLIANT_NAME_BEFORE_V114,
            notes = BRILLIANT_NOTES_BEFORE_V114,
            attentionNote = BRILLIANT_ATTENTION_BEFORE_V114,
            rules = BRILLIANT_RULES_BEFORE_V114,
        )
        val patchedFrame = oldFrame.copy(
            rules = BRILLIANT_RULES_BEFORE_V114 + stock.getValue("fleet-brilliant-frame").rules,
        )
        val oldEven = stock.getValue("fleet-even-g1").copy(
            name = EVEN_NAME_BEFORE_V114,
            notes = EVEN_NOTES_BEFORE_V114,
            attentionNote = EVEN_ATTENTION_BEFORE_V114,
            rules = EVEN_RULES_BEFORE_V114,
        )
        val customRule = MatchRule(RuleKind.NAME_CONTAINS, text = "Mine", radio = RadioKind.BLE)
        val editedFrame = oldFrame.copy(rules = listOf(customRule))
        val customEven = oldEven.copy(builtIn = false, name = "Mine")
        val (added, watches) = catalog114Migrate(
            listOf(other, oldFrame, oldEven),
            stock,
            listOf(WatchTarget(id = "watch-frame", fleetId = "fleet-brilliant-frame", label = "Brilliant Frame")),
        )
        assertEquals(stock.getValue("fleet-brilliant-frame").rules, added.single { it.id == "fleet-brilliant-frame" }.rules)
        assertEquals("Brilliant Labs glasses (Frame / Halo)", added.single { it.id == "fleet-brilliant-frame" }.name)
        assertEquals(stock.getValue("fleet-even-g1").rules, added.single { it.id == "fleet-even-g1" }.rules)
        assertEquals("Even Realities G1 / G2", added.single { it.id == "fleet-even-g1" }.name)
        assertEquals("Brilliant Labs glasses (Frame / Halo)", watches.single { it.fleetId == "fleet-brilliant-frame" }.label)
        assertTrue(watches.any { it.id == "watch-fleet-steiner-lrf" && it.fleetId == "fleet-steiner-lrf" })
        assertEquals(1, watches.count { it.fleetId == "fleet-steiner-lrf" })
        assertTrue(watches.any { it.fleetId == "fleet-mentra-live" })
        assertTrue(watches.any { it.fleetId == "fleet-tbs-crossfire" })
        assertFalse(watches.any { it.fleetId == "fleet-rnode" })
        assertFalse(watches.any { it.fleetId == "fleet-hikmicro-optics" })
        assertFalse(watches.any { it.fleetId == "fleet-pulsar-optics" })
        assertFalse(watches.any { it.fleetId == "fleet-steiner-burris-thermal" })
        assertFalse(watches.any { it.fleetId == "fleet-phillips-connect" })
        assertFalse(watches.any { it.fleetId == "fleet-elk-led" })
        assertEquals(1, watches.count { it.fleetId == "fleet-mentra-live" })

        val again = catalog114Migrate(added, stock, watches)
        assertEquals(watches.map { it.fleetId }, again.second.map { it.fleetId })
        assertFalse(catalog114Pending(again.first, stock))

        val (patched, _) = catalog114Migrate(listOf(patchedFrame), stock)
        assertEquals(
            stock.getValue("fleet-brilliant-frame").rules,
            patched.single { it.id == "fleet-brilliant-frame" }.rules,
        )

        val (keptRules, _) = catalog114Migrate(listOf(editedFrame), stock)
        val keptFrame = keptRules.single { it.id == "fleet-brilliant-frame" }
        assertEquals(listOf(customRule), keptFrame.rules)
        assertEquals("Brilliant Labs glasses (Frame / Halo)", keptFrame.name)

        val (keptCustom, _) = catalog114Migrate(listOf(customEven, other), stock)
        assertEquals("Mine", keptCustom.single { it.id == "fleet-even-g1" }.name)
        assertEquals(EVEN_RULES_BEFORE_V114, keptCustom.single { it.id == "fleet-even-g1" }.rules)
    }

    @Test
    fun keepsACustomSteinerLrfAndBookmarksTheStockRowOnce() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val custom = stock.getValue("fleet-steiner-lrf").copy(builtIn = false, name = "Mine", attentionNote = "")
        val other = stock.getValue("fleet-dji")
        val (kept, watches) = catalog114Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-steiner-lrf" }.name)
        assertFalse(kept.single { it.id == "fleet-steiner-lrf" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-steiner-lrf" })
        assertEquals(1, watches.count { it.fleetId == "fleet-steiner-lrf" })
        val (again, againWatches) = catalog114Migrate(kept, stock, watches)
        assertEquals(watches.map { it.fleetId }, againWatches.map { it.fleetId })
        assertEquals("Mine", again.single { it.id == "fleet-steiner-lrf" }.name)
    }
}

class Catalog115MigrationTest {
    @Test
    fun replacesStockPorkchopRulesAndLeavesAnEditedRow() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 115)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-porkchop")
        val old = fresh.copy(rules = PORKCHOP_RULES_BEFORE_V115)
        val appended = PORKCHOP_RULES_BEFORE_V115 + fresh.rules.filter { it !in PORKCHOP_RULES_BEFORE_V115 }
        val patched = old.copy(rules = appended)
        val customRule = MatchRule(RuleKind.NAME_CONTAINS, text = "Soup")
        val edited = old.copy(rules = PORKCHOP_RULES_BEFORE_V115 + customRule)
        val custom = old.copy(builtIn = false, name = "Mine")
        val other = stock.getValue("fleet-dji")

        val updated = catalog115Migrate(listOf(old, other), stock)
        assertEquals(fresh.rules, updated.single { it.id == "fleet-porkchop" }.rules)
        assertEquals(old.notes, updated.single { it.id == "fleet-porkchop" }.notes)
        assertEquals(old.attentionNote, updated.single { it.id == "fleet-porkchop" }.attentionNote)
        assertEquals(listOf("fleet-porkchop", "fleet-dji"), updated.map { it.id })

        val fromPatch = catalog115Migrate(listOf(patched), stock)
        assertEquals(fresh.rules, fromPatch.single().rules)

        val keptEdit = catalog115Migrate(listOf(edited), stock)
        assertEquals(PORKCHOP_RULES_BEFORE_V115 + customRule, keptEdit.single().rules)

        val keptCustom = catalog115Migrate(listOf(custom, other), stock)
        assertEquals("Mine", keptCustom.single { it.id == "fleet-porkchop" }.name)
        assertEquals(PORKCHOP_RULES_BEFORE_V115, keptCustom.single { it.id == "fleet-porkchop" }.rules)
        assertEquals(2, keptCustom.size)

        val already = catalog115Migrate(listOf(fresh), stock)
        assertEquals(fresh.rules, already.single().rules)
        assertFalse(catalog115Pending(already, stock))
        assertTrue(catalog115Pending(listOf(old), stock))
        assertTrue(catalog115Pending(listOf(patched), stock))
        assertFalse(catalog115Pending(listOf(edited), stock))
        assertFalse(catalog115Pending(listOf(custom), stock))
        assertFalse(catalog115Pending(listOf(other), stock))
    }
}

class Catalog116MigrationTest {
    @Test
    fun addsTheFourRowsWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 116)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog116Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V116.size + 1, added.size)
        ADDED_IN_V116.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertNull(row.decode)
            assertFalse(id, id in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        }
        assertEquals(
            (listOf("DJI") + ADDED_IN_V116.map { stock.getValue(it).name }).sortedBy { it.lowercase() },
            added.map { it.name },
        )
        assertEquals(SignatureClass.HOME, added.single { it.id == "fleet-lednetwf" }.kind)
        assertEquals(SignatureClass.VEHICLE, added.single { it.id == "fleet-ez-lynk" }.kind)
        assertEquals(SignatureClass.VEHICLE, added.single { it.id == "fleet-trackunit" }.kind)
        assertEquals(SignatureClass.AUDIO, added.single { it.id == "fleet-oontz" }.kind)

        val again = catalog116Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(ADDED_IN_V116.size, again.count { it.id in ADDED_IN_V116 })

        val custom = stock.getValue("fleet-lednetwf").copy(builtIn = false, name = "Mine")
        val kept = catalog116Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-lednetwf" }.name)
        assertFalse(kept.single { it.id == "fleet-lednetwf" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-lednetwf" })
        assertEquals(ADDED_IN_V116.size, kept.count { it.id in ADDED_IN_V116 })
        val keptAgain = catalog116Migrate(kept, stock)
        assertEquals(kept.map { it.id }, keptAgain.map { it.id })
        assertEquals("Mine", keptAgain.single { it.id == "fleet-lednetwf" }.name)
    }
}

class Catalog117MigrationTest {
    @Test
    fun addsTheThreeRowsWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 117)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog117Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V117.size + 1, added.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        assertFalse("fleet-itag" in watched)
        assertFalse("fleet-viofo" in watched)
        assertTrue("fleet-ufo-drone" in watched)
        ADDED_IN_V117.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertNull(row.decode)
        }
        assertEquals(
            (listOf("DJI") + ADDED_IN_V117.map { stock.getValue(it).name }).sortedBy { it.lowercase() },
            added.map { it.name },
        )
        assertEquals(SignatureClass.FINDER, added.single { it.id == "fleet-itag" }.kind)
        assertEquals(SignatureClass.DRONE, added.single { it.id == "fleet-ufo-drone" }.kind)
        assertEquals(SignatureClass.VEHICLE, added.single { it.id == "fleet-viofo" }.kind)

        val again = catalog117Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(ADDED_IN_V117.size, again.count { it.id in ADDED_IN_V117 })

        val custom = stock.getValue("fleet-itag").copy(builtIn = false, name = "Mine")
        val kept = catalog117Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-itag" }.name)
        assertFalse(kept.single { it.id == "fleet-itag" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-itag" })
        assertEquals(ADDED_IN_V117.size, kept.count { it.id in ADDED_IN_V117 })
        val keptAgain = catalog117Migrate(kept, stock)
        assertEquals(kept.map { it.id }, keptAgain.map { it.id })
        assertEquals("Mine", keptAgain.single { it.id == "fleet-itag" }.name)
    }
}

class Catalog118MigrationTest {
    @Test
    fun copiesSetupNotesOnlyWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 118)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val tuya = stock.getValue("fleet-tuya").copy(notes = TUYA_NOTES_BEFORE_V118)
        val unifi = stock.getValue("fleet-unifi").copy(notes = UNIFI_NOTES_BEFORE_V118)
        val midea = stock.getValue("fleet-midea").copy(notes = MIDEA_NOTES_BEFORE_V118)
        val motive = stock.getValue("fleet-motive").copy(notes = MOTIVE_NOTES_BEFORE_V118)
        val edited = tuya.copy(notes = "My plug note")
        val custom = motive.copy(builtIn = false)
        val updated = catalog118Migrate(listOf(tuya, unifi, midea, motive, edited, custom), stock)
        assertEquals(
            stock.getValue("fleet-tuya").notes,
            updated.single { it.id == "fleet-tuya" && it.notes != "My plug note" }.notes,
        )
        assertEquals(stock.getValue("fleet-unifi").notes, updated.single { it.id == "fleet-unifi" }.notes)
        assertEquals(stock.getValue("fleet-midea").notes, updated.single { it.id == "fleet-midea" }.notes)
        assertEquals(
            stock.getValue("fleet-motive").notes,
            updated.single { it.id == "fleet-motive" && it.builtIn }.notes,
        )
        assertEquals("My plug note", updated.single { it.notes == "My plug note" }.notes)
        assertEquals(MOTIVE_NOTES_BEFORE_V118, updated.single { it.id == "fleet-motive" && !it.builtIn }.notes)
        val again = catalog118Migrate(updated, stock)
        assertEquals(updated.map { it.notes }, again.map { it.notes })
    }

    @Test
    fun addsProductRowsWhenMissingAndLeavesACustomCopy() {
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog118Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V118.size + 1, added.size)
        ADDED_IN_V118.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId })
        }
        val custom = stock.getValue("fleet-kuna").copy(builtIn = false, name = "Mine")
        val kept = catalog118Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-kuna" }.name)
        assertEquals(1, kept.count { it.id == "fleet-kuna" })
        assertEquals(ADDED_IN_V118.size, kept.count { it.id in ADDED_IN_V118 })
    }
}

class Catalog119MigrationTest {
    @Test
    fun copiesNotesOnlyWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 119)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val rows = listOf(
            "fleet-unifi" to UNIFI_NOTES_BEFORE_V119,
            "fleet-samsung-appliance" to SAMSUNG_APPLIANCE_NOTES_BEFORE_V119,
            "fleet-levoit" to LEVOIT_NOTES_BEFORE_V119,
            "fleet-elk-led" to ELK_NOTES_BEFORE_V119,
            "fleet-gli-open" to GLI_NOTES_BEFORE_V119,
            "fleet-iosix" to IOSIX_NOTES_BEFORE_V119,
            "fleet-grundfos" to GRUNDFOS_NOTES_BEFORE_V119,
        ).map { (id, notes) -> stock.getValue(id).copy(notes = notes) }
        val edited = stock.getValue("fleet-levoit").copy(notes = "My purifier note")
        val custom = stock.getValue("fleet-grundfos").copy(builtIn = false, notes = GRUNDFOS_NOTES_BEFORE_V119)
        val govee = stock.getValue("fleet-govee")
        val updated = catalog119Migrate(rows + edited + custom + govee, stock)
        rows.forEach { old ->
            assertEquals(stock.getValue(old.id).notes, updated.single { it.id == old.id && it.builtIn && it.notes != "My purifier note" }.notes)
        }
        assertEquals("My purifier note", updated.single { it.notes == "My purifier note" }.notes)
        assertEquals(GRUNDFOS_NOTES_BEFORE_V119, updated.single { it.id == "fleet-grundfos" && !it.builtIn }.notes)
        assertEquals(govee.notes, updated.single { it.id == "fleet-govee" }.notes)
        val again = catalog119Migrate(updated, stock)
        assertEquals(updated.map { it.notes }, again.map { it.notes })
    }
}

class Catalog120MigrationTest {
    @Test
    fun addsTheEighteenRowsWhenMissingAndLeavesACustomCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 120)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val added = catalog120Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V120.size + 1, added.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V120.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertTrue(id, row.matchAny)
            assertNull(row.decode)
            assertFalse(id, id in watched)
        }
        assertEquals(
            (listOf("DJI") + ADDED_IN_V120.map { stock.getValue(it).name }).sortedBy { it.lowercase() },
            added.map { it.name },
        )
        assertEquals(SignatureClass.LOCK, added.single { it.id == "fleet-eufy-lock" }.kind)
        assertEquals(SignatureClass.OTHER, added.single { it.id == "fleet-oxxo" }.kind)
        assertEquals(SignatureClass.CAMERA, added.single { it.id == "fleet-simplisafe" }.kind)

        val again = catalog120Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(ADDED_IN_V120.size, again.count { it.id in ADDED_IN_V120 })

        val custom = stock.getValue("fleet-oxxo").copy(builtIn = false, name = "Mine")
        val kept = catalog120Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-oxxo" }.name)
        assertFalse(kept.single { it.id == "fleet-oxxo" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-oxxo" })
        assertEquals(ADDED_IN_V120.size, kept.count { it.id in ADDED_IN_V120 })
        val keptAgain = catalog120Migrate(kept, stock)
        assertEquals(kept.map { it.id }, keptAgain.map { it.id })
        assertEquals("Mine", keptAgain.single { it.id == "fleet-oxxo" }.name)
    }
}

class Catalog121MigrationTest {
    @Test
    fun addsTheSixRowsAndCopiesNotesWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 121)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-dji")
        val oldNotes = listOf(
            stock.getValue("fleet-vizio").copy(notes = VIZIO_NOTES_BEFORE_V121),
            stock.getValue("fleet-wyze").copy(notes = WYZE_NOTES_BEFORE_V121),
            stock.getValue("fleet-franklin").copy(notes = FRANKLIN_NOTES_BEFORE_V121),
            stock.getValue("fleet-wq-scooter").copy(
                name = WQ_SCOOTER_NAME_BEFORE_V121,
                notes = WQ_SCOOTER_NOTES_BEFORE_V121,
            ),
            stock.getValue("fleet-fitbit").copy(notes = FITBIT_NOTES_BEFORE_V121),
        )
        val edited = stock.getValue("fleet-wyze").copy(notes = "My camera note")
        val customScooter = stock.getValue("fleet-wq-scooter").copy(
            builtIn = false,
            name = WQ_SCOOTER_NAME_BEFORE_V121,
            notes = WQ_SCOOTER_NOTES_BEFORE_V121,
        )
        val added = catalog121Migrate(listOf(other) + oldNotes + edited + customScooter, stock)
        assertEquals(ADDED_IN_V121.size + 1 + oldNotes.size + 2, added.size)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V121.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        assertEquals(stock.getValue("fleet-vizio").notes, added.single { it.id == "fleet-vizio" }.notes)
        assertEquals(stock.getValue("fleet-franklin").notes, added.single { it.id == "fleet-franklin" }.notes)
        assertEquals(stock.getValue("fleet-fitbit").notes, added.single { it.id == "fleet-fitbit" }.notes)
        assertEquals(stock.getValue("fleet-wq-scooter").notes, added.single { it.id == "fleet-wq-scooter" && it.builtIn }.notes)
        assertEquals("WQ scooter", added.single { it.id == "fleet-wq-scooter" && it.builtIn }.name)
        assertEquals("My camera note", added.single { it.notes == "My camera note" }.notes)
        assertEquals(stock.getValue("fleet-wyze").notes, added.single { it.id == "fleet-wyze" && it.notes != "My camera note" }.notes)
        assertEquals(WQ_SCOOTER_NAME_BEFORE_V121, added.single { it.id == "fleet-wq-scooter" && !it.builtIn }.name)
        assertEquals(WQ_SCOOTER_NOTES_BEFORE_V121, added.single { it.id == "fleet-wq-scooter" && !it.builtIn }.notes)

        val again = catalog121Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes to it.name }, again.map { it.id to it.notes to it.name })

        val custom = stock.getValue("fleet-clickshare").copy(builtIn = false, name = "Mine")
        val kept = catalog121Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-clickshare" }.name)
        assertFalse(kept.single { it.id == "fleet-clickshare" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-clickshare" })
        assertEquals(ADDED_IN_V121.size, kept.count { it.id in ADDED_IN_V121 })
    }
}

class Catalog122MigrationTest {
    @Test
    fun copiesNotesOnlyWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 122)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val rows = listOf(
            "fleet-ibeacon" to IBEACON_NOTES_BEFORE_V122,
            "fleet-levoit" to LEVOIT_NOTES_BEFORE_V122,
            "fleet-epson" to EPSON_NOTES_BEFORE_V122,
            "fleet-verizon" to VERIZON_NOTES_BEFORE_V122,
            "fleet-carplay" to CARPLAY_NOTES_BEFORE_V122,
            "fleet-unifi" to UNIFI_NOTES_BEFORE_V122,
            "fleet-lg-appliance" to LG_APPLIANCE_NOTES_BEFORE_V122,
        ).map { (id, notes) -> stock.getValue(id).copy(notes = notes) }
        val edited = stock.getValue("fleet-levoit").copy(notes = "My purifier note")
        val custom = stock.getValue("fleet-unifi").copy(builtIn = false, notes = UNIFI_NOTES_BEFORE_V122)
        val govee = stock.getValue("fleet-govee")
        val updated = catalog122Migrate(rows + edited + custom + govee, stock)
        rows.forEach { old ->
            val fresh = updated.single { it.id == old.id && it.builtIn && it.notes != "My purifier note" }
            assertEquals(stock.getValue(old.id).notes, fresh.notes)
        }
        assertEquals("My purifier note", updated.single { it.notes == "My purifier note" }.notes)
        assertEquals(UNIFI_NOTES_BEFORE_V122, updated.single { it.id == "fleet-unifi" && !it.builtIn }.notes)
        assertEquals(govee.notes, updated.single { it.id == "fleet-govee" }.notes)
        val again = catalog122Migrate(updated, stock)
        assertEquals(updated.map { it.notes }, again.map { it.notes })
    }
}

class Catalog123MigrationTest {
    @Test
    fun addsTheTwoRowsWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 123)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val added = catalog123Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V123.size + 1, added.size)
        assertEquals(listOf("Concept2", "iFIT", "Keiser"), added.map { it.name })
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V123.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog123Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-concept2").copy(builtIn = false, name = "Mine")
        val kept = catalog123Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-concept2" }.name)
        assertFalse(kept.single { it.id == "fleet-concept2" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-concept2" })
        assertEquals(ADDED_IN_V123.size, kept.count { it.id in ADDED_IN_V123 })
    }
}

class Catalog124MigrationTest {
    @Test
    fun addsTheRowWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 124)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val added = catalog124Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V124.size + 1, added.size)
        assertEquals(listOf("iFIT", "Life Fitness"), added.map { it.name })
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V124.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog124Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-life-fitness").copy(builtIn = false, name = "Mine")
        val kept = catalog124Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-life-fitness" }.name)
        assertFalse(kept.single { it.id == "fleet-life-fitness" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-life-fitness" })
        assertEquals(ADDED_IN_V124.size, kept.count { it.id in ADDED_IN_V124 })
    }
}

class Catalog125MigrationTest {
    @Test
    fun addsRainBirdAndCopiesTheSamsungNoteWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 125)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val tv = stock.getValue("fleet-samsung-tv").copy(notes = SAMSUNG_TV_NOTES_BEFORE_V125)
        val added = catalog125Migrate(listOf(other, tv), stock)
        assertEquals(ADDED_IN_V125.size + 2, added.size)
        assertEquals(listOf("iFIT", "Rain Bird", "Samsung TV"), added.map { it.name })
        val freshTv = added.single { it.id == "fleet-samsung-tv" }
        assertEquals(stock.getValue("fleet-samsung-tv").notes, freshTv.notes)
        assertFalse("old Samsung note", freshTv.notes == SAMSUNG_TV_NOTES_BEFORE_V125)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V125.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog125Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-rain-bird").copy(builtIn = false, name = "Mine")
        val edited = stock.getValue("fleet-samsung-tv").copy(notes = "My TV note")
        val kept = catalog125Migrate(listOf(custom, other, edited), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-rain-bird" }.name)
        assertFalse(kept.single { it.id == "fleet-rain-bird" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-rain-bird" })
        assertEquals("My TV note", kept.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals(ADDED_IN_V125.size, kept.count { it.id in ADDED_IN_V125 })
    }
}

class Catalog126MigrationTest {
    @Test
    fun addsTheRowsAndCopiesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 126)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val tv = stock.getValue("fleet-samsung-tv").copy(notes = SAMSUNG_TV_NOTES_BEFORE_V126)
        val printer = stock.getValue("fleet-epson").copy(notes = EPSON_NOTES_BEFORE_V126)
        val added = catalog126Migrate(listOf(other, tv, printer), stock)
        assertEquals(ADDED_IN_V126.size + 3, added.size)
        assertEquals(
            listOf("Epson", "iFIT", "Rockford Fosgate", "Samsung TV", "Veepeak"),
            added.map { it.name },
        )
        assertEquals(stock.getValue("fleet-samsung-tv").notes, added.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals(stock.getValue("fleet-epson").notes, added.single { it.id == "fleet-epson" }.notes)
        assertFalse(added.single { it.id == "fleet-samsung-tv" }.notes == SAMSUNG_TV_NOTES_BEFORE_V126)
        assertFalse(added.single { it.id == "fleet-epson" }.notes == EPSON_NOTES_BEFORE_V126)
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V126.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog126Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val customHead = stock.getValue("fleet-rockford-fosgate").copy(builtIn = false, name = "Mine")
        val customObd = stock.getValue("fleet-veepeak").copy(builtIn = false, name = "Mine too")
        val editedTv = stock.getValue("fleet-samsung-tv").copy(notes = "My TV note")
        val editedPrinter = stock.getValue("fleet-epson").copy(notes = "My printer note")
        val kept = catalog126Migrate(listOf(customHead, customObd, other, editedTv, editedPrinter), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-rockford-fosgate" }.name)
        assertFalse(kept.single { it.id == "fleet-rockford-fosgate" }.builtIn)
        assertEquals("Mine too", kept.single { it.id == "fleet-veepeak" }.name)
        assertEquals(1, kept.count { it.id == "fleet-rockford-fosgate" })
        assertEquals(1, kept.count { it.id == "fleet-veepeak" })
        assertEquals("My TV note", kept.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals("My printer note", kept.single { it.id == "fleet-epson" }.notes)
        assertEquals(ADDED_IN_V126.size, kept.count { it.id in ADDED_IN_V126 })
    }
}

class Catalog127MigrationTest {
    @Test
    fun addsTheRowsAndCopiesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 127)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val previous = listOf(
            "fleet-ford" to FORD_NOTES_BEFORE_V127,
            "fleet-garmin" to GARMIN_NOTES_BEFORE_V127,
            "fleet-honeywell-home" to HONEYWELL_HOME_NOTES_BEFORE_V127,
            "fleet-motive" to MOTIVE_NOTES_BEFORE_V127,
            "fleet-samsung-appliance" to SAMSUNG_APPLIANCE_NOTES_BEFORE_V127,
            "fleet-calix" to CALIX_NOTES_BEFORE_V127,
            "fleet-dexcom" to DEXCOM_NOTES_BEFORE_V127,
            "fleet-lg-appliance" to LG_APPLIANCE_NOTES_BEFORE_V127,
            "fleet-victron" to VICTRON_NOTES_BEFORE_V127,
        ).map { (id, notes) -> stock.getValue(id).copy(notes = notes) }
        val added = catalog127Migrate(listOf(other) + previous, stock)
        assertEquals(ADDED_IN_V127.size + 1 + previous.size, added.size)
        assertEquals(added.map { it.name.lowercase() }, added.map { it.name.lowercase() }.sorted())
        previous.forEach { old ->
            assertEquals(stock.getValue(old.id).notes, added.single { it.id == old.id }.notes)
            assertFalse(added.single { it.id == old.id }.notes == old.notes)
        }
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V127.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog127Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-komatsu").copy(builtIn = false, name = "Mine")
        val editedDex = stock.getValue("fleet-dexcom").copy(notes = "My note")
        val editedLg = stock.getValue("fleet-lg-appliance").copy(notes = "My LG")
        val kept = catalog127Migrate(listOf(custom, other, editedDex, editedLg), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-komatsu" }.name)
        assertFalse(kept.single { it.id == "fleet-komatsu" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-komatsu" })
        assertEquals("My note", kept.single { it.id == "fleet-dexcom" }.notes)
        assertEquals("My LG", kept.single { it.id == "fleet-lg-appliance" }.notes)
        assertEquals(ADDED_IN_V127.size, kept.count { it.id in ADDED_IN_V127 })
        assertEquals(ADDED_IN_V127.size + 3, kept.size)
    }
}

class Catalog128MigrationTest {
    @Test
    fun addsTheRowsAndCopiesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 128)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val previous = listOf(
            "fleet-samsung-tv" to SAMSUNG_TV_NOTES_BEFORE_V128,
            "fleet-skullcandy" to SKULLCANDY_NOTES_BEFORE_V128,
            "fleet-inseego" to INSEEGO_NOTES_BEFORE_V128,
        ).map { (id, notes) -> stock.getValue(id).copy(notes = notes) }
        val added = catalog128Migrate(listOf(other) + previous, stock)
        assertEquals(ADDED_IN_V128.size + 1 + previous.size, added.size)
        assertEquals(
            listOf(
                "Canon",
                "Guardian",
                "iFIT",
                "Inseego",
                "Mini-Atmosphere",
                "Samsung TV",
                "Skullcandy",
                "Square",
                "Uber Beacon",
            ),
            added.map { it.name },
        )
        previous.forEach { old ->
            assertEquals(stock.getValue(old.id).notes, added.single { it.id == old.id }.notes)
            assertFalse(added.single { it.id == old.id }.notes == old.notes)
        }
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V128.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog128Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-canon").copy(builtIn = false, name = "Mine")
        val editedTv = stock.getValue("fleet-samsung-tv").copy(notes = "My TV note")
        val editedBuds = stock.getValue("fleet-skullcandy").copy(notes = "My buds")
        val editedHotspot = stock.getValue("fleet-inseego").copy(notes = "My hotspot")
        val kept = catalog128Migrate(listOf(custom, other, editedTv, editedBuds, editedHotspot), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-canon" }.name)
        assertFalse(kept.single { it.id == "fleet-canon" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-canon" })
        assertEquals("My TV note", kept.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals("My buds", kept.single { it.id == "fleet-skullcandy" }.notes)
        assertEquals("My hotspot", kept.single { it.id == "fleet-inseego" }.notes)
        assertEquals(ADDED_IN_V128.size, kept.count { it.id in ADDED_IN_V128 })
        assertEquals(ADDED_IN_V128.size + 4, kept.size)
    }
}

class Catalog129MigrationTest {
    @Test
    fun addsTheRowsWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 129)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val added = catalog129Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V129.size + 1, added.size)
        assertEquals(
            listOf("Amcrest", "CloudEdge", "FosBaby", "iFIT", "Kasa Cam", "YCC365 Plus"),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V129.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        val again = catalog129Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-amcrest").copy(builtIn = false, name = "Mine")
        val kept = catalog129Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-amcrest" }.name)
        assertFalse(kept.single { it.id == "fleet-amcrest" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-amcrest" })
        assertEquals(ADDED_IN_V129.size, kept.count { it.id in ADDED_IN_V129 })
        assertEquals(ADDED_IN_V129.size + 1, kept.size)
    }
}

class Catalog130MigrationTest {
    @Test
    fun addsVigiAndRefreshesHikvisionCopy() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 130)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-ifit")
        val hik = stock.getValue("fleet-hikvision").copy(
            notes = HIKVISION_NOTES_BEFORE_V130,
            attentionNote = HIKVISION_ATTENTION_BEFORE_V130,
            rules = stock.getValue("fleet-hikvision").rules.filter { it.text != "HAP_*" },
        )
        val (added, watches) = catalog130Migrate(listOf(hik, other), stock)
        assertEquals(ADDED_IN_V130.size + 2, added.size)
        assertEquals(listOf("Hikvision", "iFIT", "VIGI"), added.map { it.name })
        val fresh = added.single { it.id == "fleet-hikvision" }
        assertEquals(stock.getValue("fleet-hikvision").notes, fresh.notes)
        assertEquals(stock.getValue("fleet-hikvision").attentionNote, fresh.attentionNote)
        assertEquals(hik.rules, fresh.rules)
        val vigi = added.single { it.id == "fleet-vigi" }
        assertEquals(stock.getValue("fleet-vigi").rules, vigi.rules)
        assertTrue(vigi.builtIn)
        assertTrue(vigi.attentionNote.isNotBlank())
        assertEquals(listOf("watch-fleet-vigi"), watches.map { it.id })
        assertEquals("VIGI", watches.single().label)

        val (again, againWatches) = catalog130Migrate(added, stock, watches)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })
        assertEquals(watches, againWatches)

        val custom = stock.getValue("fleet-vigi").copy(builtIn = false, name = "Mine")
        val edited = hik.copy(notes = "My camera", attentionNote = "My note")
        val (kept, keptWatches) = catalog130Migrate(listOf(custom, other, edited), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-vigi" }.name)
        assertFalse(kept.single { it.id == "fleet-vigi" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-vigi" })
        assertEquals("My camera", kept.single { it.id == "fleet-hikvision" }.notes)
        assertEquals("My note", kept.single { it.id == "fleet-hikvision" }.attentionNote)
        assertTrue(keptWatches.isEmpty())
    }
}

class Catalog131MigrationTest {
    @Test
    fun addsYamahaCcuWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 131)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-yamaha-av")
        val added = catalog131Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V131.size + 1, added.size)
        assertEquals(listOf("Yamaha AV", "Yamaha CCU"), added.map { it.name })
        val row = added.single { it.id == "fleet-yamaha-ccu" }
        assertEquals(stock.getValue("fleet-yamaha-ccu").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.attentionNote.isBlank())

        val again = catalog131Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-yamaha-ccu").copy(builtIn = false, name = "Mine")
        val kept = catalog131Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-yamaha-ccu" }.name)
        assertFalse(kept.single { it.id == "fleet-yamaha-ccu" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-yamaha-ccu" })
        assertEquals(ADDED_IN_V131.size, kept.count { it.id in ADDED_IN_V131 })
        assertEquals(ADDED_IN_V131.size + 1, kept.size)
    }
}

class Catalog132MigrationTest {
    @Test
    fun addsContixoF22WhenMissingAndBookmarksItOnce() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 132)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-crazyflie")
        val (added, watches) = catalog132Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V132.size + 1, added.size)
        assertEquals(listOf("Contixo F22", "Crazyflie"), added.map { it.name })
        val row = added.single { it.id == "fleet-contixo-f22" }
        assertEquals(stock.getValue("fleet-contixo-f22").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.DRONE, row.kind)
        assertEquals(listOf("watch-fleet-contixo-f22"), watches.map { it.id })
        assertEquals("Contixo F22", watches.single().label)

        val (again, againWatches) = catalog132Migrate(added, stock, watches)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(watches, againWatches)

        val (_, dropped) = catalog132Migrate(added, stock, emptyList())
        assertTrue(dropped.isEmpty())

        val custom = stock.getValue("fleet-contixo-f22").copy(builtIn = false, name = "Mine")
        val (kept, keptWatches) = catalog132Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-contixo-f22" }.name)
        assertFalse(kept.single { it.id == "fleet-contixo-f22" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-contixo-f22" })
        assertEquals(ADDED_IN_V132.size, kept.count { it.id in ADDED_IN_V132 })
        assertEquals(ADDED_IN_V132.size + 1, kept.size)
        assertTrue(keptWatches.isEmpty())
    }
}

class Catalog133MigrationTest {
    @Test
    fun copiesLinksysNoteOnlyWhileItIsTheOldSentence() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 133)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-linksys")
        val saved = fresh.copy(notes = LINKSYS_NOTES_BEFORE_V133, rules = fresh.rules.dropLast(3))
        val other = stock.getValue("fleet-eero")
        val updated = catalog133Migrate(listOf(saved, other), stock)
        assertEquals(fresh.notes, updated.single { it.id == "fleet-linksys" }.notes)
        assertEquals(saved.rules, updated.single { it.id == "fleet-linksys" }.rules)
        assertEquals(other, updated.single { it.id == "fleet-eero" })

        val again = catalog133Migrate(updated, stock)
        assertEquals(fresh.notes, again.single { it.id == "fleet-linksys" }.notes)

        val edited = fresh.copy(notes = "My note")
        val kept = catalog133Migrate(listOf(edited), stock)
        assertEquals("My note", kept.single().notes)

        val custom = fresh.copy(builtIn = false, notes = LINKSYS_NOTES_BEFORE_V133)
        val left = catalog133Migrate(listOf(custom), stock)
        assertEquals(LINKSYS_NOTES_BEFORE_V133, left.single().notes)
        assertFalse(left.single().builtIn)
    }
}

class Catalog134MigrationTest {
    @Test
    fun addsStarkeyWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 134)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-gn-hearing")
        val added = catalog134Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V134.size + 1, added.size)
        assertEquals(listOf("GN Hearing", "Starkey"), added.map { it.name })
        val row = added.single { it.id == "fleet-starkey" }
        assertEquals(stock.getValue("fleet-starkey").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.HEALTH, row.kind)

        val again = catalog134Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-starkey").copy(builtIn = false, name = "Mine")
        val kept = catalog134Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-starkey" }.name)
        assertFalse(kept.single { it.id == "fleet-starkey" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-starkey" })
        assertEquals(ADDED_IN_V134.size, kept.count { it.id in ADDED_IN_V134 })
        assertEquals(ADDED_IN_V134.size + 1, kept.size)
    }
}

class Catalog135MigrationTest {
    @Test
    fun addsHearingAidWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 135)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-gn-hearing")
        val added = catalog135Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V135.size + 1, added.size)
        assertEquals(listOf("GN Hearing", "Hearing aid"), added.map { it.name })
        val row = added.single { it.id == "fleet-hearing-aid" }
        assertEquals(stock.getValue("fleet-hearing-aid").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.HEALTH, row.kind)

        val again = catalog135Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-hearing-aid").copy(builtIn = false, name = "Mine")
        val kept = catalog135Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-hearing-aid" }.name)
        assertFalse(kept.single { it.id == "fleet-hearing-aid" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-hearing-aid" })
        assertEquals(ADDED_IN_V135.size, kept.count { it.id in ADDED_IN_V135 })
        assertEquals(ADDED_IN_V135.size + 1, kept.size)
    }
}

class Catalog136MigrationTest {
    @Test
    fun shortensTheFindMyNameWhenItIsStillTheStockName() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 136)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-airtag")
        assertEquals("AirTag / Find My", fresh.name)
        val old = fresh.copy(name = AIRTAG_NAME_BEFORE_V136)
        val other = stock.getValue("fleet-tile")
        val bookmark = WatchTarget(
            id = "w-air",
            fleetId = "fleet-airtag",
            label = AIRTAG_NAME_BEFORE_V136,
        )
        val keptLabel = WatchTarget(id = "w-mine", fleetId = "fleet-airtag", label = "My tag")
        val (renamed, watch) = catalog136Migrate(listOf(old, other), stock, listOf(bookmark, keptLabel))
        assertEquals("AirTag / Find My", renamed.single { it.id == "fleet-airtag" }.name)
        assertEquals(other.name, renamed.single { it.id == "fleet-tile" }.name)
        assertEquals("AirTag / Find My", watch.single { it.id == "w-air" }.label)
        assertEquals("My tag", watch.single { it.id == "w-mine" }.label)

        val edited = fresh.copy(name = "Edited")
        val stays = catalog136Migrate(listOf(edited), stock, emptyList()).first
        assertEquals("Edited", stays.single().name)

        val custom = fresh.copy(builtIn = false, name = AIRTAG_NAME_BEFORE_V136)
        val left = catalog136Migrate(listOf(custom), stock, emptyList()).first
        assertEquals(AIRTAG_NAME_BEFORE_V136, left.single().name)
        assertFalse(left.single().builtIn)

        val again = catalog136Migrate(renamed, stock, watch)
        assertEquals(renamed.map { it.name }, again.first.map { it.name })
        assertEquals(watch.map { it.label }, again.second.map { it.label })
    }
}

class Catalog137MigrationTest {
    @Test
    fun addsPhonakWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 137)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-gn-hearing")
        val added = catalog137Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V137.size + 1, added.size)
        assertEquals(listOf("GN Hearing", "Phonak"), added.map { it.name })
        val row = added.single { it.id == "fleet-phonak" }
        assertEquals(stock.getValue("fleet-phonak").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.HEALTH, row.kind)

        val again = catalog137Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-phonak").copy(builtIn = false, name = "Mine")
        val kept = catalog137Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-phonak" }.name)
        assertFalse(kept.single { it.id == "fleet-phonak" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-phonak" })
        assertEquals(ADDED_IN_V137.size, kept.count { it.id in ADDED_IN_V137 })
        assertEquals(ADDED_IN_V137.size + 1, kept.size)
    }
}

class Catalog138MigrationTest {
    @Test
    fun addsMaxtrackWhenMissingAndBookmarksItOnce() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 138)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val (added, watches) = catalog138Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V138.size + 1, added.size)
        assertEquals(listOf("Maxtrack MXT-144", "Mazda"), added.map { it.name })
        val row = added.single { it.id == "fleet-mxt144" }
        assertEquals(stock.getValue("fleet-mxt144").rules, row.rules)
        assertTrue(row.builtIn)
        assertFalse(row.matchAny)
        assertTrue(row.attentionNote.isNotBlank())
        assertEquals(SignatureClass.VEHICLE, row.kind)
        assertEquals(listOf("watch-fleet-mxt144"), watches.map { it.id })
        assertEquals("Maxtrack MXT-144", watches.single().label)

        val (again, againWatches) = catalog138Migrate(added, stock, watches)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(watches, againWatches)

        val (_, dropped) = catalog138Migrate(added, stock, emptyList())
        assertTrue(dropped.isEmpty())

        val custom = stock.getValue("fleet-mxt144").copy(builtIn = false, name = "Mine")
        val (kept, keptWatches) = catalog138Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-mxt144" }.name)
        assertFalse(kept.single { it.id == "fleet-mxt144" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-mxt144" })
        assertEquals(ADDED_IN_V138.size, kept.count { it.id in ADDED_IN_V138 })
        assertEquals(ADDED_IN_V138.size + 1, kept.size)
        assertTrue(keptWatches.isEmpty())
    }
}

class Catalog139MigrationTest {
    @Test
    fun replacesShortMeshtasticUuidAndLeavesAnEdit() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 139)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-meshtastic")
        val oldRules = fresh.rules.map { rule ->
            if (rule.kind == RuleKind.SERVICE_UUID) rule.copy(text = "6ba1b218") else rule
        }
        val stored = fresh.copy(rules = oldRules, notes = MESHTASTIC_NOTES_BEFORE_V139)
        val patched = stored.copy(rules = oldRules + fresh.rules.filter { it !in oldRules })
        val migrated = catalog139Migrate(listOf(stored, patched), stock)
        assertEquals(fresh.rules, migrated[0].rules)
        assertEquals(fresh.notes, migrated[0].notes)
        assertEquals(fresh.rules, migrated[1].rules)
        assertFalse(migrated[0].rules.any { it.text == "6ba1b218" })

        val again = catalog139Migrate(migrated, stock)
        assertEquals(fresh.rules, again[0].rules)
        assertEquals(fresh.notes, again[0].notes)

        val custom = fresh.copy(builtIn = false, name = "Mine", rules = oldRules)
        val kept = catalog139Migrate(listOf(custom), stock).single()
        assertEquals("Mine", kept.name)
        assertEquals(oldRules, kept.rules)
        assertFalse(kept.builtIn)

        val edited = stored.copy(rules = oldRules + MatchRule(RuleKind.NAME_CONTAINS, text = "Mine"))
        val left = catalog139Migrate(listOf(edited), stock).single()
        assertTrue(left.rules.any { it.text == "6ba1b218" })
        assertEquals(fresh.notes, left.notes)
    }
}

class Catalog140MigrationTest {
    @Test
    fun addsRound5RowsAndRefreshesNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 140)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val estimote = stock.getValue("fleet-estimote").copy(notes = NOTES_BEFORE_V140.getValue("fleet-estimote"))
        val added = catalog140Migrate(listOf(other, estimote), stock)
        assertEquals(ADDED_IN_V140.size + 2, added.size)
        assertEquals(
            listOf(
                "Estimote",
                "Gentex",
                "Johnson Controls",
                "MartinLogan",
                "Mazda",
                "Monster",
                "Polara",
                "Segway-Ninebot",
                "Tribit",
            ),
            added.map { it.name },
        )
        assertEquals(stock.getValue("fleet-estimote").notes, added.single { it.id == "fleet-estimote" }.notes)
        ADDED_IN_V140.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(row.builtIn)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
        }

        val again = catalog140Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(added.map { it.notes }, again.map { it.notes })

        val custom = stock.getValue("fleet-polara").copy(builtIn = false, name = "Mine")
        val kept = catalog140Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-polara" }.name)
        assertFalse(kept.single { it.id == "fleet-polara" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-polara" })

        val edited = estimote.copy(notes = "Mine")
        val left = catalog140Migrate(listOf(edited), stock).single { it.id == "fleet-estimote" }
        assertEquals("Mine", left.notes)
    }
}

class Catalog141MigrationTest {
    @Test
    fun addsPacificTrackWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 141)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val tpms = stock.getValue("fleet-pacific-tpms")
        val added = catalog141Migrate(listOf(other, tpms), stock)
        assertEquals(ADDED_IN_V141.size + 2, added.size)
        assertEquals(listOf("Mazda", "Pacific TPMS", "Pacific Track"), added.map { it.name })
        val row = added.single { it.id == "fleet-pacific-track" }
        assertEquals(stock.getValue("fleet-pacific-track").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.VEHICLE, row.kind)

        val again = catalog141Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val off = AppSettings(alertVoiceWifiName = false, alertVoiceWifiHidden = false)
        val turnedOn = catalog141Settings(off)
        assertTrue(turnedOn.alertVoiceWifiName)
        assertTrue(turnedOn.alertVoiceWifiHidden)
        val oneOff = catalog141Settings(AppSettings(alertVoiceWifiHidden = false))
        assertTrue(oneOff.alertVoiceWifiName)
        assertTrue(oneOff.alertVoiceWifiHidden)
        val stayed = catalog141Settings(turnedOn)
        assertTrue(stayed.alertVoiceWifiName)
        assertTrue(stayed.alertVoiceWifiHidden)

        val custom = stock.getValue("fleet-pacific-track").copy(builtIn = false, name = "Mine")
        val kept = catalog141Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-pacific-track" }.name)
        assertFalse(kept.single { it.id == "fleet-pacific-track" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-pacific-track" })
    }
}

class Catalog142MigrationTest {
    @Test
    fun copiesTheEpsonNoteWhileItIsThePreviousSentence() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 142)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-epson")
        val previous = fresh.copy(notes = EPSON_NOTES_BEFORE_V142)
        val updated = catalog142Migrate(listOf(previous), stock).single()
        assertEquals(fresh.notes, updated.notes)
        assertTrue(updated.notes.contains("L3250 Series"))

        val again = catalog142Migrate(listOf(updated), stock).single()
        assertEquals(fresh.notes, again.notes)

        val edited = catalog142Migrate(listOf(previous.copy(notes = "Mine")), stock).single()
        assertEquals("Mine", edited.notes)

        val custom = catalog142Migrate(listOf(previous.copy(builtIn = false)), stock).single()
        assertEquals(EPSON_NOTES_BEFORE_V142, custom.notes)
        assertFalse(custom.builtIn)
    }
}

class Catalog143MigrationTest {
    @Test
    fun addsTheFiveRowsAndCopiesJLabAndSonyNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 143)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog143Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V143.size + 1, added.size)
        assertEquals(
            listOf("BlueDriver", "Furbo", "Marshall", "Mazda", "MOCREO", "Oral-B"),
            added.map { it.name },
        )
        ADDED_IN_V143.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(row.builtIn)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
        }

        val again = catalog143Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(added.map { it.notes }, again.map { it.notes })

        val custom = stock.getValue("fleet-marshall").copy(builtIn = false, name = "Mine")
        val kept = catalog143Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-marshall" }.name)
        assertFalse(kept.single { it.id == "fleet-marshall" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-marshall" })

        val jlab = stock.getValue("fleet-jlab").copy(notes = JLAB_NOTES_BEFORE_V143)
        val sony = stock.getValue("fleet-sony").copy(notes = SONY_NOTES_BEFORE_V143)
        val updated = catalog143Migrate(listOf(jlab, sony), stock)
        assertEquals(stock.getValue("fleet-jlab").notes, updated.single { it.id == "fleet-jlab" }.notes)
        assertEquals(stock.getValue("fleet-sony").notes, updated.single { it.id == "fleet-sony" }.notes)

        val stable = catalog143Migrate(updated, stock)
        assertEquals(updated.map { it.id }, stable.map { it.id })
        assertEquals(updated.map { it.notes }, stable.map { it.notes })

        val edited = catalog143Migrate(
            listOf(jlab.copy(notes = "Mine"), sony.copy(notes = "Mine")),
            stock,
        )
        assertEquals("Mine", edited.single { it.id == "fleet-jlab" }.notes)
        assertEquals("Mine", edited.single { it.id == "fleet-sony" }.notes)

        val customNotes = catalog143Migrate(
            listOf(jlab.copy(builtIn = false), sony.copy(builtIn = false)),
            stock,
        )
        assertEquals(JLAB_NOTES_BEFORE_V143, customNotes.single { it.id == "fleet-jlab" }.notes)
        assertEquals(SONY_NOTES_BEFORE_V143, customNotes.single { it.id == "fleet-sony" }.notes)
        assertFalse(customNotes.single { it.id == "fleet-jlab" }.builtIn)
        assertFalse(customNotes.single { it.id == "fleet-sony" }.builtIn)
    }
}

class Catalog144MigrationTest {
    @Test
    fun addsTheThreeRowsAndCorrectsTheOldRules() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 144)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog144Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V144.size + 1, added.size)
        assertEquals(
            listOf("Huami band or watch", "Mazda", "Movesense", "Windows PC"),
            added.map { it.name },
        )
        ADDED_IN_V144.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(row.builtIn)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
        }
        val again = catalog144Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-windows-pc").copy(builtIn = false, name = "Mine")
        val kept = catalog144Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-windows-pc" }.name)
        assertFalse(kept.single { it.id == "fleet-windows-pc" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-windows-pc" })

        val tv = stock.getValue("fleet-samsung-tv").copy(notes = SAMSUNG_TV_NOTES_BEFORE_V144)
        val amazon = stock.getValue("fleet-amazon").copy(notes = AMAZON_NOTES_BEFORE_V144)
        val noted = catalog144Migrate(listOf(tv, amazon), stock)
        assertEquals(stock.getValue("fleet-samsung-tv").notes, noted.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals(stock.getValue("fleet-amazon").notes, noted.single { it.id == "fleet-amazon" }.notes)
        val edited = catalog144Migrate(
            listOf(tv.copy(notes = "Mine"), amazon.copy(notes = "Mine")),
            stock,
        )
        assertEquals("Mine", edited.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals("Mine", edited.single { it.id == "fleet-amazon" }.notes)
        val customNotes = catalog144Migrate(
            listOf(tv.copy(builtIn = false), amazon.copy(builtIn = false)),
            stock,
        )
        assertEquals(SAMSUNG_TV_NOTES_BEFORE_V144, customNotes.single { it.id == "fleet-samsung-tv" }.notes)
        assertEquals(AMAZON_NOTES_BEFORE_V144, customNotes.single { it.id == "fleet-amazon" }.notes)

        val tile = stock.getValue("fleet-tile").copy(rules = TILE_RULES_BEFORE_V144)
        val sidewalk = stock.getValue("fleet-sidewalk").copy(rules = SIDEWALK_RULES_BEFORE_V144)
        val corrected = catalog144Migrate(listOf(tile, sidewalk), stock)
        assertEquals(stock.getValue("fleet-tile").rules, corrected.single { it.id == "fleet-tile" }.rules)
        assertEquals(stock.getValue("fleet-sidewalk").rules, corrected.single { it.id == "fleet-sidewalk" }.rules)
        val appended = sidewalk.copy(
            rules = SIDEWALK_RULES_BEFORE_V144 +
                stock.getValue("fleet-sidewalk").rules.filter { it !in SIDEWALK_RULES_BEFORE_V144 },
        )
        val fromAppend = catalog144Migrate(listOf(appended), stock).single { it.id == "fleet-sidewalk" }
        assertEquals(stock.getValue("fleet-sidewalk").rules, fromAppend.rules)
        val editedTile = tile.copy(rules = TILE_RULES_BEFORE_V144 + listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "Mine")))
        assertEquals(
            editedTile.rules,
            catalog144Migrate(listOf(editedTile), stock).single { it.id == "fleet-tile" }.rules,
        )
        val customTile = tile.copy(builtIn = false)
        assertEquals(
            TILE_RULES_BEFORE_V144,
            catalog144Migrate(listOf(customTile), stock).single { it.id == "fleet-tile" }.rules,
        )
        val stable = catalog144Migrate(corrected, stock)
        assertEquals(corrected.map { it.rules }, stable.map { it.rules })
    }
}

class Catalog145MigrationTest {
    @Test
    fun addsTheSixRowsAndCorrectsJLabAndScentAir() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 145)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog145Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V145.size + 1, added.size)
        assertEquals(
            listOf(
                "Airthings",
                "Aranet",
                "Hi-Link LD2410 radar",
                "Mazda",
                "Shelly BLU",
                "SwitchBot",
                "Teltonika EYE",
            ),
            added.map { it.name },
        )
        ADDED_IN_V145.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(row.builtIn)
            assertTrue(row.matchAny)
            assertTrue(row.attentionNote.isBlank())
        }
        val again = catalog145Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-switchbot").copy(builtIn = false, name = "Mine")
        val kept = catalog145Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-switchbot" }.name)
        assertFalse(kept.single { it.id == "fleet-switchbot" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-switchbot" })

        val jlabOld = stock.getValue("fleet-jlab").copy(
            rules = JLAB_RULES_BEFORE_V145,
            notes = JLAB_NOTES_BEFORE_V145,
        )
        val corrected = catalog145Migrate(listOf(jlabOld), stock).single { it.id == "fleet-jlab" }
        assertEquals(stock.getValue("fleet-jlab").rules, corrected.rules)
        assertEquals(stock.getValue("fleet-jlab").notes, corrected.notes)
        val appended = jlabOld.copy(
            rules = JLAB_RULES_BEFORE_V145 +
                stock.getValue("fleet-jlab").rules.filter { it !in JLAB_RULES_BEFORE_V145 },
        )
        val fromAppend = catalog145Migrate(listOf(appended), stock).single { it.id == "fleet-jlab" }
        assertEquals(stock.getValue("fleet-jlab").rules, fromAppend.rules)
        val already = stock.getValue("fleet-jlab")
        val stable = catalog145Migrate(listOf(already), stock).single { it.id == "fleet-jlab" }
        assertEquals(already.rules, stable.rules)
        assertEquals(already.notes, stable.notes)
        val editedRules = jlabOld.copy(
            rules = JLAB_RULES_BEFORE_V145 + listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "Mine")),
        )
        assertEquals(
            editedRules.rules,
            catalog145Migrate(listOf(editedRules), stock).single { it.id == "fleet-jlab" }.rules,
        )
        val editedNote = jlabOld.copy(notes = "Mine")
        assertEquals(
            "Mine",
            catalog145Migrate(listOf(editedNote), stock).single { it.id == "fleet-jlab" }.notes,
        )
        val customJlab = jlabOld.copy(builtIn = false)
        val keptJlab = catalog145Migrate(listOf(customJlab), stock).single { it.id == "fleet-jlab" }
        assertEquals(JLAB_RULES_BEFORE_V145, keptJlab.rules)
        assertEquals(JLAB_NOTES_BEFORE_V145, keptJlab.notes)
        assertFalse(keptJlab.builtIn)

        val scent = Fleet(
            id = "fleet-scentair",
            name = "ScentAir",
            builtIn = true,
            matchAny = true,
            kind = SignatureClass.HOME,
            notes = "ScentAir diffuser. The company id is ScentAir's. The generic alert service is not the rule.",
            rules = SCENTAIR_RULES_BEFORE_V145,
        )
        assertTrue(catalog145Migrate(listOf(scent), stock).none { it.id == "fleet-scentair" })
        val scentExtra = scent.copy(
            rules = SCENTAIR_RULES_BEFORE_V145 + listOf(MatchRule(RuleKind.NAME_CONTAINS, text = "Mine")),
        )
        assertEquals(
            scentExtra.rules,
            catalog145Migrate(listOf(scentExtra), stock).single { it.id == "fleet-scentair" }.rules,
        )
        val scentCustom = scent.copy(builtIn = false, name = "Mine")
        val keptScent = catalog145Migrate(listOf(scentCustom), stock).single { it.id == "fleet-scentair" }
        assertEquals("Mine", keptScent.name)
        assertFalse(keptScent.builtIn)
        assertEquals(SCENTAIR_RULES_BEFORE_V145, keptScent.rules)
    }
}

class Catalog146MigrationTest {
    @Test
    fun addsAllianceBtWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 146)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog146Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V146.size + 1, added.size)
        assertEquals(listOf("Alliance bt", "Mazda"), added.map { it.name })
        val row = added.single { it.id == "fleet-alliance-bt" }
        assertEquals(stock.getValue("fleet-alliance-bt").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.HOME, row.kind)
        val again = catalog146Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-alliance-bt").copy(builtIn = false, name = "Mine")
        val kept = catalog146Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-alliance-bt" }.name)
        assertFalse(kept.single { it.id == "fleet-alliance-bt" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-alliance-bt" })
    }
}

class Catalog147MigrationTest {
    @Test
    fun addsSonnet3WhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 147)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog147Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V147.size + 1, added.size)
        assertEquals(listOf("Mazda", "SONNET 3"), added.map { it.name })
        val row = added.single { it.id == "fleet-sonnet-3" }
        assertEquals(stock.getValue("fleet-sonnet-3").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.HEALTH, row.kind)
        val again = catalog147Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-sonnet-3").copy(builtIn = false, name = "Mine")
        val kept = catalog147Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-sonnet-3" }.name)
        assertFalse(kept.single { it.id == "fleet-sonnet-3" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-sonnet-3" })
    }
}

class Catalog148MigrationTest {
    @Test
    fun addsEightRowsWhenMissing() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 148)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog148Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V148.size + 1, added.size)
        assertEquals(
            listOf(
                "BLE scale",
                "Chef iQ",
                "ELA Innovation",
                "Hörmann",
                "Mazda",
                "MikroTik BLE tag",
                "Qingping",
                "Sensirion",
                "Tilt hydrometer",
            ),
            added.map { it.name },
        )
        val row = added.single { it.id == "fleet-qingping" }
        assertEquals(stock.getValue("fleet-qingping").rules, row.rules)
        assertTrue(row.builtIn)
        assertTrue(row.matchAny)
        assertTrue(row.attentionNote.isBlank())
        assertEquals(SignatureClass.HOME, row.kind)
        val again = catalog148Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-hormann").copy(builtIn = false, name = "Mine")
        val kept = catalog148Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-hormann" }.name)
        assertFalse(kept.single { it.id == "fleet-hormann" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-hormann" })
        assertEquals(ADDED_IN_V148.size, kept.count { it.id in ADDED_IN_V148 })
    }
}

class Catalog149MigrationTest {
    @Test
    fun addsSevenRowsAndRefreshesGoproAndKontakt() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 149)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val gopro = stock.getValue("fleet-gopro")
        val oldGopro = gopro.copy(
            rules = GOPRO_RULES_BEFORE_V149,
            notes = GOPRO_NOTES_BEFORE_V149,
            decode = gopro.decode!!.copy(companyId = 0xF202),
        )
        val kontakt = stock.getValue("fleet-kontakt")
        val oldKontakt = kontakt.copy(
            rules = KONTAKT_RULES_BEFORE_V149,
            notes = KONTAKT_NOTES_BEFORE_V149,
        )
        val other = stock.getValue("fleet-mazda")
        val added = catalog149Migrate(listOf(oldGopro, oldKontakt, other), stock)
        assertEquals(ADDED_IN_V149.size + 3, added.size)
        assertEquals(
            listOf(
                "Canon printer",
                "Feniex 4200",
                "GoPro",
                "Hubble",
                "Kontakt.io",
                "Mazda",
                "Pebble",
                "Sesame",
                "Vgate iCar",
                "Zwift controller",
            ),
            added.map { it.name },
        )
        val refreshedGopro = added.single { it.id == "fleet-gopro" }
        assertEquals(0x02F2, refreshedGopro.decode?.companyId)
        assertEquals(gopro.rules, refreshedGopro.rules)
        assertEquals(gopro.notes, refreshedGopro.notes)
        val refreshedKontakt = added.single { it.id == "fleet-kontakt" }
        assertEquals(kontakt.rules, refreshedKontakt.rules)
        assertEquals(kontakt.notes, refreshedKontakt.notes)
        assertTrue(added.single { it.id == "fleet-pebble" }.attentionNote.isBlank())
        val again = catalog149Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-pebble").copy(builtIn = false, name = "Mine")
        val kept = catalog149Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-pebble" }.name)
        assertFalse(kept.single { it.id == "fleet-pebble" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-pebble" })

        val customGopro = oldGopro.copy(builtIn = false, name = "Mine")
        val keptGopro = catalog149Migrate(listOf(customGopro), stock).single { it.id == "fleet-gopro" }
        assertEquals("Mine", keptGopro.name)
        assertEquals(0xF202, keptGopro.decode?.companyId)
        assertEquals(GOPRO_RULES_BEFORE_V149, keptGopro.rules)

        val editedNote = oldGopro.copy(notes = "My camera")
        val noteKept = catalog149Migrate(listOf(editedNote), stock).single { it.id == "fleet-gopro" }
        assertEquals("My camera", noteKept.notes)
        assertEquals(0x02F2, noteKept.decode?.companyId)
        assertEquals(gopro.rules, noteKept.rules)

        val editedRules = oldGopro.copy(
            rules = GOPRO_RULES_BEFORE_V149 + MatchRule(RuleKind.NAME_CONTAINS, text = "Hero"),
        )
        val rulesKept = catalog149Migrate(listOf(editedRules), stock).single { it.id == "fleet-gopro" }
        assertEquals(editedRules.rules, rulesKept.rules)
        assertEquals(0x02F2, rulesKept.decode?.companyId)

        val editedKontakt = oldKontakt.copy(
            rules = KONTAKT_RULES_BEFORE_V149 + MatchRule(RuleKind.NAME_CONTAINS, text = "Beacon"),
        )
        val kontaktKept = catalog149Migrate(listOf(editedKontakt), stock).single { it.id == "fleet-kontakt" }
        assertEquals(editedKontakt.rules, kontaktKept.rules)
        assertEquals(kontakt.notes, kontaktKept.notes)
    }
}

class Catalog150MigrationTest {
    @Test
    fun addsEightRowsAndRefreshesTpmsVictronAndEcoFlow() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 150)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val tpms = stock.getValue("fleet-tpms-ble")
        val oldTpms = tpms.copy(
            rules = TPMS_RULES_BEFORE_V150,
            notes = TPMS_NOTES_BEFORE_V150,
            decode = tpms.decode!!.copy(companyId = 0x0001),
        )
        val victron = stock.getValue("fleet-victron")
        val oldVictron = victron.copy(
            rules = VICTRON_RULES_BEFORE_V150,
            notes = VICTRON_NOTES_BEFORE_V150,
        )
        val eco = stock.getValue("fleet-ecoflow")
        val oldEco = eco.copy(
            rules = ECOFLOW_RULES_BEFORE_V150,
            notes = ECOFLOW_NOTES_BEFORE_V150,
            decode = null,
        )
        val other = stock.getValue("fleet-mazda")
        val added = catalog150Migrate(listOf(oldTpms, oldVictron, oldEco, other), stock)
        assertEquals(ADDED_IN_V150.size + 4, added.size)
        assertEquals(
            listOf(
                "Aftermarket TPMS",
                "BM6",
                "EcoFlow",
                "eQ-3",
                "eufy Smart Scale",
                "Husqvarna",
                "Improv Wi-Fi",
                "Inspector BLE",
                "Mazda",
                "Pinecil",
                "Specialized Turbo",
                "Victron",
            ),
            added.map { it.name },
        )
        val refreshedTpms = added.single { it.id == "fleet-tpms-ble" }
        assertEquals(0x0100, refreshedTpms.decode?.companyId)
        assertEquals(tpms.rules, refreshedTpms.rules)
        assertEquals(tpms.notes, refreshedTpms.notes)
        val refreshedVictron = added.single { it.id == "fleet-victron" }
        assertEquals(victron.rules, refreshedVictron.rules)
        assertEquals(victron.notes, refreshedVictron.notes)
        val refreshedEco = added.single { it.id == "fleet-ecoflow" }
        assertEquals(eco.decode, refreshedEco.decode)
        assertEquals(eco.rules, refreshedEco.rules)
        assertEquals(eco.notes, refreshedEco.notes)
        assertTrue(added.single { it.id == "fleet-pinecil" }.attentionNote.isBlank())
        val again = catalog150Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })
        assertEquals(added.single { it.id == "fleet-tpms-ble" }.rules, again.single { it.id == "fleet-tpms-ble" }.rules)

        val custom = stock.getValue("fleet-pinecil").copy(builtIn = false, name = "Mine")
        val kept = catalog150Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-pinecil" }.name)
        assertFalse(kept.single { it.id == "fleet-pinecil" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-pinecil" })

        val customTpms = oldTpms.copy(builtIn = false, name = "Mine")
        val keptTpms = catalog150Migrate(listOf(customTpms), stock).single { it.id == "fleet-tpms-ble" }
        assertEquals("Mine", keptTpms.name)
        assertEquals(0x0001, keptTpms.decode?.companyId)
        assertEquals(TPMS_RULES_BEFORE_V150, keptTpms.rules)

        val editedNote = oldVictron.copy(notes = "My boat")
        val noteKept = catalog150Migrate(listOf(editedNote), stock).single { it.id == "fleet-victron" }
        assertEquals("My boat", noteKept.notes)
        assertEquals(victron.rules, noteKept.rules)

        val editedRules = oldEco.copy(
            rules = ECOFLOW_RULES_BEFORE_V150 + MatchRule(RuleKind.NAME_CONTAINS, text = "River"),
        )
        val rulesKept = catalog150Migrate(listOf(editedRules), stock).single { it.id == "fleet-ecoflow" }
        assertEquals(editedRules.rules, rulesKept.rules)
        assertEquals(eco.decode, rulesKept.decode)
        assertEquals(eco.notes, rulesKept.notes)

        val editedTpms = oldTpms.copy(
            rules = TPMS_RULES_BEFORE_V150 + MatchRule(RuleKind.NAME_CONTAINS, text = "Valve"),
        )
        val tpmsKept = catalog150Migrate(listOf(editedTpms), stock).single { it.id == "fleet-tpms-ble" }
        assertEquals(editedTpms.rules, tpmsKept.rules)
        assertEquals(0x0100, tpmsKept.decode?.companyId)
        assertEquals(tpms.notes, tpmsKept.notes)

        val alreadyDecoded = oldEco.copy(decode = stock.getValue("fleet-zwift").decode)
        val decodeKept = catalog150Migrate(listOf(alreadyDecoded), stock).single { it.id == "fleet-ecoflow" }
        assertEquals(stock.getValue("fleet-zwift").decode, decodeKept.decode)
        assertEquals(eco.rules, decodeKept.rules)
    }
}

class Catalog151MigrationTest {
    @Test
    fun refreshesHearingAidServicesNoteAndDecode() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 151)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-hearing-aid")
        val old = fresh.copy(
            rules = HEARING_AID_RULES_BEFORE_V151,
            notes = HEARING_AID_NOTES_BEFORE_V151,
            decode = null,
        )
        val other = stock.getValue("fleet-starkey")
        val added = catalog151Migrate(listOf(old, other), stock)
        assertEquals(listOf("fleet-hearing-aid", "fleet-starkey"), added.map { it.id })
        val row = added.single { it.id == "fleet-hearing-aid" }
        assertEquals(fresh.rules, row.rules)
        assertEquals(fresh.notes, row.notes)
        assertEquals(fresh.decode, row.decode)
        assertEquals(other, added.single { it.id == "fleet-starkey" })
        val again = catalog151Migrate(added, stock)
        assertEquals(row.rules, again.single { it.id == "fleet-hearing-aid" }.rules)
        assertEquals(row.decode, again.single { it.id == "fleet-hearing-aid" }.decode)

        val custom = old.copy(builtIn = false, name = "Mine")
        val kept = catalog151Migrate(listOf(custom), stock).single()
        assertEquals("Mine", kept.name)
        assertEquals(HEARING_AID_RULES_BEFORE_V151, kept.rules)
        assertNull(kept.decode)

        val editedNote = old.copy(notes = "My aid")
        val noteKept = catalog151Migrate(listOf(editedNote), stock).single()
        assertEquals("My aid", noteKept.notes)
        assertEquals(fresh.rules, noteKept.rules)
        assertEquals(fresh.decode, noteKept.decode)

        val editedRules = old.copy(
            rules = HEARING_AID_RULES_BEFORE_V151 + MatchRule(RuleKind.NAME_CONTAINS, text = "Clinic"),
        )
        val rulesKept = catalog151Migrate(listOf(editedRules), stock).single()
        assertEquals(editedRules.rules, rulesKept.rules)
        assertEquals(fresh.notes, rulesKept.notes)
        assertEquals(fresh.decode, rulesKept.decode)

        val already = old.copy(decode = stock.getValue("fleet-zwift").decode)
        val decodeKept = catalog151Migrate(listOf(already), stock).single()
        assertEquals(stock.getValue("fleet-zwift").decode, decodeKept.decode)
        assertEquals(fresh.rules, decodeKept.rules)
        assertEquals(fresh.notes, decodeKept.notes)
    }
}

class Catalog152MigrationTest {
    @Test
    fun addsFiveRows() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 152)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog152Migrate(listOf(other), stock)
        assertEquals(ADDED_IN_V152.size + 1, added.size)
        assertEquals(
            listOf("Blink charger", "LG SC9S", "Mazda", "PlayerData", "PWRview", "Rachio"),
            added.map { it.name },
        )
        assertTrue(added.single { it.id == "fleet-rachio" }.attentionNote.isBlank())
        val again = catalog152Migrate(added, stock)
        assertEquals(added.map { it.id }, again.map { it.id })

        val custom = stock.getValue("fleet-rachio").copy(builtIn = false, name = "Mine")
        val kept = catalog152Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-rachio" }.name)
        assertFalse(kept.single { it.id == "fleet-rachio" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-rachio" })
    }
}

class Catalog153MigrationTest {
    @Test
    fun addsThreeRowsAndCopiesNotesWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 153)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldGovee = stock.getValue("fleet-govee").copy(notes = GOVEE_NOTES_BEFORE_V153)
        val oldLevoit = stock.getValue("fleet-levoit").copy(notes = LEVOIT_NOTES_BEFORE_V153)
        val edited = stock.getValue("fleet-levoit").copy(notes = "My purifier note")
        val added = catalog153Migrate(listOf(other, oldGovee, oldLevoit, edited), stock)
        assertEquals(7, added.size)
        assertEquals(
            listOf("FlightWall", "Govee", "Levoit", "Levoit", "Mazda", "Narwal", "Trane"),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V153.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        assertEquals(stock.getValue("fleet-govee").notes, added.single { it.id == "fleet-govee" }.notes)
        assertEquals(stock.getValue("fleet-levoit").notes, added.single { it.id == "fleet-levoit" && it.notes != "My purifier note" }.notes)
        assertEquals("My purifier note", added.single { it.notes == "My purifier note" }.notes)

        val again = catalog153Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes to it.name }, again.map { it.id to it.notes to it.name })

        val custom = stock.getValue("fleet-trane").copy(builtIn = false, name = "Mine")
        val kept = catalog153Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-trane" }.name)
        assertFalse(kept.single { it.id == "fleet-trane" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-trane" })
        assertTrue(kept.any { it.id == "fleet-flightwall" && it.builtIn })
        assertTrue(kept.any { it.id == "fleet-narwal" && it.builtIn })

        val customGovee = oldGovee.copy(builtIn = false)
        val noteKept = catalog153Migrate(listOf(customGovee), stock).single { it.id == "fleet-govee" }
        assertEquals(GOVEE_NOTES_BEFORE_V153, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog154MigrationTest {
    @Test
    fun addsTwoRowsAndCopiesMotiveNotesWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 154)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldMotive = stock.getValue("fleet-motive").copy(notes = MOTIVE_NOTES_BEFORE_V154)
        val edited = stock.getValue("fleet-motive").copy(notes = "My gateway note")
        val added = catalog154Migrate(listOf(other, oldMotive, edited), stock)
        assertEquals(5, added.size)
        assertEquals(
            listOf("Dash cam", "Mazda", "Motive", "Motive", "V100 dashcam"),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V154.forEach { id ->
            val row = added.single { it.id == id }
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        assertEquals(
            stock.getValue("fleet-motive").notes,
            added.single { it.id == "fleet-motive" && it.notes != "My gateway note" }.notes,
        )
        assertEquals("My gateway note", added.single { it.notes == "My gateway note" }.notes)

        val again = catalog154Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-v100-dashcam").copy(builtIn = false, name = "Mine")
        val kept = catalog154Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-v100-dashcam" }.name)
        assertFalse(kept.single { it.id == "fleet-v100-dashcam" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-v100-dashcam" })
        assertTrue(kept.any { it.id == "fleet-dash-cam" && it.builtIn })

        val customMotive = oldMotive.copy(builtIn = false)
        val noteKept = catalog154Migrate(listOf(customMotive), stock).single { it.id == "fleet-motive" }
        assertEquals(MOTIVE_NOTES_BEFORE_V154, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog155MigrationTest {
    @Test
    fun addsPocketAndRefreshesBeeNotesWhenUnedited() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 155)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldBee = stock.getValue("fleet-bee").copy(
            notes = BEE_NOTES_BEFORE_V155,
            attentionNote = BEE_ATTENTION_BEFORE_V155,
        )
        val editedNotes = oldBee.copy(notes = "My bee note")
        val editedAttention = oldBee.copy(attentionNote = "My attention")
        val (added, watches) = catalog155Migrate(
            listOf(other, oldBee, editedNotes, editedAttention),
            stock,
        )
        assertEquals(5, added.size)
        assertEquals(
            listOf("Bee Pendant", "Bee Pendant", "Bee Pendant", "Mazda", "Pocket"),
            added.map { it.name },
        )
        val pocket = added.single { it.id == "fleet-pocket" }
        assertEquals(stock.getValue("fleet-pocket").rules, pocket.rules)
        assertTrue(pocket.builtIn)
        assertTrue(pocket.attentionNote.isNotBlank())
        assertEquals(SignatureClass.WEARABLE, pocket.kind)
        assertEquals(listOf("watch-fleet-pocket"), watches.map { it.id })
        assertEquals("Pocket", watches.single().label)

        val fresh = stock.getValue("fleet-bee")
        val unedited = added.single {
            it.id == "fleet-bee" && it.notes == fresh.notes && it.attentionNote == fresh.attentionNote
        }
        assertEquals(fresh.notes, unedited.notes)
        val notesKept = added.single { it.notes == "My bee note" }
        assertEquals(fresh.attentionNote, notesKept.attentionNote)
        val attentionKept = added.single { it.attentionNote == "My attention" }
        assertEquals(fresh.notes, attentionKept.notes)

        val (again, againWatches) = catalog155Migrate(added, stock, watches)
        assertEquals(
            added.map { it.id to it.notes to it.attentionNote },
            again.map { it.id to it.notes to it.attentionNote },
        )
        assertEquals(watches, againWatches)

        val (_, dropped) = catalog155Migrate(added, stock, emptyList())
        assertTrue(dropped.isEmpty())

        val already = WatchTarget(id = "watch-fleet-pocket", fleetId = "fleet-pocket", label = "Pocket")
        val (withRow, stillOne) = catalog155Migrate(listOf(other), stock, listOf(already))
        assertTrue(withRow.any { it.id == "fleet-pocket" && it.builtIn })
        assertEquals(listOf(already), stillOne)

        val custom = stock.getValue("fleet-pocket").copy(builtIn = false, name = "Mine")
        val (kept, keptWatches) = catalog155Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-pocket" }.name)
        assertFalse(kept.single { it.id == "fleet-pocket" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-pocket" })
        assertEquals(2, kept.size)
        assertTrue(keptWatches.isEmpty())

        val customBee = oldBee.copy(builtIn = false)
        val noteKept = catalog155Migrate(listOf(customBee), stock).first.single { it.id == "fleet-bee" }
        assertEquals(BEE_NOTES_BEFORE_V155, noteKept.notes)
        assertEquals(BEE_ATTENTION_BEFORE_V155, noteKept.attentionNote)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog156MigrationTest {
    @Test
    fun addsThreeRowsAndRefreshesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 156)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldLogi = stock.getValue("fleet-logitech").copy(notes = LOGITECH_NOTES_BEFORE_V156)
        val oldSenn = stock.getValue("fleet-sennheiser").copy(notes = SENNHEISER_NOTES_BEFORE_V156)
        val oldMarsh = stock.getValue("fleet-marshall").copy(notes = MARSHALL_NOTES_BEFORE_V156)
        val editedLogi = oldLogi.copy(notes = "My mouse note")
        val editedSenn = oldSenn.copy(notes = "My headphone note")
        val editedMarsh = oldMarsh.copy(notes = "My speaker note")
        val added = catalog156Migrate(
            listOf(other, oldLogi, oldSenn, oldMarsh, editedLogi, editedSenn, editedMarsh),
            stock,
        )
        assertEquals(10, added.size)
        assertEquals(
            listOf(
                "Lime",
                "Logitech",
                "Logitech",
                "Marshall",
                "Marshall",
                "Mazda",
                "Miofive",
                "PowerDrive",
                "Sennheiser",
                "Sennheiser",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V156.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
        }
        assertEquals(stock.getValue("fleet-logitech").notes, added.single { it.id == "fleet-logitech" && it.notes != "My mouse note" }.notes)
        assertEquals(stock.getValue("fleet-sennheiser").notes, added.single { it.id == "fleet-sennheiser" && it.notes != "My headphone note" }.notes)
        assertEquals(stock.getValue("fleet-marshall").notes, added.single { it.id == "fleet-marshall" && it.notes != "My speaker note" }.notes)
        assertEquals("My mouse note", added.single { it.notes == "My mouse note" }.notes)
        assertEquals("My headphone note", added.single { it.notes == "My headphone note" }.notes)
        assertEquals("My speaker note", added.single { it.notes == "My speaker note" }.notes)

        val again = catalog156Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-powerdrive").copy(builtIn = false, name = "Mine")
        val kept = catalog156Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-powerdrive" }.name)
        assertFalse(kept.single { it.id == "fleet-powerdrive" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-powerdrive" })
        assertTrue(kept.any { it.id == "fleet-lime" && it.builtIn })
        assertTrue(kept.any { it.id == "fleet-miofive" && it.builtIn })

        val customLogi = oldLogi.copy(builtIn = false)
        val noteKept = catalog156Migrate(listOf(customLogi), stock).single { it.id == "fleet-logitech" }
        assertEquals(LOGITECH_NOTES_BEFORE_V156, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog157MigrationTest {
    @Test
    fun copiesGoodyearDecodeWhileTheRowHasNone() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 157)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val fresh = stock.getValue("fleet-goodyear")
        assertTrue(fresh.decode != null)
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(fresh.notes))
        val old = fresh.copy(decode = null, notes = GOODYEAR_NOTES_BEFORE_V157)
        val edited = old.copy(notes = "My tire note")
        val custom = old.copy(builtIn = false)
        val other = stock.getValue("fleet-mazda")
        val added = catalog157Migrate(listOf(old, edited, custom, other), stock)
        val updated = added.single { it.id == "fleet-goodyear" && it.builtIn && it.notes != "My tire note" }
        assertEquals(fresh.decode, updated.decode)
        assertEquals(fresh.notes, updated.notes)
        val noteKept = added.single { it.notes == "My tire note" }
        assertEquals(fresh.decode, noteKept.decode)
        assertEquals("My tire note", noteKept.notes)
        val customKept = added.single { it.id == "fleet-goodyear" && !it.builtIn }
        assertTrue(customKept.decode == null)
        assertEquals(GOODYEAR_NOTES_BEFORE_V157, customKept.notes)

        val ownDecode = fresh.decode!!.copy(fields = emptyList())
        val keptDecode = catalog157Migrate(
            listOf(old.copy(decode = ownDecode)),
            stock,
        ).single()
        assertEquals(ownDecode, keptDecode.decode)
        assertEquals(fresh.notes, keptDecode.notes)

        val again = catalog157Migrate(added, stock)
        assertEquals(
            added.map { it.id to it.notes to it.decode },
            again.map { it.id to it.notes to it.decode },
        )
    }
}

class Catalog158MigrationTest {
    @Test
    fun updatesSwitchBotAndTpmsNotesWithoutTouchingTheDecode() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 158)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val bot = stock.getValue("fleet-switchbot")
        val tire = stock.getValue("fleet-tpms-service")
        assertTrue(bot.decode != null)
        assertTrue(tire.decode == null)
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(bot.notes))
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(tire.notes))
        val oldBot = bot.copy(notes = SWITCHBOT_NOTES_BEFORE_V158)
        val oldTire = tire.copy(notes = TPMS_SERVICE_NOTES_BEFORE_V158)
        val edited = oldBot.copy(notes = "My switch note")
        val custom = oldBot.copy(builtIn = false)
        val other = stock.getValue("fleet-mazda")
        val added = catalog158Migrate(listOf(oldBot, oldTire, edited, custom, other), stock)
        val updatedBot = added.single { it.id == "fleet-switchbot" && it.builtIn && it.notes != "My switch note" }
        assertEquals(bot.notes, updatedBot.notes)
        assertEquals(bot.decode, updatedBot.decode)
        val updatedTire = added.single { it.id == "fleet-tpms-service" }
        assertEquals(tire.notes, updatedTire.notes)
        assertTrue(updatedTire.decode == null)
        val noteKept = added.single { it.notes == "My switch note" }
        assertEquals("My switch note", noteKept.notes)
        assertEquals(bot.decode, noteKept.decode)
        val customKept = added.single { it.id == "fleet-switchbot" && !it.builtIn }
        assertEquals(SWITCHBOT_NOTES_BEFORE_V158, customKept.notes)
        assertEquals(bot.decode, customKept.decode)
        val again = catalog158Migrate(added, stock)
        assertEquals(
            added.map { it.id to it.notes to it.decode },
            again.map { it.id to it.notes to it.decode },
        )
    }
}

class Catalog159MigrationTest {
    @Test
    fun updatesVictronAndXiaomiNotesWithoutTouchingTheDecode() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 159)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val victron = stock.getValue("fleet-victron")
        val xiaomi = stock.getValue("fleet-xiaomi-mihome")
        assertTrue(victron.decode == null)
        assertTrue(xiaomi.decode == null)
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(victron.notes))
        assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(xiaomi.notes))
        assertTrue(victron.notes.contains("names the model"))
        assertTrue(xiaomi.notes.contains("names the model"))
        val oldVictron = victron.copy(notes = VICTRON_NOTES_BEFORE_V159)
        val oldXiaomi = xiaomi.copy(notes = XIAOMI_NOTES_BEFORE_V159)
        val edited = oldVictron.copy(notes = "My victron note")
        val custom = oldVictron.copy(builtIn = false)
        val other = stock.getValue("fleet-mazda")
        val added = catalog159Migrate(listOf(oldVictron, oldXiaomi, edited, custom, other), stock)
        val updatedVictron = added.single { it.id == "fleet-victron" && it.builtIn && it.notes != "My victron note" }
        assertEquals(victron.notes, updatedVictron.notes)
        assertTrue(updatedVictron.decode == null)
        val updatedXiaomi = added.single { it.id == "fleet-xiaomi-mihome" }
        assertEquals(xiaomi.notes, updatedXiaomi.notes)
        assertTrue(updatedXiaomi.decode == null)
        val noteKept = added.single { it.notes == "My victron note" }
        assertEquals("My victron note", noteKept.notes)
        val customKept = added.single { it.id == "fleet-victron" && !it.builtIn }
        assertEquals(VICTRON_NOTES_BEFORE_V159, customKept.notes)
        val again = catalog159Migrate(added, stock)
        assertEquals(
            added.map { it.id to it.notes to it.decode },
            again.map { it.id to it.notes to it.decode },
        )
    }
}

class Catalog160MigrationTest {
    @Test
    fun addsSixRowsAndRefreshesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 160)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldDrive = stock.getValue("fleet-powerdrive").copy(notes = POWERDRIVE_NOTES_BEFORE_V160)
        val oldSolix = stock.getValue("fleet-anker-solix").copy(notes = ANKER_SOLIX_NOTES_BEFORE_V160)
        val editedDrive = oldDrive.copy(notes = "My inverter note")
        val editedSolix = oldSolix.copy(notes = "My power station note")
        val added = catalog160Migrate(
            listOf(other, oldDrive, oldSolix, editedDrive, editedSolix),
            stock,
        )
        assertEquals(11, added.size)
        assertEquals(
            listOf(
                "Anker SOLIX",
                "Anker SOLIX",
                "Apple Pencil",
                "Aura S4T Pro",
                "CoolLED",
                "Go Power",
                "Mazda",
                "PowerDrive",
                "PowerDrive",
                "Raycon",
                "SP110E",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V160.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val drive = added.single { it.id == "fleet-powerdrive" && it.notes != "My inverter note" }
        assertEquals(stock.getValue("fleet-powerdrive").notes, drive.notes)
        assertEquals(oldDrive.rules, drive.rules)
        val solix = added.single { it.id == "fleet-anker-solix" && it.notes != "My power station note" }
        assertEquals(stock.getValue("fleet-anker-solix").notes, solix.notes)
        assertEquals(oldSolix.rules, solix.rules)
        assertEquals("My inverter note", added.single { it.notes == "My inverter note" }.notes)
        assertEquals("My power station note", added.single { it.notes == "My power station note" }.notes)

        val again = catalog160Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-go-power").copy(builtIn = false, name = "Mine")
        val kept = catalog160Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-go-power" }.name)
        assertFalse(kept.single { it.id == "fleet-go-power" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-go-power" })
        assertTrue(kept.any { it.id == "fleet-aura-s4t" && it.builtIn })

        val customDrive = oldDrive.copy(builtIn = false)
        val noteKept = catalog160Migrate(listOf(customDrive), stock).single { it.id == "fleet-powerdrive" }
        assertEquals(POWERDRIVE_NOTES_BEFORE_V160, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog161MigrationTest {
    @Test
    fun addsFourRowsAndRefreshesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 161)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldSnap = stock.getValue("fleet-scansnap").copy(notes = SCANSNAP_NOTES_BEFORE_V161)
        val oldSleep = stock.getValue("fleet-sleeptracker").copy(notes = SLEEPTRACKER_NOTES_BEFORE_V161)
        val oldNissan = stock.getValue("fleet-nissan").copy(notes = NISSAN_NOTES_BEFORE_V161)
        val editedSnap = oldSnap.copy(notes = "My scanner note")
        val editedSleep = oldSleep.copy(notes = "My bed note")
        val editedNissan = oldNissan.copy(notes = "My car note")
        val added = catalog161Migrate(
            listOf(other, oldSnap, oldSleep, oldNissan, editedSnap, editedSleep, editedNissan),
            stock,
        )
        assertEquals(11, added.size)
        assertEquals(
            listOf(
                "Hunter Douglas",
                "Mazda",
                "Nanoleaf",
                "Nexar",
                "Nissan",
                "Nissan",
                "ScanSnap",
                "ScanSnap",
                "SleepTracker",
                "SleepTracker",
                "Thinkware",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V161.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val snap = added.single { it.id == "fleet-scansnap" && it.notes != "My scanner note" }
        assertEquals(stock.getValue("fleet-scansnap").notes, snap.notes)
        assertEquals(oldSnap.rules, snap.rules)
        val sleep = added.single { it.id == "fleet-sleeptracker" && it.notes != "My bed note" }
        assertEquals(stock.getValue("fleet-sleeptracker").notes, sleep.notes)
        assertEquals(oldSleep.rules, sleep.rules)
        val nissan = added.single { it.id == "fleet-nissan" && it.notes != "My car note" }
        assertEquals(stock.getValue("fleet-nissan").notes, nissan.notes)
        assertEquals(oldNissan.rules, nissan.rules)
        assertEquals("My scanner note", added.single { it.notes == "My scanner note" }.notes)
        assertEquals("My bed note", added.single { it.notes == "My bed note" }.notes)
        assertEquals("My car note", added.single { it.notes == "My car note" }.notes)

        val again = catalog161Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-nanoleaf").copy(builtIn = false, name = "Mine")
        val kept = catalog161Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-nanoleaf" }.name)
        assertFalse(kept.single { it.id == "fleet-nanoleaf" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-nanoleaf" })
        assertTrue(kept.any { it.id == "fleet-thinkware" && it.builtIn })

        val customSnap = oldSnap.copy(builtIn = false)
        val noteKept = catalog161Migrate(listOf(customSnap), stock).single { it.id == "fleet-scansnap" }
        assertEquals(SCANSNAP_NOTES_BEFORE_V161, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog162MigrationTest {
    @Test
    fun addsThreeRowsAndRefreshesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 162)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldLight = stock.getValue("fleet-triones").copy(notes = TRIONES_NOTES_BEFORE_V162)
        val oldSenn = stock.getValue("fleet-sennheiser").copy(notes = SENNHEISER_NOTES_BEFORE_V162)
        val editedLight = oldLight.copy(notes = "My light note")
        val editedSenn = oldSenn.copy(notes = "My headphone note")
        val added = catalog162Migrate(
            listOf(other, oldLight, oldSenn, editedLight, editedSenn),
            stock,
        )
        assertEquals(8, added.size)
        assertEquals(
            listOf(
                "Ecovacs",
                "Mazda",
                "Sennheiser",
                "Sennheiser",
                "SP548E",
                "SpeedCheck",
                "Triones",
                "Triones",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V162.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val light = added.single { it.id == "fleet-triones" && it.notes != "My light note" }
        assertEquals(stock.getValue("fleet-triones").notes, light.notes)
        assertEquals(oldLight.rules, light.rules)
        val senn = added.single { it.id == "fleet-sennheiser" && it.notes != "My headphone note" }
        assertEquals(stock.getValue("fleet-sennheiser").notes, senn.notes)
        assertEquals(oldSenn.rules, senn.rules)
        assertEquals("My light note", added.single { it.notes == "My light note" }.notes)
        assertEquals("My headphone note", added.single { it.notes == "My headphone note" }.notes)

        val again = catalog162Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-ecovacs").copy(builtIn = false, name = "Mine")
        val kept = catalog162Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-ecovacs" }.name)
        assertFalse(kept.single { it.id == "fleet-ecovacs" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-ecovacs" })
        assertTrue(kept.any { it.id == "fleet-sp548e" && it.builtIn })

        val customLight = oldLight.copy(builtIn = false)
        val noteKept = catalog162Migrate(listOf(customLight), stock).single { it.id == "fleet-triones" }
        assertEquals(TRIONES_NOTES_BEFORE_V162, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog163MigrationTest {
    @Test
    fun addsThreeRowsAndRefreshesUneditedBrotherNote() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 163)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldPrinter = stock.getValue("fleet-brother").copy(notes = BROTHER_NOTES_BEFORE_V163)
        val editedPrinter = oldPrinter.copy(notes = "My printer note")
        val added = catalog163Migrate(
            listOf(other, oldPrinter, editedPrinter),
            stock,
        )
        assertEquals(6, added.size)
        assertEquals(
            listOf(
                "Aquanta",
                "Brother",
                "Brother",
                "EKG",
                "Mazda",
                "Ring Chime",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V163.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val printer = added.single { it.id == "fleet-brother" && it.notes != "My printer note" }
        assertEquals(stock.getValue("fleet-brother").notes, printer.notes)
        assertEquals(oldPrinter.rules, printer.rules)
        assertEquals("My printer note", added.single { it.notes == "My printer note" }.notes)

        val again = catalog163Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-aquanta").copy(builtIn = false, name = "Mine")
        val kept = catalog163Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-aquanta" }.name)
        assertFalse(kept.single { it.id == "fleet-aquanta" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-aquanta" })
        assertTrue(kept.any { it.id == "fleet-ring-chime" && it.builtIn })

        val customPrinter = oldPrinter.copy(builtIn = false)
        val noteKept = catalog163Migrate(listOf(customPrinter), stock).single { it.id == "fleet-brother" }
        assertEquals(BROTHER_NOTES_BEFORE_V163, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog164MigrationTest {
    @Test
    fun addsSixRowsAndRefreshesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 164)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldGoogleRules = stock.getValue("fleet-google").rules.filter { it.text != "Chromecast????" }
        val oldGoogle = stock.getValue("fleet-google").copy(
            notes = GOOGLE_NOTES_BEFORE_V164,
            rules = oldGoogleRules,
        )
        val editedGoogle = oldGoogle.copy(notes = "My google note")
        val customRule = MatchRule(RuleKind.NAME_CONTAINS, text = "Mine")
        val editedRules = oldGoogle.copy(rules = oldGoogleRules + customRule)
        val oldVizio = stock.getValue("fleet-vizio").copy(notes = VIZIO_NOTES_BEFORE_V164)
        val editedVizio = oldVizio.copy(notes = "My vizio note")
        val added = catalog164Migrate(
            listOf(other, oldGoogle, editedGoogle, editedRules, oldVizio, editedVizio),
            stock,
        )
        assertEquals(12, added.size)
        assertEquals(
            listOf(
                "ANCEL",
                "Bond",
                "Botslab",
                "EarFun",
                "GlocalMe",
                "Google",
                "Google",
                "Google",
                "Mazda",
                "SmartBox",
                "Vizio",
                "Vizio",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V164.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val pixel = added.single { it.id == "fleet-google" && it.notes != "My google note" && it.rules.none { rule -> rule.text == "Mine" } }
        assertEquals(stock.getValue("fleet-google").notes, pixel.notes)
        assertEquals(oldGoogleRules, pixel.rules)
        assertEquals("My google note", added.single { it.notes == "My google note" }.notes)
        val keptRules = added.single { it.id == "fleet-google" && it.rules.any { rule -> rule.text == "Mine" } }
        assertEquals(oldGoogleRules + customRule, keptRules.rules)
        assertEquals(stock.getValue("fleet-google").notes, keptRules.notes)
        val speaker = added.single { it.id == "fleet-vizio" && it.notes != "My vizio note" }
        assertEquals(stock.getValue("fleet-vizio").notes, speaker.notes)
        assertEquals(oldVizio.rules, speaker.rules)
        assertEquals("My vizio note", added.single { it.notes == "My vizio note" }.notes)

        val again = catalog164Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-bond").copy(builtIn = false, name = "Mine")
        val kept = catalog164Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-bond" }.name)
        assertFalse(kept.single { it.id == "fleet-bond" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-bond" })
        assertTrue(kept.any { it.id == "fleet-botslab" && it.builtIn })

        val customPixel = oldGoogle.copy(builtIn = false)
        val noteKept = catalog164Migrate(listOf(customPixel), stock).single { it.id == "fleet-google" }
        assertEquals(GOOGLE_NOTES_BEFORE_V164, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog165MigrationTest {
    @Test
    fun addsSixRowsAndRefreshesUneditedNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 165)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldJblRules = stock.getValue("fleet-jbl").rules.filter { it.text != "HK Onyx Studio 4" }
        val oldJbl = stock.getValue("fleet-jbl").copy(notes = JBL_NOTES_BEFORE_V165, rules = oldJblRules)
        val editedJbl = oldJbl.copy(notes = "My jbl note")
        val customRule = MatchRule(RuleKind.NAME_CONTAINS, text = "Mine")
        val editedRules = oldJbl.copy(rules = oldJblRules + customRule)
        val oldCanonRules = stock.getValue("fleet-canon-printer").rules.filter {
            it.text != "DIRECT-????-TR4700series" && it.text != "DIRECT-????-G6000series"
        }
        val oldCanon = stock.getValue("fleet-canon-printer").copy(
            notes = CANON_PRINTER_NOTES_BEFORE_V165,
            rules = oldCanonRules,
        )
        val editedCanon = oldCanon.copy(notes = "My canon note")
        val oldGlRules = stock.getValue("fleet-glinet").rules.filter { it.text != "GL-XE3000-???" }
        val oldGl = stock.getValue("fleet-glinet").copy(notes = GLINET_NOTES_BEFORE_V165, rules = oldGlRules)
        val editedGl = oldGl.copy(notes = "My glinet note")
        val oldHpRules = stock.getValue("fleet-hp").rules.filter { it.text != "HP U27 4K W????" }
        val oldHp = stock.getValue("fleet-hp").copy(notes = HP_NOTES_BEFORE_V165, rules = oldHpRules)
        val editedHp = oldHp.copy(notes = "My hp note")
        val added = catalog165Migrate(
            listOf(other, oldJbl, editedJbl, editedRules, oldCanon, editedCanon, oldGl, editedGl, oldHp, editedHp),
            stock,
        )
        assertEquals(16, added.size)
        assertEquals(
            listOf(
                "Canon printer",
                "Canon printer",
                "Fellow Aiden",
                "GL.iNet",
                "GL.iNet",
                "HAVIT",
                "HP",
                "HP",
                "Jabra",
                "JBL / Harman",
                "JBL / Harman",
                "JBL / Harman",
                "Mazda",
                "onn.",
                "SOUNDPEATS",
                "Twinkly",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V165.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val speaker = added.single {
            it.id == "fleet-jbl" && it.notes != "My jbl note" && it.rules.none { rule -> rule.text == "Mine" }
        }
        assertEquals(stock.getValue("fleet-jbl").notes, speaker.notes)
        assertEquals(oldJblRules, speaker.rules)
        assertEquals("My jbl note", added.single { it.notes == "My jbl note" }.notes)
        val keptRules = added.single { it.id == "fleet-jbl" && it.rules.any { rule -> rule.text == "Mine" } }
        assertEquals(oldJblRules + customRule, keptRules.rules)
        assertEquals(stock.getValue("fleet-jbl").notes, keptRules.notes)
        val printer = added.single { it.id == "fleet-canon-printer" && it.notes != "My canon note" }
        assertEquals(stock.getValue("fleet-canon-printer").notes, printer.notes)
        assertEquals(oldCanonRules, printer.rules)
        assertEquals("My canon note", added.single { it.notes == "My canon note" }.notes)
        val travel = added.single { it.id == "fleet-glinet" && it.notes != "My glinet note" }
        assertEquals(stock.getValue("fleet-glinet").notes, travel.notes)
        assertEquals(oldGlRules, travel.rules)
        assertEquals("My glinet note", added.single { it.notes == "My glinet note" }.notes)
        val desk = added.single { it.id == "fleet-hp" && it.notes != "My hp note" }
        assertEquals(stock.getValue("fleet-hp").notes, desk.notes)
        assertEquals(oldHpRules, desk.rules)
        assertEquals("My hp note", added.single { it.notes == "My hp note" }.notes)

        val again = catalog165Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-fellow").copy(builtIn = false, name = "Mine")
        val kept = catalog165Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-fellow" }.name)
        assertFalse(kept.single { it.id == "fleet-fellow" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-fellow" })
        assertTrue(kept.any { it.id == "fleet-jabra" && it.builtIn })

        val customSpeaker = oldJbl.copy(builtIn = false)
        val noteKept = catalog165Migrate(listOf(customSpeaker), stock).single { it.id == "fleet-jbl" }
        assertEquals(JBL_NOTES_BEFORE_V165, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog166MigrationTest {
    @Test
    fun addsFiveRowsAndRefreshesUneditedJblNote() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 166)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldJblRules = stock.getValue("fleet-jbl").rules.filter { it.text != "Onyx Studio 9" }
        val oldJbl = stock.getValue("fleet-jbl").copy(notes = JBL_NOTES_BEFORE_V166, rules = oldJblRules)
        val editedJbl = oldJbl.copy(notes = "My jbl note")
        val customRule = MatchRule(RuleKind.NAME_CONTAINS, text = "Mine")
        val editedRules = oldJbl.copy(rules = oldJblRules + customRule)
        val added = catalog166Migrate(
            listOf(other, oldJbl, editedJbl, editedRules),
            stock,
        )
        assertEquals(9, added.size)
        assertEquals(
            listOf(
                "CMF",
                "DDPAI",
                "JBL / Harman",
                "JBL / Harman",
                "JBL / Harman",
                "Mazda",
                "RT270",
                "Shelly Plus 1",
                "Sump Alarm",
            ),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V166.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val speaker = added.single {
            it.id == "fleet-jbl" && it.notes != "My jbl note" && it.rules.none { rule -> rule.text == "Mine" }
        }
        assertEquals(stock.getValue("fleet-jbl").notes, speaker.notes)
        assertEquals(oldJblRules, speaker.rules)
        assertEquals("My jbl note", added.single { it.notes == "My jbl note" }.notes)
        val keptRules = added.single { it.id == "fleet-jbl" && it.rules.any { rule -> rule.text == "Mine" } }
        assertEquals(oldJblRules + customRule, keptRules.rules)
        assertEquals(stock.getValue("fleet-jbl").notes, keptRules.notes)

        val again = catalog166Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-cmf").copy(builtIn = false, name = "Mine")
        val kept = catalog166Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-cmf" }.name)
        assertFalse(kept.single { it.id == "fleet-cmf" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-cmf" })
        assertTrue(kept.any { it.id == "fleet-rt270" && it.builtIn })

        val customSpeaker = oldJbl.copy(builtIn = false)
        val noteKept = catalog166Migrate(listOf(customSpeaker), stock).single { it.id == "fleet-jbl" }
        assertEquals(JBL_NOTES_BEFORE_V166, noteKept.notes)
        assertFalse(noteKept.builtIn)
    }
}

class Catalog167MigrationTest {
    @Test
    fun addsTwoRowsAndLeavesACustomRow() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 167)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog167Migrate(listOf(other), stock)
        assertEquals(3, added.size)
        assertEquals(listOf("Heavys", "Mazda", "SeaConnect 370"), added.map { it.name })
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V167.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertEquals(stock.getValue(id).notes, row.notes)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val again = catalog167Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-heavys").copy(builtIn = false, name = "Mine")
        val kept = catalog167Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-heavys" }.name)
        assertFalse(kept.single { it.id == "fleet-heavys" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-heavys" })
        assertTrue(kept.any { it.id == "fleet-seaconnect" && it.builtIn })
    }
}

class Catalog168MigrationTest {
    @Test
    fun addsSevenRowsAndLeavesACustomRow() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 168)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog168Migrate(listOf(other), stock)
        assertEquals(8, added.size)
        assertEquals(
            listOf("Cync", "EasyStart", "HP Tuners", "Mazda", "SiteSage", "TARAMPS", "uFi", "VM-207"),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V168.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertEquals(stock.getValue(id).notes, row.notes)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val again = catalog168Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-cync").copy(builtIn = false, name = "Mine")
        val kept = catalog168Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-cync" }.name)
        assertFalse(kept.single { it.id == "fleet-cync" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-cync" })
        assertTrue(kept.any { it.id == "fleet-hptuners" && it.builtIn })
    }
}

class Catalog169MigrationTest {
    @Test
    fun addsTwoRowsAndLeavesACustomRow() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 169)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val added = catalog169Migrate(listOf(other), stock)
        assertEquals(3, added.size)
        assertEquals(
            listOf("Mazda", "Shelly 1PM Mini Gen4", "WiZ"),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V169.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertEquals(stock.getValue(id).notes, row.notes)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val again = catalog169Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-wiz").copy(builtIn = false, name = "Mine")
        val kept = catalog169Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-wiz" }.name)
        assertFalse(kept.single { it.id == "fleet-wiz" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-wiz" })
        assertTrue(kept.any { it.id == "fleet-shelly-1pm-mini" && it.builtIn })
    }
}

class Catalog170MigrationTest {
    @Test
    fun addsThreeRowsAndRefreshesUneditedNissanNotes() {
        assertTrue(ConfigStore.CATALOG_VERSION >= 170)
        val stock = DefaultCatalog.fleets().associateBy { it.id }
        val other = stock.getValue("fleet-mazda")
        val oldNissan = stock.getValue("fleet-nissan").copy(notes = NISSAN_NOTES_BEFORE_V170)
        val added = catalog170Migrate(listOf(other, oldNissan), stock)
        assertEquals(5, added.size)
        assertEquals(
            listOf("Mazda", "Nissan", "PowerStep", "SRAM", "Trek CarBack"),
            added.map { it.name },
        )
        val watched = DefaultCatalog.defaultWatchlist().mapNotNull { it.fleetId }.toSet()
        ADDED_IN_V170.forEach { id ->
            val row = added.single { it.id == id }
            assertEquals(stock.getValue(id).rules, row.rules)
            assertEquals(stock.getValue(id).notes, row.notes)
            assertTrue(id, row.builtIn)
            assertTrue(id, row.attentionNote.isBlank())
            assertFalse(id, id in watched)
            assertFalse(Regex("""0x[0-9A-Fa-f]{2,}""").containsMatchIn(row.notes))
        }
        val nissan = added.single { it.id == "fleet-nissan" }
        assertEquals(stock.getValue("fleet-nissan").notes, nissan.notes)
        assertEquals(oldNissan.rules, nissan.rules)
        val again = catalog170Migrate(added, stock)
        assertEquals(added.map { it.id to it.notes }, again.map { it.id to it.notes })

        val custom = stock.getValue("fleet-sram").copy(builtIn = false, name = "Mine")
        val kept = catalog170Migrate(listOf(custom, other), stock)
        assertEquals("Mine", kept.single { it.id == "fleet-sram" }.name)
        assertFalse(kept.single { it.id == "fleet-sram" }.builtIn)
        assertEquals(1, kept.count { it.id == "fleet-sram" })
        assertTrue(kept.any { it.id == "fleet-powerstep" && it.builtIn })
        assertTrue(kept.any { it.id == "fleet-carback" && it.builtIn })

        val edited = oldNissan.copy(notes = "My car note")
        val noteKept = catalog170Migrate(listOf(edited), stock).single { it.id == "fleet-nissan" }
        assertEquals("My car note", noteKept.notes)
        assertEquals(edited.rules, noteKept.rules)
    }
}
