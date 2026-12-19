package app.fieldwatch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import app.fieldwatch.domain.Automation
import app.fieldwatch.domain.AutomationExport
import app.fieldwatch.domain.BlePcap
import app.fieldwatch.domain.BlePcapOutcome
import app.fieldwatch.domain.BlePcapWindow
import app.fieldwatch.domain.EnglishCopy
import app.fieldwatch.domain.GeoExport
import app.fieldwatch.domain.LogExportKind
import app.fieldwatch.domain.LogExportRadios
import app.fieldwatch.domain.RadioBookmarks
import app.fieldwatch.domain.SitExport
import app.fieldwatch.radio.ForegroundChoice
import app.fieldwatch.radio.ScanService
import app.fieldwatch.radio.chooseForeground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tasker and other apps send an explicit service intent when Let other apps control Fieldwatch is on.
 * A broadcast with the same action is forwarded here. The result is automation/status.txt.
 */
class AutomationService : LifecycleService() {
    private val gate = Mutex()
    private var busy = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (busy == 0) showForeground()
        busy += 1
        val action = intent?.action
        val formatRaw = intent?.getStringExtra(Automation.EXTRA_FORMAT)
        val nameRaw = intent?.getStringExtra(Automation.EXTRA_NAME)
        val radiosRaw = intent?.getStringExtra(Automation.EXTRA_RADIOS)
        lifecycleScope.launch {
            try {
                val status = gate.withLock {
                    withContext(Dispatchers.IO) {
                        runAction(action, formatRaw, nameRaw, radiosRaw)
                    }
                }
                withContext(Dispatchers.IO) { writeStatus(status) }
            } finally {
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    busy -= 1
                    if (busy == 0) {
                        if (Build.VERSION.SDK_INT >= 24) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                        } else {
                            @Suppress("DEPRECATION")
                            stopForeground(true)
                        }
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun runAction(
        action: String?,
        formatRaw: String?,
        nameRaw: String?,
        radiosRaw: String?,
    ): Automation.Status {
        val app = application as FieldwatchApp
        val parsed = Automation.action(action)
        val base = Automation.Status(
            ok = false,
            action = action.orEmpty(),
            scanning = app.devices.stats.value.scanning,
            sit = app.sits.ui.value.open?.name.orEmpty(),
            saved = app.sits.newestSavedFile()?.summary?.name.orEmpty(),
            watching = onAir(app),
        )
        val blocked = Automation.refusal(app.config.settings.automationAllowed, action)
        if (blocked != null) return base.copy(error = blocked)
        return when (checkNotNull(parsed)) {
            Automation.Action.CLOSE -> {
                val closed = withContext(Dispatchers.Main.immediate) { MainActivity.closeScreen() }
                snapshot(
                    app,
                    action.orEmpty(),
                    ok = closed,
                    error = if (closed) "" else Automation.SCREEN_STAYED,
                )
            }
            Automation.Action.START_SCAN -> {
                withContext(Dispatchers.Main.immediate) {
                    ContextCompat.startForegroundService(
                        this@AutomationService,
                        Intent(this@AutomationService, ScanService::class.java),
                    )
                }
                snapshot(app, action.orEmpty(), ok = true)
            }
            Automation.Action.STOP_SCAN -> {
                withContext(Dispatchers.Main.immediate) {
                    stopService(Intent(this@AutomationService, ScanService::class.java))
                }
                snapshot(app, action.orEmpty(), ok = true)
            }
            Automation.Action.SCAN_STATUS -> snapshot(app, action.orEmpty(), ok = true)
            Automation.Action.START_SIT -> {
                val started = app.startNamedSit(nameRaw.orEmpty())
                snapshot(
                    app,
                    action.orEmpty(),
                    ok = started,
                    error = if (started) "" else Automation.ALREADY_OPEN,
                )
            }
            Automation.Action.STOP_SIT -> {
                val closed = app.endOpenSit()
                snapshot(
                    app,
                    action.orEmpty(),
                    ok = closed.ended,
                    file = closed.file,
                    format = closed.format,
                    error = if (closed.ended) "" else Automation.NONE_OPEN,
                )
            }
            Automation.Action.EXPORT_SIT -> exportSit(app, action.orEmpty(), formatRaw, radiosRaw)
            Automation.Action.EXPORT_LOG -> exportLog(app, action.orEmpty(), formatRaw, radiosRaw)
        }
    }

    private fun snapshot(
        app: FieldwatchApp,
        action: String,
        ok: Boolean,
        file: String = "",
        format: String = "",
        error: String = "",
    ): Automation.Status = Automation.Status(
        ok = ok,
        action = action,
        scanning = app.devices.stats.value.scanning,
        sit = app.sits.ui.value.open?.name.orEmpty(),
        saved = app.sits.newestSavedFile()?.summary?.name.orEmpty(),
        file = file,
        format = format,
        watching = onAir(app),
        error = error,
    )

    private fun onAir(app: FieldwatchApp): String = Automation.watchedOnAir(
        app.devices.devices.value,
        app.config.watchlist,
        app.config.fleets,
    )

    private suspend fun exportSit(
        app: FieldwatchApp,
        action: String,
        formatRaw: String?,
        radiosRaw: String?,
    ): Automation.Status {
        val kind = Automation.format(formatRaw)
            ?: return snapshot(app, action, ok = false, error = Automation.UNKNOWN_FORMAT)
        val file = app.sits.newestSavedFile()
            ?: return snapshot(app, action, ok = false, format = Automation.formatName(kind), error = Automation.NONE_SAVED)
        val radios = Automation.radios(radiosRaw)
        if (kind == LogExportKind.BLE_PCAP) return exportSitPcap(app, action, kind, radios, file)
        val now = System.currentTimeMillis()
        val bytes = runCatching {
            AutomationExport.sitBytes(
                kind = kind,
                devices = file.radios.map { it.toSighting() },
                path = file.operatorPath,
                gnss = file.gnss,
                fleets = app.config.fleets,
                watchlist = app.config.watchlist,
                radios = radios,
                versionName = BuildConfig.VERSION_NAME,
                deviceInfo = deviceInfo(),
                now = now,
                tag = app.config.takInstallTag,
                callsign = app.config.settings.takCallsign,
                sitName = file.summary.name,
                collection = file.collection,
                startAt = file.summary.startAt,
                endAt = file.summary.endAt ?: now,
                omitKeys = RadioBookmarks.exportOmitKeys(
                    app.config.config.value.exportOmitMine,
                    app.config.watchlist,
                ),
            )
        }
        val body = bytes.getOrElse { err ->
            return snapshot(app, action, ok = false, format = Automation.formatName(kind), error = err.message.orEmpty())
        }
        val name = SitExport.suggestedName(kind, file.summary.name, stamp())
        val out = writeBytes(name, body)
        return snapshot(app, action, ok = true, file = out.absolutePath, format = Automation.formatName(kind))
    }

    private suspend fun exportLog(
        app: FieldwatchApp,
        action: String,
        formatRaw: String?,
        radiosRaw: String?,
    ): Automation.Status {
        val kind = Automation.format(formatRaw)
            ?: return snapshot(app, action, ok = false, error = Automation.UNKNOWN_FORMAT)
        if (!Automation.allowsLog(kind)) {
            return snapshot(app, action, ok = false, format = Automation.formatName(kind), error = Automation.SIT_FORMAT)
        }
        val radios = Automation.radios(radiosRaw)
        val out = runCatching { writeLog(app, kind, radios) }.getOrElse { err ->
            return snapshot(app, action, ok = false, format = Automation.formatName(kind), error = err.message.orEmpty())
        }
        return snapshot(
            app,
            action,
            ok = true,
            file = out.file.absolutePath,
            format = Automation.formatName(kind),
            error = out.note,
        )
    }

    private fun exportSitPcap(
        app: FieldwatchApp,
        action: String,
        kind: LogExportKind,
        radios: LogExportRadios,
        file: app.fieldwatch.domain.SitFile,
    ): Automation.Status {
        if (radios == LogExportRadios.WIFI) {
            return snapshot(
                app,
                action,
                ok = false,
                format = Automation.formatName(kind),
                error = EnglishCopy.text(BlePcap.EMPTY),
            )
        }
        val outcome = app.adverts.exportSit(file.summary.id, app.config.settings.demoMode)
        return when (outcome) {
            is BlePcapOutcome.Refused -> snapshot(
                app,
                action,
                ok = false,
                format = Automation.formatName(kind),
                error = EnglishCopy.text(outcome.why),
            )
            is BlePcapOutcome.Ready -> {
                val name = SitExport.suggestedName(kind, file.summary.name, stamp())
                val out = writeBytes(name, outcome.bytes)
                snapshot(
                    app,
                    action,
                    ok = true,
                    file = out.absolutePath,
                    format = Automation.formatName(kind),
                    error = pcapNote(outcome),
                )
            }
        }
    }

    private class Made(val file: File, val note: String = "")

    private suspend fun writeLog(app: FieldwatchApp, kind: LogExportKind, radios: LogExportRadios): Made {
        val omit = RadioBookmarks.exportOmitKeys(app.config.config.value.exportOmitMine, app.config.watchlist)
        if (kind == LogExportKind.BLE_PCAP) {
            if (radios == LogExportRadios.WIFI) error(EnglishCopy.text(BlePcap.EMPTY))
            val now = System.currentTimeMillis()
            val outcome = app.adverts.exportLog(
                BlePcapWindow.LAST_15,
                now,
                app.config.settings.demoMode,
            )
            return when (outcome) {
                is BlePcapOutcome.Refused -> error(EnglishCopy.text(outcome.why))
                is BlePcapOutcome.Ready -> Made(
                    writeBytes(BlePcap.logName(stamp()), outcome.bytes),
                    pcapNote(outcome),
                )
            }
        }
        if (kind == LogExportKind.LOG_CSV || kind == LogExportKind.LOG_JSONL) {
            val keys = if (omit.isEmpty()) {
                null
            } else {
                val heard = app.logs.readRadios().filter { radios.matches(it.kind) }
                AutomationExport.logRadios(heard, omit).map { it.key }.toSet()
            }
            val made = app.logs.exportBundle(
                asJsonl = kind == LogExportKind.LOG_JSONL,
                radios = radios,
                keys = keys,
            )
            try {
                val name = app.logs.suggestedExportName(asJsonl = kind == LogExportKind.LOG_JSONL)
                return Made(writeBytes(name, made.readBytes()))
            } finally {
                made.delete()
            }
        }
        val pins = AutomationExport.logRadios(
            app.logs.readRadios().filter { radios.matches(it.kind) },
            omit,
        )
        val text = AutomationExport.logMapText(kind, pins, BuildConfig.VERSION_NAME, deviceInfo())
        val fmt = GeoExport.formatOf(kind) ?: error(Automation.SIT_FORMAT)
        return Made(writeBytes(GeoExport.suggestedName(fmt, stamp()), text.toByteArray(Charsets.UTF_8)))
    }

    private fun pcapNote(ready: BlePcapOutcome.Ready): String {
        val parts = ArrayList<String>(3)
        if (ready.sitTrimmed) parts += EnglishCopy.text("export.ble.pcap.trimmed")
        if (ready.truncated) parts += EnglishCopy.text("export.ble.pcap.truncated")
        if (ready.ringShort) parts += EnglishCopy.text("export.ble.pcap.ring.short")
        return parts.joinToString(" ")
    }

    private fun writeBytes(name: String, bytes: ByteArray): File {
        val folder = folder()
        val out = File(folder, name)
        val tmp = File(folder, "$name.tmp")
        tmp.writeBytes(bytes)
        if (out.exists() && !out.delete()) tmp.copyTo(out, overwrite = true)
        if (!tmp.renameTo(out)) tmp.copyTo(out, overwrite = true)
        tmp.delete()
        return out
    }

    private fun writeStatus(status: Automation.Status) {
        val out = File(folder(), "status.txt")
        val tmp = File(folder(), "status.txt.tmp")
        tmp.writeText(Automation.status(status))
        if (!tmp.renameTo(out)) tmp.copyTo(out, overwrite = true)
        tmp.delete()
    }

    private fun folder(): File {
        val base = getExternalFilesDir(null) ?: filesDir
        return File(base, "automation").apply { mkdirs() }
    }

    private fun showForeground() {
        ensureChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_fieldwatch)
            .setContentTitle(getString(R.string.app_name))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
        when (chooseForeground(Build.VERSION.SDK_INT) { types -> postForeground(notification, types) }) {
            ForegroundChoice.UNTYPED -> startForeground(NOTIF_ID, notification)
            ForegroundChoice.REFUSED -> Unit
            else -> Unit
        }
    }

    private fun postForeground(notification: Notification, types: Int): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notification, types)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        true
    }.getOrDefault(false)

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Automation", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
                setSound(null, null)
            },
        )
    }

    private fun deviceInfo(): String = listOf(
        "model=${Build.MODEL}",
        "release=${Build.VERSION.RELEASE}",
        "device=${Build.DEVICE}",
    ).joinToString(",")

    private fun stamp(): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    companion object {
        private const val CHANNEL = "fieldwatch_automation"
        private const val NOTIF_ID = 44
    }
}
