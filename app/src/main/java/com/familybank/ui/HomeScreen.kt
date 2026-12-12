package com.familybank.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.familybank.data.Money
import com.familybank.sync.SyncManager
import com.familybank.vm.BankViewModel

@Composable
fun HomeScreen(vm: BankViewModel, nav: NavController) {
    val total by vm.totalBalance.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val txs by vm.transactions.collectAsStateWithLifecycle()
    val peer by vm.peer.collectAsStateWithLifecycle()
    val phone by vm.myPhone.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Bank", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (phone.isBlank()) "Укажите номер в настройках" else "+$phone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            AssistChip(
                onClick = { nav.navigate("connect") },
                label = {
                    Text(
                        if (peer != null) "Онлайн" else "Офлайн",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        if (peer != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                        contentDescription = null,
                        modifier = Modifier.height(18.dp)
                    )
                }
            )
        }
        Spacer(Modifier.height(16.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "Общий баланс",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                AnimatedContent(
                    targetState = Money.format(total),
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn())
                            .togetherWith(slideOutVertically { -it } + fadeOut())
                    },
                    label = "balance"
                ) { text ->
                    Text(
                        text,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionTile(
                Modifier.weight(1f),
                Icons.Outlined.SwapHoriz,
                "Перевод"
            ) { nav.navigate("transfer") }
            ActionTile(
                Modifier.weight(1f),
                Icons.Outlined.RequestQuote,
                "Запросить"
            ) { nav.navigate("request") }
            ActionTile(
                Modifier.weight(1f),
                Icons.Outlined.PointOfSale,
                "Терминал"
            ) { nav.navigate("terminal") }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text("Счета", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { nav.navigate("accounts") }) { Text("Все") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(accounts, key = { it.id }) { acc ->
                ElevatedCard(Modifier.width(160.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            acc.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            Money.format(acc.balance),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            item {
                ElevatedCard(onClick = { nav.navigate("accounts") }, Modifier.width(120.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Новый счёт", tint = MaterialTheme.colorScheme.primary)
                        Text("Новый", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        SectionTitle("Последние операции")
        if (txs.isEmpty()) {
            Text(
                "Пока нет операций",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            txs.take(5).forEach { TxRow(it, accounts) }
            TextButton(onClick = { nav.navigate("history") }) { Text("Вся история") }
        }
        Spacer(Modifier.height(8.dp))
    }
}
