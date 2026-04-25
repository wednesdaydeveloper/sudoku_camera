package com.example.myapplication.camera

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val executor: Executor,
    private val getCameraProviderFuture: (Context) -> ListenableFuture<ProcessCameraProvider> =
        ProcessCameraProvider::getInstance,
    private val previewBuilderFactory: () -> Preview.Builder = { Preview.Builder() },
    private val imageCaptureBuilderFactory: () -> ImageCapture.Builder = { ImageCapture.Builder() },
    private val imageAnalysisBuilderFactory: () -> ImageAnalysis.Builder = { ImageAnalysis.Builder() }
) {
    constructor(context: Context, lifecycleOwner: LifecycleOwner) :
        this(context, lifecycleOwner, ContextCompat.getMainExecutor(context))

    private var imageCapture: ImageCapture? = null
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null

    suspend fun bindCamera(
        surfaceProvider: Preview.SurfaceProvider,
        analyzer: ImageAnalysis.Analyzer? = null
    ) {
        val provider = getCameraProvider().also { this.provider = it }
        val preview = previewBuilderFactory().build().also {
            it.surfaceProvider = surfaceProvider
        }
        val capture = imageCaptureBuilderFactory()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        imageCapture = capture

        val useCases = mutableListOf<UseCase>(preview, capture)
        if (analyzer != null) {
            val analysis = imageAnalysisBuilderFactory()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(executor, analyzer) }
            useCases.add(analysis)
        }

        provider.unbindAll()
        camera = provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            *useCases.toTypedArray()
        )
    }

    fun setTorch(enabled: Boolean) {
        camera?.cameraControl?.enableTorch(enabled)
    }

    val hasFlashUnit: Boolean
        get() = camera?.cameraInfo?.hasFlashUnit() == true

    fun unbind() {
        provider?.unbindAll()
        camera = null
        imageCapture = null
    }

    suspend fun takePicture(): ImageProxy = suspendCancellableCoroutine { cont ->
        val capture = imageCapture ?: run {
            cont.resumeWithException(IllegalStateException("Camera not initialized"))
            return@suspendCancellableCoroutine
        }
        capture.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) = cont.resume(image)
                override fun onError(exception: ImageCaptureException) = cont.resumeWithException(exception)
            }
        )
    }

    private suspend fun getCameraProvider(): ProcessCameraProvider = suspendCancellableCoroutine { cont ->
        getCameraProviderFuture(context).also { future ->
            future.addListener(
                {
                    try { cont.resume(future.get()) } catch (e: Exception) { cont.resumeWithException(e) }
                },
                executor
            )
        }
    }
}
