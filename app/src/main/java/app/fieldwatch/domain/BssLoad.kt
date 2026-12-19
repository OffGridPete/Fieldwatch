package app.fieldwatch.domain

/**
 * Station count and channel utilization from a BSS Load element (id 11).
 * 255 on the utilization byte is 100%. Admission capacity is not kept.
 * The access point reports these. This phone still cannot see those devices.
 */
data class BssLoad(
    val stations: Int,
    val busyPercent: Int,
) {
    fun lines(): List<Pair<String, String>> = listOf(
        LanguageText.text("ui.ap.reports") to stations.toString(),
        LanguageText.text("ui.ap.busy") to LanguageText.text(
            "ui.ap.busy.value",
            mapOf("n" to busyPercent.toString()),
        ),
    )

    companion object {
        /** Null when the body is shorter than the five-byte element. */
        fun parse(body: ByteArray): BssLoad? {
            if (body.size < 5) return null
            val stations = (body[0].toInt() and 0xFF) or ((body[1].toInt() and 0xFF) shl 8)
            val util = body[2].toInt() and 0xFF
            val percent = kotlin.math.round(util * 100.0 / 255.0).toInt()
            return BssLoad(stations, percent)
        }
    }
}
