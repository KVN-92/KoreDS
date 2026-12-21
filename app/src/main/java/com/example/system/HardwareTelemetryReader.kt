package com.example.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display
import java.io.File
import kotlin.math.roundToInt

data class HardwareTelemetrySnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val activeRefreshHz: Int = 60,
    val storageTotalBytes: Long = 0L,
    val storageFreeBytes: Long = 0L,
    val storagePathLabel: String = "/ROMs"
) {
    val storageUsedBytes: Long
        get() = (storageTotalBytes - storageFreeBytes).coerceAtLeast(0L)

    val storageUsedFraction: Float
        get() = if (storageTotalBytes > 0L) {
            (storageUsedBytes.toFloat() / storageTotalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Zero-permission live hardware telemetry reader for the Settings Companion screen.
 * Reads standard Android sticky battery broadcast, StatFs disk volume metrics, and
 * active Display refresh rate without requiring any sensitive or Play-restricted permissions.
 */
object HardwareTelemetryReader {

    fun readSnapshot(context: Context, rootRomsPath: String): HardwareTelemetrySnapshot {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale.toFloat()).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = rawTemp / 10f

        val activeHz = readActiveRefreshRateHz(context)
        val (totalBytes, freeBytes, label) = readStorageVolume(rootRomsPath)

        return HardwareTelemetrySnapshot(
            batteryPercent = batteryPct,
            isCharging = charging,
            batteryTempCelsius = tempC,
            activeRefreshHz = activeHz,
            storageTotalBytes = totalBytes,
            storageFreeBytes = freeBytes,
            storagePathLabel = label
        )
    }

    private fun readActiveRefreshRateHz(context: Context): Int {
        val display = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display
            } else {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.getDisplay(Display.DEFAULT_DISPLAY)
            }
        }.getOrNull()
        return display?.refreshRate?.roundToInt()?.takeIf { it > 0 } ?: 60
    }

    private fun readStorageVolume(rootRomsPath: String): Triple<Long, Long, String> {
        val requestedDir = File(rootRomsPath)
        val targetDir = when {
            requestedDir.exists() -> requestedDir
            requestedDir.parentFile?.exists() == true -> requestedDir.parentFile!!
            else -> runCatching { Environment.getExternalStorageDirectory() }
                .getOrNull()
                ?.takeIf { it.exists() }
                ?: Environment.getDataDirectory()
        }
        return runCatching {
            val stat = StatFs(targetDir.absolutePath)
            Triple(stat.totalBytes, stat.availableBytes, rootRomsPath.ifBlank { targetDir.absolutePath })
        }.getOrElse {
            Triple(0L, 0L, rootRomsPath.ifBlank { "/ROMs" })
        }
    }
}
