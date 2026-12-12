package com.focusgarden.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgarden.vm.GardenViewModel
import com.focusgarden.vm.UiState

enum class Tab(val label: String) {
    TIMER("Таймер"),
    GARDEN("Сад"),
    SHOP("Магазин"),
    STATS("Стата"),
    AWARDS("Награды"),
}

@Composable
fun AppScaffold(vm: GardenViewModel) {
    val state by vm.state.collectAsState()
    val pending by vm.pendingAchievements.collectAsState()
    var tab by remember { mutableStateOf(Tab.TIMER) }
    var showSettings by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(tabIcon(t), contentDescription = t.label) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = MaterialTheme.colorScheme.primary)
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.padding(padding),
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessMedium)))
                    .togetherWith(fadeOut() + scaleOut(targetScale = 0.96f))
            },
            label = "tab",
        ) { current ->
            when (current) {
                Tab.TIMER -> TimerScreen(state, vm)
                Tab.GARDEN -> GardenScreen(state)
                Tab.SHOP -> ShopScreen(state, vm)
                Tab.STATS -> StatsScreen(state)
                Tab.AWARDS -> AchievementsScreen(state)
            }
        }
    }

    if (showSettings) {
        SettingsSheet(state = state, vm = vm, onDismiss = { showSettings = false })
    }

    if (pending.isNotEmpty()) {
        AchievementPopup(defs = pending, onDismiss = { vm.dismissAchievements() })
    }
}

private fun tabIcon(tab: Tab) = when (tab) {
    Tab.TIMER -> Icons.Rounded.Timer
    Tab.GARDEN -> Icons.Rounded.LocalFlorist
    Tab.SHOP -> Icons.Rounded.ShoppingCart
    Tab.STATS -> Icons.Rounded.BarChart
    Tab.AWARDS -> Icons.Rounded.EmojiEvents
}

@Composable
private fun AchievementPopup(defs: List<com.focusgarden.data.AchievementDef>, onDismiss: () -> Unit) {
    val def = defs.first()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(if (defs.size > 1) "Дальше (${defs.size - 1})" else "Круто!")
            }
        },
        title = {
            Text(
                "🎉 Достижение открыто!",
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    def.icon,
                    fontSize = 56.sp,
                    modifier = Modifier.padding(vertical = 12.dp).breathing(maxScale = 1.12f, durationMs = 1200),
                )
                Text(def.title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    def.desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )
}
