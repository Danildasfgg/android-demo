package com.familybank.vm

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familybank.data.AppDatabase
import com.familybank.data.BankRepo
import com.familybank.data.Money
import com.familybank.data.PayReqEntity
import com.familybank.data.Prefs
import com.familybank.sync.SyncManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BankViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    private val dao = AppDatabase.get(app).dao()
    private val repo = BankRepo(dao, prefs)
    val sync = SyncManager(app, viewModelScope, dao, prefs, onMsg = { repo.handleMsg(it) })

    init {
        repo.sync = sync
        sync.start()
    }

    val accounts = repo.accounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val totalBalance = repo.totalBalance()
        .map { it ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val transactions = repo.transactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val requests = repo.requests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val outbox = repo.outbox()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val peer = sync.peer
    val lastError = sync.lastError

    val myPhone = prefs.phoneFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val themeMode = prefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")
    val dynamicColor = prefs.dynamicFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val receiveAccountId = prefs.receiveAccountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val hasPin = prefs.pinFlow
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast = _toast

    fun toast(msg: String) {
        _toast.tryEmit(msg)
    }

    private val _locked = MutableStateFlow<Boolean?>(null)
    val locked: StateFlow<Boolean?> = _locked

    init {
        viewModelScope.launch {
            _locked.value = prefs.pin() != null
        }
    }

    fun unlock(code: String) {
        viewModelScope.launch {
            if (code == prefs.pin()) {
                _locked.value = false
            } else {
                _toast.tryEmit("Неверный ПИН")
            }
        }
    }

    fun setPin(code: String?) {
        viewModelScope.launch {
            prefs.setPin(code)
            _locked.value = code != null && _locked.value == true
        }
    }

    fun savePhone(v: String) {
        viewModelScope.launch { prefs.setMyPhone(v) }
    }

    fun setThemeMode(v: String) {
        viewModelScope.launch { prefs.setThemeMode(v) }
    }

    fun setDynamicColor(v: Boolean) {
        viewModelScope.launch { prefs.setDynamic(v) }
    }

    fun setReceiveAccount(id: String?) {
        viewModelScope.launch { prefs.setReceiveAccountId(id) }
    }

    fun createAccount(name: String) {
        viewModelScope.launch {
            repo.createAccount(name)
            _toast.tryEmit("Счёт создан")
        }
    }

    fun renameAccount(id: String, name: String) {
        viewModelScope.launch { repo.renameAccount(id, name) }
    }

    fun deleteAccount(id: String) {
        viewModelScope.launch {
            if (!repo.deleteAccount(id)) _toast.tryEmit("Сначала обнулите счёт")
        }
    }

    fun transfer(
        fromId: String,
        toPhone: String,
        toAccountId: String?,
        amountText: String,
        note: String?,
        byPhone: Boolean
    ) {
        viewModelScope.launch {
            val amount = Money.parse(amountText)
            if (amount == null || amount <= 0) {
                _toast.tryEmit("Введите сумму")
                return@launch
            }
            val ok = if (byPhone) {
                if (toPhone.isBlank()) {
                    _toast.tryEmit("Введите номер получателя")
                    return@launch
                }
                repo.sendTransfer(fromId, toPhone, amount, note)
            } else {
                if (toAccountId == null) {
                    _toast.tryEmit("Выберите счёт получателя")
                    return@launch
                }
                repo.internalTransfer(fromId, toAccountId, amount, note)
            }
            if (ok) {
                _toast.tryEmit(
                    if (byPhone && peer.value == null) "Отправится при подключении"
                    else "Перевод выполнен"
                )
            } else {
                _toast.tryEmit("Недостаточно средств")
            }
        }
    }

    fun createRequest(amountText: String, phone: String, note: String?) {
        viewModelScope.launch {
            val amount = Money.parse(amountText)
            if (amount == null || amount <= 0) {
                _toast.tryEmit("Введите сумму")
                return@launch
            }
            if (phone.isBlank()) {
                _toast.tryEmit("Введите номер плательщика")
                return@launch
            }
            if (repo.createPayReq(amount, phone, note)) {
                _toast.tryEmit(
                    if (peer.value == null) "Запрос отправится при подключении"
                    else "Запрос отправлен"
                )
            }
        }
    }

    fun cancelRequest(id: String) {
        viewModelScope.launch { repo.cancelPayReq(id) }
    }

    fun answerRequest(req: PayReqEntity, accept: Boolean) {
        viewModelScope.launch {
            val ok = repo.answerPayReq(req, accept)
            if (!ok) _toast.tryEmit("Недостаточно средств на счёте для входящих")
        }
    }

    fun connectToIp(ip: String) = sync.connectToIp(ip)

    fun connectBt(mac: String) = sync.connectBt(mac)

    fun disconnect() = sync.disconnect()

    fun adminCredit(accountId: String, amountText: String) {
        viewModelScope.launch {
            val amount = Money.parse(amountText)
            if (amount == null || amount <= 0) {
                _toast.tryEmit("Введите сумму")
                return@launch
            }
            if (repo.adminCredit(accountId, amount, null)) {
                _toast.tryEmit("Начислено")
            } else {
                _toast.tryEmit("Счёт не найден")
            }
        }
    }

    fun isAdminPass(pass: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(pass == prefs.adminPass()) }
    }

    fun wipe() {
        viewModelScope.launch { dao.wipeAll() }
    }
}
