package com.example.myapplication.ui.screen

import android.Manifest
import android.app.Application
import androidx.camera.core.ImageProxy
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.myapplication.camera.CameraManager
import com.example.myapplication.ui.theme.MyApplicationTheme
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CameraScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var fakeManager: CameraManager

    @Before
    fun grantPermission() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
        fakeManager = mockk(relaxed = true)
    }

    private fun setContent(detectedCount: Int = 0, onCapture: (ImageProxy) -> Unit = {}) {
        composeRule.setContent {
            MyApplicationTheme {
                CameraScreen(
                    onImageCaptured = onCapture,
                    onAnalyzeFrame = { _, done -> done() },
                    detectedCount = detectedCount,
                    cameraManagerFactory = { _, _ -> fakeManager }
                )
            }
        }
    }

    @Test
    fun `権限あり時に検出バッジ・ライト・撮影UIが表示される`() {
        setContent(detectedCount = 5)
        composeRule.onNodeWithText("検出  5 / 17").assertIsDisplayed()
        composeRule.onNodeWithText("ライト").assertIsDisplayed()
    }

    @Test
    fun `検出数が 17 以上でも バッジは表示される`() {
        setContent(detectedCount = 18)
        composeRule.onNodeWithText("検出  18 / 17").assertIsDisplayed()
    }

    @Test
    fun `ライトボタンタップで setTorch が呼ばれる`() {
        setContent()
        composeRule.onNodeWithText("ライト").performClick()
        verify { fakeManager.setTorch(true) }
    }

    @Test
    fun `ライト二度タップで OFF に戻る`() {
        setContent()
        composeRule.onNodeWithText("ライト").performClick()
        composeRule.onNodeWithText("ライト").performClick()
        verify { fakeManager.setTorch(true) }
        verify { fakeManager.setTorch(false) }
    }

    @Test
    fun `撮影ボタンタップで takePicture が呼ばれ ImageProxy が引き渡される`() {
        val proxy = mockk<ImageProxy>(relaxed = true)
        coEvery { fakeManager.takePicture() } returns proxy
        var captured: ImageProxy? = null
        setContent(onCapture = { captured = it })

        composeRule.onNodeWithContentDescription("撮影する").performClick()
        composeRule.waitForIdle()

        coVerify { fakeManager.takePicture() }
        assertTrue(captured === proxy)
    }

    @Test
    fun `撮影に失敗するとエラーメッセージが表示される`() {
        coEvery { fakeManager.takePicture() } throws RuntimeException("boom")
        setContent()

        composeRule.onNodeWithContentDescription("撮影する").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("撮影に失敗しました。再度お試しください").assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CameraScreenAnalyzerTest {

    @Test
    fun `realtimeAnalyzer - image が null なら proxy を閉じてコールバックは呼ばない`() {
        val proxy = mockk<ImageProxy>(relaxed = true)
        every { proxy.image } returns null
        var called = false
        val analyzer = realtimeAnalyzer { _, _ -> called = true }

        analyzer.analyze(proxy)

        verify { proxy.close() }
        assertTrue(!called)
    }
}
