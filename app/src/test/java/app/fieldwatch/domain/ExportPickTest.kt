package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportPickTest {
    private val camera = shown("fleet-flock", "Flock Safety Cameras", SignatureClass.CAMERA)
    private val nest = shown("fleet-nest", "Nest", SignatureClass.CAMERA)
    private val home = shown("fleet-ring", "Ring", SignatureClass.HOME)
    private val worn = shown("fleet-axon", "Axon", SignatureClass.BODYWORN)
    private val band = shown("fleet-band", "Band", SignatureClass.WEARABLE)
    private val fleets = listOf(camera, nest, home, worn, band)

    @Test
    fun allKeepsEveryRadio() {
        val pick = ExportPick.ALL
        assertTrue(pick.isAll())
        assertTrue(pick.keeps(emptySet(), fleets))
        assertTrue(pick.keeps(setOf(home.id), fleets))
        assertEquals("", pick.slug(fleets))
        assertEquals("", pick.label(fleets))
        assertEquals("", pick.savedField())
    }

    @Test
    fun aClassChecksEverySignatureInThatClass() {
        val cameras = ExportPick.fromSaved(SignatureClass.CAMERA.name, "").resolved(fleets)
        assertEquals(setOf(camera.id, nest.id), cameras.fleetIds)
        assertTrue(cameras.keeps(setOf(camera.id), fleets))
        assertTrue(cameras.keeps(setOf(nest.id, home.id), fleets))
        assertFalse(cameras.keeps(setOf(home.id), fleets))
        assertFalse(cameras.keeps(emptySet(), fleets))
        assertEquals("Cameras", cameras.label(fleets))
        assertEquals("cameras", cameras.slug(fleets))

        val wearable = ExportPick.fromSaved(SignatureClass.WEARABLE.name, "").resolved(fleets)
        assertEquals(setOf(worn.id, band.id), wearable.fleetIds)
        assertTrue(wearable.keeps(setOf(worn.id), fleets))
        assertEquals("Wearables", wearable.label(fleets))
        val storedBody = ExportPick.fromSaved(SignatureClass.BODYWORN.name, "").resolved(fleets)
        assertEquals(setOf(worn.id, band.id), storedBody.fleetIds)
    }

    @Test
    fun severalSignaturesKeepARadioThatMatchedAnyOfThem() {
        val ring = ExportPick(fleetIds = setOf(home.id))
        assertTrue(ring.keeps(setOf(home.id), fleets))
        assertFalse(ring.keeps(setOf(camera.id), fleets))
        assertFalse(ring.keeps(emptySet(), fleets))
        assertEquals("Ring", ring.label(fleets))
        assertEquals("ring", ring.slug(fleets))

        val both = ring.toggle(camera.id).resolved(fleets)
        assertEquals(setOf(home.id, camera.id), both.fleetIds)
        assertTrue(both.keeps(setOf(camera.id), fleets))
        assertTrue(both.keeps(setOf(home.id), fleets))
        assertFalse(both.keeps(setOf(nest.id), fleets))
        assertEquals("Flock Safety Cameras, Ring", both.label(fleets))
        assertEquals("2-signatures", both.slug(fleets))

        val wholeClass = ExportPick.ALL.withMembers(setOf(camera.id, nest.id), on = true)
        assertEquals("Cameras", wholeClass.label(fleets))
        val cleared = wholeClass.withMembers(setOf(camera.id, nest.id), on = false)
        assertTrue(cleared.isAll())
    }

    @Test
    fun aSavedIdWinsAndAnUnknownPickBecomesAll() {
        val both = ExportPick.fromSaved(SignatureClass.CAMERA.name, home.id).resolved(fleets)
        assertEquals(setOf(home.id), both.fleetIds)
        assertTrue(both.keeps(setOf(home.id), fleets))
        assertFalse(both.keeps(setOf(camera.id), fleets))

        val gone = ExportPick(fleetIds = setOf("fleet-missing")).resolved(fleets)
        assertTrue(gone.isAll())
        assertTrue(gone.keeps(emptySet(), fleets))
        val oneLeft = ExportPick(fleetIds = setOf(home.id, "fleet-missing")).resolved(fleets)
        assertEquals(setOf(home.id), oneLeft.fleetIds)
        val unknownClass = ExportPick.fromSaved("NOPE", "").resolved(fleets)
        assertTrue(unknownClass.isAll())
        assertEquals("fleet-nest,fleet-ring", ExportPick(fleetIds = setOf(home.id, nest.id)).savedField())
    }

    @Test
    fun aSlugDropsCharactersAFileNameCannotUse() {
        assertEquals("flock-safety-cameras", ExportPick.slugOf("Flock Safety Cameras!"))
        assertEquals("", ExportPick.slugOf("Υπογραφές"))
        assertEquals("abcdefghijklmnopqrstuvwx", ExportPick.slugOf("abcdefghijklmnopqrstuvwxyz"))
        val many = ExportPick(
            fleetIds = setOf(camera.id, nest.id, home.id, band.id),
        )
        assertEquals("4 signatures", many.label(fleets))
        assertEquals("4-signatures", many.slug(fleets))
        assertEquals(
            "fieldwatch-map-ring-20260925-120000.gpx",
            GeoExport.suggestedName(GeoExport.Format.GPX, "20260925-120000", "Ring"),
        )
        assertEquals(
            "fieldwatch-map-20260925-120000.gpx",
            GeoExport.suggestedName(GeoExport.Format.GPX, "20260925-120000"),
        )
    }

    private fun shown(id: String, name: String, kind: SignatureClass) = Fleet(
        id = id,
        name = name,
        kind = kind,
        rules = listOf(MatchRule(kind = RuleKind.NAME_CONTAINS, text = name)),
    )
}
