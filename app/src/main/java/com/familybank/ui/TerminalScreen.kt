package com.familybank.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.familybank.data.Money
import com.familybank.data.PayReqEntity
import com.familybank.vm.BankViewModel

@Composable
fun TerminalScreen(vm: BankViewModel, nav: NavController) {
    val reqs by vm.requests.collectAsStateWithLifecycle()
    var stage by remember { mutableStateOf("input") }
    var amount by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val outgoing = reqs.filter { !it.incoming }.maxByOrNull { it.createdAt }

    LaunchedEffect(outgoing?.status, stage) {
        if (stage == "paywait" && outgoing != null && outgoing.status != PayReqEntity.WAITING) {
            stage = if (outgoing.status == PayReqEntity.PAID) "done" else "declined"
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopRow("Терминал", nav)
        Spacer(Modifier.height(24.dp))
        when (stage) {
            "input" -> {
                Text(
                    "Введите сумму покупки",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                    label = { Text("Сумма, ₽") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.displaySmall.copy(textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { stage = "waiting" },
                    enabled = (Money.parse(amount) ?: 0L) > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Продолжить")
                }
            }
            "waiting" -> {
                Text(
                    "Покупатель вводит свой номер",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    Money.format(Money.parse(amount) ?: 0L),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = { Text("Номер покупателя") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Назначение (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        vm.createRequest(amount, phone, note.trim().ifBlank { "Оплата покупки" })
                        stage = "paywait"
                    },
                    enabled = phone.isNotBlank() && (Money.parse(amount) ?: 0L) > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Отправить запрос на оплату")
                }
                TextButton(onClick = { stage = "input" }) { Text("Назад") }
            }
            "paywait" -> {
                CircularProgressIndicator(Modifier.size(64.dp))
                Spacer(Modifier.height(24.dp))
                Text("Ожидание оплаты", style = MaterialTheme.typography.titleMedium)
                outgoing?.let {
                    Text(
                        "${Money.format(it.amount)} от +${it.phone}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(24.dp))
                TextButton(onClick = {
                    outgoing?.let { req -> vm.cancelRequest(req.id) }
                    stage = "input"
                }) { Text("Отменить") }
            }
            "done" -> {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(96.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text("Оплата получена", style = MaterialTheme.typography.headlineSmall)
                Text(
                    Money.format(Money.parse(amount) ?: 0L),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        amount = ""
                        phone = ""
                        note = ""
                        stage = "input"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Новый чек")
                }
            }
            "declined" -> {
                Icon(
                    Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(96.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text("Покупатель отклонил оплату", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        amount = ""
                        phone = ""
                        note = ""
                        stage = "input"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Начать заново")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
