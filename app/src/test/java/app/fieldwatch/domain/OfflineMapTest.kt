package app.fieldwatch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineMapTest {
    @Test
    fun rasterFormatsAreAcceptedAndVectorIsRefused() {
        assertEquals(OfflineMapKind.PNG, OfflineMapRules.kind("png"))
        assertEquals(OfflineMapKind.PNG, OfflineMapRules.kind("image/png"))
        assertEquals(OfflineMapKind.JPG, OfflineMapRules.kind("jpeg"))
        assertEquals(OfflineMapKind.JPG, OfflineMapRules.kind("image/jpeg"))
        assertEquals(OfflineMapKind.WEBP, OfflineMapRules.kind("image/webp"))
        assertNull(OfflineMapRules.refusalForFormat("png"))
        assertEquals(OfflineMapRefusal.VECTOR, OfflineMapRules.refusalForFormat("pbf"))
        assertEquals(OfflineMapRefusal.FORMAT, OfflineMapRules.refusalForFormat("gif"))
        assertEquals(OfflineMapRefusal.NOT_MAP, OfflineMapRules.refusalForFormat(null))
        assertEquals(OfflineMapRefusal.NOT_MAP, OfflineMapRules.refusalForFormat("  "))
    }

    @Test
    fun tmsRowFlipsUnlessTheFileStoredXyz() {
        assertEquals(1256, OfflineMapRules.tmsRow(11, 791, rowsFlipped = false))
        assertEquals(791, OfflineMapRules.tmsRow(11, 791, rowsFlipped = true))
    }

    @Test
    fun zoomFollowsTheFileRange() {
        assertTrue(OfflineMapRules.zoom(10, 14, 16) is OfflineZoom.ZoomIn)
        assertEquals(16, (OfflineMapRules.zoom(16, 14, 16) as OfflineZoom.Tiles).z)
        assertEquals(18, (OfflineMapRules.zoom(18, 14, 16) as OfflineZoom.Tiles).z)
        assertTrue(OfflineMapRules.zoom(19, 14, 16) is OfflineZoom.None)
    }

    @Test
    fun boundsAreWestSouthEastNorth() {
        val box = OfflineMapRules.bounds("-80.5,25.5,-80.0,26.0")
        assertEquals(-80.5, box!!.west, 0.0)
        assertTrue(box.covers(25.6, 25.8, -80.4, -80.2))
        assertFalse(box.covers(27.0, 28.0, -80.4, -80.2))
        assertNull(OfflineMapRules.bounds("nope"))
        assertNull(OfflineMapRules.bounds("0,0,0,1"))
    }

    @Test
    fun creditIsPlainTextAndANameIsNotAPath() {
        assertEquals(
            "U.S. Geological Survey",
            OfflineMapRules.plainCredit("<a href=\"https://usgs.gov\">U.S. Geological Survey</a>"),
        )
        assertEquals("county.mbtiles", OfflineMapRules.fileLabel("/storage/Download/county.mbtiles"))
        assertFalse(OfflineMapRules.plainLabel("../secret", 40).contains("/"))
        assertFalse(OfflineMapRules.plainCredit("ok\u202Emalicious").contains('\u202E'))
    }

    @Test
    fun idsAreGeneratedHexAndNothingElse() {
        assertEquals("512 B", OfflineMapRules.sizeLabel(512))
        assertEquals("1.5 KB", OfflineMapRules.sizeLabel(1536))
        assertEquals("4.0 MB", OfflineMapRules.sizeLabel(4L * 1024L * 1024L))
        assertTrue(OfflineMapRules.validId("a".repeat(32)))
        assertFalse(OfflineMapRules.validId("../a"))
        assertFalse(OfflineMapRules.validId("a".repeat(31)))
    }
}
