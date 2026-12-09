package com.theayushyadav11.MessEase.utils

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.Source
import com.theayushyadav11.MessEase.Models.Menu
import com.theayushyadav11.MessEase.RoomDatabase.MenuDataBase.MenuDatabase
import com.theayushyadav11.MessEase.ui.widget.MenuWidget
import com.theayushyadav11.MessEase.utils.Constants.Companion.MAIN_MENU
import com.theayushyadav11.MessEase.utils.Constants.Companion.MENU
import com.theayushyadav11.MessEase.utils.Constants.Companion.firestoreReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Keeps the menu saved on the device (Room row 0) in step with the one published in Firestore.
 *
 * Meal reminders and the home-screen widget read only the saved copy, and the app used to
 * refresh it only while the Home screen was open. They call [refreshIfStale] so a new menu
 * reaches them without the user having to open the app.
 */
object MenuSync {

    private const val TAG = "MenuSync"
    private const val PREFS = "menu_sync"
    private const val LAST_SERVER_SYNC = "lastServerSync"

    // Receivers call refreshIfStale inside a goAsync() window, which is about 10 seconds.
    private const val FETCH_TIMEOUT_MS = 7_000L

    /** The widget updates every 30 minutes and fetches at most this often. */
    private const val MAX_AGE_MS = 60 * 60 * 1000L

    /** Reminders fetch unless the menu was synced moments ago, so a new menu is never missed. */
    const val REMINDER_MAX_AGE_MS = 10 * 60 * 1000L

    /**
     * Saves [menu] as the device's copy and redraws the widget. A failure is logged, and the
     * previously saved copy stays.
     *
     * Pass [fromServer] false for a menu read from Firestore's offline cache, so that
     * [refreshIfStale] still fetches the published one.
     */
    suspend fun save(context: Context, menu: Menu, fromServer: Boolean) {
        val appContext = context.applicationContext
        // An empty published menu would leave nothing to show, so the saved copy is kept.
        if (menu.menu.isNotEmpty()) {
            try {
                MenuDatabase.getDatabase(appContext).menuDao()
                    .addMenu(Menu(id = 0, creator = menu.creator, menu = menu.menu))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not save the menu", e)
                return
            }
            MenuWidget.refresh(appContext)
        }
        if (fromServer) {
            prefs(appContext).edit().putLong(LAST_SERVER_SYNC, System.currentTimeMillis()).apply()
        }
    }

    /**
     * Fetches the published menu and saves it, unless the saved copy came from the server less
     * than [maxAgeMs] ago. Keeps the saved copy when the fetch fails or takes over [timeoutMs].
     */
    suspend fun refreshIfStale(
        context: Context,
        maxAgeMs: Long = MAX_AGE_MS,
        timeoutMs: Long = FETCH_TIMEOUT_MS,
    ) {
        val age = System.currentTimeMillis() - prefs(context).getLong(LAST_SERVER_SYNC, 0)
        if (age in 0 until maxAgeMs) return

        val menu = try {
            withTimeoutOrNull(timeoutMs) {
                firestoreReference.collection(MAIN_MENU).document(MENU)
                    .get(Source.SERVER).await()
                    .toObject(Menu::class.java)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return

        save(context, menu, fromServer = true)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
