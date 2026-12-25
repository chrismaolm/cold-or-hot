package com.example.ui.components.stage

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.example.model.DailyWeatherRecord
import com.example.model.SkyCategory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class StageWeatherType(val id: String) {
  SUNNY("sunny"),
  CLOUDY("cloudy"),
  RAIN_SNOW("rain_snow"),
  WINDY("windy"),
  STORM("storm"),
}

enum class StageScript(val weatherType: StageWeatherType, val title: String) {
  SUNNY_PICNIC(StageWeatherType.SUNNY, "公园野餐与日光浴"),
  SUNNY_KITE(StageWeatherType.SUNNY, "放风筝与追蝴蝶"),
  SUNNY_BIKE(StageWeatherType.SUNNY, "骑行与小狗散步"),
  SUNNY_DANDELION(StageWeatherType.SUNNY, "蒲公英与阳光小雀"),

  CLOUDY_BENCH(StageWeatherType.CLOUDY, "长椅发呆与热咖啡"),
  CLOUDY_BALLOON(StageWeatherType.CLOUDY, "缓慢漂流的气球"),
  CLOUDY_CAT(StageWeatherType.CLOUDY, "屋檐下的打盹小猫"),
  CLOUDY_BOOK(StageWeatherType.CLOUDY, "云下读诗与轻叶"),

  RAIN_SNOW_SKATING(StageWeatherType.RAIN_SNOW, "冰面滑冰留痕"),
  RAIN_SNOW_UMBRELLA(StageWeatherType.RAIN_SNOW, "撑伞踩水坑"),
  RAIN_SNOW_SNOWMAN(StageWeatherType.RAIN_SNOW, "堆雪人小队"),
  RAIN_SNOW_BOAT(StageWeatherType.RAIN_SNOW, "雨中纸船与涟漪"),

  WINDY_HAT(StageWeatherType.WINDY, "迎风追帽子的旅人"),
  WINDY_LEAVES(StageWeatherType.WINDY, "落叶旋风舞"),
  WINDY_WINDMILL(StageWeatherType.WINDY, "风车与摇曳芒草"),
  WINDY_CLOTHESLINE(StageWeatherType.WINDY, "风中晾衣绳与飞鸟"),

  STORM_LIGHTNING(StageWeatherType.STORM, "闪电照亮屋檐"),
  STORM_RAIN(StageWeatherType.STORM, "乌云聚散与斜风急雨"),
  STORM_LANTERN(StageWeatherType.STORM, "抱膝躲雨的小动物"),
  STORM_LIGHTHOUSE(StageWeatherType.STORM, "雷雨灯塔与远帆");

  companion object {
    fun scriptsFor(type: StageWeatherType): List<StageScript> =
      entries.filter { it.weatherType == type }
  }
}

fun resolveStageWeatherType(record: DailyWeatherRecord): StageWeatherType {
  val text = record.weatherText
  val precip = record.precipitationText
  return when {
    text.contains("雷") || precip.contains("雷") || text.contains("暴雨") || text.contains("暴雪") ->
      StageWeatherType.STORM
    record.skyEnum == SkyCategory.RAIN ||
      record.skyEnum == SkyCategory.SNOW ||
      record.hasPrecipitation ||
      text.contains("雨") ||
      text.contains("雪") -> StageWeatherType.RAIN_SNOW
    record.windLevel >= 5 ||
      text.contains("大风") ||
      text.contains("阵风") ||
      text.contains("刮风") -> StageWeatherType.WINDY
    record.skyEnum == SkyCategory.CLOUDY || record.skyEnum == SkyCategory.OVERCAST ->
      StageWeatherType.CLOUDY
    else -> StageWeatherType.SUNNY
  }
}

/** Deterministic pseudo-random float in [0, 1) for allocation-free 60fps particles. */
internal fun hash01(seed: Int): Float {
  var n = seed * 374761393 + 668265263
  n = (n xor (n shr 13)) * 1274126177
  return ((n xor (n shr 16)) and 0x7fffffff) / 2147483647f
}

/** Draws the ultra-thin translucent horizon line and subtle surface sheen. */
internal fun DrawScope.drawStageHorizon(
  horizonY: Float,
  alphaScale: Float = 1f,
  icyTint: Boolean = false,
) {
  val baseColor = if (icyTint) Color(0xFFE0F7FF) else Color.White
  drawLine(
    brush =
      Brush.horizontalGradient(
        colors =
          listOf(
            Color.Transparent,
            baseColor.copy(alpha = 0.24f * alphaScale),
            baseColor.copy(alpha = 0.34f * alphaScale),
            baseColor.copy(alpha = 0.24f * alphaScale),
            Color.Transparent,
          )
      ),
    start = Offset(size.width * 0.04f, horizonY),
    end = Offset(size.width * 0.96f, horizonY),
    strokeWidth = 1.dp.toPx(),
  )
  // Soft ambient ground mist directly below the horizon
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(baseColor.copy(alpha = (if (icyTint) 0.09f else 0.055f) * alphaScale), Color.Transparent),
        startY = horizonY,
        endY = size.height,
      ),
    topLeft = Offset(0f, horizonY),
    size = Size(size.width, (size.height - horizonY).coerceAtLeast(0f)),
  )
}

/** Faint horizontal shadow and soft upside-down reflection beneath grounded actors. */
internal fun DrawScope.drawReflectionShadow(
  x: Float,
  horizonY: Float,
  width: Float,
  height: Float = 12f,
  alpha: Float = 0.14f,
) {
  drawOval(
    color = Color.White.copy(alpha = alpha * 0.72f),
    topLeft = Offset(x - width * 0.5f, horizonY - 1.5f),
    size = Size(width, 3.4f),
  )
  drawOval(
    brush =
      Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = alpha * 0.55f), Color.Transparent),
        startY = horizonY + 1f,
        endY = horizonY + height,
      ),
    topLeft = Offset(x - width * 0.42f, horizonY + 1f),
    size = Size(width * 0.84f, height),
  )
}

/**
 * Minimalist frosted-glass silhouette character (~30-38dp tall).
 * [stride] controls leg swing (-1..1), [lean] tilts torso forward/back (radians),
 * [scarfWave] animates a delicate trailing scarf, [hat] adds a brimmed cap,
 * [armRaise] raises front arm (e.g., holding kite/umbrella/hat).
 */
internal fun DrawScope.drawSilhouettePerson(
  footX: Float,
  footY: Float,
  scale: Float = 1f,
  facing: Float = 1f,
  stride: Float = 0f,
  lean: Float = 0f,
  alpha: Float = 0.82f,
  color: Color = Color.White,
  accentColor: Color = Color(0xFFFFE599),
  scarfWave: Float = 0f,
  showScarf: Boolean = false,
  hat: Boolean = false,
  armRaise: Float = 0f,
  holdArmBack: Boolean = false,
  reflectionOnly: Boolean = false,
) {
  val h = 34.dp.toPx() * scale
  val c = color.copy(alpha = if (reflectionOnly) alpha * 0.22f else alpha)
  val ac = accentColor.copy(alpha = if (reflectionOnly) alpha * 0.16f else (alpha * 0.88f).coerceAtMost(1f))

  withTransform({
    if (reflectionOnly) {
      scale(scaleX = 1f, scaleY = -0.38f, pivot = Offset(footX, footY))
    }
    scale(scaleX = facing, scaleY = 1f, pivot = Offset(footX, footY))
    rotate(degrees = (lean * 180f / PI).toFloat(), pivot = Offset(footX, footY - h * 0.36f))
  }) {
    val hipY = footY - h * 0.36f
    val shoulderY = footY - h * 0.67f
    val headCenter = Offset(footX, footY - h * 0.84f)
    val limbStroke = Stroke(width = 2.6.dp.toPx() * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Legs
    val legSwing = stride * h * 0.22f
    drawLine(c, Offset(footX - h * 0.04f, hipY), Offset(footX - legSwing, footY), limbStroke.width, StrokeCap.Round)
    drawLine(c, Offset(footX + h * 0.04f, hipY), Offset(footX + legSwing, footY), limbStroke.width, StrokeCap.Round)

    // Minimalist rounded coat / torso silhouette
    val torso =
      Path().apply {
        moveTo(footX - h * 0.11f, shoulderY)
        lineTo(footX + h * 0.11f, shoulderY)
        lineTo(footX + h * 0.16f, hipY + h * 0.08f)
        quadraticTo(footX, hipY + h * 0.13f, footX - h * 0.16f, hipY + h * 0.08f)
        close()
      }
    drawPath(torso, c)

    // Arms
    val frontArmX = footX + h * (0.20f + armRaise * 0.06f)
    val frontArmY = shoulderY + h * (0.20f - armRaise * 0.34f)
    drawLine(
      c,
      Offset(footX + h * 0.08f, shoulderY + h * 0.04f),
      Offset(frontArmX, frontArmY),
      (2.1.dp.toPx() * scale),
      StrokeCap.Round,
    )
    if (holdArmBack) {
      drawLine(
        c,
        Offset(footX - h * 0.08f, shoulderY + h * 0.05f),
        Offset(footX - h * 0.21f, shoulderY + h * 0.22f),
        (2.0.dp.toPx() * scale),
        StrokeCap.Round,
      )
    }

    // Scarf fluttering behind neck
    if (showScarf && !reflectionOnly) {
      val scarfPath =
        Path().apply {
          moveTo(footX - h * 0.05f, shoulderY + h * 0.01f)
          quadraticTo(
            footX - h * 0.26f,
            shoulderY + h * (0.04f + sin(scarfWave) * 0.08f),
            footX - h * 0.44f,
            shoulderY + h * (0.08f + cos(scarfWave * 1.15f) * 0.11f),
          )
        }
      drawPath(
        scarfPath,
        color = ac,
        style = Stroke(width = 3.2.dp.toPx() * scale, cap = StrokeCap.Round),
      )
      drawRoundRect(
        color = ac,
        topLeft = Offset(footX - h * 0.12f, shoulderY - h * 0.03f),
        size = Size(h * 0.24f, h * 0.09f),
        cornerRadius = CornerRadius(h * 0.04f, h * 0.04f),
      )
    }

    // Head
    drawCircle(color = c, radius = h * 0.125f, center = headCenter)

    // Minimalist brimmed hat
    if (hat && !reflectionOnly) {
      drawLine(
        color = c,
        start = Offset(headCenter.x - h * 0.20f, headCenter.y - h * 0.07f),
        end = Offset(headCenter.x + h * 0.20f, headCenter.y - h * 0.07f),
        strokeWidth = 2.1.dp.toPx() * scale,
        cap = StrokeCap.Round,
      )
      drawArc(
        color = c,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - h * 0.13f, headCenter.y - h * 0.21f),
        size = Size(h * 0.26f, h * 0.24f),
      )
    }
  }
}

/** Minimalist curled/resting cat silhouette with breathing rise. */
internal fun DrawScope.drawCatSilhouette(
  centerX: Float,
  baseY: Float,
  scale: Float = 1f,
  breath: Float = 0f,
  alpha: Float = 0.78f,
  color: Color = Color.White,
) {
  val s = 14.dp.toPx() * scale
  val c = color.copy(alpha = alpha)
  val rise = breath * s * 0.08f
  drawOval(
    color = c,
    topLeft = Offset(centerX - s * 0.75f, baseY - s * 0.62f - rise),
    size = Size(s * 1.45f, s * 0.64f + rise),
  )
  // Head
  val head = Offset(centerX + s * 0.50f, baseY - s * 0.64f - rise * 0.6f)
  drawCircle(c, radius = s * 0.30f, center = head)
  // Ears
  val earLeft =
    Path().apply {
      moveTo(head.x - s * 0.18f, head.y - s * 0.18f)
      lineTo(head.x - s * 0.06f, head.y - s * 0.44f)
      lineTo(head.x + s * 0.04f, head.y - s * 0.20f)
      close()
    }
  val earRight =
    Path().apply {
      moveTo(head.x + s * 0.04f, head.y - s * 0.20f)
      lineTo(head.x + s * 0.20f, head.y - s * 0.44f)
      lineTo(head.x + s * 0.24f, head.y - s * 0.12f)
      close()
    }
  drawPath(earLeft, c)
  drawPath(earRight, c)
  // Curled tail
  val tail =
    Path().apply {
      moveTo(centerX - s * 0.62f, baseY - s * 0.18f)
      quadraticTo(centerX - s * 1.05f, baseY - s * 0.55f, centerX - s * 0.78f, baseY - s * 0.85f)
    }
  drawPath(tail, c, style = Stroke(width = s * 0.15f, cap = StrokeCap.Round))
}

/** Draws a soft drifting flat-bottom cloud silhouette. */
internal fun DrawScope.drawMinimalCloud(
  centerX: Float,
  centerY: Float,
  scale: Float,
  alpha: Float,
  color: Color = Color.White,
) {
  val w = 64.dp.toPx() * scale
  val h = 20.dp.toPx() * scale
  val c = color.copy(alpha = alpha)
  drawRoundRect(
    color = c,
    topLeft = Offset(centerX - w * 0.5f, centerY),
    size = Size(w, h * 0.68f),
    cornerRadius = CornerRadius(h * 0.34f, h * 0.34f),
  )
  drawCircle(c, radius = h * 0.62f, center = Offset(centerX - w * 0.18f, centerY + h * 0.08f))
  drawCircle(c, radius = h * 0.78f, center = Offset(centerX + w * 0.06f, centerY - h * 0.12f))
  drawCircle(c, radius = h * 0.50f, center = Offset(centerX + w * 0.28f, centerY + h * 0.14f))
}

/** Draws a tiny four-point frost crystal / sparkle. */
internal fun DrawScope.drawSparkle(
  center: Offset,
  radius: Float,
  alpha: Float,
  color: Color = Color.White,
) {
  val c = color.copy(alpha = alpha)
  drawLine(c, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1.4f, StrokeCap.Round)
  drawLine(c, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1.4f, StrokeCap.Round)
  val d = radius * 0.55f
  drawLine(c, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), 1.0f, StrokeCap.Round)
  drawLine(c, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), 1.0f, StrokeCap.Round)
}
