package com.example.core.util

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import java.util.Locale

data class BackgroundReliabilityStatus(
    val isIgnoringBatteryOptimizations: Boolean,
    val isBackgroundRestricted: Boolean,
    val isPowerSaveMode: Boolean,
    val notificationsEnabled: Boolean,
    val manufacturerName: String,
    val oemGuidance: String,
    val needsAttention: Boolean
) {
    val summaryLabel: String
        get() = when {
            isBackgroundRestricted -> "Background Restricted"
            !isIgnoringBatteryOptimizations -> "Battery Optimized"
            !notificationsEnabled -> "Notifications Disabled"
            isPowerSaveMode -> "Battery Saver Active"
            else -> "Unrestricted"
        }
}

object BackgroundReliabilityHelper {

    fun inspect(context: Context): BackgroundReliabilityStatus {
        val appContext = context.applicationContext
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        val ignoringOptimizations = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null) {
            runCatching { pm.isIgnoringBatteryOptimizations(appContext.packageName) }.getOrDefault(true)
        } else {
            true
        }

        val backgroundRestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && am != null) {
            runCatching { am.isBackgroundRestricted }.getOrDefault(false)
        } else {
            false
        }

        val powerSave = pm?.isPowerSaveMode == true
        val notificationsEnabled = runCatching {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }.getOrDefault(true)

        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val guidance = oemGuidanceForManufacturer(manufacturer)
        val needsAttention = backgroundRestricted || !ignoringOptimizations || !notificationsEnabled

        return BackgroundReliabilityStatus(
            isIgnoringBatteryOptimizations = ignoringOptimizations,
            isBackgroundRestricted = backgroundRestricted,
            isPowerSaveMode = powerSave,
            notificationsEnabled = notificationsEnabled,
            manufacturerName = manufacturer.ifBlank { "Android" },
            oemGuidance = guidance,
            needsAttention = needsAttention
        )
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.applicationContext.packageName) }.getOrDefault(true)
    }

    fun isPowerSaveActive(context: Context): Boolean {
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isPowerSaveMode
    }

    /**
     * Play-policy-compliant system battery optimization list intent (does NOT require
     * restricted REQUEST_IGNORE_BATTERY_OPTIMIZATIONS permission).
     */
    fun buildBatteryOptimizationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildAppDetailsSettingsIntent(packageName: String): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildNotificationSettingsIntent(packageName: String): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            buildAppDetailsSettingsIntent(packageName)
        }
    }

    fun buildDirectAppBatterySettingsCandidates(context: Context): List<Intent> {
        val pkg = context.packageName
        val pm = context.packageManager
        val appLabel = runCatching { pm.getApplicationLabel(context.applicationInfo).toString() }
            .getOrDefault("Octave")
        val pkgUri = Uri.fromParts("package", pkg, null)
        return listOf(
            // Android 12+ AOSP / Pixel direct per-app battery usage screen
            Intent("android.settings.APP_BATTERY_USAGE").apply {
                data = pkgUri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // MIUI / HyperOS direct app battery saver selector
            Intent().apply {
                setClassName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                putExtra("package_name", pkg)
                putExtra("package_label", appLabel)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // ColorOS / RealmeUI / OxygenOS battery control
            Intent().apply {
                setClassName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerControlActivity")
                putExtra("pkg_name", pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent().apply {
                setClassName("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerControlActivity")
                putExtra("pkg_name", pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // Samsung One UI battery page
            Intent().apply {
                setClassName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")
                putExtra("package_name", pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // AOSP battery optimization list pre-highlighted to Octave where supported
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                putExtra(":settings:fragment_args_key", pkg)
                putExtra(Intent.EXTRA_PACKAGE_NAME, pkg)
                putExtra("package_name", pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun isResolvableExportedActivity(context: Context, intent: Intent): Boolean {
        val pm = context.packageManager
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, android.content.pm.PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, 0)
            }
        }.getOrNull() ?: return false
        return resolved.activityInfo?.exported == true
    }

    fun openBatteryOptimizationSettingsSafely(context: Context): Boolean {
        for (candidate in buildDirectAppBatterySettingsCandidates(context)) {
            if (isResolvableExportedActivity(context, candidate)) {
                if (runCatching { context.startActivity(candidate) }.isSuccess) {
                    return true
                }
            }
        }
        val fallbacks = listOf(
            buildBatteryOptimizationSettingsIntent(),
            buildAppDetailsSettingsIntent(context.packageName)
        )
        for (intent in fallbacks) {
            val launched = runCatching { context.startActivity(intent) }.isSuccess
            if (launched) return true
        }
        return false
    }

    fun oemGuidanceForManufacturer(rawManufacturer: String): String {
        return when (rawManufacturer.lowercase(Locale.ROOT)) {
            "xiaomi", "redmi", "poco" ->
                "On MIUI/HyperOS: Open App Info -> Battery saver -> choose 'No restrictions', and enable Autostart if playback stops when swiping recents."
            "samsung" ->
                "On Samsung One UI: Open App Info -> Battery -> select 'Unrestricted', and ensure Octave is not in Sleeping or Deep Sleeping apps."
            "oppo", "realme", "oneplus" ->
                "On ColorOS/OxygenOS: Open App Info -> Battery usage -> allow 'Background activity' and 'Auto-launch'."
            "vivo", "iqoo" ->
                "On Funtouch/OriginOS: Open App Info -> Battery -> select 'Allow high background power consumption'."
            "huawei", "honor" ->
                "On EMUI/MagicOS: Open App Info -> Battery -> App launch -> set to 'Manage manually' with Auto-launch & Run in background enabled."
            else ->
                "Open Battery Settings or App Info -> Battery and choose 'Unrestricted' so Android does not pause Octave during screen-off or Battery Saver mode."
        }
    }
}
