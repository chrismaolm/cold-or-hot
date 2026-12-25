package com.example

import android.Manifest
import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.location.LocationResolver
import com.example.ui.BriefingUiState
import com.example.ui.WeatherViewModel
import com.example.ui.components.AtmosphericFullLoadingView
import com.example.ui.screens.BriefingScreen
import com.example.ui.screens.CitySearchScreen
import com.example.ui.screens.WidgetPreviewScreen
import com.example.ui.screens.weatherSkyGradientColors
import com.example.ui.theme.WenchaWeatherTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      WenchaWeatherTheme {
        SyncImmersiveSystemBars(lightIcons = true, modalLightBg = false)
        WenchaWeatherApp()
      }
    }
  }
}

@Composable
private fun SyncImmersiveSystemBars(lightIcons: Boolean, modalLightBg: Boolean) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      val darkBars = modalLightBg
      controller.isAppearanceLightStatusBars = darkBars
      controller.isAppearanceLightNavigationBars = darkBars
    }
  }
}

@Composable
fun WenchaWeatherApp(viewModel: WeatherViewModel = viewModel()) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
  val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
  val needsLocationOnboarding by viewModel.needsLocationOnboarding.collectAsStateWithLifecycle()
  val isLocating by viewModel.isLocating.collectAsStateWithLifecycle()
  val loadingStatusText by viewModel.loadingStatusText.collectAsStateWithLifecycle()
  val defaultCityCode by viewModel.defaultCityCode.collectAsStateWithLifecycle()
  val defaultCityDashboard by viewModel.defaultCityDashboard.collectAsStateWithLifecycle()

  var showCitySearch by rememberSaveable { mutableStateOf(false) }
  var showWidgetPreview by rememberSaveable { mutableStateOf(false) }
  var showTomorrow by rememberSaveable { mutableStateOf(false) }
  var pendingCloseSearchOnLocate by remember { mutableStateOf(false) }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
      val granted =
        grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
          LocationResolver.hasLocationPermission(context)
      if (granted) {
        val shouldCloseSearch = pendingCloseSearchOnLocate
        pendingCloseSearchOnLocate = false
        viewModel.locateAndShowCurrentWeather(isOnboarding = !shouldCloseSearch) {
          if (shouldCloseSearch) showCitySearch = false
        }
      } else {
        pendingCloseSearchOnLocate = false
        if (needsLocationOnboarding) {
          viewModel.onLocationPermissionDenied()
        } else {
          viewModel.showLocationDeniedHint()
        }
      }
    }

  LaunchedEffect(needsLocationOnboarding) {
    if (needsLocationOnboarding) {
      if (LocationResolver.hasLocationPermission(context)) {
        viewModel.locateAndShowCurrentWeather(isOnboarding = true)
      } else {
        locationPermissionLauncher.launch(
          arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
          )
        )
      }
    }
  }

  SyncImmersiveSystemBars(
    lightIcons = !showWidgetPreview,
    modalLightBg = showWidgetPreview && !androidx.compose.foundation.isSystemInDarkTheme(),
  )

  Box(modifier = Modifier.fillMaxSize()) {
    when (val state = uiState) {
      is BriefingUiState.Loading -> {
        AtmosphericFullLoadingView(statusText = loadingStatusText)
      }

      is BriefingUiState.Error -> {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(listOf(Color(0xFF0E2340), Color(0xFF1D406B)))
              )
              .padding(24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "暂时无法获取天气",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = state.message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = { viewModel.refreshCurrentCity() },
            modifier = Modifier.testTag("retry_fetch_button"),
          ) {
            Text("重试")
          }
        }
      }

      is BriefingUiState.Ready -> {
        Box(modifier = Modifier.fillMaxSize()) {
          BriefingScreen(
            dashboard = state.dashboard,
            cities = state.cities,
            defaultCityCode = defaultCityCode,
            showTomorrow = showTomorrow,
            onShowTomorrowChange = { showTomorrow = it },
            isRefreshing = state.isRefreshing || isLocating,
            isSlowRefresh = state.isSlowRefresh,
            refreshSuccessTick = state.refreshSuccessTick,
            onRefresh = { viewModel.refreshCurrentCity(fromUserPull = true) },
            onSelectCity = { viewModel.selectCity(it) },
            onOpenCityPicker = { showCitySearch = true },
          )

          state.bannerMessage?.let { banner ->
            Snackbar(
              modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
              action = {
                TextButton(onClick = { viewModel.dismissBanner() }) {
                  Text("知道了")
                }
              },
            ) {
              Text(banner)
            }
          }
        }
      }
    }

    val activeCardColors =
      when (val s = uiState) {
        is BriefingUiState.Ready -> {
          val dash = s.dashboard
          val activeRecord =
            if (showTomorrow && dash.tomorrow != null) dash.tomorrow else dash.today
          val activeComparison =
            if (showTomorrow && dash.tomorrow != null) dash.tomorrowVsToday
            else dash.todayVsYesterday
          val activeApparentC =
            if (showTomorrow && dash.tomorrow != null) dash.tomorrowApparentTempC
            else dash.todayApparentTempC
          weatherSkyGradientColors(
            skyEnum = activeRecord.skyEnum,
            displayTemp = activeRecord.displayTemp,
            isColder = activeComparison.isColder,
            apparentTempC = activeApparentC,
          )
        }
        else -> Color(0xFF0E2340) to Color(0xFF1D406B)
      }

    AnimatedVisibility(
      visible = showCitySearch,
      enter = fadeIn(animationSpec = tween(durationMillis = 200)),
      exit = fadeOut(animationSpec = tween(durationMillis = 160)),
    ) {
      val savedCities =
        when (val s = uiState) {
          is BriefingUiState.Ready -> s.cities
          is BriefingUiState.Error -> s.cities
          else -> emptyList()
        }
      CitySearchScreen(
        query = searchQuery,
        results = searchResults,
        savedCities = savedCities,
        defaultCityCode = defaultCityCode,
        cardColors = activeCardColors,
        isSearching = isSearching,
        isLocating = isLocating,
        onQueryChange = { viewModel.updateSearchQuery(it) },
        onLocateCurrentCity = {
          if (LocationResolver.hasLocationPermission(context)) {
            viewModel.locateAndShowCurrentWeather(isOnboarding = false) {
              showCitySearch = false
            }
          } else {
            pendingCloseSearchOnLocate = true
            locationPermissionLauncher.launch(
              arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
              )
            )
          }
        },
        onAddCity = { result ->
          viewModel.addAndSelectCity(result) { showCitySearch = false }
        },
        onSelectSavedCity = { city -> viewModel.selectCity(city) },
        onSetDefaultCity = { city -> viewModel.setDefaultCity(city) },
        onDeleteSavedCity = { code -> viewModel.deleteCity(code) },
        onOpenWidgetPreview = {
          showCitySearch = false
          showWidgetPreview = true
        },
        onBack = { showCitySearch = false },
      )
    }

    if (showWidgetPreview) {
      val previewDashboard = defaultCityDashboard ?: (uiState as? BriefingUiState.Ready)?.dashboard
      if (previewDashboard != null) {
        WidgetPreviewScreen(
          dashboard = previewDashboard,
          onChangeDefaultCity = {
            showWidgetPreview = false
            showCitySearch = true
          },
          onBack = { showWidgetPreview = false },
        )
      } else {
        showWidgetPreview = false
      }
    }
  }
}
