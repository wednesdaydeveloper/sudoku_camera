package com.example.myapplication.ui

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.myapplication.ui.component.SudokuGridViewPreview
import com.example.myapplication.ui.screen.ErrorScreenPreview
import com.example.myapplication.ui.screen.ProcessingScreenPreview
import com.example.myapplication.ui.screen.ResultScreenPreview
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreviewsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `SudokuGridViewPreview - 描画する`() {
        composeRule.setContent { SudokuGridViewPreview() }
    }

    @Test
    fun `ResultScreenPreview - 描画する`() {
        composeRule.setContent { ResultScreenPreview() }
    }

    @Test
    fun `ProcessingScreenPreview - 描画する`() {
        composeRule.setContent { ProcessingScreenPreview() }
    }

    @Test
    fun `ErrorScreenPreview - 描画する`() {
        composeRule.setContent { ErrorScreenPreview() }
    }
}
