package app.fieldwatch.domain

import java.util.Locale

/**
 * Country and operator for a stored network code. The code stays on screen.
 * A missing name leaves that line off. This is who the code is assigned to.
 */
object CellPlmn {
    fun country(plmn: String): String? {
        val code = mcc(plmn) ?: return null
        if (code == 1) return null
        if (code == 999) return LanguageText.text("cell.private")
        val iso = CellPlmnData.countryIso[code] ?: return null
        val name = Locale.Builder().setRegion(iso.uppercase(Locale.US)).build()
            .getDisplayCountry(LanguageText.dateLocale())
        if (name.isBlank() || name.equals(iso, ignoreCase = true)) return null
        return name
    }

    /** MCC 001. Reserved for test equipment. */
    fun testNetwork(plmn: String): Boolean = mcc(plmn) == 1

    fun operator(plmn: String): String? {
        if (mcc(plmn) == null) return null
        return CellPlmnData.operator[plmn]
    }

    private fun mcc(plmn: String): Int? {
        val parts = plmn.split('-')
        if (parts.size != 2) return null
        val mcc = parts[0]
        val mnc = parts[1]
        if (mcc.length != 3 || mnc.length !in 2..3) return null
        if (!mcc.all { it.isDigit() } || !mnc.all { it.isDigit() }) return null
        return mcc.toInt()
    }
}
