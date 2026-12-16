package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.hypot

private const val CAM_TAG = "CameraVisionPip"

@OptIn(ExperimentalGetImage::class)
@Composable
fun CameraVisionPip(
    isFacePresent: Boolean,
    isFaceRecognized: Boolean,
    onSnapshotCaptured: (Bitmap) -> Unit,
    onFacePresenceUpdated: (facePresent: Boolean, signatureCsv: String?, isSmiling: Boolean, requestAutoGreeting: Boolean) -> Unit,
    onAutoPresenceSnapshot: (Bitmap, signatureCsv: String?, isSmiling: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    val latestPresenceUpdated by rememberUpdatedState(onFacePresenceUpdated)
    val latestAutoSnapshot by rememberUpdatedState(onAutoPresenceSnapshot)

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val detector = FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build()
        )
        val lastAnalyzedMs = AtomicLong(0L)
        val wasFacePresent = AtomicBoolean(false)
        val lastAutoCaptureMs = AtomicLong(0L)

        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
            val now = System.currentTimeMillis()
            val mediaImage = imageProxy.image
            if (mediaImage == null || now - lastAnalyzedMs.get() < 650L) {
                imageProxy.close()
                return@setAnalyzer
            }
            lastAnalyzedMs.set(now)
            val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            detector.process(inputImage)
                .addOnSuccessListener { faces ->
                    val primaryFace = faces.maxByOrNull {
                        it.boundingBox.width() * it.boundingBox.height()
                    }
                    if (primaryFace != null) {
                        val signature = extractFaceSignature(primaryFace)
                        val smiling = (primaryFace.smilingProbability ?: 0f) >= 0.55f
                        val previouslyPresent = wasFacePresent.getAndSet(true)
                        val canAutoGreet = !previouslyPresent && (now - lastAutoCaptureMs.get() > 22_000L)

                        mainExecutor.execute {
                            latestPresenceUpdated(true, signature, smiling, canAutoGreet)
                        }

                        if (canAutoGreet) {
                            lastAutoCaptureMs.set(now)
                            imageCapture.takePicture(
                                mainExecutor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(captured: ImageProxy) {
                                        val bmp = imageProxyToBitmap(captured)
                                        captured.close()
                                        if (bmp != null) {
                                            latestAutoSnapshot(bmp, signature, smiling)
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.w(CAM_TAG, "Auto-presence snapshot failed", exception)
                                    }
                                }
                            )
                        }
                    } else {
                        wasFacePresent.set(false)
                        mainExecutor.execute {
                            latestPresenceUpdated(false, null, false, false)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(CAM_TAG, "ML Kit face detection failed", e)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        }

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e(CAM_TAG, "Failed to bind CameraX preview + face analyzer", e)
            }
        }, mainExecutor)

        onDispose {
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (_: Exception) {
            }
            detector.close()
            analysisExecutor.shutdown()
        }
    }

    val statusText = when {
        isFacePresent && isFaceRecognized -> "চিনেছি ✓"
        isFacePresent -> "সামনে আছো"
        else -> "খুঁজছি..."
    }
    val borderColor = when {
        isFacePresent && isFaceRecognized -> MaterialTheme.colorScheme.secondary
        isFacePresent -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier.size(width = 108.dp, height = 146.dp),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.dp, borderColor.copy(alpha = 0.85f)),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp, start = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = borderColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            FilledTonalIconButton(
                onClick = {
                    val executor = ContextCompat.getMainExecutor(context)
                    imageCapture.takePicture(
                        executor,
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val bmp = imageProxyToBitmap(image)
                                image.close()
                                if (bmp != null) {
                                    onSnapshotCaptured(bmp)
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Log.w(CAM_TAG, "Snapshot capture failed", exception)
                            }
                        }
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .testTag("camera_vision_capture_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RemoveRedEye,
                    contentDescription = "মায়াকে এখন দেখাও",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun extractFaceSignature(face: Face): String? {
    val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
    val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
    val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
    val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
    val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position

    val eyeDist = hypot((rightEye.x - leftEye.x).toDouble(), (rightEye.y - leftEye.y).toDouble())
        .coerceAtLeast(1.0)
    val box = face.boundingBox
    val aspect = box.width().toDouble() / box.height().coerceAtLeast(1).toDouble()
    val eyeMidX = (leftEye.x + rightEye.x) / 2.0
    val eyeMidY = (leftEye.y + rightEye.y) / 2.0
    val eyeToNose = hypot(nose.x - eyeMidX, nose.y - eyeMidY) / eyeDist
    val mouthWidthRatio = if (mouthLeft != null && mouthRight != null) {
        hypot((mouthRight.x - mouthLeft.x).toDouble(), (mouthRight.y - mouthLeft.y).toDouble()) / eyeDist
    } else {
        0.72
    }
    val boxToEye = box.width().toDouble() / eyeDist

    return listOf(aspect, eyeToNose, mouthWidthRatio, boxToEye)
        .joinToString(",") { String.format(Locale.US, "%.3f", it) }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer: ByteBuffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val matrix = Matrix().apply {
        postRotate(image.imageInfo.rotationDegrees.toFloat())
    }
    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    val maxDim = 512
    val scale = minOf(maxDim.toFloat() / rotated.width, maxDim.toFloat() / rotated.height, 1f)
    return if (scale < 1f) {
        Bitmap.createScaledBitmap(
            rotated,
            (rotated.width * scale).toInt().coerceAtLeast(1),
            (rotated.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else {
        rotated
    }
}
