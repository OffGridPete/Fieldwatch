package app.fieldwatch.domain

/**
 * How many other Wi-Fi radios this phone has already heard on the same channel.
 * Frequency is the match, because channel 1 exists on 2.4 GHz and on 6 GHz.
 * A missing frequency is not matched on the channel number alone.
 */
object ChannelCompany {
    /** Null when this radio is not Wi-Fi, or it has no channel and no frequency. */
    fun others(devices: List<Sighting>, device: Sighting): Int? {
        if (device.kind != RadioKind.WIFI) return null
        if (device.channel <= 0 && device.frequencyMhz <= 0) return null
        var count = 0
        for (other in devices) {
            if (other.kind != RadioKind.WIFI || other.key == device.key) continue
            if (sameChannel(device, other)) count++
        }
        return count
    }

    fun sentence(count: Int): String = when (count) {
        0 -> LanguageText.text("ui.wifi.channel.none")
        1 -> LanguageText.text("ui.wifi.channel.other")
        else -> LanguageText.text("ui.wifi.channel.others", mapOf("n" to count.toString()))
    }

    /** Normalized addresses of Wi-Fi radios this phone has already heard. */
    fun heardWifi(devices: List<Sighting>): Set<String> = devices.mapNotNullTo(HashSet()) { row ->
        if (row.kind == RadioKind.WIFI) MacUtil.normalize(row.mac) else null
    }

    private fun sameChannel(a: Sighting, b: Sighting): Boolean {
        val left = a.frequencyMhz
        val right = b.frequencyMhz
        if (left > 0 && right > 0) return left == right
        if (left > 0 || right > 0) return false
        return a.channel > 0 && a.channel == b.channel
    }
}
