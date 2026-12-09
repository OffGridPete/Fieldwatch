package app.fieldwatch.domain

/**
 * Rules for a raster MBTiles file the user already has.
 * The file is untrusted. These checks do not run its SQL, HTML, or names.
 */
enum class OfflineMapKind { PNG, JPG, WEBP }

/** Why a file was not kept. [MISSING] is a saved choice whose copy is gone. */
enum class OfflineMapRefusal {
    STORAGE,
    COPY,
    NOT_MAP,
    VECTOR,
    FORMAT,
    TABLE,
    EMPTY,
    OPEN,
    MISSING,
}

data class OfflineMapBounds(
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double,
) {
    fun covers(southV: Double, northV: Double, westV: Double, eastV: Double): Boolean {
        return northV > south && southV < north && eastV > west && westV < east
    }
}

/** What the map loader needs. [missing] draws nothing and does not use the network. */
data class OfflineMapDraw(
    val id: String,
    val minZoom: Int,
    val maxZoom: Int,
    val west: Double?,
    val south: Double?,
    val east: Double?,
    val north: Double?,
    val rowsFlipped: Boolean,
    val credit: String,
    val missing: Boolean = false,
) {
    fun bounds(): OfflineMapBounds? {
        val w = west ?: return null
        val s = south ?: return null
        val e = east ?: return null
        val n = north ?: return null
        if (!w.isFinite() || !s.isFinite() || !e.isFinite() || !n.isFinite()) return null
        if (n <= s || e <= w) return null
        return OfflineMapBounds(w, s, e, n)
    }

    companion object {
        fun missing(id: String) = OfflineMapDraw(
            id = id,
            minZoom = 0,
            maxZoom = 0,
            west = null,
            south = null,
            east = null,
            north = null,
            rowsFlipped = false,
            credit = "",
            missing = true,
        )
    }
}

sealed class OfflineZoom {
    data object None : OfflineZoom()
    data object ZoomIn : OfflineZoom()
    data class Tiles(val z: Int) : OfflineZoom()
}

object OfflineMapRules {
    const val MAX_TILE_BYTES = 2_000_000
    const val MAX_TILE_PX = 2048
    const val OVERZOOM = 2
    private val idShape = Regex("^[0-9a-f]{32}$")

    fun validId(id: String): Boolean = idShape.matches(id)

    /** Copied file size. Tenths for KB, MB, and GB. */
    fun sizeLabel(bytes: Long): String {
        val n = bytes.coerceAtLeast(0L)
        if (n < 1024L) return "$n B"
        val kb = n / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
        return String.format(java.util.Locale.US, "%.1f GB", mb / 1024.0)
    }

    /** Null when the format can be drawn. */
    fun refusalForFormat(format: String?): OfflineMapRefusal? = when (kindRead(format)) {
        FormatRead.Raster -> null
        FormatRead.Vector -> OfflineMapRefusal.VECTOR
        FormatRead.Other -> OfflineMapRefusal.FORMAT
        FormatRead.Missing -> OfflineMapRefusal.NOT_MAP
    }

    fun kind(format: String?): OfflineMapKind? = when (kindRead(format)) {
        FormatRead.Raster -> rasterKind(format)
        else -> null
    }

    /** TMS row. [rowsFlipped] skips the flip when a file stored XYZ rows. */
    fun tmsRow(z: Int, y: Int, rowsFlipped: Boolean): Int {
        val zoom = z.coerceIn(0, 22)
        val n = 1 shl zoom
        val row = y.coerceIn(0, n - 1)
        return if (rowsFlipped) row else n - 1 - row
    }

    /**
     * One zoom for the view. Coarser than [minZoom] asks the user to zoom in.
     * Closer than [maxZoom] by more than [OVERZOOM] stays a plain trace.
     */
    fun zoom(ideal: Int, minZoom: Int, maxZoom: Int): OfflineZoom {
        val minZ = minZoom.coerceIn(0, 22)
        val maxZ = maxZoom.coerceIn(0, 22)
        if (maxZ < minZ) return OfflineZoom.None
        if (ideal < minZ) return OfflineZoom.ZoomIn
        if (ideal > maxZ + OVERZOOM) return OfflineZoom.None
        return OfflineZoom.Tiles(ideal.coerceIn(minZ, maxZ + OVERZOOM))
    }

    /** West, south, east, north. Anything else is no bounds. */
    fun bounds(raw: String?): OfflineMapBounds? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(',')
        if (parts.size != 4) return null
        val nums = parts.map { it.trim().toDoubleOrNull() ?: return null }
        val box = OfflineMapBounds(nums[0], nums[1], nums[2], nums[3])
        if (box.north <= box.south || box.east <= box.west) return null
        if (box.west < -180.0 || box.east > 180.0 || box.south < -90.0 || box.north > 90.0) return null
        return box
    }

    /** Screen label. Not a path. */
    fun plainLabel(raw: String, limit: Int): String {
        val out = StringBuilder()
        for (ch in raw) {
            when {
                ch == '\n' || ch == '\r' || ch == '\t' -> out.append(' ')
                ch == '/' || ch == '\\' -> out.append(' ')
                ch.code < 32 -> Unit
                ch in '\u202A'..'\u202E' -> Unit
                ch == '\u2066' || ch == '\u2067' || ch == '\u2068' || ch == '\u2069' -> Unit
                ch == '\u200E' || ch == '\u200F' || ch == '\uFEFF' -> Unit
                else -> out.append(ch)
            }
        }
        return out.toString().replace(Regex("\\s+"), " ").trim().take(limit.coerceAtLeast(0))
    }

    /** Attribution is plain text. Tags are not drawn. */
    fun plainCredit(raw: String): String {
        val noTags = raw.replace(Regex("<[^>]*>"), " ")
        val named = noTags
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        return plainLabel(named, 240)
    }

    fun fileLabel(displayName: String?): String {
        val base = displayName.orEmpty().substringAfterLast('/').substringAfterLast('\\')
        return plainLabel(base, 80)
    }

    private enum class FormatRead { Raster, Vector, Other, Missing }

    private fun kindRead(format: String?): FormatRead {
        val token = format?.trim()?.lowercase().orEmpty()
        if (token.isEmpty()) return FormatRead.Missing
        return when (token) {
            "png", "image/png",
            "jpg", "jpeg", "image/jpg", "image/jpeg",
            "webp", "image/webp",
            -> FormatRead.Raster
            "pbf", "mvt",
            "application/x-protobuf",
            "application/vnd.mapbox-vector-tile",
            -> FormatRead.Vector
            else -> FormatRead.Other
        }
    }

    private fun rasterKind(format: String?): OfflineMapKind {
        val token = format?.trim()?.lowercase().orEmpty()
        return when (token) {
            "jpg", "jpeg", "image/jpg", "image/jpeg" -> OfflineMapKind.JPG
            "webp", "image/webp" -> OfflineMapKind.WEBP
            else -> OfflineMapKind.PNG
        }
    }
}
