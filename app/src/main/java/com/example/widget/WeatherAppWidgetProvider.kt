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
import com.example.data.local.PersonalPrefsStore
import com.example.data.local.WeatherDatabase
import com.example.data.remote.ChinaWeatherService
import com.example.data.repository.WeatherRepository
import com.example.model.SkyCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WeatherAppWidgetProvider : AppWidgetProvider() {

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    when (intent.action) {
      ACTION_SELECT_TODAY -> WidgetStateStore.selectCard(context, 0)
      ACTION_SELECT_TOMORROW -> WidgetStateStore.selectCard(context, 1)
      ACTION_TOGGLE_CARD -> WidgetStateStore.toggleCard(context)
      ACTION_WIDGET_PINNED -> {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, WeatherAppWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
          updateWidgets(context, manager, ids)
        }
        Toast.makeText(context, "桌面天气卡片已添加", Toast.LENGTH_SHORT).show()
      }
    }
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    updateWidgets(context, appWidgetManager, appWidgetIds)
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appContext = context.applicationContext
        val db = WeatherDatabase.getInstance(appContext)
        val repo =
          WeatherRepository(
            context = appContext,
            dao = db.weatherDao(),
            service = ChinaWeatherService(),
            prefsStore = PersonalPrefsStore(appContext),
          )
        repo.refreshDefaultCityForWidget()
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_SELECT_TODAY = "com.example.widget.ACTION_SELECT_TODAY"
    const val ACTION_SELECT_TOMORROW = "com.example.widget.ACTION_SELECT_TOMORROW"
    const val ACTION_TOGGLE_CARD = "com.example.widget.ACTION_TOGGLE_CARD"
    const val ACTION_WIDGET_PINNED = "com.example.widget.ACTION_WIDGET_PINNED"

    fun updateWidgets(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetIds: IntArray,
    ) {
      val snapshot = WidgetStateStore.load(context)

      val launchIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val launchPending =
        PendingIntent.getActivity(
          context,
          0,
          launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val selectTodayIntent =
        Intent(context, WeatherAppWidgetProvider::class.java).apply { action = ACTION_SELECT_TODAY }
      val selectTodayPending =
        PendingIntent.getBroadcast(
          context,
          2,
          selectTodayIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val selectTomorrowIntent =
        Intent(context, WeatherAppWidgetProvider::class.java).apply { action = ACTION_SELECT_TOMORROW }
      val selectTomorrowPending =
        PendingIntent.getBroadcast(
          context,
          3,
          selectTomorrowIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val todayBg = weatherShadowBgForCategory(snapshot.todaySkyCategory)
      val tomorrowBg = weatherShadowBgForCategory(snapshot.tomorrowSkyCategory)

      val todayIcon = iconForCategory(snapshot.todaySkyCategory)
      val tomorrowIcon = iconForCategory(snapshot.tomorrowSkyCategory)
      val todayActivePillText = activePillTextColorForCategory(snapshot.todaySkyCategory)
      val tomorrowActivePillText = activePillTextColorForCategory(snapshot.tomorrowSkyCategory)
      val todayPrecipColor = precipColorForText(snapshot.todayRainSnowText)
      val tomorrowPrecipColor = precipColorForText(snapshot.tomorrowRainSnowText)

      appWidgetIds.forEach { widgetId ->
        val views = RemoteViews(context.packageName, R.layout.widget_weather_4x2)

        // Card 0: Today
        views.setInt(R.id.widget_card_today, "setBackgroundResource", todayBg)
        views.setTextViewText(R.id.widget_today_city_tag, "${snapshot.cityName} · 今日")
        views.setImageViewResource(R.id.widget_today_icon, todayIcon)
        views.setTextViewText(R.id.widget_today_temp, snapshot.todayTempText)
        views.setTextViewText(
          R.id.widget_today_sky_wind,
          "${snapshot.todaySkyShort} · ${snapshot.todayWindText}",
        )
        views.setTextViewText(R.id.widget_today_precip, snapshot.todayRainSnowText)
        views.setTextColor(R.id.widget_today_precip, todayPrecipColor)
        views.setTextViewText(R.id.widget_today_poster, snapshot.todayPosterHeadline)
        views.setTextViewText(R.id.widget_today_reason, snapshot.todayReasonText)
        views.setTextColor(R.id.widget_today_btn_today, todayActivePillText)

        // Card 1: Tomorrow
        views.setInt(R.id.widget_card_tomorrow, "setBackgroundResource", tomorrowBg)
        views.setTextViewText(R.id.widget_tomorrow_city_tag, "${snapshot.cityName} · 明日")
        views.setImageViewResource(R.id.widget_tomorrow_icon, tomorrowIcon)
        views.setTextViewText(R.id.widget_tomorrow_temp, snapshot.tomorrowTempText)
        views.setTextViewText(
          R.id.widget_tomorrow_sky_wind,
          "${snapshot.tomorrowSkyShort} · ${snapshot.tomorrowWindText}",
        )
        views.setTextViewText(R.id.widget_tomorrow_precip, snapshot.tomorrowRainSnowText)
        views.setTextColor(R.id.widget_tomorrow_precip, tomorrowPrecipColor)
        views.setTextViewText(R.id.widget_tomorrow_poster, snapshot.tomorrowPosterHeadline)
        views.setTextViewText(R.id.widget_tomorrow_reason, snapshot.tomorrowReasonText)
        views.setTextColor(R.id.widget_tomorrow_btn_tomorrow, tomorrowActivePillText)

        // Clicking body opens app; clicking 今日/明日 buttons switches directly to that day's weather
        views.setOnClickPendingIntent(R.id.widget_today_left, launchPending)
        views.setOnClickPendingIntent(R.id.widget_today_right, launchPending)
        views.setOnClickPendingIntent(R.id.widget_tomorrow_left, launchPending)
        views.setOnClickPendingIntent(R.id.widget_tomorrow_right, launchPending)

        views.setOnClickPendingIntent(R.id.widget_today_btn_today, selectTodayPending)
        views.setOnClickPendingIntent(R.id.widget_today_btn_tomorrow, selectTomorrowPending)
        views.setOnClickPendingIntent(R.id.widget_tomorrow_btn_today, selectTodayPending)
        views.setOnClickPendingIntent(R.id.widget_tomorrow_btn_tomorrow, selectTomorrowPending)

        views.setDisplayedChild(R.id.widget_view_flipper, snapshot.activeCardIndex)

        appWidgetManager.updateAppWidget(widgetId, views)
      }
    }

    private fun weatherShadowBgForCategory(catName: String): Int {
      return when (runCatching { SkyCategory.valueOf(catName) }.getOrNull()) {
        SkyCategory.SUNNY -> R.drawable.widget_weather_bg_sunny
        SkyCategory.RAIN -> R.drawable.widget_weather_bg_rain
        SkyCategory.SNOW -> R.drawable.widget_weather_bg_snow
        else -> R.drawable.widget_weather_bg_cloudy
      }
    }

    private fun iconForCategory(catName: String): Int {
      return when (runCatching { SkyCategory.valueOf(catName) }.getOrNull()) {
        SkyCategory.SUNNY -> R.drawable.ic_widget_sun
        SkyCategory.RAIN -> R.drawable.ic_widget_rain
        SkyCategory.SNOW -> R.drawable.ic_widget_snow
        else -> R.drawable.ic_widget_cloud
      }
    }

    private fun activePillTextColorForCategory(catName: String): Int {
      return when (runCatching { SkyCategory.valueOf(catName) }.getOrNull()) {
        SkyCategory.SUNNY -> 0xFF1454CC.toInt()
        SkyCategory.RAIN -> 0xFF0E2B50.toInt()
        SkyCategory.SNOW -> 0xFF0B567C.toInt()
        else -> 0xFF334155.toInt()
      }
    }

    private fun precipColorForText(precipText: String): Int {
      return if (precipText.contains("雨") && !precipText.contains("无") ||
        precipText.contains("雪") && !precipText.contains("无")
      ) {
        0xFF9BE7FF.toInt()
      } else {
        0xC7FFFFFF.toInt()
      }
    }
  }
}
