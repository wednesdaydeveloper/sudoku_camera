package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.ui.screen.CameraScreen
import com.example.myapplication.ui.screen.ErrorScreen
import com.example.myapplication.ui.screen.ProcessingScreen
import com.example.myapplication.ui.screen.ResultScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.SudokuUiState
import com.example.myapplication.viewmodel.SudokuViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SudokuViewModel by viewModels { SudokuViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    val detectedCount by viewModel.realtimeDigitCount.collectAsStateWithLifecycle()
                    when (val s = state) {
                        is SudokuUiState.CameraReady ->
                            CameraScreen(
                                onImageCaptured = viewModel::onCaptureImage,
                                onAnalyzeFrame = viewModel::analyzeFrame,
                                detectedCount = detectedCount,
                                modifier = Modifier.padding(padding)
                            )
                        is SudokuUiState.Processing ->
                            ProcessingScreen(modifier = Modifier.padding(padding))
                        is SudokuUiState.Solved ->
                            ResultScreen(
                                state = s,
                                onRetry = viewModel::onRetry,
                                modifier = Modifier.padding(padding)
                            )
                        is SudokuUiState.SolveError ->
                            ErrorScreen(
                                message = s.message,
                                onRetry = viewModel::onRetry,
                                modifier = Modifier.padding(padding)
                            )
                    }
                }
            }
        }
    }
}
