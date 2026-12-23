package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.data.remote.GitHubUpdateClient

data class SystemPermissionState(
    val isDefaultHome: Boolean = false,
    val hasAllFilesAccess: Boolean = false,
    val canInstallUnknownApps: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val canDrawOverlays: Boolean = false,
    val hasDndPolicyAccess: Boolean = false,
    val canWriteSystemSettings: Boolean = false,
    val hasBluetoothConnect: Boolean = false,
    val hasNotificationListenerAccess: Boolean = false,
    val hasRecordAudioPermission: Boolean = false,
    val hasCoarseLocationPermission: Boolean = false,
    val hasReadCalendarPermission: Boolean = false
) {
    val totalCount: Int get() = 14
    val grantedCount: Int
        get() = listOf(
            isDefaultHome,
            hasAllFilesAccess,
            canInstallUnknownApps,
            hasUsageStatsAccess,
            hasNotificationPermission,
            isIgnoringBatteryOptimizations,
            canDrawOverlays,
            hasDndPolicyAccess,
            canWriteSystemSettings,
            hasBluetoothConnect,
            hasNotificationListenerAccess,
            hasRecordAudioPermission,
            hasCoarseLocationPermission,
            hasReadCalendarPermission
        ).count { it }
}

data class BluetoothDeviceBrief(
    val name: String,
    val batteryPercent: Int? = null
)

data class DeviceQuickStatus(
    val brightnessLevel: Int = 140,
    val mediaVolumePercent: Int = 50,
    val isMediaMuted: Boolean = false,
    val connectedBluetoothDevices: List<BluetoothDeviceBrief> = emptyList(),
    val isGamingDndActive: Boolean = false,
    val isWifiConnected: Boolean = false
)

class SystemPermissionsManager(private val context: Context) {

    @Volatile
    private var previousDndFilter: Int? = null

    @Volatile
    private var gamingDndEngaged: Boolean = false

    fun readPermissionState(): SystemPermissionState {
        return SystemPermissionState(
            isDefaultHome = isDefaultHomeLauncher(),
            hasAllFilesAccess = hasAllFilesAccess(),
            canInstallUnknownApps = GitHubUpdateClient.canInstallPackages(context),
            hasUsageStatsAccess = hasUsageStatsPermission(),
            hasNotificationPermission = hasNotificationPermission(),
            isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(),
            canDrawOverlays = canDrawOverlays(),
            hasDndPolicyAccess = hasDndPolicyAccess(),
            canWriteSystemSettings = canWriteSystemSettings(),
            hasBluetoothConnect = hasBluetoothConnectPermission(),
            hasNotificationListenerAccess = hasNotificationListenerAccess(),
            hasRecordAudioPermission = hasRecordAudioPermission(),
            hasCoarseLocationPermission = hasCoarseLocationPermission(),
            hasReadCalendarPermission = hasReadCalendarPermission()
        )
    }

    fun isDefaultHomeLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return runCatching { roleManager.isRoleHeld(RoleManager.ROLE_HOME) }
                    .getOrDefault(false)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
        }.getOrDefault(AppOpsManager.MODE_ERRORED)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return runCatching {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)
    }

    fun canDrawOverlays(): Boolean {
        return runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
    }

    fun hasDndPolicyAccess(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
    }

    fun canWriteSystemSettings(): Boolean {
        return runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
    }

    fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasReadCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationListenerAccess(): Boolean {
        return runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
    }

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    // ---- Hardware Controls & Telemetry ----

    fun readSystemBrightness(): Int {
        return runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(140).coerceIn(0, 255)
    }

    fun setSystemBrightness(level: Int): Boolean {
        if (!canWriteSystemSettings()) return false
        val clamped = level.coerceIn(10, 255)
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                clamped
            )
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun readConnectedBluetoothDevices(): List<BluetoothDeviceBrief> {
        if (!hasBluetoothConnectPermission()) return emptyList()
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return emptyList()
        val adapter = runCatching { btManager.adapter }.getOrNull() ?: return emptyList()
        if (!runCatching { adapter.isEnabled }.getOrDefault(false)) return emptyList()

        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        return bonded.mapNotNull { device ->
            val connected = isBluetoothDeviceConnected(device)
            if (!connected) return@mapNotNull null
            val deviceName = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: "Bluetooth Device"
            BluetoothDeviceBrief(
                name = deviceName,
                batteryPercent = readBluetoothBatteryLevel(device)
            )
        }
    }

    private fun isBluetoothDeviceConnected(device: BluetoothDevice): Boolean {
        return runCatching {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        }.getOrDefault(false)
    }

    private fun readBluetoothBatteryLevel(device: BluetoothDevice): Int? {
        return runCatching {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val raw = method.invoke(device) as? Int ?: return@runCatching null
            raw.takeIf { it in 0..100 }
        }.getOrNull()
    }

    fun engageGamingDnd(): Boolean {
        if (!hasDndPolicyAccess()) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return runCatching {
            if (!gamingDndEngaged) {
                previousDndFilter = nm.currentInterruptionFilter
            }
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            gamingDndEngaged = true
            true
        }.getOrDefault(false)
    }

    fun restoreGamingDnd(): Boolean {
        if (!gamingDndEngaged) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val targetFilter = previousDndFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        gamingDndEngaged = false
        previousDndFilter = null
        if (!hasDndPolicyAccess()) return false
        return runCatching {
            nm.setInterruptionFilter(targetFilter)
            true
        }.getOrDefault(false)
    }

    fun isGamingDndActive(): Boolean = gamingDndEngaged

    fun readMediaVolumePercent(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        return runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            ((current.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }.getOrDefault(50)
    }

    fun isMediaMuted(): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching {
            am.isStreamMute(AudioManager.STREAM_MUSIC) ||
                am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        }.getOrDefault(false)
    }

    fun setMediaVolumePercent(percent: Int): Pair<Int, Boolean> {
        val clamped = percent.coerceIn(0, 100)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return clamped to (clamped == 0)
        return runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = kotlin.math.round((clamped / 100f) * max).toInt().coerceIn(0, max)
            if (target > 0 && am.isStreamMute(AudioManager.STREAM_MUSIC)) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            readMediaVolumePercent() to isMediaMuted()
        }.getOrDefault(clamped to (clamped == 0))
    }

    fun toggleMediaMute(): Pair<Int, Boolean> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return 50 to false
        return runCatching {
            val currentlyMuted = isMediaMuted()
            if (currentlyMuted) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                if (am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val restore = (max * 0.35f).toInt().coerceAtLeast(1)
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, restore, 0)
                }
            } else {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
            }
            readMediaVolumePercent() to isMediaMuted()
        }.getOrDefault(readMediaVolumePercent() to isMediaMuted())
    }

    fun isWifiConnected(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    fun readQuickStatus(): DeviceQuickStatus {
        return DeviceQuickStatus(
            brightnessLevel = readSystemBrightness(),
            mediaVolumePercent = readMediaVolumePercent(),
            isMediaMuted = isMediaMuted(),
            connectedBluetoothDevices = readConnectedBluetoothDevices(),
            isGamingDndActive = gamingDndEngaged,
            isWifiConnected = isWifiConnected()
        )
    }

    // ---- Android Settings & Role Intent Builders ----

    fun createRequestHomeRoleIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return createSwitchHomeLauncherIntent()
    }

    fun createSwitchHomeLauncherIntent(): Intent {
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun createAllFilesIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                "package:${context.packageName}".toUri()
            )
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        }
    }

    fun createInstallUnknownAppsIntent(): Intent {
        return GitHubUpdateClient.createUnknownSourcesSettingsIntent(context)
    }

    fun createUsageAccessIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                data = "package:${context.packageName}".toUri()
            }
        }
    }

    fun createNotificationSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            )
        }
    }

    @SuppressLint("BatteryLife")
    fun createBatteryExemptionIntent(): Intent {
        return Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            "package:${context.packageName}".toUri()
        )
    }

    fun createOverlayPermissionIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            "package:${context.packageName}".toUri()
        )
    }

    fun createDndAccessIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    }

    fun createWriteSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            "package:${context.packageName}".toUri()
        )
    }

    fun createNotificationListenerIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    fun createBluetoothSettingsIntent(): Intent {
        return Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
    }

    fun createWifiSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
    }

    fun createSystemSettingsIntent(): Intent {
        return Intent(Settings.ACTION_SETTINGS)
    }
}
