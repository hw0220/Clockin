package com.clockin.app.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.clockin.app.ClockInApplication
import com.clockin.app.ui.components.formatHm

class QuickPunchAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as ClockInApplication
        val result = app.repository.quickPunchNow()
        WidgetUpdater.updateAllWidgets(context)

        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                context.applicationContext,
                "${result.actionLabel}成功 · ${result.time.formatHm()}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
