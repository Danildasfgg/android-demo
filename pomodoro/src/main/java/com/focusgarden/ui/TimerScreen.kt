package com.focusgarden.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgarden.data.Leveling
import com.focusgarden.data.GardenPrefs
import com.focusgarden.vm.GardenViewModel
import com.focusgarden.vm.Phase
import com.focusgarden.vm.TimerState
import com.focusgarden.vm.UiState
import kotlinx.coroutines.delay

@Composable
fun TimerScreen(state: UiState, vm: GardenViewModel) {
    val timer = state.timer
    val prefs = state.prefs
    val remaining = vm.remainingMs()
    val duration = durationFor(prefs, timer.phase)
    val progress = if (duration > 0) 1f - remaining.toFloat() / duration else 0f

    LaunchedEffect(timer.running) {
        while (timer.running) {
            vm.tick()
            delay(250)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        PhaseChip(timer.phase)
        Spacer(Modifier.height(28.dp))
        ProgressRing(
            progress = progress,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            brush = Brush.sweepGradient(
                listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.primary,
                )
            ),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimeText(remainingMs = remaining, running = timer.running)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (timer.phase == Phase.FOCUS) "Раунд ${timer.round + 1} из ${prefs.rounds}" else "Отдохни",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        if (timer.phase != Phase.FOCUS) {
            BreathingHint()
            Spacer(Modifier.height(20.dp))
        }
        Controls(timer = timer, vm = vm)
        Spacer(Modifier.height(24.dp))
        RewardBar(state = state)
        Spacer(Modifier.weight(1f))
    }
}

private fun durationFor(prefs: GardenPrefs, phase: Phase): Long =
    (when (phase) {
        Phase.FOCUS -> prefs.focusMin
        Phase.SHORT_BREAK -> prefs.shortMin
        Phase.LONG_BREAK -> prefs.longMin
    }) * 60_000L

@Composable
private fun PhaseChip(phase: Phase) {
    val (container, content) = when (phase) {
        Phase.FOCUS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        Phase.SHORT_BREAK -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        Phase.LONG_BREAK -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text("${phase.emoji} ${phase.title}", color = content) },
        colors = AssistChipDefaults.assistChipColors(
            disabledContainerColor = container,
            disabledLabelColor = content,
        ),
    )
}

@Composable
private fun TimeText(remainingMs: Long, running: Boolean) {
    val minutes = (remainingMs / 60_000).coerceAtLeast(0)
    val seconds = ((remainingMs % 60_000) / 1000).coerceAtLeast(0)
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (running) 0.75f else 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha",
    )
    Text(
        text = "%02d:%02d".format(minutes, seconds),
        fontSize = 56.sp,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun BreathingHint() {
    val transition = rememberInfiniteTransition(label = "breathText")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val text = if (t < 0.5f) "Вдох…" else "Выдох…"
    AnimatedContent(targetState = text, transitionSpec = { fadeIn(tween(600)).togetherWith(fadeOut(tween(600))) }, label = "breath") {
        Text(text = it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
    }
}

@Composable
private fun Controls(timer: TimerState, vm: GardenViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        OutlinedIconButton(onClick = { vm.reset() }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.Replay, contentDescription = "Сбросить")
        }
        FilledIconButton(
            onClick = { vm.startPause() },
            modifier = Modifier.size(84.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
            shape = CircleShape,
        ) {
            Icon(
                imageVector = if (timer.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (timer.running) "Пауза" else "Старт",
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
        OutlinedIconButton(onClick = { vm.skip() }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Пропустить")
        }
    }
}

@Composable
private fun RewardBar(state: UiState) {
    val (level, xpInLevel) = Leveling.levelInfo(state.prefs.xp)
    val xpNeeded = Leveling.xpForNext(level)
    val (container, content) = MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(container, MaterialTheme.shapes.large)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("🌿 Ур. $level · ${Leveling.title(level)}", color = content, style = MaterialTheme.typography.titleSmall)
                Text("Опыт $xpInLevel / $xpNeeded", color = content.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🍃 ", fontSize = 20.sp)
                AnimatedNumber(
                    value = state.prefs.leaves,
                    modifier = Modifier,
                )
            }
        }
    }
}
