package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.example.R
import com.example.data.SystemHelper
import java.util.Locale

class CompactRamWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_RAM_COMPACT =
            "com.aistudio.ramutility.ACTION_REFRESH_RAM_COMPACT"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, CompactRamWidgetProvider::class.java)
            )
            for (id in ids) {
                updateWidget(appContext, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val ram = SystemHelper.getRamInfo(context)
            val freeGb = String.format(Locale.US, "%.1f GB", ram.availableMb / 1024f)
            val views = RemoteViews(context.packageName, R.layout.widget_ram_compact)
            views.setTextViewText(R.id.tv_compact_free, freeGb)
            views.setTextViewText(R.id.tv_compact_label, "FREE • BOOST")

            val refreshIntent = Intent(context, CompactRamWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_RAM_COMPACT
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                2001,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_compact_root, refreshPending)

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
        if (intent.action == ACTION_REFRESH_RAM_COMPACT) {
            val result = SystemHelper.performOneClickRamRefresh(context)
            RamWidgetProvider.updateAllWidgets(context)
            Toast.makeText(
                context,
                "Boosted! ${result.killedCount} apps (~${result.freedMb} MB freed)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
