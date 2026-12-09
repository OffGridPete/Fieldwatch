package app.fieldwatch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Starts the scan after the phone has unlocked, when that switch is on. The screen stays closed. */
class ScanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? FieldwatchApp ?: return
        app.startScanIfBootSwitchOn()
    }
}
