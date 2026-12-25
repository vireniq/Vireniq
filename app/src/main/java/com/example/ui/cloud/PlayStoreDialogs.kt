package com.example.ui.cloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Privacy Policy & Data Safety") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Vreniq is built privacy-first for Google Play compliance:",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "• Zero Broad Storage Access: Vreniq never requests READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, or READ_EXTERNAL_STORAGE. Media is picked exclusively via the Android Photo Picker and Storage Access Framework.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• On-Demand Camera & Mic: Camera and Microphone permissions are requested only when you open Pro Camera, Voiceover, or \"Cheese!\" voice shutter.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Offline-First Drafts: Your projects, timelines, and exports remain stored locally on your device unless you opt in to Google Sign-In Cloud Backup.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Optional Cloud Backup: Only lightweight project metadata and editing recipes (no raw video files) are stored in your private user folder. You can permanently delete all cloud data and your account anytime from Cloud & Settings.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• AI Enhancement: When you tap AI Quality Enhance or AI Hook, a frame snapshot or topic text is sent securely to generate editing parameters.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Clean Watermark Control: Exports are watermark-free by default and can be toggled on or off anytime.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun TermsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Terms of Use") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "1. Ownership: You retain full rights to all photos, videos, audio, and exported projects created in Vreniq.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "2. Hardware Compatibility: Features such as 4K UHD export, 120fps slow motion, ultra-wide/telephoto lenses, and simultaneous dual-camera preview depend on your Android device hardware capabilities.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "3. Acceptable Use: Ensure you have rights or permission for any music, video, or images you edit and share.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "4. Cloud Data Control: You may sign out or permanently delete all backed-up project metadata anytime inside Vreniq.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got It") }
        }
    )
}

@Composable
fun DeleteAccountConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Delete Account & Cloud Data?") },
        text = {
            Text(
                "This permanently deletes all of your backed-up project recipes from the cloud and signs you out. Your local drafts on this phone will stay untouched.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_account_btn")
            ) {
                Text("Delete Permanently")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun WelcomeOnboardingDialog(onGetStarted: () -> Unit) {
    AlertDialog(
        onDismissRequest = onGetStarted,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Welcome to Vreniq Studio", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Your all-in-one creator studio built for clean, watermark-free exports:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MovieCreation, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text("Multi-layer video, chroma key, keyframes, stickers & 4K export", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CameraAlt, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                    Text("Pro Camera: dual front+back, portrait bokeh, palm gesture & \"Cheese!\"", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text("AI enhance, music mixer, photo collage & sun/auto/moon themes", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "Watermark is OFF by default and can be toggled anytime in Settings or Export.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_start_btn")
            ) {
                Text("Start Creating")
            }
        }
    )
}
