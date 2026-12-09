package app.fieldwatch.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import app.fieldwatch.domain.OfflineMapBounds
import app.fieldwatch.domain.OfflineMapDraw
import app.fieldwatch.domain.OfflineMapRefusal
import app.fieldwatch.domain.OfflineMapRules
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import kotlin.coroutines.coroutineContext

/**
 * Raster MBTiles copies in app storage, outside the saved-picture folder.
 * Opened read-only. The app's own queries only. Names are labels, not paths.
 */
class OfflineMapStore(private val root: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()

    init {
        root.mkdirs()
    }

    fun list(): List<OfflineMapEntry> = synchronized(lock) { readCatalog() }

    fun get(id: String): OfflineMapEntry? {
        if (!OfflineMapRules.validId(id)) return null
        return list().firstOrNull { it.id == id }
    }

    /** [OfflineMapDraw.missing] when the choice is set and the copy is gone. */
    fun draw(id: String): OfflineMapDraw? {
        if (id.isBlank()) return null
        val entry = get(id) ?: return OfflineMapDraw.missing(id)
        return entry.toDraw()
    }

    fun setRowsFlipped(id: String, flipped: Boolean) {
        if (!OfflineMapRules.validId(id)) return
        synchronized(lock) {
            val next = readCatalog().map { if (it.id == id) it.copy(rowsFlipped = flipped) else it }
            writeCatalog(next)
        }
    }

    fun remove(id: String) {
        if (!OfflineMapRules.validId(id)) return
        synchronized(lock) {
            writeCatalog(readCatalog().filterNot { it.id == id })
            fileFor(id)?.delete()
        }
    }

    /**
     * Copy [uri] into app storage and keep it only when the checks pass.
     * A failure deletes the partial copy. [onProgress] is copied bytes and total, or -1.
     */
    suspend fun import(
        context: Context,
        uri: Uri,
        onProgress: (copied: Long, total: Long) -> Unit,
    ): OfflineImport {
        val id = UUID.randomUUID().toString().replace("-", "")
        val part = File(root, "$id.part")
        val dest = File(root, "$id.mbtiles")
        try {
            val picked = pickedName(context, uri)
            val declared = picked.size
            if (declared > 0 && declared > freeBytes() - HEADROOM) {
                return OfflineImport.Refused(OfflineMapRefusal.STORAGE)
            }
            val copied = copyTo(context, uri, part, declared, onProgress)
            if (copied < 0) {
                part.delete()
                return OfflineImport.Refused(
                    if (freeBytes() < HEADROOM) OfflineMapRefusal.STORAGE else OfflineMapRefusal.COPY,
                )
            }
            coroutineContext.ensureActive()
            if (!part.renameTo(dest)) {
                part.delete()
                dest.delete()
                return OfflineImport.Refused(OfflineMapRefusal.COPY)
            }
            val inspected = inspect(dest, picked.label)
            if (inspected.refusal != null) {
                dest.delete()
                return OfflineImport.Refused(inspected.refusal)
            }
            val entry = inspected.entry.copy(id = id, bytes = dest.length())
            synchronized(lock) {
                writeCatalog(readCatalog() + entry)
            }
            return OfflineImport.Kept(entry)
        } catch (e: kotlinx.coroutines.CancellationException) {
            part.delete()
            dest.delete()
            throw e
        } catch (_: Exception) {
            part.delete()
            dest.delete()
            synchronized(lock) { writeCatalog(readCatalog().filterNot { it.id == id }) }
            return OfflineImport.Refused(OfflineMapRefusal.OPEN)
        }
    }

    /** One tile blob, or null when that spot is blank. Never throws. */
    fun readTile(draw: OfflineMapDraw, z: Int, x: Int, y: Int): ByteArray? {
        if (draw.missing || !OfflineMapRules.validId(draw.id)) return null
        val file = fileFor(draw.id) ?: return null
        if (!file.isFile) return null
        val row = OfflineMapRules.tmsRow(z, y, draw.rowsFlipped)
        val db = openRead(file) ?: return null
        return try {
            db.rawQuery(
                "SELECT length(tile_data), tile_data FROM tiles " +
                    "WHERE zoom_level=? AND tile_column=? AND tile_row=? LIMIT 1",
                arrayOf(z.toString(), x.toString(), row.toString()),
            ).use { cursor ->
                if (!cursor.moveToFirst()) return null
                val length = cursor.getLong(0)
                if (length < 32L || length > OfflineMapRules.MAX_TILE_BYTES) return null
                cursor.getBlob(1)
            }
        } catch (_: Exception) {
            null
        } finally {
            db.close()
        }
    }

    /** False when the copy cannot be opened. */
    fun canOpen(id: String): Boolean {
        val file = fileFor(id) ?: return false
        if (!file.isFile) return false
        val db = openRead(file) ?: return false
        db.close()
        return true
    }

    private fun inspect(file: File, fallbackLabel: String): Inspected {
        val db = openRead(file) ?: return Inspected(OfflineMapRefusal.NOT_MAP, OfflineMapEntry())
        db.use {
            if (hasTrigger(it)) return Inspected(OfflineMapRefusal.TABLE, OfflineMapEntry())
            if (!isPlainTilesTable(it)) return Inspected(OfflineMapRefusal.TABLE, OfflineMapEntry())
            if (!hasTileColumns(it)) return Inspected(OfflineMapRefusal.NOT_MAP, OfflineMapEntry())
            val meta = readMetadata(it) ?: return Inspected(OfflineMapRefusal.NOT_MAP, OfflineMapEntry())
            val format = meta["format"]
            val refused = OfflineMapRules.refusalForFormat(format)
            if (refused != null) return Inspected(refused, OfflineMapEntry())
            if (!hasTile(it)) return Inspected(OfflineMapRefusal.EMPTY, OfflineMapEntry())
            val zoom = zooms(it, meta)
            if (zoom == null) return Inspected(OfflineMapRefusal.NOT_MAP, OfflineMapEntry())
            val bounds = OfflineMapRules.bounds(meta["bounds"])
            val named = OfflineMapRules.plainLabel(meta["name"].orEmpty(), 80).ifBlank { fallbackLabel }
            val label = named.ifBlank { "Map file" }
            val credit = OfflineMapRules.plainCredit(meta["attribution"].orEmpty()).ifBlank { label }
            return Inspected(
                null,
                OfflineMapEntry(
                    id = "",
                    label = label,
                    credit = credit,
                    minZoom = zoom.first,
                    maxZoom = zoom.second,
                    west = bounds?.west,
                    south = bounds?.south,
                    east = bounds?.east,
                    north = bounds?.north,
                    bytes = file.length(),
                ),
            )
        }
    }

    private fun hasTrigger(db: SQLiteDatabase): Boolean {
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='trigger' LIMIT 1", null).use {
            return it.moveToFirst()
        }
    }

    private fun isPlainTilesTable(db: SQLiteDatabase): Boolean {
        db.rawQuery(
            "SELECT type FROM sqlite_master WHERE name=? LIMIT 1",
            arrayOf("tiles"),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return false
            return cursor.getString(0) == "table"
        }
    }

    private fun hasTileColumns(db: SQLiteDatabase): Boolean {
        val found = HashSet<String>()
        db.rawQuery("PRAGMA table_info(tiles)", null).use { cursor ->
            val name = cursor.getColumnIndex("name")
            if (name < 0) return false
            while (cursor.moveToNext()) found += cursor.getString(name)
        }
        return "zoom_level" in found && "tile_column" in found &&
            "tile_row" in found && "tile_data" in found
    }

    private fun readMetadata(db: SQLiteDatabase): Map<String, String>? {
        return try {
            val out = HashMap<String, String>()
            db.rawQuery("SELECT name, value FROM metadata", null).use { cursor ->
                val nameCol = cursor.getColumnIndex("name")
                val valueCol = cursor.getColumnIndex("value")
                if (nameCol < 0 || valueCol < 0) return null
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol)?.trim().orEmpty()
                    if (name.isEmpty() || name.length > 64) continue
                    val value = cursor.getString(valueCol).orEmpty().take(2_000)
                    out.putIfAbsent(name, value)
                }
            }
            out
        } catch (_: Exception) {
            null
        }
    }

    private fun hasTile(db: SQLiteDatabase): Boolean {
        db.rawQuery("SELECT zoom_level FROM tiles LIMIT 1", null).use { return it.moveToFirst() }
    }

    private fun zooms(db: SQLiteDatabase, meta: Map<String, String>): Pair<Int, Int>? {
        val statedMin = meta["minzoom"]?.toIntOrNull()
        val statedMax = meta["maxzoom"]?.toIntOrNull()
        if (statedMin != null && statedMax != null) {
            val minZ = statedMin.coerceIn(0, 22)
            val maxZ = statedMax.coerceIn(0, 22)
            if (maxZ < minZ) return null
            return minZ to maxZ
        }
        return try {
            db.rawQuery("SELECT MIN(zoom_level), MAX(zoom_level) FROM tiles", null).use { cursor ->
                if (!cursor.moveToFirst()) return null
                val minZ = cursor.getInt(0).coerceIn(0, 22)
                val maxZ = cursor.getInt(1).coerceIn(0, 22)
                if (maxZ < minZ) null else minZ to maxZ
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun copyTo(
        context: Context,
        uri: Uri,
        dest: File,
        declared: Long,
        onProgress: (Long, Long) -> Unit,
    ): Long {
        val input = context.contentResolver.openInputStream(uri) ?: return -1
        val free = freeBytes()
        val limit = if (free <= 0L) Long.MAX_VALUE else (free - HEADROOM).coerceAtLeast(0L)
        return input.use { stream ->
            dest.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var copied = 0L
                while (true) {
                    coroutineContext.ensureActive()
                    val n = stream.read(buf)
                    if (n < 0) break
                    copied += n
                    if (copied > limit) return -1
                    out.write(buf, 0, n)
                    onProgress(copied, declared)
                }
                copied
            }
        }
    }

    private fun pickedName(context: Context, uri: Uri): Picked {
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val name = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val size = it.getColumnIndex(OpenableColumns.SIZE)
                val label = if (name >= 0) OfflineMapRules.fileLabel(it.getString(name)) else ""
                val bytes = if (size >= 0 && !it.isNull(size)) it.getLong(size) else -1L
                return Picked(label, bytes)
            }
        }
        return Picked("", -1L)
    }

    private fun freeBytes(): Long {
        val stat = StatFs(root.absolutePath)
        return stat.availableBytes
    }

    private fun openRead(file: File): SQLiteDatabase? {
        return try {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun fileFor(id: String): File? {
        if (!OfflineMapRules.validId(id)) return null
        val file = File(root, "$id.mbtiles")
        if (file.parentFile?.canonicalFile != root.canonicalFile) return null
        return file
    }

    private fun readCatalog(): List<OfflineMapEntry> {
        val file = File(root, CATALOG)
        if (!file.isFile) return emptyList()
        return try {
            json.decodeFromString(ListSerializer(OfflineMapEntry.serializer()), file.readText())
                .filter { OfflineMapRules.validId(it.id) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeCatalog(entries: List<OfflineMapEntry>) {
        val file = File(root, CATALOG)
        val tmp = File(root, "$CATALOG.part")
        tmp.writeText(json.encodeToString(ListSerializer(OfflineMapEntry.serializer()), entries))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    private data class Picked(val label: String, val size: Long)
    private data class Inspected(val refusal: OfflineMapRefusal?, val entry: OfflineMapEntry)

    companion object {
        private const val CATALOG = "catalog.json"
        private const val HEADROOM = 8L * 1024L * 1024L

        fun create(context: Context): OfflineMapStore =
            OfflineMapStore(File(context.filesDir, "offline-maps"))
    }
}

@Serializable
data class OfflineMapEntry(
    val id: String = "",
    val label: String = "",
    val credit: String = "",
    val minZoom: Int = 0,
    val maxZoom: Int = 0,
    val west: Double? = null,
    val south: Double? = null,
    val east: Double? = null,
    val north: Double? = null,
    val bytes: Long = 0,
    val rowsFlipped: Boolean = false,
) {
    fun toDraw(): OfflineMapDraw = OfflineMapDraw(
        id = id,
        minZoom = minZoom,
        maxZoom = maxZoom,
        west = west,
        south = south,
        east = east,
        north = north,
        rowsFlipped = rowsFlipped,
        credit = credit.ifBlank { label },
    )

    fun bounds(): OfflineMapBounds? = toDraw().bounds()
}

sealed class OfflineImport {
    data class Kept(val entry: OfflineMapEntry) : OfflineImport()
    data class Refused(val reason: OfflineMapRefusal) : OfflineImport()
}
