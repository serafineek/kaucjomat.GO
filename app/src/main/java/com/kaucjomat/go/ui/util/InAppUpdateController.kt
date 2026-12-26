package com.kaucjomat.go.ui.util

import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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

/**
 * Obsługa oficjalnych aktualizacji w aplikacji (Google Play In-App Updates — tryb elastyczny).
 * Gdy w Google Play pojawi się nowsza wersja (również w testach zamkniętych Alpha),
 * wyświetla natywne okno aktualizacji, pobiera paczkę w tle i udostępnia przycisk instalacji.
 * Na emulatorach / instalacjach spoza Google Play błędy są bezpiecznie wyciszane.
 */
class InAppUpdateController(private val activity: ComponentActivity) {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(activity.applicationContext)
    private var hasCheckedThisLaunch = false
    private var isListenerRegistered = false
    private var isReleased = false

    private val _isUpdateReadyToInstall = MutableStateFlow(false)
    val isUpdateReadyToInstall: StateFlow<Boolean> = _isUpdateReadyToInstall.asStateFlow()

    private val updateLauncher: ActivityResultLauncher<IntentSenderRequest> =
        activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
            // Anulowanie lub akceptacja użytkownika — przy akceptacji pobieranie odbywa się w tle
        }

    private val installStateListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADED -> _isUpdateReadyToInstall.value = true
            InstallStatus.INSTALLED,
            InstallStatus.CANCELED,
            InstallStatus.FAILED,
            -> _isUpdateReadyToInstall.value = false
            else -> Unit
        }
    }

    fun start() {
        if (!isListenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                isListenerRegistered = true
            }
        }
        checkForUpdateOnce()
    }

    fun onResume() {
        if (isReleased || activity.isFinishing || activity.isDestroyed) return
        runCatching {
            appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                if (isReleased || activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    _isUpdateReadyToInstall.value = true
                }
            }
        }
    }

    fun completeUpdate() {
        _isUpdateReadyToInstall.value = false
        runCatching {
            appUpdateManager.completeUpdate()
        }
    }

    fun dismissReadyBanner() {
        _isUpdateReadyToInstall.value = false
    }

    fun release() {
        isReleased = true
        if (isListenerRegistered) {
            runCatching { appUpdateManager.unregisterListener(installStateListener) }
            isListenerRegistered = false
        }
    }

    private fun checkForUpdateOnce() {
        if (hasCheckedThisLaunch || isReleased) return
        hasCheckedThisLaunch = true

        runCatching {
            appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                if (isReleased || activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    _isUpdateReadyToInstall.value = true
                    return@addOnSuccessListener
                }
                val isAvailable = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                val flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                if (isAvailable && flexibleAllowed) {
                    runCatching {
                        val options = AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                        appUpdateManager.startUpdateFlowForResult(info, updateLauncher, options)
                    }
                }
            }
        }
    }
}
