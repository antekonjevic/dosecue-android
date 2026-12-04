package com.ip.dosecue.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.ip.dosecue.R
import com.ip.dosecue.core.designsystem.component.PermissionPrompt

/**
 * Asks for POST_NOTIFICATIONS (Android 13+) once, and explains how to enable it in system
 * settings if the user declines. Without it, reminders are scheduled but never shown.
 */
@Composable
fun NotificationPermissionEffect() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    var showRationale by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) showRationale = true
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    if (showRationale) {
        PermissionPrompt(
            title = stringResource(R.string.notifications_disabled_title),
            description = stringResource(R.string.notifications_disabled_text),
            actionLabel = stringResource(R.string.notifications_disabled_action),
            dismissLabel = stringResource(R.string.notifications_disabled_dismiss),
            onAction = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
                showRationale = false
            },
            onDismiss = { showRationale = false },
        )
    }
}
