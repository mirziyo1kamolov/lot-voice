package com.example.alarm

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

data class ScannedBarcodeResult(
    val value: String,
    val formatLabel: String
)

@Composable
fun BarcodeScannerView(
    modifier: Modifier = Modifier,
    highlightError: Boolean = false,
    onBarcodeScanned: (ScannedBarcodeResult) -> Unit,
    onPermissionDeniedContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lastScanTime by remember { mutableLongStateOf(0L) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Kamera ruxsati",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Shtrix-kod skaneri uchun kamera ruxsati kerak",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Rasmlar hech qayerga yuborilmaydi — skanerlash to'liq telefoningiz ichida ishlaydi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.testTag("grant_camera_button")
                ) {
                    Text("Kameraga ruxsat berish")
                }
                if (onPermissionDeniedContent != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    onPermissionDeniedContent()
                }
            }
        }
        return
    }

    val scanLineTransition = rememberInfiniteTransition(label = "scan_line")
    val scanProgress by scanLineTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_progress"
    )

    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val previewView = remember { PreviewView(context) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { barcodeScanner.close() }
            runCatching { executor.shutdown() }
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(executor) { imageProxy ->
                            processBarcodeImage(
                                imageProxy = imageProxy,
                                scanner = barcodeScanner,
                                onFound = { result ->
                                    val now = System.currentTimeMillis()
                                    if (now - lastScanTime > 1200L) {
                                        lastScanTime = now
                                        previewView.post { onBarcodeScanned(result) }
                                    }
                                }
                            )
                        }
                    }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analyzer
                )
                boundCamera = camera
                cameraError = null
            } catch (_: Exception) {
                cameraError = "Kamerani ochib bo'lmadi. Qurilmada kamera mavjudligini tekshiring."
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { providerFuture.get().unbindAll() }
        }
    }

    val accentColor = if (highlightError) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black)
    ) {
        if (cameraError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Kamera xatosi",
                    tint = accentColor,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = cameraError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                if (onPermissionDeniedContent != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    onPermissionDeniedContent()
                }
            }
        } else {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Animated corner reticle and laser scan line
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frameW = size.width * 0.72f
                val frameH = size.height * 0.54f
                val left = (size.width - frameW) / 2f
                val top = (size.height - frameH) / 2f
                val right = left + frameW
                val bottom = top + frameH
                val corner = 26.dp.toPx()
                val stroke = 4.dp.toPx()

                // Subtle dimmed scrim around frame
                val scrim = Color.Black.copy(alpha = 0.42f)
                drawRect(scrim, Offset.Zero, Size(size.width, top))
                drawRect(scrim, Offset(0f, bottom), Size(size.width, size.height - bottom))
                drawRect(scrim, Offset(0f, top), Size(left, frameH))
                drawRect(scrim, Offset(right, top), Size(size.width - right, frameH))

                // 4 corners
                drawLine(accentColor, Offset(left, top), Offset(left + corner, top), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(left, top), Offset(left, top + corner), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(right, top), Offset(right - corner, top), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(right, top), Offset(right, top + corner), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(left, bottom), Offset(left + corner, bottom), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(left, bottom), Offset(left, bottom - corner), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(right, bottom), Offset(right - corner, bottom), stroke, StrokeCap.Round)
                drawLine(accentColor, Offset(right, bottom), Offset(right, bottom - corner), stroke, StrokeCap.Round)

                // Moving laser line
                val lineY = top + frameH * scanProgress
                drawLine(
                    color = accentColor.copy(alpha = 0.9f),
                    start = Offset(left + 10.dp.toPx(), lineY),
                    end = Offset(right - 10.dp.toPx(), lineY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Outer frame hairline
                drawRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Torch toggle button
            val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true
            if (hasFlash) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            torchEnabled = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(torchEnabled)
                        },
                        modifier = Modifier.testTag("toggle_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashOff else Icons.Default.FlashOn,
                            contentDescription = if (torchEnabled) "Chiroqni o'chirish" else "Chiroqni yoqish",
                            tint = if (torchEnabled) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = "Shtrix-kod yoki QR-kodni ramka ichiga tuting",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processBarcodeImage(
    imageProxy: ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    onFound: (ScannedBarcodeResult) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(image)
        .addOnSuccessListener { barcodes ->
            val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
            if (match != null) {
                val value = match.rawValue.orEmpty().trim()
                if (value.isNotEmpty()) {
                    onFound(ScannedBarcodeResult(value = value, formatLabel = barcodeFormatName(match.format)))
                }
            }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

private fun barcodeFormatName(format: Int): String = when (format) {
    Barcode.FORMAT_EAN_13 -> "EAN-13"
    Barcode.FORMAT_EAN_8 -> "EAN-8"
    Barcode.FORMAT_UPC_A -> "UPC-A"
    Barcode.FORMAT_UPC_E -> "UPC-E"
    Barcode.FORMAT_QR_CODE -> "QR-kod"
    Barcode.FORMAT_CODE_128 -> "Code 128"
    Barcode.FORMAT_CODE_39 -> "Code 39"
    Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
    else -> "Shtrix-kod"
}
