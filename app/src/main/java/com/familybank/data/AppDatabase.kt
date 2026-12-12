package com.familybank.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BankDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(a: AccountEntity)

    @Query("UPDATE accounts SET name = :name WHERE id = :id")
    suspend fun renameAccount(id: String, name: String)

    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :id")
    suspend fun addBalance(id: String, delta: Long)

    @Delete
    suspend fun deleteAccount(a: AccountEntity)

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY createdAt")
    fun accounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun account(id: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY createdAt LIMIT 1")
    suspend fun firstAccount(): AccountEntity?

    @Query("SELECT SUM(balance) FROM accounts WHERE archived = 0")
    fun totalBalance(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTx(t: TransactionEntity)

    @Query("UPDATE transactions SET status = :status WHERE id = :id")
    suspend fun setTxStatus(id: String, status: String)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun tx(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun transactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReq(r: PayReqEntity)

    @Query("UPDATE payment_requests SET status = :status WHERE id = :id")
    suspend fun setReqStatus(id: String, status: String)

    @Query("SELECT * FROM payment_requests WHERE id = :id")
    suspend fun req(id: String): PayReqEntity?

    @Query("SELECT * FROM payment_requests ORDER BY createdAt DESC")
    fun requests(): Flow<List<PayReqEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutbox(o: OutboxEntity)

    @Query("DELETE FROM outbox WHERE refId = :refId")
    suspend fun deleteOutboxByRef(refId: String)

    @Query("SELECT * FROM outbox ORDER BY createdAt")
    suspend fun outbox(): List<OutboxEntity>

    @Query("SELECT * FROM outbox ORDER BY createdAt")
    fun outboxFlow(): Flow<List<OutboxEntity>>

    @Transaction
    suspend fun wipeAll() {
        clearTx()
        clearReqs()
        clearOutbox()
        clearAccounts()
    }

    @Query("DELETE FROM transactions")
    suspend fun clearTx()

    @Query("DELETE FROM payment_requests")
    suspend fun clearReqs()

    @Query("DELETE FROM outbox")
    suspend fun clearOutbox()

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()
}

@Database(
    entities = [AccountEntity::class, TransactionEntity::class, PayReqEntity::class, OutboxEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): BankDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "bank.db")
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
