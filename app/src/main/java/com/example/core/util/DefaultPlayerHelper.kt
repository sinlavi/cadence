package com.example.core.util

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings

sealed interface DefaultPlayerPlan {
    data object AlreadyDefault : DefaultPlayerPlan
    data object RequestMusicRole : DefaultPlayerPlan
    data class ClearOtherAppDefaults(val packageName: String, val appLabel: String) : DefaultPlayerPlan
    data class PromptAudioChooser(val sampleAudioUri: Uri?) : DefaultPlayerPlan
    data object OpenDefaultAppsSettings : DefaultPlayerPlan
}

data class DefaultPlayerResolution(
    val statusLabel: String,
    val resolvedPackage: String?,
    val resolvedLabel: String?,
    val plan: DefaultPlayerPlan
)

object DefaultPlayerHelper {

    private const val ROLE_MUSIC_NAME = "android.app.role.MUSIC"

    fun isMusicRoleAvailableAndUnheld(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
            roleManager.isRoleAvailable(ROLE_MUSIC_NAME) && !roleManager.isRoleHeld(ROLE_MUSIC_NAME)
        }.getOrDefault(false)
    }

    fun createMusicRoleIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
            if (roleManager.isRoleAvailable(ROLE_MUSIC_NAME)) {
                roleManager.createRequestRoleIntent(ROLE_MUSIC_NAME)
            } else {
                null
            }
        }.getOrNull()
    }

    fun inspectDefaultMusicPlayer(
        context: Context,
        sampleAudioUri: Uri? = null
    ): DefaultPlayerResolution {
        val pm = context.packageManager
        val ownPackage = context.packageName
        val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager != null &&
                    roleManager.isRoleAvailable(ROLE_MUSIC_NAME) &&
                    roleManager.isRoleHeld(ROLE_MUSIC_NAME)
            }.getOrDefault(false)
        } else {
            false
        }

        val resolvedInfo = resolveAudioViewHandler(pm, sampleAudioUri)
        val resolvedPackage = resolvedInfo?.activityInfo?.packageName
        val resolvedLabel = resolvedInfo?.let {
            runCatching { it.loadLabel(pm).toString() }.getOrNull()
        }

        val roleAvailableAndUnheld = isMusicRoleAvailableAndUnheld(context)
        val plan = resolveDefaultPlayerPlan(
            sdkInt = Build.VERSION.SDK_INT,
            ownPackage = ownPackage,
            roleHeld = roleHeld,
            roleAvailableAndUnheld = roleAvailableAndUnheld,
            resolvedDefaultPackage = resolvedPackage,
            resolvedDefaultLabel = resolvedLabel,
            sampleAudioUri = sampleAudioUri
        )

        val statusLabel = when {
            roleHeld || resolvedPackage == ownPackage -> "Octave (Active Default)"
            plan is DefaultPlayerPlan.ClearOtherAppDefaults -> plan.appLabel
            else -> "Not set (System picker)"
        }

        return DefaultPlayerResolution(
            statusLabel = statusLabel,
            resolvedPackage = resolvedPackage,
            resolvedLabel = resolvedLabel,
            plan = plan
        )
    }

    internal fun resolveDefaultPlayerPlan(
        sdkInt: Int,
        ownPackage: String,
        roleHeld: Boolean,
        roleAvailableAndUnheld: Boolean,
        resolvedDefaultPackage: String?,
        resolvedDefaultLabel: String?,
        sampleAudioUri: Uri?
    ): DefaultPlayerPlan {
        if (roleHeld || resolvedDefaultPackage == ownPackage) {
            return DefaultPlayerPlan.AlreadyDefault
        }
        if (sdkInt >= Build.VERSION_CODES.Q && roleAvailableAndUnheld) {
            return DefaultPlayerPlan.RequestMusicRole
        }
        val pkg = resolvedDefaultPackage?.trim().orEmpty()
        if (pkg.isNotEmpty() && !isSystemResolverPackage(pkg)) {
            val label = resolvedDefaultLabel?.takeIf { it.isNotBlank() } ?: pkg
            return DefaultPlayerPlan.ClearOtherAppDefaults(pkg, label)
        }
        if (sampleAudioUri != null) {
            return DefaultPlayerPlan.PromptAudioChooser(sampleAudioUri)
        }
        return DefaultPlayerPlan.OpenDefaultAppsSettings
    }

    fun buildAudioViewIntent(sampleAudioUri: Uri?): Intent {
        val targetUri = sampleAudioUri ?: Uri.parse("content://media/external/audio/media/1")
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(targetUri, "audio/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildAppDetailsIntent(packageName: String): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )
    }

    fun buildDefaultAppsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
    }

    fun launchSetDefaultFlow(
        context: Context,
        resolution: DefaultPlayerResolution,
        launchIntent: (Intent) -> Unit,
        onMessage: (String) -> Unit
    ) {
        when (val plan = resolution.plan) {
            DefaultPlayerPlan.AlreadyDefault -> {
                onMessage("Octave is already your default music player.")
            }
            DefaultPlayerPlan.RequestMusicRole -> {
                val roleIntent = createMusicRoleIntent(context)
                if (roleIntent != null) {
                    runCatching { launchIntent(roleIntent) }
                        .onFailure {
                            runCatching { context.startActivity(buildDefaultAppsSettingsIntent()) }
                                .onFailure { runCatching { context.startActivity(buildAppDetailsIntent(context.packageName)) } }
                        }
                } else {
                    runCatching { launchIntent(buildDefaultAppsSettingsIntent()) }
                        .onFailure { runCatching { context.startActivity(buildAppDetailsIntent(context.packageName)) } }
                }
            }
            is DefaultPlayerPlan.ClearOtherAppDefaults -> {
                runCatching {
                    launchIntent(buildAppDetailsIntent(plan.packageName))
                    onMessage("Tap 'Open by default' -> 'Clear defaults' for ${plan.appLabel}, then tap Set as Default again.")
                }.onFailure {
                    runCatching { context.startActivity(buildDefaultAppsSettingsIntent()) }
                }
            }
            is DefaultPlayerPlan.PromptAudioChooser -> {
                runCatching {
                    launchIntent(buildAudioViewIntent(plan.sampleAudioUri))
                    onMessage("Select Octave and tap 'Always' to set it as default.")
                }.onFailure {
                    runCatching { context.startActivity(buildAppDetailsIntent(context.packageName)) }
                }
            }
            DefaultPlayerPlan.OpenDefaultAppsSettings -> {
                runCatching {
                    launchIntent(buildDefaultAppsSettingsIntent())
                    onMessage("Select Octave under Music app, or scan a song first to pick Always.")
                }.onFailure {
                    runCatching { context.startActivity(buildAppDetailsIntent(context.packageName)) }
                }
            }
        }
    }

    private fun resolveAudioViewHandler(pm: PackageManager, sampleAudioUri: Uri?): ResolveInfo? {
        return runCatching {
            val intent = buildAudioViewIntent(sampleAudioUri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull()
    }

    private fun isSystemResolverPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return lower == "android" ||
            lower == "com.android.intentresolver" ||
            lower.contains("resolver")
    }
}
