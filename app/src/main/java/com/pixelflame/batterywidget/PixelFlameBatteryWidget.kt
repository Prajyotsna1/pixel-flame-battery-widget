package com.pixelflame.batterywidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews

class PixelFlameBatteryWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            renderWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_REFRESH ||
            action == Intent.ACTION_POWER_CONNECTED ||
            action == Intent.ACTION_POWER_DISCONNECTED ||
            action == Intent.ACTION_BATTERY_LOW ||
            action == Intent.ACTION_BATTERY_OKAY
        ) {
            updateAllWidgets(context)
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.pixelflame.batterywidget.FLAME_REFRESH"
        private val FRAME_IDS = intArrayOf(
            R.id.flame_frame_0,
            R.id.flame_frame_1,
            R.id.flame_frame_2,
            R.id.flame_frame_3,
            R.id.flame_frame_4,
            R.id.flame_frame_5
        )

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PixelFlameBatteryWidgetReceiver::class.java)
            )
            for (id in ids) {
                renderWidget(context, manager, id)
            }
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val state = PixelFlameRenderer.readBatteryState(context)
            val views = RemoteViews(context.packageName, R.layout.widget_battery_flame)

            for (i in FRAME_IDS.indices) {
                val bmp = PixelFlameRenderer.renderFrame(
                    state = state,
                    frameIndex = i,
                    totalFrames = FRAME_IDS.size,
                    sizePx = 192,
                    config = Bitmap.Config.RGB_565
                )
                views.setImageViewBitmap(FRAME_IDS[i], bmp)
            }

            val refreshIntent = Intent(context, PixelFlameBatteryWidgetReceiver::class.java).apply {
                action = ACTION_REFRESH
            }
            val pending = PendingIntent.getBroadcast(
                context,
                9000 + widgetId,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.flame_root, pending)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
