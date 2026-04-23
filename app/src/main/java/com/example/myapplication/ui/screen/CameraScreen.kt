package com.example.myapplication.ui.screen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.myapplication.camera.CameraManager
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CameraScreen(
    onImageCaptured: (ImageProxy) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showSettings by remember { mutableStateOf(false) }
    var showCaptureError by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) showSettings = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            val cameraManager = remember { CameraManager(context, lifecycleOwner) }

            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).also { pv ->
                        scope.launch { cameraManager.bindCamera(pv.surfaceProvider) }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            FramingOverlay(modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                FloatingActionButton(
                    onClick = {
                        scope.launch {
                            try {
                                val image = cameraManager.takePicture()
                                onImageCaptured(image)
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                showCaptureError = true
                            }
                        }
                    },
                    modifier = Modifier.size(72.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text("撮影", style = MaterialTheme.typography.labelLarge)
                }
            }
            if (showCaptureError) {
                LaunchedEffect(showCaptureError) {
                    delay(2500)
                    showCaptureError = false
                }
                Text(
                    "撮影に失敗しました。再度お試しください",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else if (showSettings) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("カメラの使用を許可してください", style = MaterialTheme.typography.titleMedium)
                Text("数独を撮影するためにカメラが必要です", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }) {
                    Text("設定を開く")
                }
            }
        }
    }
}

@Composable
private fun FramingOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val padding = size.width * 0.08f
        val guideSize = size.width * 0.84f
        val top = (size.height - guideSize) / 2f
        val right = padding + guideSize
        val bottom = top + guideSize
        val cornerLen = guideSize * 0.08f
        val strokeW = 4f
        val color = Color.White.copy(alpha = 0.85f)

        fun corner(cx: Float, cy: Float, dx: Float, dy: Float) {
            drawLine(color, Offset(cx, cy), Offset(cx + dx, cy), strokeW)
            drawLine(color, Offset(cx, cy), Offset(cx, cy + dy), strokeW)
        }
        corner(padding, top, cornerLen, cornerLen)
        corner(right, top, -cornerLen, cornerLen)
        corner(padding, bottom, cornerLen, -cornerLen)
        corner(right, bottom, -cornerLen, -cornerLen)
    }
}
