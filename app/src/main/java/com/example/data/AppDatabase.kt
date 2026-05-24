package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(entities = [AdbConfig::class, HistoryItem::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun adbConfigDao(): AdbConfigDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "adb_controller_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class AdbRepository(private val db: AppDatabase) {
    val configFlow: Flow<AdbConfig?> = db.adbConfigDao().getConfigFlow()
    val historyFlow: Flow<List<HistoryItem>> = db.historyDao().getAllHistory()

    suspend fun getConfig(): AdbConfig? = db.adbConfigDao().getConfig()
    suspend fun saveConfig(config: AdbConfig) = db.adbConfigDao().saveConfig(config)

    suspend fun addHistory(item: HistoryItem) = db.historyDao().addHistory(item)
    suspend fun clearHistory() = db.historyDao().clearHistory()
}
