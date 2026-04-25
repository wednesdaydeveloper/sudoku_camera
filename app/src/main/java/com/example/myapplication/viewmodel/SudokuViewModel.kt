package com.example.myapplication.viewmodel

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapplication.ocr.OcrProcessor
import com.example.myapplication.sudoku.GridParser
import com.example.myapplication.sudoku.SudokuSolver
import com.example.myapplication.ui.screen.DETECTION_TARGET
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

sealed class SudokuUiState {
    data object CameraReady : SudokuUiState()
    data object Processing : SudokuUiState()
    data class Solved(val original: Array<IntArray>, val solved: Array<IntArray>) : SudokuUiState() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Solved) return false
            return original.contentDeepEquals(other.original) && solved.contentDeepEquals(other.solved)
        }
        override fun hashCode(): Int = 31 * original.contentDeepHashCode() + solved.contentDeepHashCode()
    }
    data class SolveError(val message: String) : SudokuUiState()
}

class SudokuViewModel(
    private val ocrProcessor: OcrProcessor,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val rotateBitmap: (Bitmap, Int) -> Bitmap = { bitmap, degrees ->
        if (degrees != 0) {
            val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else bitmap
    }
) : ViewModel() {

    private val _uiState = MutableStateFlow<SudokuUiState>(SudokuUiState.CameraReady)
    val uiState: StateFlow<SudokuUiState> = _uiState

    private val _realtimeDigitCount = MutableStateFlow(0)
    val realtimeDigitCount: StateFlow<Int> = _realtimeDigitCount

    fun analyzeFrame(image: InputImage, onComplete: () -> Unit) {
        if (_uiState.value !is SudokuUiState.CameraReady) {
            onComplete()
            return
        }
        viewModelScope.launch {
            try {
                val count = ocrProcessor.countDigits(image)
                _realtimeDigitCount.value = count
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                onComplete()
            }
        }
    }

    fun onCaptureImage(imageProxy: ImageProxy) {
        _uiState.value = SudokuUiState.Processing
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val rawBitmap = imageProxy.toBitmap()
        imageProxy.close()

        viewModelScope.launch {
            try {
                val bitmap = withContext(defaultDispatcher) {
                    rotateBitmap(rawBitmap, rotationDegrees)
                }

                val tokens = withContext(defaultDispatcher) {
                    ocrProcessor.process(bitmap)
                }

                if (tokens.size < DETECTION_TARGET) {
                    _uiState.value = SudokuUiState.SolveError(
                        "数字の検出が少なすぎます（${tokens.size}個）\n明るい場所で数独全体が写るよう撮影してください"
                    )
                    return@launch
                }

                val grid = withContext(defaultDispatcher) {
                    GridParser.parse(tokens)
                }

                if (grid == null) {
                    _uiState.value = SudokuUiState.SolveError(
                        "グリッドの認識に失敗しました\n数独全体が正面に写るよう撮影してください"
                    )
                    return@launch
                }

                val solved = withContext(defaultDispatcher) {
                    SudokuSolver.solve(grid)
                }

                _uiState.value = if (solved != null) {
                    SudokuUiState.Solved(grid, solved)
                } else {
                    SudokuUiState.SolveError(
                        "解答できませんでした\n数字の誤認識の可能性があります\n再度撮影してください"
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value = SudokuUiState.SolveError("処理中にエラーが発生しました\n再度お試しください")
            }
        }
    }

    fun onRetry() {
        _realtimeDigitCount.value = 0
        _uiState.value = SudokuUiState.CameraReady
    }

    override fun onCleared() {
        super.onCleared()
        ocrProcessor.close()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SudokuViewModel(OcrProcessor())
            }
        }
    }
}
