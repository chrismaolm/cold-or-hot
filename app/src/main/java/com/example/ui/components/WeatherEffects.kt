package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.SkyCategory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ParticleSeed(
  val xFraction: Float,
  val yFraction: Float,
  val speed: Float,
  val sizeScale: Float,
  val alpha: Float,
  val swayOffset: Float,
)

private data class CloudLayerSpec(
  val startXFraction: Float,
  val yFraction: Float,
  val scale: Float,
  val speed: Float,
  val topAlpha: Float,
  val parallaxFactor: Float,
)

@Composable
fun WeatherAtmosphereEffect(
  skyCategory: SkyCategory,
  scrollProgress: Float = 0f,
  compact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "weather_atmosphere")

  val continuousPhase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 22000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "weather_phase",
    )

  val sunRotation by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 48000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sun_rotation",
    )

  val pulse by
    transition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.10f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "weather_pulse",
    )

  val rainSeeds =
    remember(compact) {
      val count = if (compact) 18 else 32
      List(count) { i ->
        ParticleSeed(
          xFraction = ((i * 37 + 13) % 100) / 100f,
          yFraction = ((i * 53 + 7) % 100) / 100f,
          speed = 5f + (i % 4), // integer multiple for seamless wrap
          sizeScale = 0.7f + (i % 3) * 0.25f,
          alpha = 0.15f + (i % 4) * 0.05f,
          swayOffset = (i % 5) * 0.4f,
        )
      }
    }

  val snowSeeds =
    remember(compact) {
      val count = if (compact) 16 else 28
      List(count) { i ->
        ParticleSeed(
          xFraction = ((i * 41 + 19) % 100) / 100f,
          yFraction = ((i * 61 + 11) % 100) / 100f,
          speed = 1f + (i % 3).toFloat(),
          sizeScale = 0.65f + (i % 4) * 0.3f,
          alpha = 0.22f + (i % 4) * 0.08f,
          swayOffset = (i * 0.9f),
        )
      }
    }

  Crossfade(
    targetState = skyCategory,
    animationSpec = tween(durationMillis = 700),
    modifier = modifier.clipToBounds(),
    label = "sky_effect_crossfade",
  ) { category ->
    Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
      when (category) {
        SkyCategory.SUNNY ->
          drawSunnyEffect(
            phase = continuousPhase,
            rotation = sunRotation,
            pulse = pulse,
            scrollProgress = scrollProgress,
            compact = compact,
          )
        SkyCategory.CLOUDY ->
          drawCloudyEffect(
            phase = continuousPhase,
            pulse = pulse,
            scrollProgress = scrollProgress,
            compact = compact,
            overcast = false,
          )
        SkyCategory.OVERCAST ->
          drawCloudyEffect(
            phase = continuousPhase,
            pulse = pulse,
            scrollProgress = scrollProgress,
            compact = compact,
            overcast = true,
          )
        SkyCategory.RAIN ->
          drawRainEffect(
            phase = continuousPhase,
            seeds = rainSeeds,
            scrollProgress = scrollProgress,
            compact = compact,
          )
        SkyCategory.SNOW ->
          drawSnowEffect(
            phase = continuousPhase,
            seeds = snowSeeds,
            scrollProgress = scrollProgress,
            compact = compact,
          )
      }
    }
  }
}

private fun DrawScope.drawSunnyEffect(
  phase: Float,
  rotation: Float,
  pulse: Float,
  scrollProgress: Float,
  compact: Boolean,
) {
  val w = size.width
  val h = size.height
  val parallaxX = -scrollProgress * w * 0.16f
  val center =
    Offset(
      x = w * (if (compact) 0.84f else 0.82f) + parallaxX,
      y = h * (if (compact) 0.26f else 0.16f),
    )
  val baseRadius = if (compact) h * 0.20f else w * 0.15f

  // 1) Wide atmospheric golden corona bloom
  val atmosphereRadius = baseRadius * 4.2f * pulse
  drawCircle(
    brush =
      Brush.radialGradient(
        colors =
          listOf(
            Color(0xFFFFF2BD).copy(alpha = if (compact) 0.26f else 0.22f),
            Color(0xFFFFD36E).copy(alpha = 0.09f),
            Color(0xFFFFC14D).copy(alpha = 0.02f),
            Color.Transparent,
          ),
        center = center,
        radius = atmosphereRadius,
      ),
    radius = atmosphereRadius,
    center = center,
  )

  // 2) Feathered optical sunbeams (soft light wedges slowly rotating & breathing)
  val beamCount = if (compact) 6 else 8
  val beamLength = baseRadius * (if (compact) 3.4f else 4.5f)
  val beamHalfAngle = 0.13f
  for (i in 0 until beamCount) {
    val shimmer = 0.65f + 0.35f * sin((phase * 2.0 * PI + i * 1.1).toDouble()).toFloat()
    val angleDeg = rotation + i * (360f / beamCount)
    val aCenter = angleDeg * (PI / 180.0)
    val aLeft = aCenter - beamHalfAngle
    val aRight = aCenter + beamHalfAngle

    val p1 = Offset(center.x + cos(aLeft).toFloat() * beamLength, center.y + sin(aLeft).toFloat() * beamLength)
    val p2 = Offset(center.x + cos(aRight).toFloat() * beamLength, center.y + sin(aRight).toFloat() * beamLength)
    val beamPath =
      Path().apply {
        moveTo(center.x, center.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
      }
    drawPath(
      path = beamPath,
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              Color(0xFFFFF4C7).copy(alpha = (if (compact) 0.11f else 0.09f) * shimmer),
              Color(0xFFFFDC85).copy(alpha = 0.03f * shimmer),
              Color.Transparent,
            ),
          center = center,
          radius = beamLength,
        ),
    )
  }

  // 3) Smooth luminous solar disc (gradient core, zero harsh vector border)
  val discRadius = baseRadius * 1.18f
  drawCircle(
    brush =
      Brush.radialGradient(
        colors =
          listOf(
            Color(0xFFFFFDF2).copy(alpha = if (compact) 0.44f else 0.38f),
            Color(0xFFFFE082).copy(alpha = if (compact) 0.28f else 0.24f),
            Color(0xFFFFCA58).copy(alpha = 0.08f),
            Color.Transparent,
          ),
        center = center,
        radius = discRadius,
      ),
    radius = discRadius,
    center = center,
  )

  // Subtle inner solar ring shimmer
  drawCircle(
    color = Color(0xFFFFF8DC).copy(alpha = 0.12f * (2.0f - pulse).coerceIn(0.6f, 1.2f)),
    radius = baseRadius * 0.85f * pulse,
    center = center,
    style = Stroke(width = if (compact) 1.6f else 2.6f),
  )

  // 4) Delicate diagonal optical lens flare bokeh along sunlight axis
  val flareSteps =
    if (compact) listOf(0.24f to 0.07f, 0.42f to 0.05f)
    else listOf(0.22f to 0.09f, 0.38f to 0.05f, 0.56f to 0.11f)
  flareSteps.forEachIndexed { idx, (distFrac, sizeFrac) ->
    val drift = sin((phase * 2.0 * PI + idx * 1.4).toDouble()).toFloat() * (if (compact) 4f else 10f)
    val fx = center.x - w * distFrac * 0.72f + drift + parallaxX * 0.35f
    val fy = center.y + h * distFrac * 0.58f + drift * 0.5f
    val fr = (if (compact) h else w) * sizeFrac * (0.95f + (pulse - 1f) * 0.4f)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              Color(0xFFFFF6D6).copy(alpha = 0.08f),
              Color(0xFFFFE599).copy(alpha = 0.03f),
              Color.Transparent,
            ),
          center = Offset(fx, fy),
          radius = fr,
        ),
      radius = fr,
      center = Offset(fx, fy),
    )
  }
}

private fun DrawScope.drawCloudyEffect(
  phase: Float,
  pulse: Float,
  scrollProgress: Float,
  compact: Boolean,
  overcast: Boolean,
) {
  val w = size.width
  val h = size.height
  val parallax1 = -scrollProgress * w * 0.15f
  val parallax2 = -scrollProgress * w * 0.08f

  // Soft diffused sunlight / sky shimmer peeking behind upper clouds
  drawCircle(
    brush =
      Brush.radialGradient(
        colors =
          listOf(
            (if (overcast) Color(0xFFE2E8F0) else Color(0xFFFFF3CC))
              .copy(alpha = (if (overcast) 0.10f else 0.18f) * pulse),
            Color.White.copy(alpha = 0.04f),
            Color.Transparent,
          ),
        center = Offset(w * 0.76f + parallax2, h * 0.19f),
        radius = w * (if (compact) 0.55f else 0.68f),
      ),
    radius = w * (if (compact) 0.55f else 0.68f),
    center = Offset(w * 0.76f + parallax2, h * 0.19f),
  )

  // Subtle horizontal atmospheric horizon mist band
  drawRect(
    brush =
      Brush.verticalGradient(
        colors =
          listOf(
            Color.Transparent,
            Color.White.copy(alpha = if (overcast) 0.05f else 0.06f),
            Color.Transparent,
          ),
        startY = h * 0.12f,
        endY = h * 0.52f,
      ),
  )

  // Multi-layered soft organic cloud banks drifting seamlessly across the sky
  val layers =
    if (compact) {
      listOf(
        CloudLayerSpec(0.18f, 0.25f, 1.05f, 1f, if (overcast) 0.16f else 0.20f, 0.08f),
        CloudLayerSpec(0.68f, 0.42f, 1.25f, 2f, if (overcast) 0.12f else 0.16f, 0.14f),
      )
    } else {
      listOf(
        CloudLayerSpec(0.12f, 0.15f, 1.25f, 1f, if (overcast) 0.13f else 0.17f, 0.07f),
        CloudLayerSpec(0.58f, 0.24f, 1.48f, 2f, if (overcast) 0.16f else 0.22f, 0.12f),
        CloudLayerSpec(0.32f, 0.74f, 1.35f, 1f, if (overcast) 0.10f else 0.13f, 0.16f),
        CloudLayerSpec(0.84f, 0.34f, 0.92f, 2f, if (overcast) 0.11f else 0.15f, 0.19f),
      )
    }

  layers.forEachIndexed { idx, spec ->
    val span = w * 1.85f
    val xCenter =
      ((spec.startXFraction * span + phase * spec.speed * span) % span) -
        w * 0.42f -
        scrollProgress * w * spec.parallaxFactor
    val gentleFloat = sin((phase * 2.0 * PI * spec.speed + idx * 1.3).toDouble()).toFloat() *
      (if (compact) 2.5f else 7f)
    val yCenter = h * spec.yFraction + gentleFloat
    val cw = (if (compact) w * 0.36f else w * 0.54f) * spec.scale
    val ch = cw * 0.38f

    drawSoftCloud(
      center = Offset(xCenter, yCenter),
      width = cw,
      height = ch,
      topAlpha = spec.topAlpha,
      tint = if (overcast) Color(0xFFE8EEF5) else Color.White,
    )
  }
}

/**
 * Draws a sculpted, soft-feathered cloud using a smooth bezier silhouette with a vertical
 * mist gradient + volumetric radial puffs, eliminating clunky overlapping circle seams.
 */
private fun DrawScope.drawSoftCloud(
  center: Offset,
  width: Float,
  height: Float,
  topAlpha: Float,
  tint: Color = Color.White,
) {
  val left = center.x - width * 0.5f
  val right = center.x + width * 0.5f
  val bottom = center.y + height * 0.36f
  val top = center.y - height * 0.64f

  val contour =
    Path().apply {
      moveTo(left + width * 0.14f, bottom)
      // Left rounded flank
      cubicTo(
        left - width * 0.04f,
        bottom,
        left - width * 0.02f,
        center.y - height * 0.14f,
        left + width * 0.18f,
        center.y - height * 0.18f,
      )
      // Main tall dome puff
      cubicTo(
        left + width * 0.22f,
        top - height * 0.06f,
        left + width * 0.54f,
        top - height * 0.08f,
        left + width * 0.62f,
        center.y - height * 0.24f,
      )
      // Secondary right puff
      cubicTo(
        left + width * 0.78f,
        center.y - height * 0.38f,
        right + width * 0.02f,
        center.y - height * 0.16f,
        right - width * 0.08f,
        bottom - height * 0.04f,
      )
      // Smooth misty base
      cubicTo(
        right - width * 0.12f,
        bottom + height * 0.04f,
        left + width * 0.22f,
        bottom + height * 0.04f,
        left + width * 0.14f,
        bottom,
      )
      close()
    }

  drawPath(
    path = contour,
    brush =
      Brush.verticalGradient(
        colors =
          listOf(
            tint.copy(alpha = topAlpha),
            tint.copy(alpha = topAlpha * 0.52f),
            tint.copy(alpha = 0.01f),
          ),
        startY = top,
        endY = bottom + height * 0.06f,
      ),
  )

  // Soft volumetric radial highlights inside cloud domes for depth
  val puffs =
    listOf(
      Triple(center.x - width * 0.14f, center.y - height * 0.06f, width * 0.24f),
      Triple(center.x + width * 0.04f, center.y - height * 0.20f, width * 0.28f),
      Triple(center.x + width * 0.22f, center.y - height * 0.04f, width * 0.22f),
    )
  puffs.forEach { (px, py, pr) ->
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              tint.copy(alpha = topAlpha * 0.45f),
              tint.copy(alpha = topAlpha * 0.12f),
              Color.Transparent,
            ),
          center = Offset(px, py),
          radius = pr,
        ),
      radius = pr,
      center = Offset(px, py),
    )
  }
}

private fun DrawScope.drawRainEffect(
  phase: Float,
  seeds: List<ParticleSeed>,
  scrollProgress: Float,
  compact: Boolean,
) {
  val w = size.width
  val h = size.height
  val parallax = -scrollProgress * w * 0.12f

  // Soft dark-mist rain cloud canopy drifting gently
  val cloudX = w * 0.72f + sin(phase * 2.0 * PI).toFloat() * w * 0.06f + parallax
  val cloudY = h * (if (compact) 0.24f else 0.15f)
  val cw = if (compact) w * 0.38f else w * 0.56f
  drawSoftCloud(
    center = Offset(cloudX, cloudY),
    width = cw,
    height = cw * 0.36f,
    topAlpha = 0.14f,
    tint = Color(0xFFDCE9F7),
  )

  // Continuous falling diagonal rain streaks
  val streakLen = if (compact) 22f else 44f
  val slantX = if (compact) -6f else -11f
  seeds.forEach { s ->
    val progressY = (s.yFraction + phase * s.speed) % 1f
    val x = s.xFraction * w + progressY * slantX * 1.4f + parallax * 0.3f
    val y = -streakLen + progressY * (h + streakLen * 2f)
    drawLine(
      color = Color(0xFFA5E8FF).copy(alpha = s.alpha),
      start = Offset(x, y),
      end = Offset(x + slantX * s.sizeScale, y + streakLen * s.sizeScale),
      strokeWidth = if (compact) 2.2f else 2.8f,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawSnowEffect(
  phase: Float,
  seeds: List<ParticleSeed>,
  scrollProgress: Float,
  compact: Boolean,
) {
  val w = size.width
  val h = size.height
  val parallax = -scrollProgress * w * 0.10f

  // Soft icy glow
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0xFFD9F3FF).copy(alpha = 0.16f), Color.Transparent),
        center = Offset(w * 0.78f + parallax, h * 0.22f),
        radius = w * 0.55f,
      ),
    radius = w * 0.55f,
    center = Offset(w * 0.78f + parallax, h * 0.22f),
  )

  val swayAmp = if (compact) 8f else 18f
  seeds.forEachIndexed { idx, s ->
    val progressY = (s.yFraction + phase * s.speed) % 1f
    val sway = sin(progressY * 2.0 * PI + s.swayOffset).toFloat() * swayAmp
    val x = s.xFraction * w + sway + parallax * 0.25f
    val y = -12f + progressY * (h + 24f)
    val radius = (if (compact) 2.6f else 4.6f) * s.sizeScale

    drawCircle(
      color = Color.White.copy(alpha = s.alpha),
      radius = radius,
      center = Offset(x, y),
    )

    // Draw delicate 6-spoke crystal on larger flakes
    if (idx % 4 == 0) {
      val cr = radius * 1.85f
      val crystalColor = Color.White.copy(alpha = s.alpha * 0.85f)
      val stroke = if (compact) 1.4f else 2.0f
      drawLine(crystalColor, Offset(x, y - cr), Offset(x, y + cr), stroke, StrokeCap.Round)
      drawLine(
        crystalColor,
        Offset(x - cr * 0.86f, y - cr * 0.5f),
        Offset(x + cr * 0.86f, y + cr * 0.5f),
        stroke,
        StrokeCap.Round,
      )
      drawLine(
        crystalColor,
        Offset(x + cr * 0.86f, y - cr * 0.5f),
        Offset(x - cr * 0.86f, y + cr * 0.5f),
        stroke,
        StrokeCap.Round,
      )
    }
  }
}
