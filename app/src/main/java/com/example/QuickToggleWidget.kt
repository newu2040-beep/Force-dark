package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class QuickToggleWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // There may be multiple widgets active, so update all of them
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.ACTION_TOGGLE_OVERLAY") {
            val repository = SettingsRepository(context.applicationContext)
            CoroutineScope(Dispatchers.IO).launch {
                val readingEnabled = repository.readingModeEnabled.first()
                val batteryEnabled = repository.batterySaverEnabled.first()
                
                // If anything is on, turn everything off. If both off, turn reading mode on as a default.
                if (readingEnabled || batteryEnabled) {
                    repository.setReadingModeEnabled(false)
                    repository.setBatterySaverEnabled(false)
                } else {
                    repository.setReadingModeEnabled(true)
                }
                
                // Refresh widget
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val appWidgetIds = appWidgetManager.getAppWidgetIds(
                    android.content.ComponentName(context, QuickToggleWidget::class.java)
                )
                for (id in appWidgetIds) {
                    updateAppWidget(context, appWidgetManager, id)
                }
            }
        }
    }
}

internal fun updateAppWidget(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int
) {
    val views = RemoteViews(context.packageName, R.layout.widget_quick_toggle)

    // Setup tap intent
    val intent = Intent(context, QuickToggleWidget::class.java).apply {
        action = "com.example.ACTION_TOGGLE_OVERLAY"
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    views.setOnClickPendingIntent(R.id.widget_button, pendingIntent)

    val repository = SettingsRepository(context.applicationContext)
    CoroutineScope(Dispatchers.Main).launch {
        val readingEnabled = repository.readingModeEnabled.first()
        val batteryEnabled = repository.batterySaverEnabled.first()
        
        val isOn = readingEnabled || batteryEnabled
        val text = if (isOn) "Filter: ON" else "Filter: OFF"
        views.setTextViewText(R.id.widget_button, text)
        
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
