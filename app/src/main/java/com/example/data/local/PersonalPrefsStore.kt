package com.example.data.local

import android.content.Context
import com.example.model.ColdSensitivity
import com.example.model.HumorTone
import com.example.model.OutfitStyle
import com.example.model.PersonalPreferences

class PersonalPrefsStore(context: Context) {
  private val prefs =
    context.applicationContext.getSharedPreferences("wencha_personal_prefs", Context.MODE_PRIVATE)

  fun load(): PersonalPreferences {
    val nick = prefs.getString(KEY_NICKNAME, "天气观察员") ?: "天气观察员"
    val sens =
      runCatching {
          ColdSensitivity.valueOf(
            prefs.getString(KEY_SENSITIVITY, ColdSensitivity.NORMAL.name)
              ?: ColdSensitivity.NORMAL.name
          )
        }
        .getOrDefault(ColdSensitivity.NORMAL)
    val style =
      runCatching {
          OutfitStyle.valueOf(
            prefs.getString(KEY_STYLE, OutfitStyle.LAYERED_COMMUTE.name)
              ?: OutfitStyle.LAYERED_COMMUTE.name
          )
        }
        .getOrDefault(OutfitStyle.LAYERED_COMMUTE)
    val tone =
      runCatching {
          HumorTone.valueOf(prefs.getString(KEY_TONE, HumorTone.WITTY.name) ?: HumorTone.WITTY.name)
        }
        .getOrDefault(HumorTone.WITTY)
    val count = prefs.getInt(KEY_GET_IT_COUNT, 0)
    return PersonalPreferences(
      nickname = nick,
      coldSensitivity = sens,
      outfitStyle = style,
      humorTone = tone,
      getItCount = count,
    )
  }

  fun save(p: PersonalPreferences) {
    prefs
      .edit()
      .putString(KEY_NICKNAME, p.nickname)
      .putString(KEY_SENSITIVITY, p.coldSensitivity.name)
      .putString(KEY_STYLE, p.outfitStyle.name)
      .putString(KEY_TONE, p.humorTone.name)
      .putInt(KEY_GET_IT_COUNT, p.getItCount)
      .apply()
  }

  fun hasCompletedLocationOnboarding(): Boolean =
    prefs.getBoolean(KEY_LOCATION_ONBOARDING_DONE, false)

  fun markLocationOnboardingCompleted() {
    prefs.edit().putBoolean(KEY_LOCATION_ONBOARDING_DONE, true).apply()
  }

  fun getDefaultCityCode(): String? = prefs.getString(KEY_DEFAULT_CITY_CODE, null)

  fun setDefaultCityCode(cityCode: String) {
    prefs.edit().putString(KEY_DEFAULT_CITY_CODE, cityCode).apply()
  }

  companion object {
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_SENSITIVITY = "cold_sensitivity"
    private const val KEY_STYLE = "outfit_style"
    private const val KEY_TONE = "humor_tone"
    private const val KEY_GET_IT_COUNT = "get_it_count"
    private const val KEY_LOCATION_ONBOARDING_DONE = "location_onboarding_done"
    private const val KEY_DEFAULT_CITY_CODE = "default_city_code"
  }
}
