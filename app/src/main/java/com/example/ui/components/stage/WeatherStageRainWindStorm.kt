package com.example.ui.components.stage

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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

internal fun DrawScope.drawRainWindOrStormScene(
  script: StageScript,
  timeSec: Float,
  horizonY: Float,
) {
  when (script) {
    StageScript.RAIN_SNOW_SKATING -> drawIceSkating(timeSec, horizonY)
    StageScript.RAIN_SNOW_UMBRELLA -> drawUmbrellaPuddles(timeSec, horizonY)
    StageScript.RAIN_SNOW_SNOWMAN -> drawSnowmanBuddies(timeSec, horizonY)
    StageScript.RAIN_SNOW_BOAT -> drawRainPaperBoat(timeSec, horizonY)
    StageScript.WINDY_HAT -> drawWindyHat(timeSec, horizonY)
    StageScript.WINDY_LEAVES -> drawWindyLeaves(timeSec, horizonY)
    StageScript.WINDY_WINDMILL -> drawWindyWindmill(timeSec, horizonY)
    StageScript.WINDY_CLOTHESLINE -> drawWindyClothesline(timeSec, horizonY)
    StageScript.STORM_LIGHTNING -> drawStormLightning(timeSec, horizonY)
    StageScript.STORM_RAIN -> drawStormRain(timeSec, horizonY)
    StageScript.STORM_LANTERN -> drawStormLantern(timeSec, horizonY)
    StageScript.STORM_LIGHTHOUSE -> drawStormLighthouse(timeSec, horizonY)
    else -> Unit
  }
}

/** Rain/Snow A: Classic AI Studio frosted ice-skating rink with fading white arc trails & drifting snow. */
private fun DrawScope.drawIceSkating(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 1f, icyTint = true)

  val rinkCx = size.width * 0.50f
  val rinkCy = horizonY + 12.dp.toPx()
  val rinkRx = size.width * 0.34f
  val rinkRy = 10.dp.toPx()

  // Delicate ambient snow particles
  for (i in 0 until 26) {
    val speed = 10f + hash01(i * 7) * 14f
    val sx = (hash01(i * 17 + 3) * size.width + sin(timeSec * 0.9f + i * 1.3f) * 14.dp.toPx() + size.width) % size.width
    val sy = (hash01(i * 29 + 1) * size.height + timeSec * speed.dp.toPx()) % size.height
    drawCircle(
      color = Color.White.copy(alpha = 0.25f + hash01(i * 5) * 0.35f),
      radius = (1.1f + hash01(i * 13) * 1.8f).dp.toPx() * 0.65f,
      center = Offset(sx, sy),
    )
  }

  // 3 skaters gliding gracefully in figure-8 / elliptical orbits leaving fading skate arcs
  val skaterColors = listOf(Color(0xFFFFD166), Color(0xFF90E0EF), Color(0xFFFFB5A7))
  val skaterSpeeds = listOf(0.55f, -0.44f, 0.38f)
  val skaterPhases = listOf(0f, 2.2f, 4.1f)
  val skaterRadii = listOf(1.0f, 0.72f, 0.52f)

  for (s in 0 until 3) {
    val spd = skaterSpeeds[s]
    val phase = skaterPhases[s]
    val rScale = skaterRadii[s]

    // Fading white skate trace behind each skater
    val trailPath = Path()
    val trailSteps = 22
    for (step in 0..trailSteps) {
      val dt = step * 0.09f
      val t = (timeSec - dt) * spd + phase
      val tx = rinkCx + sin(t) * rinkRx * rScale
      val ty = rinkCy + sin(t * 2f) * rinkRy * 0.65f * (if (s == 0) 1f else 0.75f)
      if (step == 0) trailPath.moveTo(tx, ty) else trailPath.lineTo(tx, ty)
    }
    drawPath(
      path = trailPath,
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.White.copy(alpha = 0.06f), Color(0xFFE0F7FF).copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))
        ),
      style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }

  // Render skaters sorted by depth (footY) for clean overlap
  val skaters =
    (0 until 3).map { s ->
      val t = timeSec * skaterSpeeds[s] + skaterPhases[s]
      val x = rinkCx + sin(t) * rinkRx * skaterRadii[s]
      val y = rinkCy + sin(t * 2f) * rinkRy * 0.65f * (if (s == 0) 1f else 0.75f)
      val vx = cos(t) * skaterSpeeds[s]
      Triple(s, Offset(x, y), if (vx >= 0f) 1f else -1f)
    }.sortedBy { it.second.y }

  for ((s, pos, facing) in skaters) {
    val depthScale = 0.80f + ((pos.y - (rinkCy - rinkRy)) / (rinkRy * 2f)).coerceIn(0f, 1f) * 0.22f
    drawReflectionShadow(pos.x, pos.y, width = 18.dp.toPx() * depthScale, height = 10.dp.toPx(), alpha = 0.16f)
    drawSilhouettePerson(
      footX = pos.x,
      footY = pos.y,
      scale = depthScale,
      facing = facing,
      stride = sin(timeSec * 2.8f + s * 1.9f) * 0.52f,
      lean = 0.16f,
      showScarf = true,
      scarfWave = timeSec * 5.2f + s,
      accentColor = skaterColors[s],
    )
    drawSilhouettePerson(
      footX = pos.x,
      footY = pos.y,
      scale = depthScale,
      facing = facing,
      stride = sin(timeSec * 2.8f + s * 1.9f) * 0.52f,
      lean = 0.16f,
      reflectionOnly = true,
    )
  }
}

/** Rain/Snow B: Walking with a translucent umbrella while rain creates soft expanding puddle ripples. */
private fun DrawScope.drawUmbrellaPuddles(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.92f)

  // Soft falling rain streaks
  for (i in 0 until 28) {
    val spd = 160f + hash01(i * 11) * 70f
    val rx = (hash01(i * 19 + 7) * size.width - timeSec * 18.dp.toPx() + size.width * 20f) % size.width
    val ry = (hash01(i * 31) * horizonY + timeSec * spd.dp.toPx()) % horizonY
    val len = (10f + hash01(i * 7) * 9f).dp.toPx()
    drawLine(
      color = Color.White.copy(alpha = 0.16f + hash01(i) * 0.14f),
      start = Offset(rx, ry),
      end = Offset(rx - len * 0.18f, (ry + len).coerceAtMost(horizonY)),
      strokeWidth = 1.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }

  // Expanding white puddle ripples along horizon
  for (p in 0 until 5) {
    val phase = (timeSec * (0.72f + p * 0.09f) + hash01(p * 23)) % 1f
    val px = size.width * (0.14f + p * 0.18f)
    val rx = (4f + phase * 18f).dp.toPx()
    val ry = (1.5f + phase * 4.5f).dp.toPx()
    drawOval(
      color = Color.White.copy(alpha = (1f - phase) * 0.34f),
      topLeft = Offset(px - rx, horizonY + 1.dp.toPx() - ry * 0.5f),
      size = Size(rx * 2f, ry),
      style = Stroke(width = 1.dp.toPx()),
    )
  }

  val span = size.width + 80.dp.toPx()
  val walkerX = ((timeSec * 22.dp.toPx()) % span) - 40.dp.toPx()
  val stride = sin(timeSec * 4.2f) * 0.65f
  val bob = absSin(timeSec * 4.2f) * 1.2.dp.toPx()

  drawReflectionShadow(walkerX, horizonY, width = 28.dp.toPx(), height = 14.dp.toPx(), alpha = 0.15f)
  drawSilhouettePerson(
    footX = walkerX,
    footY = horizonY - bob,
    scale = 1.0f,
    facing = 1f,
    stride = stride,
    armRaise = 0.72f,
    showScarf = true,
    scarfWave = timeSec * 3.6f,
    accentColor = Color(0xFF90E0EF),
  )
  drawSilhouettePerson(footX = walkerX, footY = horizonY, scale = 1f, facing = 1f, stride = stride, reflectionOnly = true)

  // Translucent dome umbrella
  val handleBottom = Offset(walkerX + 8.dp.toPx(), horizonY - 27.dp.toPx() - bob)
  val canopyCenter = Offset(walkerX + 6.dp.toPx(), horizonY - 40.dp.toPx() - bob)
  drawLine(Color.White.copy(alpha = 0.65f), handleBottom, Offset(canopyCenter.x, canopyCenter.y - 12.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
  drawArc(
    color = Color.White.copy(alpha = 0.34f),
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = true,
    topLeft = Offset(canopyCenter.x - 19.dp.toPx(), canopyCenter.y - 13.dp.toPx()),
    size = Size(38.dp.toPx(), 24.dp.toPx()),
  )
  drawArc(
    color = Color.White.copy(alpha = 0.78f),
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = false,
    topLeft = Offset(canopyCenter.x - 19.dp.toPx(), canopyCenter.y - 13.dp.toPx()),
    size = Size(38.dp.toPx(), 24.dp.toPx()),
    style = Stroke(width = 1.4.dp.toPx()),
  )
}

/** Rain/Snow C: Two scarfed buddies building/greeting a snowman with twinkling frost sparkles. */
private fun DrawScope.drawSnowmanBuddies(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 1f, icyTint = true)

  val cx = size.width * 0.50f
  // Drifting gentle snow
  for (i in 0 until 20) {
    val sx = (hash01(i * 13 + 9) * size.width + sin(timeSec * 0.7f + i) * 12.dp.toPx() + size.width) % size.width
    val sy = (hash01(i * 23) * size.height + timeSec * (8f + hash01(i) * 8f).dp.toPx()) % size.height
    drawCircle(Color.White.copy(alpha = 0.32f), radius = (1.2f + hash01(i * 3) * 1.4f).dp.toPx() * 0.6f, center = Offset(sx, sy))
  }

  // Twinkling frost crystal sparkles in corners
  for (k in 0 until 5) {
    val kx = size.width * (0.14f + k * 0.18f)
    val ky = horizonY * (0.28f + hash01(k * 7) * 0.40f)
    val twinkle = 0.25f + 0.75f * ((sin(timeSec * 2.2f + k * 1.9f) + 1f) * 0.5f)
    drawSparkle(Offset(kx, ky), radius = (4f + (k % 2) * 2.5f).dp.toPx(), alpha = 0.38f * twinkle)
  }

  // Cute snowman in the center
  val snowColor = Color.White.copy(alpha = 0.88f)
  drawCircle(snowColor, radius = 11.dp.toPx(), center = Offset(cx, horizonY - 10.dp.toPx()))
  drawCircle(snowColor, radius = 7.2.dp.toPx(), center = Offset(cx, horizonY - 25.dp.toPx()))
  // Tiny carrot nose & scarf
  drawLine(Color(0xFFFFB703).copy(alpha = 0.88f), Offset(cx + 5.dp.toPx(), horizonY - 26.dp.toPx()), Offset(cx + 11.dp.toPx(), horizonY - 25.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
  drawLine(Color(0xFF90E0EF).copy(alpha = 0.85f), Offset(cx - 5.dp.toPx(), horizonY - 19.dp.toPx()), Offset(cx + 5.dp.toPx(), horizonY - 19.dp.toPx()), 2.6.dp.toPx(), StrokeCap.Round)

  // Left buddy rolling/greeting
  val waveL = (sin(timeSec * 2.6f) + 1f) * 0.5f
  drawSilhouettePerson(
    footX = cx - 32.dp.toPx(),
    footY = horizonY,
    scale = 0.96f,
    facing = 1f,
    armRaise = 0.55f + waveL * 0.4f,
    showScarf = true,
    scarfWave = timeSec * 3.1f,
    accentColor = Color(0xFFFFB5A7),
  )
  // Right buddy waving back
  val waveR = (cos(timeSec * 2.6f) + 1f) * 0.5f
  drawSilhouettePerson(
    footX = cx + 34.dp.toPx(),
    footY = horizonY,
    scale = 0.92f,
    facing = -1f,
    armRaise = 0.50f + waveR * 0.42f,
    showScarf = true,
    scarfWave = timeSec * 2.8f + 1f,
    accentColor = Color(0xFFFFE599),
  )
  drawReflectionShadow(cx, horizonY, width = 94.dp.toPx(), height = 14.dp.toPx(), alpha = 0.14f)
}

/** Windy A: Gust streaks across sky, traveler holding hat while chasing windblown scarf. */
private fun DrawScope.drawWindyHat(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.90f)

  // Fine white horizontal wind streaks
  for (i in 0 until 8) {
    val span = size.width + 160.dp.toPx()
    val spd = (110f + hash01(i * 11) * 90f).dp.toPx()
    val wx = ((timeSec * spd + hash01(i * 19) * span) % span) - 80.dp.toPx()
    val wy = horizonY * (0.18f + hash01(i * 7) * 0.68f)
    val len = (36f + hash01(i * 3) * 44f).dp.toPx()
    drawLine(
      brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.30f), Color.Transparent), startX = wx, endX = wx + len),
      start = Offset(wx, wy),
      end = Offset(wx + len, wy + sin(timeSec * 3f + i) * 3.dp.toPx()),
      strokeWidth = 1.2.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }

  val runnerX = size.width * (0.36f + sin(timeSec * 0.7f) * 0.08f)
  val stride = sin(timeSec * 7.5f)
  val bob = absSin(timeSec * 7.5f) * 1.4.dp.toPx()

  // Fluttering loose scarf/hat ribbon blowing ahead
  val ribbonX = runnerX + 48.dp.toPx() + sin(timeSec * 2.1f) * 10.dp.toPx()
  val ribbonY = horizonY - 34.dp.toPx() + cos(timeSec * 3.4f) * 6.dp.toPx()
  val ribbonPath =
    Path().apply {
      moveTo(ribbonX - 16.dp.toPx(), ribbonY + sin(timeSec * 9f) * 4.dp.toPx())
      quadraticTo(ribbonX, ribbonY - 6.dp.toPx(), ribbonX + 18.dp.toPx(), ribbonY + cos(timeSec * 8f) * 5.dp.toPx())
    }
  drawPath(ribbonPath, Color(0xFFFFE599).copy(alpha = 0.78f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

  drawReflectionShadow(runnerX, horizonY, width = 22.dp.toPx(), height = 13.dp.toPx(), alpha = 0.15f)
  drawSilhouettePerson(
    footX = runnerX,
    footY = horizonY - bob,
    scale = 1.0f,
    facing = 1f,
    stride = stride,
    lean = 0.24f,
    hat = true,
    armRaise = 0.88f,
    holdArmBack = true,
  )
  drawSilhouettePerson(footX = runnerX, footY = horizonY, scale = 1f, facing = 1f, stride = stride, lean = 0.24f, reflectionOnly = true)
}

/** Windy B: Swirling vortex of translucent autumn leaves crossing while traveler leans into the wind. */
private fun DrawScope.drawWindyLeaves(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.90f)

  // Swirling translucent leaves crossing left -> right
  for (i in 0 until 18) {
    val span = size.width + 60.dp.toPx()
    val lx = ((timeSec * (58f + hash01(i * 5) * 42f).dp.toPx() + hash01(i * 17) * span) % span) - 30.dp.toPx()
    val baseLy = horizonY * (0.28f + hash01(i * 13) * 0.56f)
    val ly = (baseLy + sin(timeSec * 3.8f + i * 1.4f) * 18.dp.toPx()).coerceAtMost(horizonY - 3.dp.toPx())
    withTransform({
      rotate(degrees = (timeSec * (110f + i * 15f)) % 360f, pivot = Offset(lx, ly))
    }) {
      drawOval(
        color = if (i % 3 == 0) Color(0xFFFFD6A5).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.42f),
        topLeft = Offset(lx - 4.dp.toPx(), ly - 2.dp.toPx()),
        size = Size(8.dp.toPx(), 3.8.dp.toPx()),
      )
    }
  }

  val walkerX = size.width * 0.46f + sin(timeSec * 0.45f) * 14.dp.toPx()
  val stride = sin(timeSec * 4.5f) * 0.65f
  drawReflectionShadow(walkerX, horizonY, width = 20.dp.toPx(), height = 12.dp.toPx(), alpha = 0.14f)
  drawSilhouettePerson(
    footX = walkerX,
    footY = horizonY,
    scale = 0.98f,
    facing = 1f,
    stride = stride,
    lean = 0.30f,
    showScarf = true,
    scarfWave = timeSec * 10f,
    accentColor = Color(0xFFFFD6A5),
  )
  drawSilhouettePerson(footX = walkerX, footY = horizonY, scale = 0.98f, facing = 1f, stride = stride, lean = 0.30f, reflectionOnly = true)
}

/** Windy C: Spinning horizon windmill reacting to gusts beside deeply swaying pampas grass. */
private fun DrawScope.drawWindyWindmill(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.90f)

  val gust = 0.65f + 0.35f * sin(timeSec * 1.3f)
  val millX = size.width * 0.38f
  val hub = Offset(millX, horizonY - 58.dp.toPx())
  // Windmill tower
  val tower =
    Path().apply {
      moveTo(millX - 10.dp.toPx(), horizonY)
      lineTo(millX - 3.dp.toPx(), hub.y)
      lineTo(millX + 3.dp.toPx(), hub.y)
      lineTo(millX + 10.dp.toPx(), horizonY)
      close()
    }
  drawPath(tower, Color.White.copy(alpha = 0.48f))

  // Spinning 4 blades
  val angleDeg = (timeSec * 82f + sin(timeSec * 1.3f) * 28f) % 360f
  withTransform({
    rotate(degrees = angleDeg, pivot = hub)
  }) {
    for (b in 0 until 4) {
      withTransform({ rotate(degrees = b * 90f, pivot = hub) }) {
        val blade =
          Path().apply {
            moveTo(hub.x, hub.y)
            lineTo(hub.x + 2.5.dp.toPx(), hub.y - 30.dp.toPx())
            lineTo(hub.x - 1.5.dp.toPx(), hub.y - 30.dp.toPx())
            close()
          }
        drawPath(blade, Color.White.copy(alpha = 0.78f))
      }
    }
  }
  drawCircle(Color.White.copy(alpha = 0.92f), radius = 3.2.dp.toPx(), center = hub)

  // Deeply swaying pampas grass field on the right
  for (g in 0 until 12) {
    val gx = size.width * (0.50f + g * 0.036f)
    val gh = (16f + hash01(g * 13) * 14f).dp.toPx()
    val leanPx = gh * (0.42f + gust * 0.35f + sin(timeSec * 3.8f + g * 0.55f) * 0.16f)
    val grass =
      Path().apply {
        moveTo(gx, horizonY)
        quadraticTo(gx + leanPx * 0.42f, horizonY - gh * 0.6f, gx + leanPx, horizonY - gh)
      }
    drawPath(grass, Color.White.copy(alpha = 0.36f + hash01(g * 5) * 0.24f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
    drawOval(
      color = Color.White.copy(alpha = 0.50f),
      topLeft = Offset(gx + leanPx - 2.dp.toPx(), horizonY - gh - 2.dp.toPx()),
      size = Size(5.5.dp.toPx(), 3.2.dp.toPx()),
    )
  }
}

/** Storm A: Moody deep sky with periodic jagged lightning briefly illuminating sheltered figure beneath eaves. */
private fun DrawScope.drawStormLightning(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.85f)

  // Periodic flash every ~5.2s
  val cycle = timeSec % 5.2f
  val flash =
    when {
      cycle in 0.0f..0.14f -> exp(-(cycle * 14f))
      cycle in 0.20f..0.34f -> exp(-((cycle - 0.20f) * 18f)) * 0.72f
      else -> 0f
    }.coerceIn(0f, 1f)

  if (flash > 0.02f) {
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color(0xFFD6EAFF).copy(alpha = 0.22f * flash), Color.Transparent),
          startY = 0f,
          endY = horizonY,
        ),
      topLeft = Offset.Zero,
      size = Size(size.width, horizonY),
    )
    // Soft jagged lightning bolt in distant sky
    val bx = size.width * 0.72f
    val bolt =
      Path().apply {
        moveTo(bx, 6.dp.toPx())
        lineTo(bx - 12.dp.toPx(), horizonY * 0.28f)
        lineTo(bx + 2.dp.toPx(), horizonY * 0.34f)
        lineTo(bx - 16.dp.toPx(), horizonY * 0.68f)
      }
    drawPath(bolt, Color(0xFFF0F8FF).copy(alpha = 0.85f * flash), style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
  }

  // Light driving rain streaks
  for (i in 0 until 24) {
    val rx = (hash01(i * 11) * size.width - timeSec * 52.dp.toPx() + size.width * 40f) % size.width
    val ry = (hash01(i * 17) * horizonY + timeSec * 200.dp.toPx()) % horizonY
    drawLine(Color.White.copy(alpha = 0.16f), Offset(rx, ry), Offset(rx - 5.dp.toPx(), (ry + 15.dp.toPx()).coerceAtMost(horizonY)), 1.dp.toPx(), StrokeCap.Round)
  }

  // Minimalist shelter eaves on left
  val shelterX = size.width * 0.30f
  val roofY = horizonY - 46.dp.toPx()
  val lit = 0.42f + flash * 0.48f
  drawLine(Color.White.copy(alpha = lit), Offset(shelterX - 24.dp.toPx(), horizonY), Offset(shelterX - 24.dp.toPx(), roofY), 2.5.dp.toPx(), StrokeCap.Round)
  drawLine(Color.White.copy(alpha = lit + 0.1f), Offset(shelterX - 30.dp.toPx(), roofY + 2.dp.toPx()), Offset(shelterX + 26.dp.toPx(), roofY - 10.dp.toPx()), 3.4.dp.toPx(), StrokeCap.Round)

  // Sheltered figure silhouette illuminated by lightning flash
  drawSilhouettePerson(
    footX = shelterX - 4.dp.toPx(),
    footY = horizonY,
    scale = 0.96f,
    facing = 1f,
    alpha = 0.56f + flash * 0.42f,
    showScarf = true,
    scarfWave = timeSec * 5f,
    accentColor = Color(0xFF90E0EF),
  )
}

/** Storm B: Low billowing storm clouds with dense slanted rain & lively ground splashes. */
private fun DrawScope.drawStormRain(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.95f)

  // Churning low storm clouds
  for (i in 0 until 4) {
    val span = size.width + 140.dp.toPx()
    val cx = ((hash01(i * 23) * span + timeSec * (14f + i * 3f).dp.toPx()) % span) - 70.dp.toPx()
    drawMinimalCloud(cx, horizonY * (0.14f + (i % 2) * 0.10f), scale = 1.05f + (i % 2) * 0.2f, alpha = 0.20f, color = Color(0xFFCBD5E1))
  }

  // Dense slanted driving rain
  for (i in 0 until 42) {
    val spd = (240f + hash01(i * 7) * 90f).dp.toPx()
    val rx = (hash01(i * 29) * size.width - timeSec * 72.dp.toPx() + size.width * 60f) % size.width
    val ry = (hash01(i * 13) * horizonY + timeSec * spd) % horizonY
    val len = (14f + hash01(i * 3) * 10f).dp.toPx()
    drawLine(
      color = Color.White.copy(alpha = 0.20f + hash01(i) * 0.16f),
      start = Offset(rx, ry),
      end = Offset(rx - len * 0.34f, (ry + len).coerceAtMost(horizonY)),
      strokeWidth = 1.1.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }

  // Bouncing splashes along horizon
  for (s in 0 until 10) {
    val phase = (timeSec * (2.2f + hash01(s) * 1.4f) + hash01(s * 17)) % 1f
    val sx = size.width * (0.08f + s * 0.09f)
    val lift = sin(phase * PI.toFloat()) * 6.dp.toPx()
    drawLine(Color.White.copy(alpha = (1f - phase) * 0.42f), Offset(sx, horizonY), Offset(sx - 3.dp.toPx(), horizonY - lift), 1.dp.toPx(), StrokeCap.Round)
    drawLine(Color.White.copy(alpha = (1f - phase) * 0.42f), Offset(sx, horizonY), Offset(sx + 3.dp.toPx(), horizonY - lift * 0.85f), 1.dp.toPx(), StrokeCap.Round)
  }
}

/** Storm C: Warm swaying glowing lantern comforting a huddled person & curled cat during rain. */
private fun DrawScope.drawStormLantern(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.88f)

  // Soft outer rain
  for (i in 0 until 26) {
    val rx = (hash01(i * 13) * size.width - timeSec * 42.dp.toPx() + size.width * 40f) % size.width
    val ry = (hash01(i * 19) * horizonY + timeSec * 190.dp.toPx()) % horizonY
    drawLine(Color.White.copy(alpha = 0.14f), Offset(rx, ry), Offset(rx - 4.dp.toPx(), (ry + 12.dp.toPx()).coerceAtMost(horizonY)), 1.dp.toPx(), StrokeCap.Round)
  }

  val postX = size.width * 0.50f
  val swing = sin(timeSec * 2.4f) * 5.dp.toPx()
  val lanternPos = Offset(postX + swing, horizonY - 40.dp.toPx())

  // Warm comforting amber lantern halo
  val haloPulse = 0.90f + 0.10f * sin(timeSec * 3.8f)
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0x52FFD166), Color(0x1CFFB703), Color.Transparent),
        center = lanternPos,
        radius = 68.dp.toPx() * haloPulse,
      ),
    radius = 68.dp.toPx() * haloPulse,
    center = lanternPos,
  )

  // Minimal lantern hanger
  drawLine(Color.White.copy(alpha = 0.45f), Offset(postX - 24.dp.toPx(), horizonY), Offset(postX - 24.dp.toPx(), horizonY - 54.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
  drawLine(Color.White.copy(alpha = 0.45f), Offset(postX - 24.dp.toPx(), horizonY - 54.dp.toPx()), Offset(postX, horizonY - 54.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
  drawLine(Color.White.copy(alpha = 0.55f), Offset(postX, horizonY - 54.dp.toPx()), lanternPos, 1.dp.toPx())
  // Glowing lantern body
  drawCircle(Color(0xFFFFF3C4), radius = 4.5.dp.toPx(), center = lanternPos)

  // Huddled cat & companion resting peacefully inside the warm light circle
  drawCatSilhouette(
    centerX = postX - 10.dp.toPx(),
    baseY = horizonY,
    scale = 1.05f,
    breath = (sin(timeSec * 1.9f) + 1f) * 0.5f,
    alpha = 0.88f,
  )
  drawSilhouettePerson(
    footX = postX + 16.dp.toPx(),
    footY = horizonY,
    scale = 0.86f,
    facing = -1f,
    lean = 0.14f,
    showScarf = true,
    scarfWave = timeSec * 1.8f,
    accentColor = Color(0xFFFFD166),
  )
  drawReflectionShadow(postX + 2.dp.toPx(), horizonY, width = 52.dp.toPx(), height = 12.dp.toPx(), alpha = 0.16f)
}

/** Rain/Snow D: Delicate folded paper boat bobbing across misty stream ripples under gentle precipitation. */
private fun DrawScope.drawRainPaperBoat(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.92f, icyTint = true)

  // Soft falling rain/snow streaks
  for (i in 0 until 24) {
    val rx = (hash01(i * 17) * size.width - timeSec * 12.dp.toPx() + size.width * 20f) % size.width
    val ry = (hash01(i * 31) * horizonY + timeSec * (110f + hash01(i) * 45f).dp.toPx()) % horizonY
    drawLine(Color.White.copy(alpha = 0.16f), Offset(rx, ry), Offset(rx - 2.dp.toPx(), (ry + 9.dp.toPx()).coerceAtMost(horizonY)), 1.dp.toPx(), StrokeCap.Round)
  }

  // Concentric puddle ripples along water horizon
  for (p in 0 until 4) {
    val phase = (timeSec * (0.55f + p * 0.08f) + hash01(p * 13)) % 1f
    val px = size.width * (0.16f + p * 0.22f)
    val rx = (5f + phase * 22f).dp.toPx()
    val ry = (1.6f + phase * 5f).dp.toPx()
    drawOval(
      color = Color.White.copy(alpha = (1f - phase) * 0.30f),
      topLeft = Offset(px - rx, horizonY + 2.dp.toPx() - ry * 0.5f),
      size = Size(rx * 2f, ry),
      style = Stroke(width = 1.dp.toPx()),
    )
  }

  // Folded paper boat gliding slowly left -> right with gentle rock
  val span = size.width + 80.dp.toPx()
  val boatX = ((timeSec * 14.dp.toPx()) % span) - 40.dp.toPx()
  val bobY = sin(timeSec * 2.4f) * 2.dp.toPx()
  val rockDeg = sin(timeSec * 2.1f) * 6.5f
  val boatBase = Offset(boatX, horizonY + bobY)

  withTransform({
    rotate(degrees = rockDeg, pivot = boatBase)
  }) {
    val hull =
      Path().apply {
        moveTo(boatX - 18.dp.toPx(), boatBase.y - 7.dp.toPx())
        lineTo(boatX + 18.dp.toPx(), boatBase.y - 7.dp.toPx())
        lineTo(boatX + 11.dp.toPx(), boatBase.y)
        lineTo(boatX - 11.dp.toPx(), boatBase.y)
        close()
      }
    val sail =
      Path().apply {
        moveTo(boatX - 8.dp.toPx(), boatBase.y - 7.dp.toPx())
        lineTo(boatX, boatBase.y - 19.dp.toPx())
        lineTo(boatX + 8.dp.toPx(), boatBase.y - 7.dp.toPx())
        close()
      }
    drawPath(hull, Color.White.copy(alpha = 0.80f))
    drawPath(sail, Color(0xFFE0F7FF).copy(alpha = 0.90f))
  }
  drawReflectionShadow(boatX, horizonY + 1.dp.toPx(), width = 34.dp.toPx(), height = 10.dp.toPx(), alpha = 0.16f)
}

/** Windy D: Minimalist clothesline billowing in gusts while silhouette birds glide into the breeze. */
private fun DrawScope.drawWindyClothesline(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.90f)

  val leftPoleX = size.width * 0.24f
  val rightPoleX = size.width * 0.76f
  val ropeTopY = horizonY - 48.dp.toPx()
  val poleColor = Color.White.copy(alpha = 0.56f)

  drawLine(poleColor, Offset(leftPoleX, horizonY), Offset(leftPoleX, ropeTopY), 2.2.dp.toPx(), StrokeCap.Round)
  drawLine(poleColor, Offset(rightPoleX, horizonY), Offset(rightPoleX, ropeTopY), 2.2.dp.toPx(), StrokeCap.Round)

  // Sagging rope
  val ropeSag = ropeTopY + 10.dp.toPx() + sin(timeSec * 3.1f) * 2.dp.toPx()
  val ropePath =
    Path().apply {
      moveTo(leftPoleX, ropeTopY + 2.dp.toPx())
      quadraticTo((leftPoleX + rightPoleX) * 0.5f, ropeSag, rightPoleX, ropeTopY + 2.dp.toPx())
    }
  drawPath(ropePath, Color.White.copy(alpha = 0.42f), style = Stroke(width = 1.dp.toPx()))

  // 3 billowing sheets/scarves whipping to the right
  val clothColors = listOf(Color.White.copy(alpha = 0.72f), Color(0xFFFFE599).copy(alpha = 0.64f), Color(0xFFBAE6FD).copy(alpha = 0.66f))
  for (cIdx in 0 until 3) {
    val t = 0.25f + cIdx * 0.25f
    val cx = leftPoleX + (rightPoleX - leftPoleX) * t
    val cy = ropeTopY + 6.dp.toPx() + (if (cIdx == 1) 2.dp.toPx() else 0f)
    val gust = 14.dp.toPx() + sin(timeSec * 5.2f + cIdx * 1.4f) * 6.dp.toPx()
    val sheetW = if (cIdx == 1) 18.dp.toPx() else 14.dp.toPx()
    val sheetH = if (cIdx == 0) 24.dp.toPx() else 19.dp.toPx()
    val cloth =
      Path().apply {
        moveTo(cx - sheetW * 0.4f, cy)
        lineTo(cx + sheetW * 0.4f, cy)
        quadraticTo(cx + sheetW * 0.4f + gust * 0.7f, cy + sheetH * 0.55f, cx + sheetW * 0.4f + gust, cy + sheetH)
        lineTo(cx - sheetW * 0.4f + gust * 0.85f, cy + sheetH + sin(timeSec * 6f + cIdx) * 3.dp.toPx())
        quadraticTo(cx - sheetW * 0.4f + gust * 0.4f, cy + sheetH * 0.5f, cx - sheetW * 0.4f, cy)
        close()
      }
    drawPath(cloth, clothColors[cIdx])
  }

  // Two small gliding birds facing into the breeze
  for (b in 0 until 2) {
    val bx = size.width * (0.28f + b * 0.36f) + sin(timeSec * 0.8f + b * 2f) * 18.dp.toPx()
    val by = horizonY - (66f + b * 14f).dp.toPx() + cos(timeSec * 2.1f + b) * 5.dp.toPx()
    val wingLift = sin(timeSec * 5.8f + b * 1.7f) * 4.dp.toPx()
    drawLine(Color.White.copy(alpha = 0.68f), Offset(bx - 6.dp.toPx(), by - wingLift), Offset(bx, by), 1.4.dp.toPx(), StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.68f), Offset(bx, by), Offset(bx + 6.dp.toPx(), by - wingLift), 1.4.dp.toPx(), StrokeCap.Round)
  }
}

/** Storm D: Coastal lighthouse sweeping a warm amber beacon across slanted rain & bobbing distant boat. */
private fun DrawScope.drawStormLighthouse(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.90f)

  val towerX = size.width * 0.28f
  val lampCenter = Offset(towerX, horizonY - 58.dp.toPx())

  // Rotating amber searchlight beam
  val sweep = sin(timeSec * 1.25f)
  val beamDir = if (sweep >= 0f) 1f else -1f
  val beamAlpha = 0.22f + absSin(timeSec * 1.25f) * 0.20f
  val beamLen = size.width * 0.56f
  val beamPath =
    Path().apply {
      moveTo(lampCenter.x, lampCenter.y)
      lineTo(lampCenter.x + beamDir * beamLen, lampCenter.y - 24.dp.toPx())
      lineTo(lampCenter.x + beamDir * beamLen, lampCenter.y + 30.dp.toPx())
      close()
    }
  drawPath(
    beamPath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(Color(0xFFFFE599).copy(alpha = beamAlpha), Color.Transparent),
        startX = lampCenter.x,
        endX = lampCenter.x + beamDir * beamLen,
      ),
  )

  // Slanted storm rain
  for (i in 0 until 26) {
    val rx = (hash01(i * 23) * size.width - timeSec * 58.dp.toPx() + size.width * 50f) % size.width
    val ry = (hash01(i * 11) * horizonY + timeSec * 220.dp.toPx()) % horizonY
    drawLine(Color.White.copy(alpha = 0.16f), Offset(rx, ry), Offset(rx - 6.dp.toPx(), (ry + 14.dp.toPx()).coerceAtMost(horizonY)), 1.dp.toPx(), StrokeCap.Round)
  }

  // Lighthouse tower silhouette
  val tower =
    Path().apply {
      moveTo(towerX - 10.dp.toPx(), horizonY)
      lineTo(towerX - 5.dp.toPx(), lampCenter.y + 6.dp.toPx())
      lineTo(towerX + 5.dp.toPx(), lampCenter.y + 6.dp.toPx())
      lineTo(towerX + 10.dp.toPx(), horizonY)
      close()
    }
  drawPath(tower, Color.White.copy(alpha = 0.62f))
  drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.94f), radius = 4.dp.toPx(), center = lampCenter)

  // Distant tiny sailboat bobbing across horizon waves
  val boatX = size.width * 0.72f + sin(timeSec * 0.4f) * 14.dp.toPx()
  val boatY = horizonY + sin(timeSec * 2.8f) * 2.dp.toPx()
  withTransform({
    rotate(degrees = sin(timeSec * 2.4f) * 9f, pivot = Offset(boatX, boatY))
  }) {
    drawLine(Color.White.copy(alpha = 0.72f), Offset(boatX - 9.dp.toPx(), boatY - 2.dp.toPx()), Offset(boatX + 9.dp.toPx(), boatY - 2.dp.toPx()), 2.6.dp.toPx(), StrokeCap.Round)
    val sail =
      Path().apply {
        moveTo(boatX, boatY - 2.dp.toPx())
        lineTo(boatX, boatY - 15.dp.toPx())
        lineTo(boatX + 9.dp.toPx(), boatY - 3.dp.toPx())
        close()
      }
    drawPath(sail, Color.White.copy(alpha = 0.56f))
  }
  drawReflectionShadow(towerX, horizonY, width = 26.dp.toPx(), height = 14.dp.toPx(), alpha = 0.16f)
  drawReflectionShadow(boatX, horizonY, width = 22.dp.toPx(), height = 8.dp.toPx(), alpha = 0.14f)
}
