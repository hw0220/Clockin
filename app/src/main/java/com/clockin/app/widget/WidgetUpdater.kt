package com.clockin.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.clockin.app.ui.screens.WidgetSizeOption

object WidgetUpdater {

    suspend fun updateAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        runCatching { ClockInWidget4x2().updateAll(appCtx) }
        runCatching { ClockInWidget2x1().updateAll(appCtx) }
        runCatching { ClockInWidget2x2().updateAll(appCtx) }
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
