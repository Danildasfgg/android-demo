@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.familybank.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.familybank.vm.BankViewModel

@Composable
fun SettingsScreen(vm: BankViewModel, nav: NavController) {
    val phone by vm.myPhone.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val receiveId by vm.receiveAccountId.collectAsStateWithLifecycle()
    val hasPin by vm.hasPin.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamic by vm.dynamicColor.collectAsStateWithLifecycle()
    val outbox by vm.outbox.collectAsStateWithLifecycle()

    var phoneText by remember(phone) { mutableStateOf(phone) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var isAdmin by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinModeSet by remember { mutableStateOf(true) }
    var showWipeConfirm by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineSmall)
        SectionTitle("Профиль")
        OutlinedTextField(
            value = phoneText,
            onValueChange = { phoneText = it.filter { c -> c.isDigit() || c == '+' } },
            label = { Text("Мой номер — идентификатор") },
            placeholder = { Text("+79161234567") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            TextButton(onClick = { vm.savePhone(phoneText) }, enabled = phoneText != phone) {
                Text("Сохранить номер")
            }
        }
        SectionTitle("Счёт для входящих переводов")
        AccountChips(accounts, receiveId ?: accounts.firstOrNull()?.id) {
            vm.setReceiveAccount(it.id)
        }
        SectionTitle("Безопасность")
        ListItem(
            headlineContent = { Text("ПИН-код приложения") },
            supportingContent = {
                Text(if (hasPin) "Установлен — вход по ПИН" else "Не установлен")
            },
            trailingContent = {
                TextButton(onClick = {
                    pinModeSet = !hasPin
                    showPinDialog = true
                }) {
                    Text(if (hasPin) "Изменить" else "Установить")
                }
            }
        )
        if (hasPin) {
            TextButton(onClick = { vm.setPin(null) }) { Text("Убрать ПИН") }
        }
        SectionTitle("Оформление")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.weight(1f)) {
                Text("Динамические цвета", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Material You — цвета из обоев (Android 12+)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = dynamic, onCheckedChange = { vm.setDynamicColor(it) })
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            SegmentedButton(
                selected = themeMode == "system",
                onClick = { vm.setThemeMode("system") },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
            ) { Text("Авто") }
            SegmentedButton(
                selected = themeMode == "light",
                onClick = { vm.setThemeMode("light") },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
            ) { Text("Светлая") }
            SegmentedButton(
                selected = themeMode == "dark",
                onClick = { vm.setThemeMode("dark") },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
            ) { Text("Тёмная") }
        }
        SectionTitle("Связь")
        ListItem(
            headlineContent = { Text("Подключение") },
            supportingContent = { Text("Wi-Fi локальной сети и Bluetooth") },
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(onClick = { nav.navigate("connect") }) { Text("Открыть экран подключения") }
        SectionTitle("Администрирование")
        ListItem(
            headlineContent = { Text("Админ-меню") },
            supportingContent = { Text("Очередь отправки и управление данными") },
            modifier = Modifier.fillMaxWidth()
        )
        if (!isAdmin) {
            TextButton(onClick = { showAdminDialog = true }) { Text("Войти с паролем") }
        } else {
            var creditAmount by remember { mutableStateOf("") }
            var creditTarget by remember { mutableStateOf<String?>(accounts.firstOrNull()?.id) }
            Text(
                "Сообщений в очереди: ${outbox.size}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            outbox.take(10).forEach { row ->
                Text(
                    "+${row.toPhone}: ${row.payload.take(48)}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            SectionTitle("Начислить на счёт")
            AccountChips(accounts, creditTarget) { creditTarget = it.id }
            OutlinedTextField(
                value = creditAmount,
                onValueChange = { creditAmount = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                label = { Text("Сумма, ₽") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            TextButton(
                onClick = {
                    creditTarget?.let { vm.adminCredit(it, creditAmount) }
                    creditAmount = ""
                },
                enabled = creditTarget != null && creditAmount.isNotBlank()
            ) { Text("Начислить") }
            Button(
                onClick = { showWipeConfirm = true },
                modifier = Modifier.padding(top = 12.dp)
            ) { Text("Стереть все данные") }
            TextButton(onClick = { isAdmin = false }) { Text("Выйти из админ-режима") }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showAdminDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            title = { Text("Админ-меню") },
            text = {
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it.filter { c -> c.isDigit() } },
                    label = { Text("Пароль") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.isAdminPass(pass) { ok ->
                        if (ok) {
                            isAdmin = true
                            showAdminDialog = false
                        } else {
                            vm.toast("Неверный пароль")
                        }
                    }
                }) { Text("Войти") }
            },
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (pinModeSet) "Установите ПИН" else "Измените ПИН") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("4 цифры") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setPin(pin)
                        showPinDialog = false
                    },
                    enabled = pin.length == 4
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Стереть все данные?") },
            text = { Text("Будут удалены счета, история и очередь отправки. Действие необратимо.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.wipe()
                    showWipeConfirm = false
                }) { Text("Стереть") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Отмена") }
            }
        )
    }
}
