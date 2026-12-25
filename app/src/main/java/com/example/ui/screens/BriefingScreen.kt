package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CityEntity
import com.example.model.ColdnessComparison
import com.example.model.DailyWeatherRecord
import com.example.model.OutfitAdvice
import com.example.model.SkyCategory
import com.example.model.WeatherDashboardState
import com.example.ui.components.PullRefreshHeaderCapsule
import com.example.ui.components.SlowNetworkRefreshLayer
import com.example.ui.components.WeatherAtmosphereEffect
import com.example.ui.components.stage.WeatherStageCanvas
import com.example.ui.components.stage.resolveStageWeatherType
import kotlin.math.abs
import kotlin.math.exp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Three-Screen Immersive Weather Experience:
 * - Zero ghosting/afterimage during horizontal swipe (clean clipToBounds, parallax strictly on background)
 * - Quick 1-tap city switching in top-left strip + "+" to search/add cities
 * - Page 0 shows percentage coldness/warmth comparison ("今天比昨天冷 18%" / "明天比今天冷 24%") + Δ°C
 * - Page 1 shows basic weather data
 * - Page 2 shows travel & outfit advice
 * - Dynamic sky background (Sunny Blue / Overcast Grey / Rain Deep Blue / Cold Ice Blue)
 * - No bottom navigation bar; strictly 3 minimalist progress dots at the bottom
 */
@Composable
fun BriefingScreen(
  dashboard: WeatherDashboardState,
  cities: List<CityEntity>,
  defaultCityCode: String? = null,
  showTomorrow: Boolean = false,
  onShowTomorrowChange: (Boolean) -> Unit = {},
  isRefreshing: Boolean,
  isSlowRefresh: Boolean = false,
  refreshSuccessTick: Long = 0L,
  onRefresh: () -> Unit = {},
  onSelectCity: (CityEntity) -> Unit,
  onOpenCityPicker: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pagerState = rememberPagerState(pageCount = { 3 })

  val density = LocalDensity.current
  val triggerPx = with(density) { 78.dp.toPx() }
  val holdPx = with(density) { 54.dp.toPx() }
  val maxPullPx = with(density) { 156.dp.toPx() }
  val maxUpBouncePx = with(density) { 36.dp.toPx() }
  val pullOffsetPx = remember { Animatable(0f) }
  val coroutineScope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val currentIsRefreshing by rememberUpdatedState(isRefreshing)
  val currentOnRefresh by rememberUpdatedState(onRefresh)
  var showSuccessCapsule by remember { mutableStateOf(false) }

  LaunchedEffect(isRefreshing) {
    if (isRefreshing) {
      showSuccessCapsule = false
      if (pullOffsetPx.value < holdPx * 0.65f) {
        pullOffsetPx.animateTo(
          targetValue = holdPx,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        )
      }
    } else if (!showSuccessCapsule && pullOffsetPx.value != 0f) {
      pullOffsetPx.animateTo(
        targetValue = 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  LaunchedEffect(refreshSuccessTick) {
    if (refreshSuccessTick > 0L) {
      showSuccessCapsule = true
      if (pullOffsetPx.value < holdPx * 0.65f) {
        pullOffsetPx.animateTo(
          targetValue = holdPx,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        )
      }
      delay(580L)
      showSuccessCapsule = false
      pullOffsetPx.animateTo(
        targetValue = 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  LaunchedEffect(dashboard.city.cityCode) {
    if (pagerState.currentPage != 0) {
      pagerState.animateScrollToPage(0)
    }
  }

  val activeRecord: DailyWeatherRecord =
    if (showTomorrow && dashboard.tomorrow != null) dashboard.tomorrow else dashboard.today
  val activeComparison: ColdnessComparison =
    if (showTomorrow && dashboard.tomorrow != null) dashboard.tomorrowVsToday
    else dashboard.todayVsYesterday
  val activeApparentC: Int =
    if (showTomorrow && dashboard.tomorrow != null) dashboard.tomorrowApparentTempC
    else dashboard.todayApparentTempC
  val activeAdvice: OutfitAdvice =
    if (showTomorrow && dashboard.tomorrow != null) dashboard.outfitForTomorrow
    else dashboard.outfitForToday

  val targetColors =
    remember(activeRecord.skyEnum, activeRecord.displayTemp, activeComparison.isColder, pagerState.currentPage) {
      val basePair =
        weatherSkyGradientColors(
          skyEnum = activeRecord.skyEnum,
          displayTemp = activeRecord.displayTemp,
          isColder = activeComparison.isColder,
          apparentTempC = activeApparentC,
        )
      val shift = pagerState.currentPage * 0.08f
      lerpColor(basePair.first, Color(0xFF0B1320), shift) to
        lerpColor(basePair.second, basePair.first, shift * 0.6f)
    }

  val topBg by
    animateColorAsState(
      targetValue = targetColors.first,
      animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
      label = "sky_top",
    )
  val bottomBg by
    animateColorAsState(
      targetValue = targetColors.second,
      animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
      label = "sky_bottom",
    )

  // Parallax is applied ONLY to background atmosphere layers so foreground text never leaves ghost trails
  val scrollProgress = pagerState.currentPage + pagerState.currentPageOffsetFraction

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(topBg, bottomBg))),
  ) {
    WeatherAtmosphereEffect(
      skyCategory = activeRecord.skyEnum,
      scrollProgress = scrollProgress,
      compact = false,
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          translationY = pullOffsetPx.value * 0.22f
        },
    )

    SlowNetworkRefreshLayer(visible = isSlowRefresh)

    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
      // Top Bar: 1-tap quick city switcher on left + "+" search, quiet 今天/明天 switch on right
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LazyRow(
          modifier = Modifier.weight(1f).padding(end = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          items(cities, key = { it.cityCode }) { city ->
            val selected = city.cityCode == dashboard.city.cityCode
            val isDefault = city.cityCode == defaultCityCode
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onSelectCity(city) },
                  )
                  .padding(vertical = 4.dp, horizontal = 2.dp)
                  .testTag("quick_city_${city.cityCode}"),
            ) {
              Text(
                text = city.name,
                fontSize = if (selected) 20.sp else 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.52f),
              )
              if (isDefault) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                  imageVector = Icons.Rounded.Star,
                  contentDescription = "默认城市",
                  tint =
                    if (selected) Color(0xFFFFE082) else Color(0xFFFFE082).copy(alpha = 0.65f),
                  modifier = Modifier.size(12.dp),
                )
              }
            }
          }

          item {
            Box(
              modifier =
                Modifier.size(28.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.16f))
                  .clickable(onClick = onOpenCityPicker)
                  .testTag("add_city_plus_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "搜索或添加城市",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        if (dashboard.tomorrow != null) {
          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DaySwitchChip(
              label = "今天",
              selected = !showTomorrow,
              onClick = {
                onShowTomorrowChange(false)
                if (pagerState.currentPage != 0) {
                  coroutineScope.launch { pagerState.animateScrollToPage(0) }
                }
              },
              tag = "switch_today_chip",
            )
            DaySwitchChip(
              label = "明天",
              selected = showTomorrow,
              onClick = {
                onShowTomorrowChange(true)
                if (pagerState.currentPage != 0) {
                  coroutineScope.launch { pagerState.animateScrollToPage(0) }
                }
              },
              tag = "switch_tomorrow_chip",
            )
          }
        }
      }

      val slowBreathTransition = rememberInfiniteTransition(label = "slow_content_breath")
      val slowContentAlpha by
        slowBreathTransition.animateFloat(
          initialValue = 0.78f,
          targetValue = 0.96f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "slow_content_alpha",
        )

      // Pull-to-refresh + elastic bounce container around the 3-screen HorizontalPager
      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .clipToBounds()
            .pointerInput(Unit) {
              val touchSlop = viewConfiguration.touchSlop
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var totalDx = 0f
                var totalDy = 0f
                var isVerticalPull = false
                var rawPull = 0f
                var crossedThreshold = false

                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull { it.id == down.id } ?: break
                  if (!change.pressed) {
                    if (isVerticalPull) {
                      val currentOffset = pullOffsetPx.value
                      if (currentOffset >= triggerPx && !currentIsRefreshing) {
                        currentOnRefresh()
                        coroutineScope.launch {
                          pullOffsetPx.animateTo(
                            targetValue = holdPx,
                            animationSpec =
                              spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                              ),
                          )
                        }
                      } else {
                        val targetRest = if (currentIsRefreshing) holdPx else 0f
                        coroutineScope.launch {
                          pullOffsetPx.animateTo(
                            targetValue = targetRest,
                            animationSpec =
                              spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                              ),
                          )
                        }
                      }
                    }
                    break
                  }

                  val delta = change.position - change.previousPosition
                  if (!isVerticalPull) {
                    totalDx += delta.x
                    totalDy += delta.y
                    val distSq = totalDx * totalDx + totalDy * totalDy
                    if (distSq > touchSlop * touchSlop) {
                      if (abs(totalDy) > abs(totalDx) * 1.15f) {
                        isVerticalPull = true
                        rawPull = totalDy
                        change.consume()
                      } else {
                        break
                      }
                    }
                  } else {
                    rawPull += delta.y
                    change.consume()
                    val damped =
                      if (rawPull >= 0f) {
                        maxPullPx * (1f - exp(-rawPull / (maxPullPx * 1.15f)))
                      } else {
                        -maxUpBouncePx * (1f - exp(rawPull / (maxUpBouncePx * 1.4f)))
                      }
                    val baseOffset =
                      if (currentIsRefreshing && rawPull >= 0f) holdPx * 0.6f else 0f
                    val finalOffset =
                      (baseOffset + damped).coerceIn(-maxUpBouncePx, maxPullPx * 1.05f)
                    if (!crossedThreshold && finalOffset >= triggerPx) {
                      crossedThreshold = true
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (crossedThreshold && finalOffset < triggerPx) {
                      crossedThreshold = false
                    }
                    coroutineScope.launch { pullOffsetPx.snapTo(finalOffset) }
                  }
                }
              }
            }
            .testTag("pull_refresh_container"),
      ) {
        PullRefreshHeaderCapsule(
          pullFraction = (pullOffsetPx.value / triggerPx).coerceAtLeast(0f),
          isRefreshing = isRefreshing,
          isSlowRefresh = isSlowRefresh,
          showSuccessState = showSuccessCapsule,
          modifier =
            Modifier.align(Alignment.TopCenter)
              .padding(top = 8.dp)
              .graphicsLayer {
                translationY =
                  ((pullOffsetPx.value * 0.25f) - 10f).coerceIn(-12f, 24f)
              },
        )

        // Shared continuous micro-landscape stage & 3-Screen HorizontalPager
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val stageHeight = (maxHeight * 0.27f).coerceIn(156.dp, 224.dp)
          val stageBottomOffset = (maxHeight * 0.12f).coerceIn(54.dp, 108.dp)
          // Reserve space for the elevated stage & its upper prop silhouette zone
          val stageReservedHeight = stageBottomOffset + stageHeight * 0.62f
          val stageWeatherType = resolveStageWeatherType(activeRecord)
          val stageSeed = "${dashboard.city.cityCode}_$showTomorrow"
          val isRaining =
            activeRecord.skyEnum == SkyCategory.RAIN ||
              (activeRecord.weatherText.contains("雨") && !activeRecord.weatherText.contains("无雨")) ||
              (activeRecord.hasPrecipitation &&
                activeRecord.precipitationText.contains("雨") &&
                !activeRecord.precipitationText.contains("无雨"))

          // Continuous ambient stage lifted higher and softly panning across all 3 cards
          WeatherStageCanvas(
            weatherType = stageWeatherType,
            sessionSeed = stageSeed,
            scrollProgress = scrollProgress,
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .padding(bottom = stageBottomOffset)
                .fillMaxWidth()
                .height(stageHeight)
                .graphicsLayer {
                  translationY = pullOffsetPx.value * 0.68f
                  alpha = if (isSlowRefresh) slowContentAlpha else 1f
                },
          )

          HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier =
              Modifier.fillMaxSize()
                .clipToBounds()
                .graphicsLayer {
                  translationY = pullOffsetPx.value
                  alpha = if (isSlowRefresh) slowContentAlpha else 1f
                }
                .testTag("immersive_pager"),
          ) { page ->
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
              when (page) {
                0 ->
                  EmotionFirstPage(
                    weatherFeatureText = activeRecord.weatherText,
                    comparison = activeComparison,
                    stageReservedHeight = stageReservedHeight,
                  )
                1 ->
                  BasicWeatherSecondPage(
                    record = activeRecord,
                    apparentTempC = activeApparentC,
                    isTomorrow = showTomorrow,
                    stageReservedHeight = stageReservedHeight,
                  )
                2 ->
                  TravelAdviceThirdPage(
                    advice = activeAdvice,
                    isTomorrow = showTomorrow,
                    showUmbrella = isRaining,
                    stageReservedHeight = stageReservedHeight,
                  )
              }
            }
          }

          // Subtle swipe hint anchored cleanly near the bottom below the elevated stage
          val hintAlpha = (1f - scrollProgress).coerceIn(0f, 1f)
          if (hintAlpha > 0.02f) {
            Box(
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .padding(bottom = 8.dp)
                  .height(26.dp)
                  .graphicsLayer { alpha = hintAlpha },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "左滑查看天气与建议",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.52f),
              )
            }
          }
        }
      }

      // Bottom: Strictly 3 minimalist progress dots
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(3) { index ->
          val active = pagerState.currentPage == index
          Box(
            modifier =
              Modifier.padding(horizontal = 5.dp)
                .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                .clip(CircleShape)
                .background(
                  if (active) Color.White else Color.White.copy(alpha = 0.35f)
                )
                .testTag("progress_dot_$index"),
          )
        }
      }
    }
  }
}

@Composable
private fun DaySwitchChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(50))
        .background(if (selected) Color.White.copy(alpha = 0.25f) else Color.Transparent)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = 12.dp, vertical = 5.dp)
        .testTag(tag),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
    )
  }
}

/**
 * 第一页：天气情绪
 * - 上下两部分保持紧凑和谐的视觉节奏，居中排版
 */
@Composable
private fun EmotionFirstPage(
  weatherFeatureText: String,
  comparison: ColdnessComparison,
  stageReservedHeight: androidx.compose.ui.unit.Dp,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().testTag("page_emotion"),
  ) {
    Spacer(modifier = Modifier.weight(0.42f))

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = weatherFeatureText,
        fontSize = if (weatherFeatureText.length >= 4) 38.sp else 50.sp,
        lineHeight = 54.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("first_page_weather_feature"),
      )

      Spacer(modifier = Modifier.height(22.dp))

      val percentText =
        when {
          comparison.isColder -> "冷 ${abs(comparison.deltaPercent)}%"
          comparison.isWarmer -> "暖 ${comparison.deltaPercent}%"
          else -> "差不多"
        }

      val subjectText =
        if (comparison.headline.startsWith("明天")) "明天比今天" else "今天比昨天"

      Text(
        text = subjectText,
        fontSize = 19.sp,
        fontWeight = FontWeight.Normal,
        color = Color.White.copy(alpha = 0.78f),
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = percentText,
        fontSize = 58.sp,
        lineHeight = 62.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = comparison.tempDeltaText,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Light,
        color = Color.White.copy(alpha = 0.86f),
        textAlign = TextAlign.Center,
      )
    }

    Spacer(modifier = Modifier.weight(0.58f))
    Spacer(modifier = Modifier.height(stageReservedHeight))
  }
}

/**
 * 第二页：天气基础数据
 * 与第一页共享同一自适应比例基准，保证三页高度统一、数据与舞台间距舒展
 */
@Composable
private fun BasicWeatherSecondPage(
  record: DailyWeatherRecord,
  apparentTempC: Int,
  isTomorrow: Boolean,
  stageReservedHeight: androidx.compose.ui.unit.Dp,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().testTag("page_basic_data"),
  ) {
    Spacer(modifier = Modifier.weight(0.42f))

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = if (isTomorrow) "明日气温" else "当前温度",
        fontSize = 15.sp,
        color = Color.White.copy(alpha = 0.70f),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${record.displayTemp}°C",
        fontSize = 56.sp,
        lineHeight = 60.sp,
        fontWeight = FontWeight.Thin,
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "天气与体感",
        fontSize = 14.sp,
        color = Color.White.copy(alpha = 0.68f),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${record.weatherText} · 体感 ${apparentTempC}°C",
        fontSize = 23.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = if (isTomorrow) "明日最高/低温" else "今日最高/低温",
        fontSize = 14.sp,
        color = Color.White.copy(alpha = 0.68f),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${record.tempHigh}° / ${record.tempLow}°",
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(16.dp))

      val humidityPart = record.humidity?.let { " · 湿度 ${it}%" } ?: ""
      Text(
        text = "风力与湿度",
        fontSize = 14.sp,
        color = Color.White.copy(alpha = 0.68f),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${record.windDirection} ${record.windLevel}级$humidityPart",
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
        color = Color.White.copy(alpha = 0.92f),
        textAlign = TextAlign.Center,
      )
    }

    Spacer(modifier = Modifier.weight(0.58f))
    Spacer(modifier = Modifier.height(stageReservedHeight))
  }
}

/**
 * 第三页：出行建议
 * 与前两页共享同一自适应比例基准；标签精简为「OOTD」，雨伞提示仅在下雨时显示
 */
@Composable
private fun TravelAdviceThirdPage(
  advice: OutfitAdvice,
  isTomorrow: Boolean,
  showUmbrella: Boolean,
  stageReservedHeight: androidx.compose.ui.unit.Dp,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().testTag("page_travel_advice"),
  ) {
    Spacer(modifier = Modifier.weight(0.42f))

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    ) {
      Text(
        text = if (isTomorrow) "明日OOTD" else "OOTD",
        fontSize = 16.sp,
        color = Color.White.copy(alpha = 0.72f),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = advice.title.removePrefix("建议"),
        fontSize = 36.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      if (showUmbrella) {
        Spacer(modifier = Modifier.height(32.dp))

        Text(
          text = "雨伞准备",
          fontSize = 15.sp,
          color = Color.White.copy(alpha = 0.70f),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = advice.umbrellaSummary,
          fontSize = 23.sp,
          lineHeight = 30.sp,
          fontWeight = FontWeight.Medium,
          color = Color.White,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("umbrella_advice_text"),
        )
      }
    }

    Spacer(modifier = Modifier.weight(0.58f))
    Spacer(modifier = Modifier.height(stageReservedHeight))
  }
}

fun weatherSkyGradientColors(
  skyEnum: SkyCategory,
  displayTemp: Int,
  isColder: Boolean,
  apparentTempC: Int,
): Pair<Color, Color> {
  return when {
    skyEnum == SkyCategory.RAIN ->
      Color(0xFF0E2340) to Color(0xFF1D406B) // 雨天深蓝
    skyEnum == SkyCategory.SNOW ||
      displayTemp <= 6 ||
      (isColder && apparentTempC <= 9) ->
      Color(0xFF0B486B) to Color(0xFF2B8CBE) // 寒冷天气冰蓝
    skyEnum == SkyCategory.OVERCAST ||
      skyEnum == SkyCategory.CLOUDY ->
      Color(0xFF475569) to Color(0xFF6B7280) // 阴天灰色
    else ->
      Color(0xFF165CD6) to Color(0xFF438EFF) // 晴天蓝色
  }
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
  val f = fraction.coerceIn(0f, 1f)
  return Color(
    red = start.red + (stop.red - start.red) * f,
    green = start.green + (stop.green - start.green) * f,
    blue = start.blue + (stop.blue - start.blue) * f,
    alpha = start.alpha + (stop.alpha - start.alpha) * f,
  )
}

fun skyIcon(sky: SkyCategory): ImageVector {
  return when (sky) {
    SkyCategory.SUNNY -> Icons.Rounded.WbSunny
    SkyCategory.CLOUDY,
    SkyCategory.OVERCAST -> Icons.Rounded.Cloud
    SkyCategory.RAIN -> Icons.Rounded.WaterDrop
    SkyCategory.SNOW -> Icons.Rounded.AcUnit
  }
}
