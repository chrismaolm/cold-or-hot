package com.example.ui.components.stage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Decoupled ambient micro-landscape weather stage (~60fps Jetpack Compose Canvas).
 * Receives [weatherType] (sunny | cloudy | rain_snow | windy | storm), randomly selects
 * one of the 4 curated scripts per weather category (20 total), rotates gently every 18-25s,
 * and cross-fades cleanly in 600ms whenever the weather or script changes.
 *
 * When hosted as a shared continuous layer across the 3 pager cards, [scrollProgress]
 * (0f..2f) pans the micro-landscape subtly in parallax so all 3 acts feel connected.
 */
@Composable
fun WeatherStageCanvas(
  weatherType: StageWeatherType,
  sessionSeed: Any = Unit,
  scrollProgress: Float = 0f,
  modifier: Modifier = Modifier,
) {
  var activeScript by remember {
    mutableStateOf(StageScript.scriptsFor(weatherType).random())
  }

  // Pick a fresh random script whenever weatherType or sessionSeed changes
  // (e.g. app launch, city switch, today/tomorrow toggle).
  LaunchedEffect(weatherType, sessionSeed) {
    val pool = StageScript.scriptsFor(weatherType)
    activeScript =
      if (pool.size > 1 && activeScript.weatherType == weatherType) {
        pool.filterNot { it == activeScript }.random()
      } else {
        pool.random()
      }
  }

  // Gently auto-rotate to the next random script every 18–25 seconds.
  LaunchedEffect(weatherType, activeScript) {
    delay(Random.nextLong(18_000L, 25_001L))
    val pool = StageScript.scriptsFor(weatherType)
    if (pool.size > 1) {
      activeScript = pool.filterNot { it == activeScript }.random()
    }
  }

  var timeSec by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    val startNanos = withFrameNanos { it }
    while (true) {
      withFrameNanos { nowNanos ->
        timeSec = (nowNanos - startNanos) / 1_000_000_000f
      }
    }
  }

  Box(
    modifier =
      modifier
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
          drawContent()
          // Soft horizontal feathering at left & right edges
          drawRect(
            brush =
              Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.07f to Color.Black,
                0.93f to Color.Black,
                1.0f to Color.Transparent,
              ),
            blendMode = BlendMode.DstIn,
          )
          // Soft vertical feathering at top & bottom edges into sky background
          drawRect(
            brush =
              Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.14f to Color.Black,
                0.88f to Color.Black,
                1.0f to Color.Transparent,
              ),
            blendMode = BlendMode.DstIn,
          )
        }
        .testTag("weather_stage_canvas"),
  ) {
    AnimatedContent(
      targetState = activeScript,
      transitionSpec = {
        fadeIn(animationSpec = tween(durationMillis = 600)) togetherWith
          fadeOut(animationSpec = tween(durationMillis = 600))
      },
      label = "weather_stage_script_crossfade",
    ) { script ->
      Canvas(modifier = Modifier.fillMaxSize()) {
        val horizonY = size.height * 0.80f
        // Subtle panoramic horizontal pan across the 3 connected cards (centered on card 1)
        val parallaxX = -(scrollProgress - 1f) * 24.dp.toPx()
        withTransform({
          translate(left = parallaxX)
        }) {
          when (script.weatherType) {
            StageWeatherType.SUNNY,
            StageWeatherType.CLOUDY -> drawSunnyOrCloudyScene(script, timeSec, horizonY)
            StageWeatherType.RAIN_SNOW,
            StageWeatherType.WINDY,
            StageWeatherType.STORM -> drawRainWindOrStormScene(script, timeSec, horizonY)
          }
        }
      }
    }
  }
}
