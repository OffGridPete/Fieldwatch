package app.fieldwatch.alert

import android.content.Context
import android.content.Intent
import app.fieldwatch.domain.AlertFeed
import kotlinx.coroutines.CancellationException

/**
 * One explicit broadcast to the named package. Never sticky, never implicit.
 * A failure stays here so the scan keeps running. Nothing about the alert is logged.
 */
class AlertFeedSender(private val context: Context) {
    fun send(packageName: String, extras: Map<String, String>) {
        val target = AlertFeed.packageName(packageName) ?: return
        try {
            val intent = Intent(AlertFeed.ACTION).setPackage(target)
            for ((key, value) in extras) {
                if (key !in AlertFeed.EXTRA_KEYS || value.isBlank() || value.length > AlertFeed.TEXT_MAX) continue
                intent.putExtra(key, value)
            }
            context.sendBroadcast(intent)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}
