package com.focusgarden

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focusgarden.ui.AppScaffold
import com.focusgarden.ui.theme.FocusGardenTheme
import com.focusgarden.vm.GardenViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashReporter()
        enableEdgeToEdge()
        setContent {
            val vm: GardenViewModel = viewModel()
            val state by vm.state.collectAsState()
            FocusGardenTheme(
                themeId = state.prefs.themeId,
                customHue = state.prefs.customHue,
                dynamicColor = state.prefs.dynamicColor,
                darkMode = state.prefs.darkMode,
            ) {
                AppScaffold(vm = vm)
            }
        }
    }

    private fun installCrashReporter() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = buildString {
                    append("FocusGarden crash, Android ")
                    append(Build.VERSION.SDK_INT)
                    append('\n')
                    append(Log.getStackTraceString(throwable))
                }.take(8000)
                val clipboard = getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(ClipData.newPlainText("focus_garden_crash", report))
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
