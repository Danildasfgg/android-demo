package com.familybank.ui

import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.familybank.data.Money
import com.familybank.data.PayReqEntity
import com.familybank.ui.theme.BankTheme
import com.familybank.vm.BankViewModel

@Composable
fun App() {
    val vm: BankViewModel = viewModel()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamic by vm.dynamicColor.collectAsStateWithLifecycle()
    BankTheme(themeMode, dynamic) {
        val locked by vm.locked.collectAsStateWithLifecycle()
        val ctx = LocalContext.current
        LaunchedEffect(Unit) {
            vm.toast.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
        }
        val lastError by vm.lastError.collectAsStateWithLifecycle()
        LaunchedEffect(lastError) {
            lastError?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
        }
        when (locked) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            true -> LockScreen(vm)
            else -> MainScaffold(vm)
        }
    }
}

@Composable
private fun MainScaffold(vm: BankViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: "home"

    Scaffold(
        bottomBar = {
            NavigationBar {
                listOf(
                    Triple("home", "Главная", Icons.Outlined.Home),
                    Triple("accounts", "Счета", Icons.Outlined.AccountBalanceWallet),
                    Triple("history", "История", Icons.Outlined.History),
                    Triple("settings", "Настройки", Icons.Outlined.Settings)
                ).forEach { (r, label, icon) ->
                    NavigationBarItem(
                        selected = route == r,
                        onClick = {
                            navController.navigate(r) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
            enterTransition = {
                fadeIn(tween(200)) + slideInHorizontally(tween(240)) { it / 10 }
            },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = {
                fadeOut(tween(160)) + slideOutHorizontally(tween(240)) { it / 10 }
            }
        ) {
            composable("home") { HomeScreen(vm, navController) }
            composable("accounts") { AccountsScreen(vm, navController) }
            composable("history") { HistoryScreen(vm) }
            composable("settings") { SettingsScreen(vm, navController) }
            composable("request") { RequestScreen(vm, navController) }
            composable("terminal") { TerminalScreen(vm, navController) }
            composable("connect") { ConnectScreen(vm, navController) }
            composable(
                route = "transfer?fromId={fromId}",
                arguments = listOf(
                    navArgument("fromId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                TransferScreen(vm, navController, entry.arguments?.getString("fromId"))
            }
        }
    }

    val requests by vm.requests.collectAsStateWithLifecycle()
    requests
        .filter { it.incoming && it.status == PayReqEntity.WAITING }
        .forEach { req -> PayRequestDialog(vm, req) }
}

@Composable
private fun PayRequestDialog(vm: BankViewModel, req: PayReqEntity) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Запрос оплаты") },
        text = {
            Column {
                Text("От +${req.phone}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    Money.format(req.amount),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                req.note?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.answerRequest(req, true) }) { Text("Оплатить") }
        },
        dismissButton = {
            TextButton(onClick = { vm.answerRequest(req, false) }) { Text("Отклонить") }
        }
    )
}
