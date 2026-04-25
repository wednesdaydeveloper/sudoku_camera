package com.example.myapplication.camera

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CameraManagerTest {

    private val directExecutor = Executor { it.run() }
    private lateinit var context: Context
    private lateinit var lifecycleOwner: LifecycleOwner
    private lateinit var manager: CameraManager

    @Before
    fun setup() {
        context = mockk(relaxed = true)
        lifecycleOwner = mockk(relaxed = true)
        manager = CameraManager(context, lifecycleOwner, directExecutor)
    }

    @After
    fun teardown() {
        unmockkAll()
    }

    // ---- takePicture() ----

    @Test
    fun `takePicture - bindCamera 前に呼ぶと IllegalStateException をスローする`() {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { manager.takePicture() }
        }
    }

    @Test
    fun `takePicture - 撮影成功時に ImageProxy を返す`() {
        val mockCapture = mockk<ImageCapture>()
        val mockProxy = mockk<ImageProxy>()

        CameraManager::class.java.getDeclaredField("imageCapture").also {
            it.isAccessible = true
            it.set(manager, mockCapture)
        }

        every {
            mockCapture.takePicture(any(), any<ImageCapture.OnImageCapturedCallback>())
        } answers {
            secondArg<ImageCapture.OnImageCapturedCallback>().onCaptureSuccess(mockProxy)
        }

        val result = runBlocking { manager.takePicture() }
        assertSame(mockProxy, result)
    }

    @Test
    fun `takePicture - 撮影失敗時に ImageCaptureException をスローする`() {
        val mockCapture = mockk<ImageCapture>()
        val exception = mockk<ImageCaptureException>(relaxed = true)

        CameraManager::class.java.getDeclaredField("imageCapture").also {
            it.isAccessible = true
            it.set(manager, mockCapture)
        }

        every {
            mockCapture.takePicture(any(), any<ImageCapture.OnImageCapturedCallback>())
        } answers {
            secondArg<ImageCapture.OnImageCapturedCallback>().onError(exception)
        }

        assertThrows(ImageCaptureException::class.java) {
            runBlocking { manager.takePicture() }
        }
    }

    // ---- bindCamera() ----

    @Test
    fun `bindCamera - 成功時にライフサイクルへのバインドが呼ばれる`() {
        val mockProvider = mockk<ProcessCameraProvider>(relaxed = true)
        val mockFuture = mockk<ListenableFuture<ProcessCameraProvider>>()
        val mockPreview = mockk<Preview>(relaxed = true)
        val mockCapture = mockk<ImageCapture>(relaxed = true)
        val mockCamera = mockk<Camera>(relaxed = true)
        val mockPreviewBuilder = mockk<Preview.Builder>(relaxed = true)
        val mockCaptureBuilder = mockk<ImageCapture.Builder>(relaxed = true)

        every { mockFuture.addListener(any(), any()) } answers { firstArg<Runnable>().run() }
        every { mockFuture.get() } returns mockProvider
        every { mockPreviewBuilder.build() } returns mockPreview
        every { mockCaptureBuilder.setCaptureMode(any()) } returns mockCaptureBuilder
        every { mockCaptureBuilder.build() } returns mockCapture
        every {
            mockProvider.bindToLifecycle(any(), any<CameraSelector>(), any(), any())
        } returns mockCamera

        val testManager = CameraManager(
            context,
            lifecycleOwner,
            directExecutor,
            getCameraProviderFuture = { mockFuture },
            previewBuilderFactory = { mockPreviewBuilder },
            imageCaptureBuilderFactory = { mockCaptureBuilder }
        )

        val surfaceProvider = mockk<Preview.SurfaceProvider>()
        runBlocking { testManager.bindCamera(surfaceProvider) }

        verify { mockProvider.unbindAll() }
        verify { mockProvider.bindToLifecycle(any(), any<CameraSelector>(), any(), any()) }
    }

    @Test
    fun `bindCamera - ProcessCameraProvider 取得失敗時に例外をスローする`() {
        val mockFuture = mockk<ListenableFuture<ProcessCameraProvider>>()

        every { mockFuture.addListener(any(), any()) } answers { firstArg<Runnable>().run() }
        every { mockFuture.get() } throws RuntimeException("Provider init failed")

        val testManager = CameraManager(
            context,
            lifecycleOwner,
            directExecutor,
            getCameraProviderFuture = { mockFuture }
        )

        assertThrows(RuntimeException::class.java) {
            runBlocking { testManager.bindCamera(mockk()) }
        }
    }

    private data class Stub(
        val manager: CameraManager,
        val provider: ProcessCameraProvider,
        val camera: Camera,
        val analysis: ImageAnalysis,
        val analysisBuilder: ImageAnalysis.Builder
    )

    private fun stubManager(): Stub {
        val provider = mockk<ProcessCameraProvider>(relaxed = true)
        val future = mockk<ListenableFuture<ProcessCameraProvider>>()
        val previewBuilder = mockk<Preview.Builder>(relaxed = true)
        val captureBuilder = mockk<ImageCapture.Builder>(relaxed = true)
        val analysisBuilder = mockk<ImageAnalysis.Builder>(relaxed = true)
        val analysis = mockk<ImageAnalysis>(relaxed = true)
        val capture = mockk<ImageCapture>(relaxed = true)
        val preview = mockk<Preview>(relaxed = true)
        val camera = mockk<Camera>(relaxed = true)

        every { future.addListener(any(), any()) } answers { firstArg<Runnable>().run() }
        every { future.get() } returns provider
        every { previewBuilder.build() } returns preview
        every { captureBuilder.setCaptureMode(any()) } returns captureBuilder
        every { captureBuilder.build() } returns capture
        every { analysisBuilder.setBackpressureStrategy(any()) } returns analysisBuilder
        every { analysisBuilder.build() } returns analysis
        every {
            provider.bindToLifecycle(any(), any<CameraSelector>(), *anyVararg<UseCase>())
        } returns camera

        val mgr = CameraManager(
            context,
            lifecycleOwner,
            directExecutor,
            getCameraProviderFuture = { future },
            previewBuilderFactory = { previewBuilder },
            imageCaptureBuilderFactory = { captureBuilder },
            imageAnalysisBuilderFactory = { analysisBuilder }
        )
        return Stub(mgr, provider, camera, analysis, analysisBuilder)
    }

    // ---- bindCamera with analyzer ----

    @Test
    fun `bindCamera - analyzer 指定時に ImageAnalysis を構築し analyzer を設定する`() {
        val stub = stubManager()
        val analyzer = ImageAnalysis.Analyzer { it.close() }

        runBlocking { stub.manager.bindCamera(mockk(), analyzer) }

        verify { stub.analysisBuilder.setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST) }
        verify { stub.analysis.setAnalyzer(any(), analyzer) }
    }

    @Test
    fun `bindCamera - analyzer 未指定時は ImageAnalysis を構築しない`() {
        val stub = stubManager()

        runBlocking { stub.manager.bindCamera(mockk()) }

        verify(exactly = 0) { stub.analysisBuilder.build() }
    }

    // ---- setTorch ----

    @Test
    fun `setTorch - bindCamera 後はカメラの torch を切り替える`() {
        val stub = stubManager()
        val control = mockk<CameraControl>(relaxed = true)
        every { stub.camera.cameraControl } returns control

        runBlocking { stub.manager.bindCamera(mockk()) }
        stub.manager.setTorch(true)

        verify { control.enableTorch(true) }
    }

    @Test
    fun `setTorch - bindCamera 前は no-op`() {
        val mgr = CameraManager(context, lifecycleOwner, directExecutor)
        // no exception expected
        mgr.setTorch(true)
    }

    // ---- hasFlashUnit ----

    @Test
    fun `hasFlashUnit - bindCamera 前は false`() {
        val mgr = CameraManager(context, lifecycleOwner, directExecutor)
        assertFalse(mgr.hasFlashUnit)
    }

    @Test
    fun `hasFlashUnit - bindCamera 後はカメラから取得する`() {
        val stub = stubManager()
        val info = mockk<CameraInfo>()
        every { info.hasFlashUnit() } returns true
        every { stub.camera.cameraInfo } returns info

        runBlocking { stub.manager.bindCamera(mockk()) }

        assertTrue(stub.manager.hasFlashUnit)
    }

    // ---- unbind ----

    @Test
    fun `unbind - provider unbindAll を呼び camera を破棄する`() {
        val stub = stubManager()
        val info = mockk<CameraInfo>(relaxed = true)
        every { stub.camera.cameraInfo } returns info
        every { info.hasFlashUnit() } returns true

        runBlocking { stub.manager.bindCamera(mockk()) }
        assertTrue(stub.manager.hasFlashUnit)

        stub.manager.unbind()

        verify(atLeast = 1) { stub.provider.unbindAll() }
        assertFalse(stub.manager.hasFlashUnit)
    }

    @Test
    fun `unbind - bindCamera 前は no-op`() {
        val mgr = CameraManager(context, lifecycleOwner, directExecutor)
        mgr.unbind()
    }

    // ---- assertEquals helper usage avoidance ----
    @Test
    fun `sanity - executor は Runnable をそのまま実行する`() {
        var ran = false
        directExecutor.execute { ran = true }
        assertEquals(true, ran)
    }
}
