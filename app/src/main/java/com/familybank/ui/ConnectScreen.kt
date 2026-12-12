package com.familybank.ui

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.familybank.sync.Discovery
import com.familybank.vm.BankViewModel

@Composable
fun ConnectScreen(vm: BankViewModel, nav: NavController) {
    val peer by vm.peer.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val ip = remember { Discovery.localIp() }
    var ipText by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    val foundList = remember { mutableStateListOf<Discovery.Found>() }
    val discoverer = remember {
        Discovery.Discoverer { f ->
            foundList.removeAll { it.phone == f.phone }
            foundList.add(f)
        }
    }
    DisposableEffect(Unit) {
        onDispose { discoverer.stop() }
    }

    var permGranted by remember { mutableStateOf(false) }
    val needed = if (Build.VERSION.SDK_INT >= 31) {
        arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.BLUETOOTH)
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permGranted = it.values.all { v -> v } }
    LaunchedEffect(Unit) {
        val ok = needed.all {
            ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
        }
        if (!ok) permLauncher.launch(needed) else permGranted = true
    }

    val adapter = remember {
        (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }
    val paired = remember(permGranted) {
        if (permGranted) {
            runCatching { adapter?.bondedDevices?.toList() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        TopRow("Подключение", nav)
        Spacer(Modifier.height(16.dp))
        Surface(
            color = if (peer != null) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (peer != null) "Подключено" else "Не подключено",
                    style = MaterialTheme.typography.titleMedium
                )
                peer?.let {
                    Text(
                        "+${it.phone} · ${it.transport}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (peer != null) {
                    TextButton(onClick = { vm.disconnect() }) { Text("Отключить") }
                }
            }
        }

        SectionTitle("Локальная сеть (Wi-Fi)")
        Text(
            "Мой IP: ${ip ?: "нет сети"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            OutlinedTextField(
                value = ipText,
                onValueChange = { ipText = it },
                label = { Text("IP другого телефона") },
                placeholder = { Text("192.168.1.42") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { if (ipText.isNotBlank()) vm.connectToIp(ipText) },
                enabled = ipText.isNotBlank()
            ) { Text("Подключить") }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Искать в сети", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Автопоиск по Wi-Fi (оба телефона в одной сети)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = searching,
                onCheckedChange = {
                    searching = it
                    if (it) {
                        foundList.clear()
                        discoverer.start()
                    } else {
                        discoverer.stop()
                    }
                }
            )
        }
        foundList.forEach { f ->
            ListItem(
                headlineContent = { Text("+${f.phone}") },
                supportingContent = { Text(f.ip) },
                trailingContent = {
                    TextButton(onClick = { vm.connectToIp(f.ip) }) { Text("Подключить") }
                }
            )
        }
        if (searching && foundList.isEmpty()) {
            Text(
                "Ищем… Убедитесь, что приложение открыто на другом телефоне",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp)
            )
        }

        SectionTitle("Bluetooth")
        Text(
            "Сначала сопрягите телефоны в настройках Android, затем выберите устройство здесь. " +
                "Приложение постоянно готово принимать подключения.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (paired.isEmpty()) {
            Text(
                "Нет сопряжённых устройств",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            paired.forEach { d ->
                ListItem(
                    headlineContent = { Text(d.name ?: "Устройство") },
                    supportingContent = { Text(d.address) },
                    trailingContent = {
                        TextButton(onClick = { vm.connectBt(d.address) }) { Text("Подключить") }
                    }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
