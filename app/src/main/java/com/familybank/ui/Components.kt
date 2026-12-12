package com.familybank.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.familybank.data.AccountEntity
import com.familybank.data.Money
import com.familybank.data.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFmt {
    private val txFmt = SimpleDateFormat("d MMM, HH:mm", Locale("ru"))
    private val dayFmt = SimpleDateFormat("d MMMM yyyy", Locale("ru"))

    fun txTime(ts: Long): String = txFmt.format(Date(ts))
    fun dayLabel(ts: Long): String = dayFmt.format(Date(ts))
}

@Composable
fun ActionTile(modifier: Modifier = Modifier, icon: ImageVector, label: String, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    )
}

@Composable
fun AccountChips(
    accounts: List<AccountEntity>,
    selectedId: String?,
    excludeId: String? = null,
    onSelect: (AccountEntity) -> Unit
) {
    val list = accounts.filter { it.id != excludeId }
    if (list.isEmpty()) {
        Text(
            "Нет счетов — сначала создайте счёт",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        list.forEach { acc ->
            FilterChip(
                selected = acc.id == selectedId,
                onClick = { onSelect(acc) },
                label = {
                    Column {
                        Text(acc.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            Money.format(acc.balance),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun TxRow(tx: TransactionEntity, accounts: List<AccountEntity>) {
    val icon: ImageVector
    val tint = when (tx.type) {
        TransactionEntity.IN -> MaterialTheme.colorScheme.primary
        TransactionEntity.INTERNAL -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    icon = when (tx.type) {
        TransactionEntity.IN -> Icons.Outlined.ArrowDownward
        TransactionEntity.INTERNAL -> Icons.Outlined.SwapHoriz
        else -> Icons.Outlined.ArrowUpward
    }
    val title = when (tx.type) {
        TransactionEntity.IN -> "От +${tx.phone ?: ""}"
        TransactionEntity.INTERNAL -> {
            val from = accounts.find { it.id == tx.accountId }?.name ?: "Счёт"
            val to = accounts.find { it.id == tx.toAccountId }?.name ?: "Счёт"
            "$from → $to"
        }
        else -> "Кому +${tx.phone ?: ""}"
    }
    val amountText = if (tx.type == TransactionEntity.OUT) "−${Money.format(tx.amount)}" else "+${Money.format(tx.amount)}"
    val amountColor = if (tx.type == TransactionEntity.OUT) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier
                .padding(10.dp)
                .size(20.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    DateFmt.txTime(tx.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.status == TransactionEntity.PENDING) {
                    Text(
                        " · отправляется",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1
                    )
                }
            }
            tx.note?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            amountText,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = amountColor
        )
    }
}
