package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.GitHubUpdateManager
import com.example.data.update.GitHubUpdateState
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import java.io.File

@Composable
fun rememberGitHubApkInstallerActions(viewModel: MainViewModel): Pair<(File) -> Unit, () -> Unit> {
    val context = LocalContext.current
    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshGitHubInstallPermission()
        val updated = viewModel.githubUpdateState.value
        if (updated is GitHubUpdateState.ReadyToInstall) {
            runCatching {
                context.startActivity(viewModel.container.githubUpdateManager.buildInstallIntent(updated.apkFile))
            }.onFailure {
                viewModel.showMessage("Could not launch installer: ${it.localizedMessage ?: "unknown error"}")
            }
        }
    }

    val launchInstall: (File) -> Unit = { apkFile ->
        if (!apkFile.exists()) {
            viewModel.showMessage("Update APK file was cleared from cache. Download it again.")
            viewModel.refreshGitHubInstallPermission()
        } else if (!viewModel.container.githubUpdateManager.canInstallPackages()) {
            viewModel.refreshGitHubInstallPermission()
            runCatching {
                unknownSourcesLauncher.launch(
                    viewModel.container.githubUpdateManager.buildUnknownSourcesSettingsIntent()
                )
            }.onFailure {
                viewModel.showMessage("Enable 'Install unknown apps' for Cadence in system settings.")
            }
        } else {
            runCatching {
                context.startActivity(viewModel.container.githubUpdateManager.buildInstallIntent(apkFile))
            }.onFailure {
                viewModel.showMessage("Could not launch package installer: ${it.localizedMessage ?: "unknown error"}")
            }
        }
    }

    val requestInstallPermission: () -> Unit = {
        runCatching {
            unknownSourcesLauncher.launch(
                viewModel.container.githubUpdateManager.buildUnknownSourcesSettingsIntent()
            )
        }.onFailure {
            viewModel.showMessage("Unable to open unknown app install settings.")
        }
    }

    return launchInstall to requestInstallPermission
}

@Composable
fun GitHubUpdateStatusSection(
    viewModel: MainViewModel,
    updateState: GitHubUpdateState,
    autoCheckUpdates: Boolean,
    onToggleAutoCheck: (Boolean) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val context = LocalContext.current
    val (launchInstall, requestInstallPermission) = rememberGitHubApkInstallerActions(viewModel)

    fun openReleasesUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            viewModel.showMessage("No browser found to open GitHub releases.")
        }
    }

    Surface(color = MaterialTheme.colors.surface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "APP UPDATES (GITHUB)",
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = GitHubUpdateManager.GITHUB_REPO_SLUG,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = horizontalPadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(CadenceSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Check for Updates Automatically", style = MaterialTheme.typography.subtitle1)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Check ${GitHubUpdateManager.GITHUB_REPO_SLUG} releases on launch when online lookups are enabled",
                        style = MaterialTheme.typography.body2,
                        color = ext.subtleText
                    )
                }
                Spacer(Modifier.width(CadenceSpacing.sm))
                Switch(
                    checked = autoCheckUpdates,
                    onCheckedChange = onToggleAutoCheck,
                    modifier = Modifier.testTag("settings_auto_check_updates_switch")
                )
            }

            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                when (updateState) {
                    is GitHubUpdateState.Idle -> {
                        Text(
                            text = "Installed: v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.subtitle2.tabular(),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Check GitHub repository ${GitHubUpdateManager.GITHUB_REPO_SLUG} for newer APK releases.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    }

                    is GitHubUpdateState.Checking -> {
                        Text(
                            text = "Checking GitHub for updates...",
                            style = MaterialTheme.typography.subtitle2,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            color = MaterialTheme.colors.primary,
                            backgroundColor = ext.tonalSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is GitHubUpdateState.UpToDate -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Up to date (v${updateState.currentVersion})",
                                style = MaterialTheme.typography.subtitle2.tabular(),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Latest release on ${GitHubUpdateManager.GITHUB_REPO_SLUG} is v${updateState.latestVersion}.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    }

                    is GitHubUpdateState.UpdateAvailable -> {
                        Text(
                            text = "Update Available: ${updateState.release.releaseName} (${updateState.release.tagName})",
                            style = MaterialTheme.typography.subtitle2.tabular(),
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        val asset = updateState.selectedAsset
                        Text(
                            text = if (asset != null) {
                                val sizeStr = GitHubUpdateManager.formatByteSize(asset.sizeBytes)
                                "Current: v${updateState.currentVersion} • APK: ${asset.name}${if (sizeStr.isNotBlank()) " ($sizeStr)" else ""}"
                            } else {
                                "Current: v${updateState.currentVersion} • No direct APK asset attached; view release on GitHub."
                            },
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText
                        )
                        if (updateState.release.releaseNotes.isNotBlank()) {
                            Surface(
                                color = ext.tonalSurface,
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = updateState.release.releaseNotes,
                                    style = MaterialTheme.typography.body2,
                                    color = MaterialTheme.colors.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 132.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(CadenceSpacing.sm)
                                )
                            }
                        }
                    }

                    is GitHubUpdateState.Downloading -> {
                        Text(
                            text = "Downloading ${updateState.asset.name}...",
                            style = MaterialTheme.typography.subtitle2,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val pct = (updateState.progressFraction * 100f).toInt().coerceIn(0, 100)
                        val dlSize = GitHubUpdateManager.formatByteSize(updateState.downloadedBytes)
                        val totSize = GitHubUpdateManager.formatByteSize(updateState.totalBytes)
                        Text(
                            text = buildString {
                                append("$pct%")
                                if (dlSize.isNotBlank()) {
                                    append(" • $dlSize")
                                    if (totSize.isNotBlank()) append(" / $totSize")
                                }
                            },
                            style = MaterialTheme.typography.caption.tabular(),
                            color = MaterialTheme.colors.primary
                        )
                        if (updateState.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = updateState.progressFraction.coerceIn(0f, 1f),
                                color = MaterialTheme.colors.primary,
                                backgroundColor = ext.tonalSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(
                                color = MaterialTheme.colors.primary,
                                backgroundColor = ext.tonalSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is GitHubUpdateState.ReadyToInstall -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Ready to Install (${updateState.release.tagName})",
                                style = MaterialTheme.typography.subtitle2,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "APK downloaded to cache (${updateState.apkFile.name}). Tap Install Update to launch the Android installer.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    }

                    is GitHubUpdateState.PermissionRequired -> {
                        Text(
                            text = "Install Permission Required (${updateState.release.tagName})",
                            style = MaterialTheme.typography.subtitle2,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "APK downloaded. Enable 'Allow from this source' in Android Settings so Cadence can launch the installer.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText
                        )
                    }

                    is GitHubUpdateState.Error -> {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.body2,
                            color = MaterialTheme.colors.error
                        )
                    }
                }

                // Primary + Secondary update actions
                when (updateState) {
                    is GitHubUpdateState.Idle,
                    is GitHubUpdateState.UpToDate -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Button(
                                onClick = { viewModel.checkForGitHubUpdates(userInitiated = true) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                elevation = cadenceButtonElevation(),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_check_updates_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("CHECK FOR UPDATES")
                            }
                            OutlinedButton(
                                onClick = { openReleasesUrl(GitHubUpdateManager.GITHUB_RELEASES_PAGE_URL) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_open_releases_btn")
                            ) {
                                Icon(AppIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("RELEASES")
                            }
                        }
                    }

                    is GitHubUpdateState.Checking -> Unit

                    is GitHubUpdateState.UpdateAvailable -> {
                        val asset = updateState.selectedAsset
                        if (asset != null) {
                            val sizeSuffix = GitHubUpdateManager.formatByteSize(asset.sizeBytes)
                                .takeIf { it.isNotBlank() }
                                ?.let { " ($it)" }
                                .orEmpty()
                            Button(
                                onClick = { viewModel.downloadGitHubUpdate(updateState.release) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                elevation = cadenceButtonElevation(),
                                contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_download_update_btn")
                            ) {
                                Icon(AppIcons.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("DOWNLOAD UPDATE$sizeSuffix")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            OutlinedButton(
                                onClick = { openReleasesUrl(updateState.release.htmlUrl) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_open_releases_btn")
                            ) {
                                Icon(AppIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("VIEW ON GITHUB")
                            }
                            OutlinedButton(
                                onClick = { viewModel.checkForGitHubUpdates(userInitiated = true) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_check_updates_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("RE-CHECK")
                            }
                        }
                    }

                    is GitHubUpdateState.Downloading -> {
                        OutlinedButton(
                            onClick = { viewModel.cancelGitHubUpdateDownload() },
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            border = BorderStroke(0.8.dp, ext.subtleBorder),
                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .testTag("settings_cancel_update_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("CANCEL DOWNLOAD")
                        }
                    }

                    is GitHubUpdateState.ReadyToInstall -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Button(
                                onClick = { launchInstall(updateState.apkFile) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                elevation = cadenceButtonElevation(),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_install_update_btn")
                            ) {
                                Icon(AppIcons.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("INSTALL UPDATE")
                            }
                            OutlinedButton(
                                onClick = { viewModel.checkForGitHubUpdates(userInitiated = true) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_check_updates_btn")
                            ) {
                                SingleLineButtonLabel("RE-CHECK")
                            }
                        }
                    }

                    is GitHubUpdateState.PermissionRequired -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Button(
                                onClick = requestInstallPermission,
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                elevation = cadenceButtonElevation(),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_grant_install_perm_btn")
                            ) {
                                Icon(AppIcons.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("ALLOW INSTALLS")
                            }
                            OutlinedButton(
                                onClick = { launchInstall(updateState.apkFile) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_install_update_btn")
                            ) {
                                SingleLineButtonLabel("INSTALL")
                            }
                        }
                    }

                    is GitHubUpdateState.Error -> {
                        val release = updateState.release
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                        ) {
                            Button(
                                onClick = {
                                    if (release != null) {
                                        viewModel.downloadGitHubUpdate(release)
                                    } else {
                                        viewModel.checkForGitHubUpdates(userInitiated = true)
                                    }
                                },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                elevation = cadenceButtonElevation(),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_check_updates_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel(if (release != null) "RETRY DOWNLOAD" else "RETRY CHECK")
                            }
                            OutlinedButton(
                                onClick = { openReleasesUrl(release?.htmlUrl ?: GitHubUpdateManager.GITHUB_RELEASES_PAGE_URL) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .testTag("settings_open_releases_btn")
                            ) {
                                Icon(AppIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineButtonLabel("GITHUB")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdateStatusDialog(
    viewModel: MainViewModel,
    updateState: GitHubUpdateState,
    onOpenSettingsAbout: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val context = LocalContext.current
    val (launchInstall, requestInstallPermission) = rememberGitHubApkInstallerActions(viewModel)

    fun openReleases(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            viewModel.showMessage("No browser found to open GitHub releases.")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (updateState) {
                        is GitHubUpdateState.UpdateAvailable -> "Update Available (${updateState.release.tagName})"
                        is GitHubUpdateState.Downloading -> "Downloading Update"
                        is GitHubUpdateState.ReadyToInstall -> "Ready to Install"
                        is GitHubUpdateState.PermissionRequired -> "Permission Needed"
                        is GitHubUpdateState.UpToDate -> "Cadence Is Up to Date"
                        is GitHubUpdateState.Checking -> "Checking GitHub..."
                        is GitHubUpdateState.Error -> "Update Check Failed"
                        is GitHubUpdateState.Idle -> "GitHub Updates"
                    },
                    style = MaterialTheme.typography.h6
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                Text(
                    text = "Repository: ${GitHubUpdateManager.GITHUB_REPO_SLUG} • Current v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText
                )
                when (updateState) {
                    is GitHubUpdateState.Idle -> {
                        Text("Check GitHub Releases to download the latest APK.", style = MaterialTheme.typography.body2)
                    }
                    is GitHubUpdateState.Checking -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    is GitHubUpdateState.UpToDate -> {
                        Text(
                            "You are running the latest version (v${updateState.latestVersion}).",
                            style = MaterialTheme.typography.body2
                        )
                    }
                    is GitHubUpdateState.UpdateAvailable -> {
                        val asset = updateState.selectedAsset
                        Text(
                            text = if (asset != null) {
                                val sizeStr = GitHubUpdateManager.formatByteSize(asset.sizeBytes)
                                "${updateState.release.releaseName} • ${asset.name}${if (sizeStr.isNotBlank()) " ($sizeStr)" else ""}"
                            } else {
                                "${updateState.release.releaseName} • Open GitHub to download."
                            },
                            style = MaterialTheme.typography.body2,
                            fontWeight = FontWeight.Medium
                        )
                        if (updateState.release.releaseNotes.isNotBlank()) {
                            Surface(
                                color = ext.tonalSurface,
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = updateState.release.releaseNotes,
                                    style = MaterialTheme.typography.body2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(CadenceSpacing.sm)
                                )
                            }
                        }
                    }
                    is GitHubUpdateState.Downloading -> {
                        val pct = (updateState.progressFraction * 100f).toInt().coerceIn(0, 100)
                        val dlSize = GitHubUpdateManager.formatByteSize(updateState.downloadedBytes)
                        val totSize = GitHubUpdateManager.formatByteSize(updateState.totalBytes)
                        Text(
                            text = "${updateState.asset.name} ($pct%${if (dlSize.isNotBlank()) " • $dlSize / $totSize" else ""})",
                            style = MaterialTheme.typography.body2.tabular()
                        )
                        if (updateState.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = updateState.progressFraction.coerceIn(0f, 1f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                    is GitHubUpdateState.ReadyToInstall -> {
                        Text(
                            "Version ${updateState.release.tagName} has been downloaded and is ready to install.",
                            style = MaterialTheme.typography.body2
                        )
                    }
                    is GitHubUpdateState.PermissionRequired -> {
                        Text(
                            "Allow 'Install unknown apps' for Cadence to install ${updateState.release.tagName}.",
                            style = MaterialTheme.typography.body2
                        )
                    }
                    is GitHubUpdateState.Error -> {
                        Text(
                            updateState.message,
                            style = MaterialTheme.typography.body2,
                            color = MaterialTheme.colors.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is GitHubUpdateState.UpdateAvailable -> {
                    val asset = updateState.selectedAsset
                    if (asset != null) {
                        Button(
                            onClick = { viewModel.downloadGitHubUpdate(updateState.release) },
                            modifier = Modifier.testTag("dialog_download_update_btn")
                        ) { SingleLineButtonLabel("DOWNLOAD") }
                    } else {
                        Button(
                            onClick = {
                                openReleases(updateState.release.htmlUrl)
                                onDismiss()
                            }
                        ) { SingleLineButtonLabel("OPEN GITHUB") }
                    }
                }
                is GitHubUpdateState.Downloading -> {
                    TextButton(onClick = { viewModel.cancelGitHubUpdateDownload() }) {
                        SingleLineButtonLabel("CANCEL")
                    }
                }
                is GitHubUpdateState.ReadyToInstall -> {
                    Button(
                        onClick = { launchInstall(updateState.apkFile) },
                        modifier = Modifier.testTag("dialog_install_update_btn")
                    ) { SingleLineButtonLabel("INSTALL") }
                }
                is GitHubUpdateState.PermissionRequired -> {
                    Button(onClick = requestInstallPermission) {
                        SingleLineButtonLabel("ALLOW INSTALLS")
                    }
                }
                is GitHubUpdateState.Error -> {
                    Button(
                        onClick = {
                            val rel = updateState.release
                            if (rel != null) viewModel.downloadGitHubUpdate(rel)
                            else viewModel.checkForGitHubUpdates(userInitiated = true)
                        }
                    ) { SingleLineButtonLabel("RETRY") }
                }
                else -> {
                    Button(onClick = { viewModel.checkForGitHubUpdates(userInitiated = true) }) {
                        SingleLineButtonLabel("CHECK")
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenSettingsAbout()
                    }
                ) { SingleLineButtonLabel("SETTINGS") }
                TextButton(onClick = onDismiss) { SingleLineButtonLabel("CLOSE") }
            }
        }
    )
}
