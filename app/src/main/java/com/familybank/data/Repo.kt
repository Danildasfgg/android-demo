package com.familybank.data

import com.familybank.sync.Msg
import com.familybank.sync.SyncManager
import com.familybank.sync.msgJson
import kotlinx.serialization.encodeToString
import java.util.UUID

class BankRepo(private val dao: BankDao, private val prefs: Prefs) {

    var sync: SyncManager? = null

    private suspend fun me(): String = prefs.myPhone()

    private fun now(): Long = System.currentTimeMillis()

    fun accounts() = dao.accounts()
    fun totalBalance() = dao.totalBalance()
    fun transactions() = dao.transactions()
    fun requests() = dao.requests()
    fun outbox() = dao.outboxFlow()

    suspend fun createAccount(name: String) {
        dao.insertAccount(
            AccountEntity(UUID.randomUUID().toString(), name.ifBlank { "Счёт" }, 0, now())
        )
    }

    suspend fun renameAccount(id: String, name: String) = dao.renameAccount(id, name)

    suspend fun deleteAccount(id: String): Boolean {
        val acc = dao.account(id) ?: return false
        if (acc.balance != 0L) return false
        dao.deleteAccount(acc)
        return true
    }

    suspend fun internalTransfer(fromId: String, toId: String, amount: Long, note: String?): Boolean {
        if (amount <= 0 || fromId == toId) return false
        val from = dao.account(fromId) ?: return false
        val to = dao.account(toId) ?: return false
        if (from.balance < amount) return false
        dao.addBalance(from.id, -amount)
        dao.addBalance(to.id, amount)
        dao.insertTx(
            TransactionEntity(
                UUID.randomUUID().toString(), now(), TransactionEntity.INTERNAL,
                from.id, to.id, amount, null, note, TransactionEntity.CONFIRMED
            )
        )
        return true
    }

    suspend fun sendTransfer(fromId: String, toPhone: String, amount: Long, note: String?): Boolean {
        if (amount <= 0 || toPhone.isBlank()) return false
        val from = dao.account(fromId) ?: return false
        if (from.balance < amount) return false
        val id = UUID.randomUUID().toString()
        dao.addBalance(from.id, -amount)
        dao.insertTx(
            TransactionEntity(
                id, now(), TransactionEntity.OUT, from.id, null,
                amount, toPhone, note, TransactionEntity.PENDING
            )
        )
        dao.insertOutbox(
            OutboxEntity(
                UUID.randomUUID().toString(), toPhone,
                msgJson.encodeToString(
                    Msg.serializer(),
                    Msg.Transfer(id, me(), toPhone, amount, note, now())
                ),
                id, now()
            )
        )
        sync?.flush()
        return true
    }

    suspend fun createPayReq(amount: Long, toPhone: String, note: String?): Boolean {
        if (amount <= 0 || toPhone.isBlank()) return false
        val id = UUID.randomUUID().toString()
        dao.insertReq(PayReqEntity(id, amount, toPhone, note, PayReqEntity.WAITING, false, now()))
        dao.insertOutbox(
            OutboxEntity(
                UUID.randomUUID().toString(), toPhone,
                msgJson.encodeToString(
                    Msg.serializer(),
                    Msg.PayReq(id, me(), toPhone, amount, note, now())
                ),
                id, now()
            )
        )
        sync?.flush()
        return true
    }

    suspend fun receiveTransfer(m: Msg.Transfer) {
        if (dao.tx(m.id) != null) return
        val target = receiveAccount() ?: return
        dao.addBalance(target.id, m.amount)
        dao.insertTx(
            TransactionEntity(
                m.id, m.timestamp, TransactionEntity.IN, target.id, null,
                m.amount, m.fromPhone, m.note, TransactionEntity.CONFIRMED
            )
        )
    }

    suspend fun receivePayReq(m: Msg.PayReq) {
        if (dao.req(m.id) != null) return
        dao.insertReq(PayReqEntity(m.id, m.amount, m.fromPhone, m.note, PayReqEntity.WAITING, true, m.timestamp))
    }

    suspend fun answerPayReq(req: PayReqEntity, accept: Boolean): Boolean {
        if (accept) {
            val acc = receiveAccount() ?: return false
            if (acc.balance < req.amount) return false
            val id = UUID.randomUUID().toString()
            dao.addBalance(acc.id, -req.amount)
            dao.insertTx(
                TransactionEntity(
                    id, now(), TransactionEntity.OUT, acc.id, null,
                    req.amount, req.phone, req.note, TransactionEntity.PENDING
                )
            )
            dao.insertOutbox(
                OutboxEntity(
                    UUID.randomUUID().toString(), req.phone,
                    msgJson.encodeToString(
                        Msg.serializer(),
                        Msg.Transfer(id, me(), req.phone, req.amount, req.note, now())
                    ),
                    id, now()
                )
            )
            dao.setReqStatus(req.id, PayReqEntity.PAID)
        } else {
            dao.setReqStatus(req.id, PayReqEntity.DECLINED)
        }
        dao.insertOutbox(
            OutboxEntity(
                UUID.randomUUID().toString(), req.phone,
                msgJson.encodeToString(
                    Msg.serializer(),
                    Msg.PayResp(UUID.randomUUID().toString(), me(), req.id, accept)
                ),
                UUID.randomUUID().toString(), now()
            )
        )
        sync?.flush()
        return true
    }

    suspend fun adminCredit(accountId: String, amount: Long, note: String?): Boolean {
        if (amount <= 0) return false
        val acc = dao.account(accountId) ?: return false
        dao.addBalance(acc.id, amount)
        dao.insertTx(
            TransactionEntity(
                UUID.randomUUID().toString(), now(), TransactionEntity.IN,
                acc.id, null, amount, null, note ?: "Пополнение (админ)", TransactionEntity.CONFIRMED
            )
        )
        return true
    }

    suspend fun cancelPayReq(id: String) = dao.setReqStatus(id, PayReqEntity.DECLINED)

    suspend fun onPayResp(m: Msg.PayResp) {
        val req = dao.req(m.refId) ?: return
        if (req.status != PayReqEntity.WAITING) return
        dao.setReqStatus(m.refId, if (m.accepted) PayReqEntity.PAID else PayReqEntity.DECLINED)
    }

    suspend fun onAck(m: Msg.Ack) {
        dao.deleteOutboxByRef(m.refId)
        dao.setTxStatus(m.refId, TransactionEntity.CONFIRMED)
    }

    suspend fun receiveAccount(): AccountEntity? {
        prefs.receiveAccountId()?.let { rid ->
            dao.account(rid)?.let { return it }
        }
        dao.firstAccount()?.let {
            prefs.setReceiveAccountId(it.id)
            return it
        }
        createAccount("Основной")
        return dao.firstAccount()
    }

    suspend fun handleMsg(m: Msg) {
        when (m) {
            is Msg.Hello -> {}
            is Msg.Transfer -> {
                receiveTransfer(m)
                sync?.sendDirect(Msg.Ack(m.id), m.fromPhone)
            }
            is Msg.PayReq -> {
                receivePayReq(m)
                sync?.sendDirect(Msg.Ack(m.id), m.fromPhone)
            }
            is Msg.PayResp -> {
                onPayResp(m)
                sync?.sendDirect(Msg.Ack(m.id), m.fromPhone)
            }
            is Msg.Ack -> onAck(m)
        }
        sync?.flush()
    }
}
