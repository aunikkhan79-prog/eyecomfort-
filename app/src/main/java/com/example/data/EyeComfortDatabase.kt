package com.example.data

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

@Entity(tableName = "app_mode_rules")
data class AppModeRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val modeId: String,
    val enabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "relax_session_logs")
data class RelaxSessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sessionType: String, // "relax_break", "distance_check", "rule_2020"
    val durationSeconds: Int,
    val completedAt: Long = System.currentTimeMillis(),
)

@Dao
interface EyeComfortDao {
    @Query("SELECT * FROM app_mode_rules ORDER BY appLabel ASC")
    fun observeAppRules(): Flow<List<AppModeRuleEntity>>

    @Query("SELECT * FROM app_mode_rules WHERE enabled = 1")
    suspend fun getEnabledAppRules(): List<AppModeRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRule(rule: AppModeRuleEntity)

    @Query("DELETE FROM app_mode_rules WHERE packageName = :packageName")
    suspend fun deleteAppRule(packageName: String)

    @Query("SELECT * FROM relax_session_logs ORDER BY completedAt DESC LIMIT 30")
    fun observeRecentSessions(): Flow<List<RelaxSessionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionLog(log: RelaxSessionLogEntity)

    @Query("SELECT COUNT(*) FROM relax_session_logs WHERE completedAt >= :sinceMillis")
    fun observeSessionCountSince(sinceMillis: Long): Flow<Int>
}

@Database(
    entities = [AppModeRuleEntity::class, RelaxSessionLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class EyeComfortDatabase : RoomDatabase() {
    abstract fun eyeComfortDao(): EyeComfortDao

    companion object {
        @Volatile
        private var INSTANCE: EyeComfortDatabase? = null

        fun getInstance(context: Context): EyeComfortDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EyeComfortDatabase::class.java,
                    "eye_comfort_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
