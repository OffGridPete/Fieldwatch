package app.fieldwatch.domain

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Shareable evidence for one signature-candidate family, or the whole list.
 * The log has no raw advertisement and no packet capture. Manufacturer data
 * is what the log kept. Where this phone was is left out.
 */
object CandidateExport {
    const val FORMAT = "fieldwatch-signature-candidates"
    const val FORMAT_VERSION = 1

    const val PURPOSE =
        "Unmatched radios that share an on-air id. Each candidate has the proposed rule and the radios. " +
            "Manufacturer data is what the log kept, and a long payload may be cut. " +
            "Where this phone was is left out. Pattern match, not a person."

    fun json(
        report: CandidateReport,
        onlyId: String?,
        appVersion: String,
        exportedAt: String,
    ): String {
        val chosen = if (onlyId == null) {
            report.families
        } else {
            report.families.filter { it.id == onlyId }.ifEmpty {
                error("No candidate $onlyId")
            }
        }
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("formatVersion", FORMAT_VERSION)
        root.put("appVersion", appVersion)
        root.put("exportedAt", exportedAt)
        root.put("purpose", PURPOSE)
        root.put("search", searchOf(report))
        root.put("selection", if (onlyId == null) "all" else "one")
        val candidates = JSONArray()
        chosen.forEach { candidates.put(candidateOf(it)) }
        root.put("candidates", candidates)
        return root.toString(2)
    }

    private fun searchOf(report: CandidateReport): JSONObject = JSONObject()
        .put("uniqueRadios", report.uniqueRadios)
        .put("unmatched", report.unmatchedRadios)
        .put("skippedRandomized", report.skippedRandomized)
        .put("skippedHouseLike", report.skippedHouseLike)
        .put("skippedOther", report.skippedOther)
        .put("sourceLabel", report.sourceLabel)

    private fun candidateOf(candidate: SignatureCandidate): JSONObject {
        val rules = JSONArray()
        candidate.rules.forEach { rules.put(ruleOf(it)) }
        val radios = JSONArray()
        candidate.radios
            .sortedWith(compareBy({ it.mac }, { it.kind.name }))
            .forEach { radios.put(radioOf(it)) }
        return JSONObject()
            .put("id", candidate.id)
            .put("proposedName", candidate.proposedName)
            .put("class", candidate.kind.name)
            .put("radio", candidate.radioKind.name)
            .put("distinctRadios", candidate.distinctRadios)
            .put("why", candidate.why)
            .put("notes", candidate.notes)
            .put("rules", rules)
            .put("radios", radios)
    }

    private fun ruleOf(rule: MatchRule): JSONObject {
        val obj = JSONObject()
            .put("kind", rule.kind.name)
            .put("text", rule.text)
        if (rule.companyId != 0) obj.put("companyId", "0x%04X".format(rule.companyId))
        if (rule.dataPrefixHex.isNotBlank()) obj.put("dataPrefixHex", rule.dataPrefixHex)
        rule.radio?.let { obj.put("radio", it.name) }
        return obj
    }

    private fun radioOf(radio: LogRadio): JSONObject {
        val obj = JSONObject()
            .put("kind", radio.kind.name)
            .put("mac", radio.mac)
            .put("name", radio.name)
            .put("hiddenSsid", radio.hiddenSsid)
        radio.vendor?.let { obj.put("vendor", it) }
        obj.put("randomized", radio.randomized)
            .put("rssi", radio.rssi)
            .put("hits", radio.hits)
            .put("firstSeen", Instant.ofEpochMilli(radio.firstSeen).toString())
            .put("firstSeenEpochMs", radio.firstSeen)
            .put("lastSeen", Instant.ofEpochMilli(radio.lastSeen).toString())
            .put("lastSeenEpochMs", radio.lastSeen)
        if (radio.kind == RadioKind.WIFI) {
            obj.put("channel", radio.channel)
            obj.put("frequencyMhz", radio.frequencyMhz)
        }
        radio.manufacturerId?.let { obj.put("manufacturerId", "0x%04X".format(it)) }
        if (radio.manufacturerDataHex.isNotBlank()) obj.put("manufacturerData", radio.manufacturerDataHex)
        obj.put("serviceUuids", strings(radio.serviceUuids))
        obj.put("vendorIeOuis", strings(radio.vendorIeOuis))
        return obj
    }

    private fun strings(values: List<String>): JSONArray {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        return arr
    }
}
