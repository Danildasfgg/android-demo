package com.focusgarden.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgarden.data.AchievementDef
import com.focusgarden.data.Achievements
import com.focusgarden.data.Snapshot
import com.focusgarden.vm.UiState

@Composable
fun AchievementsScreen(state: UiState) {
    val (level, _) = com.focusgarden.data.Leveling.levelInfo(state.prefs.xp)
    val snapshot = Snapshot(
        focusCount = state.prefs.focusCount,
        totalFocusMin = state.prefs.totalFocusMin,
        streakCurrent = state.prefs.streakCurrent,
        streakBest = state.prefs.streakBest,
        leavesTotal = state.prefs.totalLeaves,
        level = level,
        purchasedCount = state.purchases.size,
        ownedIds = state.purchases,
        longestMin = state.prefs.longestMin,
        nightFocus = state.prefs.nightFocus,
        earlyFocus = state.prefs.earlyFocus,
        breakCount = state.prefs.breakCount,
        themesTried = state.prefs.themesTried,
    )
    val unlockedCount = Achievements.all.count { it.progress(snapshot) >= 1f }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column {
                Text("Достижения", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "🏆 Открыто $unlockedCount из ${Achievements.all.size}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { unlockedCount.toFloat() / Achievements.all.size },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
            }
        }
        items(Achievements.all, key = { it.id }) { def ->
            val unlocked = def.progress(snapshot) >= 1f
            AchievementCard(def = def, progress = def.progress(snapshot), unlocked = unlocked)
        }
    }
}

@Composable
private fun AchievementCard(def: AchievementDef, progress: Float, unlocked: Boolean) {
    val container by animateColorAsState(
        targetValue = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(500),
        label = "achBg",
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (unlocked) {
                    Text(def.icon, fontSize = 26.sp)
                } else {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    def.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (unlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    def.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                if (!unlocked) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )
                } else {
                    Text("✓ Открыто", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}
