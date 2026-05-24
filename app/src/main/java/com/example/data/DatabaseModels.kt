package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "adb_config")
data class AdbConfig(
    @PrimaryKey val id: Int = 1,
    val ipAddress: String,
    val port: Int,
    val command: String,
    val autoRunOnLaunch: Boolean = true
)

@Entity(tableName = "adb_history")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ip: String,
    val port: Int,
    val command: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String, // "SUCCESS", "FAILED"
    val output: String
)

@Dao
interface AdbConfigDao {
    @Query("SELECT * FROM adb_config WHERE id = 1 LIMIT 1")
    fun getConfigFlow(): Flow<AdbConfig?>

    @Query("SELECT * FROM adb_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): AdbConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: AdbConfig)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM adb_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<HistoryItem>>

    @Insert
    suspend fun addHistory(item: HistoryItem)

    @Query("DELETE FROM adb_history")
    suspend fun clearHistory()
}
