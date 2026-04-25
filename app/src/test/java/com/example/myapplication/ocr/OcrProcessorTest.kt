package com.example.myapplication.ocr

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Point
import android.graphics.Rect
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.Text.Symbol
import com.google.mlkit.vision.text.TextRecognizer
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Ignore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OcrProcessorTest {

    private val fakeInputImage = mockk<InputImage>(relaxed = true)
    private val fakeInputImageFactory: (Bitmap, Int) -> InputImage = { _, _ -> fakeInputImage }
    private val identityScaler: (Bitmap, Int) -> Bitmap = { bmp, _ -> bmp }

    private fun makeTask(
        onSuccess: ((OnSuccessListener<Text>) -> Unit)? = null,
        onFailure: ((OnFailureListener) -> Unit)? = null
    ): Task<Text> {
        val task = mockk<Task<Text>>()
        every { task.addOnSuccessListener(any<OnSuccessListener<Text>>()) } answers {
            onSuccess?.invoke(firstArg())
            task
        }
        every { task.addOnFailureListener(any<OnFailureListener>()) } answers {
            onFailure?.invoke(firstArg())
            task
        }
        return task
    }

    private fun makeText(vararg elements: Pair<String, Rect?>): Text {
        val emptyPoints = emptyList<Point>()
        val matrix = Matrix()
        val mlElements: List<Text.Element> = elements.map { (txt, box) ->
            if (box != null) {
                Text.Element(txt, box, emptyPoints, "", matrix, 0f, 1f, emptyList<Symbol>())
            } else {
                object : Text.Element(txt, Rect(), emptyPoints, "", matrix, 0f, 1f, emptyList<Symbol>()) {
                    override fun getBoundingBox(): Rect? = null
                }
            }
        }
        val line = Text.Line("", Rect(), emptyPoints, "", matrix, mlElements, 0f, 1f)
        val block = Text.TextBlock("", Rect(), emptyPoints, "", matrix, listOf(line))
        return Text("", listOf(block))
    }

    private fun makeBitmap(width: Int = 100, height: Int = 100): Bitmap =
        mockk<Bitmap>().also {
            every { it.width } returns width
            every { it.height } returns height
        }

    private fun mockRecognizer(task: Task<Text>): TextRecognizer {
        val recognizer = mockk<TextRecognizer>()
        every { recognizer.process(any<InputImage>()) } returns task
        return recognizer
    }

    // ---- 正常系 ----

    @Test
    fun `process - 数字トークンを正しく抽出する`() = runBlocking {
        val text = makeText("5" to Rect(0, 0, 10, 10), "8" to Rect(20, 0, 30, 10))
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val tokens = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .process(makeBitmap())

        assertEquals(2, tokens.size)
        assertEquals(5, tokens[0].digit)
        assertEquals(8, tokens[1].digit)
    }

    @Test
    fun `process - 数字以外のテキストは除外される`() = runBlocking {
        val text = makeText("AB" to Rect(0, 0, 10, 10), "X" to Rect(20, 0, 30, 10))
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val tokens = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .process(makeBitmap())

        assertTrue(tokens.isEmpty())
    }

    @Test
    fun `process - boundingBox が null の要素はスキップされる`() = runBlocking {
        val text = makeText("7" to null)
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val tokens = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .process(makeBitmap())

        assertTrue(tokens.isEmpty())
    }

    @Test
    fun `process - テキストブロックが空でも空リストを返す`() = runBlocking {
        val mockText = mockk<Text>()
        every { mockText.textBlocks } returns emptyList()
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(mockText) }))

        val tokens = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .process(makeBitmap(50, 50))

        assertTrue(tokens.isEmpty())
    }

    // ---- 失敗系 ----

    @Test(expected = Exception::class)
    fun `process - ML Kit が失敗すると例外をスローする`(): Unit = runBlocking {
        val recognizer = mockRecognizer(
            makeTask(onFailure = { it.onFailure(RuntimeException("OCR failed")) })
        )
        OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .process(makeBitmap())
    }

    // ---- スケーリング ----

    @Test
    fun `process - 1024px以下の画像はスケールされない（座標がそのまま返る）`() = runBlocking {
        val text = makeText("3" to Rect(10, 20, 30, 40))
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val tokens = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .process(makeBitmap(100, 100))

        assertEquals(10, tokens[0].boundingBox.left)
        assertEquals(20, tokens[0].boundingBox.top)
        assertEquals(30, tokens[0].boundingBox.right)
        assertEquals(40, tokens[0].boundingBox.bottom)
    }

    @Test
    fun `process - 1024px超の画像はスケールされ座標が元の空間へ逆変換される`() = runBlocking {
        // 2048x2048 → 1024x1024 にスケール (scaleX=scaleY=2)
        // OCR が (10, 10, 20, 20) を返す → 元座標は (20, 20, 40, 40)
        val scaledBitmap = makeBitmap(1024, 1024)
        val scaler: (Bitmap, Int) -> Bitmap = { _, _ -> scaledBitmap }

        val text = makeText("6" to Rect(10, 10, 20, 20))
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val tokens = OcrProcessor(recognizer, fakeInputImageFactory, scaler)
            .process(makeBitmap(2048, 2048))

        assertEquals(20, tokens[0].boundingBox.left)
        assertEquals(20, tokens[0].boundingBox.top)
        assertEquals(40, tokens[0].boundingBox.right)
        assertEquals(40, tokens[0].boundingBox.bottom)
    }

    // ---- countDigits() ----

    @Test
    fun `countDigits - 数字だけをカウントする`() = runBlocking {
        val text = makeText("5" to Rect(0, 0, 10, 10), "8" to Rect(0, 0, 10, 10), "X" to Rect(0, 0, 10, 10))
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val count = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .countDigits(fakeInputImage)

        assertEquals(2, count)
    }

    @Test
    fun `countDigits - boundingBox が null でも数字ならカウントする`() = runBlocking {
        val text = makeText("7" to null, "9" to Rect(0, 0, 10, 10))
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(text) }))

        val count = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .countDigits(fakeInputImage)

        assertEquals(2, count)
    }

    @Test
    fun `countDigits - テキスト無しなら 0 を返す`() = runBlocking {
        val mockText = mockk<Text>()
        every { mockText.textBlocks } returns emptyList()
        val recognizer = mockRecognizer(makeTask(onSuccess = { it.onSuccess(mockText) }))

        val count = OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .countDigits(fakeInputImage)

        assertEquals(0, count)
    }

    @Test(expected = Exception::class)
    fun `countDigits - ML Kit 失敗時に例外をスローする`(): Unit = runBlocking {
        val recognizer = mockRecognizer(
            makeTask(onFailure = { it.onFailure(RuntimeException("boom")) })
        )
        OcrProcessor(recognizer, fakeInputImageFactory, identityScaler)
            .countDigits(fakeInputImage)
    }

    // ---- close() ----

    @Test
    fun `close - recognizer の close を呼び出す`() {
        val recognizer = mockk<TextRecognizer>()
        every { recognizer.close() } just runs

        OcrProcessor(recognizer).close()

        verify(exactly = 1) { recognizer.close() }
    }
}
