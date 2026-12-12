package com.focusgarden.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgarden.data.Leveling
import com.focusgarden.data.ShopCatalog
import com.focusgarden.vm.UiState
import java.time.LocalTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GardenScreen(state: UiState) {
    val (level, xpInLevel) = Leveling.levelInfo(state.prefs.xp)
    val xpNeeded = Leveling.xpForNext(level)
    val owned = state.purchases.mapNotNull { ShopCatalog.byId(it) }
    val bonus = owned.sumOf { it.bonusPercent }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        SkyScene(isNight = LocalTime.now().hour >= 21 || LocalTime.now().hour < 6)
        Spacer(Modifier.height(20.dp))
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("🌿 Ур. $level · ${Leveling.title(level)}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { xpInLevel.toFloat() / xpNeeded },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Опыт $xpInLevel / $xpNeeded · 🍃 ${state.prefs.leaves}" + if (bonus > 0) " · бонус сада +$bonus%" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Мой сад", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        if (owned.isEmpty()) {
            Text(
                "Сад пока пуст 🌙\nЗагляни в магазин и посади что-нибудь!",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                owned.forEach { item ->
                    val appear = remember { MutableTransitionState(false).apply { targetState = true } }
                    AnimatedVisibility(
                        visibleState = appear,
                        enter = scaleIn(initialScale = 0.3f) + fadeIn(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    MaterialTheme.shapes.medium,
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .breathing(maxScale = 1.05f, durationMs = 2800 + (item.id.hashCode().mod(900))),
                        ) {
                            Text(item.emoji, fontSize = 34.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                item.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SkyScene(isNight: Boolean) {
    val sky = if (isNight) {
        Brush.verticalGradient(listOf(Color(0xFF1B2440), Color(0xFF0F1526)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF8EC9F5), Color(0xFFEAF7FF)))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(sky, MaterialTheme.shapes.extraLarge),
    ) {
        val body = if (isNight) "🌙" else "☀️"
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp)
                .floating(durationMs = 3400, distance = 5f)
                .background(Color.White.copy(alpha = 0.25f), CircleShape)
                .padding(14.dp),
        ) {
            Text(body, fontSize = 32.sp)
        }
        Text(
            "☁️",
            fontSize = 30.sp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 28.dp)
                .floating(durationMs = 4200, distance = 8f),
        )
        Text(
            "🌿",
            fontSize = 30.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 10.dp),
        )
        Text(
            "🌳",
            fontSize = 36.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp),
        )
    }
}
