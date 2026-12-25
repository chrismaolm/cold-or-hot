package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SkyCategory(val label: String) {
  SUNNY("晴"),
  CLOUDY("多云"),
  OVERCAST("阴"),
  RAIN("雨"),
  SNOW("雪"),
}

enum class ColdSensitivity(val label: String, val tempOffsetC: Float, val desc: String) {
  SENSITIVE("比较怕冷", -2.0f, "提前预警降温"),
  NORMAL("正常体质", 0.0f, "标准体感研判"),
  TOUGH("抗冻体质", 2.0f, "耐寒标准"),
}

enum class OutfitStyle(val label: String, val desc: String) {
  WARM_PRACTICAL("实用保暖", "保暖优先"),
  LAYERED_COMMUTE("通勤叠穿", "方便穿脱"),
  LIGHT_MINIMAL("极简轻便", "轻薄利落"),
}

enum class HumorTone(val label: String) {
  WITTY("简洁犀利"),
  GENTLE("温柔提醒"),
}

data class PersonalPreferences(
  val nickname: String = "天气观察员",
  val coldSensitivity: ColdSensitivity = ColdSensitivity.NORMAL,
  val outfitStyle: OutfitStyle = OutfitStyle.LAYERED_COMMUTE,
  val humorTone: HumorTone = HumorTone.WITTY,
  val getItCount: Int = 0,
)

@Entity(tableName = "cities")
data class CityEntity(
  @PrimaryKey val cityCode: String,
  val name: String,
  val province: String,
  val latitude: Double,
  val longitude: Double,
  val isPrimary: Boolean = false,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_weather", primaryKeys = ["cityCode", "dateIso"])
data class DailyWeatherRecord(
  val cityCode: String,
  val dateIso: String,
  val dateLabel: String,
  val tempHigh: Int,
  val tempLow: Int,
  val tempCurrent: Int? = null,
  val skyCategory: String,
  val weatherText: String,
  val windDirection: String,
  val windLevel: Int,
  val windText: String,
  val humidity: Int? = null,
  val hasPrecipitation: Boolean = false,
  val precipitationText: String = "无雨雪",
  val source: String = "中国天气网",
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val skyEnum: SkyCategory
    get() = runCatching { SkyCategory.valueOf(skyCategory) }.getOrDefault(SkyCategory.CLOUDY)

  val avgTemp: Float
    get() = (tempHigh + tempLow) / 2f

  val displayTemp: Int
    get() = tempCurrent ?: ((tempHigh + tempLow) / 2)
}

data class CitySearchResult(
  val cityCode: String,
  val name: String,
  val province: String,
  val pinyin: String = "",
  val latitude: Double = 39.9042,
  val longitude: Double = 116.4074,
)

data class ColdnessComparison(
  val headline: String, // e.g., "今天比昨天更冷" or "明天比今天更冷"
  val shortHeadline: String,
  val posterTitle: String,
  val badgeLabel: String,
  val deltaPercent: Int,
  val apparentDeltaC: Float,
  val tempDeltaC: Int, // e.g., -5 or +3
  val tempDeltaText: String, // e.g., "↓ 5°C" or "↑ 3°C" or "持平"
  val windDeltaLevel: Int,
  val isColder: Boolean,
  val isWarmer: Boolean,
  val reasonSummary: String,
  val humorousLine: String,
  val severityLevel: Int,
)

data class OutfitAdvice(
  val title: String, // e.g., "建议穿厚外套"
  val outdoorSummary: String, // e.g., "适合户外活动"
  val umbrellaSummary: String, // e.g., "无需带伞" / "建议随身带伞"
  val importantReminder: String, // 一句最重要的出行提醒
  val layers: List<String>,
  val humorousComment: String,
  val accessoryTip: String,
  val warmthScore: Int,
  val getItQuestion: String,
  val getItReply: String,
)

data class WeatherDashboardState(
  val city: CityEntity,
  val today: DailyWeatherRecord,
  val yesterday: DailyWeatherRecord?,
  val tomorrow: DailyWeatherRecord?,
  val todayApparentTempC: Int,
  val tomorrowApparentTempC: Int,
  val tomorrowVsToday: ColdnessComparison,
  val todayVsYesterday: ColdnessComparison,
  val outfitForToday: OutfitAdvice,
  val outfitForTomorrow: OutfitAdvice,
  val dataSourceLabel: String,
  val lastUpdatedText: String,
)
