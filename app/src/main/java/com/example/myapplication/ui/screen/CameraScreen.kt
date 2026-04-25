package com.example.myapplication.ui.screen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.Context
import com.example.myapplication.camera.CameraManager
import com.google.mlkit.vision.common.InputImage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

//  数独（9×9）のヒントの数の最小値は、数学的に17個であると証明されています。16個以下のヒントでは、解が一つに定まらず、必ず2通り以上の答えが存在してしまいます。
internal const val DETECTION_TARGET = 17

@Composable
fun CameraScreen(
    onImageCaptured: (ImageProxy) -> Unit,
    onAnalyzeFrame: (InputImage, () -> Unit) -> Unit,
    detectedCount: Int,
    modifier: Modifier = Modifier,
    cameraManagerFactory: (Context, LifecycleOwner) -> CameraManager = { ctx, owner -> CameraManager(ctx, owner) }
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
    var torchOn by remember { mutableStateOf(false) }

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
            val cameraManager = remember { cameraManagerFactory(context, lifecycleOwner) }
            val analyzer = remember(onAnalyzeFrame) { realtimeAnalyzer(onAnalyzeFrame) }

            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).also { pv ->
                        scope.launch { cameraManager.bindCamera(pv.surfaceProvider, analyzer) }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            DisposableEffect(cameraManager) {
                onDispose { cameraManager.unbind() }
            }

            FramingOverlay(detectedCount = detectedCount, modifier = Modifier.fillMaxSize())

            DetectionBadge(
                count = detectedCount,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
            )

            TorchToggle(
                enabled = torchOn,
                onToggle = {
                    torchOn = !torchOn
                    cameraManager.setTorch(torchOn)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 16.dp)
            )

            ShutterButton(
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
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp)
            )

            if (showCaptureError) {
                LaunchedEffect(showCaptureError) {
                    delay(2500)
                    showCaptureError = false
                }
                Text(
                    "撮影に失敗しました。再度お試しください",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 80.dp),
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

@AndroidXOptIn(ExperimentalGetImage::class)
internal fun realtimeAnalyzer(
    onAnalyzeFrame: (InputImage, () -> Unit) -> Unit
): ImageAnalysis.Analyzer = ImageAnalysis.Analyzer { proxy ->
    val media = proxy.image
    if (media == null) {
        proxy.close()
        return@Analyzer
    }
    val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
    onAnalyzeFrame(image) { proxy.close() }
}

@Composable
private fun FramingOverlay(detectedCount: Int, modifier: Modifier = Modifier) {
    val ready = detectedCount >= DETECTION_TARGET
    val color by animateColorAsState(
        targetValue = if (ready) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.85f),
        label = "framingColor"
    )
    Canvas(modifier = modifier) {
        val padding = size.width * 0.08f
        val guideSize = size.width * 0.84f
        val top = (size.height - guideSize) / 2f
        val right = padding + guideSize
        val bottom = top + guideSize
        val cornerLen = guideSize * 0.08f
        val strokeW = 4f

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

@Composable
private fun DetectionBadge(count: Int, modifier: Modifier = Modifier) {
    val ready = count >= DETECTION_TARGET
    val container by animateColorAsState(
        targetValue = if (ready) Color(0xFF4CAF50) else Color.Black.copy(alpha = 0.55f),
        label = "badgeColor"
    )
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = container
    ) {
        Text(
            text = "検出  $count / $DETECTION_TARGET",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun TorchToggle(enabled: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val container = if (enabled) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.55f)
    val content = if (enabled) Color.Black else Color.White
    Surface(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        shape = CircleShape,
        color = container
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("ライト", color = content, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ShutterButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.92f))
            .semantics { contentDescription = "撮影する" }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}
