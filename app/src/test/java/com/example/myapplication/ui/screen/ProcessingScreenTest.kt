package com.example.myapplication.ui.screen

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import com.example.myapplication.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProcessingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `表示時に解析中メッセージを表示する`() {
        composeRule.setContent {
            MyApplicationTheme { ProcessingScreen() }
        }
        composeRule.onNodeWithText("数独を解析中…").assertIsDisplayed()
    }
}
