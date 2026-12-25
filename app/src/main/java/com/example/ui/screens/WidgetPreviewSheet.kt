package com.example.ui.screens

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColdnessComparison
import com.example.model.DailyWeatherRecord
import com.example.model.SkyCategory
import com.example.model.WeatherDashboardState
import com.example.widget.WeatherAppWidgetProvider
import com.example.widget.WidgetStateStore

@Composable
fun WidgetPreviewScreen(
  dashboard: WeatherDashboardState,
  onChangeDefaultCity: () -> Unit = {},
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  var showTomorrow by rememberSaveable { mutableStateOf(false) }

  var pinStatusMessage by remember { mutableStateOf<String?>(null) }
  var showManualGuideDialog by remember { mutableStateOf(false) }

  val openHomeLauncher = {
    val homeIntent =
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    runCatching { context.startActivity(homeIntent) }
      .onFailure {
        Toast.makeText(context, "请返回系统桌面添加“知冷知热”小组件", Toast.LENGTH_LONG).show()
      }
  }

  val activeRecord = if (showTomorrow) (dashboard.tomorrow ?: dashboard.today) else dashboard.today
  val activeComparison = if (showTomorrow) dashboard.tomorrowVsToday else dashboard.todayVsYesterday
  val activeTempText =
    if (showTomorrow) {
      val tm = dashboard.tomorrow ?: dashboard.today
      "${tm.tempLow}~${tm.tempHigh}°"
    } else {
      "${dashboard.today.displayTemp}°C"
    }

  Surface(
    modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("widget_preview_back_button")) {
          Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "4×2 桌面小组件",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        onClick = onChangeDefaultCity,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth().testTag("widget_default_city_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = null,
              tint = Color(0xFFD97706),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "当前展示默认城市：${dashboard.city.name}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "更换",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "更换默认城市",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "小组件始终同步默认城市天气，点击右下角「今日 / 明日」即可平滑切换预览与桌面卡片。",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(20.dp))

      DualWidgetPreviewCard(
        cityName = dashboard.city.name,
        isTomorrow = showTomorrow,
        record = activeRecord,
        comparison = activeComparison,
        tempText = activeTempText,
        onSelectToday = { showTomorrow = false },
        onSelectTomorrow = { showTomorrow = true },
        modifier = Modifier.fillMaxWidth().testTag("widget_dual_card_preview"),
      )

      Spacer(modifier = Modifier.height(26.dp))

      Button(
        onClick = {
          WidgetStateStore.saveAndUpdateWidgets(
            context = context,
            cityName = dashboard.city.name,
            today = dashboard.today,
            tomorrow = dashboard.tomorrow,
            todayVsYesterday = dashboard.todayVsYesterday,
            tomorrowVsToday = dashboard.tomorrowVsToday,
          )
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, WeatherAppWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
              val callbackIntent =
                Intent(context, WeatherAppWidgetProvider::class.java).apply {
                  action = WeatherAppWidgetProvider.ACTION_WIDGET_PINNED
                }
              val successCallback =
                PendingIntent.getBroadcast(
                  context,
                  101,
                  callbackIntent,
                  PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
              val accepted =
                runCatching { manager.requestPinAppWidget(provider, null, successCallback) }
                  .getOrDefault(false)
              if (accepted) {
                pinStatusMessage = "已向系统桌面发起添加请求，请在系统弹窗中确认；若桌面未弹出确认框，可点击下方按钮手动添加。"
                Toast.makeText(context, "请在系统弹窗中确认添加到桌面", Toast.LENGTH_SHORT).show()
              } else {
                pinStatusMessage = "当前桌面未接受自动固定请求，请按下方指引前往系统桌面添加。"
                showManualGuideDialog = true
              }
            } else {
              pinStatusMessage = "当前桌面不支持一键固定，请前往桌面通过「微件」手动添加。"
              showManualGuideDialog = true
            }
          } else {
            pinStatusMessage = "当前系统版本不支持一键固定，请前往桌面通过「微件」手动添加。"
            showManualGuideDialog = true
          }
        },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pin_widget_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Icon(imageVector = Icons.Rounded.AddToHomeScreen, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "添加到系统桌面 (4×2)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      if (pinStatusMessage != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = pinStatusMessage.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = { openHomeLauncher() },
              modifier = Modifier.fillMaxWidth().testTag("go_home_add_widget_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Home, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("前往系统桌面手动添加")
            }
          }
        }
      }
    }
  }

  if (showManualGuideDialog) {
    AlertDialog(
      onDismissRequest = { showManualGuideDialog = false },
      title = { Text("前往桌面添加 4×2 天气卡片", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "1. 点击「前往桌面」回到主屏幕\n2. 长按桌面空白处，选择「微件 / 小组件」\n3. 找到「知冷知热」并拖放到桌面即可使用"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showManualGuideDialog = false
            openHomeLauncher()
          }
        ) {
          Text("前往桌面")
        }
      },
      dismissButton = {
        TextButton(onClick = { showManualGuideDialog = false }) { Text("关闭") }
      },
    )
  }
}

@Composable
private fun DualWidgetPreviewCard(
  cityName: String,
  isTomorrow: Boolean,
  record: DailyWeatherRecord,
  comparison: ColdnessComparison,
  tempText: String,
  onSelectToday: () -> Unit,
  onSelectTomorrow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (targetStart, targetMid, targetEnd, targetGlow, targetPillText) =
    when (record.skyEnum) {
      SkyCategory.SUNNY ->
        WidgetThemeColors(
          start = Color(0xFF1B68F0),
          mid = Color(0xFF2678FF),
          end = Color(0xFF4794FF),
          glow = Color(0xFFFFD86B),
          activePillText = Color(0xFF1454CC),
        )
      SkyCategory.RAIN ->
        WidgetThemeColors(
          start = Color(0xFF0C213D),
          mid = Color(0xFF16365D),
          end = Color(0xFF234E7D),
          glow = Color(0xFF90E0EF),
          activePillText = Color(0xFF0E2B50),
        )
      SkyCategory.SNOW ->
        WidgetThemeColors(
          start = Color(0xFF0B4A6E),
          mid = Color(0xFF186F9A),
          end = Color(0xFF2C93C0),
          glow = Color(0xFFE0F2FE),
          activePillText = Color(0xFF0B567C),
        )
      SkyCategory.CLOUDY,
      SkyCategory.OVERCAST ->
        WidgetThemeColors(
          start = Color(0xFF3D4859),
          mid = Color(0xFF4E5C70),
          end = Color(0xFF64748B),
          glow = Color(0xFFE2E8F0),
          activePillText = Color(0xFF334155),
        )
    }

  val startColor by animateColorAsState(targetStart, tween(320), label = "widget_start")
  val midColor by animateColorAsState(targetMid, tween(320), label = "widget_mid")
  val endColor by animateColorAsState(targetEnd, tween(320), label = "widget_end")
  val glowColor by animateColorAsState(targetGlow, tween(320), label = "widget_glow")
  val activePillTextColor by
    animateColorAsState(targetPillText, tween(280), label = "widget_pill_text")

  val cardShape = RoundedCornerShape(28.dp)

  Box(
    modifier =
      modifier
        .height(158.dp)
        .shadow(elevation = 10.dp, shape = cardShape, ambientColor = startColor.copy(alpha = 0.35f), spotColor = startColor.copy(alpha = 0.45f))
        .clip(cardShape)
        .background(Brush.linearGradient(colors = listOf(startColor, midColor, endColor)))
        .border(
          width = 0.75.dp,
          color = Color.White.copy(alpha = 0.24f),
          shape = cardShape,
        ),
  ) {
    // Soft radial glow in top-right corner (replaces harsh large sun icon)
    Canvas(modifier = Modifier.matchParentSize()) {
      val center = Offset(x = size.width * 0.88f, y = size.height * 0.14f)
      val radius = size.width * 0.48f
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glowColor.copy(alpha = if (record.skyEnum == SkyCategory.SUNNY) 0.32f else 0.20f),
                glowColor.copy(alpha = 0.08f),
                Color.Transparent,
              ),
            center = center,
            radius = radius,
          ),
        radius = radius,
        center = center,
      )
    }

    Row(
      modifier =
        Modifier.fillMaxSize()
          .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Left: Core Weather Area (~42%), open & borderless
      AnimatedContent(
        targetState = WidgetDayPayload(
          dayLabel = if (isTomorrow) "明日" else "今日",
          record = record,
          comparison = comparison,
          tempText = tempText,
        ),
        transitionSpec = {
          fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
        },
        modifier = Modifier.weight(0.42f).fillMaxHeight(),
        label = "widget_left_content",
      ) { payload ->
        val hasPrecip =
          (payload.record.precipitationText.contains("雨") ||
            payload.record.precipitationText.contains("雪")) &&
            !payload.record.precipitationText.contains("无")
        Column(
          modifier = Modifier.fillMaxSize().padding(end = 10.dp),
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "$cityName · ${payload.dayLabel}",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.90f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = skyIcon(payload.record.skyEnum),
              contentDescription = payload.record.weatherText,
              tint =
                when (payload.record.skyEnum) {
                  SkyCategory.SUNNY -> Color(0xFFFFD43B)
                  SkyCategory.SNOW -> Color(0xFFE0F2FE)
                  SkyCategory.RAIN -> Color(0xFF90E0EF)
                  else -> Color.White.copy(alpha = 0.92f)
                },
              modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = payload.tempText,
              fontSize = if (payload.tempText.length >= 6) 24.sp else 36.sp,
              lineHeight = 40.sp,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "${payload.record.skyEnum.label} · ${payload.record.windDirection} ${payload.record.windLevel}级",
            fontSize = 11.5.sp,
            color = Color(0xFFDCEBFF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = payload.record.precipitationText,
            fontSize = 11.5.sp,
            color = if (hasPrecip) Color(0xFF9BE7FF) else Color.White.copy(alpha = 0.78f),
            fontWeight = if (hasPrecip) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Ultra-thin vertical translucent gradient divider
      Box(
        modifier =
          Modifier.width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.25f),
                    Color.Transparent,
                  )
              )
            ),
      )

      // Right: Perceived-Temperature Comparison Area (~58%)
      Column(
        modifier = Modifier.weight(0.58f).fillMaxHeight().padding(start = 14.dp, top = 4.dp),
      ) {
        AnimatedContent(
          targetState = comparison,
          transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
          },
          label = "widget_right_content",
        ) { comp ->
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = comp.posterTitle,
              fontSize = 25.sp,
              lineHeight = 30.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = comp.reasonSummary,
              fontSize = 13.sp,
              lineHeight = 18.sp,
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.weight(1f))

        // High-Contrast iOS / Material Segmented Pill Control
        WidgetSegmentedDayToggle(
          isTomorrow = isTomorrow,
          activeTextColor = activePillTextColor,
          onSelectToday = onSelectToday,
          onSelectTomorrow = onSelectTomorrow,
          modifier = Modifier.align(Alignment.End),
        )
      }
    }
  }
}

@Composable
private fun WidgetSegmentedDayToggle(
  isTomorrow: Boolean,
  activeTextColor: Color,
  onSelectToday: () -> Unit,
  onSelectTomorrow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val segmentWidth = 52.dp
  val segmentHeight = 28.dp
  val trackPadding = 3.dp
  val thumbOffset by
    animateDpAsState(
      targetValue = if (isTomorrow) segmentWidth else 0.dp,
      animationSpec =
        spring(
          dampingRatio = 0.78f,
          stiffness = Spring.StiffnessMediumLow,
        ),
      label = "widget_segmented_thumb",
    )

  val todayTextColor by
    animateColorAsState(
      targetValue = if (!isTomorrow) activeTextColor else Color.White.copy(alpha = 0.82f),
      animationSpec = tween(200),
      label = "widget_today_label_color",
    )
  val tomorrowTextColor by
    animateColorAsState(
      targetValue = if (isTomorrow) activeTextColor else Color.White.copy(alpha = 0.82f),
      animationSpec = tween(200),
      label = "widget_tomorrow_label_color",
    )

  Box(
    modifier = modifier.height(48.dp),
    contentAlignment = Alignment.BottomEnd,
  ) {
    // Visual sleek segmented pill track
    Box(
      modifier =
        Modifier.padding(bottom = 2.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(Color(0x5709193E)) // rgba(9, 25, 62, 0.34)
          .border(
            width = 0.75.dp,
            color = Color.White.copy(alpha = 0.24f),
            shape = RoundedCornerShape(999.dp),
          )
          .padding(trackPadding),
    ) {
      // Sliding solid white pill thumb with subtle shadow
      Box(
        modifier =
          Modifier.offset(x = thumbOffset)
            .size(width = segmentWidth, height = segmentHeight)
            .shadow(
              elevation = 3.dp,
              shape = RoundedCornerShape(999.dp),
              ambientColor = Color(0x4009193E),
              spotColor = Color(0x5509193E),
            )
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White),
      )

      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier.size(width = segmentWidth, height = segmentHeight),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "今日",
            fontSize = 12.sp,
            fontWeight = if (!isTomorrow) FontWeight.Bold else FontWeight.Medium,
            color = todayTextColor,
          )
        }
        Box(
          modifier = Modifier.size(width = segmentWidth, height = segmentHeight),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "明日",
            fontSize = 12.sp,
            fontWeight = if (isTomorrow) FontWeight.Bold else FontWeight.Medium,
            color = tomorrowTextColor,
          )
        }
      }
    }

    // Generous 48dp-tall hit targets overlaid cleanly on each half
    Row(modifier = Modifier.align(Alignment.BottomEnd)) {
      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .size(width = segmentWidth + trackPadding, height = 48.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onSelectToday,
            )
            .testTag("widget_toggle_today"),
      )
      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .size(width = segmentWidth + trackPadding, height = 48.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onSelectTomorrow,
            )
            .testTag("widget_toggle_tomorrow"),
      )
    }
  }
}

private data class WidgetDayPayload(
  val dayLabel: String,
  val record: DailyWeatherRecord,
  val comparison: ColdnessComparison,
  val tempText: String,
)

private data class WidgetThemeColors(
  val start: Color,
  val mid: Color,
  val end: Color,
  val glow: Color,
  val activePillText: Color,
)
