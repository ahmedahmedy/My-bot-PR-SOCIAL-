package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WorkspaceRepository
import com.example.ui.PRSocialApp
import com.example.ui.theme.PRSocialTheme
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = WorkspaceRepository(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            MainViewModel.factory(repository)
        )[MainViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            PRSocialTheme(
                darkMode = uiState.snapshot.settings.darkMode,
                language = uiState.snapshot.settings.language
            ) {
                PRSocialApp(viewModel = viewModel)
            }
        }
    }
}
