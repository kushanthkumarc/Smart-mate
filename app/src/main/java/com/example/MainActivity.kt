package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screen.DeliveryKioskScreen
import com.example.ui.theme.SmartMateKioskTheme
import com.example.viewmodel.KioskViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SmartMateKioskTheme {
                val viewModel: KioskViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                DeliveryKioskScreen(uiState = uiState)
            }
        }
    }
}
