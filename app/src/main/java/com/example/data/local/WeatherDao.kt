package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.model.CityEntity
import com.example.model.DailyWeatherRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {
  @Query("SELECT * FROM cities ORDER BY isPrimary DESC, addedAt ASC")
  fun observeCities(): Flow<List<CityEntity>>

  @Query("SELECT * FROM cities ORDER BY isPrimary DESC, addedAt ASC")
  suspend fun getAllCitiesOnce(): List<CityEntity>

  @Query("SELECT * FROM cities WHERE cityCode = :cityCode LIMIT 1")
  suspend fun getCityByCode(cityCode: String): CityEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCity(city: CityEntity)

  @Query("UPDATE cities SET isPrimary = 0")
  suspend fun clearPrimaryFlag()

  @Query("UPDATE cities SET isPrimary = 1 WHERE cityCode = :cityCode")
  suspend fun markPrimaryCity(cityCode: String)

  @Transaction
  suspend fun setPrimaryCity(cityCode: String) {
    clearPrimaryFlag()
    markPrimaryCity(cityCode)
  }

  @Query("DELETE FROM cities WHERE cityCode = :cityCode")
  suspend fun deleteCity(cityCode: String)

  @Query("SELECT * FROM daily_weather WHERE cityCode = :cityCode ORDER BY dateIso ASC")
  fun observeDailyHistory(cityCode: String): Flow<List<DailyWeatherRecord>>

  @Query("SELECT * FROM daily_weather WHERE cityCode = :cityCode ORDER BY dateIso ASC")
  suspend fun getDailyHistoryOnce(cityCode: String): List<DailyWeatherRecord>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyRecords(records: List<DailyWeatherRecord>)

  @Query("DELETE FROM daily_weather WHERE cityCode = :cityCode")
  suspend fun deleteDailyHistoryForCity(cityCode: String)
}
