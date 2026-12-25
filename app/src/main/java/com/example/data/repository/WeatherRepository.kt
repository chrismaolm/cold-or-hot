package com.example.data.repository

import android.content.Context
import com.example.data.local.PersonalPrefsStore
import com.example.data.local.WeatherDao
import com.example.data.remote.BuiltInCities
import com.example.data.remote.ChinaWeatherService
import com.example.domain.WeatherAnalyzer
import com.example.model.CityEntity
import com.example.model.CitySearchResult
import com.example.model.DailyWeatherRecord
import com.example.model.PersonalPreferences
import com.example.model.WeatherDashboardState
import com.example.widget.WidgetStateStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow

class WeatherRepository(
  private val context: Context,
  private val dao: WeatherDao,
  private val service: ChinaWeatherService,
  private val prefsStore: PersonalPrefsStore,
) {

  val citiesFlow: Flow<List<CityEntity>> = dao.observeCities()

  fun observeHistory(cityCode: String): Flow<List<DailyWeatherRecord>> =
    dao.observeDailyHistory(cityCode)

  fun loadPersonalPrefs(): PersonalPreferences = prefsStore.load()

  fun savePersonalPrefs(prefs: PersonalPreferences) {
    prefsStore.save(prefs)
  }

  fun hasCompletedLocationOnboarding(): Boolean = prefsStore.hasCompletedLocationOnboarding()

  fun markLocationOnboardingCompleted() {
    prefsStore.markLocationOnboardingCompleted()
  }

  fun getDefaultCityCode(): String? = prefsStore.getDefaultCityCode()

  suspend fun ensureDefaultCityExists(): CityEntity {
    val existing = dao.getAllCitiesOnce()
    if (existing.isNotEmpty()) {
      return existing.firstOrNull { it.isPrimary } ?: existing.first()
    }
    val initialSeeds =
      BuiltInCities.all.take(3).mapIndexed { index, item ->
        CityEntity(
          cityCode = item.cityCode,
          name = item.name,
          province = item.province,
          latitude = item.latitude,
          longitude = item.longitude,
          isPrimary = index == 0,
          addedAt = System.currentTimeMillis() + index,
        )
      }
    initialSeeds.forEach { dao.upsertCity(it) }
    val first = initialSeeds.first()
    if (prefsStore.getDefaultCityCode().isNullOrBlank()) {
      prefsStore.setDefaultCityCode(first.cityCode)
    }
    return first
  }

  /**
   * Returns the persisted default city (selecting it for initial display on launch),
   * or promotes the current primary/first city if no default city was previously set.
   */
  suspend fun getOrInitDefaultCity(): CityEntity {
    val fallback = ensureDefaultCityExists()
    val all = dao.getAllCitiesOnce()
    val storedCode = prefsStore.getDefaultCityCode()
    val defaultCity = all.firstOrNull { it.cityCode == storedCode } ?: fallback
    prefsStore.setDefaultCityCode(defaultCity.cityCode)
    if (!defaultCity.isPrimary) {
      dao.setPrimaryCity(defaultCity.cityCode)
    }
    return defaultCity.copy(isPrimary = true)
  }

  suspend fun setDefaultCity(city: CityEntity, prefs: PersonalPreferences) {
    prefsStore.setDefaultCityCode(city.cityCode)
    val history = dao.getDailyHistoryOnce(city.cityCode)
    val dashboard = buildDashboardState(city, history, prefs)
    if (dashboard != null) {
      WidgetStateStore.saveAndUpdateWidgets(
        context = context,
        cityName = city.name,
        today = dashboard.today,
        tomorrow = dashboard.tomorrow,
        todayVsYesterday = dashboard.todayVsYesterday,
        tomorrowVsToday = dashboard.tomorrowVsToday,
      )
    }
  }

  suspend fun resolveAndAddLocatedCity(
    latitude: Double,
    longitude: Double,
    geocoderCity: String?,
    geocoderProvince: String?,
  ): CityEntity {
    val resolved = service.resolveCityByLocation(latitude, longitude, geocoderCity, geocoderProvince)
    val existing = dao.getAllCitiesOnce()
    if (existing.isEmpty()) {
      // Seed backup popular cities first so quick switcher remains populated alongside located city
      BuiltInCities.all.take(2).forEachIndexed { index, item ->
        if (item.cityCode != resolved.cityCode) {
          dao.upsertCity(
            CityEntity(
              cityCode = item.cityCode,
              name = item.name,
              province = item.province,
              latitude = item.latitude,
              longitude = item.longitude,
              isPrimary = false,
              addedAt = System.currentTimeMillis() + index + 10,
            )
          )
        }
      }
    }
    return addOrSelectCity(resolved)
  }

  suspend fun searchCities(query: String): List<CitySearchResult> = service.searchCities(query)

  suspend fun addOrSelectCity(result: CitySearchResult): CityEntity {
    val existing = dao.getCityByCode(result.cityCode)
    val city =
      existing
        ?: CityEntity(
          cityCode = result.cityCode,
          name = result.name,
          province = result.province,
          latitude = result.latitude,
          longitude = result.longitude,
          isPrimary = true,
        )
    dao.upsertCity(city)
    dao.setPrimaryCity(city.cityCode)
    if (prefsStore.getDefaultCityCode().isNullOrBlank()) {
      prefsStore.setDefaultCityCode(city.cityCode)
    }
    return city.copy(isPrimary = true)
  }

  suspend fun selectPrimaryCity(cityCode: String) {
    dao.setPrimaryCity(cityCode)
  }

  suspend fun deleteCity(cityCode: String) {
    val all = dao.getAllCitiesOnce()
    if (all.size <= 1) return
    val target = all.find { it.cityCode == cityCode } ?: return
    dao.deleteCity(cityCode)
    dao.deleteDailyHistoryForCity(cityCode)
    val remainingList = dao.getAllCitiesOnce()
    val fallback = remainingList.firstOrNull()
    if (target.isPrimary && fallback != null) {
      dao.setPrimaryCity(fallback.cityCode)
    }
    if (prefsStore.getDefaultCityCode() == cityCode && fallback != null) {
      prefsStore.setDefaultCityCode(fallback.cityCode)
      val history = dao.getDailyHistoryOnce(fallback.cityCode)
      val dashboard = buildDashboardState(fallback, history, loadPersonalPrefs())
      if (dashboard != null) {
        WidgetStateStore.saveAndUpdateWidgets(
          context = context,
          cityName = fallback.name,
          today = dashboard.today,
          tomorrow = dashboard.tomorrow,
          todayVsYesterday = dashboard.todayVsYesterday,
          tomorrowVsToday = dashboard.tomorrowVsToday,
        )
      }
    }
  }

  suspend fun refreshCityWeather(city: CityEntity, prefs: PersonalPreferences): Result<String> {
    return runCatching {
      val outcome = service.fetchCityWeather(city)
      if (outcome.records.isEmpty()) {
        throw IllegalStateException(outcome.errorNote ?: "无法获取天气数据")
      }
      dao.upsertDailyRecords(outcome.records)
      val allHistory = dao.getDailyHistoryOnce(city.cityCode)
      val dashboard = buildDashboardState(city, allHistory, prefs, outcome.primarySourceLabel)
      val defaultCode =
        prefsStore.getDefaultCityCode()
          ?: city.cityCode.also { prefsStore.setDefaultCityCode(it) }
      if (dashboard != null && city.cityCode == defaultCode) {
        WidgetStateStore.saveAndUpdateWidgets(
          context = context,
          cityName = city.name,
          today = dashboard.today,
          tomorrow = dashboard.tomorrow,
          todayVsYesterday = dashboard.todayVsYesterday,
          tomorrowVsToday = dashboard.tomorrowVsToday,
        )
      }
      outcome.primarySourceLabel
    }
  }

  suspend fun refreshDefaultCityForWidget() {
    val all = dao.getAllCitiesOnce()
    val storedCode = prefsStore.getDefaultCityCode()
    val defaultCity =
      all.firstOrNull { it.cityCode == storedCode } ?: ensureDefaultCityExists()
    if (storedCode.isNullOrBlank()) {
      prefsStore.setDefaultCityCode(defaultCity.cityCode)
    }
    refreshCityWeather(defaultCity, loadPersonalPrefs())
  }

  suspend fun syncWidgetForDefaultCity(prefs: PersonalPreferences) {
    val all = dao.getAllCitiesOnce()
    val storedCode = prefsStore.getDefaultCityCode()
    val defaultCity = all.firstOrNull { it.cityCode == storedCode } ?: return
    val history = dao.getDailyHistoryOnce(defaultCity.cityCode)
    val dashboard = buildDashboardState(defaultCity, history, prefs) ?: return
    WidgetStateStore.saveAndUpdateWidgets(
      context = context,
      cityName = defaultCity.name,
      today = dashboard.today,
      tomorrow = dashboard.tomorrow,
      todayVsYesterday = dashboard.todayVsYesterday,
      tomorrowVsToday = dashboard.tomorrowVsToday,
    )
  }

  fun syncWidgetFromDashboard(dashboard: WeatherDashboardState) {
    if (dashboard.city.cityCode == prefsStore.getDefaultCityCode()) {
      WidgetStateStore.saveAndUpdateWidgets(
        context = context,
        cityName = dashboard.city.name,
        today = dashboard.today,
        tomorrow = dashboard.tomorrow,
        todayVsYesterday = dashboard.todayVsYesterday,
        tomorrowVsToday = dashboard.tomorrowVsToday,
      )
    }
  }

  fun buildDashboardState(
    city: CityEntity,
    history: List<DailyWeatherRecord>,
    prefs: PersonalPreferences,
    sourceLabelOverride: String? = null,
  ): WeatherDashboardState? {
    if (history.isEmpty()) return null
    val todayIso = service.todayIsoDate()
    val yesterdayIso = service.offsetIsoDate(-1)
    val tomorrowIso = service.offsetIsoDate(1)

    val sorted = history.sortedBy { it.dateIso }
    val today =
      sorted.find { it.dateIso == todayIso }
        ?: sorted.lastOrNull { it.dateIso <= todayIso }
        ?: sorted.first()
    val yesterday =
      sorted.find { it.dateIso == yesterdayIso }
        ?: sorted.lastOrNull { it.dateIso < today.dateIso }
    val tomorrow =
      sorted.find { it.dateIso == tomorrowIso }
        ?: sorted.firstOrNull { it.dateIso > today.dateIso }

    val tomorrowVsToday =
      WeatherAnalyzer.compareWeather(
        target = tomorrow ?: today,
        baseline = today,
        targetLabel = "明天",
        baselineLabel = "今天",
        prefs = prefs,
      )

    val todayVsYesterday =
      WeatherAnalyzer.compareWeather(
        target = today,
        baseline = yesterday ?: today,
        targetLabel = "今天",
        baselineLabel = "昨天",
        prefs = prefs,
      )

    val todayApparent =
      kotlin.math.round(WeatherAnalyzer.calcApparentTemp(today, prefs.coldSensitivity)).toInt()
    val tomorrowApparent =
      kotlin.math
        .round(WeatherAnalyzer.calcApparentTemp(tomorrow ?: today, prefs.coldSensitivity))
        .toInt()

    val outfitToday = WeatherAnalyzer.generateOutfitAdvice(today, todayVsYesterday, prefs)
    val outfitTomorrow =
      WeatherAnalyzer.generateOutfitAdvice(tomorrow ?: today, tomorrowVsToday, prefs)

    val timeFmt =
      SimpleDateFormat("HH:mm", Locale.CHINA).apply {
        timeZone = TimeZone.getTimeZone("Asia/Shanghai")
      }
    val updatedText = timeFmt.format(Date(today.updatedAt))

    return WeatherDashboardState(
      city = city,
      today = today,
      yesterday = yesterday,
      tomorrow = tomorrow,
      todayApparentTempC = todayApparent,
      tomorrowApparentTempC = tomorrowApparent,
      tomorrowVsToday = tomorrowVsToday,
      todayVsYesterday = todayVsYesterday,
      outfitForToday = outfitToday,
      outfitForTomorrow = outfitTomorrow,
      dataSourceLabel = sourceLabelOverride ?: today.source,
      lastUpdatedText = "更新于 $updatedText",
    )
  }
}
