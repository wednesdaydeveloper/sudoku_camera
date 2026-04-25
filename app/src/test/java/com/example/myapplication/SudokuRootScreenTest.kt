package com.example.myapplication

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.SudokuUiState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SudokuRootScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun grantCameraPermission() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
    }

    private val original = arrayOf(
        intArrayOf(5, 3, 0, 0, 7, 0, 0, 0, 0),
        intArrayOf(6, 0, 0, 1, 9, 5, 0, 0, 0),
        intArrayOf(0, 9, 8, 0, 0, 0, 0, 6, 0),
        intArrayOf(8, 0, 0, 0, 6, 0, 0, 0, 3),
        intArrayOf(4, 0, 0, 8, 0, 3, 0, 0, 1),
        intArrayOf(7, 0, 0, 0, 2, 0, 0, 0, 6),
        intArrayOf(0, 6, 0, 0, 0, 0, 2, 8, 0),
        intArrayOf(0, 0, 0, 4, 1, 9, 0, 0, 5),
        intArrayOf(0, 0, 0, 0, 8, 0, 0, 7, 9)
    )

    @Test
    fun `Processing 状態で 解析中 メッセージを表示する`() {
        composeRule.setContent {
            MyApplicationTheme {
                SudokuRootScreen(
                    state = SudokuUiState.Processing,
                    detectedCount = 0,
                    onImageCaptured = {},
                    onAnalyzeFrame = { _, done -> done() },
                    onRetry = {}
                )
            }
        }
        composeRule.onNodeWithText("数独を解析中…").assertIsDisplayed()
    }

    @Test
    fun `Solved 状態で 解答完了 と再撮影ボタンを表示する`() {
        composeRule.setContent {
            MyApplicationTheme {
                SudokuRootScreen(
                    state = SudokuUiState.Solved(original, original),
                    detectedCount = 0,
                    onImageCaptured = {},
                    onAnalyzeFrame = { _, done -> done() },
                    onRetry = {}
                )
            }
        }
        composeRule.onNodeWithText("解答完了").assertIsDisplayed()
        composeRule.onNodeWithText("もう一度撮影する").assertIsDisplayed()
    }

    @Test
    fun `SolveError 状態でエラーメッセージを表示する`() {
        composeRule.setContent {
            MyApplicationTheme {
                SudokuRootScreen(
                    state = SudokuUiState.SolveError("test-error"),
                    detectedCount = 0,
                    onImageCaptured = {},
                    onAnalyzeFrame = { _, done -> done() },
                    onRetry = {}
                )
            }
        }
        composeRule.onNodeWithText("認識できませんでした").assertIsDisplayed()
        composeRule.onNodeWithText("test-error").assertIsDisplayed()
    }
}
