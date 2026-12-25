package com.example

import com.example.domain.WeatherAnalyzer
import com.example.model.DailyWeatherRecord
import com.example.model.SkyCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherAnalyzerTest {

  @Test
  fun tomorrowColderAndWindierProducesNegativePercentAndOutfit() {
    val today =
      DailyWeatherRecord(
        cityCode = "101010100",
        dateIso = "2026-12-14",
        dateLabel = "12/14",
        tempHigh = 10,
        tempLow = 2,
        skyCategory = SkyCategory.SUNNY.name,
        weatherText = "晴",
        windDirection = "南风",
        windLevel = 2,
        windText = "2级",
        hasPrecipitation = false,
        precipitationText = "无雨雪",
      )

    val tomorrow =
      DailyWeatherRecord(
        cityCode = "101010100",
        dateIso = "2026-12-15",
        dateLabel = "12/15",
        tempHigh = 4,
        tempLow = -4,
        skyCategory = SkyCategory.OVERCAST.name,
        weatherText = "阴",
        windDirection = "北风",
        windLevel = 5,
        windText = "4-5级",
        hasPrecipitation = false,
        precipitationText = "无雨雪",
      )

    val cmp = WeatherAnalyzer.compareWeather(tomorrow, today, "明天", "今天")
    assertTrue("Expected tomorrow to be colder", cmp.isColder)
    assertTrue("Expected negative delta percent", cmp.deltaPercent < -20)
    assertTrue(cmp.headline.startsWith("明天比今天冷 "))
    assertTrue(cmp.headline.endsWith("%"))
    assertEquals("↓ 6°C", cmp.tempDeltaText)

    val cmpToday = WeatherAnalyzer.compareWeather(today, tomorrow, "今天", "昨天")
    assertTrue("Expected today to be warmer", cmpToday.isWarmer)
    assertTrue(cmpToday.headline.startsWith("今天比昨天暖 "))
    assertTrue(cmpToday.headline.endsWith("%"))

    val outfit = WeatherAnalyzer.generateOutfitAdvice(tomorrow, cmp)
    assertTrue(outfit.layers.isNotEmpty())
    assertTrue(outfit.warmthScore >= 4)
  }

  @Test
  fun parsesWindLevelAndSkyConditionCorrectly() {
    assertEquals(4, WeatherAnalyzer.parseWindLevel("3-4级"))
    assertEquals(2, WeatherAnalyzer.parseWindLevel("<3级"))
    assertEquals(SkyCategory.RAIN, WeatherAnalyzer.classifySky("多云转小雨"))
    assertEquals(SkyCategory.SNOW, WeatherAnalyzer.classifySky("雨夹雪"))
    assertEquals("有小雨", WeatherAnalyzer.extractPrecipitationLabel("阴转小雨"))
    assertEquals("无雨雪", WeatherAnalyzer.extractPrecipitationLabel("晴转多云"))
  }

  @Test
  fun prioritizesRainAndSnowAcrossSourcesAndCompoundText() {
    assertEquals("小雨", WeatherAnalyzer.prioritizePrecipitationWeather("晴转小雨"))
    assertEquals("雨夹雪", WeatherAnalyzer.prioritizePrecipitationWeather("阴转雨夹雪"))
    assertEquals("雷阵雨", WeatherAnalyzer.prioritizePrecipitationWeather("雷阵雨转多云"))
    assertEquals("晴转多云", WeatherAnalyzer.prioritizePrecipitationWeather("晴转多云"))
    assertEquals("中雪", WeatherAnalyzer.prioritizePrecipitationWeather("晴", "多云转中雪"))
    assertEquals("阵雨", WeatherAnalyzer.prioritizePrecipitationWeather("多云", "阵雨"))
  }
}
