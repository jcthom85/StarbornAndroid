package com.example.starborn.feature.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

private const val TAG = "PlayAppUpdate"

sealed interface AppUpdateBannerState {
    data object Hidden : AppUpdateBannerState
    data class Available(val versionCode: Int) : AppUpdateBannerState
    data class Downloading(val progress: Float?) : AppUpdateBannerState
    data object ReadyToInstall : AppUpdateBannerState
}

class PlayAppUpdateController(
    val state: AppUpdateBannerState,
    val onAction: () -> Unit
)

@Composable
fun rememberPlayAppUpdateController(
    enabled: Boolean
): PlayAppUpdateController {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var bannerState by remember { mutableStateOf<AppUpdateBannerState>(AppUpdateBannerState.Hidden) }
    var latestInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val manager: AppUpdateManager? = remember(context, enabled) {
        if (!enabled) null
        else runCatching { AppUpdateManagerFactory.create(context.applicationContext) }
            .onFailure { Log.d(TAG, "Play AppUpdateManager unavailable", it) }
            .getOrNull()
    }

    val updateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ ->
        // InstallStateUpdatedListener and ON_RESUME refresh drive subsequent state transitions.
    }

    val refreshUpdateInfo = remember(manager) {
        {
            manager?.let { mgr ->
                runCatching {
                    mgr.appUpdateInfo
                        .addOnSuccessListener { info ->
                            latestInfo = info
                            bannerState = when {
                                info.installStatus() == InstallStatus.DOWNLOADED ->
                                    AppUpdateBannerState.ReadyToInstall
                                info.installStatus() == InstallStatus.DOWNLOADING ->
                                    AppUpdateBannerState.Downloading(progress = null)
                                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ->
                                    AppUpdateBannerState.Available(info.availableVersionCode())
                                else -> AppUpdateBannerState.Hidden
                            }
                        }
                        .addOnFailureListener { err ->
                            // Expected when offline, sideloaded, or without Play Store.
                            Log.d(TAG, "In-app update check skipped: ${err.message}")
                        }
                }
            }
            Unit
        }
    }

    DisposableEffect(manager) {
        val mgr = manager ?: return@DisposableEffect onDispose {}
        val listener = InstallStateUpdatedListener { state ->
            when (state.installStatus()) {
                InstallStatus.DOWNLOADING -> {
                    val total = state.totalBytesToDownload()
                    val downloaded = state.bytesDownloaded()
                    val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                    bannerState = AppUpdateBannerState.Downloading(pct)
                }
                InstallStatus.DOWNLOADED -> {
                    bannerState = AppUpdateBannerState.ReadyToInstall
                }
                InstallStatus.INSTALLED,
                InstallStatus.CANCELED,
                InstallStatus.FAILED -> {
                    refreshUpdateInfo()
                }
                else -> Unit
            }
        }
        runCatching { mgr.registerListener(listener) }
        onDispose {
            runCatching { mgr.unregisterListener(listener) }
        }
    }

    LaunchedEffect(manager) {
        refreshUpdateInfo()
    }

    DisposableEffect(lifecycleOwner, refreshUpdateInfo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshUpdateInfo()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val onAction = remember(manager, latestInfo, bannerState, context) {
        {
            when (bannerState) {
                AppUpdateBannerState.ReadyToInstall -> {
                    runCatching { manager?.completeUpdate() }
                        .onFailure { openPlayStoreListing(context) }
                }
                is AppUpdateBannerState.Available -> {
                    val mgr = manager
                    val info = latestInfo
                    val started = if (mgr != null && info != null && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                        runCatching {
                            mgr.startUpdateFlowForResult(
                                info,
                                updateLauncher,
                                AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE)
                            )
                            true
                        }.getOrDefault(false)
                    } else {
                        false
                    }
                    if (!started) {
                        openPlayStoreListing(context)
                    }
                }
                else -> Unit
            }
            Unit
        }
    }

    return PlayAppUpdateController(
        state = bannerState,
        onAction = onAction
    )
}

private fun openPlayStoreListing(context: Context) {
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        runCatching { context.startActivity(webIntent) }
    } catch (_: SecurityException) {
        runCatching { context.startActivity(webIntent) }
    }
}
