package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.CityEntity
import com.example.model.DailyWeatherRecord

@Database(
  entities = [CityEntity::class, DailyWeatherRecord::class],
  version = 1,
  exportSchema = false,
)
abstract class WeatherDatabase : RoomDatabase() {
  abstract fun weatherDao(): WeatherDao

  companion object {
    @Volatile private var INSTANCE: WeatherDatabase? = null

    fun getInstance(context: Context): WeatherDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                WeatherDatabase::class.java,
                "wencha_weather.db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
