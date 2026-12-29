package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "speed_tests")
data class SpeedTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val downloadMbps: Float,
    val uploadMbps: Float,
    val pingMs: Float,
    val jitterMs: Float,
    val stabilityPercent: Int,
    val networkType: String,
    val operatorName: String,
    val signalDbm: Int?
)

@Entity(tableName = "engine_events")
data class EngineEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val severity: String,
    val titleEn: String,
    val titleAr: String,
    val detailEn: String,
    val detailAr: String,
    val networkType: String,
    val signalDbm: Int?
)

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_tests ORDER BY timestampMs DESC LIMIT 50")
    fun observeHistory(): Flow<List<SpeedTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: SpeedTestEntity)

    @Query("DELETE FROM speed_tests WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM speed_tests")
    suspend fun clearAll()
}

@Dao
interface EngineEventDao {
    @Query("SELECT * FROM engine_events ORDER BY timestampMs DESC LIMIT 80")
    fun observeEvents(): Flow<List<EngineEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: EngineEventEntity)

    @Query("DELETE FROM engine_events")
    suspend fun clearAll()
}

@Database(
    entities = [SpeedTestEntity::class, EngineEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NexoraDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao
    abstract fun engineEventDao(): EngineEventDao

    companion object {
        @Volatile
        private var INSTANCE: NexoraDatabase? = null

        fun getInstance(context: Context): NexoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexoraDatabase::class.java,
                    "nexora_diagnostics.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
