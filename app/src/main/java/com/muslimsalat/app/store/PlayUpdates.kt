package com.muslimsalat.app.store

import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface UpdateStep {
    data object Idle : UpdateStep
    data class Downloading(val percent: Int) : UpdateStep
    data object Ready : UpdateStep
}

/**
 * Google Play In-App Updates: flexible (downloads while the app is used) for a newer
 * version, immediate below the minimum. Where Play cannot, the store page is opened.
 */
class PlayUpdates(
    activity: Activity,
    private val launcher: ActivityResultLauncher<IntentSenderRequest>,
    private val manager: AppUpdateManager = AppUpdateManagerFactory.create(activity.applicationContext),
) {
    private val _step = MutableStateFlow<UpdateStep>(UpdateStep.Idle)
    val step: StateFlow<UpdateStep> = _step.asStateFlow()

    private val listener = InstallStateUpdatedListener { state ->
        _step.value = when (state.installStatus()) {
            InstallStatus.DOWNLOADING, InstallStatus.PENDING -> {
                val total = state.totalBytesToDownload()
                UpdateStep.Downloading(if (total > 0) (state.bytesDownloaded() * 100 / total).toInt() else 0)
            }
            InstallStatus.DOWNLOADED -> UpdateStep.Ready
            else -> UpdateStep.Idle
        }
    }

    init {
        manager.registerListener(listener)
    }

    private fun ask(type: Int, otherwise: () -> Unit) {
        manager.appUpdateInfo
            .addOnSuccessListener { info -> if (!start(info, type)) otherwise() }
            .addOnFailureListener { otherwise() }
    }

    private fun start(info: AppUpdateInfo, type: Int): Boolean {
        val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
            info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
        if (!available || !info.isUpdateTypeAllowed(type)) return false
        return runCatching { manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.newBuilder(type).build()) }.getOrDefault(false)
    }

    /** The user tapped "Update". */
    fun update(required: Boolean, storePage: () -> Unit) = ask(if (required) AppUpdateType.IMMEDIATE else AppUpdateType.FLEXIBLE, storePage)

    /** Below the minimum: Play's own screen, offered once per launch. */
    fun require() = ask(AppUpdateType.IMMEDIATE) {}

    fun resume() {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) _step.value = UpdateStep.Ready
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                info.installStatus() != InstallStatus.DOWNLOADED && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                start(info, AppUpdateType.IMMEDIATE)
            }
        }
    }

    /** Only ever on the user's "Restart now": never by itself, never during an adhan. */
    fun restart() {
        manager.completeUpdate()
    }

    fun later() {
        _step.value = UpdateStep.Idle
    }

    fun close() = manager.unregisterListener(listener)
}
