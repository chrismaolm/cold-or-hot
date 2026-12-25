package com.example.domain

import com.example.model.ColdSensitivity
import com.example.model.ColdnessComparison
import com.example.model.DailyWeatherRecord
import com.example.model.OutfitAdvice
import com.example.model.PersonalPreferences
import com.example.model.SkyCategory
import kotlin.math.abs
import kotlin.math.roundToInt

object WeatherAnalyzer {

  fun classifySky(weatherText: String): SkyCategory {
    return when {
      weatherText.contains("雪") || weatherText.contains("冰雹") -> SkyCategory.SNOW
      weatherText.contains("雨") || weatherText.contains("雷") -> SkyCategory.RAIN
      weatherText.contains("阴") || weatherText.contains("雾") || weatherText.contains("霾") ->
        SkyCategory.OVERCAST
      weatherText.contains("云") -> SkyCategory.CLOUDY
      weatherText.contains("晴") -> SkyCategory.SUNNY
      else -> SkyCategory.CLOUDY
    }
  }

  fun hasPrecipitation(weatherText: String): Boolean {
    return weatherText.contains("雨") || weatherText.contains("雪") || weatherText.contains("冰雹")
  }

  /**
   * When multiple sources or compound "A转B" descriptions exist, prioritize rain/snow/sleet/hail
   * so users immediately see precipitation warnings instead of being masked by "晴/多云/阴".
   */
  fun prioritizePrecipitationWeather(
    primary: String,
    vararg fallbacks: String?,
  ): String {
    val candidates = (listOf(primary) + fallbacks.filterNotNull()).map { it.trim() }.filter { it.isNotEmpty() }
    if (candidates.isEmpty()) return "多云"

    val precipCandidate =
      candidates.firstOrNull { isSnowOrHail(it) }
        ?: candidates.firstOrNull { hasPrecipitation(it) }

    val chosen = precipCandidate ?: candidates.first()
    return extractPrecipSegmentIfCompound(chosen)
  }

  private fun isSnowOrHail(text: String): Boolean {
    return text.contains("雪") || text.contains("冰雹")
  }

  private fun extractPrecipSegmentIfCompound(weatherText: String): String {
    if (!weatherText.contains("转")) return weatherText
    val parts = weatherText.split("转").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size < 2) return weatherText
    val precipParts = parts.filter { hasPrecipitation(it) }
    return when {
      precipParts.isEmpty() -> weatherText
      precipParts.size == 1 -> precipParts.first()
      else -> precipParts.firstOrNull { isSnowOrHail(it) } ?: weatherText
    }
  }

  fun extractPrecipitationLabel(weatherText: String): String {
    val keywords =
      listOf("暴雪", "大雪", "中雪", "小雪", "雨夹雪", "暴雨", "大雨", "中雨", "小雨", "阵雨", "雷阵雨")
    for (kw in keywords) {
      if (weatherText.contains(kw)) return "有$kw"
    }
    if (weatherText.contains("雨")) return "有雨"
    if (weatherText.contains("雪")) return "有雪"
    return "无雨雪"
  }

  fun parseWindLevel(windText: String): Int {
    val nums = Regex("""\d+""").findAll(windText).mapNotNull { it.value.toIntOrNull() }.toList()
    if (nums.isNotEmpty()) {
      return if (windText.contains("<") && nums.first() == 3) 2 else nums.max().coerceIn(1, 12)
    }
    return when {
      windText.contains("微风") -> 2
      windText.contains("大风") -> 6
      else -> 3
    }
  }

  fun calcApparentTemp(
    record: DailyWeatherRecord,
    sensitivity: ColdSensitivity = ColdSensitivity.NORMAL,
  ): Float {
    val baseTemp = record.tempCurrent?.toFloat() ?: (record.tempHigh * 0.58f + record.tempLow * 0.42f)
    val skyAdjust =
      when (record.skyEnum) {
        SkyCategory.SUNNY -> 1.4f
        SkyCategory.CLOUDY -> 0.0f
        SkyCategory.OVERCAST -> -0.8f
        SkyCategory.RAIN -> -2.4f
        SkyCategory.SNOW -> -3.6f
      }
    val windPenalty =
      when {
        baseTemp < 24f -> -(record.windLevel - 1).coerceAtLeast(0) * 0.95f
        else -> -(record.windLevel - 1).coerceAtLeast(0) * 0.35f
      }
    return baseTemp + skyAdjust + windPenalty + sensitivity.tempOffsetC
  }

  fun compareWeather(
    target: DailyWeatherRecord,
    baseline: DailyWeatherRecord,
    targetLabel: String, // "今天" or "明天"
    baselineLabel: String, // "昨天" or "今天"
    prefs: PersonalPreferences = PersonalPreferences(),
  ): ColdnessComparison {
    val targetApparent = calcApparentTemp(target, prefs.coldSensitivity)
    val baselineApparent = calcApparentTemp(baseline, prefs.coldSensitivity)
    val apparentDelta = targetApparent - baselineApparent
    val tempDelta = (target.avgTemp - baseline.avgTemp).roundToInt()
    val windDelta = target.windLevel - baseline.windLevel

    val rawPercent = (apparentDelta * 5.8f).roundToInt().coerceIn(-90, 90)
    val absPercent = abs(rawPercent)

    val isColder = rawPercent <= -4 || tempDelta <= -2
    val isWarmer = !isColder && (rawPercent >= 4 || tempDelta >= 2)

    val tempDeltaText =
      when {
        tempDelta < 0 -> "↓ ${abs(tempDelta)}°C"
        tempDelta > 0 -> "↑ ${tempDelta}°C"
        else -> "温差 0°C"
      }

    // Clear, unambiguous comparison phrasing with percentage: "今天比昨天冷 18%" / "明天比今天冷 24%"
    val headline =
      when {
        isColder -> "${targetLabel}比${baselineLabel}冷 ${absPercent}%"
        isWarmer -> "${targetLabel}比${baselineLabel}暖 ${absPercent}%"
        else -> "${targetLabel}和${baselineLabel}差不多"
      }

    val shortHeadline =
      when {
        isColder -> "比${baselineLabel}冷 ${absPercent}%"
        isWarmer -> "比${baselineLabel}暖 ${absPercent}%"
        else -> "和${baselineLabel}差不多"
      }

    val posterTitle = shortHeadline

    val severity =
      when {
        rawPercent <= -22 -> -2
        isColder -> -1
        rawPercent >= 22 -> 2
        isWarmer -> 1
        else -> 0
      }

    val badgeLabel =
      when {
        isColder -> "降温 · -${absPercent}%"
        isWarmer -> "升温 · +${absPercent}%"
        else -> "温度平稳"
      }

    val reasons = mutableListOf<String>()
    if (tempDelta < 0) reasons.add("降温 ${abs(tempDelta)}°C")
    else if (tempDelta > 0) reasons.add("升温 ${tempDelta}°C")
    else reasons.add("气温持平")

    if (windDelta >= 1) reasons.add("风力增至 ${target.windLevel}级")
    else if (windDelta <= -1) reasons.add("风力减弱到 ${target.windLevel}级")
    else reasons.add("${target.windDirection}${target.windLevel}级")

    val reasonSummary = reasons.joinToString(" · ")

    val humorousLine =
      when {
        isColder -> "${targetLabel}体感比${baselineLabel}凉了 ${absPercent}%，$reasonSummary。"
        isWarmer -> "${targetLabel}比${baselineLabel}暖和了 ${absPercent}%，$reasonSummary。"
        else -> "${targetLabel}和${baselineLabel}体感相近，$reasonSummary。"
      }

    return ColdnessComparison(
      headline = headline,
      shortHeadline = shortHeadline,
      posterTitle = posterTitle,
      badgeLabel = badgeLabel,
      deltaPercent = rawPercent,
      apparentDeltaC = apparentDelta,
      tempDeltaC = tempDelta,
      tempDeltaText = tempDeltaText,
      windDeltaLevel = windDelta,
      isColder = isColder,
      isWarmer = isWarmer,
      reasonSummary = reasonSummary,
      humorousLine = humorousLine,
      severityLevel = severity,
    )
  }

  fun generateOutfitAdvice(
    target: DailyWeatherRecord,
    comparison: ColdnessComparison,
    prefs: PersonalPreferences = PersonalPreferences(),
  ): OutfitAdvice {
    val apparent = calcApparentTemp(target, prefs.coldSensitivity)
    val high = target.tempHigh
    val low = target.tempLow

    val (coatTitle, layers, score) =
      when {
        apparent <= 3f || high <= 7 ->
          Triple("穿羽绒服或厚大衣", listOf("长款厚羽绒服", "保暖内搭", "厚实长裤"), 5)
        apparent <= 12f || high <= 15 ->
          Triple("穿厚外套", listOf("防风厚外套", "针织衫或卫衣", "长裤"), 4)
        apparent <= 19f || high <= 22 ->
          Triple("穿风衣或薄外套", listOf("防风夹克/风衣", "长袖T恤", "休闲裤"), 3)
        apparent <= 25f || high <= 28 ->
          Triple("穿长袖或薄开衫", listOf("透气长袖", "薄开衫", "轻薄长裤"), 2)
        else ->
          Triple("穿短袖轻装", listOf("透气短袖", "轻薄夏装"), 1)
      }

    val outdoorSummary =
      when {
        target.skyEnum == SkyCategory.RAIN || target.skyEnum == SkyCategory.SNOW ->
          "有${target.precipitationText.removePrefix("有")}，不太适合长时间户外活动"
        target.windLevel >= 6 ->
          "风力达 ${target.windLevel}级，不建议在风口久留"
        apparent <= 0f ->
          "体感偏冷，户外活动注意防风保暖"
        target.windLevel <= 4 && !target.hasPrecipitation ->
          "天气舒适，适合户外散步与运动"
        else ->
          "风力略明显，适合短时户外活动"
      }

    val umbrellaSummary =
      when {
        target.skyEnum == SkyCategory.SNOW -> "建议带伞并注意防滑"
        target.hasPrecipitation -> "需要带伞（${target.precipitationText.removePrefix("有")}）"
        else -> "无需带伞"
      }

    val importantReminder =
      when {
        target.hasPrecipitation && comparison.isColder ->
          "降温叠加${target.precipitationText.removePrefix("有")}，湿冷感明显，出门务必带伞并裹紧外套。"
        comparison.isColder && target.windLevel >= 4 ->
          "气温走低且伴随 ${target.windLevel}级风，风寒效应比温度计显示更冷，注意护住颈部。"
        comparison.isColder ->
          "体感比前一天明显转凉，别按昨天惯性穿衣，多备一层更稳妥。"
        high - low >= 10 ->
          "昼夜温差高达 ${high - low}°C，早晚寒凉午间温和，建议方便穿脱的叠穿。"
        comparison.isWarmer ->
          "整体回暖舒适，但早晚仍有一丝凉意，晚归记得留一件外衣。"
        else ->
          "天气平稳舒适，按当前穿搭节奏轻松出门即可。"
      }

    return OutfitAdvice(
      title = coatTitle,
      outdoorSummary = outdoorSummary,
      umbrellaSummary = umbrellaSummary,
      importantReminder = importantReminder,
      layers = layers,
      humorousComment = importantReminder,
      accessoryTip = umbrellaSummary,
      warmthScore = score,
      getItQuestion = importantReminder,
      getItReply = "收到，安心出门。",
    )
  }
}
