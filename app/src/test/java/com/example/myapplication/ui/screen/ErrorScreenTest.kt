package com.example.myapplication.ui.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.myapplication.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ErrorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `タイトル・メッセージ・再撮影ボタンを表示する`() {
        composeRule.setContent {
            MyApplicationTheme {
                ErrorScreen(message = "テストメッセージ", onRetry = {})
            }
        }
        composeRule.onNodeWithText("認識できませんでした").assertIsDisplayed()
        composeRule.onNodeWithText("テストメッセージ").assertIsDisplayed()
        composeRule.onNodeWithText("再撮影する").assertIsDisplayed()
    }

    @Test
    fun `再撮影ボタンタップで onRetry が呼ばれる`() {
        var clicked = false
        composeRule.setContent {
            MyApplicationTheme {
                ErrorScreen(message = "msg", onRetry = { clicked = true })
            }
        }
        composeRule.onNodeWithText("再撮影する").performClick()
        assertTrue(clicked)
    }
}
