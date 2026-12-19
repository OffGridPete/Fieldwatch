package app.fieldwatch.domain

/**
 * Advertised names on a sit that matched no signature.
 * The report line is the name, the radio kind, and how many times it was heard.
 * Addresses, places, and the raw advertisement stay out.
 */
internal object UnlabeledNames {
    const val MAX_NAMES = 80

    private val MAC = Regex("""(?i)[0-9a-f]{2}(?::[0-9a-f]{2}){5}""")

    data class Row(val name: String, val kind: RadioKind, val hits: Int)

    data class List(val rows: kotlin.collections.List<Row>, val more: Int)

    fun of(devices: kotlin.collections.List<Sighting>): List {
        data class Spell(var hits: Int)
        data class Group(
            val kind: RadioKind,
            val spells: LinkedHashMap<String, Spell>,
            var matched: Boolean,
        )
        val groups = LinkedHashMap<String, Group>()
        for (device in devices) {
            val name = advertised(device) ?: continue
            val id = device.kind.name + "\u0000" + name.lowercase()
            val group = groups.getOrPut(id) { Group(device.kind, LinkedHashMap(), false) }
            val spell = group.spells.getOrPut(name) { Spell(0) }
            spell.hits += device.hitCount.coerceAtLeast(1)
            if (device.fleetIds.isNotEmpty()) group.matched = true
        }
        val rows = groups.values.mapNotNull { group ->
            if (group.matched) return@mapNotNull null
            val best = group.spells.entries.maxWith(
                compareBy<Map.Entry<String, Spell>> { it.value.hits }.thenByDescending { it.key },
            )
            Row(best.key, group.kind, group.spells.values.sumOf { it.hits })
        }.sortedWith(
            compareByDescending<Row> { it.hits }
                .thenBy { it.name.lowercase() }
                .thenBy { it.kind.name },
        )
        if (rows.size <= MAX_NAMES) return List(rows, 0)
        return List(rows.take(MAX_NAMES), rows.size - MAX_NAMES)
    }

    /** The name on the air. A blank, a hidden placeholder, or an address is not a name. */
    fun advertised(device: Sighting): String? {
        val name = device.name.trim()
        if (name.length < 2) return null
        if (name.startsWith("<")) return null
        if (name.equals(device.mac, ignoreCase = true)) return null
        if (name.equals("unnamed LE", ignoreCase = true)) return null
        if (MAC.containsMatchIn(name)) return null
        return name
    }
}
