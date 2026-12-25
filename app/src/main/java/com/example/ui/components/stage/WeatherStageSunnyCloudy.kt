package com.example.ui.components.stage

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawSunnyOrCloudyScene(
  script: StageScript,
  timeSec: Float,
  horizonY: Float,
) {
  when (script) {
    StageScript.SUNNY_PICNIC -> drawSunnyPicnic(timeSec, horizonY)
    StageScript.SUNNY_KITE -> drawSunnyKite(timeSec, horizonY)
    StageScript.SUNNY_BIKE -> drawSunnyBike(timeSec, horizonY)
    StageScript.SUNNY_DANDELION -> drawSunnyDandelion(timeSec, horizonY)
    StageScript.CLOUDY_BENCH -> drawCloudyBench(timeSec, horizonY)
    StageScript.CLOUDY_BALLOON -> drawCloudyBalloon(timeSec, horizonY)
    StageScript.CLOUDY_CAT -> drawCloudyCat(timeSec, horizonY)
    StageScript.CLOUDY_BOOK -> drawCloudyBook(timeSec, horizonY)
    else -> Unit
  }
}

/** Sunny A: Park picnic blanket, lounging figure, warm sunbeams & floating light motes. */
private fun DrawScope.drawSunnyPicnic(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.9f)

  val cx = size.width * 0.50f
  val sunOrigin = Offset(size.width * 0.78f, size.height * 0.08f)

  // Soft warm diagonal sunlight wash
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0x36FFE599), Color(0x10FFD166), Color.Transparent),
        center = sunOrigin,
        radius = size.width * 0.55f,
      ),
    radius = size.width * 0.55f,
    center = sunOrigin,
  )

  // Floating warm dust motes
  for (i in 0 until 20) {
    val px = ((hash01(i * 11) * size.width) + sin(timeSec * 0.45f + i) * 14f)
    val py =
      horizonY - 12.dp.toPx() - ((hash01(i * 19 + 5) * horizonY * 0.85f) + timeSec * (5f + hash01(i) * 5f)) % (horizonY * 0.85f)
    val pulse = 0.35f + 0.65f * ((sin(timeSec * 1.4f + i * 1.7f) + 1f) * 0.5f)
    drawCircle(
      color = Color(0xFFFFF3C4).copy(alpha = 0.28f * pulse),
      radius = (1.5f + hash01(i * 3) * 2.2f).dp.toPx() * 0.55f,
      center = Offset(px, py),
    )
  }

  // Minimalist curved picnic mat
  val matW = 86.dp.toPx()
  val matPath =
    Path().apply {
      moveTo(cx - matW * 0.52f, horizonY)
      lineTo(cx - matW * 0.38f, horizonY - 6.dp.toPx())
      lineTo(cx + matW * 0.44f, horizonY - 6.dp.toPx())
      lineTo(cx + matW * 0.56f, horizonY)
      close()
    }
  drawPath(matPath, Color.White.copy(alpha = 0.26f))
  // Soft stripes on mat
  for (k in -1..1) {
    val sx = cx + k * 20.dp.toPx()
    drawLine(
      color = Color(0xFFFFE082).copy(alpha = 0.22f),
      start = Offset(sx - 4.dp.toPx(), horizonY),
      end = Offset(sx + 2.dp.toPx(), horizonY - 6.dp.toPx()),
      strokeWidth = 3.dp.toPx(),
    )
  }

  // Lounging silhouette sunbathing with subtle breathing
  val breath = sin(timeSec * 1.35f) * 1.1.dp.toPx()
  val bodyColor = Color.White.copy(alpha = 0.82f)
  // Legs bent comfortably
  drawLine(bodyColor, Offset(cx + 2.dp.toPx(), horizonY - 7.dp.toPx()), Offset(cx + 18.dp.toPx(), horizonY - 12.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
  drawLine(bodyColor, Offset(cx + 18.dp.toPx(), horizonY - 12.dp.toPx()), Offset(cx + 28.dp.toPx(), horizonY - 6.dp.toPx()), 2.8.dp.toPx(), StrokeCap.Round)
  // Reclined torso
  drawLine(bodyColor, Offset(cx - 18.dp.toPx(), horizonY - 11.dp.toPx() - breath), Offset(cx + 4.dp.toPx(), horizonY - 7.dp.toPx()), 5.8.dp.toPx(), StrokeCap.Round)
  // Head resting on arm
  drawCircle(bodyColor, radius = 4.6.dp.toPx(), center = Offset(cx - 24.dp.toPx(), horizonY - 15.dp.toPx() - breath))
  // Small picnic basket & resting cup
  drawRoundRect(
    color = Color(0xFFFFE599).copy(alpha = 0.56f),
    topLeft = Offset(cx + 34.dp.toPx(), horizonY - 13.dp.toPx()),
    size = Size(13.dp.toPx(), 10.dp.toPx()),
    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
  )
  drawArc(
    color = Color(0xFFFFE599).copy(alpha = 0.45f),
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = false,
    topLeft = Offset(cx + 36.dp.toPx(), horizonY - 18.dp.toPx()),
    size = Size(9.dp.toPx(), 9.dp.toPx()),
    style = Stroke(width = 1.4.dp.toPx()),
  )

  // Soft grass blades beside mat
  drawSwayingTuft(cx - 64.dp.toPx(), horizonY, timeSec, sway = 0.10f, alpha = 0.30f)
  drawSwayingTuft(cx + 62.dp.toPx(), horizonY, timeSec + 1.2f, sway = 0.08f, alpha = 0.28f)
  drawReflectionShadow(cx, horizonY, width = matW * 0.92f, height = 14.dp.toPx(), alpha = 0.14f)
}

/** Sunny B: Running figure flying a kite with swaying tail & dancing butterflies. */
private fun DrawScope.drawSunnyKite(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.9f)

  val progress = (timeSec * 0.095f) % 1f
  val runnerX = size.width * (0.14f + 0.72f * ((sin(progress * 2f * PI.toFloat() - PI.toFloat() * 0.5f) + 1f) * 0.5f))
  val dir = if (cos(progress * 2f * PI.toFloat() - PI.toFloat() * 0.5f) >= 0f) 1f else -1f
  val stride = sin(timeSec * 7.2f)
  val bob = (sin(timeSec * 14.4f) + 1f) * 1.1.dp.toPx()

  val handOffset = Offset(runnerX + dir * 9.dp.toPx(), horizonY - 26.dp.toPx() - bob)
  val kiteCenter =
    Offset(
      x = runnerX - dir * 56.dp.toPx() + sin(timeSec * 1.8f) * 10.dp.toPx(),
      y = horizonY - 82.dp.toPx() + cos(timeSec * 2.3f) * 7.dp.toPx(),
    )

  // Kite string
  val stringPath =
    Path().apply {
      moveTo(handOffset.x, handOffset.y)
      quadraticTo(
        (handOffset.x + kiteCenter.x) * 0.5f,
        (handOffset.y + kiteCenter.y) * 0.5f + 12.dp.toPx(),
        kiteCenter.x,
        kiteCenter.y,
      )
    }
  drawPath(stringPath, Color.White.copy(alpha = 0.34f), style = Stroke(width = 1.dp.toPx()))

  // Swaying kite tail ribbon
  val tailPath =
    Path().apply {
      moveTo(kiteCenter.x, kiteCenter.y + 11.dp.toPx())
      quadraticTo(
        kiteCenter.x - dir * 12.dp.toPx(),
        kiteCenter.y + 22.dp.toPx() + sin(timeSec * 4.5f) * 5.dp.toPx(),
        kiteCenter.x - dir * 24.dp.toPx(),
        kiteCenter.y + 30.dp.toPx() + cos(timeSec * 4.2f) * 6.dp.toPx(),
      )
    }
  drawPath(tailPath, Color(0xFFFFE599).copy(alpha = 0.62f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))

  // Diamond kite silhouette
  withTransform({
    rotate(degrees = sin(timeSec * 2.1f) * 11f - dir * 14f, pivot = kiteCenter)
  }) {
    val kr = 11.dp.toPx()
    val kite =
      Path().apply {
        moveTo(kiteCenter.x, kiteCenter.y - kr)
        lineTo(kiteCenter.x + kr * 0.72f, kiteCenter.y)
        lineTo(kiteCenter.x, kiteCenter.y + kr * 1.15f)
        lineTo(kiteCenter.x - kr * 0.72f, kiteCenter.y)
        close()
      }
    drawPath(kite, Color(0xFFFFF0B8).copy(alpha = 0.76f))
    drawLine(Color.White.copy(alpha = 0.65f), Offset(kiteCenter.x, kiteCenter.y - kr), Offset(kiteCenter.x, kiteCenter.y + kr * 1.15f), 0.9.dp.toPx())
    drawLine(Color.White.copy(alpha = 0.65f), Offset(kiteCenter.x - kr * 0.72f, kiteCenter.y), Offset(kiteCenter.x + kr * 0.72f, kiteCenter.y), 0.9.dp.toPx())
  }

  // Dancing butterflies near grass
  for (b in 0 until 2) {
    val bx = size.width * (0.28f + b * 0.42f) + sin(timeSec * (1.2f + b * 0.4f) + b) * 26.dp.toPx()
    val by = horizonY - 20.dp.toPx() - absSin(timeSec * (2.6f + b * 0.6f)) * 18.dp.toPx()
    val flap = 0.35f + 0.65f * absSin(timeSec * 12f + b * 2f)
    val bc = Color(0xFFFFF3C4).copy(alpha = 0.68f)
    drawOval(bc, topLeft = Offset(bx - 4.dp.toPx() * flap, by - 3.dp.toPx()), size = Size(4.dp.toPx() * flap, 3.2.dp.toPx()))
    drawOval(bc, topLeft = Offset(bx, by - 3.dp.toPx()), size = Size(4.dp.toPx() * flap, 3.2.dp.toPx()))
  }

  drawReflectionShadow(runnerX, horizonY, width = 22.dp.toPx(), height = 13.dp.toPx(), alpha = 0.16f)
  drawSilhouettePerson(
    footX = runnerX,
    footY = horizonY - bob,
    scale = 0.98f,
    facing = dir,
    stride = stride,
    lean = 0.14f,
    showScarf = true,
    scarfWave = timeSec * 8f,
    armRaise = 0.95f,
    accentColor = Color(0xFFFFE599),
  )
  drawSilhouettePerson(
    footX = runnerX,
    footY = horizonY,
    scale = 0.98f,
    facing = dir,
    stride = stride,
    lean = 0.14f,
    reflectionOnly = true,
  )
  drawSwayingTuft(size.width * 0.18f, horizonY, timeSec, sway = 0.12f, alpha = 0.25f)
  drawSwayingTuft(size.width * 0.84f, horizonY, timeSec + 0.9f, sway = 0.12f, alpha = 0.25f)
}

/** Sunny C: Leisurely cyclist & trotting little pup gliding left -> right with sun dust motes. */
private fun DrawScope.drawSunnyBike(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.9f)

  val span = size.width + 120.dp.toPx()
  val bikeX = ((timeSec * 38.dp.toPx()) % span) - 60.dp.toPx()
  val wheelR = 8.dp.toPx()
  val wheelY = horizonY - wheelR
  val rearCenter = Offset(bikeX - 13.dp.toPx(), wheelY)
  val frontCenter = Offset(bikeX + 13.dp.toPx(), wheelY)
  val c = Color.White.copy(alpha = 0.82f)

  // Sunlight dust trailing behind rear wheel
  for (d in 0 until 8) {
    val age = ((timeSec * 2.2f + d * 0.125f) % 1f)
    val dx = rearCenter.x - age * 36.dp.toPx()
    val dy = horizonY - 2.dp.toPx() - sin(age * PI.toFloat()) * 10.dp.toPx() - hash01(d * 5) * 4.dp.toPx()
    drawCircle(
      color = Color(0xFFFFF3C4).copy(alpha = (1f - age) * 0.34f),
      radius = (1.5f + age * 2.6f).dp.toPx() * 0.6f,
      center = Offset(dx, dy),
    )
  }

  // Soft wheels & spinning spokes
  drawCircle(c, radius = wheelR, center = rearCenter, style = Stroke(width = 1.6.dp.toPx()))
  drawCircle(c, radius = wheelR, center = frontCenter, style = Stroke(width = 1.6.dp.toPx()))
  val spokeAngle = timeSec * 7.5f
  for (wc in listOf(rearCenter, frontCenter)) {
    drawLine(
      c.copy(alpha = 0.42f),
      Offset(wc.x + cos(spokeAngle) * wheelR * 0.8f, wc.y + sin(spokeAngle) * wheelR * 0.8f),
      Offset(wc.x - cos(spokeAngle) * wheelR * 0.8f, wc.y - sin(spokeAngle) * wheelR * 0.8f),
      1.dp.toPx(),
    )
  }

  // Frame
  val crank = Offset(bikeX - 1.dp.toPx(), wheelY - 1.dp.toPx())
  val seat = Offset(bikeX - 6.dp.toPx(), wheelY - 11.dp.toPx())
  val steerTop = Offset(bikeX + 9.dp.toPx(), wheelY - 14.dp.toPx())
  drawLine(c, rearCenter, crank, 1.5.dp.toPx())
  drawLine(c, rearCenter, seat, 1.5.dp.toPx())
  drawLine(c, crank, seat, 1.5.dp.toPx())
  drawLine(c, crank, steerTop, 1.5.dp.toPx())
  drawLine(c, seat, steerTop, 1.5.dp.toPx())
  drawLine(c, frontCenter, steerTop, 1.5.dp.toPx())

  // Rider silhouette
  drawLine(c, seat, Offset(bikeX + 4.dp.toPx(), wheelY - 22.dp.toPx()), 4.5.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(bikeX + 4.dp.toPx(), wheelY - 20.dp.toPx()), steerTop, 2.dp.toPx(), StrokeCap.Round)
  drawCircle(c, radius = 4.2.dp.toPx(), center = Offset(bikeX + 5.dp.toPx(), wheelY - 28.dp.toPx()))
  // Subtle trailing scarf
  val scarf =
    Path().apply {
      moveTo(bikeX + 2.dp.toPx(), wheelY - 23.dp.toPx())
      quadraticTo(bikeX - 9.dp.toPx(), wheelY - 24.dp.toPx() + sin(timeSec * 8f) * 3.dp.toPx(), bikeX - 16.dp.toPx(), wheelY - 20.dp.toPx() + cos(timeSec * 7f) * 3.dp.toPx())
    }
  drawPath(scarf, Color(0xFFFFE599).copy(alpha = 0.70f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

  // Little happy dog trotting ahead of the bike
  val pupX = bikeX + 38.dp.toPx()
  val pupBounce = absSin(timeSec * 8.5f) * 2.5.dp.toPx()
  drawRoundRect(c, Offset(pupX - 6.dp.toPx(), horizonY - 9.dp.toPx() - pupBounce), Size(11.dp.toPx(), 5.dp.toPx()), CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()))
  drawCircle(c, 3.dp.toPx(), Offset(pupX + 6.dp.toPx(), horizonY - 10.dp.toPx() - pupBounce))
  drawLine(c, Offset(pupX - 4.dp.toPx(), horizonY - 4.dp.toPx() - pupBounce), Offset(pupX - 4.dp.toPx() + sin(timeSec * 9f) * 2.dp.toPx(), horizonY), 1.5.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(pupX + 3.dp.toPx(), horizonY - 4.dp.toPx() - pupBounce), Offset(pupX + 3.dp.toPx() - sin(timeSec * 9f) * 2.dp.toPx(), horizonY), 1.5.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(pupX - 6.dp.toPx(), horizonY - 8.dp.toPx() - pupBounce), Offset(pupX - 9.dp.toPx(), horizonY - 12.dp.toPx() - pupBounce + sin(timeSec * 12f) * 2.dp.toPx()), 1.4.dp.toPx(), StrokeCap.Round)

  drawReflectionShadow(bikeX, horizonY, width = 44.dp.toPx(), height = 14.dp.toPx(), alpha = 0.14f)
  drawReflectionShadow(pupX, horizonY, width = 16.dp.toPx(), height = 9.dp.toPx(), alpha = 0.12f)
}

/** Cloudy A: Sitting on a park bench with steaming hot coffee while grey clouds drift overhead. */
private fun DrawScope.drawCloudyBench(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.85f)

  // Slowly drifting soft clouds
  for (i in 0 until 3) {
    val span = size.width + 140.dp.toPx()
    val cx = ((hash01(i * 17) * span + timeSec * (7f + i * 2.5f).dp.toPx()) % span) - 70.dp.toPx()
    val cy = horizonY * (0.26f + i * 0.16f)
    drawMinimalCloud(cx, cy, scale = 0.78f + i * 0.14f, alpha = 0.14f + i * 0.03f)
  }

  val bx = size.width * 0.50f
  val c = Color.White.copy(alpha = 0.76f)
  // Minimalist bench
  drawLine(c.copy(alpha = 0.55f), Offset(bx - 22.dp.toPx(), horizonY), Offset(bx - 22.dp.toPx(), horizonY - 12.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
  drawLine(c.copy(alpha = 0.55f), Offset(bx + 22.dp.toPx(), horizonY), Offset(bx + 22.dp.toPx(), horizonY - 12.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
  drawLine(c.copy(alpha = 0.65f), Offset(bx - 26.dp.toPx(), horizonY - 12.dp.toPx()), Offset(bx + 26.dp.toPx(), horizonY - 12.dp.toPx()), 2.8.dp.toPx(), StrokeCap.Round)
  drawLine(c.copy(alpha = 0.50f), Offset(bx - 26.dp.toPx(), horizonY - 22.dp.toPx()), Offset(bx + 26.dp.toPx(), horizonY - 22.dp.toPx()), 2.4.dp.toPx(), StrokeCap.Round)

  // Seated person gently leaning forward holding coffee mug
  val sway = sin(timeSec * 1.1f) * 0.8.dp.toPx()
  drawLine(c, Offset(bx - 6.dp.toPx(), horizonY - 13.dp.toPx()), Offset(bx + 4.dp.toPx(), horizonY - 13.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(bx + 4.dp.toPx(), horizonY - 13.dp.toPx()), Offset(bx + 6.dp.toPx(), horizonY), 2.5.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(bx - 6.dp.toPx(), horizonY - 13.dp.toPx()), Offset(bx - 4.dp.toPx() + sway, horizonY - 26.dp.toPx()), 5.8.dp.toPx(), StrokeCap.Round)
  drawCircle(c, radius = 4.5.dp.toPx(), center = Offset(bx - 3.dp.toPx() + sway, horizonY - 33.dp.toPx()))
  // Coffee mug in hand
  val cupPos = Offset(bx + 8.dp.toPx() + sway, horizonY - 22.dp.toPx())
  drawRoundRect(
    color = Color(0xFFFFE5CC).copy(alpha = 0.88f),
    topLeft = cupPos,
    size = Size(5.dp.toPx(), 5.5.dp.toPx()),
    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx()),
  )
  // Soft curling steam wisps rising from coffee
  for (s in 0 until 3) {
    val phase = (timeSec * 0.65f + s * 0.33f) % 1f
    val sy = cupPos.y - 2.dp.toPx() - phase * 22.dp.toPx()
    val sx = cupPos.x + 2.5.dp.toPx() + sin(phase * 5.2f + s * 2f) * 3.5.dp.toPx()
    drawCircle(
      color = Color.White.copy(alpha = (1f - phase) * 0.36f),
      radius = (1.6f + phase * 3.2f).dp.toPx() * 0.55f,
      center = Offset(sx, sy),
    )
  }

  drawReflectionShadow(bx, horizonY, width = 58.dp.toPx(), height = 14.dp.toPx(), alpha = 0.14f)
}

/** Cloudy B: Slow walk carrying a gentle pastel balloon in calm slate sky. */
private fun DrawScope.drawCloudyBalloon(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.85f)

  for (i in 0 until 2) {
    val span = size.width + 160.dp.toPx()
    val cx = ((hash01(i * 31 + 3) * span + timeSec * (5.5f + i * 2f).dp.toPx()) % span) - 80.dp.toPx()
    drawMinimalCloud(cx, horizonY * (0.28f + i * 0.18f), scale = 0.82f + i * 0.18f, alpha = 0.13f)
  }

  val span = size.width + 90.dp.toPx()
  val walkerX = ((timeSec * 16.dp.toPx()) % span) - 45.dp.toPx()
  val stride = sin(timeSec * 3.2f) * 0.55f
  val handPos = Offset(walkerX + 9.dp.toPx(), horizonY - 22.dp.toPx())
  val balloonCenter =
    Offset(
      x = walkerX - 6.dp.toPx() + sin(timeSec * 1.4f) * 6.dp.toPx(),
      y = horizonY - 66.dp.toPx() + cos(timeSec * 1.9f) * 4.dp.toPx(),
    )

  // Delicate curved string
  val stringPath =
    Path().apply {
      moveTo(handPos.x, handPos.y)
      quadraticTo(
        (handPos.x + balloonCenter.x) * 0.5f + sin(timeSec * 1.6f) * 4.dp.toPx(),
        (handPos.y + balloonCenter.y) * 0.5f,
        balloonCenter.x,
        balloonCenter.y + 10.dp.toPx(),
      )
    }
  drawPath(stringPath, Color.White.copy(alpha = 0.36f), style = Stroke(width = 0.9.dp.toPx()))

  // Gentle warm coral-peach accent balloon
  drawOval(
    color = Color(0xFFFFB5A7).copy(alpha = 0.78f),
    topLeft = Offset(balloonCenter.x - 8.dp.toPx(), balloonCenter.y - 10.dp.toPx()),
    size = Size(16.dp.toPx(), 20.dp.toPx()),
  )
  drawOval(
    color = Color.White.copy(alpha = 0.32f),
    topLeft = Offset(balloonCenter.x - 4.dp.toPx(), balloonCenter.y - 6.dp.toPx()),
    size = Size(4.dp.toPx(), 6.dp.toPx()),
  )

  drawReflectionShadow(walkerX, horizonY, width = 20.dp.toPx(), height = 12.dp.toPx(), alpha = 0.14f)
  drawSilhouettePerson(
    footX = walkerX,
    footY = horizonY,
    scale = 0.96f,
    facing = 1f,
    stride = stride,
    armRaise = 0.65f,
    showScarf = true,
    scarfWave = timeSec * 2.4f,
    accentColor = Color(0xFFFFB5A7),
  )
  drawSilhouettePerson(footX = walkerX, footY = horizonY, scale = 0.96f, facing = 1f, stride = stride, reflectionOnly = true)
}

/** Cloudy C: Sleeping cat curled under a soft streetlamp with falling feathers & drifting cloud shadow. */
private fun DrawScope.drawCloudyCat(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.85f)

  val lampX = size.width * 0.42f
  val catX = size.width * 0.52f

  // Soft passing cloud shadow across ground
  val shadowX = ((timeSec * 26.dp.toPx()) % (size.width + 180.dp.toPx())) - 90.dp.toPx()
  drawOval(
    brush =
      Brush.horizontalGradient(
        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f), Color.Transparent),
        startX = shadowX - 75.dp.toPx(),
        endX = shadowX + 75.dp.toPx(),
      ),
    topLeft = Offset(shadowX - 75.dp.toPx(), horizonY - 4.dp.toPx()),
    size = Size(150.dp.toPx(), 16.dp.toPx()),
  )

  // Minimalist vintage streetlamp
  val poleTop = horizonY - 76.dp.toPx()
  drawLine(Color.White.copy(alpha = 0.46f), Offset(lampX, horizonY), Offset(lampX, poleTop), 2.dp.toPx(), StrokeCap.Round)
  drawLine(Color.White.copy(alpha = 0.46f), Offset(lampX, poleTop), Offset(lampX + 18.dp.toPx(), poleTop), 2.dp.toPx(), StrokeCap.Round)
  val bulbCenter = Offset(lampX + 18.dp.toPx(), poleTop + 4.dp.toPx())
  // Warm glow cone under streetlamp
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0x38FFE8B3), Color(0x0EFFE8B3), Color.Transparent),
        center = bulbCenter,
        radius = 66.dp.toPx(),
      ),
    radius = 66.dp.toPx(),
    center = bulbCenter,
  )
  drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.90f), radius = 3.2.dp.toPx(), center = bulbCenter)

  // Floating gentle feathers
  for (f in 0 until 4) {
    val phase = (timeSec * (0.14f + f * 0.03f) + hash01(f * 13)) % 1f
    val fy = phase * (horizonY - 8.dp.toPx())
    val fx = size.width * (0.18f + hash01(f * 23) * 0.68f) + sin(timeSec * 1.6f + f * 2.1f) * 16.dp.toPx()
    withTransform({
      rotate(degrees = sin(timeSec * 1.8f + f) * 24f, pivot = Offset(fx, fy))
    }) {
      drawOval(
        color = Color.White.copy(alpha = (1f - phase * 0.4f) * 0.42f),
        topLeft = Offset(fx - 4.dp.toPx(), fy - 1.5.dp.toPx()),
        size = Size(8.dp.toPx(), 2.8.dp.toPx()),
      )
    }
  }

  val breath = (sin(timeSec * 1.7f) + 1f) * 0.5f
  drawReflectionShadow(catX, horizonY, width = 26.dp.toPx(), height = 10.dp.toPx(), alpha = 0.14f)
  drawCatSilhouette(centerX = catX, baseY = horizonY, scale = 1.08f, breath = breath, alpha = 0.84f)
}

/** Sunny D: Floating dandelion seeds in warm sunlight beams with two hopping songbirds. */
private fun DrawScope.drawSunnyDandelion(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.9f)

  val stemX = size.width * 0.34f
  val headCenter = Offset(stemX + sin(timeSec * 1.4f) * 3.dp.toPx(), horizonY - 34.dp.toPx())

  // Golden radial wash
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color(0x30FFE599), Color(0x0EFFD166), Color.Transparent),
        center = Offset(size.width * 0.30f, horizonY - 40.dp.toPx()),
        radius = size.width * 0.45f,
      ),
    radius = size.width * 0.45f,
    center = Offset(size.width * 0.30f, horizonY - 40.dp.toPx()),
  )

  // Slender dandelion stem & fluffy puff head
  val stemPath =
    Path().apply {
      moveTo(stemX, horizonY)
      quadraticTo(stemX - 3.dp.toPx(), horizonY - 18.dp.toPx(), headCenter.x, headCenter.y)
    }
  drawPath(stemPath, Color.White.copy(alpha = 0.62f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
  drawCircle(Color.White.copy(alpha = 0.24f), radius = 10.dp.toPx(), center = headCenter)
  for (a in 0 until 10) {
    val ang = a * (2f * PI.toFloat() / 10f) + sin(timeSec * 1.2f) * 0.08f
    val tip = Offset(headCenter.x + cos(ang) * 9.dp.toPx(), headCenter.y + sin(ang) * 9.dp.toPx())
    drawLine(Color.White.copy(alpha = 0.52f), headCenter, tip, 1.dp.toPx(), StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = 0.78f), radius = 1.3.dp.toPx(), center = tip)
  }

  // Drifting translucent dandelion seeds floating right and upward
  for (s in 0 until 12) {
    val phase = (timeSec * (0.14f + hash01(s * 7) * 0.08f) + hash01(s * 19)) % 1f
    val sx = headCenter.x + phase * size.width * 0.58f
    val sy = (headCenter.y - sin(phase * PI.toFloat()) * 42.dp.toPx() + sin(timeSec * 2.2f + s) * 8.dp.toPx())
      .coerceAtMost(horizonY - 6.dp.toPx())
    val seedAlpha = (1f - phase) * 0.72f
    drawLine(Color.White.copy(alpha = seedAlpha * 0.6f), Offset(sx, sy), Offset(sx - 4.dp.toPx(), sy + 3.dp.toPx()), 0.9.dp.toPx(), StrokeCap.Round)
    drawCircle(Color(0xFFFFF8DC).copy(alpha = seedAlpha), radius = 2.dp.toPx(), center = Offset(sx, sy))
  }

  // Two cute tiny songbirds hopping along the horizon
  for (b in 0 until 2) {
    val bx = size.width * (0.60f + b * 0.14f) + sin(timeSec * (0.9f + b * 0.3f) + b * 2f) * 14.dp.toPx()
    val hop = absSin(timeSec * (4.0f + b * 0.7f) + b) * 5.dp.toPx()
    val bc = Color.White.copy(alpha = 0.84f)
    drawOval(bc, Offset(bx - 5.dp.toPx(), horizonY - 8.dp.toPx() - hop), Size(10.dp.toPx(), 6.dp.toPx()))
    drawCircle(bc, radius = 3.2.dp.toPx(), center = Offset(bx + 4.dp.toPx() * (if (b == 0) 1f else -1f), horizonY - 9.dp.toPx() - hop))
    drawLine(bc, Offset(bx - 2.dp.toPx(), horizonY - 2.dp.toPx() - hop), Offset(bx - 2.dp.toPx(), horizonY - hop * 0.4f), 1.1.dp.toPx())
    drawLine(bc, Offset(bx + 2.dp.toPx(), horizonY - 2.dp.toPx() - hop), Offset(bx + 2.dp.toPx(), horizonY - hop * 0.4f), 1.1.dp.toPx())
    drawReflectionShadow(bx, horizonY, width = 12.dp.toPx(), height = 8.dp.toPx(), alpha = 0.12f)
  }
}

/** Cloudy D: Quiet reader beneath a gently swaying tree while pale clouds & stray leaf specks drift past. */
private fun DrawScope.drawCloudyBook(timeSec: Float, horizonY: Float) {
  drawStageHorizon(horizonY, alphaScale = 0.85f)

  for (i in 0 until 2) {
    val span = size.width + 150.dp.toPx()
    val cx = ((hash01(i * 41) * span + timeSec * (6.0f + i * 2.2f).dp.toPx()) % span) - 75.dp.toPx()
    drawMinimalCloud(cx, horizonY * (0.20f + i * 0.16f), scale = 0.86f + i * 0.14f, alpha = 0.14f)
  }

  val treeX = size.width * 0.38f
  val sway = sin(timeSec * 1.1f) * 3.dp.toPx()
  // Minimal slender tree
  drawLine(Color.White.copy(alpha = 0.48f), Offset(treeX, horizonY), Offset(treeX + sway * 0.25f, horizonY - 46.dp.toPx()), 2.6.dp.toPx(), StrokeCap.Round)
  drawCircle(Color.White.copy(alpha = 0.16f), radius = 24.dp.toPx(), center = Offset(treeX + sway, horizonY - 56.dp.toPx()))
  drawCircle(Color.White.copy(alpha = 0.14f), radius = 17.dp.toPx(), center = Offset(treeX + 16.dp.toPx() + sway * 0.9f, horizonY - 48.dp.toPx()))
  drawCircle(Color.White.copy(alpha = 0.12f), radius = 15.dp.toPx(), center = Offset(treeX - 16.dp.toPx() + sway * 0.8f, horizonY - 47.dp.toPx()))

  // Reading silhouette seated leaning against trunk
  val rx = treeX + 16.dp.toPx()
  val c = Color.White.copy(alpha = 0.82f)
  drawLine(c, Offset(rx - 2.dp.toPx(), horizonY - 6.dp.toPx()), Offset(rx + 12.dp.toPx(), horizonY - 6.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(rx + 12.dp.toPx(), horizonY - 6.dp.toPx()), Offset(rx + 16.dp.toPx(), horizonY), 2.5.dp.toPx(), StrokeCap.Round)
  drawLine(c, Offset(rx - 2.dp.toPx(), horizonY - 6.dp.toPx()), Offset(rx - 4.dp.toPx(), horizonY - 21.dp.toPx()), 5.6.dp.toPx(), StrokeCap.Round)
  drawCircle(c, radius = 4.4.dp.toPx(), center = Offset(rx - 2.dp.toPx(), horizonY - 28.dp.toPx()))
  // Open book resting softly on knees
  val bookCenter = Offset(rx + 10.dp.toPx(), horizonY - 14.dp.toPx())
  drawLine(Color(0xFFFFF3C4).copy(alpha = 0.88f), bookCenter, Offset(bookCenter.x + 7.dp.toPx(), bookCenter.y - 3.dp.toPx()), 1.8.dp.toPx(), StrokeCap.Round)
  drawLine(Color(0xFFFFF3C4).copy(alpha = 0.82f), bookCenter, Offset(bookCenter.x - 6.dp.toPx(), bookCenter.y - 2.dp.toPx()), 1.8.dp.toPx(), StrokeCap.Round)

  // Floating gentle drifting flecks from tree
  for (f in 0 until 6) {
    val phase = (timeSec * (0.12f + f * 0.025f) + hash01(f * 29)) % 1f
    val fx = treeX + sin(timeSec * 1.4f + f * 1.9f) * 24.dp.toPx() + phase * 38.dp.toPx()
    val fy = (horizonY - 52.dp.toPx()) + phase * 50.dp.toPx()
    drawCircle(Color.White.copy(alpha = (1f - phase * 0.5f) * 0.34f), radius = 1.6.dp.toPx(), center = Offset(fx, fy))
  }

  drawReflectionShadow(rx + 2.dp.toPx(), horizonY, width = 34.dp.toPx(), height = 12.dp.toPx(), alpha = 0.14f)
}

internal fun DrawScope.drawSwayingTuft(
  baseX: Float,
  baseY: Float,
  timeSec: Float,
  sway: Float,
  alpha: Float,
) {
  val c = Color.White.copy(alpha = alpha)
  for (b in -1..1) {
    val h = (10f + (if (b == 0) 4f else 0f)).dp.toPx()
    val dx = sin(timeSec * 2.1f + b * 0.7f) * h * sway + b * 3.dp.toPx()
    drawLine(
      color = c,
      start = Offset(baseX + b * 2.dp.toPx(), baseY),
      end = Offset(baseX + dx, baseY - h),
      strokeWidth = 1.3.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }
}

internal fun absSin(radians: Float): Float {
  val v = sin(radians)
  return if (v >= 0f) v else -v
}
