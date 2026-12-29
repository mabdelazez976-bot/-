package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesManager
import com.example.data.util.HijriCalendarUtil
import com.example.data.util.PrayerTimeCalculator
import com.example.data.verified.CitiesData
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking

class NextPrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NextPrayerWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            val prefs = runBlocking { PreferencesManager(context).preferencesFlow.firstOrNull() }
            val city = CitiesData.findById(prefs?.cityId ?: CitiesData.defaultCity.id)
            val lat = prefs?.customLat ?: city.latitude
            val lng = prefs?.customLng ?: city.longitude
            val cityName = prefs?.customCityLabel ?: city.nameAr
            val method = prefs?.calculationMethod ?: city.defaultMethod
            val hijriOffset = prefs?.hijriOffsetDays ?: 0

            val times = PrayerTimeCalculator.calculate(lat, lng, city.timezoneHours, method)
            val next = PrayerTimeCalculator.getNextPrayer(times)
            val hijri = HijriCalendarUtil.toHijri(manualOffsetDays = hijriOffset)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            ids.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_next_prayer).apply {
                    setTextViewText(R.id.widget_prayer_name, next.name.labelAr)
                    setTextViewText(R.id.widget_prayer_time, next.timeFormatted)
                    setTextViewText(R.id.widget_hijri_city, "$cityName • ${hijri.day} ${hijri.monthNameAr} ${hijri.year} هـ")
                    setOnClickPendingIntent(R.id.widget_root, pending)
                }
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
