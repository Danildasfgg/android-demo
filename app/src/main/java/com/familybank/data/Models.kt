package com.familybank.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val balance: Long,
    val createdAt: Long,
    val archived: Boolean = false
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val type: String,
    val accountId: String,
    val toAccountId: String?,
    val amount: Long,
    val phone: String?,
    val note: String?,
    val status: String
) {
    companion object {
        const val IN = "IN"
        const val OUT = "OUT"
        const val INTERNAL = "INTERNAL"
        const val CONFIRMED = "CONFIRMED"
        const val PENDING = "PENDING"
    }
}

@Entity(tableName = "payment_requests")
data class PayReqEntity(
    @PrimaryKey val id: String,
    val amount: Long,
    val phone: String,
    val note: String?,
    val status: String,
    val incoming: Boolean,
    val createdAt: Long
) {
    companion object {
        const val WAITING = "WAITING"
        const val PAID = "PAID"
        const val DECLINED = "DECLINED"
    }
}

@Entity(tableName = "outbox")
data class OutboxEntity(
    @PrimaryKey val id: String,
    val toPhone: String,
    val payload: String,
    val refId: String,
    val createdAt: Long
)
