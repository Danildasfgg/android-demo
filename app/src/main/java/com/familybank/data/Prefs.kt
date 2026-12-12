package com.familybank.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class Prefs(private val context: Context) {
    private object Keys {
        val myPhone = stringPreferencesKey("my_phone")
        val pin = stringPreferencesKey("pin")
        val adminPass = stringPreferencesKey("admin_pass")
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val receiveAccount = stringPreferencesKey("receive_account")
    }

    val phoneFlow: Flow<String> = context.dataStore.data.map { it[Keys.myPhone] ?: "" }
    val pinFlow: Flow<String?> = context.dataStore.data.map { it[Keys.pin] }
    val adminPassFlow: Flow<String> = context.dataStore.data.map { it[Keys.adminPass] ?: "9999" }
    val themeModeFlow: Flow<String> = context.dataStore.data.map { it[Keys.themeMode] ?: "system" }
    val dynamicFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.dynamic] ?: true }
    val receiveAccountFlow: Flow<String?> = context.dataStore.data.map { it[Keys.receiveAccount] }

    suspend fun myPhone(): String = phoneFlow.first()
    suspend fun pin(): String? = pinFlow.first()
    suspend fun adminPass(): String = adminPassFlow.first()
    suspend fun receiveAccountId(): String? = receiveAccountFlow.first()

    suspend fun setMyPhone(v: String) = context.dataStore.edit { it[Keys.myPhone] = v.trim() }
    suspend fun setPin(v: String?) = context.dataStore.edit {
        if (v == null) it.remove(Keys.pin) else it[Keys.pin] = v
    }
    suspend fun setAdminPass(v: String) = context.dataStore.edit { it[Keys.adminPass] = v }
    suspend fun setThemeMode(v: String) = context.dataStore.edit { it[Keys.themeMode] = v }
    suspend fun setDynamic(v: Boolean) = context.dataStore.edit { it[Keys.dynamic] = v }
    suspend fun setReceiveAccountId(v: String?) = context.dataStore.edit {
        if (v == null) it.remove(Keys.receiveAccount) else it[Keys.receiveAccount] = v
    }
}
