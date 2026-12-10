package com.theayushyadav11.MessEase.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.theayushyadav11.MessEase.R
import com.theayushyadav11.MessEase.ui.splash.SplashScreen
import com.theayushyadav11.MessEase.utils.MenuSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MenuWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val intent = Intent(context, MenuWidgetService::class.java)
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.menu_widget)
            views.setRemoteAdapter(R.id.menuListView, intent)
            views.setEmptyView(R.id.menuListView, android.R.id.empty)

            // Open through the splash screen, which runs the update checks. Don't clear the
            // task: a tap shouldn't throw away a screen the user left open.
            val openIntent = Intent(context, SplashScreen::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context, 0, openIntent, PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetContainer, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        // onUpdate runs every updatePeriodMillis, so use it to pick up a newly published menu.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MenuSync.refreshIfStale(context)
                // Even when nothing was fetched, re-read the saved menu in case the day has changed.
                refresh(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        /** Makes every placed widget re-read the menu saved on the device. */
        fun refresh(context: Context) {
            try {
                // Null on devices without app widget support.
                val manager: AppWidgetManager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(context, MenuWidget::class.java))
                if (ids.isNotEmpty()) {
                    manager.notifyAppWidgetViewDataChanged(ids, R.id.menuListView)
                }
            } catch (e: Exception) {
                Log.w("MenuWidget", "Could not refresh the widget", e)
            }
        }
    }
}
