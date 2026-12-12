package com.focusgarden.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgarden.data.Leveling
import com.focusgarden.vm.UiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen(state: UiState) {
    val prefs = state.prefs
    val (level, xpInLevel) = Leveling.levelInfo(prefs.xp)
    val xpNeeded = Leveling.xpForNext(level)
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val dayMinutes = remember(state.sessions) {
        val map = mutableMapOf<LocalDate, Int>()
        state.sessions.forEach { s ->
            val day = Instant.ofEpochMilli(s.startEpochMs).atZone(zone).toLocalDate()
            map[day] = (map[day] ?: 0) + s.minutes
        }
        map
    }
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text("Статистика", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("🍅", "Фокусов", prefs.focusCount.toString(), Modifier.weight(1f))
            StatCard("⏱️", "В фокусе", formatHours(prefs.totalFocusMin), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("🔥", "Серия", "${prefs.streakCurrent} дн.", Modifier.weight(1f))
            StatCard("🏅", "Рекорд серии", "${prefs.streakBest} дн.", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("🍃", "Листиков всего", prefs.totalLeaves.toString(), Modifier.weight(1f))
            StatCard("⏳", "Самый длинный", "${prefs.longestMin} мин", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("🌿 Ур. $level · ${Leveling.title(level)}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { xpInLevel.toFloat() / xpNeeded },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Опыт $xpInLevel / $xpNeeded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Фокус за неделю", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                WeekChart(week = week, dayMinutes = dayMinutes, barColor = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Максимум за день: ${week.maxOfOrNull { dayMinutes[it] ?: 0 } ?: 0} мин",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatCard(icon: String, label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(icon, fontSize = 24.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeekChart(week: List<LocalDate>, dayMinutes: Map<LocalDate, Int>, barColor: androidx.compose.ui.graphics.Color) {
    val maxMinutes = (week.maxOfOrNull { dayMinutes[it] ?: 0 } ?: 0).coerceAtLeast(30)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "chart",
    )
    Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
        val barW = size.width / (week.size * 2f)
        week.forEachIndexed { i, day ->
            val minutes = dayMinutes[day] ?: 0
            val fraction = (minutes.toFloat() / maxMinutes) * progress
            val barHeight = fraction * (size.height - 40f)
            drawRoundRect(
                color = if (minutes > 0) barColor else barColor.copy(alpha = 0.25f),
                topLeft = Offset(i * barW * 2f + barW / 2f, size.height - 24f - barHeight),
                size = Size(barW, barHeight.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(8f, 8f),
            )
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        week.forEach { day ->
            Text(
                text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale("ru")),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

private fun formatHours(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h} ч ${m} мин" else "$m мин"
}
