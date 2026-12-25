package com.example.data.remote

import com.example.model.CityEntity
import com.example.model.CitySearchResult

object BuiltInCities {
  val all: List<CitySearchResult> = listOf(
    CitySearchResult("101010100", "北京", "北京", "beijing", 39.9042, 116.4074),
    CitySearchResult("101020100", "上海", "上海", "shanghai", 31.2304, 121.4737),
    CitySearchResult("101280101", "广州", "广东", "guangzhou", 23.1291, 113.2644),
    CitySearchResult("101280601", "深圳", "广东", "shenzhen", 22.5431, 114.0579),
    CitySearchResult("101210101", "杭州", "浙江", "hangzhou", 30.2741, 120.1551),
    CitySearchResult("101190101", "南京", "江苏", "nanjing", 32.0603, 118.7969),
    CitySearchResult("101270101", "成都", "四川", "chengdu", 30.5728, 104.0668),
    CitySearchResult("101040100", "重庆", "重庆", "chongqing", 29.5630, 106.5516),
    CitySearchResult("101200101", "武汉", "湖北", "wuhan", 30.5928, 114.3055),
    CitySearchResult("101110101", "西安", "陕西", "xian", 34.3416, 108.9398),
    CitySearchResult("101030100", "天津", "天津", "tianjin", 39.3434, 117.3616),
    CitySearchResult("101190401", "苏州", "江苏", "suzhou", 31.2990, 120.5853),
    CitySearchResult("101250101", "长沙", "湖南", "changsha", 28.2282, 112.9388),
    CitySearchResult("101180101", "郑州", "河南", "zhengzhou", 34.7466, 113.6253),
    CitySearchResult("101120201", "青岛", "山东", "qingdao", 36.0671, 120.3826),
    CitySearchResult("101120101", "济南", "山东", "jinan", 36.6512, 117.1201),
    CitySearchResult("101070101", "沈阳", "辽宁", "shenyang", 41.8057, 123.4315),
    CitySearchResult("101070201", "大连", "辽宁", "dalian", 38.9140, 121.6147),
    CitySearchResult("101050101", "哈尔滨", "黑龙江", "haerbin", 45.8038, 126.5349),
    CitySearchResult("101060101", "长春", "吉林", "changchun", 43.8171, 125.3235),
    CitySearchResult("101230201", "厦门", "福建", "xiamen", 24.4798, 118.0894),
    CitySearchResult("101230101", "福州", "福建", "fuzhou", 26.0745, 119.2965),
    CitySearchResult("101210401", "宁波", "浙江", "ningbo", 29.8683, 121.5440),
    CitySearchResult("101220101", "合肥", "安徽", "hefei", 31.8206, 117.2272),
    CitySearchResult("101240101", "南昌", "江西", "nanchang", 28.6829, 115.8582),
    CitySearchResult("101090101", "石家庄", "河北", "shijiazhuang", 38.0428, 114.5149),
    CitySearchResult("101100101", "太原", "山西", "taiyuan", 37.8706, 112.5489),
    CitySearchResult("101290101", "昆明", "云南", "kunming", 24.8801, 102.8329),
    CitySearchResult("101260101", "贵阳", "贵州", "guiyang", 26.6470, 106.6302),
    CitySearchResult("101300101", "南宁", "广西", "nanning", 22.8170, 108.3665),
    CitySearchResult("101310101", "海口", "海南", "haikou", 20.0440, 110.1983),
    CitySearchResult("101310201", "三亚", "海南", "sanya", 18.2528, 109.5119),
    CitySearchResult("101160101", "兰州", "甘肃", "lanzhou", 36.0611, 103.8343),
    CitySearchResult("101150101", "西宁", "青海", "xining", 36.6171, 101.7782),
    CitySearchResult("101170101", "银川", "宁夏", "yinchuan", 38.4872, 106.2309),
    CitySearchResult("101080101", "呼和浩特", "内蒙古", "huhehaote", 40.8426, 111.7492),
    CitySearchResult("101140101", "拉萨", "西藏", "lasa", 29.6500, 91.1000),
    CitySearchResult("101130101", "乌鲁木齐", "新疆", "wulumuqi", 43.8256, 87.6168),
    CitySearchResult("101190201", "无锡", "江苏", "wuxi", 31.4912, 120.3119),
    CitySearchResult("101210701", "温州", "浙江", "wenzhou", 27.9938, 120.6994),
    CitySearchResult("101280701", "珠海", "广东", "zhuhai", 22.2707, 113.5767),
    CitySearchResult("101280800", "佛山", "广东", "foshan", 23.0215, 113.1214),
    CitySearchResult("101281601", "东莞", "广东", "dongguan", 23.0207, 113.7518),
    CitySearchResult("101191101", "常州", "江苏", "changzhou", 31.8112, 119.9741),
    CitySearchResult("101190501", "南通", "江苏", "nantong", 31.9802, 120.8943),
    CitySearchResult("101120501", "烟台", "山东", "yantai", 37.4638, 121.4479),
    CitySearchResult("101230501", "泉州", "福建", "quanzhou", 24.8741, 118.6757),
    CitySearchResult("101180901", "洛阳", "河南", "luoyang", 34.6197, 112.4540),
    CitySearchResult("101271901", "绵阳", "四川", "mianyang", 31.4675, 104.6796),
    CitySearchResult("101200901", "宜昌", "湖北", "yichang", 30.6919, 111.2865),
  )

  fun defaultCity(): CityEntity =
    all.first().let {
      CityEntity(
        cityCode = it.cityCode,
        name = it.name,
        province = it.province,
        latitude = it.latitude,
        longitude = it.longitude,
        isPrimary = true,
      )
    }

  fun findByCode(cityCode: String): CitySearchResult? = all.find { it.cityCode == cityCode }

  fun findByName(name: String): CitySearchResult? =
    all.find { it.name == name || name.contains(it.name) || it.name.contains(name) }

  fun searchLocal(query: String): List<CitySearchResult> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return all.take(12)
    return all
      .filter {
        it.name.lowercase().contains(q) ||
          it.province.lowercase().contains(q) ||
          it.pinyin.lowercase().contains(q)
      }
      .sortedBy {
        val nameLower = it.name.lowercase()
        when {
          nameLower == q || it.pinyin.lowercase() == q -> 0
          nameLower.startsWith(q) || it.pinyin.lowercase().startsWith(q) -> 1
          nameLower.contains(q) -> 2
          else -> 3
        }
      }
  }

  fun findNearest(lat: Double, lon: Double, maxDistanceKm: Double = 140.0): CitySearchResult? {
    var best: CitySearchResult? = null
    var bestDist = Double.MAX_VALUE
    for (city in all) {
      val d = haversineKm(lat, lon, city.latitude, city.longitude)
      if (d < bestDist) {
        bestDist = d
        best = city
      }
    }
    return if (bestDist <= maxDistanceKm) best else null
  }

  private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
        kotlin.math.cos(Math.toRadians(lat1)) *
          kotlin.math.cos(Math.toRadians(lat2)) *
          kotlin.math.sin(dLon / 2) *
          kotlin.math.sin(dLon / 2)
    return 2 * r * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
  }
}
