package com.muslimsalat.app.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as System
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.muslimsalat.app.alarm.Device
import com.muslimsalat.app.app

data class Permissions(val notifications: Boolean = true, val exactAlarms: Boolean = true, val fullScreen: Boolean = true) {
    val all get() = notifications && exactAlarms && fullScreen

    companion object {
        fun read(context: Context) = Permissions(
            notifications = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            exactAlarms = Device.exactAlarms(context),
            fullScreen = Build.VERSION.SDK_INT < 34 || context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent(),
        )
    }
}

class PermissionRequests(
    val notifications: () -> Unit = {},
    val exactAlarms: () -> Unit = {},
    val fullScreen: () -> Unit = {},
)

fun Context.open(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

private fun Context.appSettings(action: String) = open(Intent(action, Uri.parse("package:$packageName")))

fun Context.openUrl(url: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

/** What the system allows now, re-read each time the user comes back from its settings. */
@Composable
fun rememberPermissions(): Pair<Permissions, PermissionRequests> {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Permissions.read(context)) }
    fun refresh() {
        val fresh = Permissions.read(context)
        if (fresh != now) {
            now = fresh
            context.app.changed()
        }
    }
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }
    var asked by remember { mutableStateOf(false) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Android stops showing the dialog after refusals: then only its settings can help.
        if (!granted && asked) context.openNotificationSettings()
        asked = true
        refresh()
    }
    val requests = PermissionRequests(
        notifications = {
            if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            else context.openNotificationSettings()
        },
        exactAlarms = { if (Build.VERSION.SDK_INT >= 31) context.appSettings(System.ACTION_REQUEST_SCHEDULE_EXACT_ALARM) },
        fullScreen = { if (Build.VERSION.SDK_INT >= 34) context.appSettings(System.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT) },
    )
    return now to requests
}

private fun Context.openNotificationSettings() =
    open(Intent(System.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(System.EXTRA_APP_PACKAGE, packageName))
