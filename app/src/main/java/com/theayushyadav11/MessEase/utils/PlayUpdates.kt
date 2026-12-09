package com.theayushyadav11.MessEase.utils

import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Play's in-app updates. A release uploaded with an in-app update priority of [REQUIRED_PRIORITY]
 * or more (the release workflow's "In-app update priority") has to be installed before the app
 * opens. Lower priorities are left to Play's own auto-update and the Firestore update screen.
 *
 * Only installs from Play get an answer: for a GitHub APK, or a phone without the Play Store,
 * there is never a required update.
 */
object PlayUpdates {

    const val REQUIRED_PRIORITY = 4
    private const val TIMEOUT_MS = 3_000L

    /** The update to install now, or null if there is none or Play doesn't answer in time. */
    suspend fun requiredUpdate(manager: AppUpdateManager): AppUpdateInfo? {
        val info = withTimeoutOrNull(TIMEOUT_MS) {
            try {
                manager.requestAppUpdateInfo()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null // Not installed from Play, or Play isn't available.
            }
        } ?: return null
        return when (info.updateAvailability()) {
            // A required update the user left before it finished: resume it.
            UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> info
            UpdateAvailability.UPDATE_AVAILABLE -> info.takeIf {
                it.updatePriority() >= REQUIRED_PRIORITY && it.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            }
            else -> null
        }
    }
}
