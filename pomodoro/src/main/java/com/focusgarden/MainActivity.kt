package com.focusgarden

import android.os.Bundle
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
}
