package app.fieldwatch.domain

/**
 * This phone's recent GPS speed.
 * [highway] is true only after a full minute at or above [HIGHWAY_MPS],
 * with no hole longer than the speed reading Fieldwatch already trusts.
 */
class SpeedHold {
    private val lock = Any()
    private val samples = ArrayDeque<Sample>()

    fun note(at: Long, mps: Double) = synchronized(lock) {
        if (!mps.isFinite() || mps < 0.0) return
        val last = samples.lastOrNull()
        if (last != null && at < last.at) return
        if (last != null && at == last.at) samples.removeLast()
        samples.addLast(Sample(at, mps))
        val cut = at - HOLD_MS - STALE_MS
        while (samples.isNotEmpty() && samples.first().at < cut) samples.removeFirst()
    }

    /** A speed reading new enough to trust. */
    fun known(now: Long): Boolean = synchronized(lock) {
        val last = samples.lastOrNull() ?: return false
        now >= last.at && now - last.at <= STALE_MS
    }

    /**
     * True when speed has stayed at or above [HIGHWAY_MPS] for [HOLD_MS].
     * A slow sample, or a hole longer than [STALE_MS], ends the run.
     */
    fun highway(now: Long): Boolean = synchronized(lock) {
        if (samples.isEmpty()) return false
        val last = samples.last()
        if (now < last.at || now - last.at > STALE_MS) return false
        if (last.mps < HIGHWAY_MPS) return false
        var i = samples.lastIndex
        while (i > 0) {
            val cur = samples[i]
            val prev = samples[i - 1]
            if (cur.at - prev.at > STALE_MS) break
            if (prev.mps < HIGHWAY_MPS) break
            i--
        }
        return now - samples[i].at >= HOLD_MS
    }

    private data class Sample(val at: Long, val mps: Double)

    companion object {
        const val HIGHWAY_MPS = 20.0
        const val HOLD_MS = 60_000L
        /** Same 12 second window as the speed already used for floods. */
        const val STALE_MS = 12_000L
    }
}
