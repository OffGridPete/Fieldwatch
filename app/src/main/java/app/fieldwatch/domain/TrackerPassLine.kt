package app.fieldwatch.domain

import java.time.Instant
import java.util.Locale

/** One separated hear, for the drive trace. The normal log is too thin to rebuild this. */
object TrackerPassLine {
    const val HEADER = "t,mac4,rssi,mps,deg,lat,lon\n"

    fun mac4(mac: String): String {
        val hex = mac.filter { it.isDigit() || it.uppercaseChar() in 'A'..'F' }
        return hex.takeLast(4).uppercase(Locale.US)
    }

    fun format(
        at: Long,
        mac: String,
        rssi: Int,
        mps: Double?,
        deg: Double,
        lat: Double?,
        lon: Double?,
        hidePlace: Boolean,
    ): String {
        val speed = if (mps != null && mps.isFinite() && mps >= 0.0) {
            String.format(Locale.US, "%.1f", mps)
        } else {
            ""
        }
        val heading = if (deg.isFinite()) String.format(Locale.US, "%.0f", deg) else ""
        val place = !hidePlace
        val latText = if (place && lat != null && lat.isFinite()) String.format(Locale.US, "%.5f", lat) else ""
        val lonText = if (place && lon != null && lon.isFinite()) String.format(Locale.US, "%.5f", lon) else ""
        return "${Instant.ofEpochMilli(at)},${mac4(mac)},$rssi,$speed,$heading,$latText,$lonText\n"
    }
}
