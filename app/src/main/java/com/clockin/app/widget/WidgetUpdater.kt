package com.clockin.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.clockin.app.ui.screens.WidgetSizeOption

object WidgetUpdater {

    private val SYNC_TS_KEY = longPreferencesKey("widget_sync_ts")

    private suspend fun <T : GlanceAppWidget> forceRefresh(appCtx: Context, widget: T) {
        runCatching {
            val manager = GlanceAppWidgetManager(appCtx)
            val ids = manager.getGlanceIds(widget::class.java)
            val now = System.currentTimeMillis()
            ids.forEach { glanceId ->
                updateAppWidgetState(appCtx, glanceId) { prefs ->
                    prefs[SYNC_TS_KEY] = now
                }
                widget.update(appCtx, glanceId)
            }
            if (ids.isEmpty()) {
                widget.updateAll(appCtx)
            }
        }
    }

    suspend fun updateAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        forceRefresh(appCtx, ClockInWidget4x2())
        forceRefresh(appCtx, ClockInWidget2x1())
        forceRefresh(appCtx, ClockInWidget2x2())
    }

    fun requestPinWidget(context: Context, option: WidgetSizeOption): Boolean {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return false

        val receiverClass = when (option) {
            WidgetSizeOption.SIZE_4X2 -> ClockInWidget4x2Receiver::class.java
            WidgetSizeOption.SIZE_2X1 -> ClockInWidget2x1Receiver::class.java
            WidgetSizeOption.SIZE_2X2 -> ClockInWidget2x2Receiver::class.java
        }
        val provider = ComponentName(context, receiverClass)
        return appWidgetManager.requestPinAppWidget(provider, null, null)
    }
}
