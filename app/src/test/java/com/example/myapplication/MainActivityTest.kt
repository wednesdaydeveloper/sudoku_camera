package com.example.myapplication

import androidx.test.core.app.ActivityScenario
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityTest {

    @Before
    fun stubMlKit() {
        mockkStatic(TextRecognition::class)
        val recognizer = mockk<TextRecognizer>(relaxed = true)
        every { TextRecognition.getClient(any<TextRecognizerOptions>()) } returns recognizer
        every { recognizer.close() } just runs
    }

    @After
    fun teardown() {
        unmockkAll()
    }

    @Test
    fun `MainActivity が起動できる`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assert(activity.javaClass == MainActivity::class.java)
            }
        }
    }

    @Test
    fun `MainActivity が再生成されてもクラッシュしない`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.recreate()
        }
    }
}
