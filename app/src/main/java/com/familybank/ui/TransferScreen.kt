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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.familybank.data.Money
import com.familybank.vm.BankViewModel

@Composable
fun TopRow(title: String, nav: NavController) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { nav.popBackStack() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun TransferScreen(vm: BankViewModel, nav: NavController, initialFromId: String?) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val peer by vm.peer.collectAsStateWithLifecycle()
    var byPhone by remember { mutableStateOf(true) }
    var fromId by remember { mutableStateOf(initialFromId) }
    var toAccountId by remember { mutableStateOf<String?>(null) }
    var phone by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(accounts) {
        if (fromId == null && accounts.isNotEmpty()) fromId = accounts.first().id
    }
    val from = accounts.find { it.id == fromId }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        TopRow("Перевод", nav)
        Spacer(Modifier.height(16.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = byPhone,
                onClick = { byPhone = true },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text("По номеру") }
            SegmentedButton(
                selected = !byPhone,
                onClick = { byPhone = false },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text("Между счетами") }
        }
        SectionTitle("С какого счёта")
        AccountChips(accounts, fromId) { fromId = it.id }
        if (byPhone) {
            SectionTitle("Номер получателя")
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                label = { Text("+7…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            SectionTitle("На какой счёт")
            AccountChips(accounts, toAccountId, excludeId = fromId) { toAccountId = it.id }
        }
        SectionTitle("Сумма")
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
            label = { Text("Сумма, ₽") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        from?.let {
            Text(
                "Доступно: ${Money.format(it.balance)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        SectionTitle("Заметка")
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Заметка (необязательно)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (byPhone && peer == null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text(
                    "Собеседник не подключён — перевод доставится автоматически, когда установится связь",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                val f = fromId ?: return@Button
                vm.transfer(f, phone, toAccountId, amount, note.trim().ifBlank { null }, byPhone)
                nav.popBackStack()
            },
            enabled = fromId != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Перевести")
        }
        Spacer(Modifier.height(16.dp))
    }
}
