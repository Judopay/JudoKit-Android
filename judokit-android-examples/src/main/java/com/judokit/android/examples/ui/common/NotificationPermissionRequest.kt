package com.judokit.android.examples.ui.common

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

private const val NOTIFICATION_PERMISSION_TITLE = "Permissions required"
private const val NOTIFICATION_PERMISSION_MESSAGE =
    "Notification permission is required, allow notification permission for this app."

private enum class PermissionDialog { NONE, RATIONALE, APP_SETTINGS }

/**
 * Asks for the notification permission once per launch, on Android 13 and later. If it is denied,
 * explains why it is needed, and offers the app's system settings once Android stops asking.
 */
@Composable
fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val permission = Manifest.permission.POST_NOTIFICATIONS
    val context = LocalContext.current
    val activity = LocalActivity.current
    var hasRequested by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf(PermissionDialog.NONE) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (!isGranted) {
                val showRationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                dialog = if (showRationale) PermissionDialog.RATIONALE else PermissionDialog.APP_SETTINGS
            }
        }

    LaunchedEffect(Unit) {
        if (!hasRequested && ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
            hasRequested = true
            launcher.launch(permission)
        }
    }

    if (dialog != PermissionDialog.NONE) {
        AlertDialog(
            onDismissRequest = { dialog = PermissionDialog.NONE },
            title = { Text(NOTIFICATION_PERMISSION_TITLE) },
            text = { Text(NOTIFICATION_PERMISSION_MESSAGE) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (dialog == PermissionDialog.RATIONALE) {
                            launcher.launch(permission)
                        } else {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()),
                            )
                        }
                        dialog = PermissionDialog.NONE
                    },
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { dialog = PermissionDialog.NONE }) { Text("Cancel") } },
        )
    }
}
