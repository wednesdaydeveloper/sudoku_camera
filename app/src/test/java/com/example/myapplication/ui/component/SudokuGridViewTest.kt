package com.example.myapplication.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SudokuGridViewTest {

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
    private val empty = Array(9) { IntArray(9) }

    @Test
    fun `original と solved の双方を描画する`() {
        composeRule.setContent {
            MyApplicationTheme {
                SudokuGridView(
                    original = original,
                    solved = solved,
                    modifier = Modifier.size(360.dp)
                )
            }
        }
        composeRule.onRoot().assertIsDisplayed()
    }

    @Test
    fun `空グリッドでもクラッシュせず描画する`() {
        composeRule.setContent {
            MyApplicationTheme {
                SudokuGridView(
                    original = empty,
                    solved = empty,
                    modifier = Modifier.size(360.dp)
                )
            }
        }
        composeRule.onRoot().assertIsDisplayed()
    }

    @Test
    fun `original のみで solved 全 0 のケースでも描画する`() {
        composeRule.setContent {
            MyApplicationTheme {
                SudokuGridView(
                    original = original,
                    solved = empty,
                    modifier = Modifier.size(360.dp)
                )
            }
        }
        composeRule.onRoot().assertIsDisplayed()
    }
}
