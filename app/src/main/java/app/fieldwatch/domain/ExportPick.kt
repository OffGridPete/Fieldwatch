package app.fieldwatch.domain

import java.util.Locale

/**
 * Signatures kept in one Share or Save file.
 * Empty writes the whole file. The live list, Filters, and the saved sit and log stay complete.
 * A class name is an older saved pick. It means every signature in that class.
 * A deleted signature is dropped. If none remain, the pick is the whole file.
 */
data class ExportPick(
    val fleetIds: Set<String> = emptySet(),
    val className: String = "",
) {
    fun isAll(): Boolean = fleetIds.isEmpty() && className.isBlank()

    fun resolved(fleets: List<Fleet>): ExportPick = resolve(fleets)

    /** All keeps every radio. A pick keeps a radio that matched any selected signature. */
    fun keeps(fleetIds: Set<String>, fleets: List<Fleet>): Boolean =
        keeps(fleetIds, fleets.associateBy { it.id })

    fun keeps(fleetIds: Set<String>, byId: Map<String, Fleet>): Boolean {
        val pick = resolve(byId.values.toList())
        if (pick.fleetIds.isEmpty()) return true
        return fleetIds.any { it in pick.fleetIds }
    }

    /**
     * One signature uses its name. A whole class uses the class label.
     * Two or three names are listed. More than that is a count.
     */
    fun label(fleets: List<Fleet>): String {
        val chosen = chosen(fleets)
        if (chosen.isEmpty()) return ""
        if (chosen.size == 1) return chosen.single().name.trim()
        soleClassLabel(chosen, fleets)?.let { return it }
        if (chosen.size <= 3) return chosen.joinToString(", ") { it.name.trim() }
        return LanguageText.text("live.signatures", mapOf("n" to chosen.size.toString()))
    }

    /** File-name token. Blank when All, or when one name has no letters or digits. */
    fun slug(fleets: List<Fleet>): String {
        val chosen = chosen(fleets)
        if (chosen.isEmpty()) return ""
        if (chosen.size == 1) return slugOf(chosen.single().name)
        soleClassLabel(chosen, fleets)?.let { return slugOf(it) }
        return slugOf("${chosen.size} signatures")
    }

    /** Comma-separated ids for the settings file. Blank is All signatures. */
    fun savedField(): String = fleetIds.sorted().joinToString(",")

    /** Call on a resolved pick. Checking the last signature off returns All. */
    fun toggle(id: String): ExportPick {
        if (id.isBlank()) return this
        val next = if (id in fleetIds) fleetIds - id else fleetIds + id
        return if (next.isEmpty()) ALL else ExportPick(fleetIds = next)
    }

    /** Call on a resolved pick. [on] checks every id in [members]. Off clears them. */
    fun withMembers(members: Set<String>, on: Boolean): ExportPick {
        if (members.isEmpty()) return this
        val next = if (on) fleetIds + members else fleetIds - members
        return if (next.isEmpty()) ALL else ExportPick(fleetIds = next)
    }

    private fun resolve(fleets: List<Fleet>): ExportPick {
        if (fleetIds.isNotEmpty()) {
            val known = fleets.asSequence().map { it.id }.toSet()
            val kept = fleetIds.filter { it in known }.toSet()
            return if (kept.isEmpty()) ALL else ExportPick(fleetIds = kept)
        }
        val parsed = SignatureClass.entries.firstOrNull { it.name == className.trim() } ?: return ALL
        val folded = parsed.folded()
        if (folded !in SignatureClass.visible) return ALL
        val ids = fleets.filter { it.visibleOnPhone() && it.kind.folded() == folded }.map { it.id }.toSet()
        return if (ids.isEmpty()) ALL else ExportPick(fleetIds = ids)
    }

    private fun chosen(fleets: List<Fleet>): List<Fleet> {
        val ids = resolve(fleets).fleetIds
        if (ids.isEmpty()) return emptyList()
        return fleets.filter { it.id in ids }.sortedWith(
            compareBy(
                { it.kind.folded().label().lowercase(Locale.US) },
                { it.name.lowercase(Locale.US) },
            ),
        )
    }

    /** The class label when every visible signature in that one class is selected. */
    private fun soleClassLabel(chosen: List<Fleet>, fleets: List<Fleet>): String? {
        val kinds = chosen.map { it.kind.folded() }.distinct()
        if (kinds.size != 1) return null
        val kind = kinds.single()
        val all = fleets.filter { it.visibleOnPhone() && it.kind.folded() == kind }
        if (all.size < 2) return null
        if (chosen.map { it.id }.toSet() != all.map { it.id }.toSet()) return null
        return kind.label()
    }

    companion object {
        val ALL = ExportPick()

        fun fromSaved(className: String, fleetField: String): ExportPick {
            val ids = fleetField.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (ids.isNotEmpty()) return ExportPick(fleetIds = ids)
            val name = className.trim()
            if (name.isEmpty()) return ALL
            return ExportPick(className = name)
        }

        fun slugOf(label: String): String = label.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(24)
            .trim('-')
    }
}
