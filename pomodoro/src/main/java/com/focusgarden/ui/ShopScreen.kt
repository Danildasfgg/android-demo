package com.focusgarden.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgarden.data.ShopCatalog
import com.focusgarden.data.ShopItem
import com.focusgarden.vm.GardenViewModel
import com.focusgarden.vm.UiState

@Composable
fun ShopScreen(state: UiState, vm: GardenViewModel) {
    var category by remember { mutableStateOf<String?>(null) }
    val items = if (category == null) ShopCatalog.items else ShopCatalog.items.filter { it.category == category }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Магазин", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("🍃 ${state.prefs.leaves}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = category == null,
                onClick = { category = null },
                label = { Text("Все") },
            )
            FilterChip(
                selected = category == ShopCatalog.CAT_PLANTS,
                onClick = { category = ShopCatalog.CAT_PLANTS },
                label = { Text("🌱") },
            )
            FilterChip(
                selected = category == ShopCatalog.CAT_COZY,
                onClick = { category = ShopCatalog.CAT_COZY },
                label = { Text("🛋️") },
            )
            FilterChip(
                selected = category == ShopCatalog.CAT_PETS,
                onClick = { category = ShopCatalog.CAT_PETS },
                label = { Text("🐾") },
            )
            FilterChip(
                selected = category == ShopCatalog.CAT_LIGHT,
                onClick = { category = ShopCatalog.CAT_LIGHT },
                label = { Text("🏮") },
            )
            FilterChip(
                selected = category == ShopCatalog.CAT_WATER,
                onClick = { category = ShopCatalog.CAT_WATER },
                label = { Text("💧") },
            )
            FilterChip(
                selected = category == ShopCatalog.CAT_MAGIC,
                onClick = { category = ShopCatalog.CAT_MAGIC },
                label = { Text("✨") },
            )
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(items, key = { it.id }) { item ->
                ShopCard(
                    item = item,
                    owned = item.id in state.purchases,
                    affordable = state.prefs.leaves >= item.price,
                    onBuy = { vm.buy(item.id) },
                )
            }
        }
    }
}

@Composable
private fun ShopCard(item: ShopItem, owned: Boolean, affordable: Boolean, onBuy: () -> Unit) {
    val pop by animateFloatAsState(
        targetValue = if (owned) 1f else 0.98f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pop",
    )
    ElevatedCard(
        modifier = Modifier.graphicsLayer {
            scaleX = pop
            scaleY = pop
        },
        colors = if (owned) CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ) else CardDefaults.elevatedCardColors(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
        ) {
            Text(item.emoji, fontSize = 40.sp)
            Spacer(Modifier.height(6.dp))
            Text(item.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            if (item.bonusPercent > 0) {
                Text(
                    "+${item.bonusPercent}% 🍃",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (owned) {
                Text("🌿 Куплено", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            } else {
                Button(
                    onClick = onBuy,
                    enabled = affordable,
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text("🍃 ${item.price}")
                }
            }
        }
    }
}
