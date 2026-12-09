package app.fieldwatch.domain

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Sun height at a place and a moment.
 * Dark means civil twilight: the sun is more than 6 degrees below the horizon.
 */
object Solar {
    fun isDark(lat: Double, lon: Double, atMillis: Long): Boolean {
        if (!PayloadLocation.validCoord(lat, lon)) return false
        return altitudeDegrees(lat, lon, atMillis) < -6.0
    }

    internal fun altitudeDegrees(latDeg: Double, lonDeg: Double, epochMs: Long): Double {
        val jd = epochMs / 86_400_000.0 + 2_440_587.5
        val t = (jd - 2_451_545.0) / 36_525.0
        val meanLon = wrap(280.46646 + t * (36_000.76983 + t * 0.0003032))
        val anomaly = 357.52911 + t * (35_999.05029 - 0.0001537 * t)
        val anomalyRad = rad(anomaly)
        val center = (1.914602 - t * (0.004817 + 0.000014 * t)) * sin(anomalyRad) +
            (0.019993 - 0.000101 * t) * sin(2.0 * anomalyRad) +
            0.000289 * sin(3.0 * anomalyRad)
        val sunLon = meanLon + center
        val omega = rad(125.04 - 1_934.136 * t)
        val apparent = sunLon - 0.00569 - 0.00478 * sin(omega)
        val obliquity0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliquity = obliquity0 + 0.00256 * cos(omega)
        val declination = asin(sin(rad(obliquity)) * sin(rad(apparent)))
        val eccentricity = 0.016708634
        val y = tan(rad(obliquity / 2.0)).let { it * it }
        val meanLonRad = rad(meanLon)
        val equationMinutes = deg(
            y * sin(2.0 * meanLonRad) -
                2.0 * eccentricity * sin(anomalyRad) +
                4.0 * eccentricity * y * sin(anomalyRad) * cos(2.0 * meanLonRad) -
                0.5 * y * y * sin(4.0 * meanLonRad) -
                1.25 * eccentricity * eccentricity * sin(2.0 * anomalyRad),
        ) * 4.0
        val minuteOfDay = ((epochMs % 86_400_000L) + 86_400_000L) % 86_400_000L / 60_000.0
        val hourAngle = (minuteOfDay + equationMinutes + 4.0 * lonDeg) / 4.0 - 180.0
        val lat = rad(latDeg)
        val sine = sin(lat) * sin(declination) + cos(lat) * cos(declination) * cos(rad(hourAngle))
        return deg(asin(sine.coerceIn(-1.0, 1.0)))
    }

    private fun rad(deg: Double): Double = deg * PI / 180.0

    private fun deg(rad: Double): Double = rad * 180.0 / PI

    private fun wrap(deg: Double): Double {
        val spun = deg % 360.0
        return if (spun < 0.0) spun + 360.0 else spun
    }
}
