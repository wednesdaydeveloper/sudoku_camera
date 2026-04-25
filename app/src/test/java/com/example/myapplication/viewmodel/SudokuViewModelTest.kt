package com.example.myapplication.viewmodel

import android.graphics.Bitmap
import androidx.camera.core.ImageInfo
import androidx.camera.core.ImageProxy
import com.example.myapplication.ocr.OcrProcessor
import com.example.myapplication.sudoku.BoundingBox
import com.example.myapplication.sudoku.GridParser
import com.example.myapplication.sudoku.OcrToken
import com.example.myapplication.sudoku.SudokuSolver
import com.google.mlkit.vision.common.InputImage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SudokuViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockOcr: OcrProcessor
    private lateinit var vm: SudokuViewModel

    private val sampleGrid = arrayOf(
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

    private val sampleSolved = arrayOf(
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

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockOcr = mockk()
        vm = SudokuViewModel(mockOcr, testDispatcher, rotateBitmap = { bitmap, _ -> bitmap })
        mockkObject(GridParser, SudokuSolver)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun mockProxy(rotationDegrees: Int = 0, bitmap: Bitmap? = null): ImageProxy {
        val proxy = mockk<ImageProxy>()
        val info = mockk<ImageInfo>()
        val bmp = bitmap ?: mockk<Bitmap>(relaxed = true)
        every { proxy.imageInfo } returns info
        every { info.rotationDegrees } returns rotationDegrees
        every { proxy.toBitmap() } returns bmp
        every { proxy.close() } just runs
        return proxy
    }

    private fun tokens(count: Int) = (0 until count).map {
        OcrToken(1, BoundingBox(it * 10, 0, it * 10 + 8, 8))
    }

    // ---- 初期状態 ----

    @Test
    fun `初期状態は CameraReady`() {
        assertSame(SudokuUiState.CameraReady, vm.uiState.value)
    }

    // ---- onRetry() ----

    @Test
    fun `onRetry - 状態を CameraReady にリセットする`() {
        every { GridParser.parse(any()) } returns null
        coEvery { mockOcr.process(any()) } returns tokens(17)
        vm.onCaptureImage(mockProxy())
        vm.onRetry()
        assertSame(SudokuUiState.CameraReady, vm.uiState.value)
    }

    // ---- onCaptureImage() - 正常系 ----

    @Test
    fun `onCaptureImage - 解答成功で Solved 状態になる`() {
        coEvery { mockOcr.process(any()) } returns tokens(20)
        every { GridParser.parse(any()) } returns sampleGrid
        every { SudokuSolver.solve(any()) } returns sampleSolved

        vm.onCaptureImage(mockProxy())

        val state = vm.uiState.value
        assertTrue(state is SudokuUiState.Solved)
        assertTrue((state as SudokuUiState.Solved).original.contentDeepEquals(sampleGrid))
        assertTrue(state.solved.contentDeepEquals(sampleSolved))
    }

    @Test
    fun `onCaptureImage - rotation != 0 のとき回転処理を経由して解答成功する`() {
        coEvery { mockOcr.process(any()) } returns tokens(17)
        every { GridParser.parse(any()) } returns sampleGrid
        every { SudokuSolver.solve(any()) } returns sampleSolved

        vm.onCaptureImage(mockProxy(rotationDegrees = 90))

        assertTrue(vm.uiState.value is SudokuUiState.Solved)
    }

    // ---- onCaptureImage() - トークン不足 ----

    @Test
    fun `onCaptureImage - トークン数が 17 未満で SolveError になる`() {
        coEvery { mockOcr.process(any()) } returns tokens(16)

        vm.onCaptureImage(mockProxy())

        val state = vm.uiState.value as SudokuUiState.SolveError
        assertTrue(state.message.contains("16個"))
    }

    @Test
    fun `onCaptureImage - トークン数がちょうど 0 でエラーメッセージに 0 個が含まれる`() {
        coEvery { mockOcr.process(any()) } returns emptyList()

        vm.onCaptureImage(mockProxy())

        val state = vm.uiState.value as SudokuUiState.SolveError
        assertTrue(state.message.contains("0個"))
    }

    // ---- onCaptureImage() - GridParser 失敗 ----

    @Test
    fun `onCaptureImage - GridParser が null を返すと SolveError になる`() {
        coEvery { mockOcr.process(any()) } returns tokens(17)
        every { GridParser.parse(any()) } returns null

        vm.onCaptureImage(mockProxy())

        val state = vm.uiState.value as SudokuUiState.SolveError
        assertTrue(state.message.contains("グリッドの認識に失敗"))
    }

    // ---- onCaptureImage() - SudokuSolver 失敗 ----

    @Test
    fun `onCaptureImage - SudokuSolver が null を返すと SolveError になる`() {
        coEvery { mockOcr.process(any()) } returns tokens(17)
        every { GridParser.parse(any()) } returns sampleGrid
        every { SudokuSolver.solve(any()) } returns null

        vm.onCaptureImage(mockProxy())

        val state = vm.uiState.value as SudokuUiState.SolveError
        assertTrue(state.message.contains("解答できませんでした"))
    }

    // ---- onCaptureImage() - 例外 ----

    @Test
    fun `onCaptureImage - 汎用例外は SolveError になる`() {
        coEvery { mockOcr.process(any()) } throws RuntimeException("unexpected")

        vm.onCaptureImage(mockProxy())

        val state = vm.uiState.value as SudokuUiState.SolveError
        assertTrue(state.message.contains("処理中にエラー"))
    }

    @Test
    fun `onCaptureImage - CancellationException は再スローされ SolveError にならない`() {
        coEvery { mockOcr.process(any()) } throws kotlinx.coroutines.CancellationException("cancelled")

        vm.onCaptureImage(mockProxy())

        assertEquals(SudokuUiState.Processing, vm.uiState.value)
    }

    // ---- analyzeFrame() ----

    @Test
    fun `analyzeFrame - 検出数を realtimeDigitCount に反映し onComplete を呼ぶ`() {
        val image = mockk<InputImage>()
        coEvery { mockOcr.countDigits(image) } returns 7
        var completed = false

        vm.analyzeFrame(image) { completed = true }

        assertEquals(7, vm.realtimeDigitCount.value)
        assertTrue(completed)
    }

    @Test
    fun `analyzeFrame - CameraReady 以外では OCR を呼ばず onComplete のみ呼ぶ`() {
        coEvery { mockOcr.process(any()) } returns tokens(20)
        every { GridParser.parse(any()) } returns sampleGrid
        every { SudokuSolver.solve(any()) } returns sampleSolved
        vm.onCaptureImage(mockProxy())
        assertTrue(vm.uiState.value is SudokuUiState.Solved)

        val image = mockk<InputImage>()
        var completed = false
        vm.analyzeFrame(image) { completed = true }

        assertTrue(completed)
        assertEquals(0, vm.realtimeDigitCount.value)
        coVerify(exactly = 0) { mockOcr.countDigits(image) }
    }

    @Test
    fun `analyzeFrame - 例外発生時もカウントは更新せず onComplete を呼ぶ`() {
        val image = mockk<InputImage>()
        coEvery { mockOcr.countDigits(image) } throws RuntimeException("boom")
        var completed = false

        vm.analyzeFrame(image) { completed = true }

        assertTrue(completed)
        assertEquals(0, vm.realtimeDigitCount.value)
    }

    @Test
    fun `onRetry - realtimeDigitCount を 0 にリセットする`() {
        val image = mockk<InputImage>()
        coEvery { mockOcr.countDigits(image) } returns 5
        vm.analyzeFrame(image) {}
        assertEquals(5, vm.realtimeDigitCount.value)

        vm.onRetry()

        assertEquals(0, vm.realtimeDigitCount.value)
    }

    // ---- onCleared() ----

    @Test
    fun `onCleared - OcrProcessor の close を呼ぶ`() {
        every { mockOcr.close() } just runs

        val method = SudokuViewModel::class.java.getDeclaredMethod("onCleared")
        method.isAccessible = true
        method.invoke(vm)

        verify(exactly = 1) { mockOcr.close() }
    }
}
