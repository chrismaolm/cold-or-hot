package com.example.data.remote

import com.example.domain.WeatherAnalyzer
import com.example.model.CityEntity
import com.example.model.CitySearchResult
import com.example.model.DailyWeatherRecord
import com.example.model.SkyCategory
import com.squareup.moshi.Moshi
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request

class ChinaWeatherService {

  private val moshi: Moshi = Moshi.Builder().build()
  private val anyAdapter = moshi.adapter<Any>(Any::class.java)

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .build()

  private val chinaTz: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")

  suspend fun searchCities(query: String): List<CitySearchResult> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      val localMatches = BuiltInCities.searchLocal(trimmed)
      if (trimmed.isEmpty()) return@withContext localMatches

      val remoteMatches =
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://toy1.weather.com.cn/search?cityname=$encoded"
            val request =
              Request.Builder()
                .url(url)
                .header("Referer", "https://www.weather.com.cn/")
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
              if (!response.isSuccessful) return@use emptyList()
              val body = response.body?.string().orEmpty().trim()
              parseChinaWeatherSearch(body)
            }
          }
          .getOrDefault(emptyList())

      val qLower = trimmed.lowercase()
      val merged = LinkedHashMap<String, CitySearchResult>()
      localMatches.forEach { merged.putIfAbsent(it.name, it) }
      remoteMatches.forEach { merged.putIfAbsent(it.name, it) }
      merged.values
        .sortedBy {
          val n = it.name.lowercase()
          when {
            n == qLower -> 0
            n.startsWith(qLower) -> 1
            n.contains(qLower) -> 2
            else -> 3
          }
        }
        .take(20)
        .toList()
    }

  private fun parseChinaWeatherSearch(raw: String): List<CitySearchResult> {
    val startIdx = raw.indexOf('[')
    val endIdx = raw.lastIndexOf(']')
    if (startIdx < 0 || endIdx <= startIdx) return emptyList()
    val arr = parseJsonList(raw.substring(startIdx, endIdx + 1)) ?: return emptyList()
    val results = mutableListOf<CitySearchResult>()
    for (item in arr) {
      val obj = item as? Map<*, *> ?: continue
      val ref = obj.str("ref")
      val parts = ref.split("~")
      if (parts.size < 3) continue
      val code = parts[0].trim()
      // Only include 9-digit Chinese city codes (exclude foreign/spot codes if malformed)
      if (code.length != 9 || !code.all { it.isDigit() }) continue
      val pinyin = parts.getOrNull(3)?.trim().orEmpty().ifEmpty { parts.getOrNull(1)?.trim().orEmpty() }
      val name = parts.getOrNull(2)?.trim().orEmpty()
      val province =
        parts.getOrNull(9)?.trim()?.ifEmpty { null }
          ?: parts.getOrNull(4)?.trim()?.ifEmpty { name }
          ?: name
      val known =
        BuiltInCities.findByCode(code)
          ?: BuiltInCities.all.find {
            it.name == name &&
              (province.contains(it.province) || it.province.contains(province))
          }
      results.add(
        CitySearchResult(
          cityCode = code,
          name = name,
          province = province,
          pinyin = pinyin,
          latitude = known?.latitude ?: 35.8617,
          longitude = known?.longitude ?: 104.1954,
        )
      )
    }
    return results
  }

  data class FetchOutcome(
    val records: List<DailyWeatherRecord>,
    val primarySourceLabel: String,
    val errorNote: String? = null,
  )

  suspend fun resolveCityByLocation(
    lat: Double,
    lon: Double,
    geocoderCity: String?,
    geocoderProvince: String?,
  ): CitySearchResult =
    withContext(Dispatchers.IO) {
      val httpGeo = if (geocoderCity.isNullOrBlank()) fetchHttpReverseGeocode(lat, lon) else null
      val cityLabel = geocoderCity?.takeIf { it.isNotBlank() } ?: httpGeo?.first
      val provinceLabel = geocoderProvince?.takeIf { it.isNotBlank() } ?: httpGeo?.second

      val candidates =
        listOfNotNull(cityLabel, provinceLabel)
          .flatMap { raw ->
            val cleaned =
              raw
                .trim()
                .removeSuffix("特别行政区")
                .removeSuffix("自治区")
                .removeSuffix("市")
                .removeSuffix("区")
                .removeSuffix("县")
                .trim()
            listOf(raw.trim(), cleaned).filter { it.isNotBlank() }
          }
          .distinct()

      for (candidate in candidates) {
        val matches = searchCities(candidate)
        val best =
          matches.firstOrNull { it.name == candidate }
            ?: matches.firstOrNull { it.name.contains(candidate) || candidate.contains(it.name) }
            ?: matches.firstOrNull()
        if (best != null) {
          return@withContext best.copy(latitude = lat, longitude = lon)
        }
      }

      if (lat in 18.0..54.0 && lon in 73.0..135.5) {
        val nearest = BuiltInCities.findNearest(lat, lon)
        if (nearest != null) {
          return@withContext nearest.copy(latitude = lat, longitude = lon)
        }
      }

      val displayName = cityLabel ?: provinceLabel ?: "当前位置"
      val geoCode = "geo_${Math.round(lat * 100)}_${Math.round(lon * 100)}"
      CitySearchResult(
        cityCode = geoCode,
        name = displayName,
        province = provinceLabel ?: displayName,
        latitude = lat,
        longitude = lon,
      )
    }

  private fun fetchHttpReverseGeocode(lat: Double, lon: Double): Pair<String, String>? {
    // 1) BigDataCloud keyless reverse-geocode (fast, Chinese locality support)
    runCatching {
        val url =
          "https://api.bigdatacloud.net/data/reverse-geocode-client" +
            "?latitude=$lat&longitude=$lon&localityLanguage=zh"
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (resp.isSuccessful) {
            val json = parseJsonMap(resp.body?.string().orEmpty()) ?: return@use
            val city = json.str("city").ifBlank { json.str("locality") }
            val province = json.str("principalSubdivision").ifBlank { city }
            if (city.isNotBlank()) return city to province
          }
        }
      }
    // 2) Open-Meteo/Nominatim fallback
    return runCatching {
        val url =
          "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&accept-language=zh-CN"
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@use null
          val json = parseJsonMap(resp.body?.string().orEmpty()) ?: return@use null
          val addr = json.obj("address") ?: return@use null
          val city =
            addr.str("city").ifBlank {
              addr.str("town").ifBlank {
                addr.str("county").ifBlank { addr.str("state") }
              }
            }
          val province = addr.str("state").ifBlank { city }
          if (city.isNotBlank()) city to province else null
        }
      }
      .getOrNull()
  }

  suspend fun fetchCityWeather(city: CityEntity): FetchOutcome =
    withContext(Dispatchers.IO) {
      val resolvedCoords = resolveCoordinatesIfGeneric(city)
      val isChinaCode = !city.cityCode.startsWith("geo_") && city.cityCode.all { it.isDigit() }

      val skDeferredResult: LiveSkData?
      val china1dResult: China1dData?
      val cma7d: List<DailyWeatherRecord>
      val openMeteoDays: List<DailyWeatherRecord>

      coroutineScope {
        val skDeferred =
          async {
            if (isChinaCode) runCatching { fetchChinaSk2d(city.cityCode) }.getOrNull() else null
          }
        val china1dDeferred =
          async {
            if (isChinaCode) runCatching { fetchChina1dData(city.cityCode) }.getOrNull() else null
          }
        val cmaDeferred =
          async {
            if (isChinaCode) {
              runCatching { fetchChina7dForecast(city.cityCode, null) }.getOrDefault(emptyList())
            } else {
              emptyList()
            }
          }
        val openMeteoDeferred =
          async {
            runCatching {
                fetchOpenMeteoHistoryAndForecast(
                  cityCode = city.cityCode,
                  lat = resolvedCoords.first,
                  lon = resolvedCoords.second,
                )
              }
              .getOrDefault(emptyList())
          }
        skDeferredResult = skDeferred.await()
        china1dResult = china1dDeferred.await()
        cma7d = cmaDeferred.await()
        openMeteoDays = openMeteoDeferred.await()
      }

      val todayIso = todayIsoDate()
      val merged = LinkedHashMap<String, DailyWeatherRecord>()
      // Historical & meteorological baseline (mainly used for yesterday + fallback when CMA is absent)
      openMeteoDays.forEach { merged[it.dateIso] = it }

      // Authoritative China Weather Network 7-day forecast
      cma7d.forEachIndexed { idx, cmaRecord ->
        val existing = merged[cmaRecord.dateIso]
        val isToday = cmaRecord.dateIso == todayIso || idx == 0

        // In the evening, 7d HTML drops today's daytime high (<span>), leaving tempHigh == tempLow.
        // Prefer weather1d's official high/low temperature first, never letting mismatched fallback override blindly.
        val resolvedHigh =
          when {
            isToday && china1dResult?.tempHigh != null ->
              maxOf(china1dResult.tempHigh, cmaRecord.tempLow)
            cmaRecord.tempHigh == cmaRecord.tempLow && existing != null ->
              maxOf(existing.tempHigh, cmaRecord.tempLow)
            else -> cmaRecord.tempHigh
          }
        val resolvedLow =
          when {
            isToday && china1dResult?.tempLow != null ->
              minOf(china1dResult.tempLow, resolvedHigh)
            else -> minOf(cmaRecord.tempLow, resolvedHigh)
          }

        // Prioritize rain/snow within authoritative China Weather Network data only
        val prioritizedWeather =
          WeatherAnalyzer.prioritizePrecipitationWeather(
            primary = cmaRecord.weatherText,
            if (isToday) china1dResult?.weatherText else null,
          )
        val hasPrecip = WeatherAnalyzer.hasPrecipitation(prioritizedWeather)
        merged[cmaRecord.dateIso] =
          cmaRecord.copy(
            tempHigh = resolvedHigh,
            tempLow = resolvedLow,
            weatherText = prioritizedWeather,
            skyCategory = WeatherAnalyzer.classifySky(prioritizedWeather).name,
            hasPrecipitation = hasPrecip,
            precipitationText = WeatherAnalyzer.extractPrecipitationLabel(prioritizedWeather),
          )
      }

      // Enrich today with live sk_2d or weather1d observe24h station observation
      val liveTemp = skDeferredResult?.tempCurrent ?: china1dResult?.observeTempCurrent
      val liveWeather =
        skDeferredResult?.weatherText?.takeIf { it.isNotBlank() } ?: china1dResult?.weatherText
      val liveWindDir =
        skDeferredResult?.windDirection?.takeIf { it.isNotBlank() } ?: china1dResult?.observeWindDir
      val liveWindLevel = skDeferredResult?.windLevel ?: china1dResult?.observeWindLevel
      val liveWindText =
        skDeferredResult?.windText?.takeIf { it.isNotBlank() }
          ?: liveWindLevel?.let { "${it}级" }
      val liveHumidity = skDeferredResult?.humidity ?: china1dResult?.observeHumidity

      val currentToday = merged[todayIso]
      if (currentToday != null &&
        (liveTemp != null || liveWeather != null || liveHumidity != null || china1dResult != null)
      ) {
        val prioritizedWeather =
          WeatherAnalyzer.prioritizePrecipitationWeather(
            primary = liveWeather ?: currentToday.weatherText,
            currentToday.weatherText,
          )
        val hasPrecip = WeatherAnalyzer.hasPrecipitation(prioritizedWeather)
        val baseHigh = china1dResult?.tempHigh?.let { maxOf(it, currentToday.tempHigh) } ?: currentToday.tempHigh
        val baseLow = china1dResult?.tempLow?.let { minOf(it, currentToday.tempLow) } ?: currentToday.tempLow
        merged[todayIso] =
          currentToday.copy(
            tempCurrent = liveTemp ?: currentToday.tempCurrent,
            tempHigh = maxOf(baseHigh, liveTemp ?: baseHigh),
            tempLow = minOf(baseLow, liveTemp ?: baseLow),
            weatherText = prioritizedWeather,
            skyCategory = WeatherAnalyzer.classifySky(prioritizedWeather).name,
            windDirection = liveWindDir ?: currentToday.windDirection,
            windLevel = liveWindLevel ?: currentToday.windLevel,
            windText = liveWindText ?: currentToday.windText,
            humidity = liveHumidity ?: currentToday.humidity,
            hasPrecipitation = hasPrecip,
            precipitationText = WeatherAnalyzer.extractPrecipitationLabel(prioritizedWeather),
            source = "中国天气网",
            updatedAt = System.currentTimeMillis(),
          )
      }

      val sortedRecords = merged.values.sortedBy { it.dateIso }
      val sourceLabel =
        when {
          cma7d.isNotEmpty() || skDeferredResult != null || china1dResult != null ->
            "中国天气网 (实况与预报)"
          sortedRecords.isNotEmpty() -> "气象数据备份源"
          else -> "暂无网络数据"
        }
      val errorNote =
        if (sortedRecords.isEmpty()) "暂时无法连接中国天气网或气象接口，请检查网络后重试" else null

      FetchOutcome(
        records = sortedRecords,
        primarySourceLabel = sourceLabel,
        errorNote = errorNote,
      )
    }

  private fun normalizeRegionName(raw: String): String {
    return raw
      .trim()
      .removeSuffix("特别行政区")
      .removeSuffix("自治区")
      .removeSuffix("省")
      .removeSuffix("市")
      .removeSuffix("地区")
      .removeSuffix("县")
      .removeSuffix("区")
      .trim()
  }

  private fun resolveCoordinatesIfGeneric(city: CityEntity): Pair<Double, Double> {
    val builtIn = BuiltInCities.findByCode(city.cityCode)
    if (builtIn != null) return builtIn.latitude to builtIn.longitude

    val isPlaceholderCoords =
      kotlin.math.abs(city.latitude - 35.8617) < 0.01 &&
        kotlin.math.abs(city.longitude - 104.1954) < 0.01
    if (!isPlaceholderCoords) {
      return city.latitude to city.longitude
    }

    val provNorm = normalizeRegionName(city.province)
    val nameClean = city.name.trim()

    // 1) Open-Meteo Geocoding restricted to China (countryCode=CN) and matched by province
    runCatching {
        val candidatesToTry =
          listOf(nameClean, "${nameClean}市", "${nameClean}县").distinct()
        for (q in candidatesToTry) {
          val encoded = URLEncoder.encode(q, "UTF-8")
          val url =
            "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=20&language=zh&format=json&countryCode=CN"
          val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
          client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            val results = parseJsonMap(body)?.arr("results") ?: continue
            var bestFallback: Pair<Double, Double>? = null
            for (rawItem in results) {
              val item = rawItem as? Map<*, *> ?: continue
              if (item.str("country_code") != "CN") continue
              val lat = item.dbl("latitude") ?: continue
              val lon = item.dbl("longitude") ?: continue
              val admin1 = normalizeRegionName(item.str("admin1"))
              val admin2 = normalizeRegionName(item.str("admin2"))
              if (provNorm.isNotEmpty() &&
                (admin1 == provNorm || admin1.contains(provNorm) || provNorm.contains(admin1) ||
                  admin2 == provNorm || admin2.contains(provNorm))
              ) {
                return lat to lon
              }
              if (bestFallback == null && provNorm.isEmpty()) {
                bestFallback = lat to lon
              }
            }
            if (bestFallback != null) return bestFallback
          }
        }
      }

    // 2) Nominatim search with Province + City in China (accurately resolves counties like 河南光山)
    runCatching {
        val qText = if (provNorm.isNotEmpty() && provNorm != normalizeRegionName(nameClean)) {
          "${city.province} $nameClean"
        } else {
          nameClean
        }
        val encoded = URLEncoder.encode(qText, "UTF-8")
        val url =
          "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&limit=5&countrycodes=cn&accept-language=zh-CN"
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@use
          val arr = parseJsonList(resp.body?.string().orEmpty()) ?: return@use
          for (rawObj in arr) {
            val obj = rawObj as? Map<*, *> ?: continue
            val display = obj.str("display_name")
            val lat = obj.str("lat").toDoubleOrNull() ?: continue
            val lon = obj.str("lon").toDoubleOrNull() ?: continue
            if (provNorm.isEmpty() || display.contains(provNorm)) {
              return lat to lon
            }
          }
          val first = arr.firstOrNull() as? Map<*, *>
          val lat = first?.str("lat")?.toDoubleOrNull()
          val lon = first?.str("lon")?.toDoubleOrNull()
          if (lat != null && lon != null) return lat to lon
        }
      }

    val cityByName =
      BuiltInCities.all.find {
        it.name == nameClean &&
          (provNorm.isEmpty() || normalizeRegionName(it.province) == provNorm)
      }
    return if (cityByName != null) {
      cityByName.latitude to cityByName.longitude
    } else {
      34.7466 to 113.6253
    }
  }

  private data class LiveSkData(
    val tempCurrent: Int?,
    val weatherText: String,
    val windDirection: String,
    val windLevel: Int?,
    val windText: String,
    val humidity: Int?,
  )

  private data class China1dData(
    val tempHigh: Int?,
    val tempLow: Int?,
    val weatherText: String?,
    val observeTempCurrent: Int?,
    val observeWindDir: String?,
    val observeWindLevel: Int?,
    val observeHumidity: Int?,
  )

  private fun fetchChina1dData(cityCode: String): China1dData? {
    val url = "https://www.weather.com.cn/weather1d/$cityCode.shtml?_=${System.currentTimeMillis()}"
    val request =
      Request.Builder()
        .url(url)
        .cacheControl(CacheControl.FORCE_NETWORK)
        .header("Referer", "https://www.weather.com.cn/")
        .header("User-Agent", USER_AGENT)
        .build()
    val html =
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return null
        response.body?.string().orEmpty()
      }
    if (html.isBlank()) return null

    // Parse hidden_title e.g. "12月15日20时 周二  多云  -4/2°C" or "12月15日20时 周二  小雪转多云  -3/1°C"
    val hiddenTitle =
      Regex("""id="hidden_title"\s+value="([^"]+)"""").find(html)?.groupValues?.get(1).orEmpty()
    val tempPairMatch = Regex("""(-?\d+)\s*/\s*(-?\d+)\s*°?C?""").find(hiddenTitle)
    val t1 = tempPairMatch?.groupValues?.get(1)?.toIntOrNull()
    val t2 = tempPairMatch?.groupValues?.get(2)?.toIntOrNull()
    val high = if (t1 != null && t2 != null) maxOf(t1, t2) else null
    val low = if (t1 != null && t2 != null) minOf(t1, t2) else null
    val weatherText =
      hiddenTitle
        .replace(Regex("""^\d+月\d+日\d+时\s*\S*\s*"""), "")
        .replace(Regex("""-?\d+\s*/\s*-?\d+.*$"""), "")
        .trim()
        .takeIf { it.isNotEmpty() }

    // Parse observe24h_data latest hourly station observation as live fallback
    var obsTemp: Int? = null
    var obsWindDir: String? = null
    var obsWindLevel: Int? = null
    var obsHumidity: Int? = null
    val obsJsonStr =
      Regex("""var observe24h_data\s*=\s*(\{.*?\});""", RegexOption.DOT_MATCHES_ALL)
        .find(html)
        ?.groupValues
        ?.get(1)
    if (!obsJsonStr.isNullOrBlank()) {
      runCatching {
        val od2 = parseJsonMap(obsJsonStr)?.obj("od")?.arr("od2")
        val latest = od2?.firstOrNull() as? Map<*, *>
        if (latest != null) {
          obsTemp =
            latest.str("od22").toDoubleOrNull()?.let { kotlin.math.round(it).toInt() }
          obsWindDir = latest.str("od24").trim().takeIf { it.isNotEmpty() }
          obsWindLevel = latest.str("od25").toIntOrNull()
          obsHumidity = latest.str("od27").toIntOrNull()
        }
      }
    }

    return China1dData(
      tempHigh = high,
      tempLow = low,
      weatherText = weatherText,
      observeTempCurrent = obsTemp,
      observeWindDir = obsWindDir,
      observeWindLevel = obsWindLevel,
      observeHumidity = obsHumidity,
    )
  }

  private fun fetchChinaSk2d(cityCode: String): LiveSkData? {
    val url = "https://d1.weather.com.cn/sk_2d/$cityCode.html?_=${System.currentTimeMillis()}"
    val request =
      Request.Builder()
        .url(url)
        .cacheControl(CacheControl.FORCE_NETWORK)
        .header("Referer", "https://www.weather.com.cn/")
        .header("User-Agent", USER_AGENT)
        .build()
    return client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return@use null
      val text = response.body?.string().orEmpty()
      val jsonStart = text.indexOf('{')
      val jsonEnd = text.lastIndexOf('}')
      if (jsonStart < 0 || jsonEnd <= jsonStart) return@use null
      val json = parseJsonMap(text.substring(jsonStart, jsonEnd + 1)) ?: return@use null
      val temp = json.str("temp").toDoubleOrNull()?.let { kotlin.math.round(it).toInt() }
      val weather = json.str("weather")
      val wd = json.str("WD")
      val ws = json.str("WS")
      val sd = json.str("SD").replace("%", "").toIntOrNull()
      LiveSkData(
        tempCurrent = temp,
        weatherText = weather,
        windDirection = wd,
        windLevel = WeatherAnalyzer.parseWindLevel(ws),
        windText = ws,
        humidity = sd,
      )
    }
  }

  private fun fetchChina7dForecast(
    cityCode: String,
    liveSk: LiveSkData?,
  ): List<DailyWeatherRecord> {
    val url = "https://www.weather.com.cn/weather/$cityCode.shtml?_=${System.currentTimeMillis()}"
    val request =
      Request.Builder()
        .url(url)
        .cacheControl(CacheControl.FORCE_NETWORK)
        .header("Referer", "https://www.weather.com.cn/")
        .header("User-Agent", USER_AGENT)
        .build()
    val html =
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return emptyList()
        response.body?.string().orEmpty()
      }
    if (html.isBlank()) return emptyList()

    val ulRegex = Regex("""<ul class="t clearfix">(.*?)</ul>""", RegexOption.DOT_MATCHES_ALL)
    val ulMatch = ulRegex.find(html)?.groupValues?.get(1) ?: return emptyList()

    val liRegex = Regex("""<li class="sky[^"]*">(.*?)</li>""", RegexOption.DOT_MATCHES_ALL)
    val liMatches = liRegex.findAll(ulMatch).toList()
    if (liMatches.isEmpty()) return emptyList()

    val result = mutableListOf<DailyWeatherRecord>()
    val cal = Calendar.getInstance(chinaTz)
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = chinaTz }
    val labelFmt = SimpleDateFormat("MM/dd", Locale.US).apply { timeZone = chinaTz }

    liMatches.forEachIndexed { idx, match ->
      val block = match.groupValues[1]
      val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }
      val dateIso = isoFmt.format(dayCal.time)
      val dateLabel = labelFmt.format(dayCal.time)

      val rawWeatherText =
        Regex("""<p[^>]*class="wea"[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
          .find(block)
          ?.groupValues
          ?.get(1)
          ?.replace(Regex("<[^>]+>"), "")
          ?.trim()
          .orEmpty()
          .ifEmpty { "多云" }
      val weatherText = WeatherAnalyzer.prioritizePrecipitationWeather(rawWeatherText)

      val temBlock =
        Regex("""<p class="tem">(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
          .find(block)
          ?.groupValues
          ?.get(1)
          .orEmpty()
      val spanTemp =
        Regex("""<span>\s*(-?\d+)""").find(temBlock)?.groupValues?.get(1)?.toIntOrNull()
      val iTemp =
        Regex("""<i>\s*(-?\d+)""").find(temBlock)?.groupValues?.get(1)?.toIntOrNull()

      val highTemp = spanTemp ?: iTemp ?: liveSk?.tempCurrent ?: 15
      val lowTemp = iTemp ?: spanTemp ?: (highTemp - 6)

      val winBlock =
        Regex("""<p class="win">(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
          .find(block)
          ?.groupValues
          ?.get(1)
          .orEmpty()
      val windDir =
        Regex("""title="([^"]+)"""").find(winBlock)?.groupValues?.get(1)?.trim().orEmpty()
          .ifEmpty { "微风" }
      val windText =
        Regex("""<i>(.*?)</i>""", RegexOption.DOT_MATCHES_ALL)
          .find(winBlock)
          ?.groupValues
          ?.get(1)
          ?.trim()
          .orEmpty()
          .ifEmpty { "3级" }

      val skyEnum = WeatherAnalyzer.classifySky(weatherText)
      val windLevel = WeatherAnalyzer.parseWindLevel(windText)
      val hasPrecip = WeatherAnalyzer.hasPrecipitation(weatherText)

      result.add(
        DailyWeatherRecord(
          cityCode = cityCode,
          dateIso = dateIso,
          dateLabel = dateLabel,
          tempHigh = maxOf(highTemp, lowTemp),
          tempLow = minOf(highTemp, lowTemp),
          tempCurrent = if (idx == 0) liveSk?.tempCurrent else null,
          skyCategory = skyEnum.name,
          weatherText = weatherText,
          windDirection = windDir,
          windLevel = windLevel,
          windText = windText,
          humidity = if (idx == 0) liveSk?.humidity else null,
          hasPrecipitation = hasPrecip,
          precipitationText = WeatherAnalyzer.extractPrecipitationLabel(weatherText),
          source = "中国天气网",
          updatedAt = System.currentTimeMillis(),
        )
      )
    }
    return result
  }

  private fun fetchOpenMeteoHistoryAndForecast(
    cityCode: String,
    lat: Double,
    lon: Double,
  ): List<DailyWeatherRecord> {
    val url =
      "https://api.open-meteo.com/v1/forecast" +
        "?latitude=$lat&longitude=$lon" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,wind_speed_10m_max,precipitation_sum,rain_sum,snowfall_sum" +
        "&past_days=10&forecast_days=4&timezone=Asia%2FShanghai"
    val request =
      Request.Builder()
        .url(url)
        .cacheControl(CacheControl.FORCE_NETWORK)
        .header("User-Agent", USER_AGENT)
        .build()
    val body =
      client.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        resp.body?.string().orEmpty()
      }
    if (body.isBlank()) return emptyList()

    val root = parseJsonMap(body) ?: return emptyList()
    val daily = root.obj("daily") ?: return emptyList()
    val times = daily.arr("time") ?: return emptyList()
    val codes = daily.arr("weather_code") ?: return emptyList()
    val maxTemps = daily.arr("temperature_2m_max") ?: return emptyList()
    val minTemps = daily.arr("temperature_2m_min") ?: return emptyList()
    val windKmh = daily.arr("wind_speed_10m_max") ?: return emptyList()
    val precip = daily.arr("precipitation_sum")
    val rainArr = daily.arr("rain_sum")
    val snowArr = daily.arr("snowfall_sum")

    val list = mutableListOf<DailyWeatherRecord>()
    for (i in times.indices) {
      val dateIso = times[i]?.toString().orEmpty()
      if (dateIso.length < 10) continue
      val dateLabel = "${dateIso.substring(5, 7)}/${dateIso.substring(8, 10)}"
      val wmo = (codes.getOrNull(i) as? Number)?.toInt() ?: 2
      val tMax = Math.round((maxTemps.getOrNull(i) as? Number)?.toDouble() ?: 15.0).toInt()
      val tMin = Math.round((minTemps.getOrNull(i) as? Number)?.toDouble() ?: 5.0).toInt()
      val kmh = (windKmh.getOrNull(i) as? Number)?.toDouble() ?: 12.0
      val pSum = (precip?.getOrNull(i) as? Number)?.toDouble() ?: 0.0
      val rainSum = (rainArr?.getOrNull(i) as? Number)?.toDouble() ?: 0.0
      val snowSum = (snowArr?.getOrNull(i) as? Number)?.toDouble() ?: 0.0

      val (skyCat, weatherText) = mapWmoToChinese(wmo, pSum, rainSum, snowSum, tMax, tMin)
      val beaufort = kmhToBeaufort(kmh)
      val hasPrecip = skyCat == SkyCategory.RAIN || skyCat == SkyCategory.SNOW

      list.add(
        DailyWeatherRecord(
          cityCode = cityCode,
          dateIso = dateIso,
          dateLabel = dateLabel,
          tempHigh = maxOf(tMax, tMin),
          tempLow = minOf(tMax, tMin),
          tempCurrent = null,
          skyCategory = skyCat.name,
          weatherText = weatherText,
          windDirection = "风向",
          windLevel = beaufort,
          windText = "${beaufort}级",
          humidity = null,
          hasPrecipitation = hasPrecip,
          precipitationText = WeatherAnalyzer.extractPrecipitationLabel(weatherText),
          source = "历史气象观测",
          updatedAt = System.currentTimeMillis(),
        )
      )
    }
    return list
  }

  private fun mapWmoToChinese(
    code: Int,
    precipMm: Double,
    rainMm: Double,
    snowCm: Double,
    tMax: Int,
    tMin: Int,
  ): Pair<SkyCategory, String> {
    if (snowCm >= 0.2 && rainMm >= 0.8) {
      return SkyCategory.SNOW to "雨夹雪"
    }
    if (snowCm >= 0.2) {
      val label = if (snowCm >= 2.0 || precipMm >= 3.0) "中雪" else "小雪"
      return SkyCategory.SNOW to label
    }
    if (rainMm >= 1.0 || (precipMm >= 1.0 && code !in 71..77 && code !in 85..86)) {
      if (tMax <= 1 && tMin <= -2 && code in 71..77) {
        return SkyCategory.SNOW to "小雪"
      }
      val label =
        when {
          code in 95..99 -> "雷阵雨"
          rainMm >= 10.0 || precipMm >= 10.0 -> "大雨"
          rainMm >= 3.0 || precipMm >= 3.0 -> "中雨"
          else -> "小雨"
        }
      return SkyCategory.RAIN to label
    }

    return when (code) {
      0, 1 -> SkyCategory.SUNNY to "晴"
      2 -> SkyCategory.CLOUDY to "多云"
      3, 45, 48 -> SkyCategory.OVERCAST to "阴"
      in 95..99 -> SkyCategory.RAIN to "雷阵雨"
      in 51..67, in 80..82 -> {
        val label =
          when {
            precipMm >= 10.0 -> "大雨"
            precipMm >= 3.0 -> "中雨"
            else -> "小雨"
          }
        SkyCategory.RAIN to label
      }
      in 71..77, 85, 86 -> {
        val label = if (precipMm >= 3.0) "中雪" else "小雪"
        SkyCategory.SNOW to label
      }
      else -> SkyCategory.CLOUDY to "多云"
    }
  }

  private fun kmhToBeaufort(kmh: Double): Int {
    return when {
      kmh < 6 -> 1
      kmh < 12 -> 2
      kmh < 20 -> 3
      kmh < 29 -> 4
      kmh < 39 -> 5
      kmh < 50 -> 6
      kmh < 62 -> 7
      else -> 8
    }
  }

  fun todayIsoDate(): String {
    val cal = Calendar.getInstance(chinaTz)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = chinaTz }.format(cal.time)
  }

  fun offsetIsoDate(offsetDays: Int): String {
    val cal = Calendar.getInstance(chinaTz).apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = chinaTz }.format(cal.time)
  }

  private fun parseJsonMap(raw: String): Map<*, *>? =
    runCatching { anyAdapter.fromJson(raw) as? Map<*, *> }.getOrNull()

  private fun parseJsonList(raw: String): List<*>? =
    runCatching { anyAdapter.fromJson(raw) as? List<*> }.getOrNull()

  private fun Map<*, *>.str(key: String): String = (this[key] as? String).orEmpty()

  private fun Map<*, *>.dbl(key: String): Double? = (this[key] as? Number)?.toDouble()

  private fun Map<*, *>.obj(key: String): Map<*, *>? = this[key] as? Map<*, *>

  private fun Map<*, *>.arr(key: String): List<*>? = this[key] as? List<*>

  companion object {
    private const val USER_AGENT =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
  }
}
