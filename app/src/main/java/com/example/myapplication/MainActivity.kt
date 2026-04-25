package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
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
import com.google.mlkit.vision.common.InputImage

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
                    SudokuRootScreen(
                        state = state,
                        detectedCount = detectedCount,
                        onImageCaptured = viewModel::onCaptureImage,
                        onAnalyzeFrame = viewModel::analyzeFrame,
                        onRetry = viewModel::onRetry,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SudokuRootScreen(
    state: SudokuUiState,
    detectedCount: Int,
    onImageCaptured: (ImageProxy) -> Unit,
    onAnalyzeFrame: (InputImage, () -> Unit) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        is SudokuUiState.CameraReady ->
            CameraScreen(
                onImageCaptured = onImageCaptured,
                onAnalyzeFrame = onAnalyzeFrame,
                detectedCount = detectedCount,
                modifier = modifier
            )
        is SudokuUiState.Processing ->
            ProcessingScreen(modifier = modifier)
        is SudokuUiState.Solved ->
            ResultScreen(state = state, onRetry = onRetry, modifier = modifier)
        is SudokuUiState.SolveError ->
            ErrorScreen(message = state.message, onRetry = onRetry, modifier = modifier)
    }
}
