package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PersonalPrefsStore
import com.example.data.local.WeatherDatabase
import com.example.data.location.LocationResolver
import com.example.data.remote.BuiltInCities
import com.example.data.remote.ChinaWeatherService
import com.example.data.repository.WeatherRepository
import com.example.model.CityEntity
import com.example.model.CitySearchResult
import com.example.model.ColdSensitivity
import com.example.model.HumorTone
import com.example.model.OutfitStyle
import com.example.model.PersonalPreferences
import com.example.model.WeatherDashboardState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BriefingUiState {
  data object Loading : BriefingUiState

  data class Ready(
    val dashboard: WeatherDashboardState,
    val cities: List<CityEntity>,
    val prefs: PersonalPreferences,
    val isRefreshing: Boolean = false,
    val isSlowRefresh: Boolean = false,
    val refreshSuccessTick: Long = 0L,
    val bannerMessage: String? = null,
  ) : BriefingUiState

  data class Error(
    val message: String,
    val cities: List<CityEntity>,
  ) : BriefingUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: WeatherRepository by lazy {
    val db = WeatherDatabase.getInstance(application)
    WeatherRepository(
      context = application.applicationContext,
      dao = db.weatherDao(),
      service = ChinaWeatherService(),
      prefsStore = PersonalPrefsStore(application.applicationContext),
    )
  }

  private val isRefreshing = MutableStateFlow(false)
  private val isSlowRefresh = MutableStateFlow(false)
  private val refreshSuccessTick = MutableStateFlow(0L)
  private val bannerMessage = MutableStateFlow<String?>(null)
  private val errorMessage = MutableStateFlow<String?>(null)
  private val sourceOverride = MutableStateFlow<String?>(null)

  private val _personalPrefs = MutableStateFlow(repository.loadPersonalPrefs())
  val personalPrefs: StateFlow<PersonalPreferences> = _personalPrefs.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _searchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
  val searchResults: StateFlow<List<CitySearchResult>> = _searchResults.asStateFlow()

  private val _isSearching = MutableStateFlow(false)
  val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

  private val _needsLocationOnboarding =
    MutableStateFlow(!repository.hasCompletedLocationOnboarding())
  val needsLocationOnboarding: StateFlow<Boolean> = _needsLocationOnboarding.asStateFlow()

  private val _isLocating = MutableStateFlow(false)
  val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

  private val _loadingStatusText = MutableStateFlow("正在同步中国天气网...")
  val loadingStatusText: StateFlow<String> = _loadingStatusText.asStateFlow()

  private val _defaultCityCode = MutableStateFlow(repository.getDefaultCityCode())
  val defaultCityCode: StateFlow<String?> = _defaultCityCode.asStateFlow()

  private val _acknowledgedGetIt = MutableStateFlow(false)
  val acknowledgedGetIt: StateFlow<Boolean> = _acknowledgedGetIt.asStateFlow()

  private var searchJob: Job? = null

  private val citiesFlow = repository.citiesFlow

  private val activeCityFlow =
    citiesFlow.flatMapLatest { cities ->
      val primary = cities.firstOrNull { it.isPrimary } ?: cities.firstOrNull()
      if (primary == null) {
        flowOf(null to emptyList<com.example.model.DailyWeatherRecord>())
      } else {
        repository.observeHistory(primary.cityCode).flatMapLatest { records ->
          flowOf(primary to records)
        }
      }
    }

  private val defaultCityHistoryFlow =
    combine(citiesFlow, _defaultCityCode) { cities, defaultCode ->
        cities.firstOrNull { it.cityCode == defaultCode }
          ?: cities.firstOrNull { it.isPrimary }
          ?: cities.firstOrNull()
      }
      .flatMapLatest { defaultCity ->
        if (defaultCity == null) {
          flowOf(null to emptyList<com.example.model.DailyWeatherRecord>())
        } else {
          repository.observeHistory(defaultCity.cityCode).flatMapLatest { records ->
            flowOf(defaultCity to records)
          }
        }
      }

  val defaultCityDashboard: StateFlow<WeatherDashboardState?> =
    combine(defaultCityHistoryFlow, _personalPrefs) { (city, history), prefs ->
        if (city == null) null else repository.buildDashboardState(city, history, prefs)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
      )

  private val refreshSignalsFlow =
    combine(isRefreshing, isSlowRefresh, refreshSuccessTick) { refreshing, slow, tick ->
      Triple(refreshing, slow, tick)
    }

  val uiState: StateFlow<BriefingUiState> =
    combine(
        citiesFlow,
        activeCityFlow,
        _personalPrefs,
        refreshSignalsFlow,
        bannerMessage,
        errorMessage,
        sourceOverride,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cities = values[0] as List<CityEntity>
        @Suppress("UNCHECKED_CAST")
        val cityAndHistory =
          values[1] as Pair<CityEntity?, List<com.example.model.DailyWeatherRecord>>
        val prefs = values[2] as PersonalPreferences
        @Suppress("UNCHECKED_CAST")
        val refreshMeta = values[3] as Triple<Boolean, Boolean, Long>
        val refreshing = refreshMeta.first
        val slowRefresh = refreshMeta.second
        val successTick = refreshMeta.third
        val banner = values[4] as String?
        val error = values[5] as String?
        val src = values[6] as String?

        val city = cityAndHistory.first
        val history = cityAndHistory.second
        if (city == null) {
          BriefingUiState.Loading
        } else {
          val dashboard = repository.buildDashboardState(city, history, prefs, src)
          if (dashboard != null) {
            BriefingUiState.Ready(
              dashboard = dashboard,
              cities = cities,
              prefs = prefs,
              isRefreshing = refreshing,
              isSlowRefresh = slowRefresh,
              refreshSuccessTick = successTick,
              bannerMessage = banner,
            )
          } else if (error != null && !refreshing) {
            BriefingUiState.Error(message = error, cities = cities)
          } else {
            BriefingUiState.Loading
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BriefingUiState.Loading,
      )

  init {
    viewModelScope.launch {
      _searchResults.value = repository.searchCities("")
      if (repository.hasCompletedLocationOnboarding()) {
        val defaultCity = repository.getOrInitDefaultCity()
        _defaultCityCode.value = defaultCity.cityCode
        refreshWeather(defaultCity)
      } else {
        _loadingStatusText.value = "正在请求位置权限以获取当地天气..."
      }
    }
  }

  fun locateAndShowCurrentWeather(
    isOnboarding: Boolean = true,
    onCompleted: (() -> Unit)? = null,
  ) {
    if (_isLocating.value) return
    viewModelScope.launch {
      _isLocating.value = true
      _loadingStatusText.value = "正在获取当前位置..."
      val coords = LocationResolver.fetchCurrentCoordinates(getApplication())
      if (coords != null) {
        val (lat, lon) = coords
        _loadingStatusText.value = "正在搜索当前地区天气..."
        val geo = LocationResolver.reverseGeocodeCity(getApplication(), lat, lon)
        val locatedCity = repository.resolveAndAddLocatedCity(lat, lon, geo?.first, geo?.second)
        repository.markLocationOnboardingCompleted()
        _needsLocationOnboarding.value = false
        _acknowledgedGetIt.value = false
        if (isOnboarding || _defaultCityCode.value.isNullOrBlank()) {
          _defaultCityCode.value = locatedCity.cityCode
          repository.setDefaultCity(locatedCity, _personalPrefs.value)
        }
        refreshWeather(locatedCity)
        if (!isOnboarding) {
          bannerMessage.value = "已定位到当前地区：${locatedCity.name}"
        }
      } else {
        repository.markLocationOnboardingCompleted()
        _needsLocationOnboarding.value = false
        val fallbackCity = repository.getOrInitDefaultCity()
        _defaultCityCode.value = fallbackCity.cityCode
        refreshWeather(fallbackCity)
        bannerMessage.value = "暂未获取到当前位置，已显示默认城市天气"
      }
      _isLocating.value = false
      onCompleted?.invoke()
    }
  }

  fun onLocationPermissionDenied() {
    viewModelScope.launch {
      repository.markLocationOnboardingCompleted()
      _needsLocationOnboarding.value = false
      _loadingStatusText.value = "正在同步默认城市天气..."
      val defaultCity = repository.getOrInitDefaultCity()
      _defaultCityCode.value = defaultCity.cityCode
      refreshWeather(defaultCity)
      bannerMessage.value = "未开启位置权限，已为您展示默认城市天气"
    }
  }

  fun showLocationDeniedHint() {
    bannerMessage.value = "未授予位置权限，请在系统设置开启或手动搜索城市"
  }

  fun refreshCurrentCity(fromUserPull: Boolean = false) {
    if (fromUserPull && isRefreshing.value) return
    val current = (uiState.value as? BriefingUiState.Ready)?.dashboard?.city
    if (current != null) {
      refreshWeather(current, fromUserPull = fromUserPull)
    } else {
      viewModelScope.launch {
        val city = repository.ensureDefaultCityExists()
        refreshWeather(city, fromUserPull = fromUserPull)
      }
    }
  }

  private fun refreshWeather(city: CityEntity, fromUserPull: Boolean = false) {
    viewModelScope.launch {
      isRefreshing.value = true
      isSlowRefresh.value = false
      errorMessage.value = null
      val startMs = System.currentTimeMillis()
      val slowMonitorJob =
        launch {
          delay(650L)
          if (isRefreshing.value) {
            isSlowRefresh.value = true
            _loadingStatusText.value = "网络较慢，正在努力请求最新气象数据..."
          }
        }
      val res = repository.refreshCityWeather(city, _personalPrefs.value)
      if (fromUserPull) {
        val elapsed = System.currentTimeMillis() - startMs
        if (elapsed < 360L) {
          delay(360L - elapsed)
        }
      }
      slowMonitorJob.cancel()
      isSlowRefresh.value = false
      res
        .onSuccess { sourceLabel ->
          sourceOverride.value = sourceLabel
          bannerMessage.value = null
          if (fromUserPull) {
            refreshSuccessTick.value = refreshSuccessTick.value + 1L
          }
        }
        .onFailure { err ->
          val msg = err.message ?: "网络请求失败"
          errorMessage.value = msg
          bannerMessage.value = "刷新提示：$msg"
        }
      isRefreshing.value = false
    }
  }

  fun setDefaultCity(city: CityEntity) {
    viewModelScope.launch {
      _defaultCityCode.value = city.cityCode
      repository.setDefaultCity(city, _personalPrefs.value)
      bannerMessage.value = "已将「${city.name}」设为默认城市，桌面插件将展示其天气"
      refreshWeather(city)
    }
  }

  fun selectCity(city: CityEntity) {
    val currentCode = (uiState.value as? BriefingUiState.Ready)?.dashboard?.city?.cityCode
    if (city.cityCode == currentCode) return
    viewModelScope.launch {
      _acknowledgedGetIt.value = false
      repository.selectPrimaryCity(city.cityCode)
      refreshWeather(city.copy(isPrimary = true))
    }
  }

  fun deleteCity(cityCode: String) {
    val wasDefault = _defaultCityCode.value == cityCode
    viewModelScope.launch {
      repository.deleteCity(cityCode)
      val newDefault = repository.getDefaultCityCode()
      _defaultCityCode.value = newDefault
      if (wasDefault) {
        repository.refreshDefaultCityForWidget()
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
    _searchResults.value = BuiltInCities.searchLocal(query)
    searchJob?.cancel()
    if (query.isBlank()) {
      _isSearching.value = false
      return
    }
    searchJob =
      viewModelScope.launch {
        delay(220)
        _isSearching.value = true
        _searchResults.value = repository.searchCities(query)
        _isSearching.value = false
      }
  }

  fun addAndSelectCity(result: CitySearchResult, onDone: () -> Unit) {
    viewModelScope.launch {
      _acknowledgedGetIt.value = false
      val added = repository.addOrSelectCity(result)
      refreshWeather(added)
      onDone()
    }
  }

  fun updateNickname(nickname: String) {
    updatePrefs { it.copy(nickname = nickname.ifBlank { "天气观察员" }) }
  }

  fun updateColdSensitivity(sensitivity: ColdSensitivity) {
    updatePrefs { it.copy(coldSensitivity = sensitivity) }
  }

  fun updateOutfitStyle(style: OutfitStyle) {
    updatePrefs { it.copy(outfitStyle = style) }
  }

  fun updateHumorTone(tone: HumorTone) {
    updatePrefs { it.copy(humorTone = tone) }
  }

  private fun updatePrefs(transform: (PersonalPreferences) -> PersonalPreferences) {
    val updated = transform(_personalPrefs.value)
    _personalPrefs.value = updated
    repository.savePersonalPrefs(updated)
    viewModelScope.launch {
      repository.syncWidgetForDefaultCity(updated)
    }
  }

  fun markGetItClicked() {
    if (!_acknowledgedGetIt.value) {
      _acknowledgedGetIt.value = true
      updatePrefs { it.copy(getItCount = it.getItCount + 1) }
    }
  }

  fun resetGetIt() {
    _acknowledgedGetIt.value = false
  }

  fun dismissBanner() {
    bannerMessage.value = null
  }
}
