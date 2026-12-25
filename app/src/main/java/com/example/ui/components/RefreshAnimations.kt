package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun PullRefreshHeaderCapsule(
  pullFraction: Float,
  isRefreshing: Boolean,
  isSlowRefresh: Boolean,
  showSuccessState: Boolean,
  modifier: Modifier = Modifier,
) {
  val clampedPull = pullFraction.coerceIn(0f, 1.35f)
  val isVisible = clampedPull > 0.04f || isRefreshing || showSuccessState

  val capsuleScale by
    animateFloatAsState(
      targetValue =
        when {
          showSuccessState || isRefreshing -> 1f
          clampedPull >= 1f -> 1.03f
          else -> (0.82f + 0.18f * clampedPull.coerceAtMost(1f))
        },
      animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
      label = "capsule_scale",
    )

  val capsuleAlpha by
    animateFloatAsState(
      targetValue =
        when {
          !isVisible -> 0f
          isRefreshing || showSuccessState -> 1f
          else -> (clampedPull * 1.35f).coerceIn(0f, 1f)
        },
      animationSpec = tween(durationMillis = 160),
      label = "capsule_alpha",
    )

  val containerColor by
    animateColorAsState(
      targetValue =
        when {
          showSuccessState -> Color(0xFF34D399).copy(alpha = 0.24f)
          isSlowRefresh -> Color.White.copy(alpha = 0.22f)
          clampedPull >= 1f -> Color.White.copy(alpha = 0.20f)
          else -> Color.White.copy(alpha = 0.14f)
        },
      animationSpec = tween(durationMillis = 260),
      label = "capsule_bg",
    )

  if (!isVisible && capsuleAlpha <= 0.01f) return

  Box(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = capsuleScale
          scaleY = capsuleScale
          alpha = capsuleAlpha
        }
        .clip(RoundedCornerShape(50))
        .background(containerColor)
        .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
        .padding(horizontal = 14.dp, vertical = 8.dp)
        .testTag("pull_refresh_capsule"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      when {
        showSuccessState -> {
          Box(
            modifier =
              Modifier.size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFF34D399).copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = "刷新完成",
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        isRefreshing -> {
          AtmosphericOrbitalSpinner(
            isSlow = isSlowRefresh,
            pullProgress = null,
            size = if (isSlowRefresh) 24.dp else 20.dp,
          )
        }
        else -> {
          AtmosphericOrbitalSpinner(
            isSlow = false,
            pullProgress = clampedPull,
            size = 20.dp,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      val statusLabel =
        when {
          showSuccessState -> "已更新最新天气"
          isRefreshing && isSlowRefresh -> "网络较慢，正在努力加载"
          isRefreshing -> "正在重新请求天气..."
          clampedPull >= 1f -> "松手刷新天气"
          else -> "下拉刷新"
        }

      AnimatedContent(
        targetState = statusLabel,
        transitionSpec = {
          (fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)))
            .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
        },
        label = "refresh_status_label",
      ) { label ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
          )
          if (isRefreshing && isSlowRefresh) {
            Spacer(modifier = Modifier.width(6.dp))
            SlowWaveDots()
          }
        }
      }
    }
  }
}

@Composable
fun AtmosphericOrbitalSpinner(
  isSlow: Boolean,
  pullProgress: Float?,
  size: Dp = 22.dp,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "orbital_spinner")

  val outerAngle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = if (isSlow) 1150 else 950, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "outer_angle",
    )

  val innerAngle by
    infiniteTransition.animateFloat(
      initialValue = 360f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1550, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "inner_angle",
    )

  val ripplePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "ripple_phase",
    )

  Canvas(modifier = modifier.size(size)) {
    val strokePx = (this.size.minDimension * 0.11f).coerceAtLeast(2.2f)
    val inset = strokePx * 1.4f
    val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
    val arcTopLeft = Offset(inset, inset)
    val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)

    if (pullProgress != null) {
      val clamped = pullProgress.coerceIn(0f, 1.3f)
      drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = arcSize.minDimension * 0.5f,
        center = c,
        style = Stroke(width = strokePx),
      )
      drawArc(
        color = if (clamped >= 1f) Color(0xFFFFF3B0) else Color.White,
        startAngle = -90f + clamped * 45f,
        sweepAngle = (clamped.coerceAtMost(1f) * 300f).coerceAtLeast(18f),
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      drawCircle(
        color = Color.White.copy(alpha = (0.35f + clamped * 0.55f).coerceAtMost(0.95f)),
        radius = strokePx * (0.7f + 0.5f * clamped.coerceAtMost(1f)),
        center = c,
      )
    } else {
      if (isSlow) {
        // Expanding slow-network atmospheric radar wave
        val maxR = this.size.minDimension * 0.62f
        val rippleR = this.size.minDimension * 0.20f + (maxR - this.size.minDimension * 0.20f) * ripplePhase
        drawCircle(
          color = Color(0xFFFFF3B0).copy(alpha = (1f - ripplePhase) * 0.45f),
          radius = rippleR,
          center = c,
          style = Stroke(width = strokePx * 0.85f),
        )
      }

      drawCircle(
        color = Color.White.copy(alpha = 0.16f),
        radius = arcSize.minDimension * 0.5f,
        center = c,
        style = Stroke(width = strokePx * 0.8f),
      )

      drawArc(
        brush =
          Brush.sweepGradient(
            colors =
              listOf(
                Color.White.copy(alpha = 0.15f),
                Color.White,
                Color(0xFFFFF0A6),
              ),
            center = c,
          ),
        startAngle = outerAngle,
        sweepAngle = if (isSlow) 230f else 255f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      if (isSlow) {
        val innerInset = inset + strokePx * 2.1f
        val innerSize =
          Size(
            (this.size.width - innerInset * 2f).coerceAtLeast(4f),
            (this.size.height - innerInset * 2f).coerceAtLeast(4f),
          )
        drawArc(
          color = Color(0xFFA5E8FF).copy(alpha = 0.90f),
          startAngle = innerAngle,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(innerInset, innerInset),
          size = innerSize,
          style = Stroke(width = strokePx * 0.82f, cap = StrokeCap.Round),
        )
      }

      val corePulse = 0.78f + 0.28f * sin(ripplePhase * 2.0 * PI).toFloat()
      drawCircle(
        color = if (isSlow) Color(0xFFFFF3B0) else Color.White,
        radius = strokePx * 0.9f * corePulse,
        center = c,
      )
    }
  }
}

@Composable
fun SlowWaveDots(
  dotColor: Color = Color.White,
  dotSize: Dp = 4.dp,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "slow_wave_dots")
  val phase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1200, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "dots_phase",
    )

  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(3.5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(3) { idx ->
      val wave = sin((phase * 2.0 * PI) - idx * 0.95).toFloat()
      val scale = 0.68f + 0.44f * ((wave + 1f) * 0.5f)
      val alpha = 0.42f + 0.58f * ((wave + 1f) * 0.5f)
      Box(
        modifier =
          Modifier.size(dotSize)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              this.alpha = alpha
              translationY = -wave * 2.5f
            }
            .clip(CircleShape)
            .background(dotColor),
      )
    }
  }
}

/**
 * Subtle atmospheric light-sweep shimmer + slow-network wave notice displayed when an API refresh
 * takes noticeably longer than normal.
 */
@Composable
fun SlowNetworkRefreshLayer(
  visible: Boolean,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(350)),
    exit = fadeOut(tween(280)),
    modifier = modifier.testTag("slow_network_animation"),
  ) {
    val transition = rememberInfiniteTransition(label = "slow_network_shimmer")
    val shimmerSweep by
      transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "shimmer_sweep",
      )

    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val bandCenter = Offset(w * shimmerSweep, h * shimmerSweep)
        val bandRadius = w.coerceAtLeast(h) * 0.65f
        drawRect(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.08f),
                  Color.White.copy(alpha = 0.025f),
                  Color.Transparent,
                ),
              center = bandCenter,
              radius = bandRadius,
            ),
        )
      }
    }
  }
}

/**
 * Full-screen atmospheric loading experience used when launching with no cached city data yet.
 */
@Composable
fun AtmosphericFullLoadingView(
  statusText: String,
  modifier: Modifier = Modifier,
) {
  var showSlowTip by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    delay(1300L)
    showSlowTip = true
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(Color(0xFF165CD6), Color(0xFF438EFF))))
        .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AtmosphericOrbitalSpinner(
      isSlow = true,
      pullProgress = null,
      size = 52.dp,
    )
    Spacer(modifier = Modifier.height(18.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = statusText,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
      Spacer(modifier = Modifier.width(8.dp))
      SlowWaveDots()
    }
    AnimatedVisibility(
      visible = showSlowTip,
      enter = fadeIn(tween(400)),
      exit = fadeOut(tween(200)),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "接口响应较慢，正在同步实况与温差对比...",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.72f),
        )
      }
    }
  }
}
