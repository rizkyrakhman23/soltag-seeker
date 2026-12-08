package com.soltag_seeker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.soltag_seeker.MainActivity
import com.soltag_seeker.R

/**
 * Native 4x2 Android Home-Screen Widget for Solana Seeker.
 * Displays live CoinGecko SOL, NVDAx (xStock), and JUP prices cached from the last sync,
 * with 1-tap deep-link shortcuts into Scan Tag (Tab 0) and NFC Split (Tab 1).
 */
class SolTagWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, SolTagWidgetProvider::class.java))
                for (id in ids) updateWidget(context, mgr, id)
            } catch (_: Exception) {
            }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences("soltag_settings", Context.MODE_PRIVATE)
            val views = RemoteViews(context.packageName, R.layout.widget_soltag)
            views.setTextViewText(R.id.widget_sol_price, prefs.getString("widget_sol", "$59.08"))
            views.setTextViewText(R.id.widget_nvdax_price, prefs.getString("widget_nvdax", "$138.50"))
            views.setTextViewText(R.id.widget_jup_price, prefs.getString("widget_jup", "$0.197"))

            val scanIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("soltag_tab", 0)
            }
            val payIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("soltag_tab", 1)
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_scan,
                PendingIntent.getActivity(context, 100, scanIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_pay,
                PendingIntent.getActivity(context, 101, payIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
