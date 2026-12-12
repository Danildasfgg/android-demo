package com.focusgarden.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startEpochMs: Long,
    val minutes: Int,
    val phase: String,
)

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey val itemId: String,
    val boughtAt: Long,
)

@Dao
interface GardenDao {
    @Query("SELECT * FROM sessions ORDER BY startEpochMs DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Insert
    suspend fun insertSession(session: SessionEntity)

    @Query("SELECT * FROM purchases")
    fun observePurchases(): Flow<List<PurchaseEntity>>

    @Insert
    suspend fun insertPurchase(purchase: PurchaseEntity)
}

@Database(entities = [SessionEntity::class, PurchaseEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): GardenDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: androidx.room.Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "focus_garden.db"
            ).build().also { instance = it }
        }
    }
}
