package app.fieldwatch.domain

import java.util.Locale

/**
 * Folds Wi-Fi radios that advertise the same name. A hidden name, a blank name,
 * and Bluetooth stay on their own rows. A name shared by one radio stays a row.
 * The fold sits where the first of those radios already was. Members keep that
 * order, which is the selected sort. The fold does not sort them again.
 */
object WifiNameFold {
    data class Bundle(
        val key: String,
        val name: String,
        val members: List<Sighting>,
        /** Loudest measured reading. Null when none of the radios has one. */
        val strongest: Int?,
        /** One radio is open and another is protected. */
        val mixed: Boolean,
    )

    sealed class Row {
        data class Single(val device: Sighting) : Row()
        data class Head(val bundle: Bundle) : Row()
        data class Member(val device: Sighting) : Row()
    }

    fun lay(
        devices: List<Sighting>,
        open: Set<String>,
    ): List<Row> {
        val membersOf = LinkedHashMap<String, MutableList<Sighting>>()
        val titleOf = HashMap<String, String>()
        for (device in devices) {
            val key = nameKey(device) ?: continue
            val list = membersOf.getOrPut(key) { ArrayList() }
            list += device
            if (key !in titleOf) titleOf[key] = device.name.trim()
        }
        val grouped = HashSet<String>()
        for ((key, members) in membersOf) {
            if (members.size >= 2) grouped += key
        }
        val seen = HashSet<String>()
        val out = ArrayList<Row>(devices.size)
        for (device in devices) {
            val key = nameKey(device)
            if (key == null || key !in grouped) {
                out += Row.Single(device)
                continue
            }
            if (!seen.add(key)) continue
            val members = membersOf.getValue(key)
            val measured = members.map { it.rssi }.filter { Rssi.measured(it) }
            out += Row.Head(
                Bundle(
                    key = key,
                    name = titleOf.getValue(key),
                    members = members,
                    strongest = measured.maxOrNull(),
                    mixed = mixed(members),
                ),
            )
            if (key in open) {
                for (member in members) out += Row.Member(member)
            }
        }
        return out
    }

    /**
     * Other live radios that advertise this radio's name, in [devices] order.
     * A hidden name, a blank name, a name that is only the address, and Bluetooth
     * have none. This radio is not in the list.
     */
    fun others(devices: List<Sighting>, device: Sighting): List<Sighting> {
        val key = nameKey(device) ?: return emptyList()
        val out = ArrayList<Sighting>()
        for (other in devices) {
            if (other.key == device.key) continue
            if (nameKey(other) == key) out += other
        }
        return out
    }

    /** Group key when this radio is inside a fold of two or more. */
    fun groupKey(devices: List<Sighting>, deviceKey: String): String? {
        val device = devices.firstOrNull { it.key == deviceKey } ?: return null
        val key = nameKey(device) ?: return null
        var count = 0
        for (other in devices) {
            if (nameKey(other) == key) count += 1
            if (count >= 2) return key
        }
        return null
    }

    fun rowIndex(rows: List<Row>, deviceKey: String): Int = rows.indexOfFirst { row ->
        when (row) {
            is Row.Single -> row.device.key == deviceKey
            is Row.Member -> row.device.key == deviceKey
            is Row.Head -> false
        }
    }

    fun rowKey(row: Row): String = when (row) {
        is Row.Single -> row.device.key
        is Row.Head -> "ap-${row.bundle.key}"
        is Row.Member -> row.device.key
    }

    private fun nameKey(device: Sighting): String? {
        if (device.kind != RadioKind.WIFI || device.hiddenSsid) return null
        val name = device.name.trim()
        if (name.isEmpty() || name.equals(device.mac, ignoreCase = true)) return null
        return name.lowercase(Locale.ROOT)
    }

    private fun mixed(members: List<Sighting>): Boolean {
        var open = false
        var protected = false
        for (device in members) {
            when (access(device)) {
                Access.OPEN -> open = true
                Access.PROTECTED -> protected = true
                Access.UNKNOWN -> Unit
            }
        }
        return open && protected
    }

    private enum class Access { UNKNOWN, OPEN, PROTECTED }

    private fun access(device: Sighting): Access {
        val marks = TrustedSecurity.parse(device.facts.security ?: device.facts.capabilities)
        if (marks.isEmpty()) return Access.UNKNOWN
        if (marks.any { it.rank >= 1 }) return Access.PROTECTED
        if (marks.any { it.rank == 0 }) return Access.OPEN
        return Access.UNKNOWN
    }
}
