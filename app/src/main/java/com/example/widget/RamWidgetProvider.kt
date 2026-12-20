package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.example.MainActivity
import com.example.R
import com.example.data.SystemHelper

class RamWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_RAM = "com.aistudio.ramutility.ACTION_REFRESH_RAM"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, RamWidgetProvider::class.java)
            )
            for (id in ids) {
                updateWidget(appContext, manager, id)
            }
            CompactRamWidgetProvider.updateAllWidgets(appContext)
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val ram = SystemHelper.getRamInfo(context)
            val views = RemoteViews(context.packageName, R.layout.widget_ram_bar)
            views.setTextViewText(R.id.tv_widget_percent, "${ram.usedPercent}%")
            views.setTextViewText(
                R.id.tv_widget_ram_free,
                "Free: ${ram.availableMb} MB / ${ram.totalMb} MB"
            )
            views.setProgressBar(R.id.progress_widget_ram, 100, ram.usedPercent, false)

            val refreshIntent = Intent(context, RamWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_RAM
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1001,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPending)

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                1002,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_bar_root, openPending)

            manager.updateAppWidget(widgetId, views)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_RAM) {
            val result = SystemHelper.performOneClickRamRefresh(context)
            updateAllWidgets(context)
            Toast.makeText(
                context,
                "RAM Refreshed: ${result.killedCount} apps cleaned (~${result.freedMb} MB freed)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
