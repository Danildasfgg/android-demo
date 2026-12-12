package com.focusgarden.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import com.focusgarden.ui.theme.Palettes
import com.focusgarden.vm.GardenViewModel
import com.focusgarden.vm.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(state: UiState, vm: GardenViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Настройки", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))

            Text("Тема", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Palettes.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { palette ->
                            FilterChip(
                                selected = state.prefs.themeId == palette.id,
                                onClick = { vm.setTheme(palette.id) },
                                label = { Text("${palette.emoji} ${palette.name}") },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = state.prefs.themeId == "custom",
                        onClick = { vm.setTheme("custom") },
                        label = { Text("🎨 Свой цвет") },
                    )
                    Text(
                        "RGB",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.prefs.themeId == "custom") {
                    Slider(
                        value = state.prefs.customHue,
                        onValueChange = { vm.setCustomHue(it) },
                        valueRange = 0f..360f,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Динамический цвет", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Цвета из твоих обоев (Android 12+)" else "Доступно только на Android 12+",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    onCheckedChange = { vm.setDynamicColor(it) },
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                )
            }
            Spacer(Modifier.height(12.dp))

            Text("Тёмная тема", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.prefs.darkMode == 0, onClick = { vm.setDarkMode(0) }, label = { Text("Система") })
                FilterChip(selected = state.prefs.darkMode == 1, onClick = { vm.setDarkMode(1) }, label = { Text("☀️ Светлая") })
                FilterChip(selected = state.prefs.darkMode == 2, onClick = { vm.setDarkMode(2) }, label = { Text("🌙 Тёмная") })
            }
            Spacer(Modifier.height(20.dp))

            Text("Таймер", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            SettingSlider("🍅 Фокус", state.prefs.focusMin, 5, 60, 5) { vm.setFocusMin(it) }
            SettingSlider("🍵 Короткий перерыв", state.prefs.shortMin, 3, 15, 1) { vm.setShortMin(it) }
            SettingSlider("🌴 Длинный перерыв", state.prefs.longMin, 10, 40, 5) { vm.setLongMin(it) }
            SettingSlider("🔁 Раундов до длинного перерыва", state.prefs.rounds, 2, 8, 1) { vm.setRounds(it) }
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Int, min: Int, max: Int, step: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$value мин", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange((it / step).toInt() * step) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = ((max - min) / step) - 1,
        )
    }
}
