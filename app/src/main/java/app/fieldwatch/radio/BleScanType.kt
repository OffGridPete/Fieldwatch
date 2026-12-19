package app.fieldwatch.radio

import android.bluetooth.le.ScanSettings
import java.lang.reflect.Method

/**
 * Asks Android to deliver a Bluetooth advertisement without waiting for the scan response.
 * [ScanSettings.Builder.setScanType] arrived in API 36.1. This app compiles against SDK 35,
 * so the call is reflection. A missing method, a missing value, or a rejection leaves the
 * scan as it is. The on-screen words do not name the platform constant.
 */
internal object BleScanType {
    private val setter: Method? = runCatching {
        val param = Int::class.javaPrimitiveType ?: return@runCatching null
        ScanSettings.Builder::class.java.getMethod("setScanType", param)
    }.getOrNull()

    private val hearValue: Int? = runCatching {
        ScanSettings::class.java.getField("SCAN_TYPE_PASSIVE").getInt(null)
    }.getOrNull() ?: setter?.let { BleHear.TYPE }

    @Volatile
    private var probe: Boolean? = null

    fun offered(): Boolean {
        probe?.let { return it }
        val set = setter
        val type = hearValue
        val ok = set != null && type != null && runCatching {
            set.invoke(ScanSettings.Builder(), type)
            true
        }.getOrDefault(false)
        probe = ok
        return ok
    }

    /** True when the builder was asked to leave out the scan response. */
    fun apply(builder: ScanSettings.Builder, hearAdvertisement: Boolean): Boolean {
        return BleHear.setType(hearAdvertisement, offered(), hearValue) { type ->
            setter?.invoke(builder, type) ?: error("missing")
        }
    }
}

/** The choice the scan builder makes. Unit tests call this without a phone. */
internal object BleHear {
    /** Documented value of ScanSettings.SCAN_TYPE_PASSIVE. */
    const val TYPE = 1

    fun typeToSet(hearAdvertisement: Boolean, offered: Boolean, type: Int?): Int? {
        if (!hearAdvertisement || !offered) return null
        return type
    }

    fun setType(
        hearAdvertisement: Boolean,
        offered: Boolean,
        type: Int?,
        invoke: (Int) -> Unit,
    ): Boolean {
        val chosen = typeToSet(hearAdvertisement, offered, type) ?: return false
        return runCatching { invoke(chosen) }.isSuccess
    }
}
