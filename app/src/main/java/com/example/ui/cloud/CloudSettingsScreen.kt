package com.example.ui.cloud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.core.signOutGoogle
import com.example.data.CloudProject
import com.example.data.UserPrefs
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.CloudListState
import com.google.firebase.auth.FirebaseUser

@Composable
fun CloudSettingsScreen(
    user: FirebaseUser?,
    cloudState: CloudListState,
    isSyncing: Boolean,
    syncMessage: String?,
    localCount: Int,
    userPrefs: UserPrefs,
    onThemeSelect: (ThemeMode) -> Unit,
    onDefaultExportChange: (String, Int, Int) -> Unit,
    onWatermarkToggle: (Boolean) -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onSyncNow: () -> Unit,
    onRestoreProject: (CloudProject) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authLoading by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Cloud Backup & Settings", style = MaterialTheme.typography.headlineLarge)
            Text(
                stringResource(R.string.cloud_backup_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Google Account / Offline-First Status Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (user != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (user != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (user != null) (user.displayName ?: "Google Connected") else "Offline-First Local Mode",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                if (user != null) (user.email ?: "Signed in") else "$localCount local draft${if (localCount == 1) "" else "s"} saved safely on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (user == null) {
                        Button(
                            onClick = {
                                authLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        authLoading = false
                                        onMessage("Signed in! Cloud backup enabled.")
                                    },
                                    onAuthError = { msg ->
                                        authLoading = false
                                        onMessage(msg)
                                    },
                                    scope = scope,
                                    onAuthCancelled = { authLoading = false }
                                )
                            },
                            enabled = !authLoading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("google_sign_in_btn")
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(stringResource(R.string.action_sign_in_google))
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("sync_now_btn")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_sync_now))
                            }
                            OutlinedButton(
                                onClick = {
                                    signOutGoogle(credentialManager, scope) {
                                        onMessage("Signed out. Local drafts remain on device.")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("sign_out_btn")
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_sign_out))
                            }
                        }
                    }

                    syncMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // Theme Mode Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Studio Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = userPrefs.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeSelect(ThemeMode.LIGHT) },
                            leadingIcon = { Icon(Icons.Rounded.LightMode, null, Modifier.size(16.dp)) },
                            label = { Text("Light") }
                        )
                        FilterChip(
                            selected = userPrefs.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeSelect(ThemeMode.SYSTEM) },
                            leadingIcon = { Icon(Icons.Rounded.BrightnessAuto, null, Modifier.size(16.dp)) },
                            label = { Text("System") }
                        )
                        FilterChip(
                            selected = userPrefs.themeMode == ThemeMode.DARK,
                            onClick = { onThemeSelect(ThemeMode.DARK) },
                            leadingIcon = { Icon(Icons.Rounded.DarkMode, null, Modifier.size(16.dp)) },
                            label = { Text("Dark") }
                        )
                    }
                }
            }
        }

        // Default Export Specs Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default Export Quality", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p", "2K", "4K").forEach { res ->
                            FilterChip(
                                selected = userPrefs.defaultResolution == res,
                                onClick = {
                                    val br = when (res) { "4K" -> 45; "2K" -> 28; "1080p" -> 16; else -> 8 }
                                    onDefaultExportChange(res, userPrefs.defaultFps, br)
                                },
                                label = { Text(res) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24, 30, 60).forEach { fps ->
                            FilterChip(
                                selected = userPrefs.defaultFps == fps,
                                onClick = { onDefaultExportChange(userPrefs.defaultResolution, fps, userPrefs.defaultBitrateMbps) },
                                label = { Text("$fps fps") }
                            )
                        }
                    }
                }
            }
        }

        // Cloud Project Backups List
        if (user != null) {
            item {
                Text("Cloud Backups", style = MaterialTheme.typography.titleLarge)
            }
            when (cloudState) {
                CloudListState.Loading -> item {
                    CircularProgressIndicator(modifier = Modifier.padding(12.dp))
                }
                is CloudListState.Error -> item {
                    Text(cloudState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                is CloudListState.Ready -> {
                    if (cloudState.projects.isEmpty()) {
                        item {
                            Text(
                                "No cloud backups yet. Tap \"Sync Now\" to back up your local projects.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(cloudState.projects, key = { it.id }) { cp ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(cp.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${cp.kind} • ${cp.aspectRatio} • ${cp.exportResolution} ${cp.exportFps}fps • ${formatTimecode(cp.durationMs)}",
                                            style = MonoTimecodeStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRestoreProject(cp) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Restore backup", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { onDeleteBackup(cp.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete backup", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                CloudListState.SignedOut -> Unit
            }
        }

        // Default Watermark Control (Off / Removable anytime)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Camera & Export Watermark", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (userPrefs.cameraWatermark) "Vreniq stamp enabled (toggle off to remove)" else "Off — all photos & videos export watermark-free",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = userPrefs.cameraWatermark,
                        onCheckedChange = onWatermarkToggle,
                        modifier = Modifier.testTag("settings_watermark_switch")
                    )
                }
            }
        }

        // Play Store Privacy, Terms & Account Deletion Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Privacy-first: Zero broad storage permissions. Uses Android Photo Picker, SAF, and on-demand Camera/Mic permissions only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showPrivacy = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("open_privacy_btn")
                        ) { Text("Privacy Policy") }
                        OutlinedButton(
                            onClick = { showTerms = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("open_terms_btn")
                        ) { Text("Terms") }
                    }
                    if (user != null) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().testTag("delete_account_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Account & Cloud Data", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showPrivacy) PrivacyPolicyDialog { showPrivacy = false }
    if (showTerms) TermsDialog { showTerms = false }
    if (showDeleteConfirm) {
        DeleteAccountConfirmDialog(
            onConfirm = {
                showDeleteConfirm = false
                onDeleteAccount()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
