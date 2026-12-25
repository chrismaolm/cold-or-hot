package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.example.model.ColdnessComparison
import com.example.model.DailyWeatherRecord
import com.example.model.SkyCategory

data class WidgetSnapshot(
  val cityName: String,
  val todayTempText: String,
  val todaySkyShort: String,
  val todayWindText: String,
  val todayRainSnowText: String,
  val todaySkyCategory: String,
  val todayPosterHeadline: String,
  val todayReasonText: String,
  val todayIsColder: Boolean,
  val todayIsWarmer: Boolean,
  val tomorrowTempText: String,
  val tomorrowSkyShort: String,
  val tomorrowWindText: String,
  val tomorrowRainSnowText: String,
  val tomorrowSkyCategory: String,
  val tomorrowPosterHeadline: String,
  val tomorrowReasonText: String,
  val tomorrowIsColder: Boolean,
  val tomorrowIsWarmer: Boolean,
  val activeCardIndex: Int,
)

object WidgetStateStore {
  private const val PREFS = "wencha_widget_prefs"
  private const val KEY_CITY = "city_name"
  private const val KEY_TODAY_TEMP = "today_temp"
  private const val KEY_TODAY_SKY = "today_sky"
  private const val KEY_TODAY_WIND = "today_wind"
  private const val KEY_TODAY_PRECIP = "today_precip"
  private const val KEY_TODAY_CAT = "today_cat"
  private const val KEY_TODAY_POSTER = "today_poster"
  private const val KEY_TODAY_REASON = "today_reason"
  private const val KEY_TODAY_COLDER = "today_colder"
  private const val KEY_TODAY_WARMER = "today_warmer"

  private const val KEY_TOMORROW_TEMP = "tomorrow_temp"
  private const val KEY_TOMORROW_SKY = "tomorrow_sky"
  private const val KEY_TOMORROW_WIND = "tomorrow_wind"
  private const val KEY_TOMORROW_PRECIP = "tomorrow_precip"
  private const val KEY_TOMORROW_CAT = "tomorrow_cat"
  private const val KEY_TOMORROW_POSTER = "tomorrow_poster"
  private const val KEY_TOMORROW_REASON = "tomorrow_reason"
  private const val KEY_TOMORROW_COLDER = "tomorrow_colder"
  private const val KEY_TOMORROW_WARMER = "tomorrow_warmer"

  private const val KEY_ACTIVE_CARD = "active_card_index"

  fun saveAndUpdateWidgets(
    context: Context,
    cityName: String,
    today: DailyWeatherRecord,
    tomorrow: DailyWeatherRecord?,
    todayVsYesterday: ColdnessComparison,
    tomorrowVsToday: ColdnessComparison,
  ) {
    val tm = tomorrow ?: today
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    prefs
      .edit()
      .putString(KEY_CITY, cityName)
      .putString(KEY_TODAY_TEMP, "${today.displayTemp}°C")
      .putString(KEY_TODAY_SKY, today.skyEnum.label)
      .putString(KEY_TODAY_WIND, "${today.windDirection} ${today.windLevel}级")
      .putString(KEY_TODAY_PRECIP, today.precipitationText)
      .putString(KEY_TODAY_CAT, today.skyCategory)
      .putString(KEY_TODAY_POSTER, todayVsYesterday.posterTitle)
      .putString(KEY_TODAY_REASON, todayVsYesterday.reasonSummary)
      .putBoolean(KEY_TODAY_COLDER, todayVsYesterday.isColder)
      .putBoolean(KEY_TODAY_WARMER, todayVsYesterday.isWarmer)
      .putString(KEY_TOMORROW_TEMP, "${tm.tempLow}~${tm.tempHigh}°")
      .putString(KEY_TOMORROW_SKY, tm.skyEnum.label)
      .putString(KEY_TOMORROW_WIND, "${tm.windDirection} ${tm.windLevel}级")
      .putString(KEY_TOMORROW_PRECIP, tm.precipitationText)
      .putString(KEY_TOMORROW_CAT, tm.skyCategory)
      .putString(KEY_TOMORROW_POSTER, tomorrowVsToday.posterTitle)
      .putString(KEY_TOMORROW_REASON, tomorrowVsToday.reasonSummary)
      .putBoolean(KEY_TOMORROW_COLDER, tomorrowVsToday.isColder)
      .putBoolean(KEY_TOMORROW_WARMER, tomorrowVsToday.isWarmer)
      .apply()

    refreshAllWidgets(context)
  }

  fun selectCard(context: Context, index: Int): Int {
    val target = index.coerceIn(0, 1)
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (prefs.getInt(KEY_ACTIVE_CARD, 0) != target) {
      prefs.edit().putInt(KEY_ACTIVE_CARD, target).apply()
      refreshAllWidgets(context)
    }
    return target
  }

  fun toggleCard(context: Context): Int {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val next = if (prefs.getInt(KEY_ACTIVE_CARD, 0) == 0) 1 else 0
    prefs.edit().putInt(KEY_ACTIVE_CARD, next).apply()
    refreshAllWidgets(context)
    return next
  }

  private fun refreshAllWidgets(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val ids =
      manager.getAppWidgetIds(ComponentName(context, WeatherAppWidgetProvider::class.java))
    if (ids.isNotEmpty()) {
      WeatherAppWidgetProvider.updateWidgets(context, manager, ids)
    }
  }

  fun load(context: Context): WidgetSnapshot {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    return WidgetSnapshot(
      cityName = prefs.getString(KEY_CITY, "北京") ?: "北京",
      todayTempText = prefs.getString(KEY_TODAY_TEMP, "--°C") ?: "--°C",
      todaySkyShort = prefs.getString(KEY_TODAY_SKY, "晴天") ?: "晴天",
      todayWindText = prefs.getString(KEY_TODAY_WIND, "北风 3级") ?: "北风 3级",
      todayRainSnowText = prefs.getString(KEY_TODAY_PRECIP, "无雨雪") ?: "无雨雪",
      todaySkyCategory =
        prefs.getString(KEY_TODAY_CAT, SkyCategory.SUNNY.name) ?: SkyCategory.SUNNY.name,
      todayPosterHeadline = prefs.getString(KEY_TODAY_POSTER, "打开App同步") ?: "打开App同步",
      todayReasonText = prefs.getString(KEY_TODAY_REASON, "今日与昨日对比") ?: "今日与昨日对比",
      todayIsColder = prefs.getBoolean(KEY_TODAY_COLDER, true),
      todayIsWarmer = prefs.getBoolean(KEY_TODAY_WARMER, false),
      tomorrowTempText = prefs.getString(KEY_TOMORROW_TEMP, "--°C") ?: "--°C",
      tomorrowSkyShort = prefs.getString(KEY_TOMORROW_SKY, "多云") ?: "多云",
      tomorrowWindText = prefs.getString(KEY_TOMORROW_WIND, "北风 3级") ?: "北风 3级",
      tomorrowRainSnowText = prefs.getString(KEY_TOMORROW_PRECIP, "无雨雪") ?: "无雨雪",
      tomorrowSkyCategory =
        prefs.getString(KEY_TOMORROW_CAT, SkyCategory.CLOUDY.name) ?: SkyCategory.CLOUDY.name,
      tomorrowPosterHeadline = prefs.getString(KEY_TOMORROW_POSTER, "比今天冷") ?: "比今天冷",
      tomorrowReasonText = prefs.getString(KEY_TOMORROW_REASON, "明日与今日对比") ?: "明日与今日对比",
      tomorrowIsColder = prefs.getBoolean(KEY_TOMORROW_COLDER, true),
      tomorrowIsWarmer = prefs.getBoolean(KEY_TOMORROW_WARMER, false),
      activeCardIndex = prefs.getInt(KEY_ACTIVE_CARD, 0).coerceIn(0, 1),
    )
  }
}
