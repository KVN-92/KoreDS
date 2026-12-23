package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.HardwarePropertiesManager
import android.os.StatFs
import android.view.Display
import androidx.compose.runtime.Immutable
import com.example.core.storage.KoreWorkspaceManager
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class HardwareTelemetrySnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val activeRefreshHz: Int = 60,
    val storageTotalBytes: Long = 0L,
    val storageFreeBytes: Long = 0L,
    val storagePathLabel: String = "Internal Storage",
    val socTempCelsius: Float? = null,
    val tempSourceLabel: String = "SoC",
    val cpuMaxGhz: Float? = null,
    val gpuMhz: Int? = null,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val powerWatts: Float? = null
) {
    val storageUsedBytes: Long
        get() = (storageTotalBytes - storageFreeBytes).coerceAtLeast(0L)

    val storageUsedFraction: Float
        get() = if (storageTotalBytes > 0L) {
            (storageUsedBytes.toFloat() / storageTotalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val effectiveTempCelsius: Float?
        get() = socTempCelsius ?: batteryTempCelsius.takeIf { it > 0.5f }

    val isSocTemp: Boolean
        get() = socTempCelsius != null

    val ramUsedFraction: Float
        get() = if (ramTotalGb > 0f) (ramUsedGb / ramTotalGb).coerceIn(0f, 1f) else 0f
}

/**
 * Zero-permission live hardware telemetry reader for Home Device Vitals, Game Companion Vitals,
 * Quick Settings Blade, and Settings Companion.
 * Reads SoC thermal zones (with HardwarePropertiesManager and battery thermistor fallbacks),
 * CPU peak GHz, GPU MHz, RAM GB, Power Watts, StatFs storage volume metrics, and refresh rate.
 */
object HardwareTelemetryReader {

    private val PREFERRED_THERMAL_TOKENS = listOf(
        "cpu", "soc", "tsens", "ap", "big", "prime", "cluster", "gpu", "skin", "xo-therm"
    )
    private val EXCLUDED_THERMAL_TOKENS = listOf(
        "battery", "bms", "charger", "usb", "pmic", "step", "virtual"
    )

    @Volatile
    private var cachedThermalZones: List<Pair<File, Boolean>>? = null

    @Volatile
    private var cachedCpuFreqFiles: List<File>? = null

    @Volatile
    private var cachedGpuFreqFile: File? = null

    @Volatile
    private var gpuFreqProbed: Boolean = false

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
        val batteryTempC = if (rawTemp > 0) rawTemp / 10f else 0f

        val socTempC = readSocTemperatureCelsius(context)
        val tempSource = if (socTempC != null) "SoC" else "Bat"
        val cpuGhz = readCpuMaxGhz()
        val gpuMhz = readGpuMhz()
        val (ramUsedGb, ramTotalGb) = readRamUsage(context)
        val powerWatts = readPowerWatts(context, batteryIntent)

        val activeHz = readActiveRefreshRateHz(context)
        val (totalBytes, freeBytes, label) = readStorageVolume(rootRomsPath)

        return HardwareTelemetrySnapshot(
            batteryPercent = batteryPct,
            isCharging = charging,
            batteryTempCelsius = batteryTempC,
            activeRefreshHz = activeHz,
            storageTotalBytes = totalBytes,
            storageFreeBytes = freeBytes,
            storagePathLabel = label,
            socTempCelsius = socTempC,
            tempSourceLabel = tempSource,
            cpuMaxGhz = cpuGhz,
            gpuMhz = gpuMhz,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            powerWatts = powerWatts
        )
    }

    private fun normalizeThermalTemp(raw: Float): Float? {
        val absRaw = abs(raw)
        val celsius = when {
            absRaw > 1000f -> raw / 1000f
            absRaw > 150f -> raw / 10f
            else -> raw
        }
        return celsius.takeIf { it in 15f..120f }
    }

    private fun probeThermalZones(): List<Pair<File, Boolean>> {
        cachedThermalZones?.let { return it }
        val discovered = mutableListOf<Pair<File, Boolean>>()
        runCatching {
            for (idx in 0..48) {
                val zoneDir = File("/sys/class/thermal/thermal_zone$idx")
                if (!zoneDir.exists()) continue
                val typeStr = runCatching {
                    File(zoneDir, "type").readText().trim().lowercase()
                }.getOrDefault("")
                if (EXCLUDED_THERMAL_TOKENS.any { token -> typeStr.contains(token) }) continue
                val tempFile = File(zoneDir, "temp")
                if (!tempFile.exists()) continue
                val isPreferred = PREFERRED_THERMAL_TOKENS.any { token -> typeStr.contains(token) }
                discovered += tempFile to isPreferred
            }
        }
        cachedThermalZones = discovered
        return discovered
    }

    private fun readSocTemperatureCelsius(context: Context): Float? {
        var bestPreferred: Float? = null
        var bestFallback: Float? = null
        for ((tempFile, isPreferred) in probeThermalZones()) {
            val rawTemp = runCatching {
                tempFile.readText().trim().toFloatOrNull()
            }.getOrNull() ?: continue
            val tempC = normalizeThermalTemp(rawTemp) ?: continue
            if (isPreferred) {
                val cur = bestPreferred
                if (cur == null || tempC > cur) bestPreferred = tempC
            } else {
                val cur = bestFallback
                if (cur == null || tempC > cur) bestFallback = tempC
            }
        }
        bestPreferred?.let { return it }
        bestFallback?.let { return it }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val hpmTemp = runCatching {
                val hpm = context.getSystemService(Context.HARDWARE_PROPERTIES_SERVICE) as? HardwarePropertiesManager
                val temps = hpm?.getDeviceTemperatures(
                    HardwarePropertiesManager.DEVICE_TEMPERATURE_CPU,
                    HardwarePropertiesManager.TEMPERATURE_CURRENT
                )
                temps?.filter { it != HardwarePropertiesManager.UNDEFINED_TEMPERATURE && it in 15f..120f }
                    ?.maxOrNull()
            }.getOrNull()
            if (hpmTemp != null) return hpmTemp
        }
        return null
    }

    private fun probeCpuFreqFiles(): List<File> {
        cachedCpuFreqFiles?.let { return it }
        val files = mutableListOf<File>()
        runCatching {
            for (cpu in 0..15) {
                val scaling = File("/sys/devices/system/cpu/cpu$cpu/cpufreq/scaling_cur_freq")
                val fallback = File("/sys/devices/system/cpu/cpu$cpu/cpufreq/cpuinfo_cur_freq")
                when {
                    scaling.exists() -> files += scaling
                    fallback.exists() -> files += fallback
                }
            }
        }
        cachedCpuFreqFiles = files
        return files
    }

    private fun readCpuMaxGhz(): Float? {
        var maxKhz = 0L
        for (target in probeCpuFreqFiles()) {
            val khz = runCatching { target.readText().trim().toLongOrNull() }.getOrNull() ?: continue
            if (khz > maxKhz) maxKhz = khz
        }
        if (maxKhz <= 0L) return null
        return (maxKhz / 1_000_000f).takeIf { it in 0.1f..6.5f }
    }

    private fun normalizeGpuFreqToMhz(raw: Long): Int? {
        if (raw <= 0L) return null
        val mhz = when {
            raw >= 10_000_000L -> (raw / 1_000_000L).toInt()
            raw >= 10_000L -> (raw / 1_000L).toInt()
            else -> raw.toInt()
        }
        return mhz.takeIf { it in 50..2500 }
    }

    private fun readGpuMhz(): Int? {
        if (gpuFreqProbed) {
            val file = cachedGpuFreqFile ?: return null
            val raw = runCatching { file.readText().trim().toLongOrNull() }.getOrNull() ?: return null
            return normalizeGpuFreqToMhz(raw)
        }
        val candidates = mutableListOf(
            File("/sys/class/kgsl/kgsl-3d0/gpuclk"),
            File("/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq")
        )
        runCatching {
            File("/sys/devices/platform/soc").listFiles()?.forEach { socChild ->
                if (socChild.name.contains("kgsl")) {
                    candidates += File(socChild, "kgsl/kgsl-3d0/gpuclk")
                    candidates += File(socChild, "kgsl/kgsl-3d0/devfreq/cur_freq")
                }
            }
        }
        runCatching {
            File("/sys/class/misc/mali0/device/devfreq").listFiles()?.forEach { child ->
                candidates += File(child, "cur_freq")
            }
        }
        for (file in candidates) {
            val raw = runCatching {
                if (file.exists()) file.readText().trim().toLongOrNull() else null
            }.getOrNull() ?: continue
            val mhz = normalizeGpuFreqToMhz(raw)
            if (mhz != null) {
                cachedGpuFreqFile = file
                gpuFreqProbed = true
                return mhz
            }
        }
        gpuFreqProbed = true
        return null
    }

    private fun readRamUsage(context: Context): Pair<Float, Float> {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return 0f to 0f
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val totalGb = info.totalMem / (1024f * 1024f * 1024f)
            val usedGb = ((info.totalMem - info.availMem).coerceAtLeast(0L)) / (1024f * 1024f * 1024f)
            usedGb to totalGb
        }.getOrDefault(0f to 0f)
    }

    private fun readPowerWatts(context: Context, batteryIntent: Intent?): Float? {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val curProp = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        }.getOrDefault(Int.MIN_VALUE)
        val rawVoltage = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        if (curProp != Int.MIN_VALUE && curProp != 0 && rawVoltage > 0) {
            val absCur = abs(curProp.toFloat())
            val amps = if (absCur > 20_000f) absCur / 1_000_000f else absCur / 1_000f
            val volts = if (rawVoltage > 100_000) rawVoltage / 1_000_000f else rawVoltage / 1_000f
            (amps * volts).takeIf { it in 0.05f..150f }?.let { return it }
        }

        val sysPowerUw = runCatching {
            val f = File("/sys/class/power_supply/battery/power_now")
            if (f.exists()) f.readText().trim().toLongOrNull() else null
        }.getOrNull()
        if (sysPowerUw != null && sysPowerUw != 0L) {
            (abs(sysPowerUw) / 1_000_000f).takeIf { it in 0.05f..150f }?.let { return it }
        }

        val sysCur = runCatching {
            val f = File("/sys/class/power_supply/battery/current_now")
            if (f.exists()) f.readText().trim().toLongOrNull() else null
        }.getOrNull()
        val sysVolt = runCatching {
            val f = File("/sys/class/power_supply/battery/voltage_now")
            if (f.exists()) f.readText().trim().toLongOrNull() else null
        }.getOrNull()
        if (sysCur != null && sysCur != 0L && sysVolt != null && sysVolt > 0L) {
            val absCur = abs(sysCur.toFloat())
            val amps = if (absCur > 20_000f) absCur / 1_000_000f else absCur / 1_000f
            val volts = if (sysVolt > 100_000L) sysVolt / 1_000_000f else sysVolt / 1_000f
            (amps * volts).takeIf { it in 0.05f..150f }?.let { return it }
        }
        return null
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
            val label = KoreWorkspaceManager.formatStorageVolumeLabel(rootRomsPath.ifBlank { targetDir.absolutePath })
            Triple(stat.totalBytes, stat.availableBytes, label)
        }.getOrElse {
            Triple(0L, 0L, KoreWorkspaceManager.formatStorageVolumeLabel(rootRomsPath))
        }
    }
}
