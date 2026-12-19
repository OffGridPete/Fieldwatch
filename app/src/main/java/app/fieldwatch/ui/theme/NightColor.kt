package app.fieldwatch.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

val LocalNightMode = staticCompositionLocalOf { false }

/** 1 is the earlier night colors. 2 is the redder words and the red map. */
val LocalNightLook = staticCompositionLocalOf { 2 }

/**
 * Map any sRGB color to a red luminance ramp (cockpit / field night display).
 * Relative brightness is kept so class chips stay distinguishable.
 */
fun nightForegroundArgb(argb: Int): Int {
    val a = (argb ushr 24) and 0xFF
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val y = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
    val nr = (0.40f + 0.60f * y).coerceIn(0f, 1f)
    val ng = (0.05f + 0.16f * y).coerceIn(0f, 1f)
    val nb = (0.05f + 0.10f * y).coerceIn(0f, 1f)
    return (a shl 24) or
        (((nr * 255f).toInt() and 0xFF) shl 16) or
        (((ng * 255f).toInt() and 0xFF) shl 8) or
        ((nb * 255f).toInt() and 0xFF)
}

fun Color.asNightForeground(): Color = Color(nightForegroundArgb(toArgb()))

/**
 * Map pictures while Night mode is on, row-major 4×5.
 * The picture stays red. A little green keeps the brightness steps readable.
 * Dark ground is not crushed to one red.
 * The rest of the screen keeps [nightForegroundArgb]. A day picture stays as it is.
 */
fun nightMapMatrix(): FloatArray {
    val yr = 0.2126f
    val yg = 0.7152f
    val yb = 0.0722f
    val lift = 0.06f
    val span = 0.94f
    val green = 0.16f
    val blue = 0.04f
    return floatArrayOf(
        span * yr, span * yg, span * yb, 0f, lift,
        green * yr, green * yg, green * yb, 0f, 0f,
        blue * yr, blue * yg, blue * yb, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
}

/**
 * Night mode 1 map pictures. Most of each color stays, and a red cast is added.
 * Parks and water still read as themselves. Night mode 2 uses [nightMapMatrix].
 */
fun nightMapSoftMatrix(): FloatArray {
    val yr = 0.2126f
    val yg = 0.7152f
    val yb = 0.0722f
    val keep = 0.78f
    val bias = 0.22f
    val lift = 0.02f
    return floatArrayOf(
        keep + bias * yr, bias * yg, bias * yb, 0f, lift,
        0f, keep, 0f, 0f, 0f,
        0f, 0f, keep, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
}

/** Night mode 2 draws the drive line black so it reads on the red map. */
fun nightRouteInk(redNight: Boolean, day: Color): Color = if (redNight) Color.Black else day

/**
 * Ring on the start dot. Night mode 2 uses a bright red so the start shows on
 * the dark streets. The center stays black. Day and Night mode 1 keep white.
 */
fun nightStartRing(redNight: Boolean): Color = if (redNight) Color(0xFFFF3B30) else Color.White

/** Ring on you. Night mode 2 uses black so it reads on the bright red ground. */
fun nightYouRing(redNight: Boolean): Color = if (redNight) Color.Black else Color.White

/** Identity when [night] is false — day/dark colors are unchanged. */
fun Color.nightIf(night: Boolean): Color = if (night) asNightForeground() else this
