package com.example.myapplication.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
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
    private val imageCaptureBuilderFactory: () -> ImageCapture.Builder = { ImageCapture.Builder() }
) {
    constructor(context: Context, lifecycleOwner: LifecycleOwner) :
        this(context, lifecycleOwner, ContextCompat.getMainExecutor(context))

    private var imageCapture: ImageCapture? = null

    suspend fun bindCamera(surfaceProvider: Preview.SurfaceProvider) {
        val provider = getCameraProvider()
        val preview = previewBuilderFactory().build().also {
            it.surfaceProvider = surfaceProvider
        }
        val capture = imageCaptureBuilderFactory()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        imageCapture = capture
        provider.unbindAll()
        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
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
