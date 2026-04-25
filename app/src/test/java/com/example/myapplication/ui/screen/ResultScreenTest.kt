package com.example.myapplication.ui.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.SudokuUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResultScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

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
    private val solved = arrayOf(
        intArrayOf(5, 3, 4, 6, 7, 8, 9, 1, 2),
        intArrayOf(6, 7, 2, 1, 9, 5, 3, 4, 8),
        intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
        intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
        intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
        intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
        intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
        intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
        intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 9)
    )

    @Test
    fun `タイトル・凡例・再撮影ボタンを表示する`() {
        composeRule.setContent {
            MyApplicationTheme {
                ResultScreen(
                    state = SudokuUiState.Solved(original, solved),
                    onRetry = {}
                )
            }
        }
        composeRule.onNodeWithText("解答完了").assertIsDisplayed()
        composeRule.onNodeWithText("紫色の数字が解答です").assertIsDisplayed()
        composeRule.onNodeWithText("もう一度撮影する").assertIsDisplayed()
    }

    @Test
    fun `再撮影ボタンタップで onRetry が呼ばれる`() {
        var clicked = false
        composeRule.setContent {
            MyApplicationTheme {
                ResultScreen(
                    state = SudokuUiState.Solved(original, solved),
                    onRetry = { clicked = true }
                )
            }
        }
        composeRule.onNodeWithText("もう一度撮影する").performClick()
        assertTrue(clicked)
    }
}
