package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PreferencesManager
import com.example.data.local.PulsoDatabase
import com.example.data.repository.PulsoRepository
import com.example.ui.PulsoApp
import com.example.ui.PulsoViewModel
import com.example.ui.theme.PulsoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = PulsoDatabase.getInstance(applicationContext)
        val preferencesManager = PreferencesManager(applicationContext)
        val repository = PulsoRepository(database.pulsoDao(), preferencesManager)
        val factory = PulsoViewModel.Factory(repository)

        setContent {
            val viewModel: PulsoViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            PulsoTheme(
                themeMode = uiState.preferences.themeMode,
                dynamicColor = uiState.preferences.dynamicColor,
            ) {
                PulsoApp(viewModel = viewModel)
            }
        }
    }
}
