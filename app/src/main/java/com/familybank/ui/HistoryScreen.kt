package com.familybank.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familybank.vm.BankViewModel

@Composable
fun HistoryScreen(vm: BankViewModel) {
    val txs by vm.transactions.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (txs.isEmpty()) {
            item {
                SectionTitle("История пуста")
            }
        } else {
            val groups = txs.groupBy { DateFmt.dayLabel(it.timestamp) }
            groups.forEach { (day, list) ->
                item(key = day) {
                    SectionTitle(day)
                }
                items(list, key = { it.id }) { tx ->
                    TxRow(tx, accounts)
                }
            }
        }
    }
}
