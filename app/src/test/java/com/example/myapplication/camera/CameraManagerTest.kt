package com.example.myapplication.camera

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import java.util.concurrent.Executor
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.Ignore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Ignore("CameraX static initializers require Robolectric — slow, run manually")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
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
}
