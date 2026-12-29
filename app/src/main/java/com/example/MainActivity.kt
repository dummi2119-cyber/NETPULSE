package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.NetPulseApp
import com.example.ui.theme.NetPulseTheme
import com.example.ui.viewmodel.NetPulseViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: NetPulseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            NetPulseTheme(darkTheme = settings.darkMode) {
                NetPulseApp(viewModel = viewModel)
            }
        }
    }
}
